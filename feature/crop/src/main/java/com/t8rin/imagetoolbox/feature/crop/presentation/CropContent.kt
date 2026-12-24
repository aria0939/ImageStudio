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

package com.t8rin.imagetoolbox.feature.crop.presentation


import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ExperimentalMaterial3Api
import com.t8rin.imagetoolbox.core.domain.model.DomainAspectRatio
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoirTheme
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitBackHandler
import com.t8rin.imagetoolbox.feature.crop.presentation.components.CropStudioLayout
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import com.t8rin.cropper.model.AspectRatio
import com.t8rin.cropper.model.OutlineType
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormatGroup
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.Clipboard
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ShareButton
import com.t8rin.imagetoolbox.core.ui.widget.controls.SaveExifWidget
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.CropOverlayDraggableSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ImageFormatSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.MagnifierEnabledSelector
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitWithoutSavingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeImagePickingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeSaveLocationSelectionDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ResetDialog
import com.t8rin.imagetoolbox.core.ui.widget.image.AspectRatioSelector
import com.t8rin.imagetoolbox.core.ui.widget.image.AutoFilePicker
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageNotPickedWidget
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.other.BoxAnimatedVisibility
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ProcessImagesPreferenceSheet
import com.t8rin.imagetoolbox.core.ui.widget.utils.AutoContentBasedColors
import com.t8rin.imagetoolbox.feature.crop.presentation.components.CoercePointsToImageBoundsToggle
import com.t8rin.imagetoolbox.feature.crop.presentation.components.CropMaskSelection
import com.t8rin.imagetoolbox.feature.crop.presentation.components.CropRotationSelector
import com.t8rin.imagetoolbox.feature.crop.presentation.components.CropType
import com.t8rin.imagetoolbox.feature.crop.presentation.components.Cropper
import com.t8rin.imagetoolbox.feature.crop.presentation.components.FreeCornersCropToggle
import com.t8rin.imagetoolbox.feature.crop.presentation.screenLogic.CropComponent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CropContent(
    component: CropComponent
) {
    val scope = rememberCoroutineScope()

    var showExitDialog by rememberSaveable { mutableStateOf(false) }

    val onBack = {
        if (component.bitmap != null) showExitDialog = true
        else component.onGoBack()
    }

    AutoContentBasedColors(component.bitmap)

    var coercePointsToImageArea by component.coercePointsToImageAreaState
    val rotationState = component.rotationState
    val cropperState = component.cropperState
    SideEffect {
        cropperState.setActiveCropType(component.cropType)
    }
    var rotationHistoryJob by remember { mutableStateOf<Job?>(null) }
    var coerceHistoryJob by remember { mutableStateOf<Job?>(null) }

    val imagePicker = rememberImagePicker { uri: Uri ->
        cropperState.clearHistory()
        rotationState.floatValue = 0f
        component.setUri(uri)
    }

    val pickImage = imagePicker::pickImage

    AutoFilePicker(
        onAutoPick = pickImage,
        isPickedAlready = component.initialUri != null
    )

    val saveBitmap: (oneTimeSaveLocationUri: String?) -> Unit = {
        component.saveBitmap(
            oneTimeSaveLocationUri = it
        )
    }

    var showResetDialog by rememberSaveable { mutableStateOf(false) }

    var crop by remember { mutableStateOf(false) }

    val actions = @Composable {
        var editSheetData by remember {
            mutableStateOf(listOf<Uri>())
        }
        ShareButton(
            enabled = component.bitmap != null,
            onShare = component::shareBitmap,
            onEdit = {
                component.cacheCurrentImage { uri ->
                    editSheetData = listOf(uri)
                }
            },
            onCopy = {
                component.cacheCurrentImage(Clipboard::copy)
            }
        )
        ProcessImagesPreferenceSheet(
            uris = editSheetData,
            visible = editSheetData.isNotEmpty(),
            onDismiss = {
                editSheetData = emptyList()
            },
            onNavigate = component.onNavigate
        )
    }

    val canShowScreenData = component.bitmap != null

    var showFolderSelectionDialog by rememberSaveable { mutableStateOf(false) }
    var showOneTimeImagePickingDialog by rememberSaveable { mutableStateOf(false) }
    var showAdvanced by rememberSaveable { mutableStateOf(false) }
    var applyJob by remember { mutableStateOf<Job?>(null) }

    val selectRatio: (DomainAspectRatio) -> Unit = { ratio ->
        val aspect = if (ratio.value > 0) AspectRatio(ratio.value) else AspectRatio.Original
        if (component.setCropAspectRatio(ratio, aspect)) {
            val type = component.cropType
            cropperState.recordExternalAction(
                previousCropType = type, currentCropType = type,
                undo = component::undo, redo = component::redo
            )
        }
    }

    ExitBackHandler(enabled = canShowScreenData, onBack = onBack)

    GlassNoirTheme {
        CropStudioLayout(
            hasImage = canShowScreenData,
            imageSize = component.imageSize,
            selectedRatio = component.selectedAspectRatio,
            ratioEnabled = component.cropType != CropType.FreeCorners,
            advancedCrop = component.cropType == CropType.Default,
            busy = component.isImageLoading || component.isSaving,
            changed = component.isBitmapChanged,
            canUndo = cropperState.canUndo,
            canRedo = cropperState.canRedo,
            onBack = onBack,
            onReset = { showResetDialog = true },
            onReplace = pickImage,
            onReplaceLong = { showOneTimeImagePickingDialog = true },
            onSave = { saveBitmap(null) },
            onSaveLong = { showFolderSelectionDialog = true },
            onUndo = cropperState::undo,
            onRedo = cropperState::redo,
            onApply = {
                if (!crop && !component.isImageLoading) {
                    applyJob?.cancel()
                    applyJob = scope.launch { delay(100); crop = true }
                }
            },
            onRatio = selectRatio,
            onSmartCrop = {
                component.smartCrop {
                    cropperState.recordAppliedAction(undo = component::undo, redo = component::redo)
                }
            },
            onAutoLevel = {
                component.suggestLevel { angle ->
                    rotationHistoryJob?.cancel()
                    cropperState.beginRotation()
                    rotationState.floatValue = angle
                    rotationHistoryJob = scope.launch { delay(350); cropperState.endRotation() }
                }
            },
            onAdvanced = { showAdvanced = true },
            actions = actions,
            emptyContent = {
                // Keep the existing alternate-source picker discoverable before any
                // image is loaded; the Replace long-press is available after loading.
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ImageNotPickedWidget(workspaceEntry = true, onPickImage = pickImage)
                    TextButton(onClick = { showOneTimeImagePickingDialog = true }) {
                        Text(stringResource(R.string.studio_editor_sources))
                    }
                }
            },
            canvas = { showNativeWheel, showGrid ->
            component.bitmap?.let { bitmap ->
                component.currentUri?.let { imageUri ->
                    Cropper(
                        bitmap = bitmap,
                        imageUri = imageUri,
                        imageSize = component.imageSize,
                        crop = crop,
                        onImageCropStarted = component::imageCropStarted,
                        onImageCropFinished = { uri ->
                            component.imageCropFinished()
                            if (uri != null) {
                                component.updateImageUri(uri) {
                                    cropperState.recordAppliedAction(
                                        undo = component::undo,
                                        redo = component::redo
                                    )
                                    if (component.cropType == CropType.NoRotation) {
                                        cropperState.resetImageCropperState()
                                    }
                                }
                            }
                            crop = false
                        },
                        rotationState = rotationState,
                        state = cropperState,
                        cropProperties = component.cropProperties,
                        cropType = component.cropType,
                        addVerticalInsets = false,
                        showNativeWheel = showNativeWheel,
                        showGrid = showGrid,
                        coercePointsToImageArea = coercePointsToImageArea
                    )
                }
            }
            }
        )

        if (showAdvanced && canShowScreenData) {
            ModalBottomSheet(onDismissRequest = { showAdvanced = false }) {
                Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FreeCornersCropToggle(
                    modifier = Modifier.fillMaxWidth(),
                    value = component.cropType == CropType.FreeCorners,
                    onClick = {
                        val previousCropType = component.cropType
                        if (component.toggleFreeCornersCrop()) {
                            cropperState.recordExternalAction(
                                previousCropType = previousCropType,
                                currentCropType = component.cropType,
                                undo = component::undo,
                                redo = component::redo
                            )
                        }
                    }
                )
                BoxAnimatedVisibility(
                    visible = component.cropType != CropType.Default ||
                            component.cropProperties.aspectRatio == AspectRatio.Original,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    CropOverlayDraggableSelector(
                        modifier = Modifier.fillMaxWidth(),
                        shape = ShapeDefaults.extraLarge
                    )
                }
                BoxAnimatedVisibility(
                    visible = component.cropType == CropType.Default,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    CropRotationSelector(
                        value = rotationState.floatValue,
                        onValueChange = {
                            rotationHistoryJob?.cancel()
                            cropperState.beginRotation()
                            rotationState.floatValue = it
                        },
                        onValueChangeFinished = {
                            rotationHistoryJob?.cancel()
                            rotationHistoryJob = scope.launch {
                                delay(350)
                                cropperState.endRotation()
                            }
                        }
                    )
                }
                BoxAnimatedVisibility(
                    visible = component.cropType == CropType.FreeCorners,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column {
                        CoercePointsToImageBoundsToggle(
                            value = coercePointsToImageArea,
                            onValueChange = { value ->
                                val previous = coercePointsToImageArea
                                coerceHistoryJob?.cancel()
                                cropperState.recordExternalCropperAction(
                                    cropType = CropType.FreeCorners,
                                    undo = { coercePointsToImageArea = previous },
                                    redo = { coercePointsToImageArea = value }
                                )
                                coercePointsToImageArea = value
                                coerceHistoryJob = scope.launch {
                                    delay(500)
                                    cropperState.finishExternalCropperAction(
                                        CropType.FreeCorners
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        MagnifierEnabledSelector(
                            modifier = Modifier.fillMaxWidth(),
                            shape = ShapeDefaults.extraLarge,
                        )
                    }
                }
                BoxAnimatedVisibility(
                    visible = component.cropType != CropType.FreeCorners,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column {
                        AspectRatioSelector(
                            modifier = Modifier.fillMaxWidth(),
                            selectedAspectRatio = component.selectedAspectRatio,
                            onAspectRatioChange = { domainAspectRatio, aspectRatio ->
                                if (component.setCropAspectRatio(domainAspectRatio, aspectRatio)) {
                                    val cropType = component.cropType
                                    cropperState.recordExternalAction(
                                        previousCropType = cropType,
                                        currentCropType = cropType,
                                        undo = component::undo,
                                        redo = component::redo
                                    )
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CropMaskSelection(
                            onCropMaskChange = { cropOutlineProperty ->
                                val previousCropType = component.cropType
                                if (component.setCropMask(cropOutlineProperty)) {
                                    cropperState.recordExternalAction(
                                        previousCropType = previousCropType,
                                        currentCropType = component.cropType,
                                        undo = component::undo,
                                        redo = component::redo
                                    )
                                }
                            },
                            selectedItem = component.cropProperties.cropOutlineProperty,
                            loadImage = {
                                component.loadImage(it)?.asImageBitmap()
                            }
                        )
                    }
                }
                SaveExifWidget(
                    modifier = Modifier.fillMaxWidth(),
                    checked = component.saveExif,
                    imageFormat = component.imageFormat,
                    onCheckedChange = component::setSaveExif
                )
                ImageFormatSelector(
                    modifier = Modifier.navigationBarsPadding(),
                    entries = if (component.cropProperties.cropOutlineProperty.outlineType == OutlineType.Rect) {
                        ImageFormatGroup.entries
                    } else ImageFormatGroup.alphaContainedEntries,
                    value = component.imageFormat,
                    onValueChange = {
                        component.setImageFormat(it)
                    }
                )
            }
                }
            }
        }
        OneTimeSaveLocationSelectionDialog(
            visible = showFolderSelectionDialog,
            onDismiss = { showFolderSelectionDialog = false },
            onSaveRequest = saveBitmap,
            formatForFilenameSelection = component.getFormatForFilenameSelection()
        )
        OneTimeImagePickingDialog(
            onDismiss = { showOneTimeImagePickingDialog = false },
            picker = Picker.Single,
            imagePicker = imagePicker,
            visible = showOneTimeImagePickingDialog
        )
    }

    ResetDialog(
        visible = showResetDialog,
        onDismiss = { showResetDialog = false },
        onReset = {
            if (component.resetBitmap()) {
                rotationState.floatValue = 0f
                cropperState.resetCropperStates()
                cropperState.recordAppliedAction(
                    undo = component::undo,
                    redo = {
                        component.redo()
                        rotationState.floatValue = 0f
                        cropperState.resetCropperStates()
                    }
                )
            }
        }
    )

    ExitWithoutSavingDialog(
        onExit = component.onGoBack,
        onDismiss = { showExitDialog = false },
        visible = showExitDialog
    )

    LoadingDialog(
        visible = component.isSaving || (component.isImageLoading && canShowScreenData),
        onCancelLoading = component::cancelSaving,
        canCancel = component.isSaving
    )
}
