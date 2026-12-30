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

package com.t8rin.imagetoolbox.feature.media_picker.presentation.components

import android.text.format.Formatter
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface
import com.t8rin.imagetoolbox.feature.media_picker.domain.GalleryQuickSelection
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.Media

/** Selection is explicit, limited to current native results, and never modifies a file. */
@Composable
internal fun GalleryStudioPanel(
    visibleMedia: List<Media>,
    selection: List<Media>,
    canSelect: Boolean,
    onSelectFormat: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val formats = remember(visibleMedia) {
        GalleryQuickSelection.counts(visibleMedia, Media::uri, Media::label)
    }
    val stats = remember(selection) {
        GalleryQuickSelection.summary(selection, Media::uri, Media::size)
    }
    GlassPanel(modifier.fillMaxWidth(), radius = 20.dp, surface = GlassSurface.Hero) {
        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.studio_gallery_library), style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stringResource(R.string.studio_gallery_visible_files, visibleMedia.size),
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Box {
                    Button(onClick = { expanded = true }, enabled = canSelect && formats.isNotEmpty(),
                        modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.studio_gallery_select_format))
                    }
                    DropdownMenu(expanded = expanded && canSelect, onDismissRequest = { expanded = false }) {
                        formats.forEach { (format, count) ->
                            val name = if (format == GalleryQuickSelection.other) stringResource(R.string.studio_gallery_other_format) else format
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.studio_gallery_format_count, name, count)) },
                                onClick = { expanded = false; onSelectFormat(format) }
                            )
                        }
                    }
                }
            }
            if (selection.isNotEmpty()) {
                val size = Formatter.formatShortFileSize(context, stats.knownBytes)
                val exactSize = stringResource(R.string.studio_gallery_selected_bytes, stats.knownBytes, stats.unknown)
                Text(
                    if (stats.unknown > 0) stringResource(R.string.studio_gallery_selected_partial, stats.count, size, stats.unknown)
                    else stringResource(R.string.studio_gallery_selected_size, stats.count, size),
                    style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.semantics { contentDescription = exactSize }
                )
                Text(stringResource(R.string.studio_gallery_clear_first), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Text(stringResource(R.string.studio_gallery_select_scope), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
