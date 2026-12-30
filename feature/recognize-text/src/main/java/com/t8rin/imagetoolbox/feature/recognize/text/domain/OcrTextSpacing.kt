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

/** Explicit whitespace cleanup only. Never removes lines, punctuation, or joining characters. */
internal object OcrTextSpacing {
    private val horizontal = Regex("[ \t]+")
    private val wordBoundary = Regex("[\\s\\p{Z}]+")
    private fun normalizeLines(text: String) = text.replace("\r\n", "\n").replace('\r', '\n')

    fun clean(text: String): String = normalizeLines(text).split('\n').joinToString("\n") {
        horizontal.replace(it, " ").trim(' ')
    }

    data class Stats(val words: Int, val characters: Int, val lines: Int)
    fun stats(text: String): Stats = Stats(
        words = text.split(wordBoundary).count { it.isNotEmpty() },
        characters = Character.codePointCount(text, 0, text.length),
        lines = if (text.isEmpty()) 0 else normalizeLines(text).count { it == '\n' } + 1
    )

    data class Edit(val before: String, val after: String) {
        fun restoreIfUnchanged(current: String?): String? = before.takeIf { current == after }
    }
}
