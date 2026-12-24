/*
 * ImageToolbox is an image editor for android
 * Copyright (c) 2024 T8RIN (Malik Mukhametzyanov)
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

package com.t8rin.imagetoolbox.feature.media_picker.presentation.components

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.settings.presentation.model.PicturePickerMode
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.ImagePickerMode
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoirTheme
import com.t8rin.imagetoolbox.core.settings.presentation.model.toUiState
import com.t8rin.imagetoolbox.core.ui.utils.provider.ImageToolboxCompositionLocals
import com.t8rin.imagetoolbox.core.ui.utils.provider.LocalComponentActivity
import com.t8rin.imagetoolbox.feature.media_picker.domain.model.AllowedMedia
import com.t8rin.imagetoolbox.feature.media_picker.presentation.screenLogic.MediaPickerComponent

@Composable
internal fun MediaPickerRootContent(component: MediaPickerComponent) {
    val context = LocalComponentActivity.current

    ImageToolboxCompositionLocals(
        settingsState = component.settingsState.toUiState()
    ) {
        GlassNoirTheme {
            val allowed = context.intent.type.allowedMedia
            val multiple = context.intent.allowMultiple
            // Alternate Android sources remain explicit, including a permission-free
            // system picker when users decline the app's gallery permission.
            val preferred = LocalSettingsState.current.picturePickerMode
            val source = rememberImagePicker(
                mode = if (multiple) ImagePickerMode.PhotoPickerMultiple else ImagePickerMode.PhotoPickerSingle,
                imageExtension = (allowed as? AllowedMedia.Photos)?.ext ?: "*"
            ) { uris ->
                val selected = if (multiple) uris else uris.take(1)
                if (selected.isNotEmpty()) context.runOnUiThread { context.sendMediaAsResult(selected) }
            }
            var sourcesExpanded by rememberSaveable { mutableStateOf(false) }
            val allowedSources = if (allowed is AllowedMedia.Photos) {
                PicturePickerMode.entries.filter {
                    it != PicturePickerMode.Embedded &&
                        (!allowed.hasExtension || it == PicturePickerMode.GetContent || it == PicturePickerMode.Gallery)
                }.sortedBy { it != preferred }
            } else emptyList()
            MediaPickerRootContentEmbeddable(
                component = component,
                allowedMedia = allowed,
                allowMultiple = multiple,
                onPicked = context::sendMediaAsResult,
                onBack = context::finish,
                sourceAction = {
                    if (allowedSources.isNotEmpty()) Box {
                        TextButton(onClick = { sourcesExpanded = true },
                            modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(stringResource(R.string.studio_picker_sources))
                        }
                        DropdownMenu(expanded = sourcesExpanded, onDismissRequest = { sourcesExpanded = false }) {
                            allowedSources.forEach { option ->
                                DropdownMenuItem(
                                    leadingIcon = { Icon(option.icon, null) },
                                    text = { Text(stringResource(option.title)) },
                                    onClick = {
                                        sourcesExpanded = false
                                        source.pickImageWithMode(if (multiple) Picker.Multiple else Picker.Single, option)
                                    }
                                )
                            }
                        }
                    }
                }
            )
            ObserveColorSchemeExtra()
        }
    }
}

private val Intent.allowMultiple get() = getBooleanExtra(Intent.EXTRA_ALLOW_MULTIPLE, false)
private val String?.pickImage: Boolean get() = this?.startsWith("image") == true
private val String?.pickVideo: Boolean get() = this?.startsWith("video") == true
private val String?.allowedMedia: AllowedMedia
    get() = if (pickImage) AllowedMedia.Photos(this?.takeLastWhile { it != '/' })
    else if (pickVideo) AllowedMedia.Videos
    else AllowedMedia.Both