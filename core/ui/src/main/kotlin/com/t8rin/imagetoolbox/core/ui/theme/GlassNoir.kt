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

package com.t8rin.imagetoolbox.core.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState

object GlassNoir {
    val ScreenPadding = 20.dp
    val CompactPadding = 14.dp
    val Gap = 9.dp
    val Touch = 48.dp
    val TileRadius = 19.dp
    val CardRadius = 22.dp
    val HeroRadius = 24.dp
    val NavigationRadius = 25.dp
    val ActionRadius = 15.dp

    val Action = Brush.verticalGradient(listOf(Color(0xFF106CD3), Color(0xFF075CC8)))

    @Composable
    fun brush(surface: GlassSurface): Brush {
        val palette = currentGlassPalette()
        return when (surface) {
            GlassSurface.Card -> Brush.linearGradient(palette.card)
            GlassSurface.Hero -> Brush.linearGradient(palette.hero)
            GlassSurface.Navigation -> Brush.linearGradient(listOf(palette.nav, palette.nav))
            GlassSurface.Action -> Action
        }
    }

    val pdfAccent: Color
        @Composable get() = currentGlassPalette().pdf

    val panelOutline: Color
        @Composable get() = if (currentGlassPalette() == LightGlass) Color(0xFFCBD9EA)
            else MaterialTheme.colorScheme.outline
}

enum class GlassSurface { Card, Hero, Navigation, Action }

private data class GlassPalette(
    val card: List<Color>,
    val hero: List<Color>,
    val nav: Color,
    val pdf: Color
)

private val DarkGlass = GlassPalette(
    card = listOf(Color(0xFA252C37), Color(0xF8171D26), Color(0xFA151A21)),
    hero = listOf(Color(0xFF1D2938), Color(0xFF152234), Color(0xFF14365E)),
    nav = Color(0xF2181D25),
    pdf = Color(0xFFFF8586)
)

private val LightGlass = GlassPalette(
    card = listOf(Color.White, Color(0xFAF5F7FB), Color(0xFAEAF0F7)),
    hero = listOf(Color.White, Color(0xFFEDF4FF), Color(0xFFC7E0FF)),
    nav = Color(0xF2F4F8FF),
    pdf = Color(0xFFB72F45)
)

// Most native tool workspaces inherit the application's MaterialTheme without
// a GlassNoirTheme wrapper. Follow that actual theme instead of defaulting
// their decorative surfaces to dark while their text inherits light colors.
private val LocalGlassPalette = staticCompositionLocalOf<GlassPalette?> { null }

@Composable
private fun currentGlassPalette(): GlassPalette =
    LocalGlassPalette.current ?: if (MaterialTheme.colorScheme.background.luminance() > .5f) {
        LightGlass
    } else DarkGlass

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF65BAFF),
    onPrimary = Color(0xFF0C0F14),
    primaryContainer = Color(0xFF14365E),
    onPrimaryContainer = Color(0xFFD8EBFF),
    secondary = Color(0xFF65BAFF),
    onSecondary = Color(0xFF0E1219),
    secondaryContainer = Color(0xFF14365E),
    onSecondaryContainer = Color(0xFFD8EBFF),
    tertiary = Color(0xFF65BAFF),
    tertiaryContainer = Color(0xFF14365E),
    onTertiaryContainer = Color(0xFFD8EBFF),
    background = Color(0xFF0C0F14),
    surface = Color(0xFF161E2A),
    surfaceVariant = Color(0xFF202B3B),
    surfaceTint = Color(0xFF65BAFF),
    surfaceContainerLow = Color(0xFF141B26),
    surfaceContainer = Color(0xFF161E2A),
    surfaceContainerHigh = Color(0xFF202B3B),
    surfaceContainerHighest = Color(0xFF263448),
    onBackground = Color(0xFFF4F7FC),
    onSurface = Color(0xFFF4F7FC),
    onSurfaceVariant = Color(0xFFA9B6C8),
    outline = Color(0xFF34465D)
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF075DBD),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC7E0FF),
    onPrimaryContainer = Color(0xFF142033),
    secondary = Color(0xFF075DBD),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC7E0FF),
    onSecondaryContainer = Color(0xFF142033),
    tertiary = Color(0xFF075DBD),
    tertiaryContainer = Color(0xFFC7E0FF),
    onTertiaryContainer = Color(0xFF142033),
    background = Color(0xFFF4F7FC),
    surface = Color.White,
    surfaceVariant = Color(0xFFE8EFF9),
    surfaceTint = Color(0xFF075DBD),
    surfaceContainerLow = Color(0xFFF4F7FC),
    surfaceContainer = Color(0xFFEDF3FB),
    surfaceContainerHigh = Color(0xFFE8EFF9),
    surfaceContainerHighest = Color(0xFFE5EDF8),
    onBackground = Color(0xFF142033),
    onSurface = Color(0xFF142033),
    onSurfaceVariant = Color(0xFF52647A),
    outline = Color(0xFFCBD9EA)
)

@Composable
fun GlassNoirTheme(darkOverride: Boolean? = null, content: @Composable () -> Unit) {
    val settings = LocalSettingsState.current
    val dark = darkOverride ?: settings.isNightMode
    val scheme = when {
        dark && settings.isAmoledMode -> DarkScheme.copy(background = Color.Black)
        dark -> DarkScheme
        else -> LightScheme
    }
    CompositionLocalProvider(LocalGlassPalette provides if (dark) DarkGlass else LightGlass) {
        MaterialTheme(
            colorScheme = scheme,
            typography = MaterialTheme.typography,
        ) {
            CompositionLocalProvider(LocalContentColor provides scheme.onSurface, content = content)
        }
    }
}

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    radius: Dp = GlassNoir.CardRadius,
    surface: GlassSurface = GlassSurface.Card,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = remember(radius) { RoundedCornerShape(radius) }
    val source = if (onClick != null) remember { MutableInteractionSource() } else null
    val outline = GlassNoir.panelOutline
    val edge = remember(outline, surface) {
        val rim = if (surface == GlassSurface.Action) Color.White.copy(alpha = .44f)
            else androidx.compose.ui.graphics.lerp(outline, Color.White, .18f)
        Brush.verticalGradient(listOf(rim, outline.copy(alpha = .68f), outline))
    }
    Box(
        modifier = modifier
            .then(if (source != null) Modifier.glassPress(source, compact = false) else Modifier)
            .clip(shape)
            .background(GlassNoir.brush(surface))
            .border(1.dp, edge, shape)
            .then(
                if (onClick == null || source == null) Modifier
                else Modifier.heightIn(min = GlassNoir.Touch).clickable(
                    interactionSource = source,
                    indication = androidx.compose.foundation.LocalIndication.current,
                    role = Role.Button,
                    onClick = onClick
                )
            ),
        content = {
            CompositionLocalProvider(
                LocalContentColor provides if (surface == GlassSurface.Action) Color.White
                    else MaterialTheme.colorScheme.onSurface
            ) { content() }
        }
    )
}

/** Animate the drawing layer only. Compose springs follow the system motion duration scale. */
@Composable
fun Modifier.glassPress(source: MutableInteractionSource, compact: Boolean = true): Modifier {
    val pressed = source.collectIsPressedAsState()
    val depth = animateFloatAsState(
        targetValue = if (pressed.value) 1f else 0f,
        animationSpec = spring(dampingRatio = if (pressed.value) .92f else .62f, stiffness = 680f),
        label = "Glass press"
    )
    return graphicsLayer {
        scaleX = 1f - depth.value * (if (compact) .035f else .012f)
        scaleY = 1f - depth.value * (if (compact) .065f else .025f)
    }
}
