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

package com.t8rin.imagetoolbox.feature.image_preview.presentation

import android.net.Uri
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFrames
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.AddPhotoAlt
import com.t8rin.imagetoolbox.core.resources.icons.Close
import com.t8rin.imagetoolbox.core.resources.icons.FolderOpen
import com.t8rin.imagetoolbox.core.resources.icons.ImageEdit
import com.t8rin.imagetoolbox.core.resources.icons.ImageSearch
import com.t8rin.imagetoolbox.core.resources.icons.SelectAll
import com.t8rin.imagetoolbox.core.resources.icons.Share
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoirTheme
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface
import com.t8rin.imagetoolbox.core.ui.theme.StudioJellyGrid
import com.t8rin.imagetoolbox.core.utils.imageSize
import com.t8rin.imagetoolbox.core.utils.filename
import com.t8rin.imagetoolbox.feature.image_preview.domain.PreviewInspection
import com.t8rin.imagetoolbox.feature.image_preview.domain.PreviewDimensions
import com.t8rin.imagetoolbox.feature.image_preview.domain.PreviewSelection
import com.t8rin.imagetoolbox.feature.image_preview.domain.PreviewShape
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.FolderImagePickerLoadingDialog
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFolderPicker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.widget.StudioWorkspaceHeader
import com.t8rin.imagetoolbox.core.ui.widget.controls.SortButton
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitBackHandler
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitWithoutSavingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeImagePickingDialog
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageNotPickedWidget
import com.t8rin.imagetoolbox.core.ui.widget.image.ImagePreviewGrid
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ProcessImagesPreferenceSheet
import com.t8rin.imagetoolbox.core.utils.sortedByType
import com.t8rin.imagetoolbox.feature.image_preview.presentation.screenLogic.ImagePreviewComponent

@Composable
fun ImagePreviewContent(component: ImagePreviewComponent) {
    var showExitDialog by rememberSaveable { mutableStateOf(false) }
    val onBack = {
        if (component.uris.isNullOrEmpty()) component.onGoBack()
        else showExitDialog = true
    }
    val initialShowImagePreviewDialog = !component.initialUris.isNullOrEmpty()
    val imagePicker = rememberImagePicker(onSuccess = component::updateUris)
    val pickImage = imagePicker::pickImage
    var previousFolder by rememberSaveable { mutableStateOf<Uri?>(null) }
    val openDirectoryLauncher = rememberFolderPicker(
        onSuccess = { uri ->
            previousFolder = uri
            component.updateUrisFromTree(uri)
        }
    )
    val openFolder = { openDirectoryLauncher.pickFolder(previousFolder) }
    val selectedUris by remember(component.uris, component.imageFrames) {
        derivedStateOf { component.getSelectedUris().orEmpty() }
    }
    var wantToEdit by rememberSaveable(selectedUris.isNotEmpty()) { mutableStateOf(false) }
    var showOneTimeImagePickingDialog by rememberSaveable { mutableStateOf(false) }
    var gridInvalidations by remember { mutableIntStateOf(0) }
    val isLoadingImages = component.isImageLoading
    val hasSources = !component.uris.isNullOrEmpty()
    val sourceCount = component.folderLoadingCount ?: component.uris.orEmpty().size
    val isSelection = selectedUris.isNotEmpty()
    val currentUris = component.uris.orEmpty()
    var section by rememberSaveable { mutableIntStateOf(0) }
    var compactGrid by rememberSaveable { mutableStateOf(false) }
    val inspections by produceState<Map<Uri, PreviewInspection>>(emptyMap(), currentUris) {
        value = emptyMap()
        val result = withContext(Dispatchers.IO) {
            currentUris.distinct().associateWith { uri ->
                ensureActive()
                PreviewInspection(
                    name = runCatching { uri.filename() }.getOrNull(),
                    dimensions = runCatching { uri.imageSize()?.let { PreviewDimensions(it.width, it.height) } }.getOrNull()
                )
            }
        }
        value = result
    }
    val dimensions = remember(inspections) { inspections.mapValues { it.value.dimensions } }
    val metadataReady = currentUris.isNotEmpty() && currentUris.all { inspections.containsKey(it) }
    val shapes = PreviewShape.entries
    val shapePositions = remember(currentUris, dimensions) {
        shapes.associateWith { PreviewSelection.matchingPositions(currentUris, dimensions, it) }
    }

    GlassNoirTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(),
            topBar = {
                StudioWorkspaceHeader(
                    title = { Text(stringResource(R.string.image_preview)) },
                    onBack = onBack,
                    actions = {
                        if (hasSources && !isSelection) {
                            SortButton(
                                modifier = Modifier.size(44.dp), iconSize = 24.dp,
                                containerColor = Color.Transparent,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                onSortTypeSelected = { sortType ->
                                    component.asyncUpdateUris(
                                        onFinish = { gridInvalidations++ },
                                        action = { it.orEmpty().sortedByType(sortType = sortType) }
                                    )
                                }
                            )
                        }
                        if (hasSources && component.uris?.size != selectedUris.size) {
                            IconButton(onClick = { component.updateImageFrames(ImageFrames.All) }) {
                                Icon(Icons.Outlined.SelectAll, stringResource(R.string.select_all))
                            }
                        }
                        if (isSelection) {
                            IconButton(onClick = { component.updateImageFrames(ImageFrames.ManualSelection(emptyList())) }) {
                                Icon(Icons.Rounded.Close, stringResource(R.string.clear_selection))
                            }
                        }
                    },
                    below = if (hasSources || isLoadingImages) {
                        {
                            GlassPanel(Modifier.fillMaxWidth(), radius = 19.dp, surface = GlassSurface.Hero) {
                                Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    StudioJellyGrid(
                                        labels = listOf(stringResource(R.string.studio_inspect_browse), stringResource(R.string.studio_inspect_smart)),
                                        selectedIndex = section,
                                        columns = 2,
                                        onSelect = { section = it }
                                    )
                                    Text(stringResource(R.string.studio_preview_count, sourceCount, selectedUris.size),
                                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    if (section == 0) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically) {
                                            Text(stringResource(R.string.studio_preview_hint),
                                                modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            OutlinedButton(onClick = { compactGrid = !compactGrid }) {
                                                Text(stringResource(if (compactGrid) R.string.studio_inspect_large else R.string.studio_inspect_compact))
                                            }
                                        }
                                    } else {
                                        Text(stringResource(if (metadataReady) R.string.studio_inspect_scope else R.string.studio_inspect_reading),
                                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        shapes.chunked(2).forEach { row ->
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                row.forEach { shape ->
                                                    val indexes = shapePositions[shape].orEmpty()
                                                    val label = when (shape) {
                                                        PreviewShape.Landscape -> R.string.studio_inspect_landscape
                                                        PreviewShape.Portrait -> R.string.studio_inspect_portrait
                                                        PreviewShape.Square -> R.string.studio_inspect_square
                                                        PreviewShape.Unknown -> R.string.studio_inspect_unknown
                                                    }
                                                    OutlinedButton(
                                                        onClick = {
                                                            if (metadataReady && indexes.isNotEmpty()) {
                                                                component.updateImageFrames(ImageFrames.ManualSelection(indexes))
                                                            }
                                                        },
                                                        enabled = metadataReady && indexes.isNotEmpty(),
                                                        modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                                                    ) { Text(stringResource(R.string.studio_inspect_shape_count, stringResource(label), indexes.size)) }
                                                }
                                            }
                                        }
                                        selectedUris.singleOrNull()?.let { uri ->
                                            inspections[uri]?.let { info ->
                                                info.name?.let { name ->
                                                    Text(name, maxLines = 1, style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                info.dimensions?.let { size ->
                                                    if (size.width > 0 && size.height > 0) Text(
                                                        stringResource(R.string.studio_inspect_dimensions, size.width, size.height),
                                                        style = MaterialTheme.typography.labelMedium.copy(textDirection = TextDirection.Ltr), fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else null
                )
            },
            bottomBar = {
                if (hasSources) {
                    GlassPanel(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp),
                        radius = 21.dp, surface = GlassSurface.Navigation) {
                        Row(Modifier.fillMaxWidth().padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (isSelection) {
                                Button(onClick = { wantToEdit = true }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                    Icon(Icons.Outlined.ImageEdit, null, Modifier.size(20.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.edit))
                                }
                                OutlinedButton(onClick = { component.shareImages(uriList = null) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                    Icon(Icons.Rounded.Share, null, Modifier.size(20.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.share))
                                }
                            } else {
                                Button(onClick = pickImage, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                    Text(stringResource(R.string.pick_images))
                                }
                                OutlinedButton(onClick = openFolder, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                                    Text(stringResource(R.string.studio_preview_open_folder))
                                }
                                IconButton(onClick = { showOneTimeImagePickingDialog = true }) {
                                    Icon(Icons.Rounded.AddPhotoAlt, stringResource(R.string.studio_editor_sources))
                                }
                            }
                        }
                    }
                }
            }
        ) { contentPadding ->
            Box(Modifier.fillMaxSize().padding(contentPadding)
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
                contentAlignment = Alignment.Center) {
                if (hasSources || isLoadingImages) {
                    Crossfade(gridInvalidations) { generation ->
                        key(generation) {
                            ImagePreviewGrid(
                                data = component.uris,
                                onAddImages = component::updateUris,
                                onShareImage = { component.shareImages(listOf(it)) },
                                onRemove = component::removeUri,
                                initialShowImagePreviewDialog = initialShowImagePreviewDialog,
                                onNavigate = component.onNavigate,
                                imageFrames = component.imageFrames,
                                onFrameSelectionChange = component::updateImageFrames,
                                contentPadding = PaddingValues(12.dp),
                                verticalCellSize = if (compactGrid) 105.dp else 150.dp,
                                horizontalCellSize = if (compactGrid) 105.dp else 150.dp,
                                isSelectable = true,
                                syncExternalSelection = true
                            )
                        }
                    }
                } else {
                    Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ImageNotPickedWidget(onPickImage = pickImage, workspaceEntry = true)
                        OutlinedButton(onClick = openFolder) { Text(stringResource(R.string.studio_preview_open_folder)) }
                        TextButton(onClick = { showOneTimeImagePickingDialog = true }) { Text(stringResource(R.string.studio_editor_sources)) }
                    }
                }
            }
        }
        OneTimeImagePickingDialog(
            onDismiss = { showOneTimeImagePickingDialog = false },
            picker = Picker.Multiple, imagePicker = imagePicker, visible = showOneTimeImagePickingDialog
        )
        ProcessImagesPreferenceSheet(
            uris = selectedUris,
            visible = wantToEdit,
            onDismiss = { wantToEdit = false },
            onNavigate = component.onNavigate
        )
        ExitBackHandler(enabled = hasSources, onBack = onBack)
        FolderImagePickerLoadingDialog(
            visible = isLoadingImages, count = component.folderLoadingCount ?: 0,
            onCancelLoading = component::cancelLoading
        )
        ExitWithoutSavingDialog(
            onExit = component.onGoBack, onDismiss = { showExitDialog = false },
            visible = showExitDialog, title = stringResource(R.string.image_preview),
            text = stringResource(R.string.preview_closing), icon = Icons.Outlined.ImageSearch
        )
    }
}
