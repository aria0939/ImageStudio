/* SPDX-License-Identifier: Apache-2.0 */
package com.t8rin.imagetoolbox.core.domain.utils

import java.util.Locale

/** Display-only translations. Never use these labels for MIME types, filenames, persisted
 * settings, serialization or codec lookup. Unrecognized user-supplied values pass through. */
fun String.localizedFormatLabel(locale: Locale = Locale.getDefault()): String {
    if (locale.language != "fa") return this
    val translated = when (this) {
        "JPG", "JPEG" -> "جی‌پگ"
        "MozJPEG" -> "موز جی‌پگ"
        "Jpegli" -> "جی‌پگ‌لی"
        "Jhm17" -> "جی‌اچ‌ام ۱۷"
        "PNG" -> "پی‌ان‌جی"
        "PNG Lossless" -> "پی‌ان‌جی بدون اتلاف"
        "PNG Lossy" -> "پی‌ان‌جی با اتلاف"
        "OxiPNG" -> "اکسی پی‌ان‌جی"
        "ImageQuant" -> "کوانتیزهٔ تصویر"
        "WEBP", "WebP" -> "وب‌پی"
        "WEBP Lossless" -> "وب‌پی بدون اتلاف"
        "WEBP Lossy" -> "وب‌پی با اتلاف"
        "BMP" -> "بی‌ام‌پی"
        "AVIF" -> "ای‌وی‌آی‌اف"
        "AV1 Lossless" -> "ای‌وی‌وان بدون اتلاف"
        "AV1 Lossy" -> "ای‌وی‌وان با اتلاف"
        "AV2 Lossless" -> "ای‌وی‌دو بدون اتلاف"
        "AV2 Lossy" -> "ای‌وی‌دو با اتلاف"
        "HEIC" -> "هِیک"
        "HEIC Lossless" -> "هِیک بدون اتلاف"
        "HEIC Lossy" -> "هِیک با اتلاف"
        "HEIF Lossless" -> "هیف بدون اتلاف"
        "HEIF Lossy" -> "هیف با اتلاف"
        "VVC Lossless" -> "وی‌وی‌سی بدون اتلاف"
        "VVC Lossy" -> "وی‌وی‌سی با اتلاف"
        "JXL" -> "جی‌ایکس‌ال"
        "JXL Lossless" -> "جی‌ایکس‌ال بدون اتلاف"
        "JXL Lossy" -> "جی‌ایکس‌ال با اتلاف"
        "Jixel Lossless" -> "جیکسل بدون اتلاف"
        "Jixel Lossy" -> "جیکسل با اتلاف"
        "JPEG 2000" -> "جی‌پگ ۲۰۰۰"
        "JP2" -> "جی‌پی۲"
        "J2K" -> "جی۲کی"
        "TIFF", "TIF" -> "تیف"
        "QOI" -> "کیو‌اُ‌آی"
        "ICO" -> "آیکون"
        "GIF" -> "گیف"
        "APNG" -> "پی‌ان‌جی متحرک"
        "SVG" -> "اس‌وی‌جی"
        "PDF" -> "پی‌دی‌اف"
        "ZIP" -> "زیپ"
        "Image Studio", "ImageStudio" -> "ایمیج استودیو"
        "px" -> "پیکسل"
        "KB", "kB" -> "کیلوبایت"
        "MB" -> "مگابایت"
        "GB" -> "گیگابایت"
        else -> this
    }
    return translated
}

fun String.localizedPixelUnit(locale: Locale = Locale.getDefault()): String =
    if (locale.language == "fa" && endsWith(" px")) removeSuffix(" px") + " پیکسل" else this
