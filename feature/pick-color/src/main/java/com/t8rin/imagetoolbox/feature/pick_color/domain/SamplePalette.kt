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

package com.t8rin.imagetoolbox.feature.pick_color.domain

import java.util.Locale

internal object SamplePalette {
    const val limit = 12

    fun add(samples: List<Int>, argb: Int): List<Int> =
        if (argb in samples || samples.size >= limit) samples else samples + argb

    fun remove(samples: List<Int>, argb: Int): List<Int> = samples.filterNot { it == argb }

    fun hex(argb: Int): String = if ((argb ushr 24) == 255) {
        String.format(Locale.ROOT, "#%06X", argb and 0xFFFFFF)
    } else String.format(Locale.ROOT, "#%08X", argb)

    fun asText(samples: List<Int>): String = samples.joinToString("\n", transform = ::hex)
}
