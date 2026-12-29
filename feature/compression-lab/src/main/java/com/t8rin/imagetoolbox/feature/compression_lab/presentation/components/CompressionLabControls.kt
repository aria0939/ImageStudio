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

package com.t8rin.imagetoolbox.feature.compression_lab.presentation.components

import com.t8rin.imagetoolbox.core.domain.utils.localizedFormatLabel

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.text.font.FontWeight
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.StudioJellyGrid
import com.t8rin.imagetoolbox.feature.compression_lab.domain.BenchmarkScore
import com.t8rin.imagetoolbox.feature.compression_lab.domain.BenchmarkPreference
import com.t8rin.imagetoolbox.feature.compression_lab.domain.preferredBenchmarkIndex
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.utils.humanFileSize
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Labs
import com.t8rin.imagetoolbox.core.resources.icons.Png
import com.t8rin.imagetoolbox.core.resources.icons.RadioButtonChecked
import com.t8rin.imagetoolbox.core.resources.icons.RadioButtonUnchecked
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.DataSelector
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.preferences.DownloadablePreferenceRowSwitch
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.feature.compression_lab.presentation.screenLogic.CompressionLabComponent
import com.t8rin.imagetoolbox.feature.compression_lab.presentation.screenLogic.CompressionLabResult
import com.t8rin.imagetoolbox.feature.compression_lab.presentation.screenLogic.CompressionSearchMode
import java.util.Locale

@Composable
internal fun CompressionLabControls(
    component: CompressionLabComponent
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        GlassPanel(Modifier.fillMaxWidth(), radius = 16.dp) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.studio_lab_setup_heading), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.studio_lab_reference, component.uris.indexOf(component.benchmarkUri).coerceAtLeast(0)+1, component.uris.size), style = MaterialTheme.typography.labelMedium)
                Text(stringResource(R.string.studio_lab_formats_selected, component.selectedFormats.size), style = MaterialTheme.typography.bodySmall)
            }
        }
        val formatOptions = CompressionLabComponent.AvailableFormats.map { format ->
            FormatOption(
                format = format,
                selected = format in component.selectedFormats
            )
        }
        DataSelector(
            value = formatOptions.first { it.selected },
            onValueChange = { component.toggleFormat(it.format) },
            entries = formatOptions,
            title = stringResource(R.string.compression_lab_formats),
            titleIcon = Icons.Outlined.Png,
            itemContentText = { it.format.title.localizedFormatLabel() },
            itemEqualityDelegate = { _, item -> item.selected },
            shape = ShapeDefaults.large,
            modifier = Modifier.fillMaxWidth()
        )

        GlassPanel(Modifier.fillMaxWidth(), radius = 16.dp) {
            Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.compression_lab_search_mode), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 4.dp))
                StudioJellyGrid(
                    labels = CompressionSearchMode.entries.map { it.title() },
                    selectedIndex = component.searchMode.ordinal,
                    columns = 1,
                    onSelect = { component.setSearchMode(CompressionSearchMode.entries[it]) }
                )
            }
        }

        AnimatedContent(
            targetState = component.searchMode
        ) { searchMode ->
            when (searchMode) {
                CompressionSearchMode.Manual -> EnhancedSliderItem(
                    value = component.manualQuality,
                    title = stringResource(R.string.quality),
                    valueRange = 0f..100f,
                    steps = 99,
                    shape = ShapeDefaults.large,
                    onValueChange = { component.setManualQuality(it.toInt()) }
                )

                CompressionSearchMode.TargetQuality -> EnhancedSliderItem(
                    value = component.targetQuality,
                    title = stringResource(R.string.compression_lab_target_quality),
                    valueSuffix = "% SSIM",
                    valueRange = 50f..100f,
                    steps = 49,
                    shape = ShapeDefaults.large,
                    onValueChange = { component.setTargetQuality(it.toInt()) }
                )

                CompressionSearchMode.TargetSize -> EnhancedSliderItem(
                    value = component.targetSizeKb,
                    title = stringResource(R.string.compression_lab_target_size),
                    valueSuffix = " kB",
                    valueRange = 10f..10_000f,
                    shape = ShapeDefaults.large,
                    onValueChange = { component.setTargetSizeKb(it.toInt()) }
                )
            }
        }

        DownloadablePreferenceRowSwitch(
            model = component.lpipsModel,
            title = stringResource(R.string.lpips_distance),
            subtitle = stringResource(R.string.lpips_distance_sub),
            checked = component.measureLpips,
            onClick = component::setMeasureLpips,
            modifier = Modifier.fillMaxWidth(),
            shape = ShapeDefaults.large
        )

        FilledTonalButton(
            onClick = component::runLab,
            enabled = !component.isImageLoading && !component.isSaving,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Rounded.Labs,
                contentDescription = null
            )
            Text(
                text = stringResource(R.string.compression_lab_run),
                modifier = Modifier.padding(start = 8.dp)
            )
        }

    }
}

@Composable
internal fun CompressionLabResults(component: CompressionLabComponent, originalSize: Long) {
    val result = component.selectedResult
    val candidates = component.results.map {
        BenchmarkScore(it.sizeBytes, it.ssim, it.encodingTimeMillis, it.targetSatisfied)
    }
    val locale = LocalLocale.current.platformLocale
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GlassPanel(Modifier.fillMaxWidth(), radius = 16.dp) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.studio_lab_measurements), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.studio_lab_reference, component.uris.indexOf(component.benchmarkUri).coerceAtLeast(0)+1, component.uris.size), style = MaterialTheme.typography.labelMedium)
                if (result != null) {
                    Text(stringResource(R.string.studio_lab_selected, result.format.title.localizedFormatLabel()), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.studio_lab_original), style = MaterialTheme.typography.labelMedium)
                            Text(if (originalSize > 0) humanFileSize(originalSize) else "—", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.studio_lab_encoded), style = MaterialTheme.typography.labelMedium)
                            Text(humanFileSize(result.sizeBytes), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(stringResource(R.string.studio_lab_bytes, result.sizeBytes), style = MaterialTheme.typography.labelSmall)
                    Text(stringResource(R.string.studio_lab_metric, String.format(locale, "%.4f", result.ssim), result.encodingTimeMillis), style = MaterialTheme.typography.bodySmall)
                    if (originalSize > 0) {
                        val change = (result.sizeBytes.toDouble() / originalSize - 1.0) * 100
                        val direction = if (change <= 0) R.string.studio_lab_smaller else R.string.studio_lab_larger
                        Text(stringResource(direction, String.format(locale, "%.1f", kotlin.math.abs(change))), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (!result.targetSatisfied) Text(stringResource(R.string.compression_lab_target_not_reached), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                } else Text(stringResource(R.string.studio_lab_run_first), style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(R.string.studio_lab_scope), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (candidates.isNotEmpty()) {
            GlassPanel(Modifier.fillMaxWidth(), radius = 16.dp) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.studio_lab_pick_heading), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    val preferences = listOf(BenchmarkPreference.Smallest to R.string.studio_lab_smallest, BenchmarkPreference.Closest to R.string.studio_lab_closest, BenchmarkPreference.Fastest to R.string.studio_lab_fastest)
                    preferences.forEach { (preference, label) ->
                        val index = preferredBenchmarkIndex(candidates, preference)
                        OutlinedButton(
                            onClick = { index?.let(component::selectResult) },
                            enabled = index != null && !component.isImageLoading && !component.isSaving,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(label), modifier = Modifier.weight(1f))
                            if (index != null) Text(component.results[index].format.title.localizedFormatLabel(), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    if (candidates.none { it.targetSatisfied }) Text(stringResource(R.string.studio_lab_no_target), style = MaterialTheme.typography.bodySmall)
                }
            }
            Text(stringResource(R.string.studio_lab_all_candidates), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 8.dp))
            component.results.forEachIndexed { index, candidate ->
                ResultCard(result = candidate, selected = index == component.selectedResultIndex, index = index,
                    count = component.results.size, onClick = { if (!component.isSaving && !component.isImageLoading) component.selectResult(index) })
            }
        }
        if (component.failedFormats.isNotEmpty()) {
            Text(
                text = stringResource(
                    R.string.compression_lab_failed_formats,
                    component.failedFormats.joinToString { it.localizedFormatLabel() }
                ),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }
}

@Composable
private fun ResultCard(
    result: CompressionLabResult,
    selected: Boolean,
    index: Int,
    count: Int,
    onClick: () -> Unit
) {
    val locale = LocalLocale.current.platformLocale
    val encoderSetting = result.qualityValue?.let { "Q $it" }
        ?: stringResource(R.string.compression_lab_fixed_settings)
    val details = stringResource(
        R.string.compression_lab_result_details,
        encoderSetting,
        result.encodingTimeMillis,
        String.format(locale, "%.4f", result.ssim),
        result.psnr.toDisplayString(locale)
    )
    val targetWarning = if (result.targetSatisfied) {
        null
    } else {
        stringResource(R.string.compression_lab_target_not_reached)
    }

    PreferenceItem(
        title = "${result.format.title.localizedFormatLabel()} · ${humanFileSize(result.sizeBytes)}",
        subtitle = listOfNotNull(
            details,
            stringResource(R.string.studio_lab_bytes, result.sizeBytes),
            result.lpips?.let { "LPIPS ${String.format(locale, "%.4f", it)}" },
            targetWarning
        ).joinToString("\n"),
        endIcon = if (selected) {
            Icons.Rounded.RadioButtonChecked
        } else {
            Icons.Rounded.RadioButtonUnchecked
        },
        onClick = onClick,
        shape = ShapeDefaults.byIndex(index, count),
        containerColor = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        modifier = Modifier.fillMaxWidth()
    )
}

private data class FormatOption(
    val format: ImageFormat,
    val selected: Boolean
)

@Composable
private fun CompressionSearchMode.title(): String = stringResource(
    when (this) {
        CompressionSearchMode.Manual -> R.string.compression_lab_mode_manual
        CompressionSearchMode.TargetQuality -> R.string.compression_lab_mode_target_quality
        CompressionSearchMode.TargetSize -> R.string.compression_lab_mode_target_size
    }
)

private fun Double.toDisplayString(locale: Locale): String = if (isInfinite()) {
    "∞ dB"
} else {
    String.format(locale, "%.2f dB", this)
}