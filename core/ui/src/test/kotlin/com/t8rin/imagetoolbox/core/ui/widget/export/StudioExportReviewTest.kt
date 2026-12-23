package com.t8rin.imagetoolbox.core.ui.widget.export

import org.junit.Assert.*
import org.junit.Test

class StudioExportReviewTest {
    @Test fun safeNameIsOnlyAFileNameSuggestion() {
        assertEquals("studio image", studioExportBaseName(" studio image "))
        assertEquals("تصویر", studioExportBaseName("تصویر"))
        assertNull(studioExportBaseName("../photo"))
        assertNull(studioExportBaseName("folder\\photo"))
        assertNull(studioExportBaseName("a\u0000b"))
        assertNull(studioExportBaseName(".."))
        assertNull(studioExportBaseName("a".repeat(65)))
    }

    @Test fun actualFactsRequirePositiveBytesAndCompleteDimensions() {
        assertTrue(StudioExportFacts(10, "ZIP").valid)
        assertTrue(StudioExportFacts(10, "PNG", 20, 30).valid)
        assertFalse(StudioExportFacts(0, "PNG", 20, 30).valid)
        assertFalse(StudioExportFacts(10, "PNG", 20, null).valid)
        assertFalse(StudioExportFacts(10, "PNG", 0, 30).valid)
    }
}
