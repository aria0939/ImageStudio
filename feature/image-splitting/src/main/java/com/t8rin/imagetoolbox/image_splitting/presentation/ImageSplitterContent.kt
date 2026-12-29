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

package com.t8rin.imagetoolbox.image_splitting.presentation

import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Switch
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface
import com.t8rin.imagetoolbox.core.ui.theme.StudioJellyGrid
import com.t8rin.imagetoolbox.core.ui.theme.StudioProcessingWorkspace
import com.t8rin.imagetoolbox.core.ui.theme.StudioProcessingActions
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ImageFormatSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.QualitySelector
import com.t8rin.imagetoolbox.image_splitting.domain.calculatePartSizes
import kotlin.math.min
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ShareButton
import com.t8rin.imagetoolbox.core.ui.widget.controls.UndoRedoButtons
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitWithoutSavingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeImagePickingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeSaveLocationSelectionDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedLoadingIndicator
import com.t8rin.imagetoolbox.core.ui.widget.image.AutoFilePicker
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageNotPickedWidget
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.core.ui.widget.image.UrisPreview
import com.t8rin.imagetoolbox.core.ui.widget.image.urisPreview
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ProcessImagesPreferenceSheet
import com.t8rin.imagetoolbox.image_splitting.presentation.components.SplitGridControls
import com.t8rin.imagetoolbox.image_splitting.presentation.components.SplitProportionsControls
import com.t8rin.imagetoolbox.image_splitting.presentation.screenLogic.ImageSplitterComponent

@Composable
fun ImageSplitterContent(
    component: ImageSplitterComponent
) {
    val imagePicker = rememberImagePicker(onSuccess = component::updateUri)

    val pickImage = imagePicker::pickImage

    AutoFilePicker(
        onAutoPick = pickImage,
        isPickedAlready = component.initialUri != null
    )

    val saveBitmaps: (oneTimeSaveLocationUri: String?) -> Unit = {
        component.saveBitmaps(
            oneTimeSaveLocationUri = it
        )
    }

    var showExitDialog by rememberSaveable { mutableStateOf(false) }
    val onBack = {
        if (component.haveChanges) showExitDialog = true
        else component.onGoBack()
    }
    var section by rememberSaveable { mutableStateOf(0) }
    var guide by rememberSaveable { mutableStateOf(true) }
    var decodedSize by remember(component.uri) { mutableStateOf(IntSize.Zero) }
    val params = component.params
    val previewLabel = stringResource(R.string.studio_split_guide)
    val presets = listOf(1 to 2, 2 to 1, 2 to 2, 1 to 3, 3 to 3)

    StudioProcessingWorkspace(
        workspaceTitle = stringResource(R.string.studio_split_title),
        jellyFocus = true,
        previewFraction = .34f,
        previewMaxHeight = 320.dp,
        controlsKey = section,
        clearFocusOnBackgroundTap = false,
        underTopAppBarContent = {},
        controlsNavigation = {
            GlassPanel(Modifier.fillMaxWidth(), radius = 14.dp, surface = GlassSurface.Navigation) {
                StudioJellyGrid(
                    labels = listOf(stringResource(R.string.studio_split_grid), stringResource(R.string.studio_split_parts), stringResource(R.string.studio_split_export)),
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
            Text(stringResource(R.string.studio_split_subtitle, component.uris.size), color = MaterialTheme.colorScheme.onSurfaceVariant)
        },
        onGoBack = onBack,
        actions = {
            Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                var editSheetData by remember { mutableStateOf(listOf<Uri>()) }
                ShareButton(
                    enabled = component.uris.isNotEmpty() && !component.isImageLoading,
                    onShare = component::shareBitmaps,
                    onEdit = { component.cacheImages { editSheetData = it } }
                )
                ProcessImagesPreferenceSheet(uris = editSheetData, visible = editSheetData.isNotEmpty(), onDismiss = { editSheetData = emptyList() }, onNavigate = component.onNavigate)
                UndoRedoButtons(canUndo = component.canUndo, canRedo = component.canRedo, onUndo = component::undo, onRedo = component::redo, modifier = Modifier.padding(2.dp))
            }
        },
        imagePreview = {
            GlassPanel(Modifier.fillMaxSize(), radius = 18.dp) {
                Box(Modifier.fillMaxSize().padding(6.dp).clip(MaterialTheme.shapes.medium)) {
                    Picture(model = component.uri, contentDescription = previewLabel, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize(), onSuccess = {
                        decodedSize = IntSize(it.result.image.width, it.result.image.height)
                    })
                    // The guide uses the same part-size algorithm as the bitmap exporter.
                    if (guide && decodedSize.width > 0 && decodedSize.height > 0) {
                        Canvas(Modifier.fillMaxSize()) {
                            val scale = min(size.width / decodedSize.width, size.height / decodedSize.height)
                            val w = decodedSize.width * scale
                            val h = decodedSize.height * scale
                            val left = (size.width - w) / 2f
                            val top = (size.height - h) / 2f
                            val xs = calculatePartSizes(decodedSize.width, params.columnPercentages, params.columnsCount)
                            val ys = calculatePartSizes(decodedSize.height, params.rowPercentages, params.rowsCount)
                            fun line(a: Offset, b: Offset) {
                                drawLine(Color.Black.copy(alpha = .8f), a, b, strokeWidth = 3.dp.toPx())
                                drawLine(Color.White, a, b, strokeWidth = 1.dp.toPx())
                            }
                            var x = left
                            xs.dropLast(1).forEach { x += it * scale; line(Offset(x, top), Offset(x, top + h)) }
                            var y = top
                            ys.dropLast(1).forEach { y += it * scale; line(Offset(left, y), Offset(left + w, y)) }
                        }
                    }
                }
            }
        },
        controls = {
            when (section) {
                0 -> GlassPanel(Modifier.fillMaxWidth(), radius = 16.dp) {
                    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.studio_split_quick), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        StudioJellyGrid(
                            labels = presets.map { (rows, cols) -> stringResource(R.string.studio_split_preset, rows, cols) },
                            selectedIndex = presets.indexOfFirst { (r, c) -> params == params.withEqualGrid(r, c) },
                            columns = 3,
                            onSelect = { val (r, c) = presets[it]; component.updateParams(params.withEqualGrid(r, c)) }
                        )
                        Text(stringResource(R.string.studio_split_tip), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.studio_split_guide))
                            Switch(checked = guide, onCheckedChange = { guide = it })
                        }
                        SplitGridControls(value = params, onValueChange = component::updateParams)
                    }
                }
                1 -> {
                    GlassPanel(Modifier.fillMaxWidth(), radius = 16.dp) {
                        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.studio_split_results), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            UrisPreview(uris = component.uris.ifEmpty { listOf(Uri.EMPTY, Uri.EMPTY) }, modifier = Modifier.urisPreview(isPortrait = true), isPortrait = true, onRemoveUri = null, onAddUris = null, isAddUrisVisible = component.isImageLoading,
                                addUrisContent = { width -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { EnhancedLoadingIndicator(modifier = Modifier.size(width / 2)) } }, onNavigate = component.onNavigate)
                        }
                    }
                    GlassPanel(Modifier.fillMaxWidth(), radius = 16.dp) {
                        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.studio_split_custom), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            SplitProportionsControls(value = params, onValueChange = component::updateParams)
                        }
                    }
                }
                else -> GlassPanel(Modifier.fillMaxWidth(), radius = 16.dp) {
                    Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.studio_split_output), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        QualitySelector(imageFormat = params.imageFormat, quality = params.quality, onQualityChange = { component.updateParams(params.copy(quality = it)) })
                        ImageFormatSelector(value = params.imageFormat, onValueChange = { component.updateParams(params.copy(imageFormat = it)) }, quality = params.quality)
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
                isNoData = component.uri == null,
                isPrimaryButtonEnabled = component.uris.isNotEmpty() && !component.isImageLoading && !component.isSaving,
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
            if (component.uri == null) TopAppBarEmoji()
        },
        canShowScreenData = component.uri != null,
        noDataControls = {
            if (!component.isImageLoading) {
                ImageNotPickedWidget(workspaceEntry = true, onPickImage = pickImage)
            }
        }
    )

    ExitWithoutSavingDialog(
        onExit = component.onGoBack,
        onDismiss = { showExitDialog = false },
        visible = showExitDialog
    )

    LoadingDialog(
        visible = component.isSaving,
        done = component.done,
        left = component.uris.size,
        onCancelLoading = component::cancelSaving
    )
}
