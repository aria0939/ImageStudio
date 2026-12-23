package com.t8rin.imagetoolbox.feature.weight_resize.domain

import org.junit.Assert.*
import org.junit.Test

class ReadyUploadRequirementsTest {
    private val request = ReadyUploadRequirements(800, 600, 500, ReadyUploadFormat.JPG)

    @Test fun fitPreservesAspectAndNeverUpscales() {
        assertEquals(800 to 400, request.fit(1600, 800))
        assertEquals(300 to 600, request.fit(800, 1600))
        assertEquals(320 to 240, request.fit(320, 240))
        assertEquals(1 to 600, request.fit(1, 100000))
    }

    @Test fun validatesActualDimensionsMimeAndByteLimit() {
        assertTrue(request.accepts(800, 600, 500 * 1024L, "image/jpeg"))
        assertFalse(request.accepts(801, 600, 1, "image/jpeg"))
        assertFalse(request.accepts(800, 601, 1, "image/jpeg"))
        assertFalse(request.accepts(800, 600, 500 * 1024L + 1, "image/jpeg"))
        assertFalse(request.accepts(800, 600, 1, "image/png"))
        assertFalse(request.accepts(0, 600, 1, "image/jpeg"))
        assertFalse(request.accepts(800, 600, 0, "image/jpeg"))
    }

    @Test fun rejectsInvalidRequirements() {
        assertFalse(request.copy(maxWidth = 0).valid)
        assertFalse(request.copy(maxHeight = 8193).valid)
        assertFalse(request.copy(maxKiB = 0).valid)
        assertFalse(request.copy(maxKiB = 10241).valid)
        assertTrue(request.copy(maxKiB = 10240).valid)
    }
}
