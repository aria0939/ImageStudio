package com.t8rin.imagetoolbox.core.data.saving.io

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VerifiedReadbackTest {
    private val reviewed = ByteArray(17001) { (it * 31).toByte() }
    @Test fun exactReadbackAcrossChunks() {
        assertTrue(reviewed.inputStream().matchesReviewedBytes(reviewed))
    }
    @Test fun rejectsTruncatedOrExtendedFiles() {
        assertFalse(reviewed.copyOf(reviewed.size - 1).inputStream().matchesReviewedBytes(reviewed))
        assertFalse(reviewed.copyOf(reviewed.size + 1).inputStream().matchesReviewedBytes(reviewed))
    }
    @Test fun rejectsCorruptedFileEvenAtSameLength() {
        val changed = reviewed.copyOf().apply { this[9000] = (this[9000].toInt() xor 1).toByte() }
        assertFalse(changed.inputStream().matchesReviewedBytes(reviewed))
    }
}
