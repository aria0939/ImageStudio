/* SPDX-License-Identifier: Apache-2.0 */
package com.t8rin.imagetoolbox.feature.crop.presentation.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.t8rin.imagetoolbox.core.domain.model.DomainAspectRatio
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.feature.crop.R as CropR
import kotlin.math.abs

private val ElectricBlue = Color(0xFF52A7FF)
private val IceBlue = Color(0xFF9CD9FF)
private val DeepBlue = Color(0xFF2342C8)
private val TileShape = RoundedCornerShape(12.dp)
private val QuickRatios = listOf(
    DomainAspectRatio.Free, DomainAspectRatio.Original,
    DomainAspectRatio.Numeric(1f, 1f), DomainAspectRatio.Numeric(4f, 5f),
    DomainAspectRatio.Numeric(16f, 9f), DomainAspectRatio.Custom()
)
private val RatioIcons = listOf(
    CropR.drawable.studio_crop_free, CropR.drawable.studio_crop_original,
    CropR.drawable.studio_crop_square, CropR.drawable.studio_crop_fourfive,
    CropR.drawable.studio_crop_widescreen, CropR.drawable.studio_crop_custom
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CropStudioLayout(
    hasImage: Boolean,
    imageSize: IntSize,
    selectedRatio: DomainAspectRatio,
    ratioEnabled: Boolean,
    advancedCrop: Boolean,
    busy: Boolean,
    changed: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    onBack: () -> Unit,
    onReset: () -> Unit,
    onReplace: () -> Unit,
    onReplaceLong: () -> Unit,
    onSave: () -> Unit,
    onSaveLong: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onApply: () -> Unit,
    onRatio: (DomainAspectRatio) -> Unit,
    onSmartCrop: () -> Unit,
    onAutoLevel: () -> Unit,
    onAdvanced: () -> Unit,
    actions: @Composable () -> Unit,
    emptyContent: @Composable () -> Unit,
    canvas: @Composable (showNativeWheel: Boolean, showGrid: Boolean) -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showGrid by rememberSaveable { mutableStateOf(true) }
    var custom by rememberSaveable { mutableStateOf(false) }
    var gridMenu by remember { mutableStateOf(false) }
    var previousRatio by remember { mutableStateOf<DomainAspectRatio>(DomainAspectRatio.Original) }
    LaunchedEffect(selectedRatio) {
        if (selectedRatio != DomainAspectRatio.Free) previousRatio = selectedRatio
    }
    LaunchedEffect(advancedCrop) { if (!advancedCrop) tab = 0 }

    val preview: @Composable (Modifier) -> Unit = { modifier ->
        GlassPanel(modifier = modifier, radius = 18.dp) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(stringResource(R.string.original), color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Box(Modifier.clip(CircleShape).background(ElectricBlue.copy(alpha = .14f))
                        .border(1.dp, ElectricBlue.copy(alpha = .5f), CircleShape).padding(horizontal = 10.dp, vertical = 4.dp)) {
                        Text(ratioLabel(imageSize), color = MaterialTheme.colorScheme.primary,
                            fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.weight(1f))
                    if (advancedCrop) {
                        Box {
                            Row(
                                Modifier.clip(CircleShape).border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                    .clickable(enabled = !busy, role = Role.Button) { gridMenu = true }
                                    .heightIn(min = 40.dp).padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                CropIcon(CropR.drawable.studio_crop_grid, stringResource(R.string.studio_crop_grid), 16)
                                Text(stringResource(if (showGrid) R.string.studio_crop_grid_on else R.string.studio_crop_grid_off),
                                    fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text("⌄", fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            DropdownMenu(expanded = gridMenu, onDismissRequest = { gridMenu = false }) {
                                DropdownMenuItem(text = { Text(stringResource(R.string.studio_crop_grid_on)) },
                                    onClick = { showGrid = true; gridMenu = false })
                                DropdownMenuItem(text = { Text(stringResource(R.string.studio_crop_grid_off)) },
                                    onClick = { showGrid = false; gridMenu = false })
                            }
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().weight(1f).clipToBounds()) {
                    canvas(tab != 0, showGrid)
                }
            }
        }
    }

    val controls: @Composable () -> Unit = {
        GlassPanel(modifier = Modifier.fillMaxWidth(), radius = 18.dp) {
            Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistTile(Modifier.weight(1f), CropR.drawable.studio_crop_smart,
                        stringResource(R.string.studio_crop_smart), stringResource(R.string.studio_crop_center),
                        !busy && advancedCrop, onSmartCrop)
                    AssistTile(Modifier.weight(1f), CropR.drawable.studio_crop_level,
                        stringResource(R.string.studio_crop_level), stringResource(R.string.studio_crop_horizon),
                        !busy && advancedCrop, onAutoLevel)
                }
                val tabs = listOf(stringResource(R.string.studio_crop_ratio), stringResource(R.string.studio_crop_rotate), stringResource(R.string.studio_crop_flip))
                val tabIcons = listOf(CropR.drawable.studio_crop_crop, CropR.drawable.studio_crop_rotate, CropR.drawable.studio_crop_flip)
                Box(Modifier.fillMaxWidth().height(44.dp).clip(TileShape).background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(1.dp, MaterialTheme.colorScheme.outline, TileShape)) {
                    ElasticSelection(index = tab, count = 3, radius = 11, filled = true)
                    Row(Modifier.fillMaxSize().selectableGroup()) {
                        tabs.forEachIndexed { index, label ->
                            Row(Modifier.weight(1f).fillMaxHeight().selectable(selected = tab == index,
                                enabled = !busy && (index == 0 || advancedCrop), role = Role.Tab) { tab = index },
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                CropIcon(tabIcons[index], null, 20, if (tab == index) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.width(5.dp))
                                Text(label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    color = if (tab == index) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                if (tab == 0) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.studio_crop_aspect), fontWeight = FontWeight.Bold, fontSize = 14.sp,
                            modifier = Modifier.weight(1f))
                        val locked = selectedRatio != DomainAspectRatio.Free
                        Row(
                            Modifier.clip(TileShape).background(ElectricBlue.copy(alpha = if (locked) .14f else .04f))
                                .border(1.dp, MaterialTheme.colorScheme.outline, TileShape)
                                .clickable(enabled = !busy && ratioEnabled, role = Role.Button) {
                                    onRatio(if (locked) DomainAspectRatio.Free else previousRatio)
                                }.heightIn(min = 38.dp).padding(horizontal = 9.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            CropIcon(CropR.drawable.studio_crop_lock, null, 16, MaterialTheme.colorScheme.primary)
                            Text(stringResource(if (locked) R.string.studio_crop_lock else R.string.studio_crop_unlock),
                                fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    RatioStrip(selectedRatio, !busy && ratioEnabled, onRatio, onCustom = { custom = true })
                } else {
                    Text(stringResource(if (tab == 1) R.string.studio_crop_rotate_hint else R.string.studio_crop_flip_hint),
                        modifier = Modifier.padding(vertical = 10.dp), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(if (!ratioEnabled) R.string.studio_crop_advanced_hint else R.string.studio_crop_hint),
                        fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f),
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    TextButton(onClick = onAdvanced, enabled = !busy, contentPadding = PaddingValues(horizontal = 6.dp)) {
                        Text(stringResource(R.string.studio_crop_more), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    val dock: @Composable () -> Unit = {
        GlassPanel(modifier = Modifier.fillMaxWidth(), radius = 18.dp) {
            Row(Modifier.fillMaxWidth().padding(7.dp), horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.clip(TileShape).background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(1.dp, MaterialTheme.colorScheme.outline, TileShape)) {
                    DockIcon(CropR.drawable.studio_crop_undo, stringResource(R.string.studio_crop_undo), !busy && canUndo, onUndo)
                    DockIcon(CropR.drawable.studio_crop_redo, stringResource(R.string.studio_crop_redo), !busy && canRedo, onRedo)
                }
                Column(Modifier.height(56.dp).widthIn(min = 58.dp).clip(TileShape)
                    .border(1.dp, MaterialTheme.colorScheme.outline, TileShape)
                    .combinedClickable(enabled = !busy, role = Role.Button, onClick = onReplace, onLongClick = onReplaceLong)
                    .padding(horizontal = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    CropIcon(CropR.drawable.studio_crop_replace, null, 23)
                    Text(stringResource(R.string.studio_crop_replace), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(Modifier.weight(1f).height(56.dp).clip(CircleShape)
                    .background(Brush.horizontalGradient(listOf(ElectricBlue, DeepBlue)))
                    .border(1.dp, IceBlue.copy(alpha = .8f), CircleShape)
                    .clickable(enabled = !busy, role = Role.Button, onClick = onApply)
                    .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Box(Modifier.size(34.dp).clip(CircleShape).background(Color.White.copy(alpha = .16f)),
                        contentAlignment = Alignment.Center) {
                        CropIcon(CropR.drawable.studio_crop_apply, null, 23, Color.White)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.studio_crop_apply), color = Color.White, fontWeight = FontWeight.Bold,
                        fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                HeaderIcon(CropR.drawable.studio_crop_back, stringResource(R.string.studio_crop_back), true, onBack)
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.crop), fontSize = 25.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    Text(stringResource(R.string.studio_crop_adjust), fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (hasImage) {
                    if (changed) {
                        Text(stringResource(R.string.save),
                            modifier = Modifier.clip(TileShape).background(MaterialTheme.colorScheme.primaryContainer)
                                .combinedClickable(enabled = !busy, role = Role.Button, onClick = onSave, onLongClick = onSaveLong)
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                            fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    HeaderIcon(CropR.drawable.studio_crop_reset, stringResource(R.string.reset_image), !busy && changed, onReset)
                    Box(Modifier.clip(TileShape).border(1.dp, MaterialTheme.colorScheme.outline, TileShape)) { actions() }
                }
            }
            if (!hasImage) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) { emptyContent() }
            } else {
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                    if (maxWidth > 620.dp && maxHeight < 600.dp) {
                        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            preview(Modifier.weight(1f).fillMaxHeight())
                            Column(Modifier.widthIn(max = 370.dp).fillMaxHeight().verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp)) { controls(); dock() }
                        }
                    } else if (maxHeight < 460.dp) {
                        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            preview(Modifier.fillMaxWidth().weight(1f))
                            Column(Modifier.fillMaxWidth().heightIn(max = 220.dp).verticalScroll(rememberScrollState())) { controls() }
                            dock()
                        }
                    } else {
                        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            preview(Modifier.fillMaxWidth().weight(1f))
                            controls(); dock()
                        }
                    }
                }
            }
        }
    }
    if (custom) {
        CustomRatioDialog(selectedRatio, onDismiss = { custom = false }, onConfirm = { ratio -> custom = false; onRatio(ratio) })
    }
}

@Composable
private fun RatioStrip(selected: DomainAspectRatio, enabled: Boolean, onSelect: (DomainAspectRatio) -> Unit, onCustom: () -> Unit) {
    val index = when (selected) {
        DomainAspectRatio.Free -> 0
        DomainAspectRatio.Original -> 1
        is DomainAspectRatio.Custom -> 5
        else -> QuickRatios.indexOfFirst { it is DomainAspectRatio.Numeric && abs(it.value - selected.value) < .0001f }.takeIf { it >= 0 } ?: 5
    }
    val labels = listOf(stringResource(R.string.free), stringResource(R.string.original), "1:1", "4:5", "16:9", stringResource(R.string.custom))
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val width = maxOf(306.dp, maxWidth)
        Box(Modifier.horizontalScroll(rememberScrollState()).width(width).height(64.dp)) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(6) {
                    Box(Modifier.weight(1f).fillMaxHeight().clip(TileShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .border(1.dp, MaterialTheme.colorScheme.outline, TileShape))
                }
            }
            ElasticSelection(index, count = 6, radius = 12, filled = false, gap = 4)
            Row(Modifier.fillMaxSize().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                QuickRatios.forEachIndexed { i, ratio ->
                    val tint = if (index == i) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    Column(Modifier.weight(1f).fillMaxHeight().clip(TileShape)
                        .selectable(selected = i == index, enabled = enabled, role = Role.Tab) {
                            if (i == 5) onCustom() else onSelect(ratio)
                        }, verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        CropIcon(RatioIcons[i], null, 24, tint)
                        Spacer(Modifier.height(7.dp))
                        Text(labels[i], fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = if (index == i) MaterialTheme.colorScheme.onSurface else tint,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/** Two independently animated edges create a single interruptible jelly selection, not two cross-fading tiles. */
@Composable
private fun BoxScope.ElasticSelection(index: Int, count: Int, radius: Int, filled: Boolean, gap: Int = 0) {
    var previous by remember { mutableIntStateOf(index) }
    val movingRight = remember(index) { index >= previous }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val left = (if (rtl) count - 1 - index else index).toFloat()
    val forward = if (rtl) !movingRight else movingRight
    val animatedLeft by animateFloatAsState(left, spring(dampingRatio = .66f,
        stiffness = if (forward) Spring.StiffnessLow else Spring.StiffnessMedium), label = "jelly left")
    val animatedRight by animateFloatAsState(left + 1f, spring(dampingRatio = .66f,
        stiffness = if (forward) Spring.StiffnessMedium else Spring.StiffnessLow), label = "jelly right")
    LaunchedEffect(index) { previous = index }
    val primary = MaterialTheme.colorScheme.primary
    Canvas(Modifier.matchParentSize().clipToBounds()) {
        val gapPx = gap.dp.toPx()
        val segment = (size.width + gapPx) / count
        val x = (animatedLeft * segment + 1.dp.toPx()).coerceIn(0f, size.width - 1f)
        val right = (animatedRight * segment - gapPx - 1.dp.toPx()).coerceIn(x + 1f, size.width)
        val top = 1.dp.toPx()
        val rect = Size(right - x, size.height - 2 * top)
        val corner = CornerRadius(radius.dp.toPx())
        drawRoundRect(if (filled) Color(0xFF215793) else primary.copy(alpha = .17f), Offset(x, top), rect, corner)
        drawRoundRect(ElectricBlue, Offset(x, top), rect, corner, style = Stroke(width = 1.5.dp.toPx()))
    }
}

@Composable
private fun AssistTile(modifier: Modifier, icon: Int, title: String, subtitle: String, enabled: Boolean, onClick: () -> Unit) {
    Row(modifier.heightIn(min = 46.dp).clip(TileShape).background(ElectricBlue.copy(alpha = .095f))
        .border(1.dp, ElectricBlue.copy(alpha = if (enabled) .6f else .22f), TileShape)
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick).padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        CropIcon(icon, null, 23, MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 1f else .4f))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun CropIcon(res: Int, description: String?, dpSize: Int, tint: Color = MaterialTheme.colorScheme.onSurface) {
    Icon(painterResource(res), description, Modifier.size(dpSize.dp), tint)
}
@Composable
private fun HeaderIcon(res: Int, description: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(44.dp).clip(TileShape)
        .background(MaterialTheme.colorScheme.surfaceContainerLow).border(1.dp, MaterialTheme.colorScheme.outline, TileShape)) {
        CropIcon(res, description, 23, MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else .4f))
    }
}
@Composable
private fun DockIcon(res: Int, label: String, enabled: Boolean, click: () -> Unit) {
    Column(Modifier.width(43.dp).height(56.dp).clickable(enabled = enabled, role = Role.Button, onClick = click),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        val color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else .4f)
        CropIcon(res, null, 22, color)
        Text(label, fontSize = 10.sp, color = color, maxLines = 1)
    }
}

private fun ratioLabel(size: IntSize): String {
    if (size.width <= 0 || size.height <= 0) return "—"
    fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
    val d = gcd(size.width, size.height)
    return "${size.width / d}:${size.height / d}"
}

@Composable
private fun CustomRatioDialog(selected: DomainAspectRatio, onDismiss: () -> Unit, onConfirm: (DomainAspectRatio) -> Unit) {
    var width by rememberSaveable { mutableStateOf(if (selected.value > 0) selected.widthProportion.toString().removeSuffix(".0") else "3") }
    var height by rememberSaveable { mutableStateOf(if (selected.value > 0) selected.heightProportion.toString().removeSuffix(".0") else "4") }
    val w = width.toFloatOrNull()?.takeIf { it.isFinite() && it in .01f..10000f }
    val h = height.toFloatOrNull()?.takeIf { it.isFinite() && it in .01f..10000f }
    val valid = w != null && h != null && w / h in .02f..50f
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.studio_crop_custom)) },
        text = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(width, { width = it }, Modifier.weight(1f), singleLine = true,
                    label = { Text(stringResource(R.string.studio_crop_width)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                OutlinedTextField(height, { height = it }, Modifier.weight(1f), singleLine = true,
                    label = { Text(stringResource(R.string.studio_crop_height)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            }
        },
        confirmButton = { TextButton(enabled = valid, onClick = { if (w != null && h != null) onConfirm(DomainAspectRatio.Custom(w, h)) }) { Text(stringResource(R.string.apply)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } })
}
