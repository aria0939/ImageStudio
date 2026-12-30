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

package com.t8rin.imagetoolbox.feature.image_preview.domain

import org.junit.Assert.*
import org.junit.Test

class PreviewSelectionTest {
    @Test fun recognizesExactPixelShape() {
        assertEquals(PreviewShape.Landscape, PreviewDimensions(768,512).shape)
        assertEquals(PreviewShape.Portrait, PreviewDimensions(512,768).shape)
        assertEquals(PreviewShape.Square, PreviewDimensions(512,512).shape)
        assertEquals(PreviewShape.Unknown, PreviewDimensions(-1,512).shape)
    }
    @Test fun selectsOnlyKnownMatchingOneBasedPositions() {
        val uris=listOf("L","P","S","U","Pending")
        val dimensions=mapOf("L" to PreviewDimensions(768,512),"P" to PreviewDimensions(512,768),"S" to PreviewDimensions(512,512),"U" to null)
        assertEquals(listOf(2), PreviewSelection.matchingPositions(uris,dimensions,PreviewShape.Portrait))
        assertEquals(listOf(3), PreviewSelection.matchingPositions(uris,dimensions,PreviewShape.Square))
        assertEquals(listOf(4), PreviewSelection.matchingPositions(uris,dimensions,PreviewShape.Unknown))
    }
    @Test fun preservesUriIdentityAcrossReorderRemovalAndAdd() {
        assertEquals(listOf(2,3), PreviewSelection.retainPositions(listOf("new","c","a"),setOf("a","c","removed")))
        assertEquals(emptyList<Int>(), PreviewSelection.retainPositions(listOf("new"),setOf("old")))
    }
}
