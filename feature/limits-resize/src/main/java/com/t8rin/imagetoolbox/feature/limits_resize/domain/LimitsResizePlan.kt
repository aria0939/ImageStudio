/* SPDX-License-Identifier: Apache-2.0 */
package com.t8rin.imagetoolbox.feature.limits_resize.domain

import com.t8rin.imagetoolbox.core.domain.model.IntegerSize

/** The same pixel dimensions are used for planning and the actual encoder. */
internal fun planLimitsResize(
    source: IntegerSize, width: Int, height: Int, type: LimitsResizeType
): IntegerSize? {
    if (source.width <= 0 || source.height <= 0) return null
    if (width <= 0 && height <= 0) return source
    val w = width.takeIf { it > 0 } ?: Int.MAX_VALUE
    val h = height.takeIf { it > 0 } ?: Int.MAX_VALUE
    val rotate = type.autoRotateLimitBox && source.aspectRatio < 1f
    val lw = if (rotate) h else w
    val lh = if (rotate) w else h
    val ratio = source.aspectRatio
    val boxRatio = lw / lh.toFloat()
    fun size(w: Int, h: Int) = IntegerSize(w.coerceAtLeast(1), h.coerceAtLeast(1))
    if (source.width > lw || source.height > lh) return when {
        ratio > boxRatio -> size(lw, (lw / ratio).toInt())
        ratio < boxRatio -> size((lh * ratio).toInt(), lh)
        else -> size(lw, lh)
    }
    return when (type) {
        is LimitsResizeType.Recode -> source
        is LimitsResizeType.Skip -> null
        is LimitsResizeType.Zoom -> when {
            lh == Int.MAX_VALUE -> size(lw, (lw / ratio).toInt())
            lw == Int.MAX_VALUE -> size((lh * ratio).toInt(), lh)
            else -> {
                val factor = minOf(lw.toDouble() / source.width, lh.toDouble() / source.height)
                size((source.width * factor).toInt(), (source.height * factor).toInt())
            }
        }
    }
}
