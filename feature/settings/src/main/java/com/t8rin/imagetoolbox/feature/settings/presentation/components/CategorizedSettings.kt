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

package com.t8rin.imagetoolbox.feature.settings.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import java.text.NumberFormat
import java.util.Locale
import androidx.core.os.ConfigurationCompat
import androidx.compose.ui.text.style.TextOverflow
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.settings.presentation.model.Setting
import com.t8rin.imagetoolbox.core.settings.presentation.model.SettingsGroup
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoir
import com.t8rin.imagetoolbox.core.ui.utils.provider.ProvideContainerDefaults
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedFlingBehavior
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.feature.settings.presentation.screenLogic.SettingsComponent

@Composable
internal fun CategorizedSettings(
    groups: List<SettingsGroup>,
    selectedGroup: SettingsGroup?,
    onSelectGroup: (SettingsGroup) -> Unit,
    component: SettingsComponent,
    gridState: LazyStaggeredGridState,
    categoryGridState: LazyStaggeredGridState,
    contentPadding: PaddingValues,
    targetSetting: Setting?,
    targetModifier: Modifier,
    highlightedContainerColor: Color,
    drawCatalogBackground: Boolean = true
) {
    val settingsState = LocalSettingsState.current
    val compactOrder = listOf(28, 29, 30, 31, 32, 33, 25, 34, 27, 35, 19, 36)
    val filteredGroups = groups.filter {
        it != SettingsGroup.Shadows || settingsState.borderWidth <= 0.dp
    }
    // Preserve all native categories; only the approved compact catalog's display order changes.
    val visibleGroups = if (filteredGroups.any { it.id == 28 }) {
        filteredGroups.sortedBy { compactOrder.indexOf(it.id).takeIf { index -> index >= 0 } ?: Int.MAX_VALUE }
    } else filteredGroups
    val isLight = MaterialTheme.colorScheme.background.luminance() > .5f
    val catalogBackground = if (isLight) {
        Brush.linearGradient(listOf(Color(0xFFDBE6FB), Color(0xFFE8EFFB), Color(0xFFD2E1F7)))
    } else {
        Brush.linearGradient(listOf(MaterialTheme.colorScheme.background, Color(0xFF131D2B), MaterialTheme.colorScheme.background))
    }
    val layoutDirection = LocalLayoutDirection.current

    BoxWithConstraints(Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = selectedGroup,
            modifier = Modifier.fillMaxSize(),
            transitionSpec = { fadeIn() togetherWith fadeOut() }
        ) { group ->
            val padding = if (group == null) contentPadding else PaddingValues(
                start = (contentPadding.calculateStartPadding(layoutDirection) - 8.dp).coerceAtLeast(0.dp),
                top = contentPadding.calculateTopPadding(),
                end = (contentPadding.calculateEndPadding(layoutDirection) - 8.dp).coerceAtLeast(0.dp),
                bottom = contentPadding.calculateBottomPadding()
            )
            val contentWidth = maxWidth - padding.calculateLeftPadding(layoutDirection) -
                    padding.calculateRightPadding(layoutDirection)
            val oneColumn = contentWidth < 600.dp
            val state = remember(group) {
                if (group == null) gridState else categoryGridState
            }

            LazyVerticalStaggeredGrid(
                state = state,
                modifier = if (group == null && drawCatalogBackground) Modifier.background(catalogBackground) else Modifier,
                contentPadding = padding,
                columns = if (group == null) StaggeredGridCells.Fixed(1)
                          else StaggeredGridCells.Adaptive(300.dp),
                verticalItemSpacing = if (group == null) 6.dp else if (oneColumn) 6.dp else 16.dp,
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                flingBehavior = enhancedFlingBehavior()
            ) {
                if (group == null) {
                    itemsIndexed(
                        items = visibleGroups,
                        key = { _, item -> item.id }
                    ) { _, item ->
                        StudioSettingsCategoryCard(item, onClick = { onSelectGroup(item) })
                    }
                } else {
                    itemsIndexed(
                        items = group.settingsList,
                        key = { _, setting -> setting.hashCode() }
                    ) { index, setting ->
                        ProvideContainerDefaults(
                            shape = ShapeDefaults.byIndex(
                                index = if (oneColumn) index else -1,
                                size = group.settingsList.size
                            )
                        ) {
                            Column(if (setting == targetSetting) targetModifier else Modifier) {
                                SettingItem(
                                    setting = setting,
                                    component = component,
                                    containerColor = if (setting == targetSetting) {
                                        highlightedContainerColor
                                    } else MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioSettingsCategoryCard(group: SettingsGroup, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val light = scheme.background.luminance() > .5f
    val count = group.settingsList.size
    val countLabel = stringResource(R.string.studio_settings_item_count, count)
    val configuration = LocalConfiguration.current
    val displayCount = remember(count, configuration) {
        NumberFormat.getIntegerInstance(ConfigurationCompat.getLocales(configuration)[0] ?: Locale.getDefault()).format(count)
    }
    val rightToLeft = LocalLayoutDirection.current == LayoutDirection.Rtl

    val shape = RoundedCornerShape(16.dp)
    val fill = if (light) Brush.linearGradient(
            listOf(Color(0xFFF2F7FF), Color(0xFFE7EFFC), Color(0xFFE2EDFB))
        )
        else GlassNoir.brush(GlassSurface.Card)
    Box(Modifier.fillMaxWidth().clip(shape).background(fill)
        .border(
            1.dp,
            Brush.verticalGradient(if (light) listOf(Color(0xFAFFFFFF), Color(0x88FFFFFF), Color(0xE2FFFFFF))
                else listOf(scheme.outline, scheme.outline.copy(alpha = .55f))),
            shape
        )
        .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(start = 11.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val tileShape = RoundedCornerShape(13.dp)
            val referenceTile = when (group.id) {
                28 -> R.drawable.catalog_tile_28
                29 -> R.drawable.catalog_tile_29
                30 -> R.drawable.catalog_tile_30
                31 -> R.drawable.catalog_tile_31
                32 -> R.drawable.catalog_tile_32
                33 -> R.drawable.catalog_tile_33
                25 -> R.drawable.catalog_tile_25
                34 -> R.drawable.catalog_tile_34
                27 -> R.drawable.catalog_tile_27
                35 -> R.drawable.catalog_tile_35
                19 -> R.drawable.catalog_tile_19
                36 -> R.drawable.catalog_tile_36
                else -> null
            }
            if (light && referenceTile != null) {
                androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(referenceTile), null,
                    Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)))
            } else Box(
                modifier = Modifier.size(42.dp)
                    .background(GlassNoir.brush(GlassSurface.Hero), tileShape)
                    .border(1.dp, Brush.verticalGradient(listOf(
                        Color.White.copy(alpha = if (light) .88f else .24f),
                        scheme.primary.copy(alpha = if (light) .20f else .40f)
                    )), tileShape),
                contentAlignment = Alignment.Center
            ) {
                StudioSettingsGlyph(group, modifier = Modifier.size(32.dp))
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = stringResource(group.titleId),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, lineHeight = 18.sp, background = Color.Transparent),
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = group.settingsList.take(2).map { stringResource(it.title) }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.sp, background = Color.Transparent),
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier.widthIn(min = 27.dp)
                    .background(scheme.primaryContainer.copy(alpha = if (light) .72f else .78f), RoundedCornerShape(50))
                    .padding(horizontal = 6.dp, vertical = 1.dp)
                    .semantics { contentDescription = countLabel },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = displayCount,
                    style = MaterialTheme.typography.labelLarge.copy(background = Color.Transparent),
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.primary
                )
            }
            Canvas(modifier = Modifier.size(13.dp)) {
                val startX = if (rightToLeft) size.width * .68f else size.width * .32f
                val endX = if (rightToLeft) size.width * .32f else size.width * .68f
                val width = 1.65.dp.toPx()
                drawLine(scheme.onSurfaceVariant, Offset(startX, size.height*.23f), Offset(endX, size.height*.5f), width, StrokeCap.Round)
                drawLine(scheme.onSurfaceVariant, Offset(endX, size.height*.5f), Offset(startX, size.height*.77f), width, StrokeCap.Round)
            }
        }
    }
}
