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

package com.t8rin.imagetoolbox.feature.resize_convert.presentation

import com.t8rin.imagetoolbox.core.domain.utils.localizedFormatLabel

import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.t8rin.imagetoolbox.core.domain.image.model.ResizeType
import com.t8rin.imagetoolbox.core.ui.theme.StudioJellyGrid
import com.t8rin.imagetoolbox.core.resources.icons.Link
import kotlin.math.abs
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.image.model.Preset
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoirTheme
import com.t8rin.imagetoolbox.core.ui.theme.GlassProcessingThumbnails
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.Clipboard
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.rememberFileSize
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ShareButton
import com.t8rin.imagetoolbox.core.ui.widget.controls.ImageTransformBar
import com.t8rin.imagetoolbox.core.ui.widget.controls.ResizeImageField
import com.t8rin.imagetoolbox.core.ui.widget.controls.SaveExifWidget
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
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageNotPickedWidget
import com.t8rin.imagetoolbox.core.ui.widget.modifier.detectSwipes
import com.t8rin.imagetoolbox.core.ui.widget.sheets.EditExifSheet
import com.t8rin.imagetoolbox.core.ui.widget.sheets.PickImageFromUrisSheet
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ProcessImagesPreferenceSheet
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ZoomModalSheet
import com.t8rin.imagetoolbox.core.ui.widget.utils.AutoContentBasedColors
import com.t8rin.imagetoolbox.feature.compare.presentation.components.CompareSheet
import com.t8rin.imagetoolbox.feature.resize_convert.presentation.screenLogic.ResizeAndConvertComponent
import com.t8rin.imagetoolbox.feature.settings.presentation.components.RawDevelopSettingsCard

@Composable
fun ResizeAndConvertContent(component: ResizeAndConvertComponent) {
    GlassNoirTheme {
        ResizeAndConvertContentBody(component)
    }
}

@Composable
private fun ResizeAndConvertContentBody(
    component: ResizeAndConvertComponent
) {
    AutoContentBasedColors(component.bitmap)

    val imagePicker = rememberImagePicker { uris: List<Uri> ->
        component.setUris(
            uris = uris
        )
    }

    val pickImage = imagePicker::pickImage

    AutoFilePicker(
        onAutoPick = pickImage,
        isPickedAlready = !component.initialUris.isNullOrEmpty()
    )

    val saveBitmaps: (oneTimeSaveLocationUri: String?) -> Unit = {
        component.saveBitmaps(
            oneTimeSaveLocationUri = it
        )
    }

    var showResetDialog by rememberSaveable { mutableStateOf(false) }
    var showOriginal by rememberSaveable { mutableStateOf(false) }

    var showPickImageFromUrisSheet by rememberSaveable { mutableStateOf(false) }

    var showEditExifDialog by rememberSaveable { mutableStateOf(false) }

    val isPortrait by isPortraitOrientationAsState()

    var showExitDialog by rememberSaveable { mutableStateOf(false) }

    val onBack = {
        if (component.haveChanges) showExitDialog = true
        else component.onGoBack()
    }

    var showZoomSheet by rememberSaveable { mutableStateOf(false) }
    var showCompareSheet by rememberSaveable { mutableStateOf(false) }

    CompareSheet(
        data = component.bitmap to component.previewBitmap,
        visible = showCompareSheet,
        onDismiss = {
            showCompareSheet = false
        }
    )

    ZoomModalSheet(
        data = if (showOriginal || !component.shouldShowPreview || component.previewBitmap == null)
            component.bitmap else component.previewBitmap,
        visible = showZoomSheet,
        onDismiss = {
            showZoomSheet = false
        }
    )

    val outputAvailable = component.previewBitmap != null && component.shouldShowPreview
    var showFolderSelectionDialog by rememberSaveable { mutableStateOf(false) }
    var showOneTimeImagePickingDialog by rememberSaveable { mutableStateOf(false) }
    var editSheetData by remember { mutableStateOf(listOf<Uri>()) }
    // Preserve edited EXIF state when moving between tabs; clear it only when switching to multiple images.
    LaunchedEffect(component.uris?.size) {
        if (component.uris?.size != 1) {
            showEditExifDialog = false
            component.updateExif(null)
        }
    }

    ResizeStudioLayout(
        hasImage = component.bitmap != null,
        busy = component.isImageLoading || component.isSaving,
        hasChanges = component.haveChanges,
        canUndo = component.canUndo,
        canRedo = component.canRedo,
        sourceSize = rememberFileSize(component.selectedUri),
        outputSize = component.imageInfo.sizeInBytes.toLong(),
        format = component.imageInfo.imageFormat.title.localizedFormatLabel(),
        showingOriginal = showOriginal || !outputAvailable,
        outputAvailable = outputAvailable,
        onOriginal = { showOriginal = true },
        onOutput = { showOriginal = false },
        onBack = onBack,
        onReset = { showResetDialog = true },
        onCompare = { showCompareSheet = true },
        onZoom = { showZoomSheet = true },
        onUndo = component::undo,
        onRedo = component::redo,
        onReplace = pickImage,
        onReplaceLong = { showOneTimeImagePickingDialog = true },
        onSave = { saveBitmaps(null) },
        onSaveLong = { showFolderSelectionDialog = true },
        actions = {
            ShareButton(
                enabled = component.bitmap != null,
                onShare = component::performSharing,
                onCopy = { component.cacheCurrentImage(Clipboard::copy) },
                onEdit = { component.cacheImages { editSheetData = it } }
            )
        },
        preview = {
            ImageContainer(
                modifier = Modifier.fillMaxSize().detectSwipes(
                    onSwipeRight = component::selectLeftUri,
                    onSwipeLeft = component::selectRightUri
                ),
                imageInside = true,
                showOriginal = showOriginal || !outputAvailable,
                previewBitmap = component.previewBitmap,
                originalBitmap = component.bitmap,
                isLoading = component.isImageLoading,
                shouldShowPreview = component.shouldShowPreview
            )
        },
        thumbnails = {
            if ((component.uris?.size ?: 0) > 1) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        GlassProcessingThumbnails(component.uris, component.selectedUri, component::updateSelectedUri)
                    }
                    TextButton(onClick = { showPickImageFromUrisSheet = true }) {
                        Text(stringResource(R.string.images, component.uris?.size ?: 0), fontSize = 11.sp)
                    }
                }
            }
        },
        controls = { tab ->
            when (tab) {
                ResizeStudioTab.Resize -> ResizeControls(component)
                ResizeStudioTab.Format -> {
                    Text(stringResource(R.string.image_format), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    ImageFormatSelector(
                        value = component.imageInfo.imageFormat,
                        onValueChange = component::setImageFormat,
                        quality = component.imageInfo.quality,
                        studioCompact = true,
                        title = {}
                    )
                    // setImageFormat and setQuality already perform native quality coercion.
                    // Do not reset quality when this tab rejoins composition.
                    QualitySelector(
                        imageFormat = component.imageInfo.imageFormat,
                        quality = component.imageInfo.quality,
                        onQualityChange = component::setQuality,
                        autoCoerce = false
                    )
                }
                ResizeStudioTab.Image -> {
                    val preset = component.presetSelected
                    val canRotate = !(preset is Preset.AspectRatio && preset.ratio != 1f)
                    Text(stringResource(R.string.image), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    if (component.uris?.size == 1) ImageTransformBar(
                        onEditExif = { showEditExifDialog = true },
                        onRotateLeft = component::rotateLeft,
                        onFlip = component::flip,
                        imageFormat = component.imageInfo.imageFormat,
                        onRotateRight = component::rotateRight,
                        canRotate = canRotate
                    ) else ImageTransformBar(
                        onRotateLeft = component::rotateLeft,
                        onFlip = component::flip,
                        onRotateRight = component::rotateRight,
                        canRotate = canRotate
                    )
                    RawDevelopSettingsCard(uri = component.selectedUri, onSettingsChanged = component::calculatePreview)
                    if (component.uris?.size != 1) SaveExifWidget(
                        imageFormat = component.imageInfo.imageFormat,
                        checked = component.keepExif,
                        onCheckedChange = component::setKeepExif
                    )
                }
                ResizeStudioTab.Options -> {
                    Text(stringResource(R.string.scaling), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    ScaleModeSelector(value = component.imageInfo.imageScaleMode, onValueChange = component::setImageScaleMode,
                        syncDefaultOnEntry = false)
                    OutlinedButton(onClick = { showOneTimeImagePickingDialog = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.studio_editor_sources))
                    }
                    OutlinedButton(onClick = { showFolderSelectionDialog = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.studio_editor_save_options))
                    }
                }
            }
        },
        emptyContent = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ImageNotPickedWidget(workspaceEntry = true, onPickImage = pickImage)
                TextButton(onClick = { showOneTimeImagePickingDialog = true }) {
                    Text(stringResource(R.string.studio_editor_sources))
                }
            }
        }
    )
    ProcessImagesPreferenceSheet(
        uris = editSheetData, visible = editSheetData.isNotEmpty(),
        onDismiss = { editSheetData = emptyList() }, onNavigate = component.onNavigate
    )
    OneTimeSaveLocationSelectionDialog(
        visible = showFolderSelectionDialog,
        onDismiss = { showFolderSelectionDialog = false },
        onSaveRequest = saveBitmaps,
        formatForFilenameSelection = component.getFormatForFilenameSelection()
    )
    OneTimeImagePickingDialog(
        onDismiss = { showOneTimeImagePickingDialog = false },
        picker = Picker.Multiple, imagePicker = imagePicker,
        visible = showOneTimeImagePickingDialog
    )

    ResetDialog(
        visible = showResetDialog,
        onDismiss = { showResetDialog = false },
        onReset = component::resetValues
    )

    val transformations by remember(component.imageInfo, component.presetSelected) {
        derivedStateOf(component::getTransformations)
    }

    PickImageFromUrisSheet(
        transformations = transformations,
        visible = showPickImageFromUrisSheet,
        onDismiss = {
            showPickImageFromUrisSheet = false
        },
        uris = component.uris,
        selectedUri = component.selectedUri,
        onUriPicked = component::updateSelectedUri,
        onUriRemoved = component::updateUrisSilently,
        columns = if (isPortrait) 2 else 4,
    )

    EditExifSheet(
        visible = showEditExifDialog,
        onDismiss = {
            showEditExifDialog = false
        },
        exif = component.exif,
        onClearExif = component::clearExif,
        onUpdateTag = component::updateExifByTag,
        onRemoveTag = component::removeExifTag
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


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ResizeControls(component: ResizeAndConvertComponent) {
    val info = component.imageInfo
    val original = component.originalSize
    var locked by rememberSaveable { mutableStateOf(true) }
    var showMorePresets by rememberSaveable { mutableStateOf(false) }
    var showMethods by rememberSaveable { mutableStateOf(false) }
    val rotated = abs(info.rotationDegrees) % 180f != 0f
    val originalWidth = if (rotated) original?.height ?: 0 else original?.width ?: 0
    val originalHeight = if (rotated) original?.width ?: 0 else original?.height ?: 0
    val target1080 = remember(originalWidth, originalHeight) {
        fit1080Dimensions(originalWidth, originalHeight)
    }
    val index = when {
        target1080 != null && info.width == target1080.first && info.height == target1080.second &&
            (info.width != originalWidth || info.height != originalHeight) -> 2
        component.presetSelected == Preset.Original || (info.width == originalWidth && info.height == originalHeight) -> 0
        component.presetSelected == Preset.Percentage(50) -> 1
        else -> 3
    }
    val toggleLock = { locked = !locked }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.studio_resize_dimensions), fontWeight = FontWeight.Bold,
            fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(stringResource(R.string.studio_resize_pixels), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
    }
    ResizeImageField(
        imageInfo = info,
        originalSize = original,
        onWidthChange = { width ->
            if (locked && width > 0) {
                val ratio = if (info.width > 0 && info.height > 0) info.height.toDouble() / info.width
                    else if (originalWidth > 0 && originalHeight > 0) originalHeight.toDouble() / originalWidth else 1.0
                val (w, h) = lockedResizeDimensions(width, ratio, isWidth = true)
                component.updateDimensions(w, h)
            } else component.updateWidth(width)
        },
        onHeightChange = { height ->
            if (locked && height > 0) {
                val ratio = if (info.width > 0 && info.height > 0) info.width.toDouble() / info.height
                    else if (originalWidth > 0 && originalHeight > 0) originalWidth.toDouble() / originalHeight else 1.0
                val (w, h) = lockedResizeDimensions(height, ratio, isWidth = false)
                component.updateDimensions(w, h)
            } else component.updateHeight(height)
        },
        showWarning = component.showWarning,
        middleControl = {
            val shape = RoundedCornerShape(10.dp)
            IconButton(onClick = toggleLock, modifier = Modifier.padding(horizontal = 4.dp)
                .size(42.dp).clip(shape).border(1.dp, MaterialTheme.colorScheme.outline, shape)
                .background(if (locked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow)) {
                Icon(Icons.Rounded.Link, contentDescription = stringResource(R.string.studio_resize_keep_ratio),
                    tint = if (locked) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.studio_resize_presets), fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        TextButton(onClick = { showMorePresets = true }, contentPadding = PaddingValues(horizontal = 5.dp)) {
            Text(stringResource(R.string.studio_resize_more_presets), fontSize = 11.sp)
        }
    }
    StudioJellyGrid(
        labels = listOf(stringResource(R.string.original), "50%", "1080p", stringResource(R.string.custom)),
        selectedIndex = index, columns = 4,
        enabled = { it != 2 || target1080 != null },
        onSelect = { i ->
            when (i) {
                0 -> component.updateProfile(Preset.Original)
                1 -> component.updateProfile(Preset.Percentage(50))
                2 -> target1080?.let { component.updateDimensions(it.first, it.second) }
                3 -> showMorePresets = true
            }
        }
    )
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.studio_resize_keep_ratio), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Switch(checked = locked, onCheckedChange = { locked = it })
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .6f))
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.studio_resize_method), fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f))
        OutlinedButton(onClick = { showMethods = true }, contentPadding = PaddingValues(horizontal = 12.dp)) {
            Text(stringResource(when (info.resizeType) {
                is ResizeType.Explicit -> R.string.explicit
                is ResizeType.Flexible -> R.string.flexible
                is ResizeType.CenterCrop -> R.string.crop
                is ResizeType.Fit -> R.string.fit
            }), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("  ⌄", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (showMorePresets) ModalBottomSheet(onDismissRequest = { showMorePresets = false }) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(12.dp)) {
            PresetSelector(
                value = component.presetSelected,
                includeTelegramOption = true,
                includeAspectRatioOption = true,
                onValueChange = component::updateProfile,
                imageInfo = info,
                imageExportProfilesHolder = component
            )
            TextButton(onClick = { showMorePresets = false }, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.apply))
            }
        }
    }
    if (showMethods) ModalBottomSheet(onDismissRequest = { showMethods = false }) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(12.dp)) {
            ResizeTypeSelector(enabled = component.bitmap != null, value = info.resizeType, onValueChange = component::setResizeType)
            TextButton(onClick = { showMethods = false }, modifier = Modifier.align(Alignment.End)) {
                Text(stringResource(R.string.apply))
            }
        }
    }
}
