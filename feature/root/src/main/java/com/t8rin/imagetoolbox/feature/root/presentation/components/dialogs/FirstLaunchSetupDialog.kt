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

package com.t8rin.imagetoolbox.feature.root.presentation.components.dialogs

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.utils.Flavor
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Beta
import com.t8rin.imagetoolbox.core.resources.icons.AutoFixHigh
import com.t8rin.imagetoolbox.core.resources.icons.ServiceToolbox
import com.t8rin.imagetoolbox.core.settings.domain.model.NightMode
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoirTheme
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoir
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface
import com.t8rin.imagetoolbox.core.resources.icons.MobileArrowDown
import com.t8rin.imagetoolbox.core.resources.icons.ReleaseAlert
import com.t8rin.imagetoolbox.core.resources.icons.Webhook
import com.t8rin.imagetoolbox.core.settings.presentation.model.isFirstLaunch
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.utils.helper.ContextUtils.isInstalledFromPlayStore
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedAlertDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedVerticalScroll
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceRowSwitch
import com.t8rin.imagetoolbox.core.ui.widget.saver.OneTimeEffect
import com.t8rin.imagetoolbox.core.utils.appContext

@Composable
internal fun FirstLaunchSetupDialog(
    toggleAllowBetas: () -> Unit,
    toggleShowUpdateDialog: () -> Unit,
    adjustPerformance: () -> Unit,
    onApplyNightMode: (NightMode) -> Unit
) {
    val settingsState = LocalSettingsState.current
    var updateOnFirstOpen by rememberSaveable {
        mutableStateOf(false)
    }

    OneTimeEffect {
        updateOnFirstOpen = settingsState.isFirstLaunch(false)
        adjustPerformance()
    }

    var step by rememberSaveable { mutableStateOf(0) }
    var selectedModeOrdinal by rememberSaveable { mutableStateOf<Int?>(null) }
    val darkPreview = when (NightMode.fromOrdinal(selectedModeOrdinal)) {
        NightMode.Light -> false
        NightMode.Dark -> true
        NightMode.System -> isSystemInDarkTheme()
        null -> null
    }

    GlassNoirTheme(darkOverride = darkPreview) {
        EnhancedAlertDialog(
            visible = updateOnFirstOpen,
            onDismissRequest = { updateOnFirstOpen = false },
            title = {
                Text(
                    text = stringResource(when (step) {
                        0 -> R.string.studio_intro_welcome
                        1 -> R.string.studio_intro_workflows
                        else -> R.string.studio_intro_appearance
                    }),
                    fontWeight = FontWeight.Bold,
                    fontSize = 23.sp
                )
            },
            text = {
                val state = rememberScrollState()
                Column(
                    Modifier.fillMaxWidth().enhancedVerticalScroll(state).padding(2.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(stringResource(R.string.studio_intro_step, step + 1),
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    GlassPanel(surface = GlassSurface.Hero) {
                        Column(Modifier.fillMaxWidth().padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(
                                when (step) {
                                    0 -> Icons.Rounded.AutoFixHigh
                                    1 -> Icons.Rounded.ServiceToolbox
                                    else -> Icons.Rounded.MobileArrowDown
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(56.dp)
                            )
                            Text(
                                stringResource(when (step) {
                                    0 -> R.string.studio_intro_welcome_sub
                                    1 -> R.string.studio_intro_workflows_sub
                                    else -> R.string.studio_intro_appearance_sub
                                }), textAlign = TextAlign.Center
                            )
                        }
                    }
                    if (step == 2) {
                        Text(stringResource(R.string.studio_intro_theme), fontWeight = FontWeight.Bold)
                        listOf(NightMode.System to R.string.system, NightMode.Dark to R.string.dark, NightMode.Light to R.string.light)
                            .forEach { (mode, label) ->
                                FilterChip(
                                    selected = selectedModeOrdinal == mode.ordinal,
                                    onClick = { selectedModeOrdinal = mode.ordinal },
                                    label = { Text(stringResource(label)) },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = GlassNoir.Touch)
                                )
                            }
                        if (Flavor.isFoss()) {
                            PreferenceItem(
                                title = stringResource(R.string.attention),
                                subtitle = stringResource(R.string.foss_update_checker_warning),
                                startIcon = Icons.Rounded.Webhook,
                                shape = ShapeDefaults.default,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest
                            )
                        }
                        PreferenceRowSwitch(
                            shape = if (!appContext.isInstalledFromPlayStore()) ShapeDefaults.top else ShapeDefaults.default,
                            modifier = Modifier,
                            title = stringResource(R.string.check_updates),
                            subtitle = stringResource(R.string.check_updates_sub),
                            checked = settingsState.showUpdateDialogOnStartup,
                            onClick = { toggleShowUpdateDialog() },
                            startIcon = Icons.Rounded.ReleaseAlert
                        )
                        if (!appContext.isInstalledFromPlayStore()) {
                            PreferenceRowSwitch(
                                modifier = Modifier,
                                shape = ShapeDefaults.bottom,
                                title = stringResource(R.string.allow_betas),
                                subtitle = stringResource(R.string.allow_betas_sub),
                                checked = settingsState.allowBetas,
                                onClick = { toggleAllowBetas() },
                                startIcon = Icons.Rounded.Beta
                            )
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { updateOnFirstOpen = false }) {
                    Text(stringResource(R.string.skip))
                }
                if (step > 0) TextButton(onClick = { step-- }) {
                    Text(stringResource(R.string.studio_intro_back))
                }
            },
            confirmButton = {
                EnhancedButton(onClick = {
                    if (step < 2) step++
                    else {
                        NightMode.fromOrdinal(selectedModeOrdinal)?.let(onApplyNightMode)
                        updateOnFirstOpen = false
                    }
                }) {
                    Text(stringResource(if (step < 2) R.string.studio_intro_continue else R.string.studio_intro_start))
                }
            }
        )
    }
}
