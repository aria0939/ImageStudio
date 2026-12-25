/* SPDX-License-Identifier: Apache-2.0 */
package com.t8rin.imagetoolbox.feature.resize_convert.presentation

import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Fit the two linked fields to the native maximum dimensions and pixel budget. */
internal fun lockedResizeDimensions(entered: Int, ratio: Double, isWidth: Boolean): Pair<Int, Int> {
    val safeRatio = ratio.takeIf { it.isFinite() && it > 0.0 } ?: 1.0
    val maxArea = ImageUtils.Dimens.MAX_IMAGE_SIZE.toDouble()
    val maxEntered = minOf(32768.0, 32768.0 / safeRatio, sqrt(maxArea / safeRatio))
        .toInt().coerceAtLeast(1)
    val first = entered.coerceIn(1, maxEntered)
    // Clamp rounding overshoot by one pixel if we are at the budget boundary.
    val maxOther = (ImageUtils.Dimens.MAX_IMAGE_SIZE / first).coerceIn(1, 32768)
    val second = (first * safeRatio).coerceIn(1.0, maxOther.toDouble()).roundToInt()
    return if (isWidth) first to second else second to first
}

/** Preserve framing and fit within a portrait or landscape 1080p frame. */
internal fun fit1080Dimensions(width: Int, height: Int): Pair<Int, Int>? {
    if (width <= 0 || height <= 0) return null
    val maxWidth = if (width >= height) 1920 else 1080
    val maxHeight = if (width >= height) 1080 else 1920
    val scale = minOf(maxWidth.toDouble() / width, maxHeight.toDouble() / height)
    return (width * scale).roundToInt().coerceAtLeast(1) to (height * scale).roundToInt().coerceAtLeast(1)
}
