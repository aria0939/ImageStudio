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

package com.t8rin.imagetoolbox.feature.compare.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.t8rin.imagetoolbox.core.ui.theme.StudioJellyGrid
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoir
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedHorizontalScroll
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedVerticalScroll
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges

@Composable
fun CompareSelectionButtons(
    value: CompareType,
    onValueChange: (CompareType) -> Unit,
    isPortrait: Boolean,
    modifier: Modifier = Modifier
) {
    if (isPortrait) {
        val modes = CompareType.entries
        StudioJellyGrid(
            labels = modes.map { stringResource(it.title) },
            selectedIndex = modes.indexOf(value),
            columns = 3,
            onSelect = { onValueChange(modes[it]) },
            modifier = modifier,
            icons = modes.map { it.icon }
        )
        return
    }
    val buttonsContent = @Composable {
        CompareType.entries.forEach { compareType ->
            val selected = compareType == value
            val shape = RoundedCornerShape(GlassNoir.ActionRadius)
            val color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant
            val label = stringResource(compareType.title)
            Row(
                modifier = Modifier.heightIn(min = GlassNoir.Touch)
                    .clip(shape)
                    .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, shape)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onValueChange(compareType) })
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(compareType.icon, contentDescription = if (isPortrait) null else label, tint = color)
                if (isPortrait) {
                    Text(label, color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
    val scrollState = rememberScrollState()
    val internalModifier = modifier.selectableGroup()
        .fadingEdges(scrollableState = scrollState, isVertical = !isPortrait)
        .then(if (isPortrait) Modifier.enhancedHorizontalScroll(scrollState) else Modifier.enhancedVerticalScroll(scrollState))

    if (isPortrait) Row(modifier = internalModifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) { buttonsContent() }
    else Column(modifier = internalModifier, verticalArrangement = Arrangement.spacedBy(6.dp)) { buttonsContent() }
}
