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

package com.t8rin.imagetoolbox.feature.weight_resize.presentation

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormat
import com.t8rin.imagetoolbox.core.domain.image.model.ImageFormatGroup
import com.t8rin.imagetoolbox.core.domain.image.model.Preset
import com.t8rin.imagetoolbox.core.domain.utils.humanFileSize
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.AddPhotoAlt
import com.t8rin.imagetoolbox.core.resources.icons.ArrowBack
import com.t8rin.imagetoolbox.core.resources.icons.PhotoLibrary
import com.t8rin.imagetoolbox.core.resources.icons.PhotoSizeSelectSmall
import com.t8rin.imagetoolbox.core.resources.icons.Save
import com.t8rin.imagetoolbox.core.resources.icons.ZoomIn
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoir
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoirTheme
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.Clipboard
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.restrict
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ShareButton
import com.t8rin.imagetoolbox.core.ui.widget.controls.SaveExifWidget
import com.t8rin.imagetoolbox.core.ui.widget.controls.UndoRedoButtons
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ImageFormatSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.PresetSelector
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.ScaleModeSelector
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitBackHandler
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitWithoutSavingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeImagePickingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeSaveLocationSelectionDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedLoadingIndicator
import com.t8rin.imagetoolbox.core.ui.widget.image.AutoFilePicker
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageNotPickedWidget
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.detectSwipes
import com.t8rin.imagetoolbox.core.ui.widget.modifier.transparencyChecker
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceRowSwitch
import com.t8rin.imagetoolbox.core.ui.widget.sheets.PickImageFromUrisSheet
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ProcessImagesPreferenceSheet
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ZoomModalSheet
import com.t8rin.imagetoolbox.core.ui.widget.text.RoundedTextField
import com.t8rin.imagetoolbox.core.ui.widget.utils.AutoContentBasedColors
import com.t8rin.imagetoolbox.feature.weight_resize.presentation.components.ImageFormatAlert
import com.t8rin.imagetoolbox.feature.weight_resize.presentation.screenLogic.WeightResizeComponent
import com.t8rin.imagetoolbox.feature.weight_resize.presentation.screenLogic.WeightResizeComponent.OutputInfo
import kotlin.math.roundToInt

@Composable
fun WeightResizeContent(
    component: WeightResizeComponent
) {
    AutoContentBasedColors(component.bitmap)

    val imagePicker = rememberImagePicker { uris: List<Uri> ->
        component.setUris(
            uris = uris
        )
    }

    val pickImage = imagePicker::pickImage

    AutoFilePicker(
        onAutoPick = pickImage,
        isPickedAlready = !component.initialUris.isNullOrEmpty()
    )

    var showExitDialog by rememberSaveable { mutableStateOf(false) }
    var showPickImageFromUrisSheet by rememberSaveable { mutableStateOf(false) }
    var showZoomSheet by rememberSaveable { mutableStateOf(false) }
    var showFolderSelectionDialog by rememberSaveable { mutableStateOf(false) }
    var showOneTimeImagePickingDialog by rememberSaveable { mutableStateOf(false) }
    var showOriginalTab by rememberSaveable { mutableStateOf(false) }
    var editSheetData by remember { mutableStateOf(listOf<Uri>()) }

    val onBack = {
        if (component.haveChanges) showExitDialog = true
        else component.onGoBack()
    }

    val saveBitmaps: (oneTimeSaveLocationUri: String?) -> Unit = {
        component.saveBitmaps(
            oneTimeSaveLocationUri = it
        )
    }

    val isPortrait by isPortraitOrientationAsState()

    val hasData = component.bitmap != null
    val outputAvailable = component.actualOutput != null
    val showingOriginal = showOriginalTab || !outputAvailable
    val displayedPreview = if (showingOriginal) {
        component.previewBitmap
    } else {
        component.outputPreviewBitmap
    }

    ExitBackHandler(
        enabled = component.haveChanges,
        onBack = onBack
    )

    GlassNoirTheme {
        ZoomModalSheet(
            data = displayedPreview ?: component.previewBitmap,
            visible = showZoomSheet,
            onDismiss = {
                showZoomSheet = false
            }
        )

        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                        )
                    )
                    .imePadding()
            ) {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val horizontalPadding = if (maxWidth < 360.dp) {
                        GlassNoir.CompactPadding
                    } else {
                        GlassNoir.ScreenPadding
                    }
                    CompressHeader(
                        title = stringResource(R.string.studio_compress_title),
                        subtitle = compressSubtitle(component),
                        showZoom = hasData,
                        onBack = onBack,
                        onZoom = { showZoomSheet = true },
                        horizontalPadding = horizontalPadding
                    )
                }

                when {
                    hasData -> {
                        val contentModifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                        if (component.uris?.size == 1) {
                            SingleImageContent(
                                modifier = contentModifier,
                                component = component,
                                showingOriginal = showingOriginal,
                                displayedPreview = displayedPreview,
                                onShowOriginal = { showOriginalTab = true },
                                onShowOutput = { showOriginalTab = false },
                                onRepick = { showPickImageFromUrisSheet = true },
                                onZoom = { showZoomSheet = true },
                                onShare = component::shareBitmaps,
                                onCopy = { component.cacheCurrentImage(Clipboard::copy) },
                                onEdit = { component.cacheImages { editSheetData = it } },
                                previewModifier = Modifier.detectSwipes(
                                    onSwipeRight = component::selectLeftUri,
                                    onSwipeLeft = component::selectRightUri
                                )
                            )
                        } else {
                            WeightResizeBody(
                                modifier = contentModifier,
                                component = component,
                                showingOriginal = showingOriginal,
                                displayedPreview = displayedPreview,
                                imageCount = component.uris?.size ?: 0,
                                onShowOriginal = { showOriginalTab = true },
                                onShowOutput = { showOriginalTab = false },
                                onRepick = { showPickImageFromUrisSheet = true },
                                onZoom = { showZoomSheet = true },
                                onShare = component::shareBitmaps,
                                onCopy = { component.cacheCurrentImage(Clipboard::copy) },
                                onEdit = { component.cacheImages { editSheetData = it } },
                                previewModifier = Modifier.detectSwipes(
                                    onSwipeRight = component::selectLeftUri,
                                    onSwipeLeft = component::selectRightUri
                                )
                            )
                        }
                        CompressBottomBar(
                            canSave = component.canSave,
                            isSaving = component.isSaving,
                            hasMultipleImages = (component.uris?.size ?: 0) > 1,
                            onSave = { saveBitmaps(null) },
                            onSaveLongClick = { showFolderSelectionDialog = true },
                            onPick = pickImage,
                            onPickLongClick = { showOneTimeImagePickingDialog = true }
                        )
                    }

                    component.isImageLoading -> {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .navigationBarsPadding(),
                            contentAlignment = Alignment.Center
                        ) {
                            EnhancedLoadingIndicator()
                        }
                    }

                    else -> {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(GlassNoir.ScreenPadding),
                            contentAlignment = Alignment.Center
                        ) {
                            ImageNotPickedWidget(onPickImage = pickImage)
                        }
                    }
                }
            }
        }

        LoadingDialog(
            visible = component.isSaving,
            done = component.done,
            left = component.uris?.size ?: 1,
            onCancelLoading = component::cancelSaving
        )

        PickImageFromUrisSheet(
            visible = showPickImageFromUrisSheet,
            onDismiss = {
                showPickImageFromUrisSheet = false
            },
            uris = component.uris,
            selectedUri = component.selectedUri,
            onUriPicked = component::updateSelectedUri,
            onUriRemoved = component::updateUrisSilently,
            columns = if (isPortrait) 2 else 4,
        )

        ExitWithoutSavingDialog(
            onExit = component.onGoBack,
            onDismiss = { showExitDialog = false },
            visible = showExitDialog
        )

        OneTimeSaveLocationSelectionDialog(
            visible = showFolderSelectionDialog,
            onDismiss = { showFolderSelectionDialog = false },
            onSaveRequest = saveBitmaps,
            formatForFilenameSelection = component.getFormatForFilenameSelection()
        )

        OneTimeImagePickingDialog(
            onDismiss = { showOneTimeImagePickingDialog = false },
            picker = Picker.Multiple,
            imagePicker = imagePicker,
            visible = showOneTimeImagePickingDialog
        )

        ProcessImagesPreferenceSheet(
            uris = editSheetData,
            visible = editSheetData.isNotEmpty(),
            onDismiss = {
                editSheetData = emptyList()
            },
            onNavigate = component.onNavigate
        )
    }
}

@Composable
private fun compressSubtitle(component: WeightResizeComponent): String {
    val count = component.uris?.size ?: 0
    if (count <= 0) return stringResource(R.string.studio_compress_local_only)
    val selected = pluralStringResource(
        R.plurals.studio_compress_selected,
        count,
        count
    )
    return stringResource(R.string.studio_compress_subtitle, selected)
}

@Composable
private fun CompressHeader(
    title: String,
    subtitle: String,
    showZoom: Boolean,
    onBack: () -> Unit,
    onZoom: () -> Unit,
    horizontalPadding: androidx.compose.ui.unit.Dp
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val fontScale = LocalDensity.current.fontScale
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        GlassPanel(radius = GlassNoir.TileRadius) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(GlassNoir.Touch)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.exit),
                    modifier = if (rtl) Modifier.graphicsLayer(scaleX = -1f) else Modifier
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                fontSize = 23.sp,
                lineHeight = 27.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = if (fontScale > 1.35f) 2 else 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (fontScale > 1.35f) 2 else 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showZoom) {
            GlassPanel(radius = GlassNoir.TileRadius) {
                IconButton(
                    onClick = onZoom,
                    modifier = Modifier.size(GlassNoir.Touch)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ZoomIn,
                        contentDescription = stringResource(R.string.zoom)
                    )
                }
            }
        } else {
            TopAppBarEmoji()
        }
    }
}

@Composable
private fun SingleImageContent(
    modifier: Modifier,
    component: WeightResizeComponent,
    showingOriginal: Boolean,
    displayedPreview: Bitmap?,
    onShowOriginal: () -> Unit,
    onShowOutput: () -> Unit,
    onRepick: () -> Unit,
    onZoom: () -> Unit,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    previewModifier: Modifier
) {
    WeightResizeBody(
        modifier = modifier,
        component = component,
        showingOriginal = showingOriginal,
        displayedPreview = displayedPreview,
        imageCount = 1,
        onShowOriginal = onShowOriginal,
        onShowOutput = onShowOutput,
        onRepick = onRepick,
        onZoom = onZoom,
        onShare = onShare,
        onCopy = onCopy,
        onEdit = onEdit,
        previewModifier = previewModifier
    )
}

@Composable
private fun WeightResizeBody(
    modifier: Modifier,
    component: WeightResizeComponent,
    showingOriginal: Boolean,
    displayedPreview: Bitmap?,
    imageCount: Int,
    onShowOriginal: () -> Unit,
    onShowOutput: () -> Unit,
    onRepick: () -> Unit,
    onZoom: () -> Unit,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    previewModifier: Modifier
) {
    BoxWithConstraints(modifier) {
        val horizontalPadding = if (maxWidth < 360.dp) {
            GlassNoir.CompactPadding
        } else {
            GlassNoir.ScreenPadding
        }
        val wide = maxWidth >= 700.dp
        val previewContent: @Composable () -> Unit = {
            PreviewCard(
                component = component,
                showingOriginal = showingOriginal,
                displayedPreview = displayedPreview,
                imageCount = imageCount,
                previewModifier = previewModifier,
                onShowOriginal = onShowOriginal,
                onShowOutput = onShowOutput,
                onRepick = onRepick,
                onZoom = onZoom,
                onShare = onShare,
                onCopy = onCopy,
                onEdit = onEdit
            )
        }
        val statsContent: @Composable () -> Unit = {
            OutputStats(component)
        }
        val settingsContent: @Composable () -> Unit = {
            OutputSettings(component)
        }

        if (wide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = horizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item { previewContent() }
                    item { statsContent() }
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item { settingsContent() }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = horizontalPadding,
                    end = horizontalPadding,
                    top = 4.dp,
                    bottom = 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { previewContent() }
                item { statsContent() }
                item { settingsContent() }
            }
        }
    }
}

@Composable
private fun PreviewCard(
    component: WeightResizeComponent,
    showingOriginal: Boolean,
    displayedPreview: Bitmap?,
    imageCount: Int,
    previewModifier: Modifier,
    onShowOriginal: () -> Unit,
    onShowOutput: () -> Unit,
    onRepick: () -> Unit,
    onZoom: () -> Unit,
    onShare: () -> Unit,
    onCopy: () -> Unit,
    onEdit: () -> Unit
) {
    GlassPanel(
        modifier = Modifier.fillMaxWidth(),
        radius = GlassNoir.CardRadius
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val mediaShape = RoundedCornerShape(14.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 150.dp, max = 195.dp)
                    .clip(mediaShape)
                    .transparencyChecker()
                    .then(previewModifier),
                contentAlignment = Alignment.Center
            ) {
                if (displayedPreview != null) {
                    Image(
                        bitmap = displayedPreview.asImageBitmap(),
                        contentDescription = stringResource(
                            if (showingOriginal) {
                                R.string.studio_compress_preview_original
                            } else {
                                R.string.studio_compress_preview_output
                            }
                        ),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp),
                        contentScale = ContentScale.Fit
                    )
                    if (component.isImageLoading) {
                        EnhancedLoadingIndicator(modifier = Modifier.size(56.dp))
                    }
                } else if (
                    component.isImageLoading ||
                    (!showingOriginal && component.isOutputCalculating)
                ) {
                    EnhancedLoadingIndicator(modifier = Modifier.size(56.dp))
                } else {
                    Text(
                        text = stringResource(R.string.studio_compress_preview_unavailable),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(16.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f))
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(50)
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = stringResource(
                            if (showingOriginal) R.string.original
                            else R.string.studio_compress_output_tab
                        ),
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PreviewTab(
                    label = stringResource(R.string.original),
                    selected = showingOriginal,
                    enabled = true,
                    onClick = onShowOriginal,
                    modifier = Modifier.weight(1f)
                )
                PreviewTab(
                    label = stringResource(R.string.studio_compress_output_tab),
                    selected = !showingOriginal,
                    enabled = component.actualOutput != null,
                    onClick = onShowOutput,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UndoRedoButtons(
                    canUndo = component.canUndo,
                    canRedo = component.canRedo,
                    onUndo = component::undo,
                    onRedo = component::redo,
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                )
                Spacer(Modifier.weight(1f))
                ShareButton(
                    enabled = component.canSave,
                    onShare = onShare,
                    onCopy = onCopy,
                    onEdit = onEdit
                )
                GlassPanel(
                    radius = GlassNoir.TileRadius,
                    onClick = onZoom
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = GlassNoir.Touch)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ZoomIn,
                            contentDescription = stringResource(R.string.zoom),
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (imageCount > 1) {
                val uris = component.uris.orEmpty()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(
                            items = uris,
                            key = { index, uri -> "$index-$uri" }
                        ) { index, uri ->
                            SelectedThumbnail(
                                uri = uri,
                                index = index,
                                total = uris.size,
                                selected = component.selectedUri == uri,
                                onClick = { component.updateSelectedUri(uri) }
                            )
                        }
                    }
                    GlassPanel(
                        radius = GlassNoir.ActionRadius,
                        onClick = onRepick
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = GlassNoir.Touch)
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(R.string.change_preview),
                                color = MaterialTheme.colorScheme.primary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectedThumbnail(
    uri: Uri,
    index: Int,
    total: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(13.dp)
    Picture(
        model = uri,
        modifier = Modifier
            .size(53.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
                shape = shape
            )
            .selectable(
                selected = selected,
                role = Role.Tab,
                onClick = onClick
            ),
        contentDescription = stringResource(
            R.string.studio_compress_thumbnail,
            index + 1,
            total
        ),
        contentScale = ContentScale.Crop,
        size = 144,
        shimmerEnabled = false,
        showTransparencyChecker = false,
        crossfadeEnabled = false
    )
}

@Composable
private fun PreviewTab(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(GlassNoir.ActionRadius)
    val contentColor = when {
        selected -> Color.White
        enabled -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    }
    Box(
        modifier = modifier
            .heightIn(min = GlassNoir.Touch)
            .clip(shape)
            .background(
                if (selected) GlassNoir.Action
                else SolidColor(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f))
            )
            .border(
                width = 1.dp,
                color = if (selected) Color.Transparent else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                shape = shape
            )
            .selectable(
                selected = selected,
                enabled = enabled,
                role = Role.Tab,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = contentColor,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun OutputStats(component: WeightResizeComponent) {
    val originalSize = component.originalSize
    val output: OutputInfo? = component.actualOutput
    val hasTarget = if (component.handMode) {
        component.maxBytes > 0L
    } else {
        component.presetSelected > 0
    }
    val originalValue = if (originalSize > 0L) {
        humanFileSize(originalSize)
    } else {
        stringResource(R.string.studio_compress_unavailable)
    }
    val originalDetail = component.bitmap?.let { image ->
        component.originalFormat?.let { format ->
            stringResource(
                R.string.studio_compress_px_format,
                image.width,
                image.height,
                format.title
            )
        } ?: stringResource(R.string.studio_compress_px, image.width, image.height)
    } ?: stringResource(R.string.studio_compress_dimensions_unknown)

    val outputValue = when {
        component.isOutputCalculating -> stringResource(R.string.studio_compress_calculating)
        output != null -> humanFileSize(output.bytes)
        !hasTarget -> stringResource(R.string.studio_compress_set_target)
        else -> stringResource(R.string.studio_compress_no_output)
    }
    val outputDetail = if (output != null) {
        stringResource(
            R.string.studio_compress_px_format,
            output.width,
            output.height,
            output.format.title
        )
    } else {
        component.imageFormat.title
    }
    val savings = if (
        output != null && originalSize > 0L && output.bytes < originalSize
    ) {
        val percent = ((originalSize - output.bytes) * 100.0 / originalSize).roundToInt()
        if (percent > 0) stringResource(R.string.studio_compress_smaller, percent) else null
    } else {
        null
    }

    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth < 300.dp || fontScale >= 1.5f) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(GlassNoir.Gap)
            ) {
                OutputStatCard(
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(R.string.studio_compress_original_size),
                    value = originalValue,
                    detail = originalDetail
                )
                OutputStatCard(
                    modifier = Modifier.fillMaxWidth(),
                    label = stringResource(R.string.studio_compress_actual_output),
                    value = outputValue,
                    detail = outputDetail,
                    highlight = savings
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(GlassNoir.Gap)
            ) {
                OutputStatCard(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.studio_compress_original_size),
                    value = originalValue,
                    detail = originalDetail
                )
                OutputStatCard(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.studio_compress_actual_output),
                    value = outputValue,
                    detail = outputDetail,
                    highlight = savings
                )
            }
        }
    }
}

@Composable
private fun OutputStatCard(
    modifier: Modifier,
    label: String,
    value: String,
    detail: String,
    highlight: String? = null
) {
    GlassPanel(
        modifier = modifier.semantics(mergeDescendants = true) {},
        radius = 16.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                fontSize = 22.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = detail,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (highlight != null) {
                Text(
                    text = highlight,
                    fontSize = 12.sp,
                    lineHeight = 15.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun OutputSettings(component: WeightResizeComponent) {
    GlassPanel(
        modifier = Modifier.fillMaxWidth(),
        radius = GlassNoir.TileRadius
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.studio_compress_output_settings),
                fontSize = 19.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Bold
            )

            ImageFormatSelector(
                value = component.imageFormat,
                onValueChange = component::setImageFormat,
                entries = remember {
                    ImageFormatGroup.entries
                        .minus(ImageFormatGroup.Png)
                        .plus(
                            ImageFormatGroup.Custom(
                                title = ImageFormat.Png.Lossless.title,
                                formats = listOf(
                                    ImageFormat.Png.Lossless
                                )
                            )
                        )
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TargetModeTab(
                    label = stringResource(R.string.studio_compress_target_bytes),
                    selected = component.handMode,
                    onClick = {
                        if (!component.handMode) component.updateHandMode()
                    },
                    modifier = Modifier.weight(1f)
                )
                TargetModeTab(
                    label = stringResource(R.string.studio_compress_target_percent),
                    selected = !component.handMode,
                    onClick = {
                        if (component.handMode) component.updateHandMode()
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            if (component.handMode) {
                RoundedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = component.bitmap != null,
                    value = (component.maxBytes / 1024).toString()
                        .takeIf { it != "0" } ?: "",
                    onValueChange = {
                        component.updateMaxBytes(
                            it.restrict(1_000_000)
                        )
                    },
                    shape = RoundedCornerShape(GlassNoir.ActionRadius),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number
                    ),
                    label = stringResource(R.string.max_bytes)
                )
                Text(
                    text = stringResource(R.string.studio_compress_kb_note),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                PresetSelector(
                    value = component.presetSelected.takeIf { it > 0 }?.let {
                        Preset.Percentage(it)
                    } ?: Preset.None,
                    includeTelegramOption = false,
                    onValueChange = component::selectPreset,
                    isBytesResize = true
                )
            }

            ImageFormatAlert(
                format = component.imageFormat,
                modifier = Modifier.fillMaxWidth()
            )

            PreferenceRowSwitch(
                title = stringResource(R.string.save_if_smaller),
                subtitle = stringResource(R.string.save_if_smaller_sub),
                checked = component.saveIfSmaller,
                onClick = component::setSaveIfSmaller,
                startIcon = Icons.Outlined.PhotoSizeSelectSmall,
                shape = ShapeDefaults.extraLarge,
            )

            SaveExifWidget(
                imageFormat = component.imageFormat,
                checked = component.keepExif,
                onCheckedChange = component::setKeepExif
            )

            ScaleModeSelector(
                value = component.imageScaleMode,
                onValueChange = component::setImageScaleMode
            )

            Text(
                text = stringResource(R.string.studio_compress_note),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TargetModeTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(GlassNoir.ActionRadius)
    Box(
        modifier = modifier
            .heightIn(min = GlassNoir.Touch)
            .clip(shape)
            .background(
                if (selected) GlassNoir.Action
                else SolidColor(MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f))
            )
            .border(
                width = 1.dp,
                color = if (selected) Color.Transparent else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                shape = shape
            )
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CompressBottomBar(
    canSave: Boolean,
    isSaving: Boolean,
    hasMultipleImages: Boolean,
    onSave: () -> Unit,
    onSaveLongClick: () -> Unit,
    onPick: () -> Unit,
    onPickLongClick: () -> Unit
) {
    val shape = RoundedCornerShape(
        topStart = GlassNoir.NavigationRadius,
        topEnd = GlassNoir.NavigationRadius
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(GlassNoir.brush(GlassSurface.Navigation))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline,
                shape = shape
            )
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BarActionButton(
                modifier = Modifier.weight(if (canSave) 0.85f else 1f),
                label = stringResource(
                    if (hasMultipleImages) R.string.studio_compress_change_images
                    else R.string.studio_compress_pick_images
                ),
                icon = Icons.Rounded.AddPhotoAlt,
                primary = false,
                enabled = !isSaving,
                onClick = onPick,
                onLongClick = onPickLongClick,
                onLongClickLabel = stringResource(R.string.studio_compress_pick_multiple)
            )
            if (canSave) {
                BarActionButton(
                    modifier = Modifier.weight(1.2f),
                    label = stringResource(R.string.studio_compress_save_output),
                    icon = Icons.Rounded.Save,
                    primary = true,
                    enabled = !isSaving,
                    onClick = onSave,
                    onLongClick = onSaveLongClick,
                    onLongClickLabel = stringResource(R.string.studio_compress_save_folder)
                )
            }
        }
    }
}

@Composable
private fun BarActionButton(
    modifier: Modifier,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    primary: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onLongClickLabel: String
) {
    val shape = RoundedCornerShape(GlassNoir.ActionRadius)
    val contentColor = when {
        primary -> Color.White
        enabled -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    }
    Box(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(shape)
            .background(
                if (primary) GlassNoir.Action
                else SolidColor(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f))
            )
            .border(
                width = 1.dp,
                color = if (primary) Color.Transparent else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                shape = shape
            )
            .combinedClickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
                onLongClick = onLongClick,
                onLongClickLabel = onLongClickLabel
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = contentColor
            )
            Text(
                text = label,
                color = contentColor,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
