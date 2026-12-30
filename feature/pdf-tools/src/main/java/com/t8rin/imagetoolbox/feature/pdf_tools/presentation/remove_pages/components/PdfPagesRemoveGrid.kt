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

package com.t8rin.imagetoolbox.feature.pdf_tools.presentation.remove_pages.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.CheckCircle
import com.t8rin.imagetoolbox.core.resources.icons.Pages
import com.t8rin.imagetoolbox.core.resources.icons.Restore
import com.t8rin.imagetoolbox.core.domain.utils.ListUtils.toggle
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface
import com.t8rin.imagetoolbox.core.ui.theme.ImageToolboxThemeForPreview
import com.t8rin.imagetoolbox.core.ui.utils.helper.EnPreview
import com.t8rin.imagetoolbox.core.ui.widget.controls.page.PageInputDialog
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture

@Composable
internal fun PdfPagesRemoveGrid(
    pages: List<Any>,
    modifier: Modifier = Modifier,
    onUpdatePages: (List<Int>) -> Unit,
    onClearAll: () -> Unit,
    pagesToDelete: List<Int>,
    onClickPage: (Int) -> Unit,
    title: String = stringResource(R.string.studio_pdf_remove_title),
    coerceHeight: Boolean = true,
    pagesCount: Int
) {
    var showPageSelector by rememberSaveable { mutableStateOf(false) }
    var showQuickSelection by remember { mutableStateOf(false) }
    val removedCount = pagesToDelete.distinct().count { it in 0 until pagesCount }
    val keptCount = (pagesCount - removedCount).coerceAtLeast(0)
    val maxGridHeight = if (coerceHeight) LocalWindowInfo.current.containerDpSize.height * 0.56f else 500.dp
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassPanel(Modifier.fillMaxWidth(), radius = 20.dp, surface = GlassSurface.Hero) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.studio_pdf_remove_instruction),
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassPanel(Modifier.weight(1f), radius = 15.dp) {
                        Column(Modifier.padding(12.dp)) {
                            Text(keptCount.toString(), style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text(stringResource(R.string.studio_pdf_keep_pages), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    GlassPanel(Modifier.weight(1f), radius = 15.dp) {
                        Column(Modifier.padding(12.dp)) {
                            Text(removedCount.toString(), style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                            Text(stringResource(R.string.studio_pdf_removed_pages), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (pagesCount > 0 && keptCount == 0) Text(
                    stringResource(R.string.studio_pdf_keep_one), color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box {
                        OutlinedButton(onClick = { showQuickSelection = true }, enabled = pagesCount > 0, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.studio_pdf_quick_selection))
                        }
                        DropdownMenu(expanded = showQuickSelection, onDismissRequest = { showQuickSelection = false }) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.manually)) }, onClick = {
                                showQuickSelection = false
                                showPageSelector = true
                            })
                            DropdownMenuItem(text = { Text(stringResource(R.string.studio_pdf_remove_even)) }, enabled = pagesCount > 1, onClick = {
                                showQuickSelection = false
                                onUpdatePages((0 until pagesCount).filter { (it + 1) % 2 == 0 })
                            })
                            DropdownMenuItem(text = { Text(stringResource(R.string.studio_pdf_remove_odd)) }, enabled = pagesCount > 1, onClick = {
                                showQuickSelection = false
                                onUpdatePages((0 until pagesCount).filter { (it + 1) % 2 != 0 })
                            })
                        }
                    }
                    TextButton(onClick = onClearAll, enabled = removedCount > 0, modifier = Modifier.heightIn(min = 48.dp)) {
                        Icon(Icons.Rounded.Restore, null, Modifier.size(19.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.reset))
                    }
                }
            }
        }
        LazyVerticalGrid(
            state = rememberLazyGridState(),
            modifier = Modifier.fillMaxWidth().heightIn(max = maxGridHeight),
            contentPadding = PaddingValues(bottom = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            columns = GridCells.Adaptive(minSize = 126.dp)
        ) {
            itemsIndexed(items = pages, key = { index, _ -> index }) { index, page ->
                val selected = index in pagesToDelete
                val pageLabel = stringResource(R.string.studio_pdf_page_number, index + 1)
                val stateLabel = stringResource(if (selected) R.string.studio_pdf_page_remove else R.string.studio_pdf_page_keep)
                val shape = RoundedCornerShape(15.dp)
                val accent = if (selected) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
                GlassPanel(Modifier.fillMaxWidth().clip(shape).border(if (selected) 2.dp else 1.dp, accent, shape)
                    .toggleable(value = selected, role = Role.Checkbox, onValueChange = { onClickPage(index) })
                    .semantics { contentDescription = pageLabel; stateDescription = stateLabel }, radius = 15.dp) {
                    Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(Modifier.fillMaxWidth().aspectRatio(.84f).clip(RoundedCornerShape(9.dp))
                            .background(Color.White)) {
                            Picture(model = page, contentDescription = null, modifier = Modifier.fillMaxSize(),
                                showTransparencyChecker = false, contentScale = ContentScale.Fit)
                            if (selected) {
                                Box(Modifier.matchParentSize().background(MaterialTheme.colorScheme.error.copy(alpha = .14f)))
                                Icon(Icons.Rounded.CheckCircle, null, Modifier.align(Alignment.TopEnd).padding(5.dp).size(28.dp),
                                    tint = MaterialTheme.colorScheme.error)
                            }
                        }
                        Text(pageLabel, fontWeight = FontWeight.SemiBold)
                        Text(stateLabel,
                            color = if (selected) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }

    PageInputDialog(
        visible = showPageSelector,
        onDismiss = { showPageSelector = false },
        value = pagesToDelete,
        onValueChange = onUpdatePages,
        pagesCount = pagesCount
    )
}

@Composable
@EnPreview
private fun Preview() = ImageToolboxThemeForPreview(true) {
    var files by remember {
        mutableStateOf(
            List(15) {
                "file:///uri_$it.pdf".toUri()
            }
        )
    }

    var rotations by remember(files) {
        mutableStateOf(
            emptyList<Int>()
        )
    }
    LazyColumn {
        item {
            PdfPagesRemoveGrid(
                pages = files,
                pagesToDelete = rotations,
                onClearAll = {
                    rotations = emptyList()
                },
                onClickPage = {
                    rotations = rotations.toggle(it)
                },
                onUpdatePages = {
                    rotations = it
                },
                pagesCount = 100
            )
        }

        items(30) {
            Text("TEST $it")
        }
    }
}