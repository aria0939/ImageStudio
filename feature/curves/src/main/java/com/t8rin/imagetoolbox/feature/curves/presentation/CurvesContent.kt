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

package com.t8rin.imagetoolbox.feature.curves.presentation

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import com.t8rin.curves.ImageCurvesEditorState
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface
import com.t8rin.imagetoolbox.core.ui.theme.GlassProcessingSection
import com.t8rin.imagetoolbox.core.ui.theme.StudioJellyGrid
import com.t8rin.imagetoolbox.core.ui.theme.StudioProcessingWorkspace
import com.t8rin.imagetoolbox.core.ui.theme.StudioProcessingActions
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.curves.ImageCurvesEditor
import com.t8rin.curves.ImageCurvesEditorLayout
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ImageReset
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFileCreator
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFilePicker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.Clipboard
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.safeAspectRatio
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.widget.buttons.CompareButton
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ShareButton
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ZoomButton
import com.t8rin.imagetoolbox.core.ui.widget.controls.SaveExifWidget
import com.t8rin.imagetoolbox.core.ui.widget.controls.UndoRedoButtons
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ImageFormatSelector
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitWithoutSavingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeImagePickingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeSaveLocationSelectionDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ResetDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedHorizontalScroll
import com.t8rin.imagetoolbox.core.ui.widget.image.AutoFilePicker
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageCounter
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageNotPickedWidget
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.core.ui.widget.modifier.detectSwipes
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.sheets.PickImageFromUrisSheet
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ProcessImagesPreferenceSheet
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ZoomModalSheet
import com.t8rin.imagetoolbox.core.ui.widget.utils.AutoContentBasedColors
import com.t8rin.imagetoolbox.feature.compare.presentation.components.CompareSheet
import com.t8rin.imagetoolbox.feature.curves.presentation.components.CurvesLivePreview
import com.t8rin.imagetoolbox.feature.curves.presentation.components.CurvesPresetImportExport
import com.t8rin.imagetoolbox.feature.curves.presentation.screenLogic.CurvesComponent
import com.t8rin.imagetoolbox.feature.settings.presentation.components.RawDevelopSettingsCard

@Composable
fun CurvesContent(component: CurvesComponent) {
    AutoContentBasedColors(component.bitmap)

    val imagePicker = rememberImagePicker { uris: List<Uri> ->
        component.setUris(uris)
    }
    val pickImage = imagePicker::pickImage

    val presetPicker = rememberFilePicker(
        mimeType = MimeType.All,
        onSuccess = component::importCurvesPreset
    )

    val presetCreator = rememberFileCreator(
        onSuccess = { component.exportCurvesPreset(it) }
    )

    AutoFilePicker(
        onAutoPick = pickImage,
        isPickedAlready = !component.initialUris.isNullOrEmpty()
    )

    var showPickImageFromUrisSheet by rememberSaveable { mutableStateOf(false) }
    var showCompareSheet by rememberSaveable { mutableStateOf(false) }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }
    var showZoomSheet by rememberSaveable { mutableStateOf(false) }
    var showExitDialog by rememberSaveable { mutableStateOf(false) }
    val isPortrait by isPortraitOrientationAsState()

    val onBack = {
        if (component.haveChanges) {
            showExitDialog = true
        } else {
            component.onGoBack()
        }
    }

    var section by rememberSaveable { mutableStateOf(0) }
    var showOriginal by rememberSaveable { mutableStateOf(false) }
    val originalState = remember { ImageCurvesEditorState.Default }
    StudioProcessingWorkspace(
        workspaceTitle = stringResource(R.string.studio_curves_title),
        title = { Text(stringResource(R.string.studio_curves_subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant) },
        isLoading = component.isImageLoading,
        jellyFocus = true,
        previewFraction = .26f,
        previewMaxHeight = 275.dp,
        controlsKey = section,
        clearFocusOnBackgroundTap = false,
        underTopAppBarContent = {},
        controlsNavigation = {
            GlassPanel(Modifier.fillMaxWidth(), radius = 14.dp, surface = GlassSurface.Navigation) {
                StudioJellyGrid(
                    labels = listOf(
                        stringResource(R.string.studio_curves_curve),
                        stringResource(R.string.studio_curves_looks),
                        stringResource(R.string.studio_curves_export)
                    ),
                    selectedIndex = section,
                    columns = 3,
                    onSelect = { section = it },
                    modifier = Modifier.padding(4.dp)
                )
            }
        },
        shouldDisableBackHandler = !component.haveChanges,
        onGoBack = onBack,
        actions = {
            val state = rememberScrollState()
            Row(
                modifier = Modifier
                    .fadingEdges(state)
                    .enhancedHorizontalScroll(state),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isPortrait) {
                    UndoRedoButtons(
                        canUndo = component.canUndo,
                        canRedo = component.canRedo,
                        onUndo = component::undo,
                        onRedo = component::redo,
                        modifier = Modifier.padding(2.dp)
                    )
                }
                var editSheetData by remember { mutableStateOf(listOf<Uri>()) }
                ShareButton(
                    enabled = component.bitmap != null,
                    onShare = component::shareBitmaps,
                    onCopy = {
                        component.cacheCurrentImage(Clipboard::copy)
                    },
                    onEdit = {
                        component.cacheImages { editSheetData = it }
                    }
                )
                ProcessImagesPreferenceSheet(
                    uris = editSheetData,
                    visible = editSheetData.isNotEmpty(),
                    onDismiss = { editSheetData = emptyList() },
                    onNavigate = component.onNavigate
                )
                EnhancedIconButton(
                    enabled = component.bitmap != null,
                    onClick = { showResetDialog = true }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ImageReset,
                        contentDescription = stringResource(R.string.reset_image)
                    )
                }
                if (isPortrait) {
                    UndoRedoButtons(
                        canUndo = component.canUndo,
                        canRedo = component.canRedo,
                        onUndo = component::undo,
                        onRedo = component::redo,
                        modifier = Modifier.padding(2.dp)
                    )
                }
            }
        },
        imagePreview = {
            GlassPanel(Modifier.fillMaxSize(), radius = 18.dp) {
                Column(Modifier.fillMaxSize().padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    StudioJellyGrid(
                        labels = listOf(stringResource(R.string.studio_curves_result), stringResource(R.string.original)),
                        selectedIndex = if (showOriginal) 1 else 0,
                        columns = 2,
                        onSelect = { showOriginal = it == 1 }
                    )
                    Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF090E16)), contentAlignment = Alignment.Center) {
                        CurvesLivePreview(
                            modifier = Modifier.detectSwipes(
                                onSwipeRight = component::selectLeftUri,
                                onSwipeLeft = component::selectRightUri
                            ),
                            bitmap = component.bitmap,
                            state = if (showOriginal) originalState else component.curvesState,
                            imageInside = true,
                            isLoading = component.isImageLoading
                        )
                    }
                }
            }
        },
        controls = {
            ImageCounter(
                imageCount = component.uris?.size?.takeIf { it > 1 },
                onRepick = { showPickImageFromUrisSheet = true }
            )
            when (section) {
                0 -> GlassProcessingSection(stringResource(R.string.studio_curves_curve_title)) {
                    ImageCurvesEditor(
                        bitmap = component.bitmap,
                        state = component.curvesState,
                        onStateChange = { showOriginal = false; component.setCurvesState(it) },
                        imageObtainingTrigger = false,
                        onImageObtained = {},
                        modifier = Modifier.fillMaxWidth(),
                        containerModifier = Modifier.fillMaxWidth(),
                        layout = ImageCurvesEditorLayout.Separate,
                        editorHeight = 170.dp,
                        contentPadding = PaddingValues(8.dp),
                        showImagePreview = false,
                        showAsRow = false,
                        backgroundColor = MaterialTheme.colorScheme.surface
                    )
                    Text(stringResource(R.string.studio_curves_tip), fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                1 -> {
                    GlassProcessingSection(stringResource(R.string.studio_curves_quick)) {
                        Text(stringResource(R.string.studio_curves_quick_tip), fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val looks = CurvesComponent.ToneLook.entries
                        StudioJellyGrid(
                            labels = listOf(
                                stringResource(R.string.studio_curves_lift),
                                stringResource(R.string.studio_curves_contrast),
                                stringResource(R.string.studio_curves_matte)
                            ),
                            selectedIndex = looks.indexOfFirst { component.curvesState.controlPoints.firstOrNull() == it.points },
                            columns = 1,
                            onSelect = { showOriginal = false; component.applyToneLook(looks[it]) }
                        )
                    }
                    GlassProcessingSection(stringResource(R.string.studio_curves_preset_files)) {
                        CurvesPresetImportExport(
                            onImport = presetPicker::pickFile,
                            onExport = { presetCreator.make(component.createTargetFilename()) }
                        )
                    }
                }
                else -> GlassProcessingSection(stringResource(R.string.studio_curves_export)) {
                    RawDevelopSettingsCard(
                        uri = component.selectedUri,
                        onSettingsChanged = component::calculatePreview
                    )
                    SaveExifWidget(
                        imageFormat = component.imageInfo.imageFormat,
                        checked = component.keepExif,
                        onCheckedChange = component::setKeepExif
                    )
                    ImageFormatSelector(
                        value = component.imageInfo.imageFormat,
                        onValueChange = component::setImageFormat,
                        quality = component.imageInfo.quality
                    )
                }
            }
        },
        buttons = { actions ->
            var showFolderSelectionDialog by rememberSaveable {
                mutableStateOf(false)
            }
            var showOneTimeImagePickingDialog by rememberSaveable {
                mutableStateOf(false)
            }
            StudioProcessingActions(
                isNoData = component.uris.isNullOrEmpty(),
                primaryButtonText = stringResource(R.string.save),
                roundedSave = true,
                isPrimaryButtonEnabled = !component.isImageLoading && !component.isSaving,
                onSecondaryButtonClick = pickImage,
                onPrimaryButtonClick = {
                    component.saveBitmaps(null)
                },
                onPrimaryButtonLongClick = {
                    showFolderSelectionDialog = true
                },
                actions = actions,
                onSecondaryButtonLongClick = {
                    showOneTimeImagePickingDialog = true
                }
            )
            OneTimeSaveLocationSelectionDialog(
                visible = showFolderSelectionDialog,
                onDismiss = { showFolderSelectionDialog = false },
                onSaveRequest = component::saveBitmaps,
                formatForFilenameSelection = component.getFormatForFilenameSelection()
            )
            OneTimeImagePickingDialog(
                onDismiss = { showOneTimeImagePickingDialog = false },
                picker = Picker.Multiple,
                imagePicker = imagePicker,
                visible = showOneTimeImagePickingDialog
            )
        },
        topAppBarPersistentActions = {
            CompareButton(
                visible = component.selectedUri != null,
                onClick = { showCompareSheet = true }
            )
            ZoomButton(
                visible = component.selectedUri != null,
                onClick = { showZoomSheet = true }
            )
            if (component.bitmap == null) TopAppBarEmoji()
        },
        canShowScreenData = component.bitmap != null,
        noDataControls = {
            if (!component.isImageLoading) {
                ImageNotPickedWidget(onPickImage = pickImage)
            }
        }
    )

    ResetDialog(
        visible = showResetDialog,
        onDismiss = { showResetDialog = false },
        onReset = component::resetValues
    )

    val transformations by remember(
        component.imageInfo,
        component.curvesState
    ) {
        derivedStateOf(component::getConversionTransformation)
    }

    CompareSheet(
        beforeContent = {
            var aspectRatio by remember(component.selectedUri) {
                mutableFloatStateOf(1f)
            }
            Picture(
                model = component.selectedUri,
                modifier = Modifier.aspectRatio(aspectRatio),
                onSuccess = {
                    aspectRatio = it.result.image.safeAspectRatio
                }
            )
        },
        afterContent = {
            var aspectRatio by remember(component.selectedUri) {
                mutableFloatStateOf(1f)
            }
            Picture(
                model = component.selectedUri,
                transformations = transformations,
                modifier = Modifier.aspectRatio(aspectRatio),
                onSuccess = {
                    aspectRatio = it.result.image.safeAspectRatio
                }
            )
        },
        visible = showCompareSheet,
        onDismiss = { showCompareSheet = false }
    )

    ZoomModalSheet(
        data = component.selectedUri,
        transformations = transformations,
        visible = showZoomSheet,
        onDismiss = { showZoomSheet = false }
    )

    PickImageFromUrisSheet(
        transformations = transformations,
        visible = showPickImageFromUrisSheet,
        onDismiss = { showPickImageFromUrisSheet = false },
        uris = component.uris,
        selectedUri = component.selectedUri,
        onUriPicked = component::updateSelectedUri,
        onUriRemoved = component::updateUrisSilently,
        columns = if (isPortrait) 2 else 4
    )

    ExitWithoutSavingDialog(
        onExit = component.onGoBack,
        onDismiss = { showExitDialog = false },
        visible = showExitDialog
    )

    LoadingDialog(
        visible = component.isSaving,
        done = component.done,
        left = component.uris?.size ?: 1,
        onCancelLoading = component::cancelSaving
    )
}