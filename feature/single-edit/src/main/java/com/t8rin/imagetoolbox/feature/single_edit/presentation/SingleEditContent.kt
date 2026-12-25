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

package com.t8rin.imagetoolbox.feature.single_edit.presentation

import com.t8rin.imagetoolbox.core.domain.utils.localizedFormatLabel

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.t8rin.imagetoolbox.core.domain.image.model.Preset
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoir
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoirTheme
import com.t8rin.imagetoolbox.core.ui.theme.GlassProcessingSection
import com.t8rin.imagetoolbox.core.ui.theme.GlassProcessingAdvancedSection
import com.t8rin.imagetoolbox.core.ui.theme.GlassProcessingPreview
import com.t8rin.imagetoolbox.core.ui.theme.GlassProcessingTabs
import com.t8rin.imagetoolbox.core.ui.theme.GlassProcessingSummary
import com.t8rin.imagetoolbox.core.resources.icons.*
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.helper.Clipboard
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.rememberFileSize
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.widget.buttons.CompareButton
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ShareButton
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ShowOriginalButton
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ZoomButton
import com.t8rin.imagetoolbox.core.ui.widget.controls.ImageTransformBar
import com.t8rin.imagetoolbox.core.ui.widget.controls.ResizeImageField
import com.t8rin.imagetoolbox.core.ui.widget.controls.UndoRedoButtons
import com.t8rin.imagetoolbox.core.ui.widget.controls.resize_group.ResizeTypeSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ImageFormatSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.PresetSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.QualitySelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ScaleModeSelector
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitWithoutSavingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeImagePickingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeSaveLocationSelectionDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ResetDialog
import com.t8rin.imagetoolbox.core.ui.widget.image.AutoFilePicker
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageContainer
import com.t8rin.imagetoolbox.core.ui.widget.sheets.EditExifSheet
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ProcessImagesPreferenceSheet
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ZoomModalSheet
import com.t8rin.imagetoolbox.core.ui.widget.utils.AutoContentBasedColors
import com.t8rin.imagetoolbox.feature.compare.presentation.components.CompareSheet
import com.t8rin.imagetoolbox.feature.settings.presentation.components.RawDevelopSettingsCard
import com.t8rin.imagetoolbox.feature.single_edit.presentation.components.CropEditOption
import com.t8rin.imagetoolbox.feature.single_edit.presentation.components.DrawEditOption
import com.t8rin.imagetoolbox.feature.single_edit.presentation.components.EraseBackgroundEditOption
import com.t8rin.imagetoolbox.feature.single_edit.presentation.components.FilterEditOption
import com.t8rin.imagetoolbox.feature.single_edit.presentation.components.ToneCurvesEditOption
import com.t8rin.imagetoolbox.feature.single_edit.presentation.screenLogic.SingleEditComponent

@Composable
fun SingleEditContent(component: SingleEditComponent) {
    GlassNoirTheme { SingleEditGlassBody(component) }
}

@Composable
private fun SingleEditGlassBody(component: SingleEditComponent) {
    AutoContentBasedColors(component.bitmap)

    var showResetDialog by rememberSaveable { mutableStateOf(false) }
    var showOriginal by rememberSaveable { mutableStateOf(false) }
    var showExitDialog by rememberSaveable { mutableStateOf(false) }

    val imageInfo = component.imageInfo

    val imagePicker = rememberImagePicker(onSuccess = component::setUri)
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

    val isPortrait by isPortraitOrientationAsState()

    var showZoomSheet by rememberSaveable { mutableStateOf(false) }
    var showCompareSheet by rememberSaveable { mutableStateOf(false) }

    CompareSheet(
        data = component.initialBitmap to component.previewBitmap,
        visible = showCompareSheet,
        onDismiss = {
            showCompareSheet = false
        }
    )

    ZoomModalSheet(
        data = component.previewBitmap,
        visible = showZoomSheet,
        onDismiss = {
            showZoomSheet = false
        }
    )

    val onBack = {
        if (component.haveChanges) showExitDialog = true
        else component.onGoBack()
    }

    var showCropper by rememberSaveable { mutableStateOf(false) }
    var showFiltering by rememberSaveable { mutableStateOf(false) }
    var showDrawing by rememberSaveable { mutableStateOf(false) }
    var showEraseBackground by rememberSaveable { mutableStateOf(false) }
    var showApplyCurves by rememberSaveable { mutableStateOf(false) }


    var panel by rememberSaveable { mutableStateOf(StudioEditorPanel.Creative) }
    var showEditExifDialog by rememberSaveable { mutableStateOf(false) }
    var showFolderSelectionDialog by rememberSaveable { mutableStateOf(false) }
    var showOneTimeImagePickingDialog by rememberSaveable { mutableStateOf(false) }
    var editSheetData by remember { mutableStateOf(listOf<Uri>()) }
    val preset = component.presetSelected
    val hasImage = component.bitmap != null
    val canSave = hasImage && !component.isSaving && !component.isImageLoading
    val canPreview = component.previewBitmap != null && component.shouldShowPreview
    BackHandler(onBack = onBack)

    val workspaceCanvas: @Composable (Modifier) -> Unit = { modifier ->
        GlassPanel(modifier, radius = GlassNoir.HeroRadius) {
            if (hasImage || component.isImageLoading) {
                ImageContainer(
                    imageInside = true,
                    modifier = Modifier.fillMaxSize().padding(10.dp),
                    showOriginal = showOriginal || !canPreview,
                    previewBitmap = component.previewBitmap,
                    originalBitmap = component.initialBitmap,
                    isLoading = component.isImageLoading,
                    shouldShowPreview = component.shouldShowPreview
                )
            } else {
                Column(Modifier.align(Alignment.Center).padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.AddPhotoAlt, null, tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp))
                    Text(stringResource(R.string.studio_editor_empty), textAlign = TextAlign.Center,
                        fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Button(onClick = pickImage) { Text(stringResource(R.string.studio_choose_photos)) }
                }
            }
        }
    }

    val workspaceTabs: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            StudioEditorPanel.entries.forEach { item ->
                FilterChip(selected = panel == item, enabled = hasImage, onClick = { panel = item },
                    modifier = Modifier.heightIn(min = GlassNoir.Touch),
                    label = { Text(stringResource(item.label)) })
            }
        }
    }

    val workspaceControls: @Composable (Modifier) -> Unit = { modifier ->
        key(panel) {
            Column(modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (hasImage) when (panel) {
                    StudioEditorPanel.Creative -> {
                        GlassPanel(Modifier.fillMaxWidth(), surface = GlassSurface.Hero) {
                            Column(Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(stringResource(R.string.studio_editor_create), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StudioEditorTool(Icons.Rounded.CropSmall, R.string.crop, hasImage && !component.isImageLoading) { showCropper = true }
                                    StudioEditorTool(Icons.Rounded.AutoFixHigh, R.string.filter, hasImage && !component.isImageLoading) { showFiltering = true }
                                    StudioEditorTool(Icons.Outlined.Curve, R.string.studio_editor_curves, hasImage && !component.isImageLoading) { showApplyCurves = true }
                                    StudioEditorTool(Icons.Rounded.Draw, R.string.draw, hasImage && !component.isImageLoading) { showDrawing = true }
                                    StudioEditorTool(Icons.Rounded.Eraser, R.string.studio_editor_erase, hasImage && !component.isImageLoading) { showEraseBackground = true }
                                }
                            }
                        }
                        GlassProcessingSection(title = stringResource(R.string.studio_editor_transform)) {
                            ImageTransformBar(
                                onEditExif = { showEditExifDialog = true },
                                imageFormat = component.imageInfo.imageFormat,
                                onRotateLeft = component::rotateBitmapLeft,
                                onFlip = component::flipImage,
                                onRotateRight = component::rotateBitmapRight,
                                canRotate = !(preset is Preset.AspectRatio && preset.ratio != 1f)
                            )
                        }
                    }
                    StudioEditorPanel.Geometry -> {
                        GlassProcessingSection(title = stringResource(R.string.resize)) {
                            RawDevelopSettingsCard(
                                uri = component.currentImageUriString()?.toUri(),
                                onSettingsChanged = component::calculatePreview
                            )
                            PresetSelector(
                                value = component.presetSelected,
                                includeTelegramOption = true,
                                includeAspectRatioOption = true,
                                onValueChange = component::updateProfile,
                                imageInfo = imageInfo,
                                imageExportProfilesHolder = component
                            )
                            Spacer(Modifier.size(8.dp))
                            ResizeImageField(
                                imageInfo = imageInfo,
                                originalSize = component.originalSize,
                                onHeightChange = component::updateHeight,
                                onWidthChange = component::updateWidth,
                                showWarning = component.showWarning
                            )
                        }
                        GlassProcessingAdvancedSection(title = stringResource(R.string.scaling)) {
                            ResizeTypeSelector(enabled = component.bitmap != null, value = imageInfo.resizeType,
                                onValueChange = component::setResizeType)
                            Spacer(Modifier.height(8.dp))
                            ScaleModeSelector(value = imageInfo.imageScaleMode, onValueChange = component::setImageScaleMode)
                        }
                    }
                    StudioEditorPanel.Output -> {
                        GlassProcessingSummary(sourceSize = rememberFileSize(component.uri), outputFormat = imageInfo.imageFormat.title.localizedFormatLabel())
                        GlassProcessingSection(title = stringResource(R.string.image_format)) {
                            QualitySelector(imageFormat = imageInfo.imageFormat, quality = imageInfo.quality,
                                onQualityChange = component::setQuality)
                            Spacer(Modifier.height(8.dp))
                            ImageFormatSelector(value = imageInfo.imageFormat, onValueChange = component::setImageFormat,
                                quality = imageInfo.quality)
                        }
                        Text(stringResource(R.string.studio_editor_native_save_notice), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    StudioEditorPanel.Details -> {
                        GlassProcessingSection(title = stringResource(R.string.studio_editor_details)) {
                            OutlinedButton(onClick = { showEditExifDialog = true }, modifier = Modifier.fillMaxWidth()) {
                                Text(stringResource(R.string.edit_exif))
                            }
                            OutlinedButton(onClick = { showResetDialog = true }, modifier = Modifier.fillMaxWidth()) {
                                Text(stringResource(R.string.reset_image))
                            }
                            OutlinedButton(onClick = { showOneTimeImagePickingDialog = true }, modifier = Modifier.fillMaxWidth()) {
                                Text(stringResource(R.string.studio_editor_sources))
                            }
                            OutlinedButton(onClick = { showFolderSelectionDialog = true }, modifier = Modifier.fillMaxWidth()) {
                                Text(stringResource(R.string.studio_editor_save_options))
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ShareButton(enabled = hasImage,
                                    onShare = component::shareBitmap,
                                    onCopy = { component.cacheCurrentImage(Clipboard::copy) },
                                    onEdit = { component.cacheCurrentImage { uri -> editSheetData = listOf(uri) } })
                                ShowOriginalButton(canShow = component.canShow(), onStateChange = { showOriginal = it })
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    // New editor-first native shell: stable canvas, persistent control tabs and actions.
    // Wide screens put the canvas and inspector side by side; compact screens scroll the inspector only.
    BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
        .windowInsetsPadding(WindowInsets.safeDrawing).imePadding()
        .padding(horizontal = GlassNoir.CompactPadding)) {
        val wide = maxWidth >= 700.dp || (!isPortrait && maxWidth >= 550.dp)
        val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
        val compactCanvasHeight = (maxHeight * 0.38f).coerceIn(120.dp, 350.dp)
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassPanel(radius = GlassNoir.TileRadius) {
                    IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, stringResource(R.string.close)) }
                }
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(stringResource(R.string.studio_editor_title), fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                    if (hasImage) Text("${component.currentImageSize.width} × ${component.currentImageSize.height} ${"px".localizedFormatLabel()}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                }
                CompareButton(onClick = { showCompareSheet = true }, visible = canPreview && hasImage)
                ZoomButton(onClick = { showZoomSheet = true }, visible = canPreview)
            }
            if (wide) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        workspaceCanvas(Modifier.weight(1f).fillMaxWidth())
                        GlassProcessingTabs(showingOriginal = showOriginal || !canPreview, outputAvailable = canPreview,
                            onOriginal = { showOriginal = true }, onOutput = { showOriginal = false })
                    }
                    Column(Modifier.widthIn(max = 360.dp).weight(0.9f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        workspaceTabs()
                        workspaceControls(Modifier.weight(1f))
                    }
                }
            } else {
                if (!imeVisible) {
                    workspaceCanvas(Modifier.fillMaxWidth().height(compactCanvasHeight))
                    GlassProcessingTabs(showingOriginal = showOriginal || !canPreview, outputAvailable = canPreview,
                        onOriginal = { showOriginal = true }, onOutput = { showOriginal = false })
                }
                workspaceTabs()
                workspaceControls(Modifier.weight(1f))
            }
            GlassPanel(Modifier.fillMaxWidth().padding(bottom = 5.dp), surface = GlassSurface.Navigation) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    UndoRedoButtons(canUndo = component.canUndo, canRedo = component.canRedo,
                        onUndo = component::undo, onRedo = component::redo)
                    IconButton(onClick = pickImage) {
                        Icon(Icons.Rounded.AddPhotoAlt, stringResource(R.string.studio_choose_photos))
                    }
                    Box(Modifier.weight(1f).heightIn(min = GlassNoir.Touch).clip(RoundedCornerShape(GlassNoir.ActionRadius))
                        .background(if (canSave) GlassNoir.Action else androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.surfaceVariant))
                        .combinedClickable(enabled = canSave,
                            onClick = { saveBitmap(null) }, onLongClick = { showFolderSelectionDialog = true },
                            onLongClickLabel = stringResource(R.string.studio_editor_save_options), role = Role.Button)
                        .padding(8.dp), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.save), color = if (canSave) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    EditExifSheet(
        visible = showEditExifDialog,
        onDismiss = { showEditExifDialog = false },
        exif = component.exif,
        onClearExif = component::clearExif,
        onUpdateTag = component::updateExifByTag,
        onRemoveTag = component::removeExifTag
    )
    ProcessImagesPreferenceSheet(
        uris = editSheetData,
        visible = editSheetData.isNotEmpty(),
        onDismiss = { editSheetData = emptyList() },
        onNavigate = component.onNavigate
    )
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

    ResetDialog(
        visible = showResetDialog,
        onDismiss = { showResetDialog = false },
        onReset = {
            component.resetValues(true)
        }
    )

    ExitWithoutSavingDialog(
        onExit = component.onGoBack,
        onDismiss = { showExitDialog = false },
        visible = showExitDialog
    )

    LoadingDialog(
        visible = component.isSaving,
        onCancelLoading = component::cancelSaving
    )

    CropEditOption(
        visible = showCropper,
        onDismiss = { showCropper = false },
        useScaffold = isPortrait,
        bitmap = component.previewBitmap,
        imageUri = component.currentImageUri,
        imageSize = component.currentImageSize.run { IntSize(width, height) },
        onGetImageUri = component::updateImageUriAfterEditing,
        cropProperties = component.cropProperties,
        setCropAspectRatio = component::setCropAspectRatio,
        setCropMask = component::setCropMask,
        selectedAspectRatio = component.selectedAspectRatio,
        loadImage = component::loadImage,
        loadImagePreview = component::loadImagePreview
    )

    FilterEditOption(
        visible = showFiltering,
        onDismiss = {
            showFiltering = false
            component.clearFilterList()
        },
        useScaffold = isPortrait,
        bitmap = component.previewBitmap,
        onGetBitmap = {
            component.updateBitmapAfterEditing(it, true)
        },
        onRequestMappingFilters = component::mapFilters,
        filterList = component.filterList,
        updateOrder = component::updateOrder,
        updateFilter = component::updateFilter,
        removeAt = component::removeFilterAtIndex,
        addFilter = component::addFilter,
        filterTemplateCreationSheetComponent = component.filterTemplateCreationSheetComponent,
        addFilterSheetComponent = component.addFiltersSheetComponent
    )

    DrawEditOption(
        addFiltersSheetComponent = component.addFiltersSheetComponent,
        filterTemplateCreationSheetComponent = component.filterTemplateCreationSheetComponent,
        onRequestFiltering = component::filter,
        visible = showDrawing,
        onDismiss = {
            showDrawing = false
            component.clearDrawing()
        },
        useScaffold = isPortrait,
        bitmap = component.previewBitmap,
        onGetBitmap = {
            component.updateBitmapAfterEditing(it, true)
            component.clearDrawing()
        },
        undo = component::undoDraw,
        redo = component::redoDraw,
        paths = component.drawPaths,
        renderCache = component.drawRenderCache,
        isDetectingFaces = component.isDetectingFaces,
        onDetectFaces = { bitmap, useYuNet ->
            component.detectDrawFaces(bitmap, useYuNet) {
                AppToastHost.showToast(R.string.faces_not_found)
            }
        },
        lastPaths = component.drawLastPaths,
        undonePaths = component.drawUndonePaths,
        addPath = component::addPathToDrawList,
        onApplySpotHeal = component::applySpotHeal,
        drawMode = component.drawMode,
        onUpdateDrawMode = component::updateDrawMode,
        drawPathMode = component.drawPathMode,
        onUpdateDrawPathMode = component::updateDrawPathMode,
        drawLineStyle = component.drawLineStyle,
        onUpdateDrawLineStyle = component::updateDrawLineStyle,
        helperGridParams = component.helperGridParams,
        onUpdateHelperGridParams = component::updateHelperGridParams,
        onRemovePath = component::removePath
    )

    EraseBackgroundEditOption(
        visible = showEraseBackground,
        onDismiss = {
            showEraseBackground = false
            component.clearErasing()
        },
        useScaffold = isPortrait,
        bitmap = component.previewBitmap,
        onGetBitmap = { bitmap, saveSize ->
            component.updateBitmapAfterEditing(
                bitmap = bitmap,
                saveOriginalSize = saveSize
            )
        },
        clearErasing = component::clearErasing,
        undo = component::undoErase,
        redo = component::redoErase,
        paths = component.erasePaths,
        lastPaths = component.eraseLastPaths,
        undonePaths = component.eraseUndonePaths,
        addPath = component::addPathToEraseList,
        drawPathMode = component.drawPathMode,
        onUpdateDrawPathMode = component::updateDrawPathMode,
        autoBackgroundRemover = component.getBackgroundRemover(),
        helperGridParams = component.helperGridParams,
        onUpdateHelperGridParams = component::updateHelperGridParams
    )

    ToneCurvesEditOption(
        visible = showApplyCurves,
        onDismiss = { showApplyCurves = false },
        useScaffold = isPortrait,
        bitmap = component.previewBitmap,
        editorState = component.imageCurvesEditorState,
        onResetState = component::resetImageCurvesEditorState,
        onGetBitmap = {
            component.updateBitmapAfterEditing(it, true)
        }
    )
}


private enum class StudioEditorPanel(val label: Int) {
    Creative(R.string.studio_editor_creative_tab),
    Geometry(R.string.resize),
    Output(R.string.studio_editor_output),
    Details(R.string.studio_editor_details)
}

@Composable
private fun StudioEditorTool(icon: ImageVector, label: Int, enabled: Boolean, onClick: () -> Unit) {
    Column(Modifier.widthIn(min = 70.dp).clip(RoundedCornerShape(16.dp))
        .combinedClickable(enabled = enabled, onClick = onClick, role = Role.Button)
        .padding(horizontal = 7.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        GlassPanel(Modifier.size(50.dp), radius = 16.dp) {
            Icon(icon, contentDescription = null, modifier = Modifier.align(Alignment.Center).size(27.dp),
                tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(stringResource(label), fontSize = 12.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
    }
}
