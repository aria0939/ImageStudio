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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BenchmarkRankingTest {
    private val scores = listOf(BenchmarkScore(500, .99, 40, true),
        BenchmarkScore(300, .96, 60, true), BenchmarkScore(100, 1.0, 1, false),
        BenchmarkScore(600, .995, 50, true))
    @Test fun ranksRealIndicesBySizeSimilarityAndSpeed() {
        assertEquals(1, preferredBenchmarkIndex(scores, BenchmarkPreference.Smallest))
        assertEquals(3, preferredBenchmarkIndex(scores, BenchmarkPreference.Closest))
        assertEquals(0, preferredBenchmarkIndex(scores, BenchmarkPreference.Fastest))
    }
    @Test fun neverRecommendsUnmetOrInvalidTarget() {
        BenchmarkPreference.entries.forEach {
            assertNull(preferredBenchmarkIndex(listOf(scores[2], BenchmarkScore(10, Double.NaN, 1, true)), it))
        }
    }
    @Test fun tiesAreDeterministicAndDoNotReorderNativeResults() {
        val repeated = listOf(scores[0], scores[0])
        BenchmarkPreference.entries.forEach { assertEquals(0, preferredBenchmarkIndex(repeated, it)) }
    }
}
