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

import org.junit.Assert.*
import org.junit.Test

class SamplePaletteTest {
    @Test fun exactOpaqueAndTransparentHex() {
        assertEquals("#DC304C", SamplePalette.hex(0xFFDC304C.toInt()))
        assertEquals("#002AB470", SamplePalette.hex(0x002AB470))
    }
    @Test fun deduplicatesAndLimitsWithoutReplacingSamples() {
        val samples = listOf(1,2)
        assertSame(samples, SamplePalette.add(samples,1))
        assertEquals(listOf(1,2,3), SamplePalette.add(samples,3))
        val full = (0 until SamplePalette.limit).toList()
        assertSame(full, SamplePalette.add(full,999))
    }
    @Test fun removalAndClipboardOrder() {
        val colors = listOf(0xFFDC304C.toInt(),0xFF2AB470.toInt())
        assertEquals("#DC304C\n#2AB470", SamplePalette.asText(colors))
        assertEquals(listOf(colors[1]), SamplePalette.remove(colors, colors[0]))
    }
}
