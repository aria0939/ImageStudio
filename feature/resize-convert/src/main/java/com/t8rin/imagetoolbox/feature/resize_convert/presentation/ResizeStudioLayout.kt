/* SPDX-License-Identifier: Apache-2.0 */
package com.t8rin.imagetoolbox.feature.resize_convert.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.t8rin.imagetoolbox.core.domain.utils.humanFileSize
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.*
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.StudioJellyGrid
import com.t8rin.imagetoolbox.core.ui.widget.modifier.clearFocusOnTap
import kotlin.math.roundToInt

internal enum class ResizeStudioTab { Resize, Format, Image, Options }
private val panelShape = RoundedCornerShape(12.dp)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ResizeStudioLayout(
    hasImage: Boolean,
    busy: Boolean,
    hasChanges: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    sourceSize: Long,
    outputSize: Long,
    format: String,
    showingOriginal: Boolean,
    outputAvailable: Boolean,
    onOriginal: () -> Unit,
    onOutput: () -> Unit,
    onBack: () -> Unit,
    onReset: () -> Unit,
    onCompare: () -> Unit,
    onZoom: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onReplace: () -> Unit,
    onReplaceLong: () -> Unit,
    onSave: () -> Unit,
    onSaveLong: () -> Unit,
    actions: @Composable () -> Unit,
    preview: @Composable () -> Unit,
    thumbnails: @Composable () -> Unit,
    emptyContent: @Composable () -> Unit,
    controls: @Composable (ResizeStudioTab) -> Unit
) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    var fullPreview by rememberSaveable { mutableStateOf(false) }
    val tabStateHolder = rememberSaveableStateHolder()
    BackHandler(enabled = hasChanges || fullPreview) { if (fullPreview) fullPreview = false else onBack() }
    LaunchedEffect(hasImage) { if (!hasImage) fullPreview = false }
    val pane: @Composable (Modifier) -> Unit = { modifier ->
        GlassPanel(modifier = modifier, radius = 18.dp) {
            Column(Modifier.fillMaxSize().padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.weight(1f).clip(panelShape).border(1.dp, MaterialTheme.colorScheme.outline, panelShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow).padding(2.dp)) {
                        StudioJellyGrid(listOf(stringResource(R.string.original), stringResource(R.string.studio_compress_output_tab)),
                            if (showingOriginal) 0 else 1, 2, { if (it == 0) onOriginal() else onOutput() },
                            enabled = { it == 0 || outputAvailable }, tileBackground = false)
                    }
                    ResizeHeaderIcon(Icons.Outlined.Compare, stringResource(R.string.compare), outputAvailable, onCompare)
                    ResizeHeaderIcon(Icons.Outlined.ZoomIn, stringResource(R.string.zoom), outputAvailable, onZoom)
                    ResizeHeaderIcon(Icons.Outlined.FitScreen, stringResource(R.string.studio_processing_canvas), true) {
                        fullPreview = !fullPreview
                    }
                }
                Box(Modifier.fillMaxWidth().weight(1f).clip(panelShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    .border(1.dp, MaterialTheme.colorScheme.outline, panelShape).clipToBounds(),
                    contentAlignment = Alignment.Center) { preview() }
                thumbnails()
            }
        }
    }
    val panel: @Composable (Modifier) -> Unit = { modifier ->
        GlassPanel(modifier = modifier, radius = 18.dp) {
            Column(Modifier.fillMaxSize().padding(7.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.fillMaxWidth().clip(panelShape).border(1.dp, MaterialTheme.colorScheme.outline, panelShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow).padding(3.dp)) {
                    StudioJellyGrid(
                        labels = listOf(stringResource(R.string.studio_resize_tab), stringResource(R.string.studio_compress_section_format),
                            stringResource(R.string.image), stringResource(R.string.studio_processing_options)),
                        selectedIndex = selected, columns = 4, onSelect = { selected = it },
                        icons = listOf(Icons.Outlined.ImageResize, Icons.Outlined.File, Icons.Outlined.Image, Icons.Rounded.Tune),
                        tileBackground = false
                    )
                }
                // The canvas and tab strip are fixed: only the selected panel can scroll
                // for accessibility/compact height or additional encoder-specific options.
                tabStateHolder.SaveableStateProvider(selected) {
                    Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        controls(ResizeStudioTab.entries[selected])
                    }
                }
            }
        }
    }
    val dock: @Composable () -> Unit = {
        GlassPanel(Modifier.fillMaxWidth(), radius = 18.dp) {
            Row(Modifier.fillMaxWidth().padding(6.dp), horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.clip(panelShape).border(1.dp, MaterialTheme.colorScheme.outline, panelShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)) {
                    DockIcon(Icons.Rounded.Undo, stringResource(R.string.studio_crop_undo), !busy && canUndo, onUndo)
                    DockIcon(Icons.Rounded.Redo, stringResource(R.string.studio_crop_redo), !busy && canRedo, onRedo)
                }
                Column(Modifier.widthIn(min = 52.dp).height(54.dp).clip(panelShape)
                    .border(1.dp, MaterialTheme.colorScheme.outline, panelShape)
                    .combinedClickable(enabled = !busy, role = Role.Button, onClick = onReplace, onLongClick = onReplaceLong)
                    .padding(horizontal = 5.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center) {
                    Icon(Icons.Outlined.FileReplace, null, Modifier.size(22.dp))
                    Text(stringResource(R.string.studio_crop_replace), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(Modifier.weight(1f).heightIn(min = 54.dp).clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(Color(0xFF52A7FF), Color(0xFF2342C8))))
                    .border(1.dp, Color(0xFF9CD9FF), CircleShape)
                    .combinedClickable(enabled = !busy, role = Role.Button, onClick = onSave, onLongClick = onSaveLong,
                        onLongClickLabel = stringResource(R.string.studio_editor_save_options))
                    .padding(horizontal = 8.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center) {
                    Box(Modifier.size(28.dp).clip(CircleShape).background(Color.White.copy(alpha = .16f)),
                        contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Check, null, Modifier.size(20.dp), Color.White)
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.studio_resize_save), fontSize = 14.sp, fontWeight = FontWeight.Bold,
                        color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).imePadding()
            .clearFocusOnTap(true).padding(horizontal = 12.dp, vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ResizeHeaderIcon(Icons.Rounded.ArrowBack, stringResource(R.string.studio_crop_back), true, onBack)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.studio_resize_title), fontSize = 21.sp, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(stringResource(R.string.studio_resize_adjust), fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (hasImage) {
                    ResizeHeaderIcon(Icons.Rounded.ImageReset, stringResource(R.string.reset_image), !busy, onReset)
                    Box(Modifier.clip(panelShape).border(1.dp, MaterialTheme.colorScheme.outline, panelShape)) { actions() }
                }
            }
            if (!hasImage) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (busy) CircularProgressIndicator() else emptyContent()
                }
            } else {
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val keyboard = WindowInsets.ime.getBottom(LocalDensity.current) > 0
                    val wide = maxWidth >= 600.dp
                    if (wide && !fullPreview) {
                        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                pane(Modifier.weight(1f).fillMaxWidth())
                                ResizeSummary(sourceSize, outputSize, format)
                            }
                            panel(Modifier.weight(1f).fillMaxHeight())
                        }
                    } else {
                        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            if (!keyboard || fullPreview) {
                                pane(Modifier.fillMaxWidth().weight(if (fullPreview) 1f else .94f))
                                ResizeSummary(sourceSize, outputSize, format)
                            }
                            if (!fullPreview) panel(Modifier.fillMaxWidth().weight(1f))
                        }
                    }
                }
                dock()
            }
        }
    }
}

@Composable
private fun ResizeSummary(source: Long, output: Long, format: String) {
    GlassPanel(Modifier.fillMaxWidth(), radius = 16.dp) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
            SummaryCell(stringResource(R.string.original), source.takeIf { it > 0 }?.let { humanFileSize(it) } ?: "—", Modifier.weight(1f))
            Icon(Icons.Rounded.ArrowRight, null, Modifier.size(18.dp), MaterialTheme.colorScheme.onSurfaceVariant)
            val delta = if (source > 0L && output > 0L) ((output - source) * 100.0 / source).roundToInt() else null
            SummaryCell(stringResource(R.string.studio_resize_output_estimate),
                output.takeIf { it > 0 }?.let { humanFileSize(it) } ?: stringResource(R.string.studio_compress_calculating), Modifier.weight(1.2f))
            if (delta != null) {
                val tint = if (delta <= 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                Text((if (delta > 0) "+" else "") + stringResource(R.string.studio_compress_percent_value, delta),
                    modifier = Modifier.clip(panelShape).background(tint.copy(alpha = .12f)).padding(5.dp),
                    fontSize = 10.sp, color = tint, maxLines = 1, fontWeight = FontWeight.Bold)
            }
            Box(Modifier.width(1.dp).height(33.dp).background(MaterialTheme.colorScheme.outline))
            SummaryCell(stringResource(R.string.studio_compress_section_format), format, Modifier.weight(.9f))
        }
    }
}

@Composable
private fun SummaryCell(title: String, value: String, modifier: Modifier) {
    Column(modifier) {
        Text(title, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, fontWeight = FontWeight.Medium,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(3.dp))
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ResizeHeaderIcon(icon: ImageVector, label: String, enabled: Boolean, click: () -> Unit) {
    IconButton(onClick = click, enabled = enabled, modifier = Modifier.size(44.dp).clip(panelShape)
        .background(MaterialTheme.colorScheme.surfaceContainerLow).border(1.dp, MaterialTheme.colorScheme.outline, panelShape)) {
        Icon(icon, label, Modifier.size(21.dp))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockIcon(icon: ImageVector, label: String, enabled: Boolean, click: () -> Unit) {
    Column(Modifier.width(43.dp).height(54.dp).combinedClickable(enabled = enabled, role = Role.Button, onClick = click),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        val color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else .38f)
        Icon(icon, null, Modifier.size(22.dp), color)
        Text(label, fontSize = 10.sp, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
