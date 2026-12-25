package com.t8rin.imagetoolbox.feature.weight_resize.domain

import org.junit.Assert.*
import org.junit.Test

class BatchSubjectLayoutTest {
    @Test fun heterogeneousSubjectsAreCenteredAndFitIdentically() {
        for (bounds in listOf(SubjectBounds(20,40,120,240), SubjectBounds(18,2,318,82))) {
            val p = BatchSubjectLayout.placement(bounds,1200,1200,8)
            assertEquals(600f,p.left+p.width/2,.01f)
            assertEquals(600f,p.top+p.height/2,.01f)
            assertEquals(1008f,maxOf(p.width,p.height),.02f)
            assertEquals(bounds.width.toFloat()/bounds.height,p.width/p.height,.001f)
        }
    }
    @Test fun emptyMatsAreRejectedAndSolidSubjectKeepsMargin() {
        assertNull(BatchSubjectLayout.bounds(100,100) { _,_ -> 0 })
        val b = BatchSubjectLayout.bounds(100,100) { x,y -> if (x in 30..69 && y in 20..79) 255 else 0 }
        assertEquals(SubjectBounds(28,18,72,82),b)
        val withSpecks=BatchSubjectLayout.bounds(100,100){x,y->if((x in 30..69&&y in 20..79)||(x==1&&y==1))255 else 0}
        assertEquals(b,withSpecks)
        assertNull(BatchSubjectLayout.bounds(100,100){_,_->255})
    }
    @Test fun legacyAndNewPresetsStayConfigOnly() {
        val legacy=BatchRecipe.decode("1|1200|1200|500|JPG|Resize,Grayscale")!!
        assertFalse(legacy.background.enabled)
        val next=legacy.copy(background=BatchBackground(BatchBackgroundMode.Image))
        assertEquals(next,BatchRecipe.decode(next.encode()))
        assertEquals(1200 to 1200,next.expectedSize(400,200))
        assertFalse(next.copy(background=BatchBackground(BatchBackgroundMode.Transparent)).valid)
        assertTrue(next.copy(requirements=next.requirements.copy(format=ReadyUploadFormat.PNG), background=BatchBackground(BatchBackgroundMode.Transparent)).valid)
    }
}
