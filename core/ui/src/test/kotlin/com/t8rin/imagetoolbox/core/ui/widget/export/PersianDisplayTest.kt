package com.t8rin.imagetoolbox.core.ui.widget.export

import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.utils.localizedFormatLabel
import com.t8rin.imagetoolbox.core.domain.utils.localizedPixelUnit
import com.t8rin.imagetoolbox.core.domain.utils.humanFileSize
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test

class PersianDisplayTest {
    private val fa = Locale.forLanguageTag("fa-IR")
    @Test fun localizedLabelsKeepCodecIdentifiersInvariant() {
        assertEquals("جی‌پگ", ImageFormat.Jpg.title.localizedFormatLabel(fa))
        assertEquals("JPG", ImageFormat.Jpg.title)
        assertEquals("jpg", ImageFormat.Jpg.extension)
        assertEquals("PNG Lossless", ImageFormat.Png.Lossless.title.localizedFormatLabel(Locale.US))
        assertEquals("پی‌ان‌جی بدون اتلاف", ImageFormat.Png.Lossless.title.localizedFormatLabel(fa))
        assertEquals("زیپ", "ZIP".localizedFormatLabel(fa))
        assertEquals("photo.jpg", "photo.jpg".localizedFormatLabel(fa))
        assertEquals("1200 × 1200 پیکسل", "1200 × 1200 px".localizedPixelUnit(fa))
    }
    @Test fun localizedByteUnits() {
        val old = Locale.getDefault()
        try {
            Locale.setDefault(fa)
            assertTrue(humanFileSize(1024).endsWith("کیلوبایت"))
            assertTrue(humanFileSize(512).endsWith("بایت"))
            Locale.setDefault(Locale.US)
            assertTrue(humanFileSize(1024).endsWith("kB"))
        } finally { Locale.setDefault(old) }
    }
}
