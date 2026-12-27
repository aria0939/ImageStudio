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
import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush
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
import com.t8rin.imagetoolbox.core.ui.theme.StudioJellyGrid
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
    var splitCompare by rememberSaveable { mutableStateOf(false) }
    var splitFraction by rememberSaveable { mutableStateOf(.5f) }
    var showExitDialog by rememberSaveable { mutableStateOf(false) }

    val imageInfo = component.imageInfo

    val imagePicker = rememberImagePicker(onSuccess = { uri: Uri ->
        showOriginal = false
        splitCompare = false
        splitFraction = .5f
        component.setUri(uri)
    })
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
        data = if (showOriginal || !component.shouldShowPreview || component.previewBitmap == null)
            component.initialBitmap else component.previewBitmap,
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

    val canSplit = canPreview && component.initialBitmap != null && !component.isImageLoading
    val workspaceCanvas: @Composable (Modifier) -> Unit = { modifier ->
        GlassPanel(modifier, radius = 18.dp) {
            Column(Modifier.fillMaxSize()) {
                if (hasImage) {
                    // One integrated header, like Crop; the preview modes never consume a separate panel.
                    StudioJellyGrid(
                        labels = listOf(
                            stringResource(R.string.original),
                            stringResource(R.string.studio_editor_edited),
                            stringResource(R.string.studio_editor_split)
                        ),
                        selectedIndex = when {
                            splitCompare && canSplit -> 2
                            showOriginal || !canPreview -> 0
                            else -> 1
                        },
                        columns = 3,
                        onSelect = { index ->
                            showOriginal = index == 0
                            splitCompare = index == 2
                        },
                        enabled = { index -> index == 0 || (index == 1 && canPreview) || (index == 2 && canSplit) },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
                Box(
                    Modifier.fillMaxWidth().weight(1f)
                        .padding(horizontal = 7.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                        .clipToBounds(),
                    contentAlignment = Alignment.Center
                ) {
                    if (splitCompare && canSplit) {
                        val original = component.initialBitmap
                        val edited = component.previewBitmap
                        if (original != null && edited != null) {
                            val canvasLabel = stringResource(R.string.studio_editor_split_canvas)
                            EditorSplitPreview(original, edited, splitFraction,
                                Modifier.fillMaxSize().semantics { contentDescription = canvasLabel })
                        }
                    } else if (hasImage || component.isImageLoading) {
                        ImageContainer(
                            imageInside = true,
                            modifier = Modifier.fillMaxSize().padding(4.dp),
                            showOriginal = showOriginal || !canPreview,
                            previewBitmap = component.previewBitmap,
                            originalBitmap = component.initialBitmap,
                            isLoading = component.isImageLoading,
                            shouldShowPreview = component.shouldShowPreview
                        )
                    } else {
                        Column(Modifier.padding(20.dp),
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
                if (splitCompare && canSplit) {
                    val dividerLabel = stringResource(R.string.studio_editor_divider)
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(stringResource(R.string.original), fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Slider(value = splitFraction, onValueChange = { splitFraction = it },
                            modifier = Modifier.weight(1f).semantics { contentDescription = dividerLabel })
                        Text(stringResource(R.string.studio_editor_edited), fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    val workspaceTabs: @Composable () -> Unit = {
        GlassPanel(Modifier.fillMaxWidth(), radius = 14.dp, surface = GlassSurface.Navigation) {
            StudioJellyGrid(
                labels = StudioEditorPanel.entries.map { stringResource(it.label) },
                selectedIndex = panel.ordinal,
                columns = 4,
                onSelect = { panel = StudioEditorPanel.entries[it] },
                enabled = { hasImage },
                modifier = Modifier.padding(4.dp)
            )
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
                                val editEnabled = hasImage && !component.isImageLoading
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StudioEditorTool(Icons.Rounded.CropSmall, R.string.crop, editEnabled, Modifier.weight(1f)) { showCropper = true }
                                    StudioEditorTool(Icons.Rounded.AutoFixHigh, R.string.filter, editEnabled, Modifier.weight(1f)) { showFiltering = true }
                                    StudioEditorTool(Icons.Outlined.Curve, R.string.studio_editor_curves, editEnabled, Modifier.weight(1f)) { showApplyCurves = true }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StudioEditorTool(Icons.Rounded.Draw, R.string.draw, editEnabled, Modifier.weight(1f)) { showDrawing = true }
                                    StudioEditorTool(Icons.Rounded.Eraser, R.string.studio_editor_erase, editEnabled, Modifier.weight(1f)) { showEraseBackground = true }
                                    StudioEditorTool(Icons.Rounded.Exif, R.string.edit_exif, editEnabled, Modifier.weight(1f)) { showEditExifDialog = true }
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
                                ShowOriginalButton(canShow = component.canShow(), onStateChange = { if (it) splitCompare = false; showOriginal = it })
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
        val compactCanvasHeight = (maxHeight * (if (splitCompare && canSplit) .44f else .39f)).coerceIn(165.dp, 360.dp)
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
                }
                workspaceTabs()
                workspaceControls(Modifier.weight(1f))
            }
            GlassPanel(Modifier.fillMaxWidth().padding(bottom = 5.dp), surface = GlassSurface.Navigation) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.clip(RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))) {
                        UndoRedoButtons(canUndo = component.canUndo && !component.isSaving,
                            canRedo = component.canRedo && !component.isSaving,
                            onUndo = component::undo, onRedo = component::redo)
                    }
                    Column(Modifier.widthIn(min = 52.dp).height(54.dp).clip(RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        .combinedClickable(enabled = !component.isSaving, role = Role.Button,
                            onClick = pickImage, onLongClick = { showOneTimeImagePickingDialog = true })
                        .padding(horizontal = 5.dp), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center) {
                        Icon(Icons.Rounded.AddPhotoAlt, null, Modifier.size(22.dp))
                        Text(stringResource(R.string.studio_crop_replace), fontSize = 10.sp, maxLines = 1,
                            overflow = TextOverflow.Ellipsis)
                    }
                    Row(Modifier.weight(1f).heightIn(min = 54.dp).clip(CircleShape)
                        .background(if (canSave) Brush.horizontalGradient(listOf(Color(0xFF52A7FF), Color(0xFF2342C8)))
                            else androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.surfaceVariant))
                        .border(1.dp, if (canSave) Color(0xFF9CD9FF) else MaterialTheme.colorScheme.outline, CircleShape)
                        .combinedClickable(enabled = canSave, role = Role.Button,
                            onClick = { saveBitmap(null) }, onLongClick = { showFolderSelectionDialog = true },
                            onLongClickLabel = stringResource(R.string.studio_editor_save_options))
                        .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        val color = if (canSave) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        Box(Modifier.size(28.dp).clip(CircleShape).background(color.copy(alpha = .16f)),
                            contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Check, null, Modifier.size(20.dp), color)
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.save), color = color, fontWeight = FontWeight.Bold,
                            fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

/**
 * A live wipe of the actual original and encoded-preview bitmaps.
 * Both layers fit the same viewport independently (never stretch or modify input).
 * Clipping is mirrored for RTL and both layers are clipped, including transparency.
 */
@Composable
private fun EditorSplitPreview(
    original: Bitmap,
    edited: Bitmap,
    fraction: Float,
    modifier: Modifier = Modifier
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val shownFraction = fraction.coerceIn(0f, 1f)
    val lineFraction = if (rtl) 1f - shownFraction else shownFraction
    val originalImage = remember(original) { original.asImageBitmap() }
    val editedImage = remember(edited) { edited.asImageBitmap() }
    Box(modifier.clipToBounds()) {
        // Keep both images in the exact same viewport. A transparent edited area cannot
        // accidentally expose the original on the edited half.
        Image(
            bitmap = originalImage, contentDescription = null, contentScale = ContentScale.Fit,
            modifier = Modifier.matchParentSize().drawWithContent {
                val split = size.width * lineFraction
                clipRect(left = if (rtl) split else 0f, right = if (rtl) size.width else split) {
                    this@drawWithContent.drawContent()
                }
            }
        )
        Image(
            bitmap = editedImage, contentDescription = null, contentScale = ContentScale.Fit,
            modifier = Modifier.matchParentSize().drawWithContent {
                val split = size.width * lineFraction
                clipRect(left = if (rtl) 0f else split, right = if (rtl) split else size.width) {
                    this@drawWithContent.drawContent()
                }
            }
        )
        Canvas(Modifier.matchParentSize()) {
            val x = size.width * lineFraction
            drawLine(Color.Black.copy(alpha = .55f), Offset(x, 0f), Offset(x, size.height), 4.dp.toPx())
            drawLine(Color.White, Offset(x, 0f), Offset(x, size.height), 2.dp.toPx())
            val center = Offset(x, size.height / 2f)
            if (lineFraction > .05f && lineFraction < .95f) {
                drawCircle(Color(0xFF173B63), 13.dp.toPx(), center)
                drawCircle(Color.White, 4.dp.toPx(), center)
            }
        }
    }
}

@Composable
private fun StudioEditorTool(
    icon: ImageVector, label: Int, enabled: Boolean, modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Column(modifier.heightIn(min = 70.dp).clip(shape)
        .background(MaterialTheme.colorScheme.surfaceContainerLow)
        .border(1.dp, MaterialTheme.colorScheme.outline, shape)
        .combinedClickable(enabled = enabled, onClick = onClick, role = Role.Button)
        .padding(horizontal = 5.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(25.dp),
            tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        Text(stringResource(label), fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
