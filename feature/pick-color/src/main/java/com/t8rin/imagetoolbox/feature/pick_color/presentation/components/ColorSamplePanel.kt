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

package com.t8rin.imagetoolbox.feature.pick_color.presentation.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.t8rin.colors.parser.ColorNameParser
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.StudioJellyGrid
import com.t8rin.imagetoolbox.core.ui.widget.modifier.transparencyChecker
import com.t8rin.imagetoolbox.feature.pick_color.domain.SamplePalette

@Composable
internal fun ColorSamplePanel(
    color: Color,
    hasSample: Boolean,
    samples: List<Int>,
    onAdd: () -> Unit,
    onRemove: (Int) -> Unit,
    onCopy: () -> Unit
) {
    var section by rememberSaveable { mutableIntStateOf(0) }
    val context = LocalContext.current
    GlassPanel(Modifier.fillMaxWidth(), radius = 20.dp) {
        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            StudioJellyGrid(
                labels = listOf(stringResource(R.string.studio_color_sample), stringResource(R.string.studio_color_palette)),
                selectedIndex = section,
                columns = 2,
                onSelect = { section = it }
            )
            if (section == 0) {
                val argb = color.toArgb()
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ColorSwatch(color, Modifier.size(56.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(stringResource(R.string.studio_color_current), style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(if (hasSample) SamplePalette.hex(argb) else stringResource(R.string.studio_color_touch),
                            fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Ltr))
                        if (hasSample) {
                            Text("RGB ${argb ushr 16 and 255} · ${argb ushr 8 and 255} · ${argb and 255}",
                                style = MaterialTheme.typography.labelMedium.copy(textDirection = TextDirection.Ltr))
                            Text(ColorNameParser.parseColorName(color), style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                        }
                    }
                    OutlinedButton(onClick = onCopy, enabled = hasSample) { Text(stringResource(R.string.copy)) }
                }
                Button(onClick = onAdd, enabled = hasSample && argb !in samples && samples.size < SamplePalette.limit,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.studio_color_add))
                }
            } else {
                Text(stringResource(R.string.studio_color_count, samples.size, SamplePalette.limit),
                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                if (samples.isEmpty()) {
                    Text(stringResource(R.string.studio_color_empty), style = MaterialTheme.typography.bodySmall)
                } else {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        samples.forEach { argb ->
                            val hex = SamplePalette.hex(argb)
                            val removeLabel = stringResource(R.string.studio_color_remove, hex)
                            Column(Modifier.width(108.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                ColorSwatch(Color(argb), Modifier.fillMaxWidth().height(40.dp))
                                Text(hex, style = MaterialTheme.typography.labelMedium.copy(textDirection = TextDirection.Ltr))
                                TextButton(onClick = { onRemove(argb) }, modifier = Modifier.semantics { contentDescription = removeLabel }) {
                                    Text(stringResource(R.string.studio_color_remove_short))
                                }
                            }
                        }
                    }
                }
                val copied = stringResource(R.string.studio_color_copied)
                Button(onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("ImageStudio palette", SamplePalette.asText(samples)))
                    Toast.makeText(context, copied, Toast.LENGTH_SHORT).show()
                }, enabled = samples.isNotEmpty(), modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.studio_color_copy_palette))
                }
            }
        }
    }
}

@Composable
private fun ColorSwatch(color: Color, modifier: Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Box(modifier.clip(shape).transparencyChecker().background(color)
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape))
}
