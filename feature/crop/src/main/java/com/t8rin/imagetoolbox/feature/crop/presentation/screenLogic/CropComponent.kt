/*
 * ImageToolbox is an image editor for android
 * Copyright (c) 2026 T8RIN (Malik Mukhametzyanov)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * You should have received a copy of the Apache License
 * along with this program.  If not, see <http://www.apache.org/licenses/LICENSE-2.0>.
 */

package com.t8rin.imagetoolbox.feature.crop.presentation.screenLogic

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.unit.IntSize
import androidx.core.net.toUri
import com.arkivanov.decompose.ComponentContext
import com.t8rin.crop.advanced.compose.AdvancedCropperState
import com.t8rin.cropper.ImageCropperState
import com.t8rin.cropper.model.AspectRatio
import com.t8rin.cropper.model.OutlineType
import com.t8rin.cropper.model.RectCropShape
import com.t8rin.cropper.settings.CropDefaults
import com.t8rin.cropper.settings.CropOutlineProperty
import com.t8rin.cropper.settings.CropProperties
import com.t8rin.imagetoolbox.core.domain.coroutines.DispatchersHolder
import com.t8rin.imagetoolbox.core.domain.image.ImageCompressor
import com.t8rin.imagetoolbox.core.domain.image.ImageGetter
import com.t8rin.imagetoolbox.core.domain.image.ImageScaler
import com.t8rin.imagetoolbox.core.domain.image.ImageShareProvider
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.ImageInfo
import com.t8rin.imagetoolbox.core.domain.model.DomainAspectRatio
import com.t8rin.imagetoolbox.core.domain.saving.FileController
import com.t8rin.imagetoolbox.core.domain.saving.model.ImageSaveTarget
import com.t8rin.imagetoolbox.core.domain.utils.smartJob
import com.t8rin.imagetoolbox.core.ui.utils.BaseHistoryComponent
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.safeAspectRatio
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.state.update
import com.t8rin.imagetoolbox.feature.crop.presentation.components.CropType
import com.t8rin.imagetoolbox.feature.crop.presentation.components.CropperState
import com.t8rin.imagetoolbox.feature.crop.presentation.components.CropAssistGeometry
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.neural_tools.bgremover.BgRemover
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import kotlin.math.roundToInt
import com.t8rin.imagetoolbox.feature.crop.presentation.screenLogic.CropComponent.CropHistorySnapshot
import com.t8rin.opencv_tools.free_corners_crop.compose.FreeCornersCropperState
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Job

class CropComponent @AssistedInject internal constructor(
    @Assisted componentContext: ComponentContext,
    @Assisted val initialUri: Uri?,
    @Assisted val onGoBack: () -> Unit,
    @Assisted val onNavigate: (Screen) -> Unit,
    private val fileController: FileController,
    private val imageCompressor: ImageCompressor<Bitmap>,
    private val imageGetter: ImageGetter<Bitmap>,
    private val imageScaler: ImageScaler<Bitmap>,
    private val shareProvider: ImageShareProvider<Bitmap>,
    dispatchersHolder: DispatchersHolder
) : BaseHistoryComponent<CropHistorySnapshot>(dispatchersHolder, componentContext) {

    override val maxHistorySize: Int = MaxCropHistorySize + 1

    init {
        debounce {
            initialUri?.let(::setUri)
        }
    }

    private val _selectedAspectRatio: MutableState<DomainAspectRatio> =
        mutableStateOf(DomainAspectRatio.Original)
    val selectedAspectRatio by _selectedAspectRatio

    private val defaultOutline = CropOutlineProperty(
        OutlineType.Rect,
        RectCropShape(
            id = 0,
            title = OutlineType.Rect.name
        )
    )

    private val _cropProperties = mutableStateOf(
        CropDefaults.properties(
            cropOutlineProperty = defaultOutline
        )
    )
    val cropProperties by _cropProperties

    private val _cropType: MutableState<CropType> = mutableStateOf(CropType.Default)
    val cropType: CropType by _cropType

    val rotationState = mutableFloatStateOf(0f)
    val coercePointsToImageAreaState = mutableStateOf(true)
    val cropperState = CropperState(
        advancedCropperState = AdvancedCropperState(),
        imageCropperState = ImageCropperState(),
        freeCornersCropperState = FreeCornersCropperState()
    )

    private val _uri = mutableStateOf(Uri.EMPTY)
    private val _currentUri = mutableStateOf(Uri.EMPTY)
    val currentUri: Uri?
        get() = _currentUri.value.takeIf { it != Uri.EMPTY }

    private val _originalImageSize = mutableStateOf(IntSize.Zero)

    private val _imageSize = mutableStateOf(IntSize.Zero)
    val imageSize: IntSize by _imageSize

    private var internalBitmap = mutableStateOf<Bitmap?>(null)

    private val _bitmap: MutableState<Bitmap?> = mutableStateOf(null)
    val bitmap: Bitmap? by _bitmap

    val isBitmapChanged get() = _currentUri.value != _uri.value

    private val _imageFormat = mutableStateOf<ImageFormat>(ImageFormat.Png.Lossless)
    val imageFormat by _imageFormat

    private val _isSaving: MutableState<Boolean> = mutableStateOf(false)
    val isSaving: Boolean by _isSaving

    private val _saveExif: MutableState<Boolean> = mutableStateOf(false)
    val saveExif: Boolean by _saveExif

    private var isBitmapLoading = false
    private var isCropperLoading = false

    private fun updateImageLoadingState() {
        _isImageLoading.value = isBitmapLoading || isCropperLoading
    }

    fun updateBitmap(
        bitmap: Bitmap?,
        newBitmap: Boolean = false
    ) {
        componentScope.launch {
            isBitmapLoading = true
            updateImageLoadingState()
            try {
                val bmp = imageScaler.scaleUntilCanShow(bitmap)
                if (newBitmap) {
                    internalBitmap.value = bmp
                }
                _bitmap.value = bmp
            } finally {
                isBitmapLoading = false
                updateImageLoadingState()
            }
        }
    }

    fun setImageFormat(imageFormat: ImageFormat) {
        _imageFormat.value = imageFormat
    }

    fun setSaveExif(saveExif: Boolean) {
        _saveExif.value = saveExif
    }

    private var savingJob: Job? by smartJob {
        _isSaving.update { false }
    }

    fun saveBitmap(
        oneTimeSaveLocationUri: String?
    ) {
        savingJob = trackProgress {
            _isSaving.value = true
            currentUri?.let { uri ->
                imageGetter.getImage(
                    uri = uri.toString(),
                    originalSize = true
                )?.image?.let { localBitmap ->
                    val imageInfo = ImageInfo(
                        originalUri = _uri.value.toString(),
                        imageFormat = imageFormat,
                        width = localBitmap.width,
                        height = localBitmap.height
                    )
                    val byteArray = imageCompressor.compressAndTransform(
                        image = localBitmap,
                        imageInfo = imageInfo
                    )

                    parseSaveResult(
                        fileController.save(
                            saveTarget = ImageSaveTarget(
                                imageInfo = imageInfo,
                                originalUri = _uri.value.toString(),
                                sequenceNumber = null,
                                data = byteArray
                            ),
                            keepOriginalMetadata = saveExif,
                            oneTimeSaveLocationUri = oneTimeSaveLocationUri
                        )
                    )
                }
            }
            _isSaving.value = false
        }
    }

    fun setCropAspectRatio(
        domainAspectRatio: DomainAspectRatio,
        aspectRatio: AspectRatio
    ): Boolean {
        val beforeSnapshot = currentHistorySnapshot()
        _cropProperties.update { properties ->
            properties.copy(
                aspectRatio = aspectRatio.takeIf {
                    domainAspectRatio != DomainAspectRatio.Original
                } ?: _bitmap.value?.let {
                    AspectRatio(it.safeAspectRatio)
                } ?: aspectRatio,
                fixedAspectRatio = domainAspectRatio != DomainAspectRatio.Free
            )
        }
        _selectedAspectRatio.update { domainAspectRatio }
        return commitHistoryChange(beforeSnapshot)
    }

    fun setCropMask(cropOutlineProperty: CropOutlineProperty): Boolean {
        val beforeSnapshot = currentHistorySnapshot()
        _cropProperties.update { it.copy(cropOutlineProperty = cropOutlineProperty) }

        if (cropOutlineProperty.cropOutline.id == 0) {
            _cropType.update { CropType.Default }
        } else {
            _cropType.update { CropType.NoRotation }
        }
        return commitHistoryChange(beforeSnapshot)
    }

    fun toggleFreeCornersCrop(): Boolean {
        val beforeSnapshot = currentHistorySnapshot()
        _cropType.update {
            if (it != CropType.FreeCorners) {
                CropType.FreeCorners
            } else if (cropProperties.cropOutlineProperty.cropOutline.id != defaultOutline.cropOutline.id) {
                CropType.NoRotation
            } else {
                CropType.Default
            }
        }
        return commitHistoryChange(beforeSnapshot)
    }

    fun resetBitmap(): Boolean {
        val beforeSnapshot = currentHistorySnapshot()
        _currentUri.value = _uri.value
        _imageSize.value = _originalImageSize.value
        _bitmap.value = internalBitmap.value
        return commitHistoryChange(beforeSnapshot)
    }

    fun imageCropStarted() {
        isCropperLoading = true
        updateImageLoadingState()
    }

    fun imageCropFinished() {
        isCropperLoading = false
        updateImageLoadingState()
    }

    fun setUri(
        uri: Uri
    ) {
        clearHistory()
        _uri.value = uri
        _currentUri.value = uri
        imageGetter.getImageAsync(
            uri = uri.toString(),
            originalSize = true,
            onGetImage = {
                val size = IntSize(it.imageInfo.width, it.imageInfo.height)
                _originalImageSize.value = size
                _imageSize.value = size
                _selectedAspectRatio.value = DomainAspectRatio.Original
                _cropProperties.update { props ->
                    props.copy(aspectRatio = AspectRatio(size.width.toFloat() / size.height.coerceAtLeast(1)),
                        fixedAspectRatio = true)
                }
                updateBitmap(it.image, true)
                setImageFormat(it.imageInfo.imageFormat)
                resetHistory()
            },
            onFailure = AppToastHost::showFailureToast
        )
    }

    fun updateImageUri(
        uri: Uri,
        onHistoryCommitted: () -> Unit = {}
    ) {
        val beforeSnapshot = currentHistorySnapshot()
        imageGetter.getImageAsync(
            uri = uri.toString(),
            originalSize = true,
            onGetImage = {
                _currentUri.value = uri
                _imageSize.value = IntSize(it.imageInfo.width, it.imageInfo.height)
                updateBitmap(it.image)
                if (commitHistoryChange(beforeSnapshot)) {
                    onHistoryCommitted()
                }
            },
            onFailure = AppToastHost::showFailureToast
        )
    }

    /** Local U2NetP mask, then crop the original pixels (the mask itself is never exported). */
    fun smartCrop(onHistoryCommitted: () -> Unit) {
        if (isImageLoading || isSaving || cropType != CropType.Default) return
        val uri = currentUri ?: return
        val targetRatio = selectedAspectRatio
        componentScope.launch {
            isBitmapLoading = true
            updateImageLoadingState()
            try {
                val original = imageGetter.getImage(uri.toString(), originalSize = true)?.image
                    ?: return@launch AppToastHost.showFailureToast(R.string.studio_crop_assist_failed)
                val output = withContext(defaultDispatcher) {
                    val factor = minOf(1f, 480f / maxOf(original.width, original.height))
                    val small = Bitmap.createScaledBitmap(original,
                        (original.width * factor).roundToInt().coerceAtLeast(1),
                        (original.height * factor).roundToInt().coerceAtLeast(1), true)
                    val mask = BgRemover.removeBackground(small, BgRemover.Type.U2NetP).getOrThrow()
                    val pixels = IntArray(mask.width * mask.height)
                    mask.getPixels(pixels, 0, mask.width, 0, 0, mask.width, mask.height)
                    val bounds = CropAssistGeometry.subjectBounds(pixels, mask.width, mask.height)
                        ?: return@withContext null
                    val ratio = if (targetRatio == DomainAspectRatio.Free) null
                        else if (targetRatio == DomainAspectRatio.Original) original.safeAspectRatio
                        else targetRatio.value
                    val fit = CropAssistGeometry.fitSubject(bounds, mask.width, mask.height, ratio)
                        ?: return@withContext null
                    val l = (fit.left.toFloat() / mask.width * original.width).roundToInt().coerceIn(0, original.width - 1)
                    val t = (fit.top.toFloat() / mask.height * original.height).roundToInt().coerceIn(0, original.height - 1)
                    val r = (fit.right.toFloat() / mask.width * original.width).roundToInt().coerceIn(l + 1, original.width)
                    val b = (fit.bottom.toFloat() / mask.height * original.height).roundToInt().coerceIn(t + 1, original.height)
                    if (l == 0 && t == 0 && r == original.width && b == original.height) return@withContext null
                    val cropped = Bitmap.createBitmap(original, l, t, r - l, b - t)
                    shareProvider.cacheImage(cropped, ImageInfo(
                        originalUri = _uri.value.toString(), imageFormat = ImageFormat.Png.Lossless,
                        width = cropped.width, height = cropped.height
                    ))
                }
                if (currentUri != uri) return@launch
                if (output == null) AppToastHost.showFailureToast(R.string.studio_crop_no_subject)
                else updateImageUri(output.toUri(), onHistoryCommitted)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                AppToastHost.showFailureToast(R.string.studio_crop_assist_failed)
            } finally {
                isBitmapLoading = false
                updateImageLoadingState()
            }
        }
    }

    fun suggestLevel(onAngle: (Float) -> Unit) {
        if (cropType != CropType.Default || isImageLoading || isSaving) return
        val image = bitmap ?: return
        val requestUri = currentUri
        componentScope.launch {
            isBitmapLoading = true
            updateImageLoadingState()
            try {
            val angle = withContext(defaultDispatcher) {
                val f = minOf(1f, 224f / maxOf(image.width, image.height))
                val w = (image.width * f).roundToInt().coerceAtLeast(3)
                val h = (image.height * f).roundToInt().coerceAtLeast(3)
                val small = Bitmap.createScaledBitmap(image, w, h, true)
                val pixels = IntArray(w * h)
                small.getPixels(pixels, 0, w, 0, 0, w, h)
                val luma = FloatArray(pixels.size) { i ->
                    val c = pixels[i]
                    ((c shr 16 and 255) * .2126f + (c shr 8 and 255) * .7152f + (c and 255) * .0722f) / 255f
                }
                CropAssistGeometry.horizonAngle(luma, w, h)
            }
            if (currentUri != requestUri) return@launch
            if (angle == null) AppToastHost.showFailureToast(R.string.studio_crop_no_horizon)
            else onAngle(-angle)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                AppToastHost.showFailureToast(R.string.studio_crop_assist_failed)
            } finally {
                isBitmapLoading = false
                updateImageLoadingState()
            }
        }
    }

    fun shareBitmap() {
        savingJob = trackProgress {
            _isSaving.value = true
            currentUri?.let { uri ->
                imageGetter.getImage(
                    uri = uri.toString(),
                    originalSize = true
                )?.image?.let { image ->
                    shareProvider.shareImage(
                        imageInfo = ImageInfo(
                            originalUri = _uri.value.toString(),
                            imageFormat = imageFormat,
                            width = image.width,
                            height = image.height
                        ),
                        image = image,
                        onComplete = {
                            _isSaving.value = false
                            AppToastHost.showConfetti()
                        }
                    )
                }
            }
        }
    }

    suspend fun loadImage(uri: Uri): Bitmap? = imageGetter.getImage(data = uri)

    fun cancelSaving() {
        _isSaving.value = false
        savingJob?.cancel()
        savingJob = null
    }

    fun cacheCurrentImage(onComplete: (Uri) -> Unit) {
        savingJob = trackProgress {
            _isSaving.value = true
            currentUri?.let { uri ->
                imageGetter.getImage(
                    uri = uri.toString(),
                    originalSize = true
                )?.image?.let { image ->
                    shareProvider.cacheImage(
                        image = image,
                        imageInfo = ImageInfo(
                            originalUri = _uri.value.toString(),
                            imageFormat = imageFormat,
                            width = image.width,
                            height = image.height
                        )
                    )?.let { cachedUri ->
                        onComplete(cachedUri.toUri())
                    }
                }
            }
            _isSaving.value = false
        }
    }

    fun getFormatForFilenameSelection(): ImageFormat = imageFormat

    override fun currentHistorySnapshot(): CropHistorySnapshot = CropHistorySnapshot(
        uri = _currentUri.value,
        imageSize = _imageSize.value,
        selectedAspectRatio = _selectedAspectRatio.value,
        cropProperties = _cropProperties.value,
        cropType = _cropType.value
    )

    override fun applyHistorySnapshot(snapshot: CropHistorySnapshot) {
        val shouldReloadImage = _currentUri.value != snapshot.uri
        _currentUri.value = snapshot.uri
        _imageSize.value = snapshot.imageSize
        _selectedAspectRatio.value = snapshot.selectedAspectRatio
        _cropProperties.value = snapshot.cropProperties
        _cropType.value = snapshot.cropType
        if (shouldReloadImage) {
            imageGetter.getImageAsync(
                uri = snapshot.uri.toString(),
                originalSize = true,
                onGetImage = {
                    updateBitmap(it.image)
                },
                onFailure = AppToastHost::showFailureToast
            )
        }
    }

    private fun commitHistoryChange(beforeSnapshot: CropHistorySnapshot): Boolean {
        val changed = currentHistorySnapshot() != beforeSnapshot
        commitHistoryFrom(beforeSnapshot)
        return changed
    }

    data class CropHistorySnapshot(
        val uri: Uri,
        val imageSize: IntSize,
        val selectedAspectRatio: DomainAspectRatio,
        val cropProperties: CropProperties,
        val cropType: CropType
    )

    @AssistedFactory
    fun interface Factory {
        operator fun invoke(
            componentContext: ComponentContext,
            initialUri: Uri?,
            onGoBack: () -> Unit,
            onNavigate: (Screen) -> Unit,
        ): CropComponent
    }
}

private const val MaxCropHistorySize = 50
