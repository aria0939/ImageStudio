/* SPDX-License-Identifier: Apache-2.0 */
package com.t8rin.imagetoolbox.core.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** One continuous spring-driven indicator with independently travelling edges.
 * Used for both section tabs and the format/preset grids; RTL mirrors logical columns. */
@Composable
fun StudioJellyGrid(
    labels: List<String>,
    selectedIndex: Int,
    columns: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    icons: List<ImageVector>? = null,
    enabled: (Int) -> Boolean = { true },
    tileBackground: Boolean = true
) {
    if (labels.isEmpty()) return
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val scale = LocalDensity.current.fontScale
        val requestedColumns = columns.coerceIn(1, labels.size)
        val cols = if (icons != null || scale <= 1.15f) requestedColumns
            else minOf(requestedColumns, (maxWidth / (68 * scale).dp).toInt().coerceAtLeast(1))
        val rows = (labels.size + cols - 1) / cols
        val gap = 4.dp
        // At larger text scales keep the labels readable instead of clipping.
        val tileHeight = if (icons != null && (maxWidth < 380.dp || scale > 1.15f)) (56 * scale.coerceIn(1f, 1.8f)).dp
            else (48 * scale.coerceIn(1f, 2f)).dp
        val stackedIcons = icons != null && (maxWidth < 380.dp || scale > 1.15f)
        val totalHeight = tileHeight * rows + gap * (rows - 1)
        val shape = RoundedCornerShape(10.dp)
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        val selected = selectedIndex.coerceIn(0, labels.lastIndex)
        val logicalCol = selected % cols
        val physicalCol = if (rtl) cols - 1 - logicalCol else logicalCol
        val row = selected / cols
        var previousCol by remember { mutableIntStateOf(physicalCol) }
        var previousRow by remember { mutableIntStateOf(row) }
        val movingRight = remember(physicalCol) { physicalCol >= previousCol }
        val movingDown = remember(row) { row >= previousRow }
        val left by animateFloatAsState(physicalCol.toFloat(), spring(dampingRatio = .66f,
            stiffness = if (movingRight) Spring.StiffnessLow else Spring.StiffnessMedium), label = "jelly left")
        val right by animateFloatAsState(physicalCol + 1f, spring(dampingRatio = .66f,
            stiffness = if (movingRight) Spring.StiffnessMedium else Spring.StiffnessLow), label = "jelly right")
        val top by animateFloatAsState(row.toFloat(), spring(dampingRatio = .78f,
            stiffness = if (movingDown) Spring.StiffnessLow else Spring.StiffnessMedium), label = "jelly top")
        val bottom by animateFloatAsState(row + 1f, spring(dampingRatio = .78f,
            stiffness = if (movingDown) Spring.StiffnessMedium else Spring.StiffnessLow), label = "jelly bottom")
        LaunchedEffect(physicalCol, row) { previousCol = physicalCol; previousRow = row }

        Box(Modifier.fillMaxWidth().height(totalHeight).clipToBounds()) {
            if (tileBackground) Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(gap)) {
                repeat(rows) { r ->
                    Row(Modifier.fillMaxWidth().height(tileHeight), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        repeat(cols) { c ->
                            if (r * cols + c < labels.size) Box(Modifier.weight(1f).fillMaxHeight()
                                .clip(shape).background(MaterialTheme.colorScheme.surfaceContainerLow)
                                .border(1.dp, MaterialTheme.colorScheme.outline, shape))
                            else Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            if (selectedIndex in labels.indices) Canvas(Modifier.matchParentSize().clipToBounds()) {
                if (size.width < 3.dp.toPx() || size.height < 3.dp.toPx()) return@Canvas
                val gapPx = gap.toPx()
                val cellW = (size.width + gapPx) / cols
                val cellH = (size.height + gapPx) / rows
                val pad = 1.dp.toPx()
                val l = (left * cellW + pad).coerceIn(0f, size.width - pad)
                val r = (right * cellW - gapPx - pad).coerceIn(l + pad, size.width)
                val t = (top * cellH + pad).coerceIn(0f, size.height - pad)
                val b = (bottom * cellH - gapPx - pad).coerceIn(t + pad, size.height)
                val corner = CornerRadius(10.dp.toPx())
                drawRoundRect(Color(0xFF25568A), Offset(l,t), Size(r-l,b-t), corner)
                drawRoundRect(Color(0xFF52A7FF), Offset(l,t), Size(r-l,b-t), corner, style = Stroke(1.5.dp.toPx()))
            }
            Column(Modifier.fillMaxSize().selectableGroup(), verticalArrangement = Arrangement.spacedBy(gap)) {
                repeat(rows) { r ->
                    Row(Modifier.fillMaxWidth().height(tileHeight), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        repeat(cols) { c ->
                            val i = r * cols + c
                            if (i >= labels.size) Spacer(Modifier.weight(1f))
                            else {
                                val color = if (selectedIndex == i) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                val tint = color.copy(alpha = if (enabled(i)) 1f else .45f)
                                Box(Modifier.weight(1f).fillMaxHeight().clip(shape)
                                    .selectable(selected = selectedIndex == i, enabled = enabled(i), role = Role.Tab) { onSelect(i) },
                                    contentAlignment = Alignment.Center) {
                                    val icon = icons?.getOrNull(i)
                                    if (icon != null && stackedIcons) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center) {
                                            Icon(icon, null, Modifier.size(19.dp), tint)
                                            Spacer(Modifier.height(2.dp))
                                            Text(labels[i], color = tint, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                                                maxLines = if (scale > 1.15f) 2 else 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    } else Row(verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center) {
                                        icon?.let { Icon(it, null, Modifier.size(17.dp), tint); Spacer(Modifier.width(4.dp)) }
                                        Text(labels[i], color = tint, fontSize = 12.sp,
                                            fontWeight = if (selectedIndex == i) FontWeight.Bold else FontWeight.Medium,
                                            modifier = Modifier.padding(horizontal = 3.dp), maxLines = 2,
                                            overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
