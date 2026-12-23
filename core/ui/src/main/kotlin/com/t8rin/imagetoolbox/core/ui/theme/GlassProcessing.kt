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

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.domain.utils.humanFileSize
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture

/** Shared processing cards; native controls and their state stay in each screen. */
@Composable
fun GlassProcessingSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    GlassPanel(modifier = Modifier.fillMaxWidth(), radius = GlassNoir.TileRadius) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(GlassNoir.Gap)
        ) {
            Text(
                text = title,
                fontSize = 17.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() }
            )
            content()
        }
    }
}

@Composable
fun GlassProcessingPreview(content: @Composable () -> Unit) {
    GlassPanel(modifier = Modifier.fillMaxSize(), radius = GlassNoir.CardRadius) {
        Box(Modifier.fillMaxSize().padding(4.dp)) {
            content()
        }
    }
}

@Composable
fun GlassProcessingStatus() {
    Text(
        text = stringResource(R.string.studio_compress_local_only),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)
    )
}


@Composable
fun GlassProcessingTabs(
    showingOriginal: Boolean,
    outputAvailable: Boolean,
    onOriginal: () -> Unit,
    onOutput: () -> Unit
) {
    val shape = RoundedCornerShape(GlassNoir.ActionRadius)
    Row(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(true, false).forEach { original ->
            val selected = if (original) showingOriginal else !showingOriginal
            val enabled = original || outputAvailable
            Box(
                modifier = Modifier.weight(1f)
                    .heightIn(min = GlassNoir.Touch)
                    .clip(shape)
                    .background(
                        if (selected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                    .selectable(
                        selected = selected,
                        enabled = enabled,
                        role = Role.Tab,
                        onClick = if (original) onOriginal else onOutput
                    ).padding(horizontal = 8.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(
                        if (original) R.string.original else R.string.studio_compress_output_tab
                    ),
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.5f),
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun GlassProcessingThumbnails(
    uris: List<Uri>?,
    selectedUri: Uri?,
    onSelect: (Uri) -> Unit
) {
    val images = uris.orEmpty()
    if (images.size < 2) return
    LazyRow(
        modifier = Modifier.fillMaxWidth().selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(images, key = { index, uri -> "$index-$uri" }) { index, uri ->
            val selected = selectedUri == uri
            val shape = RoundedCornerShape(13.dp)
            Picture(
                model = uri,
                modifier = Modifier.size(53.dp).clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        shape = shape
                    )
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(uri) }),
                contentDescription = stringResource(R.string.studio_compress_thumbnail, index + 1, images.size),
                contentScale = ContentScale.Crop,
                size = 144,
                shimmerEnabled = false,
                showTransparencyChecker = false,
                crossfadeEnabled = false
            )
        }
    }
}

/** Only native source bytes and requested output dimensions/format, never fabricated saved bytes. */
@Composable
fun GlassProcessingSummary(
    sourceSize: Long,
    outputFormat: String
) {
    val sourceText = if (sourceSize > 0) humanFileSize(sourceSize)
    else stringResource(R.string.studio_compress_unavailable)
    val fontScale = LocalDensity.current.fontScale
    val originalCard: @Composable (Modifier) -> Unit = { modifier ->
        GlassPanel(modifier, radius = 16.dp) {
            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                Text(stringResource(R.string.studio_compress_original_size), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                Text(sourceText, fontWeight = FontWeight.Bold, fontSize = 19.sp)
            }
        }
    }
    val formatCard: @Composable (Modifier) -> Unit = { modifier ->
        GlassPanel(modifier, radius = 16.dp) {
            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                Text(stringResource(R.string.image_format), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                Text(outputFormat, fontWeight = FontWeight.Bold, fontSize = 19.sp)
            }
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth < 300.dp || fontScale >= 1.5f) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                originalCard(Modifier.fillMaxWidth())
                formatCard(Modifier.fillMaxWidth())
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                originalCard(Modifier.weight(1f))
                formatCard(Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun GlassProcessingAdvancedSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    GlassProcessingSection(title) {
        TextButton(
            onClick = { expanded = !expanded },
            modifier = Modifier.fillMaxWidth().heightIn(min = GlassNoir.Touch)
        ) {
            Text(stringResource(if (expanded) R.string.studio_compress_hide_advanced else R.string.studio_compress_show_advanced))
        }
        if (expanded) content()
    }
}
