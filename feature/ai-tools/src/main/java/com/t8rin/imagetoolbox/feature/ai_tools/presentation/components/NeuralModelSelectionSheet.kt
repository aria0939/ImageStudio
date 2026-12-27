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

package com.t8rin.imagetoolbox.feature.ai_tools.presentation.components

import androidx.compose.ui.unit.sp
import com.t8rin.imagetoolbox.core.ui.theme.GlassProcessingSection
import com.t8rin.imagetoolbox.core.ui.theme.StudioJellyGrid
import com.t8rin.imagetoolbox.core.ui.widget.other.rememberDeviceRam
import com.t8rin.imagetoolbox.core.ui.widget.other.isBelowRecommendedRam
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.remote.DownloadProgress
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.FilterAlt
import com.t8rin.imagetoolbox.core.resources.icons.Neurology
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedBadge
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.other.BoxAnimatedVisibility
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.feature.ai_tools.domain.model.NeuralModel

@Composable
internal fun NeuralModelSelectionSheet(
    visible: Boolean,
    isGenerator: Boolean,
    onDismiss: (Boolean) -> Unit,
    selectedModel: NeuralModel?,
    onSelectModel: (NeuralModel) -> Unit,
    onDownloadModel: (NeuralModel) -> Unit,
    onDeleteModel: (NeuralModel) -> Unit,
    downloadedModels: List<NeuralModel>,
    notDownloadedModels: List<NeuralModel>,
    onImportModel: (Uri) -> Unit,
    downloadProgresses: Map<String, DownloadProgress>,
    occupiedStorageSize: Long,
    onCancelDownload: (NeuralModel) -> Unit
) {
    var typeFilters by rememberSaveable(stateSaver = TypeFiltersSaver) {
        mutableStateOf(emptyList())
    }

    var speedFilters by rememberSaveable(stateSaver = SpeedFiltersSaver) {
        mutableStateOf(emptyList())
    }

    var ramFilters by rememberSaveable {
        mutableStateOf(emptyList<Int>())
    }

    var keywordFilter by rememberSaveable {
        mutableStateOf("")
    }

    var catalogScope by rememberSaveable(isGenerator) { mutableStateOf(0) }
    val totalRam = rememberDeviceRam()

    var showFilterSheet by rememberSaveable {
        mutableStateOf(false)
    }

    EnhancedModalBottomSheet(
        visible = visible,
        onDismiss = onDismiss,
        confirmButton = {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isGenerator) {
                    EnhancedIconButton(
                        onClick = {
                            showFilterSheet = true
                        },
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Box {
                            Icon(
                                imageVector = Icons.Rounded.FilterAlt,
                                contentDescription = stringResource(R.string.studio_a11y_more)
                            )

                            BoxAnimatedVisibility(
                                visible = typeFilters.isNotEmpty() || speedFilters.isNotEmpty() ||
                                        ramFilters.isNotEmpty() || keywordFilter.isNotBlank(),
                                modifier = Modifier
                                    .size(6.dp)
                                    .align(Alignment.TopEnd)
                            ) {
                                EnhancedBadge()
                            }
                        }
                    }

                    NeuralModelFilterSheet(
                        visible = showFilterSheet,
                        onDismiss = { showFilterSheet = it },
                        typeFilters = typeFilters,
                        speedFilters = speedFilters,
                        ramFilters = ramFilters,
                        keywordFilter = keywordFilter,
                        onTypeFiltersChange = { typeFilters = it },
                        onSpeedFiltersChange = { speedFilters = it },
                        onRamFiltersChange = { ramFilters = it },
                        onKeywordFilterChange = { keywordFilter = it }
                    )
                }

                EnhancedButton(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    onClick = { onDismiss(false) }
                ) {
                    Text(stringResource(R.string.close))
                }
            }
        },
        title = {
            TitleItem(
                text = stringResource(id = R.string.models),
                icon = Icons.Outlined.Neurology
            )
        },
        sheetContent = {
            val [filteredDownloadedModels, filteredNotDownloadedModels] = if (isGenerator) {
                remember(downloadedModels, notDownloadedModels) {
                    downloadedModels.filter { it.canGenerate } to
                            notDownloadedModels.filter { it.canGenerate }
                }
            } else filteredModels(
                downloadedModels = downloadedModels,
                notDownloadedModels = notDownloadedModels,
                typeFilters = typeFilters,
                speedFilters = speedFilters,
                ramFilters = ramFilters,
                keywordFilter = keywordFilter
            ).value

            // RAM is the same total-memory estimate as the model's existing warning.
            // Unknown requirements are not presented as verified compatible.
            val readyModels = filteredDownloadedModels
            val availableModels = filteredNotDownloadedModels
            fun fits(model: NeuralModel): Boolean = totalRam > 0 &&
                model.recommendedRamGb?.let { !totalRam.isBelowRecommendedRam(it) } == true
            val shownReady = if (catalogScope == 2) readyModels.filter(::fits) else readyModels
            val shownAvailable = when (catalogScope) {
                1 -> emptyList()
                2 -> availableModels.filter(::fits)
                else -> availableModels
            }

            key(typeFilters, speedFilters, ramFilters, keywordFilter, catalogScope) {
                NeuralModelsColumn(
                    selectedModel = selectedModel,
                    isGenerator = isGenerator,
                    downloadedModels = shownReady,
                    notDownloadedModels = shownAvailable,
                    catalogHeader = {
                        GlassProcessingSection(stringResource(R.string.studio_ai_library_title)) {
                            StudioJellyGrid(
                                labels = listOf(
                                    stringResource(R.string.studio_ai_all),
                                    stringResource(R.string.studio_ai_ready),
                                    stringResource(R.string.studio_ai_ram_fit)
                                ),
                                selectedIndex = catalogScope, columns = 3,
                                onSelect = { catalogScope = it }
                            )
                            Text(
                                stringResource(R.string.studio_ai_library_counts, shownReady.size, shownAvailable.size),
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (catalogScope == 2) Text(
                                stringResource(R.string.studio_ai_ram_tip),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    onSelectModel = onSelectModel,
                    onDownloadModel = onDownloadModel,
                    onDeleteModel = onDeleteModel,
                    onImportModel = onImportModel,
                    downloadProgresses = downloadProgresses,
                    occupiedStorageSize = if (isGenerator) {
                        remember(filteredDownloadedModels) {
                            filteredDownloadedModels.sumOf { it.installedSize ?: 0L }
                        }
                    } else occupiedStorageSize,
                    onCancelDownload = onCancelDownload
                )
            }
        }
    )
}