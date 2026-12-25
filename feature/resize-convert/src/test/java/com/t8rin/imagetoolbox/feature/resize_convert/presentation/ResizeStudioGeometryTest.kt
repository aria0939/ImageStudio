/* SPDX-License-Identifier: Apache-2.0 */
package com.t8rin.imagetoolbox.feature.resize_convert.presentation

import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils
import org.junit.Assert.*
import org.junit.Test

class ResizeStudioGeometryTest {
    @Test fun preservesPortraitAndLandscape() {
        assertEquals(1920 to 1080, fit1080Dimensions(3840, 2160))
        assertEquals(1080 to 1920, fit1080Dimensions(2160, 3840))
        assertEquals(1080 to 1080, fit1080Dimensions(3000, 3000))
        assertNull(fit1080Dimensions(0, 500))
    }

    @Test fun linkedDimensionsKeepRatioAndRespectLimits() {
        assertEquals(1000 to 750, lockedResizeDimensions(1000, .75, true))
        assertEquals(1000 to 750, lockedResizeDimensions(750, 4.0 / 3.0, false))
        val (w,h) = lockedResizeDimensions(32768, 1.0, true)
        assertTrue(w.toLong() * h <= ImageUtils.Dimens.MAX_IMAGE_SIZE)
        assertEquals(w,h)
    }
}
