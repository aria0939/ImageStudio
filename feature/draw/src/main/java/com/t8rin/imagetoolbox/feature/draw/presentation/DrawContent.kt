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

package com.t8rin.imagetoolbox.feature.draw.presentation


import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.dynamic.theme.LocalDynamicThemeState
import com.t8rin.imagetoolbox.core.domain.model.GradientGeometry
import com.t8rin.imagetoolbox.core.domain.model.GradientPalette
import com.t8rin.imagetoolbox.core.domain.model.coerceIn
import com.t8rin.imagetoolbox.core.domain.model.pt
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Delete
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.settings.presentation.provider.rememberAppColorTuple
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.helper.Clipboard
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalScreenSize
import com.t8rin.imagetoolbox.core.ui.theme.StudioProcessingWorkspace
import com.t8rin.imagetoolbox.core.ui.theme.StudioProcessingActions
import com.t8rin.imagetoolbox.core.ui.theme.StudioJellyGrid
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.material3.Text
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ShareButton
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitWithoutSavingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeImagePickingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeSaveLocationSelectionDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.other.DrawLockScreenOrientation
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.saver.ColorSaver
import com.t8rin.imagetoolbox.core.ui.widget.saver.GradientGeometrySaver
import com.t8rin.imagetoolbox.core.ui.widget.saver.GradientPaletteSaver
import com.t8rin.imagetoolbox.core.ui.widget.saver.PtSaver
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ProcessImagesPreferenceSheet
import com.t8rin.imagetoolbox.core.ui.widget.utils.AutoContentBasedColors
import com.t8rin.imagetoolbox.feature.draw.domain.DrawBehavior
import com.t8rin.imagetoolbox.feature.draw.domain.DrawMode
import com.t8rin.imagetoolbox.feature.draw.presentation.components.BitmapDrawer
import com.t8rin.imagetoolbox.feature.draw.presentation.components.UiPathPaint
import com.t8rin.imagetoolbox.feature.draw.presentation.components.controls.DrawContentControls
import com.t8rin.imagetoolbox.feature.draw.presentation.components.controls.DrawContentNoDataControls
import com.t8rin.imagetoolbox.feature.draw.presentation.components.controls.DrawContentSecondaryControls
import com.t8rin.imagetoolbox.feature.draw.presentation.screenLogic.DrawComponent

@Composable
fun DrawContent(
    component: DrawComponent,
) {
    val settingsState = LocalSettingsState.current
    val themeState = LocalDynamicThemeState.current

    val appColorTuple = rememberAppColorTuple()


    var showExitDialog by rememberSaveable { mutableStateOf(false) }

    val onBack = {
        when (component.drawBehavior) {
            !is DrawBehavior.None if component.haveChanges -> showExitDialog = true

            !is DrawBehavior.None -> {
                component.resetDrawBehavior()
                themeState.updateColorTuple(appColorTuple)
            }

            else -> component.onGoBack()
        }
    }

    AutoContentBasedColors(component.imageBitmap)

    val imagePicker = rememberImagePicker { uri: Uri ->
        component.setUri(uri)
    }

    val pickImage = imagePicker::pickImage

    val saveBitmap: (oneTimeSaveLocationUri: String?) -> Unit = {
        component.saveBitmap(
            oneTimeSaveLocationUri = it
        )
    }

    val screenSize = LocalScreenSize.current
    val isPortrait by isPortraitOrientationAsState()

    var panEnabled by rememberSaveable(component.drawBehavior) { mutableStateOf(false) }

    var strokeWidth by rememberSaveable(
        component.drawBehavior,
        stateSaver = PtSaver
    ) { mutableStateOf(settingsState.defaultDrawLineWidth.pt) }

    var drawColor by rememberSaveable(
        component.drawBehavior,
        stateSaver = ColorSaver
    ) { mutableStateOf(settingsState.defaultDrawColor) }

    var gradientPalette by rememberSaveable(
        component.drawBehavior,
        stateSaver = GradientPaletteSaver
    ) {
        mutableStateOf<GradientPalette>(GradientPalette.SoftRainbow)
    }

    var gradientGeometry by rememberSaveable(
        component.drawBehavior,
        stateSaver = GradientGeometrySaver
    ) { mutableStateOf(GradientGeometry()) }

    var gradientLength by rememberSaveable { mutableFloatStateOf(1f) }
    var isGradientMirrored by rememberSaveable { mutableStateOf(false) }
    var isGradientEnabled by rememberSaveable(component.drawBehavior) {
        mutableStateOf(false)
    }

    var isEraserOn by rememberSaveable(component.drawBehavior) { mutableStateOf(false) }

    var showLineAngle by rememberSaveable(component.drawBehavior) { mutableStateOf(false) }

    val drawMode = component.drawMode
    val paths = component.paths
    val appliedPaths = component.appliedPaths
    val pendingSpotHealPaths = component.pendingSpotHealPaths
    val hasPendingSpotHeal = pendingSpotHealPaths.isNotEmpty()
    var renderedPaths by remember(component.imageBitmap, component.drawBehavior) {
        mutableStateOf<List<UiPathPaint>?>(null)
    }
    var drawingBitmap by remember(component.imageBitmap, component.drawBehavior) {
        mutableStateOf<Bitmap?>(null)
    }
    val isRenderReady = renderedPaths == paths

    var alpha by rememberSaveable(component.drawBehavior, drawMode) {
        mutableFloatStateOf(drawMode.initialAlpha(settingsState.defaultDrawAlpha))
    }

    var brushSoftness by rememberSaveable(component.drawBehavior, drawMode, stateSaver = PtSaver) {
        mutableStateOf(if (drawMode is DrawMode.Neon) 35.pt else 0.pt)
    }

    val drawPathMode = component.drawPathMode

    val drawLineStyle = component.drawLineStyle

    val isGradientAvailable = drawLineStyle.supportsGradient && (
            drawMode is DrawMode.Pen ||
                    drawMode is DrawMode.Highlighter ||
                    drawMode is DrawMode.Text
            )
    val activeGradientPalette = gradientPalette.takeIf {
        isGradientEnabled && isGradientAvailable && !isEraserOn
    }
    val fillGradientGeometry = gradientGeometry.takeIf {
        drawPathMode.isFilled && (drawMode is DrawMode.Pen || drawMode is DrawMode.Highlighter)
    }

    LaunchedEffect(drawMode, strokeWidth) {
        strokeWidth = if (drawMode is DrawMode.Image) {
            strokeWidth.coerceIn(10.pt, 120.pt)
        } else {
            strokeWidth.coerceIn(1.pt, 100.pt)
        }
    }

    val secondaryControls = @Composable {
        DrawContentSecondaryControls(
            component = component,
            panEnabled = panEnabled,
            onTogglePanEnabled = { panEnabled = !panEnabled },
            isEraserOn = isEraserOn,
            onToggleIsEraserOn = { isEraserOn = !isEraserOn }
        )
    }

    val imageBitmap =
        component.imageBitmap ?: (component.drawBehavior as? DrawBehavior.Background)?.run {
            remember(width, height) { ImageBitmap(width, height) }
    } ?: remember {
        ImageBitmap(
            screenSize.widthPx,
            screenSize.heightPx
        )
    }

    var showOneTimeImagePickingDialog by rememberSaveable {
        mutableStateOf(false)
    }
    val canShowScreenData = component.drawBehavior !is DrawBehavior.None

    var section by rememberSaveable { mutableStateOf(0) }
    val canvasLabel = stringResource(R.string.studio_draw_canvas_label)

    StudioProcessingWorkspace(
        workspaceTitle = stringResource(R.string.studio_draw_title),
        jellyFocus = true,
        previewFraction = .39f,
        previewMaxHeight = 340.dp,
        clearFocusOnBackgroundTap = false,
        controlsKey = section,
        underTopAppBarContent = {},
        controlsNavigation = {
            GlassPanel(Modifier.fillMaxWidth(), radius = 14.dp, surface = GlassSurface.Navigation) {
                StudioJellyGrid(
                    labels = listOf(
                        stringResource(R.string.studio_draw_brush),
                        stringResource(R.string.studio_draw_shape),
                        stringResource(R.string.studio_draw_canvas),
                        stringResource(R.string.studio_erase_export)
                    ),
                    selectedIndex = section,
                    columns = 4,
                    onSelect = { section = it },
                    modifier = Modifier.padding(4.dp)
                )
            }
        },
        isLoading = component.isImageLoading,
        title = { Text(stringResource(R.string.studio_draw_subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant) },
        onGoBack = onBack,
        shouldDisableBackHandler = component.drawBehavior is DrawBehavior.None,
        actions = {
            Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
                secondaryControls()
            }
        },
        topAppBarPersistentActions = {
            if (component.drawBehavior == DrawBehavior.None) TopAppBarEmoji()
            else {
                var editSheetData by remember {
                    mutableStateOf(listOf<Uri>())
                }
                ShareButton(
                    enabled = component.drawBehavior !is DrawBehavior.None && !hasPendingSpotHeal && isRenderReady,
                    onShare = component::shareBitmap,
                    onCopy = {
                        component.cacheCurrentImage(Clipboard::copy)
                    },
                    onEdit = {
                        component.cacheCurrentImage { uri ->
                            editSheetData = listOf(uri)
                        }
                    }
                )
                ProcessImagesPreferenceSheet(
                    uris = editSheetData,
                    visible = editSheetData.isNotEmpty(),
                    onDismiss = {
                        editSheetData = emptyList()
                    },
                    onNavigate = component.onNavigate
                )
                EnhancedIconButton(
                    onClick = component::clearDrawing,
                    enabled = component.drawBehavior !is DrawBehavior.None &&
                            if (settingsState.applySpotHealManually && drawMode is DrawMode.SpotHeal) {
                                hasPendingSpotHeal
                            } else component.havePaths
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = stringResource(R.string.delete)
                    )
                }
            }
        },
        imagePreview = {
            GlassPanel(Modifier.fillMaxSize(), radius = 18.dp) {
              Box(Modifier.fillMaxSize().padding(5.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF090E16)),
                  contentAlignment = Alignment.Center) {
                AnimatedContent(
                targetState = imageBitmap,
                transitionSpec = { fadeIn() togetherWith fadeOut() }
            ) { imageBitmap ->
                val direction = LocalLayoutDirection.current
                val aspectRatio = imageBitmap.width / imageBitmap.height.toFloat()
                BitmapDrawer(
                    imageBitmap = imageBitmap,
                    renderCache = component.renderCache,
                    sourceKey = component.imageBitmap?.asAndroidBitmap() ?: component.drawBehavior,
                    paths = appliedPaths,
                    pendingSpotHealPaths = pendingSpotHealPaths,
                    applySpotHealManually = settingsState.applySpotHealManually,
                    onDraw = { drawingBitmap = it },
                    onRenderReady = { renderedPaths = paths.takeIf { _ -> it } },
                    strokeWidth = strokeWidth,
                    brushSoftness = brushSoftness,
                    drawColor = drawColor.copy(alpha),
                    gradientPalette = activeGradientPalette,
                    gradientGeometry = fillGradientGeometry,
                    gradientLength = gradientLength,
                    isGradientMirrored = isGradientMirrored,
                    onAddPath = component::addPath,
                    isEraserOn = isEraserOn,
                    drawMode = drawMode,
                    modifier = Modifier
                        .padding(
                            start = WindowInsets
                                .displayCutout
                                .asPaddingValues()
                                .calculateStartPadding(direction)
                        )
                        .padding(5.dp)
                        .aspectRatio(aspectRatio, isPortrait)
                        .fillMaxSize()
                        .semantics { contentDescription = canvasLabel },
                    panEnabled = panEnabled,
                    onRequestFiltering = component::filter,
                    drawPathMode = drawPathMode,
                    backgroundColor = component.backgroundColor,
                    backgroundGradient = component.backgroundGradient,
                    drawLineStyle = drawLineStyle,
                    helperGridParams = component.helperGridParams,
                    showLineAngle = showLineAngle,
                    onRemovePath = component::removePath
                )
            }
              }
            }
        },
        controls = {
            DrawContentControls(
                component = component,
                isFaceDetectionEnabled = isRenderReady && !hasPendingSpotHeal,
                onDetectFaces = { useYuNet ->
                    drawingBitmap?.takeIf { isRenderReady && !hasPendingSpotHeal }?.let { bitmap ->
                        component.detectFaces(bitmap, useYuNet) {
                            AppToastHost.showToast(R.string.faces_not_found)
                        }

                    }
                },
                section = section,
                drawColor = drawColor,
                onDrawColorChange = { drawColor = it },
                gradientPalette = gradientPalette,
                onGradientPaletteChange = { gradientPalette = it },
                gradientGeometry = gradientGeometry,
                onGradientGeometryChange = { gradientGeometry = it },
                gradientLength = gradientLength,
                isGradientMirrored = isGradientMirrored,
                onGradientLengthChange = { gradientLength = it },
                onGradientMirroredChange = { isGradientMirrored = it },
                isGradientAvailable = isGradientAvailable,
                isGradientEnabled = isGradientEnabled && isGradientAvailable,
                onGradientEnabledChange = { isGradientEnabled = it },
                strokeWidth = strokeWidth,
                onStrokeWidthChange = { strokeWidth = it },
                brushSoftness = brushSoftness,
                onBrushSoftnessChange = { brushSoftness = it },
                alpha = alpha,
                onAlphaChange = { alpha = it },
                showLineAngle = showLineAngle,
                onShowLineAngleChange = { showLineAngle = it }
            )
        },
        buttons = { actions ->
            var showFolderSelectionDialog by rememberSaveable {
                mutableStateOf(false)
            }
            if (canShowScreenData) StudioProcessingActions(
                isNoData = false,
                primaryButtonText = stringResource(if (hasPendingSpotHeal) R.string.apply else R.string.save),
                roundedSave = true,
                onSecondaryButtonClick = pickImage,
                onSecondaryButtonLongClick = { showOneTimeImagePickingDialog = true },
                onPrimaryButtonClick = {
                    if (isRenderReady) {
                        if (hasPendingSpotHeal) component.applySpotHeal() else saveBitmap(null)
                    }
                },
                onPrimaryButtonLongClick = { if (isRenderReady && !hasPendingSpotHeal) showFolderSelectionDialog = true },
                actions = actions,
                isPrimaryButtonEnabled = isRenderReady,
                isSecondaryButtonVisible = component.drawBehavior !is DrawBehavior.Background,
                allowPrimaryOptions = !hasPendingSpotHeal && isRenderReady
            ) else StudioProcessingActions(
                isNoData = true,
                primaryButtonText = "",
                onSecondaryButtonClick = pickImage,
                onSecondaryButtonLongClick = { showOneTimeImagePickingDialog = true },
                onPrimaryButtonClick = {},
                onPrimaryButtonLongClick = {},
                actions = {}
            )
            OneTimeSaveLocationSelectionDialog(
                visible = showFolderSelectionDialog,
                onDismiss = { showFolderSelectionDialog = false },
                onSaveRequest = saveBitmap,
                formatForFilenameSelection = component.getFormatForFilenameSelection(),
                hasOriginalUri = component.uri != Uri.EMPTY
            )
            OneTimeImagePickingDialog(
                onDismiss = { showOneTimeImagePickingDialog = false },
                picker = Picker.Single,
                imagePicker = imagePicker,
                visible = showOneTimeImagePickingDialog
            )
        },
        noDataControls = {
            DrawContentNoDataControls(
                component = component,
                onPickImage = pickImage
            )
        },
        canShowScreenData = canShowScreenData
    )

    LoadingDialog(
        visible = component.isSaving || (component.isImageLoading && canShowScreenData),
        onCancelLoading = component::cancelSaving,
        canCancel = component.isSaving
    )

    ExitWithoutSavingDialog(
        onExit = {
            if (component.drawBehavior !is DrawBehavior.None) {
                component.resetDrawBehavior()
                themeState.updateColorTuple(appColorTuple)
            } else component.onGoBack()
        },
        onDismiss = { showExitDialog = false },
        visible = showExitDialog
    )

    DrawLockScreenOrientation()
}