package com.t8rin.imagetoolbox.feature.settings.presentation.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke

/** One continuous backdrop for the catalog header and scrolling glass cards. */
internal fun Modifier.settingsCatalogBackdrop(light: Boolean): Modifier = drawWithCache {
    val width = size.width
    val height = size.height
    val base = Brush.linearGradient(
        if (light) listOf(Color(0xFFE6EEFC), Color(0xFFD3E1F7), Color(0xFFE1EDFC))
        else listOf(Color(0xFF121925), Color(0xFF0C1119), Color(0xFF172235)),
        end = Offset(width, height)
    )
    val upper = Path().apply {
        moveTo(0f, .117f * height)
        cubicTo(.46f * width, .122f * height, .60f * width, .111f * height, .88f * width, -.02f * height)
        lineTo(0f, 0f)
        close()
    }
    val lower = Path().apply {
        moveTo(.20f * width, height)
        cubicTo(.48f * width, .965f * height, .70f * width, .88f * height, width, .94f * height)
        lineTo(width, height)
        close()
    }
    val sheen = Brush.linearGradient(
        listOf(Color.Transparent, Color.White.copy(alpha = if (light) .54f else .055f), Color.Transparent),
        start = Offset(.12f * width, 0f),
        end = Offset(width, .14f * height)
    )
    val reflection = Brush.radialGradient(
        listOf(Color.White.copy(alpha = if (light) .52f else .08f), Color.Transparent),
        center = Offset(.67f * width, .96f * height),
        radius = (.45f * width).coerceAtLeast(1f)
    )
    onDrawBehind {
        drawRect(base)
        drawPath(upper, sheen)
        drawPath(upper, sheen, style = Stroke(1.25f))
        drawPath(lower, reflection)
    }
}
