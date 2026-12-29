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

package com.t8rin.imagetoolbox.feature.compression_lab.presentation

import android.net.Uri
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoirTheme
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface
import com.t8rin.imagetoolbox.core.ui.theme.StudioJellyGrid
import com.t8rin.imagetoolbox.core.ui.theme.StudioProcessingActions
import com.t8rin.imagetoolbox.core.ui.theme.StudioProcessingWorkspace
import com.t8rin.imagetoolbox.feature.compression_lab.presentation.components.CompressionLabResults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.rememberFileSize
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.safeAspectRatio
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.widget.buttons.CompareButton
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ShareButton
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ZoomButton
import com.t8rin.imagetoolbox.core.ui.widget.controls.UndoRedoButtons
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
import com.t8rin.imagetoolbox.core.ui.widget.utils.AutoContentBasedColors
import com.t8rin.imagetoolbox.feature.compare.presentation.components.CompareSheet
import com.t8rin.imagetoolbox.feature.compression_lab.presentation.components.CompressionLabControls
import com.t8rin.imagetoolbox.feature.compression_lab.presentation.screenLogic.CompressionLabComponent

@Composable
fun CompressionLabContent(
    component: CompressionLabComponent
) = GlassNoirTheme {
    AutoContentBasedColors(component.sourceBitmap)

    val imagePicker = rememberImagePicker(
        picker = Picker.Multiple,
        onSuccess = component::setUris
    )
    val pickImages = imagePicker::pickImage

    AutoFilePicker(
        onAutoPick = pickImages,
        isPickedAlready = component.initialUri != null
    )

    var showZoomSheet by rememberSaveable { mutableStateOf(false) }
    var showCompareSheet by rememberSaveable { mutableStateOf(false) }
    var showReferenceImageSheet by rememberSaveable { mutableStateOf(false) }
    var showExitDialog by rememberSaveable { mutableStateOf(false) }

    val onBack = {
        if (component.haveChanges) showExitDialog = true
        else component.onGoBack()
    }

    CompareSheet(
        beforeContent = {
            CompressionLabPicture(model = component.benchmarkUri)
        },
        afterContent = {
            CompressionLabPicture(model = component.selectedResult?.uri)
        },
        visible = showCompareSheet,
        onDismiss = { showCompareSheet = false }
    )

    ZoomModalSheet(
        data = component.selectedUri,
        visible = showZoomSheet,
        onDismiss = { showZoomSheet = false }
    )

    val isPortrait by isPortraitOrientationAsState()

    var showResults by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(component.isImageLoading, component.results.isNotEmpty()) {
        if (!component.isImageLoading && component.results.isNotEmpty()) showResults = true
    }
    val originalSize = rememberFileSize(component.benchmarkUri)
    StudioProcessingWorkspace(
        workspaceTitle = stringResource(R.string.studio_lab_title),
        jellyFocus = true,
        controlsKey = showResults,
        previewFraction = .23f,
        previewMaxHeight = 220.dp,
        underTopAppBarContent = {},
        controlsNavigation = {
            GlassPanel(Modifier.fillMaxWidth(), radius = 14.dp, surface = GlassSurface.Navigation) {
                StudioJellyGrid(
                    labels = listOf(stringResource(R.string.studio_lab_setup), stringResource(R.string.studio_lab_results)),
                    selectedIndex = if (showResults) 1 else 0,
                    columns = 2,
                    onSelect = { showResults = it == 1 },
                    modifier = Modifier.padding(4.dp)
                )
            }
        },
        isLoading = component.isImageLoading,
        shouldDisableBackHandler = !component.haveChanges,
        title = {
            TopAppBarTitle(
                title = stringResource(R.string.compression_lab),
                input = component.sourceBitmap,
                isLoading = component.isImageLoading,
                size = component.selectedResult?.sizeBytes,
                originalSize = rememberFileSize(component.benchmarkUri).takeIf { it > 0 }
            )
        },
        onGoBack = onBack,
        actions = {
            UndoRedoButtons(
                canUndo = component.canUndo && !component.isImageLoading,
                canRedo = component.canRedo && !component.isImageLoading,
                onUndo = component::undo,
                onRedo = component::redo
            )
        },
        topAppBarPersistentActions = {
            if (component.sourceBitmap == null) TopAppBarEmoji()
            CompareButton(
                onClick = { showCompareSheet = true },
                visible = component.selectedResult != null
            )
            ZoomButton(
                onClick = { showZoomSheet = true },
                visible = component.sourceBitmap != null
            )
        },
        imagePreview = {
            GlassPanel(Modifier.fillMaxSize(), radius = 18.dp) {
                Picture(
                    model = component.selectedUri,
                    modifier = Modifier.fillMaxSize().padding(6.dp)
                        .detectSwipes(
                            onSwipeRight = component::selectPreviousBenchmark,
                            onSwipeLeft = component::selectNextBenchmark
                        ),
                    shape = MaterialTheme.shapes.medium,
                    contentScale = ContentScale.Fit,
                    isLoadingFromDifferentPlace = component.isImageLoading
                )
            }
        },
        controls = {
            if (showResults) CompressionLabResults(component = component, originalSize = originalSize)
            else {
                ImageCounter(
                    imageCount = component.uris.size.takeIf { it > 1 },
                    onRepick = { showReferenceImageSheet = true }
                )
                CompressionLabControls(component = component)
            }
        },
        buttons = { actions ->
            var showFolderSelectionDialog by rememberSaveable { mutableStateOf(false) }
            var showOneTimeImagePickingDialog by rememberSaveable { mutableStateOf(false) }
            var editSheetData by remember { mutableStateOf(emptyList<Uri>()) }
            val hasResult = component.selectedResult != null

            StudioProcessingActions(
                primaryButtonText = stringResource(if (hasResult) R.string.studio_lab_save else R.string.compression_lab_run),
                roundedSave = true,
                isNoData = component.uris.isEmpty(),
                onSecondaryButtonClick = pickImages,
                onSecondaryButtonLongClick = { showOneTimeImagePickingDialog = true },
                onPrimaryButtonClick = {
                    if (hasResult) component.saveResults(null)
                    else { showResults = true; component.runLab() }
                },
                onPrimaryButtonLongClick = { if (hasResult) showFolderSelectionDialog = true },
                allowPrimaryOptions = hasResult,
                isPrimaryButtonEnabled = component.sourceBitmap != null &&
                        !component.isImageLoading && !component.isSaving,
                actions = {
                    ShareButton(
                        enabled = hasResult &&
                                !component.isImageLoading && !component.isSaving,
                        onShare = component::shareResults,
                        onEdit = {
                            component.cacheResults { editSheetData = it }
                        }
                    )
                    actions()
                }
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
                onSaveRequest = component::saveResults,
                formatForFilenameSelection = component.getFormatForFilenameSelection()
            )
            OneTimeImagePickingDialog(
                onDismiss = { showOneTimeImagePickingDialog = false },
                picker = Picker.Multiple,
                imagePicker = imagePicker,
                visible = showOneTimeImagePickingDialog
            )
        },
        canShowScreenData = component.sourceBitmap != null,
        noDataControls = {
            if (!component.isImageLoading) {
                ImageNotPickedWidget(workspaceEntry = true, onPickImage = pickImages)
            }
        }
    )

    ExitWithoutSavingDialog(
        onExit = component.onGoBack,
        onDismiss = { showExitDialog = false },
        visible = showExitDialog
    )

    PickImageFromUrisSheet(
        visible = showReferenceImageSheet,
        onDismiss = { showReferenceImageSheet = false },
        uris = component.uris,
        selectedUri = component.benchmarkUri,
        onUriPicked = component::selectBenchmark,
        onUriRemoved = component::removeUri,
        columns = if (isPortrait) 2 else 4
    )

    LoadingDialog(
        visible = component.isImageLoading && component.sourceBitmap != null,
        done = component.done,
        left = component.selectedFormats.size,
        onCancelLoading = component::cancelRunning
    )
    LoadingDialog(
        visible = component.isSaving,
        done = component.done,
        left = component.uris.size,
        onCancelLoading = component::cancelSaving
    )
}

@Composable
private fun CompressionLabPicture(
    model: Any?,
    modifier: Modifier = Modifier
) {
    var aspectRatio by remember(model) {
        mutableFloatStateOf(1f)
    }
    Picture(
        model = model,
        modifier = modifier.aspectRatio(aspectRatio),
        contentScale = ContentScale.FillBounds,
        onSuccess = {
            aspectRatio = it.result.image.safeAspectRatio
        }
    )
}
