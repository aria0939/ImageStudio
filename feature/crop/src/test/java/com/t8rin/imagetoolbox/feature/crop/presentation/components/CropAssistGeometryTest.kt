package com.t8rin.imagetoolbox.feature.crop.presentation.components

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class CropAssistGeometryTest {
    @Test fun maskBoundsIgnoreWeakAndEmptyPixels() {
        val w = 100; val h = 80
        val mask = IntArray(w * h)
        for (y in 20 until 50) for (x in 32 until 65) mask[y*w+x] = -1
        mask[0] = 0x30000000
        assertEquals(CropSubjectBounds(32,20,65,50), CropAssistGeometry.subjectBounds(mask,w,h))
        assertNull(CropAssistGeometry.subjectBounds(IntArray(w*h),w,h))
        assertNull(CropAssistGeometry.subjectBounds(IntArray(w*h){-1},w,h))
    }
    @Test fun subjectFitsSelectedAspectAndPreservesAllForeground() {
        val source = CropSubjectBounds(30,20,70,50)
        val crop = CropAssistGeometry.fitSubject(source,100,80,4f/5f)!!
        assertTrue(crop.left <= source.left && crop.top <= source.top)
        assertTrue(crop.right >= source.right && crop.bottom >= source.bottom)
        assertTrue(abs(crop.width.toFloat()/crop.height - .8f) < .03f)
        assertNull(CropAssistGeometry.fitSubject(CropSubjectBounds(0,0,100,80),100,80,1f))
    }
    @Test fun horizonDetectsHorizontalButRejectsUniformAndVertical() {
        val w=100; val h=100
        assertNull(CropAssistGeometry.horizonAngle(FloatArray(w*h){ .5f },w,h))
        assertNull(CropAssistGeometry.horizonAngle(FloatArray(w*h){ if (it % w < 50) 0f else 1f },w,h))
        val horizontal = FloatArray(w*h){ if(it / w < 50) 0f else 1f }
        assertEquals(0f, CropAssistGeometry.horizonAngle(horizontal,w,h)!!,1f)
        val tilted = FloatArray(w*h) { i -> if (i / w < 40 + (i % w)*.14f) 0f else 1f }
        assertEquals(8f, CropAssistGeometry.horizonAngle(tilted,w,h)!!,2f)
    }
}
