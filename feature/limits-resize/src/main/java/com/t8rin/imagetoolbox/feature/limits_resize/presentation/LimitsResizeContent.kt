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

package com.t8rin.imagetoolbox.feature.limits_resize.presentation

import com.t8rin.imagetoolbox.core.domain.utils.localizedFormatLabel

import android.net.Uri
import android.graphics.Bitmap
import androidx.compose.runtime.produceState
import kotlinx.coroutines.CancellationException
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface
import com.t8rin.imagetoolbox.core.ui.theme.StudioJellyGrid
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoirTheme
import com.t8rin.imagetoolbox.core.ui.theme.GlassProcessingSection
import com.t8rin.imagetoolbox.core.ui.theme.GlassProcessingPreview
import com.t8rin.imagetoolbox.core.ui.theme.GlassProcessingStatus
import com.t8rin.imagetoolbox.core.ui.theme.GlassProcessingAdvancedSection
import com.t8rin.imagetoolbox.core.ui.theme.GlassProcessingSummary
import com.t8rin.imagetoolbox.core.ui.theme.GlassProcessingTabs
import com.t8rin.imagetoolbox.core.ui.theme.GlassProcessingThumbnails
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.Clipboard
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.rememberFileSize
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.theme.StudioProcessingWorkspace
import com.t8rin.imagetoolbox.core.ui.theme.StudioProcessingActions
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ShareButton
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ZoomButton
import com.t8rin.imagetoolbox.core.ui.widget.controls.ResizeImageField
import com.t8rin.imagetoolbox.core.ui.widget.controls.SaveExifWidget
import com.t8rin.imagetoolbox.core.ui.widget.controls.UndoRedoButtons
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ImageFormatSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.QualitySelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ScaleModeSelector
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitWithoutSavingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeImagePickingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeSaveLocationSelectionDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedHorizontalScroll
import com.t8rin.imagetoolbox.core.ui.widget.image.AutoFilePicker
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageContainer
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageCounter
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageNotPickedWidget
import com.t8rin.imagetoolbox.core.ui.widget.modifier.detectSwipes
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.sheets.PickImageFromUrisSheet
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ProcessImagesPreferenceSheet
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ZoomModalSheet
import com.t8rin.imagetoolbox.core.ui.widget.text.TopAppBarTitle
import com.t8rin.imagetoolbox.core.ui.widget.utils.AutoContentBasedColors
import com.t8rin.imagetoolbox.feature.limits_resize.presentation.components.AutoRotateLimitBoxToggle
import com.t8rin.imagetoolbox.feature.limits_resize.presentation.components.LimitsResizeSelector
import com.t8rin.imagetoolbox.feature.limits_resize.presentation.screenLogic.LimitsResizeComponent

@Composable
fun LimitsResizeContent(component: LimitsResizeComponent) {
    GlassNoirTheme {
        LimitsResizeContentBody(component)
    }
}

@Composable
private fun LimitsResizeContentBody(
    component: LimitsResizeComponent
) {
    AutoContentBasedColors(component.bitmap)

    val imagePicker = rememberImagePicker { uris: List<Uri> ->
        component.setUris(uris)
    }

    val pickImage = imagePicker::pickImage

    AutoFilePicker(
        onAutoPick = pickImage,
        isPickedAlready = !component.initialUris.isNullOrEmpty()
    )

    var showExitDialog by rememberSaveable { mutableStateOf(false) }

    val onBack = {
        if (component.haveChanges) showExitDialog = true
        else component.onGoBack()
    }

    val saveBitmaps: (oneTimeSaveLocationUri: String?) -> Unit = {
        component.saveBitmaps(
            oneTimeSaveLocationUri = it
        )
    }

    var showPickImageFromUrisSheet by rememberSaveable { mutableStateOf(false) }

    val isPortrait by isPortraitOrientationAsState()

    var section by rememberSaveable { mutableStateOf(0) }
    var showOriginal by rememberSaveable { mutableStateOf(true) }
    val source = component.bitmap
    val plan = component.plannedSize
    val previewState by produceState<Pair<Bitmap?, Boolean>>(null to false, source, plan, component.imageInfo.imageScaleMode, showOriginal) {
        value = null to false
        if (!showOriginal && source != null && plan != null) {
            value = null to true
            val bitmap = try {
                component.renderPlannedPreview(source, plan)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                null
            }
            value = bitmap to false
        }
    }
    val preview = previewState.first
    var showZoomSheet by rememberSaveable { mutableStateOf(false) }

    ZoomModalSheet(
        data = if (showOriginal) component.bitmap else preview ?: component.bitmap,
        visible = showZoomSheet,
        onDismiss = {
            showZoomSheet = false
        }
    )

    StudioProcessingWorkspace(
        workspaceTitle = stringResource(R.string.limits_resize),
        isLoading = component.isImageLoading,
        shouldDisableBackHandler = !component.haveChanges,
        title = {
            TopAppBarTitle(
                title = stringResource(R.string.limits_resize),
                input = component.bitmap,
                isLoading = component.isImageLoading,
                size = rememberFileSize(component.selectedUri)
            )
        },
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
                var editSheetData by remember {
                    mutableStateOf(listOf<Uri>())
                }
                if (component.previewBitmap != null) {
                    ShareButton(
                        enabled = component.canSave,
                        onShare = component::shareBitmaps,
                        onCopy = {
                            component.cacheCurrentImage(Clipboard::copy)
                        },
                        onEdit = {
                            component.cacheImages {
                                editSheetData = it
                            }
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
        underTopAppBarContent = { GlassProcessingStatus() },
        jellyFocus = true,
        controlsKey = section,
        controlsNavigation = {
            GlassPanel(Modifier.fillMaxWidth(), radius = 14.dp, surface = GlassSurface.Navigation) {
                StudioJellyGrid(
                    labels = listOf(stringResource(R.string.studio_limits_bounds), stringResource(R.string.studio_limits_behavior), stringResource(R.string.studio_compress_section_format)),
                    selectedIndex = section,
                    columns = 3,
                    onSelect = { section = it },
                    modifier = Modifier.padding(4.dp)
                )
            }
        },
        imagePreview = {
            GlassPanel(Modifier.fillMaxSize(), radius = 18.dp) {
                Column(Modifier.fillMaxSize().padding(6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    StudioJellyGrid(
                        labels = listOf(stringResource(R.string.original), stringResource(R.string.studio_compress_preview_output)),
                        selectedIndex = if (showOriginal || plan == null) 0 else 1,
                        columns = 2,
                        onSelect = { showOriginal = it == 0 },
                        enabled = { it == 0 || (component.canSave && plan != null) }
                    )
                    Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF090E16))) {
                        ImageContainer(
                            modifier = Modifier.detectSwipes(
                                onSwipeRight = component::selectLeftUri,
                                onSwipeLeft = component::selectRightUri
                            ),
                            imageInside = true,
                            showOriginal = showOriginal || plan == null || !component.canSave,
                            previewBitmap = preview,
                            originalBitmap = component.bitmap,
                            isLoading = component.isImageLoading || previewState.second,
                            shouldShowPreview = true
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
            GlassProcessingThumbnails(
                uris = component.uris,
                selectedUri = component.selectedUri,
                onSelect = component::updateSelectedUri
            )
            when (section) {
                0 -> GlassProcessingSection(title = stringResource(R.string.resize)) {
                    val presets = listOf(512, 1080, 1600, 2048)
                    Text(stringResource(R.string.studio_limits_quick), fontWeight = FontWeight.SemiBold)
                    StudioJellyGrid(
                        labels = presets.map { stringResource(R.string.studio_limits_preset, it) },
                        selectedIndex = presets.indexOfFirst { component.imageInfo.width == it && component.imageInfo.height == it },
                        columns = 4,
                        onSelect = { component.applyLimitPreset(presets[it], presets[it]) },
                        enabled = { component.bitmap != null }
                    )
                    ResizeImageField(
                        imageInfo = component.imageInfo,
                        originalSize = component.originalSize,
                        onWidthChange = component::updateWidth,
                        onHeightChange = component::updateHeight
                    )
                    Text(stringResource(R.string.studio_limits_explain), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    GlassPanel(Modifier.fillMaxWidth(), radius = 12.dp, surface = GlassSurface.Hero) {
                        Column(Modifier.fillMaxWidth().padding(10.dp)) {
                            Text(stringResource(R.string.studio_limits_planned), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                            val size = component.plannedSize
                            Text(
                                if (!component.canSave) stringResource(R.string.studio_limits_set_bounds)
                                else if (size == null) stringResource(R.string.studio_limits_skipped)
                                else stringResource(R.string.studio_limits_dimensions, size.width, size.height),
                                fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                1 -> GlassProcessingSection(title = stringResource(R.string.studio_limits_behavior)) {
                    AutoRotateLimitBoxToggle(
                        value = component.resizeType.autoRotateLimitBox,
                        onClick = component::toggleAutoRotateLimitBox
                    )
                    LimitsResizeSelector(
                        enabled = component.bitmap != null,
                        value = component.resizeType,
                        onValueChange = component::setResizeType
                    )
                    ScaleModeSelector(value = component.imageInfo.imageScaleMode, onValueChange = component::setImageScaleMode)
                }
                else -> GlassProcessingSection(title = stringResource(R.string.image_format)) {
                    GlassProcessingSummary(sourceSize = rememberFileSize(component.selectedUri),
                        outputFormat = component.imageInfo.imageFormat.title.localizedFormatLabel())
                    SaveExifWidget(imageFormat = component.imageInfo.imageFormat, checked = component.keepExif, onCheckedChange = component::setKeepExif)
                    QualitySelector(imageFormat = component.imageInfo.imageFormat, quality = component.imageInfo.quality, onQualityChange = component::setQuality)
                    ImageFormatSelector(value = component.imageInfo.imageFormat, onValueChange = component::setImageFormat, quality = component.imageInfo.quality)
                }
            }
        },
        noDataControls = {
            if (!component.isImageLoading) {
                ImageNotPickedWidget(onPickImage = pickImage)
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
                isPrimaryButtonVisible = component.canSave,
                roundedSave = true,
                onSecondaryButtonClick = pickImage,
                onPrimaryButtonClick = {
                    saveBitmaps(null)
                },
                onPrimaryButtonLongClick = {
                    showFolderSelectionDialog = true
                },
                actions = {
                    actions()
                },
                onSecondaryButtonLongClick = {
                    showOneTimeImagePickingDialog = true
                }
            )
            OneTimeSaveLocationSelectionDialog(
                visible = showFolderSelectionDialog,
                onDismiss = { showFolderSelectionDialog = false },
                onSaveRequest = saveBitmaps,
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
            if (component.bitmap == null) {
                TopAppBarEmoji()
            }
            ZoomButton(
                onClick = { showZoomSheet = true },
                visible = component.bitmap != null,
            )
        },
        canShowScreenData = component.bitmap != null
    )

    LoadingDialog(
        visible = component.isSaving,
        done = component.done,
        left = component.uris?.size ?: 1,
        onCancelLoading = component::cancelSaving
    )

    PickImageFromUrisSheet(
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

    ExitWithoutSavingDialog(
        onExit = component.onGoBack,
        onDismiss = { showExitDialog = false },
        visible = showExitDialog
    )
}
