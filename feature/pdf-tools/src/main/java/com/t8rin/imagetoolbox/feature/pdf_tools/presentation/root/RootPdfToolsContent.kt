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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation.root

import android.net.Uri
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.draw.scale
import com.t8rin.imagetoolbox.core.ui.theme.StudioJellyGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.FileOpen
import com.t8rin.imagetoolbox.core.resources.icons.ArrowBack
import com.t8rin.imagetoolbox.core.resources.icons.Bookmark
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFilePicker
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoir
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoirTheme
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.root.screenLogic.RootPdfToolsComponent

@Composable
fun RootPdfToolsContent(component: RootPdfToolsComponent) {
    GlassNoirTheme { PdfStudioBody(component) }
}

@Composable
private fun PdfStudioBody(component: RootPdfToolsComponent) {
    var query by rememberSaveable { mutableStateOf("") }
    var catalog by rememberSaveable { mutableStateOf(false) }
    var pinned by rememberSaveable { mutableStateOf(false) }
    var selectedGroup by rememberSaveable { mutableStateOf<PdfStudioGroup?>(null) }
    val context = LocalContext.current
    val searching = catalog && WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val options = Screen.PdfTools.options
    // Private local tool identifiers only; never save PDF URIs or document data.
    val preferences = remember(context) { context.getSharedPreferences("studio_pdf_pins", Context.MODE_PRIVATE) }
    var pinnedIds by remember(preferences) {
        mutableStateOf(preferences.getStringSet("tool_ids", emptySet()).orEmpty().toSet())
    }
    val pinnedOptions = options.filter { it.id.toString() in pinnedIds }
    fun togglePin(screen: Screen) {
        val id = screen.id.toString()
        pinnedIds = if (id in pinnedIds) pinnedIds - id else pinnedIds + id
        preferences.edit().putStringSet("tool_ids", pinnedIds).apply()
    }
    val filtered = options.filter { screen ->
        (selectedGroup == null || pdfStudioGroup(screen) == selectedGroup) &&
            (query.isBlank() || context.getString(screen.title).contains(query.trim(), ignoreCase = true) ||
                context.getString(screen.subtitle).contains(query.trim(), ignoreCase = true))
    }
    var tempSelectionUris by rememberSaveable { mutableStateOf(emptyList<Uri>()) }
    var showSelectionPdfPicker by rememberSaveable { mutableStateOf(false) }

    val selectionPdfPicker = rememberFilePicker(
        mimeType = MimeType.Pdf,
        onSuccess = { uris: List<Uri> ->
            tempSelectionUris = uris
            showSelectionPdfPicker = true
        }
    )

    val goBack: () -> Unit = {
        if (catalog || pinned) { catalog = false; pinned = false; query = ""; selectedGroup = null }
        else component.onGoBack()
    }
    BackHandler(enabled = !showSelectionPdfPicker, onBack = goBack)
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
        .windowInsetsPadding(WindowInsets.safeDrawing).imePadding()
        .padding(horizontal = GlassNoir.ScreenPadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassPanel(radius = GlassNoir.TileRadius) {
                IconButton(onClick = goBack) { Icon(Icons.Rounded.ArrowBack, stringResource(R.string.close),
                    Modifier.scale(if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f, 1f)) }
            }
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(stringResource(R.string.studio_pdf_title), fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
                if (!searching) Text(stringResource(R.string.studio_pdf_subtitle), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (!searching) StudioJellyGrid(
            labels = listOf(stringResource(R.string.studio_pdf_workspace), stringResource(R.string.studio_pdf_catalog), stringResource(R.string.studio_pdf_pinned)),
            selectedIndex = if (pinned) 2 else if (catalog) 1 else 0,
            columns = 3,
            onSelect = { index ->
                catalog = index == 1
                pinned = index == 2
                if (!catalog) { query = ""; selectedGroup = null }
            }
        )
        key(catalog, pinned) {
            if (pinned) {
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)) {
                    item {
                        GlassPanel(Modifier.fillMaxWidth(), surface = GlassSurface.Hero, radius = GlassNoir.HeroRadius) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(stringResource(R.string.studio_pdf_pinned_count, pinnedOptions.size), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(stringResource(R.string.studio_pdf_pin_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (pinnedOptions.isEmpty()) Button(onClick = { pinned = false; catalog = true }, modifier = Modifier.fillMaxWidth().heightIn(min = GlassNoir.Touch)) {
                                    Text(stringResource(R.string.studio_pdf_browse_tools))
                                }
                            }
                        }
                    }
                    items(pinnedOptions, key = { it.id }) { screen ->
                        PdfCatalogRow(screen, true, onOpen = { component.onNavigate(screen) }, onPin = { togglePin(screen) })
                    }
                }
            } else if (!catalog) {
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)) {
                    item {
                        GlassPanel(Modifier.fillMaxWidth(), surface = GlassSurface.Hero, radius = GlassNoir.HeroRadius) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.FileOpen, null, tint = GlassNoir.pdfAccent, modifier = Modifier.size(44.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(stringResource(R.string.studio_pdf_hero), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                        Text(stringResource(R.string.studio_pdf_hero_sub), color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                                Button(onClick = { component.onNavigate(Screen.PdfTools.ImagesToPdf()) },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = GlassNoir.Touch)) {
                                    Text(stringResource(R.string.studio_pdf_create))
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { component.onNavigate(Screen.PdfTools.Preview()) },
                                        modifier = Modifier.weight(1f).heightIn(min = GlassNoir.Touch)) {
                                        Text(stringResource(R.string.studio_pdf_open))
                                    }
                                    OutlinedButton(onClick = selectionPdfPicker::pickFile,
                                        modifier = Modifier.weight(1f).heightIn(min = GlassNoir.Touch)) {
                                        Text(stringResource(R.string.pick_files))
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Text(stringResource(R.string.studio_pdf_choose_task), fontWeight = FontWeight.Bold, fontSize = 18.sp,
                            modifier = Modifier.padding(vertical = 3.dp))
                    }
                    items(PdfStudioGroup.entries) { group ->
                        val groupOptions = options.filter { pdfStudioGroup(it) == group }
                        GlassPanel(Modifier.fillMaxWidth(), radius = GlassNoir.TileRadius,
                            onClick = { selectedGroup = group; query = ""; catalog = true }) {
                            Row(Modifier.padding(14.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Icon(groupOptions.firstOrNull()?.icon ?: Icons.Rounded.FileOpen, null,
                                    tint = GlassNoir.pdfAccent, modifier = Modifier.size(28.dp))
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(stringResource(group.title), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    Text(groupOptions.take(3).joinToString(" · ") { context.getString(it.title) },
                                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall,
                                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                Text(groupOptions.size.toString(), color = GlassNoir.pdfAccent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                val results = rememberLazyListState()
                var previousQuery by rememberSaveable { mutableStateOf(query) }
                var previousGroup by rememberSaveable { mutableStateOf(selectedGroup) }
                LaunchedEffect(query, selectedGroup) {
                    if (previousQuery != query || previousGroup != selectedGroup) {
                        results.scrollToItem(0)
                        previousQuery = query
                        previousGroup = selectedGroup
                    }
                }
                OutlinedTextField(value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(),
                    trailingIcon = if (query.isBlank()) null else {
                        { TextButton(onClick = { query = "" }) { Text(stringResource(R.string.studio_clear)) } }
                    },
                    singleLine = true, shape = RoundedCornerShape(GlassNoir.TileRadius),
                    placeholder = { Text(stringResource(R.string.studio_pdf_search)) })
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = selectedGroup == null, onClick = { selectedGroup = null }, label = { Text(stringResource(R.string.all)) })
                    PdfStudioGroup.entries.forEach { group ->
                        FilterChip(selected = selectedGroup == group, onClick = { selectedGroup = group },
                            label = { Text(stringResource(group.title)) })
                    }
                }
                Text(stringResource(R.string.studio_pdf_count, filtered.size),
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = results, verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)) {
                    if (filtered.isEmpty()) item {
                        Text(stringResource(R.string.studio_pdf_no_results), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(12.dp))
                    }
                    PdfStudioGroup.entries.forEach { group ->
                        val groupOptions = filtered.filter { pdfStudioGroup(it) == group }
                        if (groupOptions.isNotEmpty()) {
                            item { Text(stringResource(group.title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                            items(groupOptions, key = { it.id }) { screen ->
                                PdfCatalogRow(screen, screen.id.toString() in pinnedIds,
                                    onOpen = { component.onNavigate(screen) }, onPin = { togglePin(screen) })
                            }
                        }
                    }
                }
            }
        }
    }

    EnhancedModalBottomSheet(
        visible = showSelectionPdfPicker,
        onDismiss = {
            showSelectionPdfPicker = it
        },
        confirmButton = {
            EnhancedButton(
                onClick = {
                    showSelectionPdfPicker = false
                },
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(stringResource(id = R.string.close))
            }
        },
        sheetContent = {
            if (tempSelectionUris.isEmpty()) showSelectionPdfPicker = false
            DisposableEffect(Unit) {
                onDispose { tempSelectionUris = emptyList() }
            }

            val tools = remember(tempSelectionUris) {
                Screen.PdfTools.options(tempSelectionUris)
            }

            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Adaptive(250.dp),
                horizontalArrangement = Arrangement.spacedBy(
                    space = 12.dp,
                    alignment = Alignment.CenterHorizontally
                ),
                verticalItemSpacing = 12.dp,
                contentPadding = PaddingValues(12.dp),
                flingBehavior = enhancedFlingBehavior()
            ) {
                items(tools) { screen ->
                    PdfStudioToolCard(screen) {
                        showSelectionPdfPicker = false
                        component.onNavigate(screen)
                    }
                }
            }
        },
        title = {
            TitleItem(
                text = stringResource(id = R.string.pick_files),
                icon = Icons.Rounded.FileOpen
            )
        }
    )
}
private enum class PdfStudioGroup(val title: Int) {
    Create(R.string.studio_pdf_create_group),
    Organize(R.string.studio_pdf_organize_group),
    Edit(R.string.studio_pdf_edit_group),
    Optimize(R.string.studio_pdf_optimize_group),
    Secure(R.string.studio_pdf_secure_group),
    ViewConvert(R.string.studio_pdf_view_group)
}

private fun pdfStudioGroup(screen: Screen): PdfStudioGroup = when (screen) {
    is Screen.PdfTools.ImagesToPdf, is Screen.PdfTools.ComicToPdf,
    is Screen.PdfTools.PdfContactSheet, is Screen.PalettePdfTool, is Screen.PdfTools.ZipConvert -> PdfStudioGroup.Create
    is Screen.PdfTools.Merge, is Screen.PdfTools.Split, is Screen.PdfTools.ExtractPages,
    is Screen.PdfTools.RemovePages, is Screen.PdfTools.Rearrange, is Screen.PdfTools.Rotate -> PdfStudioGroup.Organize
    is Screen.PdfTools.Crop, is Screen.PdfTools.ResizePdfPages, is Screen.PdfTools.PageNumbers,
    is Screen.PdfTools.Watermark, is Screen.PdfTools.Signature, is Screen.PdfTools.RemoveAnnotations,
    is Screen.PdfTools.Flatten -> PdfStudioGroup.Edit
    is Screen.PdfTools.Compress, is Screen.PdfTools.Grayscale, is Screen.PdfTools.Repair -> PdfStudioGroup.Optimize
    is Screen.PdfTools.Protect, is Screen.PdfTools.Unlock, is Screen.PdfTools.SanitizePdf,
    is Screen.PdfTools.Metadata -> PdfStudioGroup.Secure
    else -> PdfStudioGroup.ViewConvert
}

@Composable
private fun PdfCatalogRow(screen: Screen, pinned: Boolean, onOpen: () -> Unit, onPin: () -> Unit) {
    val title = stringResource(screen.title)
    GlassPanel(Modifier.fillMaxWidth(), radius = GlassNoir.TileRadius, onClick = onOpen) {
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 5.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassPanel(radius = 14.dp) {
                Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                    Icon(screen.icon ?: Icons.Rounded.FileOpen, null, tint = GlassNoir.pdfAccent, modifier = Modifier.size(26.dp))
                }
            }
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold)
                Text(stringResource(screen.subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = onPin) {
                Icon(if (pinned) Icons.Rounded.Bookmark else Icons.Outlined.Bookmark,
                    contentDescription = stringResource(if (pinned) R.string.studio_pdf_unpin_tool else R.string.studio_pdf_pin_tool, title),
                    tint = if (pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun PdfStudioToolCard(screen: Screen, onClick: () -> Unit) {
    GlassPanel(modifier = Modifier.fillMaxWidth(), radius = GlassNoir.TileRadius, onClick = onClick) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(screen.icon ?: Icons.Rounded.FileOpen, contentDescription = null, tint = GlassNoir.pdfAccent, modifier = Modifier.size(25.dp))
            Text(stringResource(screen.title), fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(stringResource(screen.subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp, lineHeight = 16.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
        }
    }
}
