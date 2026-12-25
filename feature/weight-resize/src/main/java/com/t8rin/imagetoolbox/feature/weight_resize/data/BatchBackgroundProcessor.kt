/* SPDX-License-Identifier: Apache-2.0 */
package com.t8rin.imagetoolbox.feature.weight_resize.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.os.Build
import com.t8rin.imagetoolbox.core.data.image.utils.healAlpha
import com.t8rin.imagetoolbox.feature.weight_resize.domain.*
import com.t8rin.neural_tools.bgremover.BgRemover
import com.t8rin.neural_tools.bgremover.ViTMatte
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.ByteArrayOutputStream
import kotlin.math.min
import kotlin.math.roundToInt

internal fun BatchBackgroundModel.libType() = when(this) {
    BatchBackgroundModel.Balanced -> BgRemover.Type.U2NetP
    BatchBackgroundModel.Detail -> BgRemover.Type.ISNet
}

/** All work is local. Only one photo's source and matte are retained at a time. */
internal object BatchBackgroundProcessor {
    const val WORK_SIDE = 2048

    suspend fun cutout(source: Bitmap, config: BatchBackground): Bitmap {
        currentCoroutineContext().ensureActive()
        val model = config.model.libType()
        check(BgRemover.getRemover(model).checkModel()) { "Selected background model is not available" }
        val raw = BgRemover.removeBackground(source, model).getOrThrow()
        var result: Bitmap? = null
        try {
            currentCoroutineContext().ensureActive()
            // Reuse the app's edge-matting model when it is already installed; no silent download.
            val refined = if (ViTMatte.model.remainingBytes.value == 0L) {
                try { ViTMatte.refine(source,raw) }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { null }
            } else null
            result = refined ?: raw.healAlpha(source)
            return checkNotNull(result)
        } finally {
            if (raw !== source && raw !== result) raw.recycle()
        }
    }

    suspend fun subjectBounds(cutout: Bitmap): SubjectBounds? {
        val pixels = IntArray(cutout.width * cutout.height)
        cutout.getPixels(pixels,0,cutout.width,0,0,cutout.width,cutout.height)
        val context = currentCoroutineContext()
        // Preserve the actual soft alpha channel. Only the framing calculation uses a threshold.
        return BatchSubjectLayout.bounds(cutout.width, cutout.height) { x,y ->
            if (x==0 && y%32==0) context.ensureActive()
            Color.alpha(pixels[y*cutout.width+x])
        }
    }

    /** Exact requested dimensions, no independent rescaling at encode time. */
    suspend fun composite(cutout: Bitmap, recipe: BatchRecipe, background: Bitmap?, transform: SubjectTransform = SubjectTransform()): Bitmap {
        val width = recipe.requirements.maxWidth
        val height = recipe.requirements.maxHeight
        val config = recipe.background
        val bounds = subjectBounds(cutout) ?: throw IllegalArgumentException("No foreground subject detected")
        val place = BatchSubjectLayout.transformedPlacement(bounds,width,height,config.paddingPercent,transform)
        val out = Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(out)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
            when(config.mode) {
                BatchBackgroundMode.Transparent -> out.eraseColor(Color.TRANSPARENT)
                BatchBackgroundMode.Solid -> canvas.drawColor(config.color or 0xff000000.toInt())
                BatchBackgroundMode.Gradient -> {
                    paint.shader = LinearGradient(0f,0f,width.toFloat(),height.toFloat(),
                        config.color or 0xff000000.toInt(), config.endColor or 0xff000000.toInt(),Shader.TileMode.CLAMP)
                    canvas.drawRect(0f,0f,width.toFloat(),height.toFloat(),paint)
                    paint.shader = null
                }
                BatchBackgroundMode.Image -> {
                    requireNotNull(background)
                    canvas.drawColor(Color.WHITE)
                    val scale = maxOf(width.toFloat()/background.width,height.toFloat()/background.height)
                    val dw=background.width*scale
                    val dh=background.height*scale
                    canvas.drawBitmap(background,null,RectF((width-dw)/2,(height-dh)/2,(width+dw)/2,(height+dh)/2),paint)
                }
                BatchBackgroundMode.Off -> error("Background editing disabled")
            }
            canvas.drawBitmap(cutout,Rect(bounds.left,bounds.top,bounds.right,bounds.bottom),
                RectF(place.left,place.top,place.left+place.width,place.top+place.height),paint)
            out.setHasAlpha(config.mode==BatchBackgroundMode.Transparent)
            return out
        } catch (e: Throwable) {
            out.recycle()
            throw e
        }
    }

    /** Prefer best supported quality; if the user's byte limit cannot be met, fail instead of
     * returning a different canvas size for each photo. PNG is lossless with no quality shrink. */
    suspend fun encodeExact(bitmap: Bitmap, recipe: BatchRecipe): ByteArray? {
        val format = when(recipe.requirements.format) {
            ReadyUploadFormat.JPG -> Bitmap.CompressFormat.JPEG
            ReadyUploadFormat.PNG -> Bitmap.CompressFormat.PNG
            ReadyUploadFormat.WEBP -> if (Build.VERSION.SDK_INT>=30) Bitmap.CompressFormat.WEBP_LOSSY
                else @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP
        }
        fun encode(q:Int):ByteArray? = ByteArrayOutputStream().use { out ->
            if(bitmap.compress(format,q,out)) out.toByteArray() else null
        }
        val max=recipe.requirements.maxBytes
        val best=encode(100) ?: return null
        if(!recipe.limitFileSize || best.size<=max) return best
        if(recipe.requirements.format==ReadyUploadFormat.PNG) return null
        var low=1; var high=99; var accepted:ByteArray?=null
        while(low<=high){
            currentCoroutineContext().ensureActive()
            val q=(low+high)/2
            val bytes=encode(q) ?: return null
            if(bytes.size<=max){accepted=bytes;low=q+1}else high=q-1
        }
        return accepted
    }

    /** Draw a soft-edged stroke into the editable foreground; original source is immutable. */
    fun brush(source: Bitmap, current: Bitmap, points: List<Pair<Float,Float>>, radius: Float, erase: Boolean): Bitmap {
        require(points.isNotEmpty())
        val result=checkNotNull(current.copy(Bitmap.Config.ARGB_8888,true))
        val canvas=Canvas(result)
        val width=current.width.toFloat(); val height=current.height.toFloat()
        val path=Path().apply {
            val start=points.first(); moveTo(start.first*width,start.second*height)
            if(points.size==1) lineTo(start.first*width+.01f,start.second*height+.01f)
            else points.drop(1).forEach { lineTo(it.first*width,it.second*height) }
        }
        val stroke=Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style=Paint.Style.STROKE; strokeWidth=(radius*min(width,height)*2f).coerceAtLeast(2f)
            strokeCap=Paint.Cap.ROUND; strokeJoin=Paint.Join.ROUND
        }
        if(erase){
            stroke.xfermode=PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
            stroke.color=Color.BLACK
            canvas.drawPath(path,stroke)
        }else{
            val outline=Path()
            stroke.getFillPath(path,outline)
            canvas.save()
            canvas.clipPath(outline)
            canvas.drawBitmap(source,0f,0f,Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode=PorterDuffXfermode(PorterDuff.Mode.SRC)
            })
            canvas.restore()
        }
        return result
    }
}
