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

package com.t8rin.imagetoolbox.feature.image_stacking.presentation

import android.net.Uri
import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.Clipboard
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface
import com.t8rin.imagetoolbox.core.ui.theme.StudioJellyGrid
import com.t8rin.imagetoolbox.core.ui.theme.StudioProcessingWorkspace
import com.t8rin.imagetoolbox.core.ui.theme.StudioProcessingActions
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ShareButton
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ZoomButton
import com.t8rin.imagetoolbox.core.ui.widget.controls.ImageReorderCarousel
import com.t8rin.imagetoolbox.core.ui.widget.controls.UndoRedoButtons
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ImageFormatSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.QualitySelector
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitWithoutSavingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeImagePickingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeSaveLocationSelectionDialog
import com.t8rin.imagetoolbox.core.ui.widget.image.AutoFilePicker
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageContainer
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageNotPickedWidget
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ProcessImagesPreferenceSheet
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ZoomModalSheet
import com.t8rin.imagetoolbox.core.ui.widget.utils.AutoContentBasedColors

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.runtime.key
import androidx.core.net.toUri
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.icons.AddCircle
import com.t8rin.imagetoolbox.core.ui.theme.mixedContainer
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.feature.image_stacking.domain.StackBlendPreset
import com.t8rin.imagetoolbox.feature.image_stacking.presentation.components.StackImageItem
import com.t8rin.imagetoolbox.feature.image_stacking.presentation.components.StackingParamsSelector
import com.t8rin.imagetoolbox.feature.image_stacking.presentation.screenLogic.ImageStackingComponent

@Composable
fun ImageStackingContent(
    component: ImageStackingComponent
) {
    AutoContentBasedColors(component.previewBitmap)

    val imagePicker = rememberImagePicker(onSuccess = component::updateUris)

    val addImagesImagePicker = rememberImagePicker(onSuccess = component::addUrisToEnd)

    val addImages = addImagesImagePicker::pickImage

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

    var section by rememberSaveable { mutableStateOf(0) }
    val canvasLabel = stringResource(R.string.studio_stack_canvas)

    var showZoomSheet by rememberSaveable { mutableStateOf(false) }

    ZoomModalSheet(
        data = component.previewBitmap,
        visible = showZoomSheet,
        onDismiss = {
            showZoomSheet = false
        }
    )

    StudioProcessingWorkspace(
        workspaceTitle = stringResource(R.string.studio_stack_title),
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
                        stringResource(R.string.studio_stack_photos),
                        stringResource(R.string.studio_stack_layers),
                        stringResource(R.string.studio_stack_size),
                        stringResource(R.string.studio_stack_export)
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
                stringResource(R.string.studio_stack_subtitle, component.stackImages.size),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        onGoBack = onBack,
        actions = {
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                var editSheetData by remember { mutableStateOf(listOf<Uri>()) }
                ShareButton(
                    enabled = component.previewBitmap != null,
                    onShare = component::shareBitmap,
                    onCopy = { component.cacheCurrentImage(Clipboard::copy) },
                    onEdit = { component.cacheCurrentImage { editSheetData = listOf(it) } }
                )
                ProcessImagesPreferenceSheet(
                    uris = editSheetData,
                    visible = editSheetData.isNotEmpty(),
                    onDismiss = { editSheetData = emptyList() },
                    onNavigate = component.onNavigate
                )
                UndoRedoButtons(
                    canUndo = component.canUndo,
                    canRedo = component.canRedo,
                    onUndo = component::undo,
                    onRedo = component::redo,
                    modifier = Modifier.padding(2.dp)
                )
            }
        },
        topAppBarPersistentActions = {
            if (component.stackImages.isEmpty()) TopAppBarEmoji()
            ZoomButton(
                onClick = { showZoomSheet = true },
                visible = component.previewBitmap != null,
            )
        },
        imagePreview = {
            GlassPanel(Modifier.fillMaxSize(), radius = 18.dp) {
                ImageContainer(
                    modifier = Modifier.fillMaxSize().semantics { contentDescription = canvasLabel },
                    imageInside = true,
                    showOriginal = false,
                    previewBitmap = component.previewBitmap,
                    originalBitmap = null,
                    isLoading = component.isImageLoading,
                    shouldShowPreview = true
                )
            }
        },
        controls = {
            when (section) {
                0 -> GlassPanel(Modifier.fillMaxWidth(), radius = 16.dp) {
                    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.studio_stack_order), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.studio_stack_order_tip), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        ImageReorderCarousel(
                            images = component.stackImages.map { it.uri.toUri() },
                            onReorder = component::reorderUris,
                            onNeedToAddImage = addImages,
                            onNeedToRemoveImageAt = component::removeImageAt,
                            onNavigate = component.onNavigate
                        )
                    }
                }
                1 -> {
                    GlassPanel(Modifier.fillMaxWidth(), radius = 16.dp) {
                        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.studio_stack_quick), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            val presets = StackBlendPreset.entries
                            StudioJellyGrid(
                                labels = listOf(
                                    stringResource(R.string.studio_stack_top),
                                    stringResource(R.string.studio_stack_even),
                                    stringResource(R.string.studio_stack_base)
                                ),
                                selectedIndex = presets.indexOfFirst { it.applyTo(component.stackImages) == component.stackImages },
                                columns = 3,
                                onSelect = { component.applyBlendPreset(presets[it]) }
                            )
                            Text(stringResource(R.string.studio_stack_blend_tip), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    GlassPanel(Modifier.fillMaxWidth(), radius = 16.dp) {
                        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.studio_stack_layer_controls), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            component.stackImages.forEachIndexed { index, image ->
                                key(image.uri, index) {
                                    StackImageItem(
                                        backgroundColor = MaterialTheme.colorScheme.surface,
                                        stackImage = image,
                                        index = index,
                                        onStackImageChange = { component.updateStackImage(it, index) },
                                        isRemoveVisible = component.stackImages.size > 2,
                                        onRemove = { component.removeImageAt(index) },
                                        initiallyExpanded = false,
                                        shape = MaterialTheme.shapes.large
                                    )
                                }
                            }
                            EnhancedButton(
                                containerColor = MaterialTheme.colorScheme.mixedContainer,
                                onClick = addImages,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.AddCircle, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.add_image))
                            }
                        }
                    }
                }
                2 -> GlassPanel(Modifier.fillMaxWidth(), radius = 16.dp) {
                    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.studio_stack_size_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        StackingParamsSelector(value = component.stackingParams, onValueChange = component::updateParams)
                    }
                }
                else -> GlassPanel(Modifier.fillMaxWidth(), radius = 16.dp) {
                    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.studio_stack_output), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        component.imageByteSize?.let { bytes ->
                            Text(
                                stringResource(R.string.studio_stitch_estimate, Formatter.formatShortFileSize(LocalContext.current, bytes.toLong())),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        QualitySelector(imageFormat = component.imageInfo.imageFormat, quality = component.imageInfo.quality, onQualityChange = component::setQuality)
                        ImageFormatSelector(
                            value = component.imageInfo.imageFormat,
                            onValueChange = component::setImageFormat,
                            quality = component.imageInfo.quality
                        )
                    }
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
                primaryButtonText = stringResource(R.string.save),
                roundedSave = true,
                isNoData = component.stackImages.isEmpty(),
                isPrimaryButtonEnabled = component.previewBitmap != null && !component.isSaving && !component.isImageLoading,
                onSecondaryButtonClick = pickImage,
                onPrimaryButtonClick = {
                    saveBitmaps(null)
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
                onSaveRequest = saveBitmaps,
                formatForFilenameSelection = component.getFormatForFilenameSelection(),
                hasOriginalUri = false
            )
            OneTimeImagePickingDialog(
                onDismiss = { showOneTimeImagePickingDialog = false },
                picker = Picker.Multiple,
                imagePicker = imagePicker,
                visible = showOneTimeImagePickingDialog
            )
        },
        noDataControls = {
            if (!component.isImageLoading) {
                ImageNotPickedWidget(workspaceEntry = true, onPickImage = pickImage)
            }
        },
        canShowScreenData = component.stackImages.isNotEmpty()
    )

    LoadingDialog(
        visible = component.isSaving,
        done = component.done,
        left = component.stackImages.size,
        onCancelLoading = component::cancelSaving
    )

    ExitWithoutSavingDialog(
        onExit = component.onGoBack,
        onDismiss = { showExitDialog = false },
        visible = showExitDialog
    )
}