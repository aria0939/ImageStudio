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

package com.t8rin.imagetoolbox.feature.delete_exif.presentation


import android.net.Uri
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoirTheme
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface
import com.t8rin.imagetoolbox.core.ui.theme.StudioJellyGrid
import com.t8rin.imagetoolbox.core.ui.theme.StudioProcessingWorkspace
import com.t8rin.imagetoolbox.core.ui.theme.StudioProcessingActions
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButton
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.Exif
import com.t8rin.imagetoolbox.core.resources.icons.MiniEdit
import com.t8rin.imagetoolbox.core.resources.icons.WandStars
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.Clipboard
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.localizedName
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.rememberFileSize
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.widget.AdaptiveLayoutScreen
import com.t8rin.imagetoolbox.core.ui.widget.buttons.BottomButtonsBlock
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ShareButton
import com.t8rin.imagetoolbox.core.ui.widget.buttons.ZoomButton
import com.t8rin.imagetoolbox.core.ui.widget.controls.selection.DataSelector
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.ExitWithoutSavingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.LoadingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeImagePickingDialog
import com.t8rin.imagetoolbox.core.ui.widget.dialogs.OneTimeSaveLocationSelectionDialog
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedButtonGroup
import com.t8rin.imagetoolbox.core.ui.widget.image.AutoFilePicker
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageContainer
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageCounter
import com.t8rin.imagetoolbox.core.ui.widget.image.ImageNotPickedWidget
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.detectSwipes
import com.t8rin.imagetoolbox.core.ui.widget.other.TopAppBarEmoji
import com.t8rin.imagetoolbox.core.ui.widget.preferences.PreferenceItem
import com.t8rin.imagetoolbox.core.ui.widget.sheets.AddExifSheet
import com.t8rin.imagetoolbox.core.ui.widget.sheets.PickImageFromUrisSheet
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ProcessImagesPreferenceSheet
import com.t8rin.imagetoolbox.core.ui.widget.sheets.ZoomModalSheet
import com.t8rin.imagetoolbox.core.ui.widget.text.TopAppBarTitle
import com.t8rin.imagetoolbox.core.ui.widget.utils.AutoContentBasedColors
import com.t8rin.imagetoolbox.core.utils.appContext
import com.t8rin.imagetoolbox.feature.delete_exif.domain.model.ExifRemovalPreset
import com.t8rin.imagetoolbox.feature.delete_exif.presentation.components.ExifReplacementControls
import com.t8rin.imagetoolbox.feature.delete_exif.presentation.screenLogic.DeleteExifComponent

@Composable
fun DeleteExifContent(
    component: DeleteExifComponent
) = GlassNoirTheme {
    AutoContentBasedColors(component.bitmap)

    val imagePicker = rememberImagePicker { uris: List<Uri> ->
        component.updateUris(
            uris = uris
        )
    }

    val pickImage = imagePicker::pickImage

    AutoFilePicker(
        onAutoPick = pickImage,
        isPickedAlready = !component.initialUris.isNullOrEmpty()
    )

    var showExitDialog by rememberSaveable { mutableStateOf(false) }

    val saveBitmaps: (oneTimeSaveLocationUri: String?) -> Unit = {
        component.saveBitmaps(
            oneTimeSaveLocationUri = it
        )
    }

    var showPickImageFromUrisSheet by rememberSaveable { mutableStateOf(false) }

    val isPortrait by isPortraitOrientationAsState()

    var showZoomSheet by rememberSaveable { mutableStateOf(false) }

    var showExifSelection by rememberSaveable {
        mutableStateOf(false)
    }

    ZoomModalSheet(
        data = component.previewBitmap,
        visible = showZoomSheet,
        onDismiss = {
            showZoomSheet = false
        }
    )

    var review by rememberSaveable { mutableStateOf(false) }
    val presets = remember { ExifRemovalPreset.entries.filterNot { it == ExifRemovalPreset.Custom } }
    StudioProcessingWorkspace(
        workspaceTitle = stringResource(R.string.studio_privacy_title),
        jellyFocus = true,
        controlsKey = component.replaceExif to review,
        previewFraction = .22f,
        previewMaxHeight = 220.dp,
        underTopAppBarContent = {},
        controlsNavigation = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                GlassPanel(Modifier.fillMaxWidth(), radius = 14.dp, surface = GlassSurface.Navigation) {
                    StudioJellyGrid(
                        labels = listOf(stringResource(R.string.delete_exif), stringResource(R.string.replace_exif)),
                        selectedIndex = if (component.replaceExif) 1 else 0,
                        columns = 2,
                        onSelect = { component.setReplaceExif(it == 1) },
                        modifier = Modifier.padding(4.dp)
                    )
                }
                if (!component.replaceExif) GlassPanel(Modifier.fillMaxWidth(), radius = 14.dp, surface = GlassSurface.Navigation) {
                    StudioJellyGrid(
                        labels = listOf(stringResource(R.string.studio_privacy_plan), stringResource(R.string.studio_privacy_review)),
                        selectedIndex = if (review) 1 else 0,
                        columns = 2,
                        onSelect = { review = it == 1 },
                        modifier = Modifier.padding(4.dp)
                    )
                }
            }
        },
        isLoading = component.isImageLoading,
        shouldDisableBackHandler = !component.haveChanges,
        title = {
            TopAppBarTitle(
                title = stringResource(
                    if (component.replaceExif) R.string.replace_exif else R.string.delete_exif
                ),
                input = component.bitmap,
                isLoading = component.isImageLoading,
                size = rememberFileSize(component.selectedUri)
            )
        },
        onGoBack = {
            if (component.uris?.isNotEmpty() == true) showExitDialog = true
            else component.onGoBack()
        },
        actions = {
            if (component.previewBitmap != null) {
                var editSheetData by remember {
                    mutableStateOf(listOf<Uri>())
                }
                ShareButton(
                    enabled = component.canSave,
                    onShare = component::shareBitmaps,
                    onCopy = {
                        component.cacheCurrentImage(Clipboard::copy)
                    },
                    onEdit = {
                        component.cacheImages {
                            editSheetData = it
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
            }
            ZoomButton(
                onClick = { showZoomSheet = true },
                visible = component.bitmap != null,
            )
        },
        topAppBarPersistentActions = {
            if (component.bitmap == null) {
                TopAppBarEmoji()
            }
        },
        imagePreview = {
            GlassPanel(Modifier.fillMaxSize(), radius = 18.dp) {
            ImageContainer(
                modifier = Modifier.fillMaxSize().padding(6.dp)
                    .detectSwipes(
                        onSwipeRight = component::selectLeftUri,
                        onSwipeLeft = component::selectRightUri
                    ),
                imageInside = isPortrait,
                showOriginal = false,
                previewBitmap = component.previewBitmap,
                originalBitmap = component.bitmap,
                isLoading = component.isImageLoading,
                shouldShowPreview = true
            )
            }
        },
        controls = {
            ImageCounter(
                imageCount = component.uris?.size?.takeIf { it > 1 },
                onRepick = {
                    showPickImageFromUrisSheet = true
                }
            )
            val present = component.presentTags
            val affected = component.affectedTags
            val photoCount = component.uris.orEmpty().size
            val current = component.uris.orEmpty().indexOf(component.selectedUri).coerceAtLeast(0) + 1
            if (component.replaceExif) {
                GlassPanel(Modifier.fillMaxWidth(), radius = 16.dp) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(R.string.studio_privacy_replace_heading), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.studio_privacy_photo, current, photoCount), style = MaterialTheme.typography.labelMedium)
                        Text(stringResource(R.string.studio_privacy_replace_tip), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                ExifReplacementControls(component)
            } else if (review) {
                GlassPanel(Modifier.fillMaxWidth(), radius = 16.dp) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.studio_privacy_audit_heading), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.studio_privacy_photo, current, photoCount), style = MaterialTheme.typography.labelMedium)
                        if (present != null && affected != null) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(Modifier.weight(1f)) {
                                    Text(affected.size.toString(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text(stringResource(R.string.studio_privacy_remove_count, affected.size), style = MaterialTheme.typography.labelMedium)
                                }
                                Column(Modifier.weight(1f)) {
                                    Text((present.size - affected.size).toString(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                    Text(stringResource(R.string.studio_privacy_keep_count, present.size - affected.size), style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            Text(stringResource(R.string.studio_privacy_audit_tip), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (present.isEmpty()) Text(stringResource(R.string.studio_privacy_no_tags), style = MaterialTheme.typography.bodyMedium)
                            present.sortedBy { it !in affected }.forEach { tag ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(tag.localizedName, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    Text(stringResource(if (tag in affected) R.string.studio_privacy_will_remove else R.string.studio_privacy_will_keep),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (tag in affected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        } else {
                            Text(stringResource(R.string.studio_privacy_unknown), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            } else {
                GlassPanel(Modifier.fillMaxWidth(), radius = 16.dp) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.studio_privacy_plan_heading), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.studio_privacy_photo, current, photoCount), style = MaterialTheme.typography.labelMedium)
                        Text(stringResource(R.string.exif_removal_preset), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        StudioJellyGrid(
                            labels = presets.map { stringResource(it.titleRes()) },
                            selectedIndex = presets.indexOf(component.removalPreset),
                            columns = 2,
                            onSelect = { component.setRemovalPreset(presets[it]) }
                        )
                        Text(
                            if (component.removalPreset == ExifRemovalPreset.Custom && component.selectedTags.isEmpty())
                                stringResource(R.string.studio_privacy_empty_selection)
                            else if (affected != null) stringResource(R.string.studio_privacy_remove_count, affected.size)
                            else stringResource(R.string.studio_privacy_unknown),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        EnhancedButton(
                            onClick = { showExifSelection = true },
                            modifier = Modifier.fillMaxWidth(),
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ) { Text(stringResource(R.string.tags_to_remove)) }
                    }
                }
            }
        },
        buttons = { actions ->
            var showFolderSelectionDialog by rememberSaveable {
                mutableStateOf(false)
            }
            var showOneTimeImagePickingDialog by rememberSaveable {
                mutableStateOf(false)
            }
            StudioProcessingActions(
                primaryButtonText = stringResource(R.string.studio_privacy_save_copies),
                roundedSave = true,
                isNoData = component.uris.isNullOrEmpty(),
                isPrimaryButtonEnabled = component.canSave && !component.isSaving && !component.isImageLoading,
                onSecondaryButtonClick = pickImage,
                onPrimaryButtonClick = {
                    saveBitmaps(null)
                },
                onPrimaryButtonLongClick = {
                    showFolderSelectionDialog = true
                },
                actions = { actions() },
                onSecondaryButtonLongClick = {
                    showOneTimeImagePickingDialog = true
                }
            )
            OneTimeSaveLocationSelectionDialog(
                visible = showFolderSelectionDialog,
                onDismiss = { showFolderSelectionDialog = false },
                onSaveRequest = saveBitmaps
            )
            OneTimeImagePickingDialog(
                onDismiss = { showOneTimeImagePickingDialog = false },
                picker = Picker.Multiple,
                imagePicker = imagePicker,
                visible = showOneTimeImagePickingDialog
            )
        },
        noDataControls = {
            ImageNotPickedWidget(workspaceEntry = true, onPickImage = pickImage)
        },
        canShowScreenData = !component.uris.isNullOrEmpty()
    )

    AddExifSheet(
        visible = showExifSelection,
        onDismiss = { showExifSelection = it },
        selectedTags = component.selectedTags,
        onTagSelected = component::addTag,
        isTagsRemovable = true
    )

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
        onUriRemoved = { uri ->
            component.updateUrisSilently(removedUri = uri)
        },
        columns = if (isPortrait) 2 else 4,
    )

    ExitWithoutSavingDialog(
        onExit = component.onGoBack,
        onDismiss = { showExitDialog = false },
        visible = showExitDialog
    )
}

private fun ExifRemovalPreset.titleRes(): Int = when (this) {
    ExifRemovalPreset.AllMetadata -> R.string.exif_preset_all_metadata
    ExifRemovalPreset.Privacy -> R.string.exif_preset_privacy
    ExifRemovalPreset.LocationOnly -> R.string.exif_preset_location_only
    ExifRemovalPreset.KeepDateAndCopyright -> R.string.exif_preset_keep_date_copyright
    ExifRemovalPreset.Custom -> R.string.custom
}
