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

package com.t8rin.imagetoolbox.image_splitting.domain

internal fun calculatePartSizes(
    totalSize: Int,
    percentages: List<Float>,
    count: Int
): List<Int> {
    if (totalSize <= 0) return emptyList()
    val count = count.coerceIn(1, totalSize)
    val invalid = percentages.any { !it.isFinite() || it <= 0f } ||
        (percentages.size < count && percentages.sum() >= 1f) ||
        !percentages.sum().isFinite()
    if (percentages.isEmpty() || invalid) {
        val partSize = totalSize / count
        return List(count) { index ->
            if (index == count - 1) {
                totalSize - (partSize * (count - 1))
            } else {
                partSize
            }
        }
    }

    val normalizedPercentages = if (percentages.size < count) {
        val remainingPercentage = 1f - percentages.sum()
        val remainingParts = count - percentages.size
        val equalPercentage = remainingPercentage / remainingParts
        percentages + List(remainingParts) { equalPercentage }
    } else if (percentages.size > count) {
        percentages.take(count)
    } else {
        percentages
    }

    val totalPercentage = normalizedPercentages.sum()
    val normalized = normalizedPercentages.map { it / totalPercentage }

    var remainingSize = totalSize
    return normalized.mapIndexed { index, percentage ->
        val remainingParts = count - index - 1
        val size = if (remainingParts == 0) {
            remainingSize
        } else {
            (totalSize * percentage).toInt().coerceIn(1, remainingSize - remainingParts)
        }
        remainingSize -= size
        size
    }
}
