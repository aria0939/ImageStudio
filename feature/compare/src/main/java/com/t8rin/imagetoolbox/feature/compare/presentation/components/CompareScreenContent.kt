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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import coil3.transform.Transformation
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.AddPhotoAlt
import com.t8rin.imagetoolbox.core.resources.icons.Highlight
import com.t8rin.imagetoolbox.core.resources.icons.Percent
import com.t8rin.imagetoolbox.core.resources.icons.Pix
import com.t8rin.imagetoolbox.core.resources.icons.Tune
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoir
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.StudioJellyGrid
import com.t8rin.imagetoolbox.core.ui.theme.GlassProcessingSection
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface
import com.t8rin.imagetoolbox.core.domain.utils.humanFileSize
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.rememberFileSize
import com.t8rin.imagetoolbox.core.ui.theme.appBackgroundBehind
import com.t8rin.imagetoolbox.core.ui.theme.blend
import com.t8rin.imagetoolbox.core.ui.theme.onPrimaryContainerFixed
import com.t8rin.imagetoolbox.core.ui.theme.primaryContainerFixed
import com.t8rin.imagetoolbox.core.ui.theme.toAmoled
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.ImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalScreenSize
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ColorRowSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.DataSelector
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeImagePickingDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedCircularProgressIndicator
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedFloatingActionButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedModalBottomSheet
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSlider
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedSliderItem
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedVerticalScroll
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageNotPickedWidget
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.drawHorizontalStroke
import com.t8rin.imagetoolbox.core.ui.widget.other.BoxAnimatedVisibility
import com.t8rin.imagetoolbox.core.ui.widget.text.TitleItem
import com.t8rin.imagetoolbox.feature.compare.presentation.components.model.CompareData
import net.engawapg.lib.zoomable.ZoomableDefaults.defaultZoomOnDoubleTap
import net.engawapg.lib.zoomable.rememberZoomState
import net.engawapg.lib.zoomable.zoomable

@Composable
internal fun CompareScreenContent(
    bitmapData: CompareData?,
    compareType: CompareType,
    onCompareTypeSelected: (CompareType) -> Unit,
    isPortrait: Boolean,
    compareProgress: () -> Float,
    onCompareProgressChange: (Float) -> Unit,
    lpipsLabel: String?,
    lpipsSwitch: @Composable () -> Unit,
    pixelByPixelCompareState: PixelByPixelCompareState,
    onPixelByPixelCompareStateChange: (PixelByPixelCompareState) -> Unit,
    imagePicker: ImagePicker,
    isLabelsEnabled: Boolean,
    createPixelByPixelTransformation: () -> Transformation,
    onExport: () -> Unit,
    contentPadding: PaddingValues
) {
    var showOneTimeImagePickingDialog by rememberSaveable { mutableStateOf(false) }
    AnimatedContent(
        targetState = bitmapData == null,
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
    ) { noData ->
        bitmapData.takeIf { !noData }?.let { bitmapPair ->
            val progressState = remember { mutableFloatStateOf(compareProgress()) }
            LaunchedEffect(compareProgress) {
                snapshotFlow { compareProgress() }.collect { value ->
                    if (progressState.floatValue != value) {
                        progressState.floatValue = value
                    }
                }
            }

            val zoomEnabled = compareType != CompareType.SideBySide
            val zoomState = rememberZoomState(key = compareType)
            val zoomModifier = Modifier
                .clipToBounds()
                .zoomable(
                    zoomState = zoomState,
                    onDoubleTap = {
                        if (zoomEnabled) {
                            zoomState.defaultZoomOnDoubleTap(it)
                        }
                    },
                    enableOneFingerZoom = zoomEnabled,
                    zoomEnabled = zoomEnabled
                )

            val tuneButton: @Composable BoxScope.() -> Unit = {
                BoxAnimatedVisibility(
                    visible = compareType == CompareType.PixelByPixel,
                    modifier = Modifier.align(Alignment.BottomEnd),
                    enter = scaleIn() + fadeIn(),
                    exit = scaleOut() + fadeOut()
                ) {
                    var openTuneMenu by rememberSaveable {
                        mutableStateOf(false)
                    }
                    EnhancedIconButton(
                        onClick = {
                            openTuneMenu = true
                        },
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        containerColor = MaterialTheme.colorScheme.primary.copy(0.85f),
                        modifier = Modifier.padding(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = stringResource(R.string.properties)
                        )
                    }

                    EnhancedModalBottomSheet(
                        visible = openTuneMenu,
                        onDismiss = { openTuneMenu = it },
                        title = {
                            TitleItem(
                                icon = Icons.Rounded.Tune,
                                text = stringResource(compareType.title)
                            )
                        },
                        confirmButton = {
                            EnhancedButton(
                                onClick = { openTuneMenu = false }
                            ) {
                                Text(stringResource(R.string.close))
                            }
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .enhancedVerticalScroll(rememberScrollState())
                                .padding(8.dp)
                        ) {
                            if (bitmapPair.first != null && bitmapPair.second != null) {
                                lpipsSwitch()
                                Spacer(Modifier.height(8.dp))
                            }
                            ColorRowSelector(
                                value = pixelByPixelCompareState.highlightColor,
                                onValueChange = {
                                    onPixelByPixelCompareStateChange(
                                        pixelByPixelCompareState.copy(
                                            highlightColor = it
                                        )
                                    )
                                },
                                allowAlpha = false,
                                modifier = Modifier.container(
                                    shape = ShapeDefaults.top
                                ),
                                title = stringResource(R.string.highlight_color),
                                icon = Icons.Rounded.Highlight
                            )
                            Spacer(Modifier.height(4.dp))
                            EnhancedSliderItem(
                                value = progressState.floatValue,
                                title = stringResource(R.string.threshold),
                                icon = Icons.Rounded.Percent,
                                valueRange = 0f..100f,
                                onValueChange = { progressState.floatValue = it },
                                onValueChangeFinished = onCompareProgressChange,
                                shape = ShapeDefaults.center,
                                isAnimated = false
                            )
                            Spacer(Modifier.height(4.dp))
                            DataSelector(
                                value = pixelByPixelCompareState.comparisonType,
                                onValueChange = {
                                    onPixelByPixelCompareStateChange(
                                        pixelByPixelCompareState.copy(
                                            comparisonType = it
                                        )
                                    )
                                },
                                entries = ComparisonType.entries,
                                title = stringResource(R.string.pixel_comparison_type),
                                titleIcon = Icons.Rounded.Pix,
                                spanCount = 1,
                                shape = ShapeDefaults.bottom,
                                itemContentText = {
                                    it.name
                                },
                                containerColor = Color.Unspecified
                            )
                        }
                    }
                }
            }

            val scoreBadge: @Composable BoxScope.() -> Unit = {
                BoxAnimatedVisibility(
                    visible = compareType == CompareType.PixelByPixel,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    enter = scaleIn() + fadeIn(),
                    exit = scaleOut() + fadeOut()
                ) {
                    Row(
                        modifier = Modifier
                            .background(
                                color = MaterialTheme.colorScheme.primaryContainerFixed
                                    .blend(Color.Black),
                                shape = ShapeDefaults.extraSmall
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val scoreLabel = buildString {
                            append(pixelByPixelCompareState.comparisonType)
                            append(" ${stringResource(R.string.score)}")
                            pixelByPixelCompareState.score?.let { append(": $it") }
                            lpipsLabel?.let { append(" · $it") }
                        }
                        AnimatedContent(
                            targetState = scoreLabel,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            modifier = Modifier.weight(1f, false)
                        ) { label ->
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainerFixed
                            )
                        }
                        AnimatedVisibility(pixelByPixelCompareState.score == null) {
                            EnhancedCircularProgressIndicator(
                                trackColor = MaterialTheme.colorScheme.onPrimaryContainerFixed,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            val frameShape = RoundedCornerShape(20.dp)
            if (isPortrait) {
                var section by rememberSaveable { mutableIntStateOf(0) }
                val splitMode = compareType == CompareType.Slide || compareType == CompareType.Transparency
                val exportAvailable = compareType == CompareType.Slide || compareType == CompareType.PixelByPixel
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 10.dp).navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(frameShape)
                            .background(GlassNoir.brush(GlassSurface.Card))
                            .border(1.dp, MaterialTheme.colorScheme.outline, frameShape)
                            .padding(4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(zoomModifier),
                            contentAlignment = Alignment.Center,
                        ) {
                            CompareScreenContentImpl(
                                compareType = compareType,
                                bitmapPair = bitmapPair,
                                compareProgressState = progressState,
                                zoomState = zoomState,
                                onCompareProgressChange = onCompareProgressChange,
                                isPortrait = true,
                                isLabelsEnabled = isLabelsEnabled,
                                pixelByPixelCompareState = pixelByPixelCompareState,
                                createPixelByPixelTransformation = createPixelByPixelTransformation
                            )
                        }

                        tuneButton()
                        scoreBadge()
                    }

                    GlassPanel(Modifier.fillMaxWidth(), radius = 14.dp, surface = GlassSurface.Navigation) {
                        StudioJellyGrid(
                            labels = listOf(
                                stringResource(R.string.studio_compare_modes),
                                stringResource(R.string.studio_compare_adjust),
                                stringResource(R.string.studio_compare_details)
                            ),
                            selectedIndex = section,
                            columns = 3,
                            onSelect = { section = it },
                            modifier = Modifier.padding(4.dp)
                        )
                    }
                    val panelHeight = (LocalScreenSize.current.height * .32f).coerceIn(144.dp, 250.dp)
                    androidx.compose.runtime.key(section) {
                        Column(
                            Modifier.fillMaxWidth().heightIn(max = panelHeight)
                                .enhancedVerticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (section == 0) {
                                GlassProcessingSection(stringResource(R.string.studio_compare_choose_mode)) {
                                    CompareSelectionButtons(
                                        value = compareType,
                                        onValueChange = onCompareTypeSelected,
                                        isPortrait = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            } else if (section == 1) {
                                if (splitMode) {
                                    GlassProcessingSection(
                                        stringResource(if (compareType == CompareType.Slide)
                                            R.string.studio_compare_split else R.string.studio_compare_opacity,
                                            progressState.floatValue.toInt())
                                    ) {
                                        val presets = listOf(25f, 50f, 75f)
                                        StudioJellyGrid(
                                            labels = presets.map { stringResource(R.string.studio_compare_percent, it.toInt()) },
                                            selectedIndex = presets.indexOf(progressState.floatValue),
                                            columns = 3,
                                            onSelect = { index ->
                                                progressState.floatValue = presets[index]
                                                onCompareProgressChange(presets[index])
                                            }
                                        )
                                        EnhancedSlider(
                                            modifier = Modifier.fillMaxWidth(),
                                            value = progressState.floatValue,
                                            onValueChange = { progressState.floatValue = it },
                                            onValueChangeFinished = { onCompareProgressChange(progressState.floatValue) },
                                            valueRange = 0f..100f,
                                            isAnimated = false
                                        )
                                    }
                                } else if (compareType == CompareType.PixelByPixel) {
                                    GlassProcessingSection(stringResource(R.string.studio_compare_threshold_title)) {
                                        EnhancedSlider(
                                            modifier = Modifier.fillMaxWidth(),
                                            value = progressState.floatValue,
                                            onValueChange = { progressState.floatValue = it },
                                            onValueChangeFinished = { onCompareProgressChange(progressState.floatValue) },
                                            valueRange = 0f..100f,
                                            isAnimated = false
                                        )
                                        Text(stringResource(R.string.studio_compare_pixel_tip), style = MaterialTheme.typography.bodySmall)
                                    }
                                } else {
                                    GlassProcessingSection(stringResource(R.string.studio_compare_adjust)) {
                                        Text(stringResource(R.string.studio_compare_gesture_tip), style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            } else {
                                val beforeBytes = rememberFileSize(bitmapPair.first?.uri)
                                val afterBytes = rememberFileSize(bitmapPair.second?.uri)
                                GlassProcessingSection(stringResource(R.string.studio_compare_file_details)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(
                                            Triple(R.string.compare_animation_before, bitmapPair.first, beforeBytes),
                                            Triple(R.string.compare_animation_after, bitmapPair.second, afterBytes)
                                        ).forEach { (label, entry, bytes) ->
                                            GlassPanel(Modifier.weight(1f), radius = 14.dp) {
                                                Column(Modifier.fillMaxWidth().padding(10.dp)) {
                                                    Text(stringResource(label), style = MaterialTheme.typography.labelMedium)
                                                    Text(if (bytes > 0) humanFileSize(bytes) else stringResource(R.string.studio_compress_unavailable),
                                                        style = MaterialTheme.typography.titleMedium)
                                                    entry?.image?.let { bitmap ->
                                                        Text(stringResource(R.string.studio_compare_dimensions, bitmap.width, bitmap.height),
                                                            style = MaterialTheme.typography.bodySmall)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (beforeBytes > 0 && afterBytes > 0) {
                                        val change = afterBytes - beforeBytes
                                        val sign = if (change > 0) "+" else if (change < 0) "−" else ""
                                        Text(stringResource(R.string.studio_compare_file_delta,
                                            sign + humanFileSize(kotlin.math.abs(change))), style = MaterialTheme.typography.titleSmall)
                                        Text(stringResource(R.string.studio_compare_file_tip), style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                    GlassPanel(Modifier.fillMaxWidth().padding(bottom = 4.dp), surface = GlassSurface.Navigation) {
                        Row(Modifier.fillMaxWidth().padding(6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            EnhancedFloatingActionButton(
                                onClick = imagePicker::pickImage,
                                onLongClick = { showOneTimeImagePickingDialog = true }
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlt, contentDescription = stringResource(R.string.pick_image_alt))
                            }
                            Button(
                                onClick = onExport, enabled = exportAvailable,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                shape = RoundedCornerShape(28.dp)
                            ) {
                                Text(stringResource(R.string.studio_compare_export))
                            }
                        }
                    }
                }
            } else {
                Row {
                    val direction = LocalLayoutDirection.current
                    Box(
                        modifier = Modifier.weight(0.8f)
                            .padding(14.dp)
                            .clip(frameShape)
                            .background(GlassNoir.brush(GlassSurface.Card))
                            .border(1.dp, MaterialTheme.colorScheme.outline, frameShape)
                            .padding(4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(zoomModifier)
                                .padding(
                                    start = WindowInsets
                                        .displayCutout
                                        .asPaddingValues()
                                        .calculateStartPadding(direction)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            CompareScreenContentImpl(
                                compareType = compareType,
                                bitmapPair = bitmapPair,
                                compareProgressState = progressState,
                                zoomState = zoomState,
                                onCompareProgressChange = onCompareProgressChange,
                                isPortrait = false,
                                isLabelsEnabled = isLabelsEnabled,
                                pixelByPixelCompareState = pixelByPixelCompareState,
                                createPixelByPixelTransformation = createPixelByPixelTransformation
                            )
                        }

                        tuneButton()
                        scoreBadge()
                    }

                    val showButtonsAtTheStart =
                        compareType != CompareType.Tap && compareType != CompareType.SideBySide

                    AnimatedVisibility(
                        visible = showButtonsAtTheStart
                    ) {
                        Row {
                            LocalSettingsState.current.borderWidth.takeIf {
                                it > 0.dp
                            }?.let {
                                VerticalDivider(thickness = it)
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .container(
                                        shape = RectangleShape,
                                        borderColor = Color.Transparent
                                    )
                                    .padding(start = 4.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CompareSelectionButtons(
                                    value = compareType,
                                    onValueChange = onCompareTypeSelected,
                                    isPortrait = false,
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                        }
                    }
                    Column(
                        Modifier
                            .container(
                                shape = RectangleShape,
                                borderColor = if (showButtonsAtTheStart) Color.Transparent
                                else null
                            )
                            .padding(horizontal = 20.dp)
                            .fillMaxHeight()
                            .navigationBarsPadding()
                            .padding(
                                end = WindowInsets.displayCutout
                                    .asPaddingValues()
                                    .calculateEndPadding(direction)
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        AnimatedContent(
                            targetState = !showButtonsAtTheStart
                        ) { showButtons ->
                            if (showButtons) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    CompareSelectionButtons(
                                        value = compareType,
                                        onValueChange = onCompareTypeSelected,
                                        isPortrait = false,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            } else {
                                val modifier = Modifier
                                    .padding(16.dp)
                                    .graphicsLayer {
                                        rotationZ = 270f
                                        transformOrigin = TransformOrigin(0f, 0f)
                                    }
                                    .layout { measurable, constraints ->
                                        val placeable = measurable.measure(
                                            Constraints(
                                                minWidth = constraints.minHeight,
                                                maxWidth = constraints.maxHeight,
                                                minHeight = constraints.minWidth,
                                                maxHeight = constraints.maxHeight,
                                            )
                                        )
                                        layout(placeable.height, placeable.width) {
                                            placeable.place(-placeable.width, 0)
                                        }
                                    }
                                    .width(LocalScreenSize.current.height / 2f)

                                EnhancedSlider(
                                    modifier = modifier,
                                    value = progressState.floatValue,
                                    onValueChange = { progressState.floatValue = it },
                                    onValueChangeFinished = {
                                        onCompareProgressChange(progressState.floatValue)
                                    },
                                    valueRange = 0f..100f,
                                    isAnimated = false
                                )
                            }
                        }

                        EnhancedFloatingActionButton(
                            onClick = imagePicker::pickImage,
                            onLongClick = {
                                showOneTimeImagePickingDialog = true
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlt,
                                contentDescription = stringResource(R.string.pick_image_alt)
                            )
                        }
                    }
                }
            }

        } ?: Box(Modifier.fillMaxSize().navigationBarsPadding().padding(16.dp),
            contentAlignment = Alignment.Center) {
            Column(Modifier.fillMaxWidth().enhancedVerticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ImageNotPickedWidget(
                    onPickImage = imagePicker::pickImage,
                    text = stringResource(R.string.pick_two_images),
                    workspaceEntry = true
                )
                TextButton(onClick = { showOneTimeImagePickingDialog = true }) {
                    Text(stringResource(R.string.studio_editor_sources))
                }
            }
        }
    }
    OneTimeImagePickingDialog(
        onDismiss = { showOneTimeImagePickingDialog = false },
        picker = Picker.Multiple,
        imagePicker = imagePicker,
        visible = showOneTimeImagePickingDialog
    )
}
