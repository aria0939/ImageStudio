package com.t8rin.imagetoolbox.feature.weight_resize.presentation.screenLogic

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import com.arkivanov.decompose.ComponentContext
import com.arkivanov.essenty.lifecycle.doOnDestroy
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.image.ImageTransformer
import com.t8rin.imagetoolbox.core.domain.image.model.ImageScaleMode
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveResult
import com.t8rin.imagetoolbox.core.filters.domain.FilterProvider
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.presentation.model.createUiFilter
import com.t8rin.imagetoolbox.core.ui.utils.BaseComponent
import com.t8rin.imagetoolbox.feature.weight_resize.domain.BatchRecipe
import com.t8rin.imagetoolbox.feature.weight_resize.domain.BatchStep
import com.t8rin.imagetoolbox.feature.weight_resize.domain.BatchBackgroundModel
import com.t8rin.imagetoolbox.feature.weight_resize.domain.BatchBackgroundMode
import com.t8rin.imagetoolbox.feature.weight_resize.data.BatchBackgroundProcessor
import com.t8rin.imagetoolbox.feature.weight_resize.data.libType
import com.t8rin.neural_tools.bgremover.BgRemover
import kotlinx.coroutines.flow.collect
import com.t8rin.imagetoolbox.feature.weight_resize.domain.makeBatchFileArchive
import com.t8rin.imagetoolbox.feature.weight_resize.domain.SubjectTransform
import com.t8rin.imagetoolbox.feature.weight_resize.domain.SubjectBounds
import com.t8rin.imagetoolbox.feature.weight_resize.domain.WeightImageScaler
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

class BatchStudioComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted initialUris: List<Uri>?,
    @Assisted val onGoBack: () -> Unit,
    private val imageGetter: ImageGetter<Bitmap>,
    private val imageTransformer: ImageTransformer<Bitmap>,
    private val imageScaler: WeightImageScaler<Bitmap>,
    private val filterProvider: FilterProvider<Bitmap>,
    private val fileController: FileController,
    @ApplicationContext private val appContext: Context,
    dispatchersHolder: DispatchersHolder
) : BaseComponent(dispatchersHolder, componentContext) {

    enum class Status { Setup, Processing, Finished, Cancelled, PreparingArchive, Destination, Saving, Saved, SaveFailed }
    enum class Failure { DecodeOrProcessing, InputLimit, OutputLimit, Validation, Background, ExactSizeLimit }
    data class RefineDraft(val index: Int, val original: Bitmap, val cutout: Bitmap,
        val bounds: SubjectBounds?, val transform: SubjectTransform, val backgroundPreview: Bitmap?,
        val positionFirst: Boolean, val undo: Bitmap? = null, val undoBounds: SubjectBounds? = null)
    private val _backgroundUri = mutableStateOf<Uri?>(null)
    val backgroundUri by _backgroundUri
    private var recipeBackgroundUri: Uri? = null
    private val correctedMasks = mutableMapOf<Int, File>()
    private val transforms = mutableMapOf<Int,SubjectTransform>()
    private val cacheDirectory = File(appContext.cacheDir, "studio-batch-" + java.util.UUID.randomUUID()).apply { mkdirs() }
    private fun cacheFile(suffix: String) = File.createTempFile("prepared-",suffix,cacheDirectory)
    private fun discardArchive() { _preparedArchive.value?.delete(); _preparedArchive.value=null }
    private fun discardResults() { results.forEach { it.file?.delete() }; _results.value=emptyList() }
    private fun persistResult(index: Int, bytes: ByteArray, width: Int, height: Int, suffix: String): Result {
        val file=cacheFile("."+suffix)
        try { file.writeBytes(bytes); check(file.length()==bytes.size.toLong()); return Result(index,file,width,height) }
        catch(e: Throwable){file.delete();throw e}
    }
    private fun clearMasks() { correctedMasks.values.forEach { it.delete() }; correctedMasks.clear(); transforms.clear() }
    init { doOnDestroy { clearMasks(); cacheDirectory.deleteRecursively() } }
    private val _detailReady = mutableStateOf(false)
    val detailReady by _detailReady
    private val _modelDownload = mutableStateOf<Float?>(null)
    val modelDownload by _modelDownload
    private val _modelError = mutableStateOf(false)
    val modelError by _modelError
    private var modelWork: Job? = null
    private val _refine = mutableStateOf<RefineDraft?>(null)
    val refine by _refine
    private val _refineBusy = mutableStateOf(false)
    val refineBusy by _refineBusy
    private val _refineError = mutableStateOf(false)
    val refineError by _refineError
    fun chooseBackground(uri: Uri?) {
        if (busy) return
        _backgroundUri.value = uri?.takeUnless { it == Uri.EMPTY }
        invalidate()
    }
    fun checkDetailModel() {
        componentScope.launch {
            _detailReady.value = withContext(defaultDispatcher) {
                runCatching { BgRemover.getRemover(BatchBackgroundModel.Detail.libType()).checkModel() }.getOrDefault(false)
            }
        }
    }
    fun downloadDetailModel() {
        if (busy || modelDownload != null || detailReady) return
        _modelError.value = false
        _modelDownload.value = 0f
        modelWork = componentScope.launch {
            try {
                BgRemover.downloadModel(BatchBackgroundModel.Detail.libType()).collect { _modelDownload.value = it.currentPercent.coerceIn(0f,1f) }
                _detailReady.value = withContext(defaultDispatcher) { BgRemover.getRemover(BatchBackgroundModel.Detail.libType()).checkModel() }
                _modelError.value = !detailReady
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { _modelError.value = true }
            finally { _modelDownload.value = null }
        }
    }
    fun cancelModelDownload() { modelWork?.cancel() }
    data class Result(
        val index: Int,
        val file: File? = null,
        val width: Int = 0,
        val height: Int = 0,
        val failure: Failure? = null
    ) {
        val verified: Boolean get() = file != null && failure == null
    }

    private val initial = initialUris.orEmpty().distinct()
    private val _sources = mutableStateOf(initial.takeIf { it.size <= BatchRecipe.MAX_IMAGES }.orEmpty())
    val sources by _sources
    private val _selectionRejected = mutableStateOf(initial.size > BatchRecipe.MAX_IMAGES)
    val selectionRejected by _selectionRejected
    private val _results = mutableStateOf<List<Result>>(emptyList())
    val results by _results
    private val _status = mutableStateOf(Status.Setup)
    val status by _status
    private val _recipe = mutableStateOf<BatchRecipe?>(null)
    val recipe by _recipe
    private var work: Job? = null
    private var previousStatus = Status.Finished
    private var pendingIndividual: Int? = null
    private val _savedIndividuals = mutableStateOf<Set<Int>>(emptySet())
    val savedIndividuals by _savedIndividuals
    private val _archiveSaved = mutableStateOf(false)
    val archiveSaved by _archiveSaved
    private val _preparedArchive = mutableStateOf<File?>(null)
    val preparedArchiveSize: Long? get() = _preparedArchive.value?.length()
    private var archiveBuildStatus = Status.Finished

    suspend fun sourceBytes(snapshot: List<Uri>): Long? = withContext(defaultDispatcher) {
        val sizes = snapshot.map { fileController.getSize(it.toString()) }
        if (sizes.any { it == null }) null else sizes.filterNotNull().sum()
    }


    val busy: Boolean get() = status in listOf(Status.Processing, Status.PreparingArchive, Status.Destination, Status.Saving) || modelDownload != null || refineBusy

    fun choose(uris: List<Uri>) {
        if (busy) return
        val unique = uris.filter { it != Uri.EMPTY }.distinct()
        _selectionRejected.value = unique.size > BatchRecipe.MAX_IMAGES
        if (_selectionRejected.value) return
        _sources.value = unique
        invalidate()
    }

    fun move(index: Int, direction: Int) {
        if (busy || index !in sources.indices || index + direction !in sources.indices) return
        _sources.value = sources.toMutableList().apply { add(index + direction, removeAt(index)) }
        invalidate()
    }

    fun remove(index: Int) {
        if (busy || index !in sources.indices) return
        _sources.value = sources.toMutableList().apply { removeAt(index) }
        invalidate()
    }

    fun invalidate() {
        if (busy) return
        discardResults()
        _recipe.value = null
        recipeBackgroundUri = null
        clearMasks()
        _refine.value = null
        _refineError.value = false
        _savedIndividuals.value = emptySet()
        _archiveSaved.value = false
        discardArchive()
        _status.value = Status.Setup
    }

    fun process(value: BatchRecipe) {
        if (busy || !value.valid || sources.isEmpty() ||
            (value.background.mode == BatchBackgroundMode.Image && backgroundUri == null) ||
            (value.background.enabled && value.background.model == BatchBackgroundModel.Detail && !detailReady)) return
        val snapshot = sources.toList()
        val recipeSnapshot = value.copy(steps = value.steps.toList())
        _recipe.value = recipeSnapshot
        recipeBackgroundUri = backgroundUri
        clearMasks()
        _refine.value = null
        _refineError.value = false
        discardResults()
        _savedIndividuals.value = emptySet()
        _archiveSaved.value = false
        discardArchive()
        _status.value = Status.Processing
        work = componentScope.launch {
            var sharedBackground: Bitmap? = null
            var finishStatus=Status.Finished
            try {
                if (recipeSnapshot.background.mode == BatchBackgroundMode.Image) {
                    sharedBackground = withContext(defaultDispatcher) { loadBackground(recipeBackgroundUri) }
                    if (sharedBackground == null) {
                        _results.value = snapshot.indices.map { Result(it+1, failure=Failure.Background) }
                        return@launch
                    }
                }
                for ((i, uri) in snapshot.withIndex()) {
                    val result = try {
                        withContext(defaultDispatcher) { prepareOne(i + 1, uri, recipeSnapshot, sharedBackground) }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: OutOfMemoryError) {
                        Result(i + 1, failure = Failure.InputLimit)
                    } catch (_: Exception) {
                        Result(i + 1, failure = Failure.DecodeOrProcessing)
                    }
                    _results.value = results + result
                }
            } catch (cancelled: CancellationException) {
                finishStatus=Status.Cancelled
                throw cancelled
            } catch (_: Exception) {
                _results.value = snapshot.indices.map { i -> results.firstOrNull { it.index == i+1 } ?: Result(i+1, failure=Failure.Background) }
            } catch (_: OutOfMemoryError) {
                _results.value = snapshot.indices.map { i -> results.firstOrNull { it.index == i+1 } ?: Result(i+1, failure=Failure.InputLimit) }
            } finally {
                sharedBackground?.recycle()
                if (recipeSnapshot.background.enabled) withContext(kotlinx.coroutines.NonCancellable + defaultDispatcher) {
                    runCatching { BgRemover.getRemover(recipeSnapshot.background.model.libType()).close() }
                }
                _status.value=finishStatus
            }
        }
    }

    private suspend fun loadBackground(uri: Uri?): Bitmap? = uri?.let {
        imageGetter.getImage(it.toString() as Any, size = BatchBackgroundProcessor.WORK_SIDE)
            ?.copy(Bitmap.Config.ARGB_8888, false)
    }

    private suspend fun prepareForeground(uri: Uri, recipe: BatchRecipe, cached: File? = null): Pair<Bitmap,Bitmap> {
        val original = imageGetter.getImage(uri.toString())?.image ?: error("Unable to decode image")
        require(original.width.toLong()*original.height <= BatchRecipe.MAX_PIXELS)
        // Keep the segmentation input bounded independently from the output canvas.
        val ratio = minOf(1f, BatchBackgroundProcessor.WORK_SIDE.toFloat()/maxOf(original.width,original.height))
        val scaled = if(ratio < 1f) Bitmap.createScaledBitmap(original,
            (original.width*ratio).toInt().coerceAtLeast(1),(original.height*ratio).toInt().coerceAtLeast(1),true) else original
        var source = checkNotNull(scaled.copy(Bitmap.Config.ARGB_8888,false))
        if(scaled !== original) scaled.recycle()
        try {
            for(step in recipe.steps) {
                kotlinx.coroutines.currentCoroutineContext().ensureActive()
                val next = when(step) {
                    BatchStep.Resize -> {
                        val (w,h) = recipe.requirements.fit(source.width,source.height)
                        if (w == source.width && h == source.height) source else
                            imageScaler.scaleImage(source,w,h,imageScaleMode=ImageScaleMode.Default)
                    }
                    BatchStep.Rotate90 -> imageTransformer.rotate(source,90f)
                    BatchStep.Rotate180 -> imageTransformer.rotate(source,180f)
                    BatchStep.Rotate270 -> imageTransformer.rotate(source,270f)
                    BatchStep.Grayscale -> {
                        val filter=createUiFilter(Filter.Grayscale::class)
                        checkNotNull(imageTransformer.transform(source,listOf(filterProvider.filterToTransformation(filter))))
                    }
                }
                if(next !== source) { source.recycle(); source=next }
            }
            val restored=cached?.let { BitmapFactory.decodeFile(it.absolutePath) }
            val cutout=if(restored!=null&&restored.width==source.width&&restored.height==source.height) restored
                else { restored?.recycle(); BatchBackgroundProcessor.cutout(source,recipe.background) }
            return source to cutout
        } catch(e: Throwable) {
            source.recycle()
            throw e
        }
    }

    private suspend fun prepareBackgroundOne(index: Int, uri: Uri, recipe: BatchRecipe, sharedBackground: Bitmap?): Result {
        val (source,cutout) = try { prepareForeground(uri,recipe) }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { return Result(index,failure=Failure.Background) }
        return try {
            encodeComposite(index,cutout,recipe,sharedBackground)
        } finally {
            if(cutout !== source) cutout.recycle()
            source.recycle()
        }
    }

    private suspend fun encodeComposite(index: Int, cutout: Bitmap, recipe: BatchRecipe, sharedBackground: Bitmap?, transform: SubjectTransform=SubjectTransform()): Result {
        val composite = try { BatchBackgroundProcessor.composite(cutout,recipe,sharedBackground,transform) }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { return Result(index,failure=Failure.Background) }
        try {
            val bytes=BatchBackgroundProcessor.encodeExact(composite,recipe) ?: return Result(index,failure=Failure.ExactSizeLimit)
            val bounds=BitmapFactory.Options().apply { inJustDecodeBounds=true }
            BitmapFactory.decodeByteArray(bytes,0,bytes.size,bounds)
            if(bounds.outWidth!=recipe.requirements.maxWidth || bounds.outHeight!=recipe.requirements.maxHeight ||
                bounds.outMimeType!=recipe.requirements.format.mime || bytes.isEmpty() || (recipe.limitFileSize && bytes.size.toLong()>recipe.requirements.maxBytes))
                return Result(index,failure=Failure.Validation)
            return persistResult(index,bytes,bounds.outWidth,bounds.outHeight,recipe.requirements.format.engine.extension)
        } finally { composite.recycle() }
    }

    fun openRefine(index: Int, positionFirst: Boolean = false) {
        val snapshot=recipe ?: return
        if(busy || !snapshot.background.enabled || index !in 1..sources.size) return
        _refineError.value=false
        _refineBusy.value=true
        work=componentScope.launch {
            try {
                val draft=withContext(defaultDispatcher){
                    val pair=prepareForeground(sources[index-1],snapshot,correctedMasks[index])
                    val bg=if(snapshot.background.mode==BatchBackgroundMode.Image) loadBackground(recipeBackgroundUri) else null
                    if(snapshot.background.mode==BatchBackgroundMode.Image) requireNotNull(bg)
                    RefineDraft(index,pair.first,pair.second,BatchBackgroundProcessor.subjectBounds(pair.second),
                        transforms[index] ?: SubjectTransform(),bg,positionFirst)
                }
                _refine.value=draft
            } catch(e: CancellationException){ throw e }
            catch (_: Exception){ _refineError.value=true }
            catch (_: OutOfMemoryError){ _refineError.value=true }
            finally {
                withContext(kotlinx.coroutines.NonCancellable + defaultDispatcher) {
                    runCatching { BgRemover.getRemover(snapshot.background.model.libType()).close() }
                }
                _refineBusy.value=false
            }
        }
    }

    fun brush(points: List<Pair<Float,Float>>, radius: Float, erase: Boolean) {
        val draft=refine ?: return
        if(refineBusy || points.isEmpty()) return
        _refineBusy.value=true
        _refineError.value=false
        work=componentScope.launch {
            try {
                val updated=withContext(defaultDispatcher){
                    val bitmap=BatchBackgroundProcessor.brush(draft.original,draft.cutout,points,radius,erase)
                    bitmap to BatchBackgroundProcessor.subjectBounds(bitmap)
                }
                _refine.value=draft.copy(cutout=updated.first,bounds=updated.second,undo=draft.cutout,undoBounds=draft.bounds)
            } catch(e: CancellationException){throw e}
            catch (_: Exception){_refineError.value=true}
            catch (_: OutOfMemoryError){_refineError.value=true}
            finally{_refineBusy.value=false}
        }
    }
    fun undoBrush() {
        val draft=refine ?: return
        if(refineBusy || draft.undo==null) return
        _refine.value=draft.copy(cutout=draft.undo,bounds=draft.undoBounds,undo=null,undoBounds=null)
    }
    fun updateTransform(transform: SubjectTransform) {
        val draft=refine ?: return
        if(!refineBusy) _refine.value=draft.copy(transform=transform)
    }
    fun closeRefine(){ if(!refineBusy){_refine.value=null;_refineError.value=false} }
    fun applyRefine() {
        val draft=refine ?: return
        val snapshot=recipe ?: return
        if(refineBusy) return
        _refineBusy.value=true
        _refineError.value=false
        work=componentScope.launch {
            try{
                val result=withContext(defaultDispatcher) {
                    val bg=if(snapshot.background.mode==BatchBackgroundMode.Image) loadBackground(recipeBackgroundUri) else null
                    try { encodeComposite(draft.index,draft.cutout,snapshot,bg,draft.transform) } finally { bg?.recycle() }
                }
                if(result.verified) {
                    // Keep the corrected foreground in private temporary storage so reopening
                    // Refine preserves the user's manual edits without holding 20 bitmaps.
                    val cached=withContext(defaultDispatcher) {
                        val f=cacheFile(".mask.png")
                        try {
                            check(f.outputStream().use { draft.cutout.compress(Bitmap.CompressFormat.PNG,100,it) })
                            f
                        } catch(e: Throwable) { f.delete(); throw e }
                    }
                    correctedMasks.put(draft.index,cached)?.delete()
                    transforms[draft.index]=draft.transform
                    results.firstOrNull{it.index==draft.index}?.file?.delete()
                    _results.value=(results.filterNot{it.index==draft.index}+result).sortedBy { it.index }
                    _savedIndividuals.value=savedIndividuals-draft.index
                    _archiveSaved.value=false
                    discardArchive()
                    _status.value=Status.Finished
                    _refine.value=null
                } else _refineError.value=true
            } catch(e: CancellationException){throw e}
            catch (_: Exception){_refineError.value=true}
            catch (_: OutOfMemoryError){_refineError.value=true}
            finally {_refineBusy.value=false}
        }
    }

    private suspend fun prepareOne(index: Int, uri: Uri, recipe: BatchRecipe, sharedBackground: Bitmap?): Result =
        withContext(defaultDispatcher) {
            if(recipe.background.enabled) return@withContext prepareBackgroundOne(index,uri,recipe,sharedBackground)
            var bitmap = imageGetter.getImage(uri.toString())?.image
                ?: return@withContext Result(index, failure = Failure.DecodeOrProcessing)
            if (bitmap.width.toLong() * bitmap.height > BatchRecipe.MAX_PIXELS)
                return@withContext Result(index, failure = Failure.InputLimit)
            for (step in recipe.steps) {
                ensureActive()
                bitmap = when (step) {
                    BatchStep.Resize -> {
                        val (w, h) = recipe.requirements.fit(bitmap.width, bitmap.height)
                        if (w == bitmap.width && h == bitmap.height) bitmap else
                            imageScaler.scaleImage(bitmap, w, h, imageScaleMode = ImageScaleMode.Default)
                    }
                    BatchStep.Rotate90 -> imageTransformer.rotate(bitmap, 90f)
                    BatchStep.Rotate180 -> imageTransformer.rotate(bitmap, 180f)
                    BatchStep.Rotate270 -> imageTransformer.rotate(bitmap, 270f)
                    BatchStep.Grayscale -> {
                        val filter = createUiFilter(Filter.Grayscale::class)
                        checkNotNull(imageTransformer.transform(bitmap, listOf(filterProvider.filterToTransformation(filter))))
                    }
                }
            }
            val bytes = if(recipe.limitFileSize) imageScaler.scaleByMaxBytes(bitmap, recipe.requirements.format.engine,
                ImageScaleMode.Default, recipe.requirements.maxBytes, true)?.first
                else BatchBackgroundProcessor.encodeExact(bitmap,recipe)
            if(bytes==null) return@withContext Result(index, failure=Failure.Validation)
            ensureActive()
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bytes.isEmpty() || (recipe.limitFileSize && bytes.size.toLong() > recipe.requirements.maxBytes) ||
                bounds.outWidth !in 1..bitmap.width || bounds.outHeight !in 1..bitmap.height ||
                bounds.outMimeType != recipe.requirements.format.mime)
                Result(index, failure = Failure.Validation)
            else persistResult(index,bytes,bounds.outWidth,bounds.outHeight,recipe.requirements.format.engine.extension)
        }

    fun cancel() {
        if (status == Status.Processing) work?.cancel()
    }

    fun prepareArchive() {
        val format = recipe?.requirements?.format ?: return
        if (busy) return
        val entries = results.filter { it.verified }.map {
            it.index to checkNotNull(it.file)
        }
        if (entries.isEmpty()) return
        archiveBuildStatus = status
        _status.value = Status.PreparingArchive
        work = componentScope.launch {
            try {
                discardArchive()
                _preparedArchive.value = withContext(defaultDispatcher) {
                    val file=cacheFile(".zip")
                    try { makeBatchFileArchive(entries,format,file); file }
                    catch(e: Throwable){file.delete();throw e}
                }
                _status.value = archiveBuildStatus
            } catch (cancelled: CancellationException) {
                discardArchive()
                _status.value = archiveBuildStatus
                throw cancelled
            } catch (_: Exception) {
                discardArchive()
                _status.value = Status.SaveFailed
            } catch (_: OutOfMemoryError) {
                discardArchive()
                _status.value = Status.SaveFailed
            }
        }
    }

    fun requestDestination(index: Int? = null): Boolean {
        if (busy || recipe == null || results.none { it.verified && (index == null || it.index == index) }) return false
        if (index == null && _preparedArchive.value == null) return false
        previousStatus = status
        pendingIndividual = index
        _status.value = Status.Destination
        return true
    }

    fun cancelDestination() {
        if (status == Status.Destination) {
            pendingIndividual = null
            _status.value = previousStatus
        }
    }

    fun saveArchive(uri: Uri) {
        val archive = _preparedArchive.value ?: return
        if (status != Status.Destination || pendingIndividual != null) return
        if (sources.any { it.normalizeScheme() == uri.normalizeScheme() } || recipeBackgroundUri?.normalizeScheme() == uri.normalizeScheme()) {
            _status.value = Status.SaveFailed
            return
        }
        _status.value = Status.Saving
        work = componentScope.launch {
            try {
                val verified = withContext(defaultDispatcher) {
                    // Preserve the exact bytes that were reviewed, never re-encode or re-zip.
                    fileController.writeVerifiedFile(uri.toString(), archive, "ZIP") is SaveResult.Success
                }
                _status.value = if (verified) Status.Saved else Status.SaveFailed
                if (verified) {
                    _archiveSaved.value = true
                    registerSave()
                }
            } catch (cancelled: CancellationException) {
                _status.value = Status.SaveFailed
                throw cancelled
            } catch (_: Exception) {
                _status.value = Status.SaveFailed
            } catch (_: OutOfMemoryError) {
                _status.value = Status.SaveFailed
            }
        }
    }

    fun saveIndividual(uri: Uri) {
        if (status != Status.Destination) return
        val index = pendingIndividual ?: return
        val file = results.firstOrNull { it.index == index && it.verified }?.file ?: return
        pendingIndividual = null
        if (sources.any { it.normalizeScheme() == uri.normalizeScheme() } || recipeBackgroundUri?.normalizeScheme() == uri.normalizeScheme()) {
            _status.value = Status.SaveFailed
            return
        }
        _status.value = Status.Saving
        work = componentScope.launch {
            try {
                val verified = withContext(defaultDispatcher) {
                    fileController.writeVerifiedFile(uri.toString(), file, recipe?.requirements?.format?.label.orEmpty()) is SaveResult.Success
                }
                _status.value = if (verified) previousStatus else Status.SaveFailed
                if (verified) {
                    _savedIndividuals.value = savedIndividuals + index
                    registerSave()
                }
            } catch (cancelled: CancellationException) {
                _status.value = Status.SaveFailed
                throw cancelled
            } catch (_: Exception) {
                _status.value = Status.SaveFailed
            }
        }
    }

    @AssistedFactory
    fun interface Factory {
        operator fun invoke(
            componentContext: ComponentContext,
            initialUris: List<Uri>?,
            onGoBack: () -> Unit
        ): BatchStudioComponent
    }
}
