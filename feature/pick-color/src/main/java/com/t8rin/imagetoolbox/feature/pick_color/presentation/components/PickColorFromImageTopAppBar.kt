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

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.t8rin.colors.parser.ColorNameParser
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface
import com.t8rin.imagetoolbox.core.ui.utils.helper.toHex
import com.t8rin.imagetoolbox.core.ui.widget.StudioWorkspaceHeader

@Composable
internal fun PickColorFromImageTopAppBar(
    bitmap: Bitmap?,
    scrollBehavior: TopAppBarScrollBehavior,
    onGoBack: () -> Unit,
    isPortrait: Boolean,
    magnifierButton: @Composable () -> Unit,
    color: Color,
    onCopyColorRequest: () -> Unit,
) {
    val colorName = remember(color) { ColorNameParser.parseColorName(color) }
    StudioWorkspaceHeader(
        title = { Text(stringResource(R.string.studio_color_title)) },
        onBack = onGoBack,
        actions = { if (bitmap != null && isPortrait) magnifierButton() },
        below = if (bitmap != null && !isPortrait) {
            {
                GlassPanel(Modifier.fillMaxWidth(), radius = 18.dp, surface = GlassSurface.Hero) {
                    Row(
                        Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val shape = RoundedCornerShape(12.dp)
                        Box(Modifier.size(54.dp).clip(shape).background(color)
                            .border(1.dp, MaterialTheme.colorScheme.outline, shape))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stringResource(R.string.studio_sampled_color), style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(color.toHex(), style = MaterialTheme.typography.titleLarge.copy(textDirection = TextDirection.Ltr),
                                fontWeight = FontWeight.Bold)
                            Text(colorName, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(onClick = onCopyColorRequest, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.copy))
                        }
                    }
                }
            }
        } else null
    )
}
