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

package com.t8rin.imagetoolbox.feature.watermarking.presentation

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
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
import androidx.core.net.toUri
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ImageReset
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.Clipboard
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface
import com.t8rin.imagetoolbox.core.ui.theme.StudioJellyGrid
import com.t8rin.imagetoolbox.core.ui.theme.StudioProcessingWorkspace
import com.t8rin.imagetoolbox.core.ui.theme.StudioProcessingActions
import com.t8rin.imagetoolbox.core.ui.widget.buttons.CompareButton
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ShareButton
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ShowOriginalButton
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ZoomButton
import com.t8rin.imagetoolbox.core.ui.widget.controls.SaveExifWidget
import com.t8rin.imagetoolbox.core.ui.widget.controls.UndoRedoButtons
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ImageFormatSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.QualitySelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.StylePresetSelector
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitWithoutSavingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeImagePickingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeSaveLocationSelectionDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ResetDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedHorizontalScroll
import com.t8rin.imagetoolbox.core.ui.widget.image.AutoFilePicker
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageContainer
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageCounter
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageNotPickedWidget
import com.t8rin.imagetoolbox.core.ui.widget.image.ImagePager
import com.t8rin.imagetoolbox.core.ui.widget.modifier.detectSwipes
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.sheets.PickImageFromUrisSheet
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ProcessImagesPreferenceSheet
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ZoomModalSheet
import com.t8rin.imagetoolbox.core.ui.widget.utils.AutoContentBasedColors
import com.t8rin.imagetoolbox.feature.compare.presentation.components.CompareSheet
import com.t8rin.imagetoolbox.feature.watermarking.presentation.components.HiddenWatermarkInfo
import com.t8rin.imagetoolbox.feature.watermarking.presentation.components.WatermarkDataSelector
import com.t8rin.imagetoolbox.feature.watermarking.domain.WatermarkPlacementPreset
import com.t8rin.imagetoolbox.feature.watermarking.domain.supportsQuickPlacement
import com.t8rin.imagetoolbox.feature.watermarking.presentation.components.selectors.CommonParamsContent
import com.t8rin.imagetoolbox.feature.watermarking.presentation.components.selectors.DigitalParamsContent
import com.t8rin.imagetoolbox.feature.watermarking.presentation.components.selectors.ImageParamsContent
import com.t8rin.imagetoolbox.feature.watermarking.presentation.components.selectors.StampParamsContent
import com.t8rin.imagetoolbox.feature.watermarking.presentation.components.selectors.TextParamsContent
import com.t8rin.imagetoolbox.feature.watermarking.presentation.components.WatermarkingTypeSelector
import com.t8rin.imagetoolbox.feature.watermarking.presentation.model.summary
import com.t8rin.imagetoolbox.feature.watermarking.presentation.model.toStyle
import com.t8rin.imagetoolbox.feature.watermarking.presentation.screenLogic.WatermarkingComponent

@Composable
fun WatermarkingContent(
    component: WatermarkingComponent
) {
    AutoContentBasedColors(
        model = component.selectedUri
    )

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


    val isPortrait by isPortraitOrientationAsState()

    var showZoomSheet by rememberSaveable { mutableStateOf(false) }
    var showExitDialog by rememberSaveable { mutableStateOf(false) }
    var showOriginal by rememberSaveable { mutableStateOf(false) }
    var showPickImageFromUrisSheet by rememberSaveable { mutableStateOf(false) }
    var showCompareSheet by rememberSaveable { mutableStateOf(false) }
    var showResetDialog by rememberSaveable { mutableStateOf(false) }
    var hiddenWatermarkPreviewUri by remember { mutableStateOf<Uri?>(null) }

    var section by rememberSaveable { mutableStateOf(0) }
    val params = component.watermarkParams
    val canvasLabel = stringResource(R.string.studio_watermark_canvas)

    StudioProcessingWorkspace(
        workspaceTitle = stringResource(R.string.studio_watermark_title),
        jellyFocus = true,
        previewFraction = .34f,
        previewMaxHeight = 320.dp,
        controlsKey = section,
        clearFocusOnBackgroundTap = false,
        underTopAppBarContent = {},
        controlsNavigation = {
            GlassPanel(Modifier.fillMaxWidth(), radius = 14.dp, surface = GlassSurface.Navigation) {
                StudioJellyGrid(
                    labels = listOf(
                        stringResource(R.string.studio_watermark_mark),
                        stringResource(R.string.studio_watermark_placement),
                        stringResource(R.string.studio_watermark_style),
                        stringResource(R.string.studio_watermark_export)
                    ),
                    selectedIndex = section,
                    columns = 4,
                    onSelect = { section = it },
                    modifier = Modifier.padding(4.dp)
                )
            }
        },
        isLoading = component.isImageLoading,
        shouldDisableBackHandler = !component.haveChanges,
        title = {
            Text(
                stringResource(R.string.studio_watermark_subtitle, component.uris.size),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        onGoBack = {
            if (component.haveChanges) showExitDialog = true
            else component.onGoBack()
        },
        topAppBarPersistentActions = {
            if (component.previewBitmap == null) TopAppBarEmoji()
            CompareButton(
                onClick = { showCompareSheet = true },
                visible = component.previewBitmap != null && component.internalBitmap != null
            )
            ZoomButton(
                onClick = { showZoomSheet = true },
                visible = component.previewBitmap != null
            )
        },
        actions = {
            val state = rememberScrollState()
            Row(
                modifier = Modifier
                    .fadingEdges(state)
                    .enhancedHorizontalScroll(state),
                verticalAlignment = Alignment.CenterVertically
            ) {
                var editSheetData by remember {
                    mutableStateOf(listOf<Uri>())
                }
                ShareButton(
                    enabled = component.previewBitmap != null,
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
                EnhancedIconButton(
                    enabled = component.internalBitmap != null,
                    onClick = { showResetDialog = true }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ImageReset,
                        contentDescription = stringResource(R.string.reset_image)
                    )
                }
                if (component.internalBitmap != null) {
                    ShowOriginalButton(
                        onStateChange = {
                            showOriginal = it
                        }
                    )
                }
                UndoRedoButtons(
                        canUndo = component.canUndo,
                        canRedo = component.canRedo,
                        onUndo = component::undo,
                        onRedo = component::redo,
                    modifier = Modifier.padding(2.dp)
                )
            }
        },
        imagePreview = {
            GlassPanel(Modifier.fillMaxSize(), radius = 18.dp) {
                ImageContainer(
                    modifier = Modifier.fillMaxSize()
                        .semantics { contentDescription = canvasLabel }
                        .detectSwipes(
                            onSwipeRight = component::selectLeftUri,
                            onSwipeLeft = component::selectRightUri
                        ),
                    imageInside = true,
                    showOriginal = showOriginal,
                    previewBitmap = component.previewBitmap,
                    originalBitmap = component.internalBitmap,
                    isLoading = component.isImageLoading,
                    shouldShowPreview = true
                )
            }
        },
        controls = {
            when (section) {
                0 -> GlassPanel(Modifier.fillMaxWidth(), radius = 16.dp) {
                    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.studio_watermark_content),
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        ImageCounter(
                            imageCount = component.uris.size.takeIf { it > 1 },
                            onRepick = { showPickImageFromUrisSheet = true }
                        )
                        WatermarkingTypeSelector(
                            value = params,
                            onValueChange = component::updateWatermarkParams
                        )
                        WatermarkDataSelector(
                            value = params,
                            onValueChange = component::updateWatermarkParams
                        )
                        HiddenWatermarkInfo(
                            hiddenWatermark = component.currentHiddenWatermark,
                            isLoading = component.isCheckingHiddenWatermark,
                            onImageClick = { hiddenWatermarkPreviewUri = it.uri.toUri() }
                        )
                        DigitalParamsContent(params, component::updateWatermarkParams)
                    }
                }
                1 -> {
                    if (params.supportsQuickPlacement()) {
                        GlassPanel(Modifier.fillMaxWidth(), radius = 16.dp) {
                            Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.studio_watermark_quick),
                                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                val presets = WatermarkPlacementPreset.entries
                                StudioJellyGrid(
                                    labels = listOf(
                                        stringResource(R.string.studio_watermark_center),
                                        stringResource(R.string.studio_watermark_diagonal),
                                        stringResource(R.string.studio_watermark_subtle)
                                    ),
                                    selectedIndex = presets.indexOfFirst { it.applyTo(params) == params },
                                    columns = 3,
                                    onSelect = { component.applyPlacementPreset(presets[it]) }
                                )
                                Text(stringResource(R.string.studio_watermark_quick_tip),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    GlassPanel(Modifier.fillMaxWidth(), radius = 16.dp) {
                        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(stringResource(R.string.studio_watermark_fine),
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            CommonParamsContent(params, component::updateWatermarkParams)
                            StampParamsContent(params, component::updateWatermarkParams, showAppearance = false)
                        }
                    }
                }
                2 -> GlassPanel(Modifier.fillMaxWidth(), radius = 16.dp) {
                    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.studio_watermark_style_title),
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        StylePresetSelector(
                            currentStyle = params.toStyle(),
                            styles = component.styles,
                            listStateKey = "WATERMARKING_STYLES",
                            summary = { it.summary() },
                            onApply = component::applyStyle,
                            onSave = component::saveStyle,
                            onDelete = component::deleteStyle
                        )
                        TextParamsContent(params, component::updateWatermarkParams)
                        ImageParamsContent(params, component::updateWatermarkParams)
                        StampParamsContent(params, component::updateWatermarkParams, showPlacement = false)
                    }
                }
                else -> GlassPanel(Modifier.fillMaxWidth(), radius = 16.dp) {
                    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.studio_watermark_output),
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        SaveExifWidget(
                            checked = component.keepExif,
                            imageFormat = component.imageFormat,
                            onCheckedChange = component::toggleKeepExif
                        )
                        QualitySelector(
                            imageFormat = component.imageFormat,
                            quality = component.quality,
                            onQualityChange = component::setQuality
                        )
                        ImageFormatSelector(
                            value = component.imageFormat,
                            onValueChange = component::setImageFormat,
                            quality = component.quality
                        )
                    }
                }
            }
        },
        buttons = {
            val saveBitmaps: (oneTimeSaveLocationUri: String?) -> Unit = { oneTimeSaveLocationUri ->
                component.saveBitmaps(
                    oneTimeSaveLocationUri = oneTimeSaveLocationUri
                )
            }
            var showFolderSelectionDialog by rememberSaveable {
                mutableStateOf(false)
            }
            var showOneTimeImagePickingDialog by rememberSaveable {
                mutableStateOf(false)
            }
            StudioProcessingActions(
                primaryButtonText = stringResource(R.string.save),
                roundedSave = true,
                isPrimaryButtonEnabled = component.previewBitmap != null && !component.isSaving && !component.isImageLoading,
                isNoData = component.uris.isEmpty(),
                onSecondaryButtonClick = pickImage,
                onPrimaryButtonClick = {
                    saveBitmaps(null)
                },
                onPrimaryButtonLongClick = {
                    showFolderSelectionDialog = true
                },
                actions = it,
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
        noDataControls = {
            ImageNotPickedWidget(workspaceEntry = true, onPickImage = pickImage)
        },
        canShowScreenData = component.uris.isNotEmpty()
    )

    val transformations by remember(component.previewBitmap) {
        derivedStateOf {
            listOf(
                component.getWatermarkTransformation()
            )
        }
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

    ResetDialog(
        visible = showResetDialog,
        onDismiss = { showResetDialog = false },
        title = stringResource(R.string.reset_properties),
        text = stringResource(R.string.reset_properties_sub),
        onReset = {
            component.resetWatermark()
        }
    )

    CompareSheet(
        data = component.internalBitmap to component.previewBitmap,
        visible = showCompareSheet,
        onDismiss = {
            showCompareSheet = false
        }
    )

    ZoomModalSheet(
        data = component.selectedUri,
        visible = showZoomSheet,
        transformations = if (showOriginal) emptyList() else transformations,
        onDismiss = {
            showZoomSheet = false
        }
    )

    ImagePager(
        visible = hiddenWatermarkPreviewUri != null,
        selectedUri = hiddenWatermarkPreviewUri,
        uris = listOfNotNull(hiddenWatermarkPreviewUri),
        onNavigate = {
            hiddenWatermarkPreviewUri = null
            component.onNavigate(it)
        },
        onUriSelected = { hiddenWatermarkPreviewUri = it },
        onShare = component::shareUri,
        onDismiss = { hiddenWatermarkPreviewUri = null }
    )

    LoadingDialog(
        visible = component.isSaving,
        done = component.done,
        left = component.left,
        onCancelLoading = component::cancelSaving
    )

    ExitWithoutSavingDialog(
        onExit = component.onGoBack,
        onDismiss = { showExitDialog = false },
        visible = showExitDialog
    )
}