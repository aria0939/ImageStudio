/* SPDX-License-Identifier: Apache-2.0 */
package com.t8rin.imagetoolbox.feature.crop.presentation.components

import kotlin.math.*

/** Pixel-space rectangle of a detected subject, right/bottom exclusive. */
internal data class CropSubjectBounds(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width get() = right - left
    val height get() = bottom - top
}

internal object CropAssistGeometry {
    /** Find a foreground alpha bounding box. Ignore low confidence mask pixels and tiny masks. */
    fun subjectBounds(alpha: IntArray, width: Int, height: Int): CropSubjectBounds? {
        require(width > 0 && height > 0 && alpha.size == width * height)
        var left = width; var top = height; var right = 0; var bottom = 0; var count = 0
        for (y in 0 until height) for (x in 0 until width) {
            if ((alpha[y * width + x] ushr 24) >= 160) {
                left = min(left, x); top = min(top, y); right = max(right, x + 1); bottom = max(bottom, y + 1); count++
            }
        }
        if (count < width * height * 0.008f || count > width * height * 0.95f || right <= left || bottom <= top) return null
        return CropSubjectBounds(left, top, right, bottom)
    }

    /** Pad the subject and fit the chosen aspect without clipping it; return null if impossible. */
    fun fitSubject(bounds: CropSubjectBounds, width: Int, height: Int, ratio: Float?): CropSubjectBounds? {
        if (width <= 0 || height <= 0 || bounds.width <= 0 || bounds.height <= 0) return null
        val padX = ceil(bounds.width * .09).toInt(); val padY = ceil(bounds.height * .09).toInt()
        val l = (bounds.left - padX).coerceIn(0, width); val t = (bounds.top - padY).coerceIn(0, height)
        val r = (bounds.right + padX).coerceIn(0, width); val b = (bounds.bottom + padY).coerceIn(0, height)
        var w = r - l; var h = b - t
        if (ratio != null && ratio.isFinite() && ratio > 0f) {
            if (w.toFloat() / h < ratio) w = ceil(h * ratio).toInt() else h = ceil(w / ratio).toInt()
        }
        if (w > width || h > height) return null
        val x = ((l + r - w) / 2).coerceIn(0, width - w)
        val y = ((t + b - h) / 2).coerceIn(0, height - h)
        if (x > bounds.left || y > bounds.top || x + w < bounds.right || y + h < bounds.bottom) return null
        return CropSubjectBounds(x, y, x + w, y + h)
    }

    /** Identify a dominant near-horizontal edge direction from a bounded luminance thumbnail.
     * This is a conservative suggestion, not an AI claim: reject ambiguous or weak directions.
     */
    fun horizonAngle(luma: FloatArray, width: Int, height: Int): Float? {
        require(width > 2 && height > 2 && luma.size == width * height)
        data class Edge(val x: Int, val y: Int, val strength: Float)
        val edges = ArrayList<Edge>()
        for (y in 1 until height - 1) for (x in 1 until width - 1) {
            val i = y * width + x
            val gx = luma[i + 1] - luma[i - 1]
            val gy = luma[i + width] - luma[i - width]
            if (abs(gy) < .14f || abs(gy) < abs(gx) * 1.15f) continue
            edges += Edge(x - width / 2, y, abs(gy))
        }
        if (edges.size < width * .35f) return null
        // Hough voting measures the alignment of an entire edge, not the quantized
        // local gradient of a small raster. Intercept is bucketed at two pixels.
        val pad = ceil(width * .28f).toInt() + 4
        val binCount = (height + pad * 2) / 2 + 3
        val scores = FloatArray(31)
        for (angle in -15..15) {
            val slope = tan(Math.toRadians(angle.toDouble())).toFloat()
            val bins = FloatArray(binCount)
            for (edge in edges) {
                val bin = ((edge.y - slope * edge.x + pad) / 2f).roundToInt()
                if (bin in bins.indices) bins[bin] += edge.strength
            }
            scores[angle + 15] = bins.indices.maxOf { i ->
                bins[i] + (bins.getOrNull(i - 1) ?: 0f) * .35f +
                    (bins.getOrNull(i + 1) ?: 0f) * .35f
            }
        }
        val best = scores.indices.maxByOrNull { scores[it] } ?: return null
        if (scores[best] < width * .35f) return null
        val competitor = scores.indices.filter { abs(it - best) > 4 }.maxOfOrNull { scores[it] } ?: 0f
        if (competitor > scores[best] * .83f) return null
        return if (abs(best - 15) <= 1) 0f else (best - 15).toFloat()
    }
}
