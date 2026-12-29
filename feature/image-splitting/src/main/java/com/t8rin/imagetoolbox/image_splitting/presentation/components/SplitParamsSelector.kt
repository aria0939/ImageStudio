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

package com.t8rin.imagetoolbox.image_splitting.presentation.components

import androidx.compose.foundation.layout.padding
import com.t8rin.imagetoolbox.core.resources.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.colors.util.roundToTwoDigits
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.CheckCircle
import com.t8rin.imagetoolbox.core.resources.icons.Percent
import com.t8rin.imagetoolbox.core.resources.icons.TableRows
import com.t8rin.imagetoolbox.core.resources.icons.ViewColumn
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.text.RoundedTextField
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.image_splitting.domain.SplitParams
import kotlin.math.roundToInt

@Composable
internal fun SplitGridControls(value: SplitParams, onValueChange: (SplitParams) -> Unit) {
    EnhancedSliderItem(
        value = value.rowsCount,
        title = stringResource(R.string.rows_count),
        sliderModifier = Modifier.padding(12.dp),
        icon = Icons.Rounded.TableRows,
        valueRange = 1f..20f,
        steps = 18,
        internalStateTransformation = { it.roundToInt() },
        onValueChangeFinished = { onValueChange(value.copy(rowsCount = it.roundToInt(), rowPercentages = emptyList())) },
        onValueChange = {},
        shape = ShapeDefaults.top
    )
    EnhancedSliderItem(
        value = value.columnsCount,
        title = stringResource(R.string.columns_count),
        sliderModifier = Modifier.padding(12.dp),
        icon = Icons.Rounded.ViewColumn,
        valueRange = 1f..20f,
        steps = 18,
        internalStateTransformation = { it.roundToInt() },
        onValueChangeFinished = { onValueChange(value.copy(columnsCount = it.roundToInt(), columnPercentages = emptyList())) },
        onValueChange = {},
        shape = ShapeDefaults.bottom
    )
}

@Composable
internal fun SplitProportionsControls(value: SplitParams, onValueChange: (SplitParams) -> Unit) {
    var aspectRatio by rememberSaveable { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val computed = aspectRatio.replace(',', '.').toFloatOrNull()?.takeIf { it.isFinite() && it > 0f }
    RoundedTextField(
        value = aspectRatio,
        onValueChange = { aspectRatio = it },
        hint = { Text("1.0") },
        label = { Text(stringResource(R.string.aspect_ratio)) },
        endIcon = {
            if (computed != null) EnhancedIconButton(onClick = {
                onValueChange(value.withAspectRatio(computed)); aspectRatio = ""; focus.clearFocus()
            }) { Icon(Icons.Outlined.CheckCircle, contentDescription = stringResource(R.string.studio_split_apply)) }
        },
        modifier = Modifier.padding(4.dp)
    )
    if (value.rowsCount > 1) PercentagesField(value.rowsCount, value.rowPercentages, R.string.studio_split_row_ratios) {
        onValueChange(value.copy(rowPercentages = it))
    }
    if (value.columnsCount > 1) PercentagesField(value.columnsCount, value.columnPercentages, R.string.studio_split_col_ratios) {
        onValueChange(value.copy(columnPercentages = it))
    }
}

@Composable
private fun PercentagesField(totalSize: Int, percentageValues: List<Float>, title: Int, onValueChange: (List<Float>) -> Unit) {
    val default = remember(totalSize) { List(totalSize) { (1f / totalSize).roundToTwoDigits() }.joinToString("/") }
    var percentages by remember(totalSize, percentageValues) { mutableStateOf(percentageValues.joinToString("/")) }
    val parsed = if (percentages.isBlank()) emptyList() else percentages.split("/").map { it.trim().replace(',', '.').toFloatOrNull() }
    val valid = parsed.size <= totalSize && parsed.all { it != null && it.isFinite() && it > 0f } &&
        (parsed.isEmpty() || parsed.size == totalSize || parsed.filterNotNull().sum() < 1f)
    TitleItem(text = stringResource(title), icon = Icons.Rounded.Percent, modifier = Modifier.padding(4.dp))
    RoundedTextField(value = percentages, onValueChange = { percentages = it }, hint = { Text(default) }, modifier = Modifier.padding(4.dp),
        endIcon = { if (valid) EnhancedIconButton(onClick = { onValueChange(parsed.filterNotNull()); }) { Icon(Icons.Outlined.CheckCircle, contentDescription = stringResource(R.string.studio_split_apply)) } })
    if (!valid) Text(stringResource(R.string.studio_split_invalid))
}
