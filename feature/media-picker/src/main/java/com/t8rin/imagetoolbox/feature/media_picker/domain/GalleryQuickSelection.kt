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

import java.util.Locale

internal object GalleryQuickSelection {
    const val other = ""

    fun formatOf(label: String): String =
        label.substringAfterLast('.', missingDelimiterValue = "")
            .takeIf { it.isNotBlank() && it.length <= 12 && it.all(Char::isLetterOrDigit) }
            ?.uppercase(Locale.ROOT) ?: other

    fun <T> counts(items: List<T>, id: (T) -> String, label: (T) -> String): Map<String, Int> =
        items.distinctBy(id).groupingBy { formatOf(label(it)) }.eachCount().toSortedMap()

    fun <T> matching(items: List<T>, format: String, id: (T) -> String, label: (T) -> String): List<T> =
        items.distinctBy(id).filter { formatOf(label(it)) == format }

    data class Summary(val count: Int, val knownBytes: Long, val unknown: Int)

    fun <T> summary(items: List<T>, id: (T) -> String, size: (T) -> Long?): Summary {
        val unique = items.distinctBy(id)
        val sizes = unique.map(size)
        return Summary(unique.size, sizes.filterNotNull().filter { it >= 0L }.sum(), sizes.count { it == null || it < 0L })
    }
}
