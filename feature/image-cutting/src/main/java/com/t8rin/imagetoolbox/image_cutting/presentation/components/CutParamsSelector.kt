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

package com.t8rin.imagetoolbox.image_cutting.presentation.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import com.t8rin.imagetoolbox.core.resources.Icons
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.t8rin.imagetoolbox.core.ui.theme.StudioJellyGrid
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.utils.roundTo
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.BorderHorizontal
import com.t8rin.imagetoolbox.core.resources.icons.BorderVertical
import com.t8rin.imagetoolbox.core.resources.icons.SelectInverse
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedRangeSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceRowSwitch
import com.t8rin.imagetoolbox.image_cutting.domain.CutParams
import com.t8rin.imagetoolbox.image_cutting.domain.PivotPair

@Composable
internal fun CutParamsSelector(
    value: CutParams,
    onValueChange: (CutParams) -> Unit,
    vertical: Boolean
) {
    val params by rememberUpdatedState(value)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val current = if (vertical) params.vertical else params.horizontal
    val inverse = if (vertical) params.inverseVertical else params.inverseHorizontal
    // A centred band has the same physical bounds in both layout directions.
    val presets = listOf(null, PivotPair(.375f, .625f, rtl), PivotPair(.25f, .75f, rtl), PivotPair(.125f, .875f, rtl))
    val selected = if (current == null || current == PivotPair(0f, 1f)) 0 else presets.indexOf(current)
    fun updateBand(band: PivotPair?) {
        onValueChange(
            if (vertical) params.copy(vertical = band)
            else params.copy(horizontal = band)
        )
    }

    Column {
        Text(
            text = stringResource(R.string.studio_cutter_presets),
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(6.dp))
        StudioJellyGrid(
            labels = listOf(stringResource(R.string.studio_cutter_no_cut)) + listOf(25, 50, 75).map {
                stringResource(R.string.studio_cutter_percent, it)
            },
            selectedIndex = selected,
            columns = 4,
            onSelect = { updateBand(presets[it]) }
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(if (inverse) R.string.studio_cutter_keep_hint else R.string.studio_cutter_remove_hint),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(8.dp))
        EnhancedRangeSliderItem(
            value = current?.let { it.start..it.end } ?: 0f..1f,
            valueRange = 0f..1f,
            icon = if (vertical) Icons.Rounded.BorderVertical else Icons.Rounded.BorderHorizontal,
            title = stringResource(if (vertical) R.string.vertical_pivot_line else R.string.horizontal_pivot_line),
            internalStateTransformation = {
                it.start.roundTo(3)..it.endInclusive.roundTo(3)
            },
            onValueChange = { updateBand(PivotPair(it.start, it.endInclusive, rtl)) },
            additionalContent = {
                PreferenceRowSwitch(
                    title = stringResource(R.string.studio_cutter_keep),
                    subtitle = stringResource(R.string.studio_cutter_keep_hint),
                    startIcon = Icons.Rounded.SelectInverse,
                    checked = inverse,
                    onClick = {
                        onValueChange(if (vertical) params.copy(inverseVertical = it) else params.copy(inverseHorizontal = it))
                    },
                    containerColor = MaterialTheme.colorScheme.surface,
                    shape = ShapeDefaults.small,
                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 4.dp)
                )
            }
        )
    }
}
