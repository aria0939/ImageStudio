package com.t8rin.imagetoolbox.core.ui.widget

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface

enum class StudioAnimationSection(val label: Int) {
    Frames(R.string.studio_animation_frames),
    Size(R.string.studio_animation_size),
    Timing(R.string.studio_animation_timing),
    Quality(R.string.studio_animation_quality),
    Effects(R.string.studio_animation_effects)
}

/** The engine owns every setting; this workbench only selects a bounded control section. */
@Composable
fun StudioAnimationWorkbench(
    frameCount: Int,
    hasEffects: Boolean,
    frames: @Composable () -> Unit,
    controls: @Composable (StudioAnimationSection) -> Unit
) {
    var section by rememberSaveable { mutableStateOf(StudioAnimationSection.Frames) }
    val sections = remember(hasEffects) {
        StudioAnimationSection.entries.filter { hasEffects || it != StudioAnimationSection.Effects }
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= 600.dp
        // At regular portrait heights preserve a visible source timeline.
        // On very compact or large-text screens give the active tab the whole workspace.
        val pinnedFrames = maxHeight >= 410.dp && LocalDensity.current.fontScale <= 1.35f
        val framePanel: @Composable () -> Unit = {
            GlassPanel(Modifier.fillMaxWidth(), radius = 20.dp, surface = GlassSurface.Card) {
                Column(Modifier.fillMaxWidth().padding(8.dp)) {
                    Text(
                        stringResource(R.string.studio_animation_source_count, frameCount),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                    frames()
                }
            }
        }
        val panel: @Composable (Modifier, Boolean) -> Unit = { modifier, showFramesInPanel ->
            key(section) {
                Column(
                    modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showFramesInPanel && section == StudioAnimationSection.Frames) framePanel()
                    if (section == StudioAnimationSection.Frames) {
                        Text(
                            stringResource(R.string.studio_animation_frames_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    controls(section)
                }
            }
        }
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (wide) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                        framePanel()
                    }
                    panel(Modifier.weight(1f).fillMaxHeight(), false)
                }
            } else {
                if (pinnedFrames) framePanel()
                panel(Modifier.weight(1f), !pinnedFrames)
            }
            GlassPanel(Modifier.fillMaxWidth(), surface = GlassSurface.Navigation, radius = 20.dp) {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup()
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    sections.forEach { tab ->
                        FilterChip(
                            selected = section == tab,
                            onClick = { section = tab },
                            label = { Text(stringResource(tab.label), fontWeight = FontWeight.SemiBold) }
                        )
                    }
                }
            }
        }
    }
}
