/*
 * ImageToolbox is an image editor for android
 * Copyright (c) 2026 T8RIN (Malik Mukhametzyanov)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.t8rin.imagetoolbox.feature.main.presentation.components

import android.net.Uri
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ZoomModalSheet
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.FolderOpen
import com.t8rin.imagetoolbox.core.resources.icons.PhotoPrints
import com.t8rin.imagetoolbox.core.resources.icons.Visibility
import com.t8rin.imagetoolbox.core.settings.presentation.model.PicturePickerMode
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoir
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.matchesSearchQuery
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeImagePickingDialog
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.core.ui.widget.utils.screenList
import com.t8rin.imagetoolbox.core.ui.widget.utils.screensFor
import com.t8rin.imagetoolbox.core.utils.extension
import com.t8rin.imagetoolbox.core.utils.fileSize
import com.t8rin.imagetoolbox.core.utils.filename
import com.t8rin.imagetoolbox.core.utils.imageSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class PickerStep { Select, Review, Actions }

private data class ImportedImage(val name: String?, val bytes: Long?)

@Composable
internal fun StudioImagePicker(
    modifier: Modifier,
    target: Screen?,
    onExit: () -> Unit,
    onNavigate: (Screen) -> Unit,
    lastUsedTools: List<UiLastUsedTool>
) {
    val context = LocalContext.current
    val settings = LocalSettingsState.current
    val scope = rememberCoroutineScope()
    var imported by rememberSaveable { mutableStateOf(arrayListOf<Uri>()) }
    var selected by rememberSaveable { mutableStateOf(arrayListOf<Uri>()) }
    var step by rememberSaveable { mutableStateOf(PickerStep.Select) }
    var query by rememberSaveable { mutableStateOf("") }
    var sortByName by rememberSaveable { mutableStateOf(false) }
    var preview by rememberSaveable { mutableStateOf<Uri?>(null) }
    var sources by rememberSaveable { mutableStateOf(false) }
    var discard by rememberSaveable { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var unavailable by remember { mutableStateOf(emptySet<Uri>()) }
    var offerActionsInstead by remember { mutableStateOf(false) }
    var validation by remember { mutableStateOf<Job?>(null) }
    val cardinality = if (target is Screen.SingleEdit) Picker.Single else Picker.Multiple

    val metadata = remember { mutableStateMapOf<Uri, ImportedImage>() }
    LaunchedEffect(imported) {
        imported.filterNot(metadata::containsKey).forEach { uri ->
            metadata[uri] = withContext(Dispatchers.IO) {
                ImportedImage(
                    runCatching { uri.filename() }.getOrNull(),
                    runCatching { uri.fileSize() }.getOrNull()?.takeIf { it >= 0 }
                )
            }
        }
    }

    val picker = rememberImagePicker(picker = cardinality) { uris: List<Uri> ->
        val additions = uris.filter { it != Uri.EMPTY }.distinct()
        val newImages = additions.filterNot { it in imported }
        imported = ArrayList(imported + newImages)
        selected = ArrayList(if (cardinality == Picker.Single) additions.take(1) else (selected + additions).distinct())
        unavailable = unavailable - additions.toSet()
    }

    fun toggle(uri: Uri) {
        selected = ArrayList(when {
            uri in selected -> selected - uri
            cardinality == Picker.Single -> listOf(uri)
            else -> selected + uri
        })
    }

    fun back() {
        validation?.cancel()
        when (step) {
            PickerStep.Actions -> step = PickerStep.Review
            PickerStep.Review -> step = PickerStep.Select
            PickerStep.Select -> if (imported.isEmpty()) onExit() else discard = true
        }
    }

    fun checkSelection() {
        val ordered = selected.toList()
        checking = true
        validation = scope.launch {
            try {
                val bad = withContext(Dispatchers.IO) {
                    ordered.filter { uri ->
                        runCatching {
                            context.contentResolver.openInputStream(uri)?.use { it.read() >= 0 } != true
                        }.getOrDefault(true)
                    }.toSet()
                }
                unavailable = bad
                if (bad.isNotEmpty()) {
                    step = PickerStep.Review
                } else if (selected == ordered) {
                    if (target == null) {
                        step = PickerStep.Actions
                    } else {
                        val route = withContext(Dispatchers.IO) {
                            ordered.screensFor(extraDataType = null).firstOrNull { it.id == target.id }
                        }
                        if (selected == ordered && route != null) onNavigate(route)
                        else if (selected == ordered) offerActionsInstead = true
                    }
                }
            } finally {
                checking = false
            }
        }
    }

    BackHandler { back() }
    Column(modifier.padding(top = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = ::back, modifier = Modifier.heightIn(min = GlassNoir.Touch)) {
                Text(stringResource(R.string.studio_picker_back))
            }
            Text(
                stringResource(when (step) {
                    PickerStep.Select -> R.string.studio_picker_title
                    PickerStep.Review -> R.string.studio_picker_review
                    PickerStep.Actions -> R.string.studio_picker_actions
                }),
                Modifier.weight(1f), fontSize = 23.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold
            )
            if (step == PickerStep.Select) {
                TextButton(onClick = { sources = true }, modifier = Modifier.heightIn(min = GlassNoir.Touch)) {
                    Text(stringResource(R.string.studio_picker_sources))
                }
            }
        }

        val positions = remember(selected) {
            selected.withIndex().associate { it.value to it.index }
        }
        val selectionLabel = pluralStringResource(R.plurals.studio_picker_selected, selected.size, selected.size)
        when (step) {
            PickerStep.Select -> {
                val fallback = stringResource(R.string.studio_picker_image)
                val filtered = imported.filter { query.isBlank() || (metadata[it]?.name ?: fallback).contains(query.trim(), true) }
                val visible = if (sortByName) filtered.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) {
                    metadata[it]?.name.orEmpty()
                }) else filtered
                val columns = if (LocalDensity.current.fontScale > 1.3f) 155.dp else 98.dp

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(columns),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 16.dp)
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        GlassPanel(Modifier.fillMaxWidth(), radius = 17.dp) {
                            Column(Modifier.padding(12.dp)) {
                                if (target != null) {
                                    Text(stringResource(target.title), color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold)
                                }
                                Text(stringResource(R.string.studio_picker_private), fontWeight = FontWeight.Bold)
                                Text(stringResource(R.string.studio_picker_private_description),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { picker.pickImageWithMode(cardinality, PicturePickerMode.SafeEmbedded) },
                                modifier = Modifier.heightIn(min = GlassNoir.Touch),
                                shape = RoundedCornerShape(GlassNoir.ActionRadius)
                            ) {
                                Icon(Icons.Outlined.PhotoPrints, null)
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.studio_picker_browse))
                            }
                            OutlinedButton(
                                onClick = { picker.pickImageWithMode(cardinality, PicturePickerMode.Folder) },
                                modifier = Modifier.heightIn(min = GlassNoir.Touch),
                                shape = RoundedCornerShape(GlassNoir.ActionRadius)
                            ) {
                                Icon(Icons.Outlined.FolderOpen, null)
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.studio_picker_folder))
                            }
                            TextButton(onClick = { picker.pickImageWithMode(cardinality, settings.picturePickerMode) }, modifier = Modifier.heightIn(min = GlassNoir.Touch)) {
                                Text(stringResource(R.string.studio_picker_preferred))
                            }
                        }
                    }
                    if (imported.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Column {
                                OutlinedTextField(
                                    query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                                    label = { Text(stringResource(R.string.studio_picker_search)) }
                                )
                                FilterChip(
                                    selected = sortByName, onClick = { sortByName = !sortByName },
                                    label = { Text(stringResource(R.string.studio_picker_sort_name)) },
                                    modifier = Modifier.heightIn(min = GlassNoir.Touch)
                                )
                            }
                        }
                    }
                    if (visible.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(stringResource(if (imported.isEmpty()) R.string.studio_picker_empty else R.string.nothing_found_by_search),
                                Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    items(visible, key = { it.toString() }) { uri ->
                        PickerTile(
                            uri, metadata[uri]?.name ?: fallback, (positions[uri] ?: -1) + 1,
                            onToggle = { toggle(uri) }, onPreview = { preview = uri }
                        )
                    }
                }
            }

            PickerStep.Review -> {
                LazyColumn(
                    Modifier.weight(1f), contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (selected.isEmpty()) item {
                        Text(stringResource(R.string.studio_picker_empty), Modifier.padding(12.dp))
                    }
                    items(selected, key = { it.toString() }) { uri ->
                        val index = positions.getValue(uri)
                        val name = metadata[uri]?.name ?: stringResource(R.string.studio_picker_image)
                        GlassPanel(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    PickerThumbnail(uri, Modifier.size(48.dp), onClick = { preview = uri })
                                    Column(Modifier.weight(1f)) {
                                        Text(stringResource(R.string.studio_picker_position, index + 1, name),
                                            fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            if (uri in unavailable) stringResource(R.string.studio_picker_unreadable)
                                            else metadata[uri]?.bytes?.let { Formatter.formatFileSize(context, it) }
                                                ?: stringResource(R.string.studio_picker_size_unknown),
                                            color = if (uri in unavailable) MaterialTheme.colorScheme.error
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(
                                        onClick = { selected = ArrayList(selected).apply { add(index - 1, removeAt(index)) } },
                                        enabled = index > 0 && !checking,
                                        modifier = Modifier.heightIn(min = GlassNoir.Touch)
                                    ) { Text(stringResource(R.string.studio_picker_move_up)) }
                                    TextButton(
                                        onClick = { selected = ArrayList(selected).apply { add(index + 1, removeAt(index)) } },
                                        enabled = index < selected.lastIndex && !checking,
                                        modifier = Modifier.heightIn(min = GlassNoir.Touch)
                                    ) { Text(stringResource(R.string.studio_picker_move_down)) }
                                    TextButton(
                                        onClick = { toggle(uri) }, enabled = !checking,
                                        modifier = Modifier.heightIn(min = GlassNoir.Touch)
                                    ) { Text(stringResource(R.string.remove)) }
                                }
                            }
                        }
                    }
                }
            }

            PickerStep.Actions -> PickerActions(
                modifier = Modifier.weight(1f),
                ordered = selected,
                selectionLabel = selectionLabel,
                lastUsedTools = lastUsedTools,
                onNavigate = onNavigate
            )
        }

        if (step != PickerStep.Actions && (step == PickerStep.Review || selected.isNotEmpty())) {
            GlassPanel(Modifier.fillMaxWidth().padding(bottom = 6.dp), radius = GlassNoir.NavigationRadius,
                surface = GlassSurface.Navigation) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(selectionLabel, fontWeight = FontWeight.Bold)
                            val sizes = selected.mapNotNull { metadata[it]?.bytes }
                            if (sizes.size == selected.size && sizes.isNotEmpty()) {
                                Text(Formatter.formatFileSize(context, sizes.sum()), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else if (selected.isNotEmpty()) {
                                Text(stringResource(R.string.studio_picker_size_unknown), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (step == PickerStep.Select) TextButton(
                            onClick = { step = PickerStep.Review },
                            modifier = Modifier.heightIn(min = GlassNoir.Touch)
                        ) { Text(stringResource(R.string.studio_picker_review)) }
                    }
                    if (step == PickerStep.Select && LocalDensity.current.fontScale <= 1.3f && WindowInsets.ime.getBottom(LocalDensity.current) == 0) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(selected, key = { it.toString() }) { uri ->
                                PickerThumbnail(uri, Modifier.size(GlassNoir.Touch), onClick = { preview = uri })
                            }
                        }
                    }
                    Button(
                        onClick = ::checkSelection, enabled = selected.isNotEmpty() && !checking,
                        modifier = Modifier.fillMaxWidth().heightIn(min = GlassNoir.Touch),
                        shape = RoundedCornerShape(GlassNoir.ActionRadius)
                    ) { Text(stringResource(if (checking) R.string.studio_picker_checking else R.string.studio_picker_continue)) }
                }
            }
        }
    }

    if (sources) {
        OneTimeImagePickingDialog(
            onDismiss = { sources = false }, picker = cardinality, imagePicker = picker, visible = true
        )
    }

    if (offerActionsInstead) {
        AlertDialog(
            onDismissRequest = { offerActionsInstead = false },
            title = { Text(stringResource(R.string.studio_picker_incompatible)) },
            confirmButton = {
                TextButton(onClick = { offerActionsInstead = false; step = PickerStep.Actions }) {
                    Text(stringResource(R.string.studio_picker_actions))
                }
            },
            dismissButton = {
                TextButton(onClick = { offerActionsInstead = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    if (discard) {
        AlertDialog(
            onDismissRequest = { discard = false },
            title = { Text(stringResource(R.string.studio_picker_discard)) },
            text = { Text(stringResource(R.string.studio_picker_discard_description)) },
            confirmButton = { TextButton(onClick = onExit) { Text(stringResource(R.string.studio_picker_discard_action)) } },
            dismissButton = { TextButton(onClick = { discard = false }) { Text(stringResource(R.string.cancel)) } }
        )
    }

    preview?.let { uri ->
        PickerPreview(
            uri = uri, item = metadata[uri], selected = uri in selected,
            onToggle = { toggle(uri) }, onClose = { preview = null }
        )
    }
}

@Composable
private fun PickerTile(uri: Uri, name: String, order: Int, onToggle: () -> Unit, onPreview: () -> Unit) {
    val shape = RoundedCornerShape(13.dp)
    val colors = MaterialTheme.colorScheme
    val previewLabel = stringResource(R.string.studio_picker_preview_file, name)
    val selectionLabel = if (order > 0) stringResource(R.string.studio_picker_position, order, name) else name
    Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(shape).background(colors.surfaceVariant)) {
        Box(
            Modifier.matchParentSize().toggleable(order > 0, role = Role.Checkbox, onValueChange = { onToggle() })
                .semantics { contentDescription = selectionLabel }
                .border(if (order > 0) 2.dp else 1.dp, if (order > 0) colors.primary else colors.outline, shape)
        ) {
            Picture(uri, Modifier.matchParentSize().padding(2.dp).clip(shape), shimmerEnabled = false,
                crossfadeEnabled = false, showTransparencyChecker = false, size = 320)
            if (order > 0) {
                Surface(
                    Modifier.align(Alignment.TopEnd).padding(5.dp),
                    shape = RoundedCornerShape(50), color = colors.primary, contentColor = colors.onPrimary
                ) { Text(order.toString(), Modifier.padding(horizontal = 8.dp, vertical = 3.dp)) }
            }
        }
        IconButton(onClick = onPreview, modifier = Modifier.align(Alignment.BottomEnd).size(48.dp)) {
            Surface(shape = RoundedCornerShape(50), color = colors.surface) {
                Icon(Icons.Rounded.Visibility, previewLabel, Modifier.padding(5.dp))
            }
        }
    }
}

@Composable
private fun PickerThumbnail(uri: Uri, modifier: Modifier, onClick: (() -> Unit)? = null) {
    Picture(
        uri, modifier.clip(RoundedCornerShape(9.dp))
            .then(if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick)),
        contentDescription = if (onClick == null) null else stringResource(R.string.studio_picker_preview),
        size = 144, shimmerEnabled = false, showTransparencyChecker = false, crossfadeEnabled = false
    )
}

@Composable
private fun PickerPreview(uri: Uri, item: ImportedImage?, selected: Boolean, onToggle: () -> Unit, onClose: () -> Unit) {
    val context = LocalContext.current
    val details by produceState<Pair<String?, String?>>(null to null, uri) {
        value = withContext(Dispatchers.IO) {
            runCatching { uri.extension()?.uppercase() }.getOrNull() to
                runCatching { uri.imageSize()?.let { "${it.width} × ${it.height}" } }.getOrNull()
        }
    }
    var zoom by rememberSaveable(uri) { mutableStateOf(false) }
    val zoomLabel = stringResource(R.string.zoom)
    Dialog(onDismissRequest = onClose) {
        GlassPanel(Modifier.fillMaxWidth()) {
            Column(
                Modifier.heightIn(max = 540.dp).verticalScroll(rememberScrollState()).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(item?.name ?: stringResource(R.string.studio_picker_image), fontWeight = FontWeight.Bold)
                Box(Modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(GlassNoir.TileRadius))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .clickable(role = Role.Button, onClickLabel = zoomLabel) { zoom = true }) {
                    Picture(uri, Modifier.matchParentSize(), contentScale = ContentScale.Fit,
                        size = 1024, showTransparencyChecker = false)
                    Surface(Modifier.align(Alignment.BottomEnd).padding(8.dp),
                        shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surface) {
                        Text(zoomLabel, Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }
                ZoomModalSheet(data = uri, visible = zoom, onDismiss = { zoom = false })
                Text(
                    listOfNotNull(
                        item?.bytes?.let { Formatter.formatFileSize(context, it) }
                            ?: stringResource(R.string.studio_picker_size_unknown),
                        details.first, details.second
                    ).joinToString(" · ")
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Button(onClick = onToggle, modifier = Modifier.heightIn(min = GlassNoir.Touch)) {
                        Text(stringResource(if (selected) R.string.studio_picker_deselect else R.string.studio_picker_select))
                    }
                    TextButton(onClick = onClose, modifier = Modifier.heightIn(min = GlassNoir.Touch)) {
                        Text(stringResource(R.string.close))
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerActions(
    modifier: Modifier,
    ordered: List<Uri>,
    selectionLabel: String,
    lastUsedTools: List<UiLastUsedTool>,
    onNavigate: (Screen) -> Unit
) {
    val settings = LocalSettingsState.current
    var search by rememberSaveable { mutableStateOf("") }
    var showHidden by rememberSaveable { mutableStateOf(false) }
    val (available, hidden) = ordered.screenList(extraDataType = null).value
    val query = if (settings.screensSearchEnabled) search.trim() else ""
    val recent = if (settings.showToolsHistory && query.isEmpty()) {
        lastUsedTools.mapNotNull { recent -> available.firstOrNull { it.id == recent.screen.id } }.take(5)
    } else emptyList()
    val shown = when {
        query.isNotEmpty() -> (available + hidden).filter { it.matchesSearchQuery(query) }
        showHidden -> available + hidden
        else -> available
    }
    LazyColumn(modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(GlassNoir.Gap)) {
        item {
            GlassPanel(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(selectionLabel, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(ordered, key = { it.toString() }) { uri -> PickerThumbnail(uri, Modifier.size(44.dp)) }
                    }
                }
            }
        }
        if (settings.screensSearchEnabled) item {
            OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text(stringResource(R.string.studio_find_tool)) })
        }
        if (recent.isNotEmpty()) {
            item { Text(stringResource(R.string.recently_used), fontWeight = FontWeight.Bold) }
            items(recent) { screen -> StudioToolCard(screen, { onNavigate(screen) }, listMode = true) }
        }
        if (hidden.isNotEmpty() && query.isEmpty()) item {
            FilterChip(selected = showHidden, onClick = { showHidden = !showHidden },
                label = { Text(stringResource(R.string.hidden_tools)) }, modifier = Modifier.heightIn(min = GlassNoir.Touch))
        }
        if (shown.isEmpty()) item {
            Text(stringResource(if (query.isEmpty()) R.string.studio_picker_no_actions else R.string.nothing_found_by_search))
        }
        items(shown) { screen -> StudioToolCard(screen, { onNavigate(screen) }, listMode = true) }
    }
}
