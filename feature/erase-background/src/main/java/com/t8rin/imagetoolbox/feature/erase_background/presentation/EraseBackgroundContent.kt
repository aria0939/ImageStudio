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

package com.t8rin.imagetoolbox.feature.erase_background.presentation

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface
import com.t8rin.imagetoolbox.core.ui.theme.GlassProcessingSection
import com.t8rin.imagetoolbox.core.ui.theme.StudioJellyGrid
import com.t8rin.imagetoolbox.core.ui.theme.StudioProcessingActions
import com.t8rin.imagetoolbox.core.ui.theme.StudioProcessingWorkspace
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedHorizontalScroll
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormatGroup
import com.t8rin.imagetoolbox.core.domain.model.pt
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Delete
import com.t8rin.imagetoolbox.core.resources.icons.Redo
import com.t8rin.imagetoolbox.core.resources.icons.Undo
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.theme.outlineVariant
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.Clipboard
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalScreenSize
import com.t8rin.imagetoolbox.core.ui.widget.buttons.PanModeButton
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ShareButton
import com.t8rin.imagetoolbox.core.ui.widget.controls.SaveExifWidget
import com.t8rin.imagetoolbox.core.ui.widget.controls.UndoRedoButtons
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.HelperGridParamsSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ImageFormatSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.MagnifierEnabledSelector
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitWithoutSavingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeImagePickingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeSaveLocationSelectionDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.image.AutoFilePicker
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageNotPickedWidget
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.other.BoxAnimatedVisibility
import com.t8rin.imagetoolbox.core.ui.widget.other.DrawLockScreenOrientation
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.saver.PtSaver
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ProcessImagesPreferenceSheet
import com.t8rin.imagetoolbox.core.ui.widget.utils.AutoContentBasedColors
import com.t8rin.imagetoolbox.feature.draw.domain.DrawMode
import com.t8rin.imagetoolbox.feature.draw.domain.DrawPathMode
import com.t8rin.imagetoolbox.feature.draw.presentation.components.BrushSoftnessSelector
import com.t8rin.imagetoolbox.feature.draw.presentation.components.DrawPathModeSelector
import com.t8rin.imagetoolbox.feature.draw.presentation.components.LineWidthSelector
import com.t8rin.imagetoolbox.feature.erase_background.presentation.components.AutoEraseBackgroundCard
import com.t8rin.imagetoolbox.feature.erase_background.presentation.components.BitmapEraser
import com.t8rin.imagetoolbox.feature.erase_background.presentation.components.MobileSAMSelectionSheet
import com.t8rin.imagetoolbox.feature.erase_background.presentation.components.MobileSAMSelectionState
import com.t8rin.imagetoolbox.feature.erase_background.presentation.components.OriginalImagePreviewAlphaSelector
import com.t8rin.imagetoolbox.feature.erase_background.presentation.components.RecoverModeButton
import com.t8rin.imagetoolbox.feature.erase_background.presentation.components.TrimImageToggle
import com.t8rin.imagetoolbox.feature.erase_background.presentation.screenLogic.EraseBackgroundComponent

@Composable
fun EraseBackgroundContent(
    component: EraseBackgroundComponent,
) {
    val settingsState = LocalSettingsState.current


    AutoContentBasedColors(component.bitmap)

    val activeSelection = component.samSelection
    var retainedSelection by remember { mutableStateOf<MobileSAMSelectionState?>(null) }
    SideEffect {
        if (activeSelection != null) retainedSelection = activeSelection
    }

    var showExitDialog by rememberSaveable { mutableStateOf(false) }


    val imagePicker = rememberImagePicker { uri: Uri ->
        component.setUri(uri)
    }

    val pickImage = imagePicker::pickImage

    AutoFilePicker(
        onAutoPick = pickImage,
        isPickedAlready = component.initialUri != null
    )

    val onGoBack = {
        component.dismissSubjectSelection()
        component.onGoBack()
    }

    val onBack = {
        if (component.haveChanges) showExitDialog = true
        else onGoBack()
    }

    val saveBitmap: (oneTimeSaveLocationUri: String?) -> Unit = {
        component.saveBitmap(
            oneTimeSaveLocationUri = it
        )
    }

    var strokeWidth by rememberSaveable(stateSaver = PtSaver) {
        mutableStateOf(
            settingsState.defaultDrawLineWidth.pt
        )
    }
    var brushSoftness by rememberSaveable(stateSaver = PtSaver) {
        mutableStateOf(
            0.pt
        )
    }

    val drawPathMode = component.drawPathMode

    var originalImagePreviewAlpha by rememberSaveable {
        mutableFloatStateOf(0.2f)
    }

    val screenSize = LocalScreenSize.current
    val isPortrait by isPortraitOrientationAsState()

    var panEnabled by rememberSaveable { mutableStateOf(false) }

    val secondaryControls = @Composable {
        PanModeButton(
            selected = panEnabled,
            onClick = {
                panEnabled = !panEnabled
            }
        )
        if (isPortrait) {
            UndoRedoButtons(
                canUndo = component.lastPaths.isNotEmpty() || component.paths.isNotEmpty(),
                canRedo = component.undonePaths.isNotEmpty(),
                onUndo = component::undo,
                onRedo = component::redo
            )
        } else {
            EnhancedIconButton(
                containerColor = Color.Transparent,
                borderColor = MaterialTheme.colorScheme.outlineVariant(
                    luminance = 0.1f
                ),
                onClick = { component.undo() },
                enabled = component.lastPaths.isNotEmpty() || component.paths.isNotEmpty()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Undo,
                    contentDescription = stringResource(R.string.studio_a11y_undo)
                )
            }
            EnhancedIconButton(
                containerColor = Color.Transparent,
                borderColor = MaterialTheme.colorScheme.outlineVariant(
                    luminance = 0.1f
                ),
                onClick = { component.redo() },
                enabled = component.undonePaths.isNotEmpty()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Redo,
                    contentDescription = stringResource(R.string.studio_a11y_redo)
                )
            }
        }
    }

    val canShowScreenData = component.bitmap != null

    var section by rememberSaveable { mutableStateOf(0) }
    var showGuide by rememberSaveable { mutableStateOf(false) }
    val canvasLabel = stringResource(R.string.studio_erase_canvas)

    StudioProcessingWorkspace(
        workspaceTitle = stringResource(R.string.background_remover),
        jellyFocus = true,
        previewFraction = .38f,
        previewMaxHeight = 340.dp,
        clearFocusOnBackgroundTap = false,
        controlsKey = section,
        underTopAppBarContent = {},
        controlsNavigation = {
            GlassPanel(Modifier.fillMaxWidth(), radius = 14.dp, surface = GlassSurface.Navigation) {
                StudioJellyGrid(
                    labels = listOf(stringResource(R.string.studio_erase_brush), stringResource(R.string.studio_erase_ai), stringResource(R.string.studio_erase_export)),
                    selectedIndex = section,
                    columns = 3,
                    onSelect = { section = it },
                    modifier = Modifier.padding(4.dp)
                )
            }
        },
        isLoading = component.isImageLoading,
        title = {
            Text(
                stringResource(R.string.studio_erase_subtitle),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
        },
        onGoBack = onBack,
        shouldDisableBackHandler = !component.haveChanges,
        actions = {
            val scroll = rememberScrollState()
            Row(Modifier.fadingEdges(scroll).enhancedHorizontalScroll(scroll), verticalAlignment = Alignment.CenterVertically) {
                secondaryControls()
                RecoverModeButton(
                    selected = component.isRecoveryOn,
                    enabled = !panEnabled,
                    onClick = component::toggleEraser,
                    actionDescription = stringResource(if (component.isRecoveryOn) R.string.studio_erase_remove else R.string.restore_background)
                )
            }
        },
        topAppBarPersistentActions = {
            (activeSelection ?: retainedSelection)?.let { state ->
                MobileSAMSelectionSheet(
                    state = state,
                    visible = activeSelection === state,
                    onDismiss = {
                        if (component.samSelection === state) component.dismissSubjectSelection()
                    },
                    onHidden = {
                        if (component.samSelection == null && retainedSelection === state) {
                            retainedSelection = null
                        }
                    },
                    onApply = {
                        if (component.samSelection === state) {
                            component.applySubjectSelection(it)
                            section = 0
                        }
                    }
                )
            }
            if (component.bitmap == null) TopAppBarEmoji()
            else {
                var editSheetData by remember {
                    mutableStateOf(listOf<Uri>())
                }
                ShareButton(
                    enabled = component.bitmap != null,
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
                    onClick = { component.clearDrawing() },
                    enabled = component.paths.isNotEmpty()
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
                Column(Modifier.fillMaxSize().padding(6.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    StudioJellyGrid(
                        labels = listOf(stringResource(R.string.studio_erase_result), stringResource(R.string.studio_erase_guide)),
                        selectedIndex = if (showGuide) 1 else 0,
                        columns = 2,
                        onSelect = { showGuide = it == 1 }
                    )
                    Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0xFF090E16)),
                        contentAlignment = Alignment.Center) {

                        AnimatedContent(
                            targetState = remember(component.bitmap) {
                                derivedStateOf {
                                    component.bitmap?.copy(
                                        Bitmap.Config.ARGB_8888,
                                        true
                                    )?.asImageBitmap() ?: ImageBitmap(
                                        screenSize.widthPx,
                                        screenSize.heightPx
                                    )
                                }
                            }.value,
                            transitionSpec = { fadeIn() togetherWith fadeOut() }
                        ) { imageBitmap ->
                            val aspectRatio = imageBitmap.width / imageBitmap.height.toFloat()
                            BitmapEraser(
                                imageBitmapForShader = component.internalBitmap?.asImageBitmap(),
                                imageBitmap = imageBitmap,
                                paths = component.paths,
                                strokeWidth = strokeWidth,
                                brushSoftness = brushSoftness,
                                onAddPath = component::addPath,
                                isRecoveryOn = component.isRecoveryOn,
                                modifier = Modifier
                                    .padding(5.dp)
                                    .aspectRatio(
                                        ratio = aspectRatio,
                                        matchHeightConstraintsFirst = isPortrait
                                    )
                                    .fillMaxSize()
                                    .semantics { contentDescription = canvasLabel },
                                panEnabled = panEnabled,
                                originalImagePreviewAlpha = if (showGuide) originalImagePreviewAlpha else 0f,
                                drawPathMode = drawPathMode,
                                helperGridParams = component.helperGridParams
                            )
                        }
                    }
                }
            }
        },
        controls = {
            when (section) {
                0 -> GlassProcessingSection(title = stringResource(R.string.studio_erase_manual_title)) {
                    StudioJellyGrid(
                        labels = listOf(stringResource(R.string.studio_erase_remove), stringResource(R.string.restore_background)),
                        selectedIndex = if (component.isRecoveryOn) 1 else 0,
                        columns = 2,
                        onSelect = { if ((it == 1) != component.isRecoveryOn) component.toggleEraser() },
                        enabled = { !panEnabled }
                    )
                    Text(stringResource(if (panEnabled) R.string.studio_erase_pan_hint else R.string.studio_erase_draw_hint),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    BoxAnimatedVisibility(drawPathMode.canChangeStrokeWidth) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val sizes = listOf(8, 20, 50, 80)
                            Text(stringResource(R.string.studio_erase_brush_sizes), fontWeight = FontWeight.SemiBold)
                            StudioJellyGrid(
                                labels = sizes.map { stringResource(R.string.studio_erase_size_pt, it) },
                                selectedIndex = sizes.indexOfFirst { strokeWidth.value == it.toFloat() },
                                columns = 4,
                                onSelect = { strokeWidth = sizes[it].toFloat().pt }
                            )
                            LineWidthSelector(
                                modifier = Modifier.fillMaxWidth(),
                                value = strokeWidth.value,
                                onValueChange = { strokeWidth = it.pt }
                            )
                        }
                    }
                    DrawPathModeSelector(
                        modifier = Modifier.fillMaxWidth(),
                        value = drawPathMode,
                        onValueChange = component::updateDrawPathMode,
                        values = remember {
                            listOf(DrawPathMode.Free, DrawPathMode.FloodFill(), DrawPathMode.Spray(),
                                DrawPathMode.Line, DrawPathMode.Lasso, DrawPathMode.Rect(), DrawPathMode.Oval)
                        },
                        drawMode = DrawMode.Pen
                    )
                    BrushSoftnessSelector(
                        modifier = Modifier.fillMaxWidth(),
                        value = brushSoftness.value,
                        onValueChange = { brushSoftness = it.pt }
                    )
                    OriginalImagePreviewAlphaSelector(
                        value = originalImagePreviewAlpha,
                        onValueChange = { originalImagePreviewAlpha = it; showGuide = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                    HelperGridParamsSelector(
                        value = component.helperGridParams,
                        onValueChange = component::updateHelperGridParams,
                        modifier = Modifier.fillMaxWidth()
                    )
                    MagnifierEnabledSelector(modifier = Modifier.fillMaxWidth(), shape = ShapeDefaults.extraLarge)
                }
                1 -> GlassProcessingSection(title = stringResource(R.string.studio_erase_ai_title)) {
                    AutoEraseBackgroundCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { modelType, refineEdges ->
                            component.autoEraseBackground(modelType = modelType, refineEdges = refineEdges)
                            showGuide = false
                        },
                        onReset = component::resetImage,
                        onSelectSubject = component::prepareSubjectSelection,
                        isSelectingSubject = component.isPreparingSubjectSelection,
                        state = component.bgModelState
                    )
                }
                else -> GlassProcessingSection(title = stringResource(R.string.studio_erase_export)) {
                    TrimImageToggle(
                        checked = component.trimImage,
                        onCheckedChange = component::setTrimImage,
                        modifier = Modifier.fillMaxWidth()
                    )
                    SaveExifWidget(
                        imageFormat = component.imageFormat,
                        checked = component.saveExif,
                        onCheckedChange = component::setSaveExif,
                        modifier = Modifier.fillMaxWidth()
                    )
                    ImageFormatSelector(
                        modifier = Modifier.fillMaxWidth(),
                        entries = ImageFormatGroup.alphaContainedEntries,
                        value = component.imageFormat,
                        onValueChange = component::setImageFormat
                    )
                }
            }
        },
        buttons = { actions ->
            var showOneTimeImagePickingDialog by rememberSaveable {
                mutableStateOf(false)
            }
            var showFolderSelectionDialog by rememberSaveable {
                mutableStateOf(false)
            }
            if (component.bitmap != null) StudioProcessingActions(
                isNoData = component.bitmap == null,
                primaryButtonText = stringResource(R.string.save),
                roundedSave = true,
                onSecondaryButtonClick = pickImage,
                onSecondaryButtonLongClick = {
                    showOneTimeImagePickingDialog = true
                },
                onPrimaryButtonClick = {
                    saveBitmap(null)
                },
                onPrimaryButtonLongClick = {
                    showFolderSelectionDialog = true
                },
                actions = { actions() }
            )
            OneTimeSaveLocationSelectionDialog(
                visible = showFolderSelectionDialog,
                onDismiss = { showFolderSelectionDialog = false },
                onSaveRequest = saveBitmap,
                formatForFilenameSelection = component.getFormatForFilenameSelection()
            )
            OneTimeImagePickingDialog(
                onDismiss = { showOneTimeImagePickingDialog = false },
                picker = Picker.Single,
                imagePicker = imagePicker,
                visible = showOneTimeImagePickingDialog
            )
        },
        noDataControls = {
            ImageNotPickedWidget(
                workspaceEntry = true,
                onPickImage = pickImage
            )
        },
        canShowScreenData = canShowScreenData
    )

    LoadingDialog(
        visible = component.isSaving || component.isErasingBG ||
                (component.isImageLoading && canShowScreenData),
        onCancelLoading = component::cancelSaving,
        canCancel = component.isSaving
    )

    ExitWithoutSavingDialog(
        onExit = onGoBack,
        onDismiss = { showExitDialog = false },
        visible = showExitDialog
    )

    DrawLockScreenOrientation()
}
