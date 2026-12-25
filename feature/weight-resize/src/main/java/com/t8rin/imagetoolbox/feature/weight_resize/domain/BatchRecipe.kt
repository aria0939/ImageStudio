package com.t8rin.imagetoolbox.feature.weight_resize.domain

import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class BatchStep { Resize, Rotate90, Rotate180, Rotate270, Grayscale }
enum class BatchBackgroundMode { Off, Transparent, Solid, Gradient, Image }
enum class BatchBackgroundModel { Balanced, Detail }
data class BatchBackground(
    val mode: BatchBackgroundMode = BatchBackgroundMode.Off,
    val color: Int = -1,
    val endColor: Int = 0xffc7d7e8.toInt(),
    val model: BatchBackgroundModel = BatchBackgroundModel.Balanced,
    val paddingPercent: Int = 8
) {
    val enabled: Boolean get() = mode != BatchBackgroundMode.Off
    val valid: Boolean get() = paddingPercent in 0..30
}

/** Ordered operations are config-only; no URI or user media is persisted. */
data class BatchRecipe(
    val requirements: ReadyUploadRequirements,
    val steps: List<BatchStep>,
    val background: BatchBackground = BatchBackground(),
    val limitFileSize: Boolean = true
) {
    val valid: Boolean
        get() = requirements.valid && (!limitFileSize || requirements.maxKiB <= 8192) && steps.size <= 8 &&
            background.valid && (!background.enabled ||
                (requirements.maxWidth.toLong() * requirements.maxHeight <= MAX_CANVAS_PIXELS &&
                    (background.mode != BatchBackgroundMode.Transparent || requirements.format != ReadyUploadFormat.JPG)))

    fun expectedSize(width: Int, height: Int): Pair<Int, Int> {
        require(valid && width > 0 && height > 0)
        var size = width to height
        steps.forEach { step ->
            size = when (step) {
                BatchStep.Resize -> requirements.fit(size.first, size.second)
                BatchStep.Rotate90, BatchStep.Rotate270 -> size.second to size.first
                else -> size
            }
        }
        return if (background.enabled) requirements.maxWidth to requirements.maxHeight else size
    }

    /** Stable v1 format for local recipe presets. No source path or content. */
    fun encode(): String {
        require(valid)
        return listOf("3", requirements.maxWidth, requirements.maxHeight, requirements.maxKiB,
            requirements.format.name, steps.joinToString(",") { it.name },
            background.mode.name, background.color, background.endColor, background.model.name,
            background.paddingPercent, limitFileSize).joinToString("|")
    }

    companion object {
        const val MAX_IMAGES = 20
        const val MAX_PIXELS = 24_000_000L
        const val MAX_CANVAS_PIXELS = 12_000_000L
        const val MAX_OUTPUT_BYTES = 32 * 1024 * 1024L
        const val MAX_PRESETS = 20

        fun decode(encoded: String): BatchRecipe? = runCatching {
            val p = encoded.split("|")
            require((p.size == 6 && p[0] == "1") || (p.size == 11 && p[0] == "2") || (p.size == 12 && p[0] == "3"))
            val requirements = ReadyUploadRequirements(p[1].toInt(), p[2].toInt(), p[3].toInt(),
                ReadyUploadFormat.valueOf(p[4]))
            val background = if (p[0] != "1") BatchBackground(
                BatchBackgroundMode.valueOf(p[6]), p[7].toInt(), p[8].toInt(),
                BatchBackgroundModel.valueOf(p[9]), p[10].toInt()
            ) else BatchBackground()
            BatchRecipe(requirements, p[5].takeIf(String::isNotEmpty)?.split(",")?.map { BatchStep.valueOf(it) }.orEmpty(), background, if (p[0] == "3") p[11].toBooleanStrict() else true)
                .takeIf { it.valid }
        }.getOrNull()
    }
}

/** Only verified outputs enter the archive. Stable names and stored CRC-checked entries. */
data class BatchArchiveEntry(val index: Int, val format: ReadyUploadFormat, val bytes: ByteArray)

fun makeBatchArchive(entries: List<BatchArchiveEntry>): ByteArray {
    require(entries.isNotEmpty() && entries.size <= BatchRecipe.MAX_IMAGES)
    require(entries.map { it.index }.distinct().size == entries.size)
    require(entries.all { it.index in 1..BatchRecipe.MAX_IMAGES && it.bytes.isNotEmpty() })
    require(entries.sumOf { it.bytes.size.toLong() } <= BatchRecipe.MAX_OUTPUT_BYTES)
    return ByteArrayOutputStream().use { buffer ->
        ZipOutputStream(buffer).use { zip ->
            entries.sortedBy { it.index }.forEach { entry ->
                val name = "ImageStudio-" + String.format(Locale.ROOT, "%03d", entry.index) +
                    "." + entry.format.engine.extension
                val entryCrc = CRC32().apply { update(entry.bytes) }.value
                zip.putNextEntry(ZipEntry(name).apply {
                    method = ZipEntry.STORED
                    size = entry.bytes.size.toLong()
                    compressedSize = size
                    this.crc = entryCrc
                })
                zip.write(entry.bytes)
                zip.closeEntry()
            }
        }
        buffer.toByteArray()
    }
}

/** No arbitrary aggregate output cap; files are streamed from the private cache. */
fun makeBatchFileArchive(entries: List<Pair<Int, java.io.File>>, format: ReadyUploadFormat, target: java.io.File) {
    require(entries.isNotEmpty() && entries.size <= BatchRecipe.MAX_IMAGES)
    require(entries.map { it.first }.distinct().size == entries.size)
    require(entries.all { it.first in 1..BatchRecipe.MAX_IMAGES && it.second.length() > 0 })
    ZipOutputStream(target.outputStream().buffered()).use { zip ->
        entries.sortedBy { it.first }.forEach { (index, file) ->
            val name = "ImageStudio-" + String.format(Locale.ROOT,"%03d",index) + "." + format.engine.extension
            zip.putNextEntry(ZipEntry(name))
            file.inputStream().buffered().use { it.copyTo(zip) }
            zip.closeEntry()
        }
    }
}
