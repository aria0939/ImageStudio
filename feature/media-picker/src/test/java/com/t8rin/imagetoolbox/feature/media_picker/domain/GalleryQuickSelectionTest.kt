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

package com.t8rin.imagetoolbox.feature.media_picker.domain

import org.junit.Assert.*
import org.junit.Test

class GalleryQuickSelectionTest {
    data class Item(val uri: String, val name: String, val size: Long?)

    @Test fun normalizesOnlyRealExtensions() {
        assertEquals("PNG", GalleryQuickSelection.formatOf("a.PnG"))
        assertEquals("JPG", GalleryQuickSelection.formatOf("a.b.jpg"))
        assertEquals("", GalleryQuickSelection.formatOf("untitled"))
        assertEquals("", GalleryQuickSelection.formatOf("file."))
    }
    @Test fun selectionUsesCurrentResultsAndUniqueUris() {
        val a = Item("a", "a.JPG", 10)
        val b = Item("b", "b.jpg", 20)
        val c = Item("c", "c.png", 30)
        val visible = listOf(a,b,c,a)
        assertEquals(mapOf("JPG" to 2, "PNG" to 1), GalleryQuickSelection.counts(visible, Item::uri, Item::name))
        assertEquals(listOf(a,b), GalleryQuickSelection.matching(visible,"JPG",Item::uri,Item::name))
        assertEquals(emptyList<Item>(), GalleryQuickSelection.matching(visible,"WEBP",Item::uri,Item::name))
    }
    @Test fun sumsKnownBytesAndSeparatesUnknownSizes() {
        val a = Item("a","a.png",10)
        val b = Item("b","b.png",null)
        val c = Item("c","c.jpg",-1)
        assertEquals(GalleryQuickSelection.Summary(3,10,2),
            GalleryQuickSelection.summary(listOf(a,b,c,a),Item::uri,Item::size))
    }
}
