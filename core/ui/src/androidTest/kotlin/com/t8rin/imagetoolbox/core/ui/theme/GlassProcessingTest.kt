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

package com.t8rin.imagetoolbox.core.ui.theme

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class GlassProcessingTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun outputTabCannotBeSelectedBeforePreviewExists() {
        val original = mutableStateOf(true)
        val ready = mutableStateOf(false)
        compose.setContent {
            MaterialTheme {
                GlassProcessingTabs(
                    showingOriginal = original.value,
                    outputAvailable = ready.value,
                    onOriginal = { original.value = true },
                    onOutput = { original.value = false }
                )
            }
        }
        compose.onNodeWithText("Original").assertIsSelected()
        compose.onNodeWithText("Output").assertIsNotEnabled()
        compose.runOnIdle { ready.value = true }
        compose.onNodeWithText("Output").performClick().assertIsSelected()
        compose.onNodeWithText("Original").performClick().assertIsSelected()
    }

    @Test
    fun advancedControlsRemainReachableAndCanCollapse() {
        compose.setContent {
            MaterialTheme {
                GlassProcessingAdvancedSection("Advanced") { Text("Native advanced control") }
            }
        }
        compose.onNodeWithText("Native advanced control").assertDoesNotExist()
        compose.onNodeWithText("Show advanced settings").performClick()
        compose.onNodeWithText("Native advanced control").assertIsDisplayed()
        compose.onNodeWithText("Hide advanced settings").performClick()
        compose.onNodeWithText("Native advanced control").assertDoesNotExist()
    }

    @Test
    fun processingActionsBoundExistingScrollableStrip() {
        var saves = 0
        var sources = 0
        compose.setContent {
            MaterialTheme {
                StudioProcessingActions(
                    isNoData = false,
                    primaryButtonText = "Save",
                    onSecondaryButtonClick = {},
                    onPrimaryButtonClick = { saves++ },
                    onPrimaryButtonLongClick = {},
                    onSecondaryButtonLongClick = { sources++ },
                    actions = {
                        Row(Modifier.horizontalScroll(rememberScrollState())) {
                            repeat(12) { Text("Native action $it") }
                        }
                    }
                )
            }
        }
        compose.onNodeWithText("Save").assertIsDisplayed().performClick()
        compose.onNodeWithText("Options").assertIsDisplayed().performClick()
        compose.onNodeWithText("Choose image source").performClick()
        compose.runOnIdle {
            check(saves == 1)
            check(sources == 1)
        }
    }

    @Test
    fun glassPanelsFollowInheritedLightAndDarkMaterialTheme() {
        val dark = mutableStateOf(false)
        var contentColor = Color.Unspecified
        compose.setContent {
            MaterialTheme(colorScheme = if (dark.value) darkColorScheme() else lightColorScheme()) {
                GlassPanel(Modifier.size(160.dp, 100.dp).testTag("theme-panel")) {
                    contentColor = LocalContentColor.current
                }
            }
        }
        fun panelLuminance(): Float {
            val pixels = compose.onNodeWithTag("theme-panel").captureToImage().toPixelMap()
            return pixels[pixels.width / 2, pixels.height / 2].luminance()
        }
        check(panelLuminance() > .65f) { "Light theme rendered a dark glass surface" }
        compose.runOnIdle {
            check(contentColor.luminance() < .20f)
            dark.value = true
        }
        check(panelLuminance() < .20f) { "Dark theme rendered a light glass surface" }
        compose.runOnIdle { check(contentColor.luminance() > .60f) }
    }

}
