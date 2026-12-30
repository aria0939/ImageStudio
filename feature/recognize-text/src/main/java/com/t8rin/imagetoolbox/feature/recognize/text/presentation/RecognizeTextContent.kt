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

package com.t8rin.imagetoolbox.feature.recognize.text.presentation

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Save
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFileCreator
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.safeAspectRatio
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoirTheme
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface
import com.t8rin.imagetoolbox.core.ui.theme.StudioJellyGrid
import com.t8rin.imagetoolbox.core.ui.theme.StudioProcessingWorkspace
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ShareButton
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ZoomButton
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.image.AutoFilePicker
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.core.ui.widget.image.UrisPreview
import com.t8rin.imagetoolbox.core.ui.widget.image.urisPreview
import com.t8rin.imagetoolbox.core.ui.widget.modifier.animateContentSizeNoClip
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ZoomModalSheet
import com.t8rin.imagetoolbox.core.ui.widget.text.TopAppBarTitle
import com.t8rin.imagetoolbox.core.ui.widget.utils.AutoContentBasedColors
import com.t8rin.imagetoolbox.feature.recognize.text.presentation.components.OCRImageTextSheet
import com.t8rin.imagetoolbox.feature.recognize.text.presentation.components.RecognizeTextButtons
import com.t8rin.imagetoolbox.feature.recognize.text.presentation.components.RecognizeTextControls
import com.t8rin.imagetoolbox.feature.recognize.text.presentation.components.RecognizeTextDownloadDataDialog
import com.t8rin.imagetoolbox.feature.recognize.text.presentation.components.RecognizeTextNoDataControls
import com.t8rin.imagetoolbox.feature.recognize.text.presentation.screenLogic.RecognizeTextComponent
import com.t8rin.imagetoolbox.feature.single_edit.presentation.components.CropEditOption


@Composable
fun RecognizeTextContent(
    component: RecognizeTextComponent
) = GlassNoirTheme {
    val type = component.type
    val isExtraction = type is Screen.RecognizeText.Type.Extraction

    val isHaveText = component.editedText.orEmpty().isNotEmpty()

    AutoContentBasedColors(
        model = (type as? Screen.RecognizeText.Type.Extraction)?.uri
    )

    LaunchedEffect(component.previewBitmap, component.filtersAdded) {
        if (component.previewBitmap != null) component.startRecognition()
    }

    val multipleImagePicker = rememberImagePicker { uris: List<Uri> ->
        when {
            isExtraction || (uris.size == 1) -> {
                component.updateType(
                    type = Screen.RecognizeText.Type.Extraction(uris.firstOrNull())
                )
            }

            type is Screen.RecognizeText.Type.WriteToFile -> {
                component.updateType(
                    type = Screen.RecognizeText.Type.WriteToFile(uris)
                )
            }

            type is Screen.RecognizeText.Type.WriteToMetadata -> {
                component.updateType(
                    type = Screen.RecognizeText.Type.WriteToMetadata(uris)
                )
            }

            type is Screen.RecognizeText.Type.WriteToSearchablePdf -> {
                component.updateType(
                    type = Screen.RecognizeText.Type.WriteToSearchablePdf(uris)
                )
            }

            type == null -> {
                component.showSelectionTypeSheet(uris)
            }
        }
    }

    val addImagesImagePicker = rememberImagePicker { uris: List<Uri> ->
        when (type) {
            is Screen.RecognizeText.Type.WriteToFile -> {
                component.updateType(
                    type = Screen.RecognizeText.Type.WriteToFile(
                        type.uris?.plus(uris)?.distinct()
                    )
                )
            }

            is Screen.RecognizeText.Type.WriteToMetadata -> {
                component.updateType(
                    type = Screen.RecognizeText.Type.WriteToMetadata(
                        type.uris?.plus(uris)?.distinct()
                    )
                )
            }

            is Screen.RecognizeText.Type.WriteToSearchablePdf -> {
                component.updateType(
                    type = Screen.RecognizeText.Type.WriteToSearchablePdf(
                        type.uris?.plus(uris)?.distinct()
                    )
                )
            }

            else -> Unit
        }
    }

    AutoFilePicker(
        onAutoPick = multipleImagePicker::pickImage,
        isPickedAlready = component.initialType != null
    )

    val isPortrait by isPortraitOrientationAsState()

    val saveLauncher = rememberFileCreator(
        mimeType = MimeType.Txt,
        onSuccess = component::saveContentToTxt
    )

    val imageTextPreview = component.imageTextPreview
    var showImageText by remember(imageTextPreview) { mutableStateOf(false) }

    val originalImage = component.originalImage
    var showCropper by rememberSaveable(originalImage?.uri) { mutableStateOf(false) }

    val sections = if (isExtraction) listOf(
        R.string.studio_ocr_image, R.string.studio_ocr_engine, R.string.studio_ocr_text
    ) else listOf(R.string.studio_ocr_image, R.string.studio_ocr_engine)
    var selectedSection by rememberSaveable(isExtraction) { mutableStateOf(if (isExtraction) 2 else 1) }

    StudioProcessingWorkspace(
        workspaceTitle = stringResource(R.string.studio_ocr_title),
        jellyFocus = true,
        controlsKey = selectedSection,
        previewFraction = .22f,
        previewMaxHeight = 210.dp,
        isLoading = component.isImageLoading,
        underTopAppBarContent = {},
        controlsNavigation = {
            GlassPanel(Modifier.fillMaxWidth(), radius = 14.dp, surface = GlassSurface.Navigation) {
                StudioJellyGrid(
                    labels = sections.map { stringResource(it) },
                    selectedIndex = selectedSection.coerceIn(sections.indices),
                    columns = sections.size,
                    onSelect = { selectedSection = it },
                    modifier = Modifier.padding(4.dp)
                )
            }
        },
        shouldDisableBackHandler = true,
        title = {
            AnimatedContent(
                targetState = component.recognitionData to type
            ) { [data, type] ->
                TopAppBarTitle(
                    title = if (data?.accuracy == null) {
                        when (type) {
                            null -> stringResource(R.string.recognize_text)
                            else -> stringResource(type.title)
                        }
                    } else {
                        stringResource(
                            R.string.accuracy,
                            data.accuracy
                        )
                    },
                    input = type,
                    isLoading = component.isTextLoading,
                    size = null
                )
            }
        },
        onGoBack = component.onGoBack,
        topAppBarPersistentActions = {
            if (type == null) TopAppBarEmoji()

            if (type is Screen.RecognizeText.Type.Extraction) {
                var showZoomSheet by rememberSaveable { mutableStateOf(false) }

                ZoomButton(
                    onClick = { showZoomSheet = true },
                    visible = true
                )
                ZoomModalSheet(
                    data = type.uri,
                    visible = showZoomSheet,
                    onDismiss = {
                        showZoomSheet = false
                    },
                    transformations = component.getTransformations()
                )
            }
        },
        actions = {
            ShareButton(
                onShare = {
                    if (isExtraction) {
                        component.shareEditedText()
                    } else {
                        component.shareData()
                    }
                },
                enabled = isHaveText || !isExtraction
            )
            if (isExtraction) {
                EnhancedIconButton(
                    onClick = {
                        saveLauncher.make(component.generateTextFilename())
                    },
                    enabled = isHaveText && !component.isTextLoading
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Save,
                        contentDescription = stringResource(R.string.studio_ocr_save_txt)
                    )
                }
            }
        },
        imagePreview = {
            if (isExtraction) {
                GlassPanel(Modifier.fillMaxSize(), radius = 18.dp) {
                    Picture(
                        model = component.previewBitmap,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(6.dp),
                        transformations = component.getTransformations(),
                        shape = MaterialTheme.shapes.medium,
                        isLoadingFromDifferentPlace = component.isImageLoading
                    )
                }
            } else {
                UrisPreview(
                    modifier = Modifier.urisPreview(isPortrait = isPortrait),
                    uris = component.uris,
                    isPortrait = true,
                    onRemoveUri = component::removeUri,
                    onAddUris = addImagesImagePicker::pickImage
                )
            }
        },
        controls = {
            RecognizeTextControls(
                component = component,
                section = selectedSection,
                onShowCropper = { showCropper = true },
                onShowImageText = if (imageTextPreview != null) {
                    { showImageText = true }
                } else null
            )
        },
        buttons = { actions ->
            RecognizeTextButtons(
                component = component,
                multipleImagePicker = multipleImagePicker,
                actions = actions
            )
        },
        noDataControls = {
            Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
                RecognizeTextNoDataControls(component)
            }
        },
        canShowScreenData = type != null
    )

    if (imageTextPreview != null) {
        OCRImageTextSheet(
            bitmap = imageTextPreview.bitmap,
            hocr = imageTextPreview.hocr,
            visible = showImageText,
            onDismiss = { showImageText = false }
        )
    }

    RecognizeTextDownloadDataDialog(component)

    LoadingDialog(
        visible = component.isExporting || component.isSaving,
        done = component.done,
        left = component.left,
        onCancelLoading = component::cancelSaving,
        canCancel = component.isSaving
    )


    originalImage?.let { image ->
        CropEditOption(
            visible = showCropper,
            onDismiss = { showCropper = false },
            useScaffold = isPortrait,
            bitmap = null,
            imageUri = image.uri,
            imageSize = image.size.run { IntSize(width, height) },
            onGetImageUri = component::updateImageUriAfterEditing,
            cropProperties = component.cropProperties,
            setCropAspectRatio = component::setCropAspectRatio,
            setCropMask = component::setCropMask,
            selectedAspectRatio = component.selectedAspectRatio,
            loadImage = component::loadImage,
            loadImagePreview = component::loadImagePreview
        )
    }
}
