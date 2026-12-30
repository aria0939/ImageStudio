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

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.t8rin.imagetoolbox.core.resources.R


internal val catalogBlue = Brush.verticalGradient(listOf(Color(0xFF148BFA), Color(0xFF0058D6), Color(0xFF0045C7)))
private val pearl = Brush.verticalGradient(listOf(Color(0xFFF7F9FE), Color(0xFFEDF3FC)))
private val graphite = Brush.verticalGradient(listOf(Color(0xFF232F40), Color(0xFF161F2C)))
private val dayTile = Brush.verticalGradient(listOf(Color(0xFFF1F9FF), Color(0xFFC2E0FE)))
private val nightTile = Brush.verticalGradient(listOf(Color(0xFF29486B), Color(0xFF142F50)))
private val dayHero = Brush.linearGradient(listOf(Color(0xFFF7FAFF), Color(0xFFDFEDFF), Color(0xFFA5CDFF)))
private val nightHero = Brush.linearGradient(listOf(Color(0xFF1D2938), Color(0xFF152234), Color(0xFF14365E)))
private val dayPage = Brush.verticalGradient(listOf(Color(0xFFF2F5FC), Color(0xFFE8EFFB)))

@Composable
internal fun Modifier.catalogPage(): Modifier {
    val base = MaterialTheme.colorScheme.background
    return if (base.luminance() > .5f) background(dayPage) else background(base)
}

internal enum class CatalogSurface { Card, Banner, Tile, Selected }

@Composable
internal fun Modifier.catalogGlass(
    radius: Dp,
    surface: CatalogSurface = CatalogSurface.Card,
    elevation: Dp = 4.dp
): Modifier {
    val light = MaterialTheme.colorScheme.background.luminance() > .5f
    val fill = when (surface) {
        CatalogSurface.Selected -> catalogBlue
        CatalogSurface.Tile -> if (light) dayTile else nightTile
        CatalogSurface.Banner -> if (light) dayHero else nightHero
        CatalogSurface.Card -> if (light) pearl else graphite
    }
    val shape = remember(radius) { RoundedCornerShape(radius) }
    val edge = when {
        surface == CatalogSurface.Selected -> Color.White.copy(alpha = .36f)
        light -> Color.White
        else -> Color.White.copy(alpha = .14f)
    }
    val shade = if (light) Color(0xFF41699F) else Color.Black
    return shadow(elevation, shape, clip = false, ambientColor = shade, spotColor = shade)
        .clip(shape).background(fill).border(1.dp, edge, shape)
}

@Composable
internal fun BoxScope.CatalogWave(banner: Boolean = false) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val light = MaterialTheme.colorScheme.background.luminance() > .5f
    Image(
        painterResource(R.drawable.studio_catalog_card_corner_wave), null,
        Modifier.align(Alignment.BottomEnd)
            .fillMaxWidth(if (banner) .58f else .43f).height(if (banner) 52.dp else 38.dp)
            .graphicsLayer { scaleX = if (rtl) -1f else 1f },
        contentScale = ContentScale.FillBounds,
        alpha = if (light) .86f else .13f
    )
}

@Composable
internal fun CatalogBatchBanner(onOpen: () -> Unit) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scale = LocalDensity.current.fontScale
    BoxWithConstraints(
        Modifier.fillMaxWidth().heightIn(min = 72.dp)
            .catalogGlass(18.dp, CatalogSurface.Banner)
            .clickable(role = Role.Button, onClick = onOpen)
    ) {
        val art = if (maxWidth >= 304.dp && scale <= 1.25f) minOf(maxWidth * .30f, 132.dp) else 0.dp
        CatalogWave(banner = true)
        if (art > 0.dp) {
            Image(
                painterResource(R.drawable.studio_catalog_batch_photo_stack), null,
                Modifier.align(Alignment.BottomEnd).width(art).height(66.dp)
                    .graphicsLayer { scaleX = if (rtl) -1f else 1f },
                contentScale = ContentScale.Fit, alignment = Alignment.BottomCenter
            )
        }
        Row(
            Modifier.fillMaxWidth().align(Alignment.CenterStart)
                .padding(start = 15.dp, end = art + 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(painterResource(R.drawable.studio_catalog_layers), null, Modifier.size(27.dp),
                tint = MaterialTheme.colorScheme.primary)
            Box(Modifier.padding(horizontal = 11.dp).size(1.dp, 28.dp)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = .3f)))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.studio_batch_title), fontSize = 16.sp,
                    lineHeight = 20.sp, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.studio_batch_subtitle), fontSize = 13.sp,
                    lineHeight = 17.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

internal fun catalogGlyph(title: Int): Int? = when (title) {
    R.string.single_edit -> R.drawable.studio_catalog_single_edit
    R.string.resize_and_convert -> R.drawable.studio_catalog_resize_convert
    R.string.format_conversion -> R.drawable.studio_catalog_format_conversion
    R.string.crop -> R.drawable.studio_catalog_crop
    R.string.image_cutting -> R.drawable.studio_catalog_image_cutting
    R.string.by_bytes_resize -> R.drawable.studio_catalog_resize_weight
    R.string.studio_batch_title -> R.drawable.studio_catalog_layers
    R.string.edit -> R.drawable.studio_catalog_edit
    R.string.create -> R.drawable.studio_catalog_create
    R.string.image -> R.drawable.studio_catalog_image
    R.string.tools -> R.drawable.studio_catalog_tools
    R.string.studio_grid -> R.drawable.studio_catalog_grid
    R.string.studio_list -> R.drawable.studio_catalog_list
    else -> null
}
