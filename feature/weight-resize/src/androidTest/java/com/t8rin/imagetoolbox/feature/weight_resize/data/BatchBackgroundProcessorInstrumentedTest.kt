package com.t8rin.imagetoolbox.feature.weight_resize.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.t8rin.imagetoolbox.feature.weight_resize.domain.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BatchBackgroundProcessorInstrumentedTest {
    private fun subject():Bitmap = Bitmap.createBitmap(100,160,Bitmap.Config.ARGB_8888).also {
        it.eraseColor(Color.TRANSPARENT)
        Canvas(it).drawRect(10f,55f,55f,125f,Paint().apply{color=Color.RED})
    }

    private fun recipe(mode:BatchBackgroundMode,format:ReadyUploadFormat=ReadyUploadFormat.PNG) =
        BatchRecipe(ReadyUploadRequirements(300,300,500,format),emptyList(),
            BatchBackground(mode,Color.WHITE,Color.BLUE,paddingPercent=8))

    @Test fun allBackgroundModesUseIdenticalCanvasAndPreserveAlpha() = runBlocking {
        val fg=subject()
        val bg=Bitmap.createBitmap(60,40,Bitmap.Config.ARGB_8888).apply{eraseColor(Color.GREEN)}
        try {
            for(mode in listOf(BatchBackgroundMode.Transparent,BatchBackgroundMode.Solid,BatchBackgroundMode.Gradient,BatchBackgroundMode.Image)){
                val output=BatchBackgroundProcessor.composite(fg,recipe(mode),if(mode==BatchBackgroundMode.Image)bg else null)
                try {
                    assertEquals(300,output.width);assertEquals(300,output.height)
                    assertTrue(Color.red(output.getPixel(150,150))>220)
                    when(mode){
                        BatchBackgroundMode.Transparent->assertEquals(0,Color.alpha(output.getPixel(0,0)))
                        BatchBackgroundMode.Solid->assertEquals(Color.WHITE,output.getPixel(0,0))
                        BatchBackgroundMode.Gradient->{assertTrue(Color.red(output.getPixel(0,0))>240);assertTrue(Color.blue(output.getPixel(299,299))>240)}
                        BatchBackgroundMode.Image->assertEquals(Color.GREEN,output.getPixel(0,0))
                        else->error("unexpected")
                    }
                    val bytes=BatchBackgroundProcessor.encodeExact(output,recipe(mode))!!
                    val decoded=android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.size)!!
                    assertEquals(300,decoded.width);assertEquals(300,decoded.height)
                    if(mode==BatchBackgroundMode.Transparent)assertEquals(0,Color.alpha(decoded.getPixel(0,0)))
                    decoded.recycle()
                }finally{output.recycle()}
            }
        }finally{fg.recycle();bg.recycle()}
    }

    @Test fun brushErasesAndRestoresWithoutMutatingSource(){
        val original=Bitmap.createBitmap(100,160,Bitmap.Config.ARGB_8888).apply{eraseColor(Color.RED)}
        val foreground=subject()
        val erased=BatchBackgroundProcessor.brush(original,foreground,listOf(.30f to .58f),.10f,true)
        assertEquals(0,Color.alpha(erased.getPixel(30,93)))
        assertEquals(Color.RED,foreground.getPixel(30,93))
        val restored=BatchBackgroundProcessor.brush(original,erased,listOf(.30f to .58f),.10f,false)
        assertEquals(Color.RED,restored.getPixel(30,93))
        assertEquals(Color.RED,original.getPixel(30,93))
        original.recycle();foreground.recycle();erased.recycle();restored.recycle()
    }

    @Test fun transformedSubjectMatchesFinalCanvasAndLimitIsOptional() = runBlocking {
        val fg=subject()
        val cfg=recipe(BatchBackgroundMode.Transparent)
        val changed=BatchBackgroundProcessor.composite(fg,cfg,null,SubjectTransform(.5f,.75f,.30f))
        try {
            assertEquals(300,changed.width);assertEquals(300,changed.height)
            assertTrue(Color.alpha(changed.getPixel(225,90))>220)
            assertEquals(0,Color.alpha(changed.getPixel(150,150)))
            val noise=Bitmap.createBitmap(300,300,Bitmap.Config.ARGB_8888)
            val random=java.util.Random(42)
            val pixels=IntArray(90000){random.nextInt() or 0xff000000.toInt()}
            noise.setPixels(pixels,0,300,0,0,300,300)
            try {
                val strict=cfg.copy(requirements=cfg.requirements.copy(maxKiB=1))
                assertNull(BatchBackgroundProcessor.encodeExact(noise,strict))
                val bytes=BatchBackgroundProcessor.encodeExact(noise,strict.copy(limitFileSize=false))!!
                assertTrue(bytes.size>32768)
                val decoded=android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.size)!!
                assertEquals(300,decoded.width);assertEquals(300,decoded.height)
                assertEquals(noise.getPixel(111,111),decoded.getPixel(111,111))
                decoded.recycle()
            } finally {noise.recycle()}
        }finally{fg.recycle();changed.recycle()}
    }
}
