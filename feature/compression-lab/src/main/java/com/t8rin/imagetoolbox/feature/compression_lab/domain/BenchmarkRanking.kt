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

package com.t8rin.imagetoolbox.feature.compression_lab.domain

internal data class BenchmarkScore(val bytes: Long, val ssim: Double, val millis: Long, val targetSatisfied: Boolean)
internal enum class BenchmarkPreference { Smallest, Closest, Fastest }

/** Only recommend actual successful, finite, target-satisfying measurements. */
internal fun preferredBenchmarkIndex(scores: List<BenchmarkScore>, preference: BenchmarkPreference): Int? {
    val valid = scores.withIndex().filter { (_, score) ->
        score.targetSatisfied && score.bytes > 0 && score.ssim.isFinite() && score.millis >= 0
    }
    val order = when (preference) {
        BenchmarkPreference.Smallest -> compareBy<IndexedValue<BenchmarkScore>> { it.value.bytes }
            .thenByDescending { it.value.ssim }.thenBy { it.value.millis }
        BenchmarkPreference.Closest -> compareByDescending<IndexedValue<BenchmarkScore>> { it.value.ssim }
            .thenBy { it.value.bytes }.thenBy { it.value.millis }
        BenchmarkPreference.Fastest -> compareBy<IndexedValue<BenchmarkScore>> { it.value.millis }
            .thenByDescending { it.value.ssim }.thenBy { it.value.bytes }
    }
    return valid.minWithOrNull(order.thenBy { it.index })?.index
}
