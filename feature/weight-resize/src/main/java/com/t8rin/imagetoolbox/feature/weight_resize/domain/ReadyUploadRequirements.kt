package com.t8rin.imagetoolbox.feature.weight_resize.domain

import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import kotlin.math.floor

/** A requirement, not a promise: the actual encoded file must pass every limit. */
data class ReadyUploadRequirements(
    val maxWidth: Int,
    val maxHeight: Int,
    val maxKiB: Int,
    val format: ReadyUploadFormat
) {
    val valid: Boolean
        get() = maxWidth in 1..8192 && maxHeight in 1..8192 && maxKiB in 1..10240

    val maxBytes: Long get() = maxKiB * 1024L

    fun fit(width: Int, height: Int): Pair<Int, Int> {
        require(valid && width > 0 && height > 0)
        val factor = minOf(1.0, maxWidth.toDouble() / width, maxHeight.toDouble() / height)
        return floor(width * factor).toInt().coerceIn(1, maxWidth) to
            floor(height * factor).toInt().coerceIn(1, maxHeight)
    }

    fun accepts(width: Int, height: Int, size: Long, mime: String?): Boolean =
        valid && width in 1..maxWidth && height in 1..maxHeight &&
            size in 1..maxBytes && mime == format.mime
}

enum class ReadyUploadFormat(val engine: ImageFormat, val mime: String, val label: String) {
    JPG(ImageFormat.Jpg, "image/jpeg", "JPG"),
    PNG(ImageFormat.Png.Lossless, "image/png", "PNG"),
    WEBP(ImageFormat.Webp.Lossy, "image/webp", "WEBP")
}
