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

package com.t8rin.imagetoolbox.feature.watermarking.presentation.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.theme.StudioJellyGrid
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Text
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.feature.watermarking.domain.WatermarkParams
import com.t8rin.imagetoolbox.feature.watermarking.domain.WatermarkingType

@Composable
fun WatermarkingTypeSelector(
    value: WatermarkParams,
    onValueChange: (WatermarkParams) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedIndex by remember(value.watermarkingType) {
        derivedStateOf {
            WatermarkingType
                .entries
                .indexOfFirst {
                    value.watermarkingType::class.java.isInstance(it)
                }
        }
    }
    val defaultMark = stringResource(R.string.studio_watermark_default_mark)
    val defaultStamp = stringResource(R.string.studio_watermark_default_stamp)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.watermark_type), style = MaterialTheme.typography.labelLarge)
        StudioJellyGrid(
            labels = WatermarkingType.entries.map { it.translatedName },
            selectedIndex = selectedIndex,
            columns = 4,
            onSelect = { index ->
                if (index != selectedIndex) {
                    val type = when (val entry = WatermarkingType.entries[index]) {
                        is WatermarkingType.Text -> entry.copy(text = defaultMark)
                        is WatermarkingType.Stamp.Text -> entry.copy(text = defaultStamp)
                        else -> entry
                    }
                    onValueChange(value.copy(watermarkingType = type))
                }
            }
        )
    }
}

internal val WatermarkingType.translatedName: String
    @Composable
    get() = when (this) {
        is WatermarkingType.Text -> stringResource(R.string.text)
        is WatermarkingType.Image -> stringResource(R.string.image)
        is WatermarkingType.Stamp.Text -> stringResource(R.string.stamp)
        is WatermarkingType.Stamp.Time -> stringResource(R.string.timestamp)
    }