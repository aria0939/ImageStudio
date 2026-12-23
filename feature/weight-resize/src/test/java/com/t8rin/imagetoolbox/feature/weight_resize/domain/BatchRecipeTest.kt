package com.t8rin.imagetoolbox.feature.weight_resize.domain

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

class BatchRecipeTest {
    private val limits = ReadyUploadRequirements(800, 400, 500, ReadyUploadFormat.JPG)

    @Test fun transformOrderIsObservableForNonSquareInput() {
        val resizeThenRotate = BatchRecipe(limits, listOf(BatchStep.Resize, BatchStep.Rotate90))
        val rotateThenResize = BatchRecipe(limits, listOf(BatchStep.Rotate90, BatchStep.Resize))
        assertEquals(400 to 800, resizeThenRotate.expectedSize(1600, 800))
        assertEquals(200 to 400, rotateThenResize.expectedSize(1600, 800))
    }

    @Test fun presetRoundTripContainsOnlyConfiguration() {
        val original = BatchRecipe(limits, listOf(BatchStep.Rotate270, BatchStep.Resize, BatchStep.Grayscale))
        assertEquals(original, BatchRecipe.decode(original.encode()))
        assertNull(BatchRecipe.decode("99|800|400|500|JPG|Resize"))
        assertNull(BatchRecipe.decode("1|0|400|500|JPG|Resize"))
        assertNull(BatchRecipe.decode("1|800|400|500|JPG|Unknown"))
        assertFalse(original.copy(steps = List(9) { BatchStep.Resize }).valid)
        assertFalse(original.copy(requirements = limits.copy(maxKiB = 8193)).valid)
    }

    @Test fun archiveContainsOnlyPassedEntriesWithOriginalBytesInOrder() {
        val entries = listOf(
            BatchArchiveEntry(3, ReadyUploadFormat.PNG, byteArrayOf(3, 5, 9)),
            BatchArchiveEntry(1, ReadyUploadFormat.PNG, byteArrayOf(1, 2, 4))
        )
        ZipInputStream(ByteArrayInputStream(makeBatchArchive(entries))).use { zip ->
            assertEquals("ImageStudio-001.png", zip.nextEntry.name)
            assertArrayEquals(byteArrayOf(1, 2, 4), zip.readBytes())
            assertEquals("ImageStudio-003.png", zip.nextEntry.name)
            assertArrayEquals(byteArrayOf(3, 5, 9), zip.readBytes())
            assertNull(zip.nextEntry)
        }
    }

    @Test fun archiveRejectsDuplicateOrEmptyEntries() {
        val entry = BatchArchiveEntry(1, ReadyUploadFormat.JPG, byteArrayOf(1))
        assertThrows(IllegalArgumentException::class.java) { makeBatchArchive(listOf(entry, entry)) }
        assertThrows(IllegalArgumentException::class.java) { makeBatchArchive(emptyList()) }
        assertThrows(IllegalArgumentException::class.java) { makeBatchArchive(listOf(entry.copy(bytes = byteArrayOf()))) }
    }
}
