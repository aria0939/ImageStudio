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

package com.t8rin.imagetoolbox.feature.main.presentation


import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.arkivanov.decompose.extensions.compose.subscribeAsState
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalWindowSizeClass
import com.t8rin.imagetoolbox.feature.main.presentation.components.MainContentImpl
import com.t8rin.imagetoolbox.feature.main.presentation.screenLogic.MainComponent
import com.t8rin.snowfall.snowfall
import com.t8rin.snowfall.types.FlakeType
import kotlinx.coroutines.delay

@Composable
fun MainContent(component: MainComponent) {
    val isUpdateAvailable by component.isUpdateAvailable.subscribeAsState()
    val isGrid = LocalWindowSizeClass.current.widthSizeClass != WindowWidthSizeClass.Compact
    val lastUsedTools by component.lastUsedTools.collectAsStateWithLifecycle()
    val studioLibraryStats by component.studioLibraryStats.collectAsStateWithLifecycle()
    var showFeaturesFall by rememberSaveable { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().clipToBounds()) {
        MainContentImpl(
            layoutDirection = LocalLayoutDirection.current,
            isGrid = isGrid,
            settingsComponent = component.settingsComponent,
            onShowFeaturesFall = { showFeaturesFall = true },
            onGetClipList = component::parseClipList,
            onTryGetUpdate = { component.tryGetUpdate(isNewRequest = true) },
            isUpdateAvailable = isUpdateAvailable,
            onNavigate = component.onNavigate,
            onToggleFavorite = component::toggleFavoriteScreen,
            onReorderScreens = component::reorderScreens,
            lastUsedTools = lastUsedTools,
            studioLibraryStats = studioLibraryStats
        )

        AnimatedVisibility(
            visible = showFeaturesFall,
            modifier = Modifier
                .fillMaxSize(),
            enter = fadeIn(tween(1000)) + slideInVertically(tween(1000)) { -it / 4 },
            exit = fadeOut(tween(1000)) + slideOutVertically(tween(1000)) { it / 4 }
        ) {
            val snowFallList = Screen.entries.mapNotNull { screen ->
                screen.icon?.let { rememberVectorPainter(image = it) }
            }
            val color = MaterialTheme.colorScheme.onSecondaryContainer.copy(0.5f)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .snowfall(
                        type = FlakeType.Custom(snowFallList),
                        color = color
                    )
            )
            LaunchedEffect(showFeaturesFall) {
                if (showFeaturesFall) {
                    delay(5000)
                    showFeaturesFall = false
                }
            }
            DisposableEffect(Unit) {
                onDispose { showFeaturesFall = false }
            }
        }
    }
}