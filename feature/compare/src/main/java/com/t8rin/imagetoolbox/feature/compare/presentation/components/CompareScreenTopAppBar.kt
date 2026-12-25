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

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface
import com.t8rin.imagetoolbox.core.ui.widget.StudioWorkspaceHeader
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ArrowBack
import com.t8rin.imagetoolbox.core.resources.icons.Label
import com.t8rin.imagetoolbox.core.resources.icons.RotateLeft
import com.t8rin.imagetoolbox.core.resources.icons.RotateRight
import com.t8rin.imagetoolbox.core.resources.icons.SwapHoriz
import com.t8rin.imagetoolbox.core.resources.utils.animation.animateColorAsState
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ShareButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedTopAppBar
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedTopAppBarType
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.text.marquee

@Composable
fun CompareScreenTopAppBar(
    imageNotPicked: Boolean,
    scrollBehavior: TopAppBarScrollBehavior,
    onNavigationIconClick: () -> Unit,
    onShareButtonClick: () -> Unit,
    onSwapImagesClick: () -> Unit,
    onRotateImagesClick: () -> Unit,
    isShareButtonVisible: Boolean,
    isImagesRotated: Boolean,
    titleWhenBitmapsPicked: String,
    onToggleLabelsEnabled: (Boolean) -> Unit,
    isLabelsEnabled: Boolean,
    isLabelsButtonVisible: Boolean
) {
    StudioWorkspaceHeader(
        title = {
            Text(if (imageNotPicked) stringResource(R.string.compare) else titleWhenBitmapsPicked,
                modifier = Modifier.marquee())
        },
        onBack = onNavigationIconClick,
        actions = {},
        below = {
            if (!imageNotPicked) {
                GlassPanel(Modifier.fillMaxWidth(), radius = 18.dp, surface = GlassSurface.Navigation) {
                    Row(Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically) {
                AnimatedVisibility(visible = isShareButtonVisible) {
                    ShareButton(onShare = onShareButtonClick)
                }
                EnhancedIconButton(
                    onClick = onSwapImagesClick
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = stringResource(R.string.studio_a11y_swap)
                    )
                }
                EnhancedIconButton(
                    onClick = onRotateImagesClick
                ) {
                    AnimatedContent(isImagesRotated) { rotated ->
                        Icon(
                            imageVector = if (rotated) Icons.Rounded.RotateLeft
                            else Icons.Rounded.RotateRight,
                            contentDescription = stringResource(R.string.studio_a11y_rotate)
                        )
                    }
                }
                AnimatedVisibility(visible = isLabelsButtonVisible) {
                    EnhancedIconButton(
                        onClick = {
                            onToggleLabelsEnabled(!isLabelsEnabled)
                        },
                        containerColor = animateColorAsState(
                            if (isLabelsEnabled) MaterialTheme.colorScheme.secondary
                            else Color.Transparent
                        ).value
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Label,
                            contentDescription = stringResource(R.string.studio_a11y_label)
                        )
                    }
                }

                    }
                }
            }
        }
    )
}
