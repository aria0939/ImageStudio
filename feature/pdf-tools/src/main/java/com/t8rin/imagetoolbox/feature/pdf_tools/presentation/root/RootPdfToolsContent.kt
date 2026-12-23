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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.FileOpen
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFilePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoir
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoirTheme
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.widget.AdaptiveLayoutScreen
import com.t8rin.imagetoolbox.core.ui.widget.buttons.BottomButtonsBlock
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedBadge
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.modifier.scaleOnTap
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.core.ui.widget.text.marquee
import com.t8rin.imagetoolbox.feature.pdf_tools.presentation.root.screenLogic.RootPdfToolsComponent

@Composable
fun RootPdfToolsContent(component: RootPdfToolsComponent) {
    GlassNoirTheme { PdfStudioBody(component) }
}

@Composable
private fun PdfStudioBody(component: RootPdfToolsComponent) {
    var query by rememberSaveable { mutableStateOf("") }
    var selectedGroup by rememberSaveable { mutableStateOf<PdfStudioGroup?>(null) }
    val context = LocalContext.current
    val options = Screen.PdfTools.options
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

    AdaptiveLayoutScreen(
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.marquee()
            ) {
                Text(
                    text = stringResource(R.string.studio_pdf_title),
                    textAlign = TextAlign.Center
                )
                EnhancedBadge(
                    content = {
                        Text(
                            text = Screen.PdfTools.options.size.toString()
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary,
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .padding(bottom = 12.dp)
                        .scaleOnTap {
                            AppToastHost.showConfetti()
                        }
                )
            }
        },
        topAppBarPersistentActions = { TopAppBarEmoji() },
        underTopAppBarContent = {
            Text(
                stringResource(R.string.studio_pdf_subtitle),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )
        },
        onGoBack = component.onGoBack,
        shouldDisableBackHandler = true,
        buttons = {},
        controls = {
            Scaffold(
                containerColor = Color.Transparent,
                bottomBar = {
                    BottomButtonsBlock(
                        isNoData = true,
                        showNullDataButtonAsContainer = true,
                        isPrimaryButtonVisible = false,
                        onSecondaryButtonClick = selectionPdfPicker::pickFile,
                        onPrimaryButtonClick = { },
                        actions = { },
                        secondaryButtonIcon = Icons.Rounded.FileOpen,
                        secondaryButtonText = stringResource(R.string.pick_files)
                    )
                },
                contentWindowInsets = WindowInsets.systemBars
                    .union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Start)
            ) { contentPadding ->
                LazyVerticalStaggeredGrid(
                    modifier = Modifier.fillMaxHeight(),
                    columns = StaggeredGridCells.Adaptive(150.dp),
                    horizontalArrangement = Arrangement.spacedBy(
                        space = 12.dp,
                        alignment = Alignment.CenterHorizontally
                    ),
                    verticalItemSpacing = 12.dp,
                    contentPadding = contentPadding + PaddingValues(16.dp),
                    flingBehavior = enhancedFlingBehavior()
                ) {
                    item(span = StaggeredGridItemSpan.FullLine) {
                        GlassPanel(surface = GlassSurface.Hero, radius = GlassNoir.HeroRadius) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.FileOpen,
                                    contentDescription = null,
                                    tint = GlassNoir.pdfAccent,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    stringResource(R.string.studio_pdf_hero),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(stringResource(R.string.studio_pdf_hero_sub), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { component.onNavigate(Screen.PdfTools.ImagesToPdf()) },
                                        modifier = Modifier.weight(1f).heightIn(min = GlassNoir.Touch)
                                    ) { Text(stringResource(R.string.studio_pdf_create)) }
                                    OutlinedButton(
                                        onClick = { component.onNavigate(Screen.PdfTools.Preview()) },
                                        modifier = Modifier.weight(1f).heightIn(min = GlassNoir.Touch)
                                    ) { Text(stringResource(R.string.studio_pdf_open)) }
                                }
                            }
                        }
                    }
                    item(span = StaggeredGridItemSpan.FullLine) {
                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                shape = RoundedCornerShape(GlassNoir.TileRadius),
                                placeholder = { Text(stringResource(R.string.studio_pdf_search)) }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(selected = selectedGroup == null, onClick = { selectedGroup = null },
                                    label = { Text(stringResource(R.string.all)) })
                                PdfStudioGroup.entries.forEach { group ->
                                    FilterChip(selected = selectedGroup == group, onClick = { selectedGroup = group },
                                        label = { Text(stringResource(group.title)) })
                                }
                            }
                            Text(stringResource(R.string.studio_pdf_count, filtered.size),
                                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                        }
                    }
                    if (filtered.isEmpty()) {
                        item(span = StaggeredGridItemSpan.FullLine) {
                            Text(stringResource(R.string.studio_pdf_no_results),
                                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(12.dp))
                        }
                    }
                    PdfStudioGroup.entries.forEach { group ->
                        val groupOptions = filtered.filter { pdfStudioGroup(it) == group }
                        if (groupOptions.isNotEmpty()) {
                            item(span = StaggeredGridItemSpan.FullLine) {
                                Text(stringResource(group.title), style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                            }
                            items(groupOptions) { screen ->
                                PdfStudioToolCard(screen) { component.onNavigate(screen) }
                            }
                        }
                    }
                }
            }
        },
        imagePreview = {},
        placeImagePreview = false,
        showImagePreviewAsStickyHeader = false,
        placeControlsSeparately = true,
        canShowScreenData = true,
        noDataControls = {},
        actions = {}
    )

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
