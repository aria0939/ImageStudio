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

@file:Suppress("FunctionName")

package com.t8rin.imagetoolbox.feature.recognize.text.domain

import org.junit.Assert.*
import org.junit.Test

class OcrTextSpacingTest {
    @Test fun cleansOnlyHorizontalWhitespaceAndPreservesParagraphs() {
        val raw = "  IMAGE   STUDIO\t2026  \r\n\r\n OCR  TEST 12345 "
        assertEquals("IMAGE STUDIO 2026\n\nOCR TEST 12345", OcrTextSpacing.clean(raw))
        assertEquals("می‌روم، خانه!\n\nمتن", OcrTextSpacing.clean("می‌روم،  خانه!\n\nمتن"))
    }
    @Test fun countsUnicodeCharactersAndBlankLines() {
        val stats = OcrTextSpacing.stats("A 😀\n\nب")
        assertEquals(3, stats.words)
        assertEquals(6, stats.characters)
        assertEquals(3, stats.lines)
        assertEquals(OcrTextSpacing.Stats(0,0,0), OcrTextSpacing.stats(""))
    }
    @Test fun cleanupUndoDoesNotOverwriteManualEdits() {
        val edit = OcrTextSpacing.Edit("a   b", "a b")
        assertEquals("a   b", edit.restoreIfUnchanged("a b"))
        assertNull(edit.restoreIfUnchanged("a b!"))
        assertEquals("a b", OcrTextSpacing.clean("a b"))
    }
}
