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

package com.t8rin.imagetoolbox.feature.image_stacking.domain

import com.t8rin.imagetoolbox.core.domain.image.model.BlendingMode
import com.t8rin.imagetoolbox.core.domain.model.Position

/**
 * One-click opacity presets over the existing SrcOver compositing engine.
 * With normal blending and opaque overlapping pixels, alpha = 1/(i+1)
 * produces an equal weighted stack. Source geometry and order are unchanged.
 */
enum class StackBlendPreset {
    Top, Even, Base;

    fun applyTo(images: List<StackImage>): List<StackImage> = images.mapIndexed { index, image ->
        image.copy(
            alpha = when (this) {
                Top -> 1f
                Even -> 1f / (index + 1)
                Base -> if (index == 0) 1f else 0f
            },
            blendingMode = BlendingMode.SrcOver
        )
    }
}
