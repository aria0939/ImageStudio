package com.t8rin.imagetoolbox.feature.weight_resize.presentation.screenLogic

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import com.arkivanov.decompose.ComponentContext
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.image.ImageTransformer
import com.t8rin.imagetoolbox.core.domain.image.model.ImageScaleMode
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.io.use
import com.t8rin.imagetoolbox.core.domain.saving.model.SaveResult
import com.t8rin.imagetoolbox.core.filters.domain.FilterProvider
import com.t8rin.imagetoolbox.core.filters.domain.model.Filter
import com.t8rin.imagetoolbox.core.filters.presentation.model.createUiFilter
import com.t8rin.imagetoolbox.core.ui.utils.BaseComponent
import com.t8rin.imagetoolbox.feature.weight_resize.domain.BatchArchiveEntry
import com.t8rin.imagetoolbox.feature.weight_resize.domain.BatchRecipe
import com.t8rin.imagetoolbox.feature.weight_resize.domain.BatchStep
import com.t8rin.imagetoolbox.feature.weight_resize.domain.makeBatchArchive
import com.t8rin.imagetoolbox.feature.weight_resize.domain.WeightImageScaler
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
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
    dispatchersHolder: DispatchersHolder
) : BaseComponent(dispatchersHolder, componentContext) {

    enum class Status { Setup, Processing, Finished, Cancelled, PreparingArchive, Destination, Saving, Saved, SaveFailed }
    enum class Failure { DecodeOrProcessing, InputLimit, OutputLimit, Validation }
    data class Result(
        val index: Int,
        val bytes: ByteArray? = null,
        val width: Int = 0,
        val height: Int = 0,
        val failure: Failure? = null
    ) {
        val verified: Boolean get() = bytes != null && failure == null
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
    private val _preparedArchive = mutableStateOf<ByteArray?>(null)
    val preparedArchiveSize: Long? get() = _preparedArchive.value?.size?.toLong()
    private var archiveBuildStatus = Status.Finished

    suspend fun sourceBytes(snapshot: List<Uri>): Long? = withContext(defaultDispatcher) {
        val sizes = snapshot.map { fileController.getSize(it.toString()) }
        if (sizes.any { it == null }) null else sizes.filterNotNull().sum()
    }


    val busy: Boolean get() = status in listOf(Status.Processing, Status.PreparingArchive, Status.Destination, Status.Saving)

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
        _results.value = emptyList()
        _recipe.value = null
        _savedIndividuals.value = emptySet()
        _archiveSaved.value = false
        _preparedArchive.value = null
        _status.value = Status.Setup
    }

    fun process(value: BatchRecipe) {
        if (busy || !value.valid || sources.isEmpty()) return
        val snapshot = sources.toList()
        val recipeSnapshot = value.copy(steps = value.steps.toList())
        _recipe.value = recipeSnapshot
        _results.value = emptyList()
        _savedIndividuals.value = emptySet()
        _archiveSaved.value = false
        _preparedArchive.value = null
        _status.value = Status.Processing
        work = componentScope.launch {
            var totalBytes = 0L
            try {
                for ((i, uri) in snapshot.withIndex()) {
                    val result = try {
                        withContext(defaultDispatcher) { prepareOne(i + 1, uri, recipeSnapshot, totalBytes) }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: OutOfMemoryError) {
                        Result(i + 1, failure = Failure.InputLimit)
                    } catch (_: Exception) {
                        Result(i + 1, failure = Failure.DecodeOrProcessing)
                    }
                    totalBytes += result.bytes?.size?.toLong() ?: 0L
                    _results.value = results + result
                }
                _status.value = Status.Finished
            } catch (cancelled: CancellationException) {
                _status.value = Status.Cancelled
                throw cancelled
            }
        }
    }

    private suspend fun prepareOne(index: Int, uri: Uri, recipe: BatchRecipe, usedBytes: Long): Result =
        withContext(defaultDispatcher) {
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
            val (bytes, _) = imageScaler.scaleByMaxBytes(bitmap, recipe.requirements.format.engine,
                ImageScaleMode.Default, recipe.requirements.maxBytes, true)
                ?: return@withContext Result(index, failure = Failure.Validation)
            ensureActive()
            if (usedBytes + bytes.size.toLong() > BatchRecipe.MAX_OUTPUT_BYTES)
                return@withContext Result(index, failure = Failure.OutputLimit)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bytes.isEmpty() || bytes.size.toLong() > recipe.requirements.maxBytes ||
                bounds.outWidth !in 1..bitmap.width || bounds.outHeight !in 1..bitmap.height ||
                bounds.outMimeType != recipe.requirements.format.mime)
                Result(index, failure = Failure.Validation)
            else Result(index, bytes, bounds.outWidth, bounds.outHeight)
        }

    fun cancel() {
        if (status == Status.Processing) work?.cancel()
    }

    fun prepareArchive() {
        val format = recipe?.requirements?.format ?: return
        if (busy) return
        val entries = results.filter { it.verified }.map {
            BatchArchiveEntry(it.index, format, checkNotNull(it.bytes))
        }
        if (entries.isEmpty()) return
        archiveBuildStatus = status
        _status.value = Status.PreparingArchive
        work = componentScope.launch {
            try {
                _preparedArchive.value = withContext(defaultDispatcher) { makeBatchArchive(entries) }
                _status.value = archiveBuildStatus
            } catch (cancelled: CancellationException) {
                _preparedArchive.value = null
                _status.value = archiveBuildStatus
                throw cancelled
            } catch (_: Exception) {
                _preparedArchive.value = null
                _status.value = Status.SaveFailed
            } catch (_: OutOfMemoryError) {
                _preparedArchive.value = null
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
        if (sources.any { it.normalizeScheme() == uri.normalizeScheme() }) {
            _status.value = Status.SaveFailed
            return
        }
        _status.value = Status.Saving
        work = componentScope.launch {
            try {
                val verified = withContext(defaultDispatcher) {
                    // Preserve the exact bytes that were reviewed, never re-encode or re-zip.
                    val saved = fileController.writeBytes(uri.toString()) { output ->
                        output.use { it.writeBytes(archive) }
                    }
                    saved is SaveResult.Success &&
                        fileController.getSize(uri.toString()) == archive.size.toLong() &&
                        fileController.readBytes(uri.toString()).contentEquals(archive)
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
        val bytes = results.firstOrNull { it.index == index && it.verified }?.bytes ?: return
        pendingIndividual = null
        if (sources.any { it.normalizeScheme() == uri.normalizeScheme() }) {
            _status.value = Status.SaveFailed
            return
        }
        _status.value = Status.Saving
        work = componentScope.launch {
            try {
                val verified = withContext(defaultDispatcher) {
                    val saved = fileController.writeBytes(uri.toString()) { output ->
                        output.use { it.writeBytes(bytes) }
                    }
                    saved is SaveResult.Success &&
                        fileController.getSize(uri.toString()) == bytes.size.toLong() &&
                        fileController.readBytes(uri.toString()).contentEquals(bytes)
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
