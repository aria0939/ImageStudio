/* SPDX-License-Identifier: Apache-2.0 */
package com.t8rin.imagetoolbox.feature.weight_resize.domain

import kotlin.math.ceil
import kotlin.math.roundToInt

/** Geometry is independent of Android bitmaps so heterogeneous photos can be tested exactly. */
data class SubjectBounds(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    val width get() = right - left
    val height get() = bottom - top
}
data class SubjectPlacement(val left: Float, val top: Float, val width: Float, val height: Float)

data class SubjectTransform(val scale: Float = 1f, val centerX: Float = .5f, val centerY: Float = .5f)

object BatchSubjectLayout {
    fun transformedPlacement(bounds: SubjectBounds, width: Int, height: Int, paddingPercent: Int,
                             transform: SubjectTransform): SubjectPlacement {
        val base = placement(bounds, width, height, paddingPercent)
        val maxScale = minOf(width / base.width, height / base.height)
        val factor = transform.scale.coerceIn(.2f, maxScale)
        val dw = base.width * factor
        val dh = base.height * factor
        val x = (transform.centerX * width - dw / 2f).coerceIn(0f, (width - dw).coerceAtLeast(0f))
        val y = (transform.centerY * height - dh / 2f).coerceIn(0f, (height - dh).coerceAtLeast(0f))
        return SubjectPlacement(x, y, dw, dh)
    }

    /** Anchor the pinch at the fingers and normalize drag to the output canvas. */
    fun gesture(bounds: SubjectBounds, width: Int, height: Int, paddingPercent: Int,
                current: SubjectTransform, anchorX: Float, anchorY: Float,
                deltaX: Float, deltaY: Float, zoom: Float): SubjectTransform {
        val base = placement(bounds, width, height, paddingPercent)
        val old = transformedPlacement(bounds,width,height,paddingPercent,current)
        val nextScale = (old.width / base.width * zoom).coerceIn(.2f,minOf(width/base.width,height/base.height))
        val ratio = nextScale / (old.width/base.width)
        val cx = anchorX + ((old.left + old.width/2f)/width - anchorX)*ratio + deltaX
        val cy = anchorY + ((old.top + old.height/2f)/height - anchorY)*ratio + deltaY
        val next = transformedPlacement(bounds,width,height,paddingPercent,SubjectTransform(nextScale,cx,cy))
        return SubjectTransform(nextScale,(next.left+next.width/2f)/width,(next.top+next.height/2f)/height)
    }

    /** Ignore isolated faint pixels while retaining real fine edges within a small safety margin. */
    fun bounds(width: Int, height: Int, alphaAt: (Int, Int) -> Int): SubjectBounds? {
        require(width > 0 && height > 0)
        val rows = IntArray(height)
        val cols = IntArray(width)
        var strong = 0L
        for (y in 0 until height) for (x in 0 until width) {
            if (alphaAt(x,y) >= 128) {
                rows[y]++; cols[x]++; strong++
            }
        }
        // Reject an empty/near-empty segmentation rather than silently exporting a blank photo.
        if (strong < maxOf(4L, width.toLong() * height / 2000) || strong > width.toLong()*height*.995) return null
        // Discard only very sparse outliers from the framing bounds (not the matte).
        val rowThreshold = maxOf(1, ceil(width * .002).toInt())
        val colThreshold = maxOf(1, ceil(height * .002).toInt())
        fun edge(projection: IntArray, threshold: Int, reverse: Boolean): Int {
            var accumulated=0L
            val cutoff=(strong*.003).toLong().coerceAtLeast(1L)
            val indices=if(reverse) projection.indices.reversed() else projection.indices
            for(i in indices) {
                accumulated+=projection[i]
                if(projection[i]>=threshold&&accumulated>=cutoff)return i
            }
            return -1
        }
        var left = edge(cols,colThreshold,false)
        var right = edge(cols,colThreshold,true)
        var top = edge(rows,rowThreshold,false)
        var bottom = edge(rows,rowThreshold,true)
        if (left < 0 || top < 0 || right < left || bottom < top) return null
        val safety = maxOf(2, (maxOf(right-left+1,bottom-top+1)*.025).roundToInt())
        left = (left-safety).coerceAtLeast(0)
        top = (top-safety).coerceAtLeast(0)
        right = (right+safety+1).coerceAtMost(width)
        bottom = (bottom+safety+1).coerceAtMost(height)
        return SubjectBounds(left,top,right,bottom)
    }

    /** All products use one exact canvas, identical relative padding, aspect preserved, no stretch. */
    fun placement(bounds: SubjectBounds, width: Int, height: Int, paddingPercent: Int): SubjectPlacement {
        require(bounds.width > 0 && bounds.height > 0 && width > 0 && height > 0 && paddingPercent in 0..30)
        val availableW = width * (1f - 2f * paddingPercent / 100f)
        val availableH = height * (1f - 2f * paddingPercent / 100f)
        val scale = minOf(availableW / bounds.width, availableH / bounds.height)
        val dw = bounds.width * scale
        val dh = bounds.height * scale
        return SubjectPlacement((width-dw)/2f, (height-dh)/2f, dw, dh)
    }
}
