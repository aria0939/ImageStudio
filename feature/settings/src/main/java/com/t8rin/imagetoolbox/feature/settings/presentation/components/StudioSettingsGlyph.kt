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

package com.t8rin.imagetoolbox.feature.settings.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Offset
import com.t8rin.imagetoolbox.core.settings.presentation.model.SettingsGroup

/** Original, resolution-independent duotone artwork for the compact settings catalog.
 * Paths are drawn in a 24 x 24 viewport; no raster assets or icon fonts.
 */
private data class Glyph(val ink: String, val accent: String, val tint: String = "")

private val artwork = mapOf(
    // Sun half and moon half
    28 to Glyph("M12 2 V22 M12 4 A8 8 0 0 0 12 20 M4 12 H1.8 M5.4 5.4 L3.7 3.7 M5.4 18.6 L3.7 20.3",
        "M12 4 A8 8 0 0 1 12 20 Z", "M12 4 A8 8 0 0 1 12 20 Z"),
    // Two control sliders plus switch
    29 to Glyph("M3 5.5 H14 M20 5.5 H21 M3 11 H5 M11 11 H21 M6.5 15.8 H17.5 A3.1 3.1 0 0 1 17.5 22 H6.5 A3.1 3.1 0 0 1 6.5 15.8 Z",
        "M17 2.7 A2.8 2.8 0 1 0 17 8.3 A2.8 2.8 0 1 0 17 2.7 M8 8.2 A2.8 2.8 0 1 0 8 13.8 A2.8 2.8 0 1 0 8 8.2 M17.5 17.3 A1.6 1.6 0 1 0 17.5 20.5 A1.6 1.6 0 1 0 17.5 17.3", "M6.5 15.8 H17.5 A3.1 3.1 0 0 1 17.5 22 H6.5 A3.1 3.1 0 0 1 6.5 15.8 Z"),
    // Aa with small light accent
    30 to Glyph("M1.8 20 L7.8 6 L13.8 20 M4 15 H11.7 M15.5 13.3 Q17 11.6 19.3 12 Q22 12.5 22 15.2 V20 M22 16 H18.2 Q15.5 16 15.5 18 Q15.5 20 18 20 Q20.5 20 22 18",
        "M19.2 2 L20.1 4.7 L22.8 5.6 L20.1 6.5 L19.2 9.2 L18.3 6.5 L15.6 5.6 L18.3 4.7 Z"),
    // Pen nib and crop corner
    31 to Glyph("M2.5 21.5 L5.3 11.5 L14 6.5 L18 10.5 L13 19.2 Z M2.5 21.5 L10 14 M10 14 A1.5 1.5 0 1 0 10 11 A1.5 1.5 0 1 0 10 14 M14 6.5 L17 3.5 L21 7.5 L18 10.5",
        "M13 2 H10 M22 2 H18 M22 2 V6 M22 12 V15", "M2.5 21.5 L5.3 11.5 L14 6.5 L18 10.5 L13 19.2 Z"),
    // Aperture and metadata card
    32 to Glyph("M13 20 A9 9 0 1 1 20 13 M12 2.7 L15.5 8.4 M19.7 7.3 L13.8 8.4 M20 13.2 L16.5 15 M11 20 L8 15 M4.2 16.7 L7.3 11.5 M4.4 7.4 L10.5 7.4 M10.5 7.4 L13.8 8.4 L16.5 13.4 L14 16.2 L8 15 L7.3 11.5 Z M14.5 13.5 H22.5 V22 H14.5 Z",
        "M16.4 16.5 H20.8 M16.4 19 H20.8", "M14.5 13.5 H22.5 V22 H14.5 Z"),
    // Save into folder
    33 to Glyph("M2 7.2 V5 A2 2 0 0 1 4 3 H9 L12 6 H20 A2 2 0 0 1 22 8 V19 A2 2 0 0 1 20 21 H4 A2 2 0 0 1 2 19 Z M2 7.2 H22",
        "M12 10 V17 M8.7 13.7 L12 17 L15.3 13.7", "M2 7.2 H22 V19 A2 2 0 0 1 20 21 H4 A2 2 0 0 1 2 19 Z"),
    // Branching workflow
    25 to Glyph("M5 10 A2.4 2.4 0 1 0 5 14.8 A2.4 2.4 0 1 0 5 10 M7.4 12.4 C11 12.4 10 5 14.6 5 H21 M7.4 12.4 C11 12.4 10 20 14.6 20 H21 M17.7 1.8 L21 5 L17.7 8.2 M17.7 16.8 L21 20 L17.7 23.2",
        "M5 11 A1.4 1.4 0 1 0 5 13.8 A1.4 1.4 0 1 0 5 11", "M5 10 A2.4 2.4 0 1 0 5 14.8 A2.4 2.4 0 1 0 5 10"),
    // Clipboard and pin
    34 to Glyph("M7 4 H4 A2 2 0 0 0 2 6 V20 A2 2 0 0 0 4 22 H12 M15 4 H18 A2 2 0 0 1 20 6 V10 M7 4 V2 H15 V6 H7 Z M6 10 H14 M6 13 H12 M6 16 H10",
        "M18 10 L22 14 L19.9 15.2 L18.1 19 L16 17 L12.2 20.8 M18 10 L16.1 13.1 L12 14.8 L18.1 19", "M18 10 L22 14 L19.9 15.2 L18.1 19 L12 14.8 L16.1 13.1 Z"),
    // Two photographs
    27 to Glyph("M6 4 H20 A2 2 0 0 1 22 6 V16 M2 8 H16 A2 2 0 0 1 18 10 V20 A2 2 0 0 1 16 22 H2 A1 1 0 0 1 1 21 V9 A1 1 0 0 1 2 8 Z M3 19 L7.8 13.8 L11.2 17 L14.5 14.6 L16 17.5",
        "M13.5 10.5 A1.7 1.7 0 1 0 13.5 13.9 A1.7 1.7 0 1 0 13.5 10.5", "M3 19 L7.8 13.8 L11.2 17 L14.5 14.6 L16 17.5 V20 H3 Z"),
    // Precision wrench and pencil
    35 to Glyph("M3 2 L7 6 L10 5 L9 1.8 Q14 3 12 9 L21 18 Q23 20 21 22 Q19 24 17 21 L8 12 Q2 14 2 8 L5 9 L6 6 Z M12 11 L19 4 L22 7 L15 14 M19 4 L21 2 L24 5 L22 7",
        "M10 15 L4 22 L1.7 19.7 L7.5 13.8", "M10 15 L4 22 L1.7 19.7 L7.5 13.8 Z"),
    // Information ring
    19 to Glyph("M18.5 5.5 A9 9 0 1 0 21 12 M12 11 V17 M10.5 11 H12 M10.5 17 H13.5",
        "M12 6.7 V6.9 M20 1.5 L20.7 4 L23.2 4.7 L20.7 5.4 L20 7.9 L19.3 5.4 L16.8 4.7 L19.3 4 Z"),
    // Backup and circular restore
    36 to Glyph("M6 18 H4.5 A4 4 0 0 1 4 10 A6.7 6.7 0 0 1 16.8 8.5 A4.7 4.7 0 0 1 20 18 H17 M12 21 V11 M8.5 14.5 L12 11 L15.5 14.5",
        "M16 3.5 A6 6 0 0 1 22 8 M22 8 L22 4.7 M22 8 L18.7 8 M18.5 21 A6 6 0 0 0 22 18.5", "M6 18 H4.5 A4 4 0 0 1 4 10 A6.7 6.7 0 0 1 16.8 8.5 A4.7 4.7 0 0 1 20 18 H17 L12 11 Z")
)

@Composable
internal fun StudioSettingsGlyph(group: SettingsGroup, modifier: Modifier = Modifier) {
    val glyph = artwork[group.id]
    val palette = MaterialTheme.colorScheme
    if (glyph == null) {
        Icon(group.icon, contentDescription = null, modifier = modifier, tint = palette.primary)
        return
    }
    val dark = palette.background.luminance() < .5f
    val ink = if (dark) Color(0xFFD8E8FF) else Color(0xFF17336C)
    val accent = if (dark) Color(0xFF76DDF1) else Color(0xFF197FBF)
    val paths = remember(glyph) {
        fun path(value: String): Path = PathParser().parsePathString(value).toPath()
        Triple(path(glyph.ink), path(glyph.accent), path(glyph.tint))
    }
    Canvas(modifier = modifier) {
        val factor = minOf(size.width, size.height) / 26f
        withTransform({
            scale(factor, factor, pivot = Offset.Zero)
            translate(1f, 1f)
        }) {
            drawPath(paths.third, accent.copy(alpha = if (dark) .20f else .16f))
            val line = Stroke(width = 1.55f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(paths.first, ink, style = line)
            drawPath(paths.second, accent, style = line)
        }
    }
}
