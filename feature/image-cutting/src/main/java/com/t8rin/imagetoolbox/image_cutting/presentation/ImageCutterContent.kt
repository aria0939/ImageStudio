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

package com.t8rin.imagetoolbox.image_cutting.presentation

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.sp
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface
import com.t8rin.imagetoolbox.core.ui.theme.GlassProcessingSection
import com.t8rin.imagetoolbox.core.ui.theme.GlassProcessingStatus
import com.t8rin.imagetoolbox.core.ui.theme.GlassProcessingThumbnails
import com.t8rin.imagetoolbox.core.ui.theme.StudioJellyGrid
import com.t8rin.imagetoolbox.core.ui.theme.StudioProcessingActions
import com.t8rin.imagetoolbox.core.ui.theme.StudioProcessingWorkspace
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedHorizontalScroll
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.rememberFileSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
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
import coil3.toBitmap
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.Clipboard
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.safeAspectRatio
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.widget.buttons.CompareButton
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ShareButton
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ZoomButton
import com.t8rin.imagetoolbox.core.ui.widget.controls.UndoRedoButtons
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ImageFormatSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.QualitySelector
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitWithoutSavingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeImagePickingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeSaveLocationSelectionDialog
import com.t8rin.imagetoolbox.core.ui.widget.image.AutoFilePicker
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageCounter
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageNotPickedWidget
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.core.ui.widget.modifier.detectSwipes
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.sheets.PickImageFromUrisSheet
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ProcessImagesPreferenceSheet
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ZoomModalSheet
import com.t8rin.imagetoolbox.core.ui.widget.text.TopAppBarTitle
import com.t8rin.imagetoolbox.feature.compare.presentation.components.CompareSheet
import com.t8rin.imagetoolbox.image_cutting.presentation.components.CutParamsSelector
import com.t8rin.imagetoolbox.image_cutting.presentation.components.CutPreview
import com.t8rin.imagetoolbox.image_cutting.presentation.components.rememberCutTransformations
import com.t8rin.imagetoolbox.image_cutting.presentation.screenLogic.ImageCutterComponent

@Composable
fun ImageCutterContent(
    component: ImageCutterComponent
) {
    val imagePicker = rememberImagePicker(onSuccess = component::updateUris)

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

    val isPortrait by isPortraitOrientationAsState()

    var showExitDialog by rememberSaveable { mutableStateOf(false) }

    val onBack = {
        if (component.haveChanges) showExitDialog = true
        else component.onGoBack()
    }

    var showPickImageFromUrisSheet by rememberSaveable { mutableStateOf(false) }

    var section by rememberSaveable { mutableStateOf(0) }
    var showOutput by rememberSaveable { mutableStateOf(false) }

    StudioProcessingWorkspace(
        workspaceTitle = stringResource(R.string.image_cutting),
        jellyFocus = true,
        controlsKey = section,
        underTopAppBarContent = { GlassProcessingStatus() },
        controlsNavigation = {
            GlassPanel(Modifier.fillMaxWidth(), radius = 14.dp, surface = GlassSurface.Navigation) {
                StudioJellyGrid(
                    labels = listOf(stringResource(R.string.vertical), stringResource(R.string.horizontal), stringResource(R.string.studio_compress_section_format)),
                    selectedIndex = section,
                    columns = 3,
                    onSelect = { section = it },
                    modifier = Modifier.padding(4.dp)
                )
            }
        },
        isLoading = component.isImageLoading,
        shouldDisableBackHandler = !component.haveChanges,
        title = {
            TopAppBarTitle(
                title = stringResource(R.string.image_cutting),
                input = component.uris,
                isLoading = component.isImageLoading,
                size = rememberFileSize(component.selectedUri)
            )
        },
        onGoBack = onBack,
        actions = {
            val scroll = rememberScrollState()
            Row(Modifier.fadingEdges(scroll).enhancedHorizontalScroll(scroll), verticalAlignment = Alignment.CenterVertically) {
            var editSheetData by remember {
                mutableStateOf(listOf<Uri>())
            }
            if (!isPortrait) {
                UndoRedoButtons(
                    canUndo = component.canUndo,
                    canRedo = component.canRedo,
                    onUndo = component::undo,
                    onRedo = component::redo,
                    modifier = Modifier.padding(2.dp)
                )
            }
            ShareButton(
                enabled = component.uris != null,
                onShare = component::shareBitmaps,
                onEdit = {
                    component.cacheImages {
                        editSheetData = it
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
                Column(Modifier.fillMaxSize().padding(6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    StudioJellyGrid(
                        labels = listOf(stringResource(R.string.studio_cutter_mask), stringResource(R.string.studio_compress_preview_output)),
                        selectedIndex = if (showOutput) 1 else 0,
                        columns = 2,
                        onSelect = { showOutput = it == 1 }
                    )
                    Box(
                        Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF090E16))
                            .detectSwipes(onSwipeRight = component::selectLeftUri, onSwipeLeft = component::selectRightUri),
                        contentAlignment = Alignment.Center
                    ) {
                        if (showOutput) {
                            Picture(
                                model = component.selectedUri,
                                transformations = component.rememberCutTransformations(component.selectedUri),
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit,
                                size = 1200,
                                isLoadingFromDifferentPlace = component.isImageLoading,
                                contentDescription = stringResource(R.string.studio_cutter_output_image)
                            )
                        } else {
                            CutPreview(
                                uri = component.selectedUri,
                                params = component.params,
                                modifier = Modifier.padding(7.dp),
                                isLoadingFromDifferentPlace = component.isImageLoading
                            )
                        }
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
            if (section < 2) {
                GlassProcessingSection(title = stringResource(if (section == 0) R.string.studio_cutter_vertical_title else R.string.studio_cutter_horizontal_title)) {
                    Text(stringResource(R.string.studio_cutter_explain), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    CutParamsSelector(
                        value = component.params,
                        onValueChange = component::updateParams,
                        vertical = section == 0
                    )
                }
            } else {
                GlassProcessingSection(title = stringResource(R.string.image_format)) {
                    ImageFormatSelector(
                        value = component.imageFormat,
                        onValueChange = component::setImageFormat,
                        quality = component.quality
                    )
                    QualitySelector(
                        imageFormat = component.imageFormat,
                        quality = component.quality,
                        onQualityChange = component::setQuality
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
                picker = Picker.Single,
                imagePicker = imagePicker,
                visible = showOneTimeImagePickingDialog
            )
        },
        topAppBarPersistentActions = {
            if (component.uris.isNullOrEmpty()) {
                TopAppBarEmoji()
            }

            var showZoomSheet by rememberSaveable {
                mutableStateOf(false)
            }
            var showCompareSheet by rememberSaveable {
                mutableStateOf(false)
            }
            CompareButton(
                visible = !component.uris.isNullOrEmpty(),
                onClick = { showCompareSheet = true }
            )
            ZoomButton(
                visible = !component.uris.isNullOrEmpty(),
                onClick = { showZoomSheet = true }
            )

            CompareSheet(
                beforeContent = {
                    var aspectRatio by remember {
                        mutableFloatStateOf(1f)
                    }
                    Picture(
                        model = component.selectedUri,
                        modifier = Modifier.aspectRatio(aspectRatio),
                        onSuccess = {
                            aspectRatio = it.result.image.toBitmap().safeAspectRatio
                        }
                    )
                },
                afterContent = {
                    var aspectRatio by remember {
                        mutableFloatStateOf(1f)
                    }
                    Picture(
                        model = component.selectedUri,
                        transformations = component.rememberCutTransformations(component.selectedUri),
                        modifier = Modifier.aspectRatio(aspectRatio),
                        onSuccess = {
                            aspectRatio = it.result.image.toBitmap().safeAspectRatio
                        }
                    )
                },
                visible = showCompareSheet,
                onDismiss = {
                    showCompareSheet = false
                }
            )

            ZoomModalSheet(
                data = component.selectedUri,
                transformations = component.rememberCutTransformations(component.selectedUri),
                visible = showZoomSheet,
                onDismiss = { showZoomSheet = false }
            )
        },
        canShowScreenData = !component.uris.isNullOrEmpty(),
        noDataControls = {
            if (!component.isImageLoading) {
                ImageNotPickedWidget(onPickImage = pickImage)
            }
        }
    )

    ExitWithoutSavingDialog(
        onExit = component.onGoBack,
        onDismiss = { showExitDialog = false },
        visible = showExitDialog
    )

    PickImageFromUrisSheet(
        visible = showPickImageFromUrisSheet,
        onDismiss = {
            showPickImageFromUrisSheet = false
        },
        transformations = component.rememberCutTransformations(component.uris),
        uris = component.uris,
        selectedUri = component.selectedUri,
        onUriPicked = { uri ->
            component.updateSelectedUri(uri)
        },
        onUriRemoved = { uri ->
            component.updateUrisSilently(removedUri = uri)
        },
        columns = if (isPortrait) 2 else 4,
    )

    LoadingDialog(
        visible = component.isSaving,
        done = component.done,
        left = component.uris?.size ?: -1,
        onCancelLoading = component::cancelSaving
    )
}