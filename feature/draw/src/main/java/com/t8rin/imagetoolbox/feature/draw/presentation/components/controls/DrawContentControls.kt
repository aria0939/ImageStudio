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

package com.t8rin.imagetoolbox.feature.draw.presentation.components.controls

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import com.t8rin.imagetoolbox.core.ui.theme.GlassProcessingSection
import com.t8rin.imagetoolbox.core.ui.theme.StudioJellyGrid
import com.t8rin.imagetoolbox.core.domain.model.GradientGeometry
import com.t8rin.imagetoolbox.core.domain.model.GradientPalette
import com.t8rin.imagetoolbox.core.domain.model.Pt
import com.t8rin.imagetoolbox.core.domain.model.pt
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.BackgroundColor
import com.t8rin.imagetoolbox.core.ui.widget.controls.SaveExifWidget
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.AlphaSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.BackgroundColorSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.HelperGridParamsSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ImageFormatSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.MagnifierEnabledSelector
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.saver.ColorSaver
import com.t8rin.imagetoolbox.feature.draw.domain.DrawBehavior
import com.t8rin.imagetoolbox.feature.draw.domain.DrawLineStyle
import com.t8rin.imagetoolbox.feature.draw.domain.DrawMode
import com.t8rin.imagetoolbox.feature.draw.domain.DrawPathMode
import com.t8rin.imagetoolbox.feature.draw.presentation.components.BrushSoftnessSelector
import com.t8rin.imagetoolbox.feature.draw.presentation.components.DrawColorSelector
import com.t8rin.imagetoolbox.feature.draw.presentation.components.DrawLineAngleSelector
import com.t8rin.imagetoolbox.feature.draw.presentation.components.DrawLineStyleSelector
import com.t8rin.imagetoolbox.feature.draw.presentation.components.DrawModeSelector
import com.t8rin.imagetoolbox.feature.draw.presentation.components.DrawPathModeSelector
import com.t8rin.imagetoolbox.feature.draw.presentation.components.LineWidthSelector
import com.t8rin.imagetoolbox.feature.draw.presentation.components.OpenColorPickerCard
import com.t8rin.imagetoolbox.feature.draw.presentation.components.canShowLineAngle
import com.t8rin.imagetoolbox.feature.draw.presentation.screenLogic.DrawComponent
import com.t8rin.imagetoolbox.feature.pick_color.presentation.components.PickColorFromImageSheet

@Composable
internal fun DrawContentControls(
    component: DrawComponent,
    onDetectFaces: (Boolean) -> Unit,
    isFaceDetectionEnabled: Boolean,
    section: Int,
    drawColor: Color,
    onDrawColorChange: (Color) -> Unit,
    gradientPalette: GradientPalette,
    onGradientPaletteChange: (GradientPalette) -> Unit,
    gradientGeometry: GradientGeometry,
    onGradientGeometryChange: (GradientGeometry) -> Unit,
    gradientLength: Float,
    onGradientLengthChange: (Float) -> Unit,
    isGradientMirrored: Boolean,
    onGradientMirroredChange: (Boolean) -> Unit,
    isGradientAvailable: Boolean,
    isGradientEnabled: Boolean,
    onGradientEnabledChange: (Boolean) -> Unit,
    strokeWidth: Pt,
    onStrokeWidthChange: (Pt) -> Unit,
    brushSoftness: Pt,
    onBrushSoftnessChange: (Pt) -> Unit,
    alpha: Float,
    onAlphaChange: (Float) -> Unit,
    showLineAngle: Boolean,
    onShowLineAngleChange: (Boolean) -> Unit
) {
    var showPickColorSheet by rememberSaveable { mutableStateOf(false) }


    val drawMode = component.drawMode
    val drawPathMode = component.drawPathMode
    val drawLineStyle = component.drawLineStyle

    when (section) {
        0 -> GlassProcessingSection(title = stringResource(R.string.studio_draw_brush_title)) {
            if (drawMode is DrawMode.Pen && drawPathMode.canChangeStrokeWidth) {
                val sizes = listOf(4f, 20f, 60f)
                val softness = listOf(0f, 0f, 15f)
                val opacity = listOf(1f, 1f, .65f)
                Text(stringResource(R.string.studio_draw_presets), color = MaterialTheme.colorScheme.onSurface)
                StudioJellyGrid(
                    labels = listOf(
                        stringResource(R.string.studio_draw_precision),
                        stringResource(R.string.studio_draw_bold),
                        stringResource(R.string.studio_draw_soft)
                    ),
                    selectedIndex = sizes.indices.firstOrNull {
                        strokeWidth.value == sizes[it] && brushSoftness.value == softness[it] && alpha == opacity[it]
                    } ?: -1,
                    columns = 3,
                    onSelect = {
                        onStrokeWidthChange(sizes[it].pt)
                        onBrushSoftnessChange(softness[it].pt)
                        onAlphaChange(opacity[it])
                    }
                )
            }
        DrawModeSelector(
            modifier = Modifier.fillMaxWidth(),
            value = drawMode,
            strokeWidth = strokeWidth,
            onValueChange = component::updateDrawMode,
            canDetectFaces = component.imageBitmap != null,
            isDetectingFaces = component.isDetectingFaces,
            isFaceDetectionEnabled = isFaceDetectionEnabled,
            onDetectFaces = onDetectFaces,
            values = remember(drawLineStyle) {
                derivedStateOf {
                    if (drawLineStyle == DrawLineStyle.None) {
                        DrawMode.entries
                    } else {
                        listOf(
                            DrawMode.Pen,
                            DrawMode.Highlighter,
                            DrawMode.Neon
                        )
                    }
                }
            }.value,
            addFiltersSheetComponent = component.addFiltersSheetComponent,
            filterTemplateCreationSheetComponent = component.filterTemplateCreationSheetComponent
        )
        AnimatedVisibility(
            visible = drawMode !is DrawMode.SpotHeal && drawMode !is DrawMode.Warp,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
            modifier = Modifier.fillMaxWidth()
        ) {
            OpenColorPickerCard(
                modifier = Modifier.fillMaxWidth(),
                onOpen = {
                    component.openColorPicker()
                    showPickColorSheet = true
                }
            )
        }
        AnimatedVisibility(
            visible = drawMode !is DrawMode.PathEffect && drawMode !is DrawMode.Image && drawMode !is DrawMode.SpotHeal && drawMode !is DrawMode.Warp,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
            modifier = Modifier.fillMaxWidth()
        ) {
            DrawColorSelector(
                modifier = Modifier.fillMaxWidth(),
                value = drawColor,
                onValueChange = onDrawColorChange,
                allowGradient = isGradientAvailable,
                gradientPalette = gradientPalette,
                onGradientPaletteChange = onGradientPaletteChange,
                gradientGeometry = gradientGeometry,
                onGradientGeometryChange = onGradientGeometryChange,
                showFillGradientGeometry = drawPathMode.isFilled &&
                        (drawMode is DrawMode.Pen || drawMode is DrawMode.Highlighter),
                gradientLength = gradientLength,
                isGradientMirrored = isGradientMirrored,
                onGradientLengthChange = onGradientLengthChange,
                onGradientMirroredChange = onGradientMirroredChange,
                isGradientEnabled = isGradientEnabled,
                onGradientEnabledChange = onGradientEnabledChange
            )
        }
        AnimatedVisibility(
            visible = drawPathMode.canChangeStrokeWidth,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
            modifier = Modifier.fillMaxWidth()
        ) {
            LineWidthSelector(
                modifier = Modifier.fillMaxWidth(),
                title = if (drawMode is DrawMode.Text) {
                    stringResource(R.string.font_size)
                } else stringResource(R.string.line_width),
                valueRange = if (drawMode is DrawMode.Image) {
                    10f..120f
                } else 1f..100f,
                value = strokeWidth.value,
                onValueChange = { onStrokeWidthChange(it.pt) }
            )
        }
        AnimatedVisibility(
            visible = drawMode !is DrawMode.Highlighter && drawMode !is DrawMode.PathEffect && drawMode !is DrawMode.SpotHeal && drawMode !is DrawMode.Warp,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
            modifier = Modifier.fillMaxWidth()
        ) {
            BrushSoftnessSelector(
                modifier = Modifier.fillMaxWidth(),
                value = brushSoftness.value,
                onValueChange = { onBrushSoftnessChange(it.pt) }
            )
        }
        AnimatedVisibility(
            visible = drawMode.supportsAlpha,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
            modifier = Modifier.fillMaxWidth()
        ) {
            AlphaSelector(
                value = alpha,
                onValueChange = onAlphaChange,
                modifier = Modifier.fillMaxWidth()
            )
        }
        }
        1 -> GlassProcessingSection(title = stringResource(R.string.studio_draw_shape_title)) {
        AnimatedVisibility(
            visible = drawMode !is DrawMode.Warp,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
            modifier = Modifier.fillMaxWidth()
        ) {
            DrawPathModeSelector(
                modifier = Modifier.fillMaxWidth(),
                value = drawPathMode,
                onValueChange = component::updateDrawPathMode,
                values = remember(drawMode, drawLineStyle) {
                    derivedStateOf {
                        if (drawMode !is DrawMode.Text && drawMode !is DrawMode.Image) {
                            when (drawLineStyle) {
                                DrawLineStyle.None -> DrawPathMode.entries

                                !is DrawLineStyle.Stamped<*> -> listOf(
                                    DrawPathMode.Free,
                                    DrawPathMode.Line,
                                    DrawPathMode.LinePointingArrow(),
                                    DrawPathMode.PointingArrow(),
                                    DrawPathMode.DoublePointingArrow(),
                                    DrawPathMode.DoubleLinePointingArrow(),
                                ) + DrawPathMode.outlinedEntries

                                else -> listOf(
                                    DrawPathMode.Free,
                                    DrawPathMode.Line
                                ) + DrawPathMode.outlinedEntries
                            }
                        } else {
                            listOf(
                                DrawPathMode.Free,
                                DrawPathMode.Line
                            ) + DrawPathMode.outlinedEntries
                        }
                    }
                }.value,
                drawMode = drawMode
            )
        }
        AnimatedVisibility(
            visible = drawPathMode.canShowLineAngle() && drawMode !is DrawMode.Warp,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
            modifier = Modifier.fillMaxWidth()
        ) {
            DrawLineAngleSelector(
                modifier = Modifier.fillMaxWidth(),
                checked = showLineAngle,
                onCheckedChange = onShowLineAngleChange
            )
        }
        AnimatedVisibility(
            visible = drawMode !is DrawMode.Warp,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
            modifier = Modifier.fillMaxWidth()
        ) {
            DrawLineStyleSelector(
                modifier = Modifier.fillMaxWidth(),
                value = drawLineStyle,
                onValueChange = component::updateDrawLineStyle
            )
        }
        }
        2 -> GlassProcessingSection(title = stringResource(R.string.studio_draw_canvas_title)) {
        if (component.drawBehavior is DrawBehavior.Background) {
            BackgroundColorSelector(
                value = component.backgroundColor,
                gradient = component.backgroundGradient,
                onGradientChange = component::updateBackgroundGradient,
                onValueChange = component::updateBackgroundColor,
                icon = Icons.Outlined.BackgroundColor,
                modifier = Modifier.fillMaxWidth(),
                shape = ShapeDefaults.extraLarge
            )
        }
        HelperGridParamsSelector(
            value = component.helperGridParams,
            onValueChange = component::updateHelperGridParams,
            modifier = Modifier.fillMaxWidth()
        )
        MagnifierEnabledSelector(
            modifier = Modifier.fillMaxWidth(),
            shape = ShapeDefaults.extraLarge,
        )
        }
        else -> GlassProcessingSection(title = stringResource(R.string.studio_erase_export)) {
        SaveExifWidget(
            modifier = Modifier.fillMaxWidth(),
            checked = component.saveExif,
            imageFormat = component.imageFormat,
            onCheckedChange = component::setSaveExif
        )
        ImageFormatSelector(
            modifier = Modifier.fillMaxWidth(),
            forceEnabled = component.drawBehavior is DrawBehavior.Background,
            value = component.imageFormat,
            onValueChange = component::setImageFormat
        )
        }
    }

    var colorPickerColor by rememberSaveable(showPickColorSheet, stateSaver = ColorSaver) {
        mutableStateOf(drawColor)
    }
    PickColorFromImageSheet(
        visible = showPickColorSheet,
        onDismiss = {
            showPickColorSheet = false
        },
        bitmap = component.colorPickerBitmap,
        onColorChange = { colorPickerColor = it },
        color = colorPickerColor,
        onColorSelected = {
            onGradientEnabledChange(false)
            onDrawColorChange(it)
        }
    )
}