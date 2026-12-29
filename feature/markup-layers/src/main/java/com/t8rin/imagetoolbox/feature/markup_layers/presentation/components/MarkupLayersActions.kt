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

package com.t8rin.imagetoolbox.feature.markup_layers.presentation.components

import com.t8rin.imagetoolbox.core.resources.R

import androidx.compose.ui.res.stringResource

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.vector.ImageVector
import com.t8rin.imagetoolbox.core.resources.icons.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.emoji.Emoji
import com.t8rin.imagetoolbox.core.resources.icons.AddSticky
import com.t8rin.imagetoolbox.core.resources.icons.EmojiSticky
import com.t8rin.imagetoolbox.core.resources.icons.ImageSticky
import com.t8rin.imagetoolbox.core.resources.icons.Layers
import com.t8rin.imagetoolbox.core.resources.icons.Redo
import com.t8rin.imagetoolbox.core.resources.icons.StarSticky
import com.t8rin.imagetoolbox.core.resources.icons.TextSticky
import com.t8rin.imagetoolbox.core.resources.icons.Undo
import com.t8rin.imagetoolbox.core.ui.theme.takeColorFromScheme
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.utils.helper.isPortraitOrientationAsState
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.EnhancedIconButton
import com.t8rin.imagetoolbox.core.ui.widget.enhanced.enhancedHorizontalScroll
import com.t8rin.imagetoolbox.core.ui.widget.modifier.ShapeDefaults
import com.t8rin.imagetoolbox.core.ui.widget.modifier.container
import com.t8rin.imagetoolbox.core.ui.widget.modifier.fadingEdges
import com.t8rin.imagetoolbox.core.ui.widget.sheets.EmojiSelectionSheet
import com.t8rin.imagetoolbox.feature.markup_layers.domain.LayerType
import com.t8rin.imagetoolbox.feature.markup_layers.domain.withPreferredInitialGeometryFor
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.components.model.UiMarkupLayer
import com.t8rin.imagetoolbox.feature.markup_layers.presentation.screenLogic.MarkupLayersComponent

@Composable
internal fun MarkupLayersActions(
    component: MarkupLayersComponent,
    showLayersSelection: Boolean,
    onToggleLayersSection: () -> Unit,
    onToggleLayersSectionQuick: () -> Unit
) {
    val layerImagePicker = rememberImagePicker { uri: Uri ->
        component.addLayer(
            UiMarkupLayer(
                type = LayerType.Picture.Image(uri)
            )
        )
    }
    var showTextEnteringDialog by rememberSaveable {
        mutableStateOf(false)
    }
    var showEmojiPicker by rememberSaveable {
        mutableStateOf(false)
    }
    var showShapePicker by rememberSaveable {
        mutableStateOf(false)
    }

    var showAddMenu by rememberSaveable { mutableStateOf(false) }
    val state = rememberScrollState()
    val canDuplicate = component.layers.any { it.state.isActive && !it.isBackground && !it.isLocked } && !component.isGroupingSelectionMode
    Row(
        modifier = Modifier.fadingEdges(state).enhancedHorizontalScroll(state).padding(bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LayerStudioAction(
            icon = Icons.Rounded.Layers,
            label = stringResource(R.string.studio_markup_layers),
            selected = showLayersSelection,
            enabled = component.layers.isNotEmpty(),
            onClick = onToggleLayersSection,
            onLongClick = onToggleLayersSectionQuick
        )
        Box {
            LayerStudioAction(
                icon = Icons.Outlined.AddSticky,
                label = stringResource(R.string.add),
                description = stringResource(R.string.studio_markup_add_layer),
                selected = showAddMenu,
                onClick = { showAddMenu = true }
            )
            DropdownMenu(expanded = showAddMenu, onDismissRequest = { showAddMenu = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.studio_markup_add_text)) },
                    leadingIcon = { Icon(Icons.Outlined.TextSticky, contentDescription = null) },
                    onClick = { showAddMenu = false; showTextEnteringDialog = true }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.studio_markup_add_photo)) },
                    leadingIcon = { Icon(Icons.Outlined.ImageSticky, contentDescription = null) },
                    onClick = { showAddMenu = false; layerImagePicker.pickImage() }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.studio_markup_add_shape)) },
                    leadingIcon = { Icon(Icons.Outlined.StarSticky, contentDescription = null) },
                    onClick = { showAddMenu = false; showShapePicker = true }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.studio_markup_add_sticker)) },
                    leadingIcon = { Icon(Icons.Outlined.EmojiSticky, contentDescription = null) },
                    onClick = { showAddMenu = false; showEmojiPicker = true }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.studio_markup_duplicate_offset)) },
                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                    enabled = canDuplicate,
                    onClick = { showAddMenu = false; component.duplicateActiveLayerWithOffset() }
                )
            }
        }
        LayerStudioAction(
            icon = Icons.Rounded.ContentCopy,
            label = stringResource(R.string.studio_markup_duplicate),
            description = stringResource(R.string.studio_markup_duplicate_offset),
            enabled = canDuplicate,
            onClick = component::duplicateActiveLayerWithOffset
        )
        val isPortrait by isPortraitOrientationAsState()
        if (isPortrait) {
            Spacer(Modifier.width(6.dp))
            MarkupLayersUndoRedo(component = component, color = MaterialTheme.colorScheme.surface, removePadding = true)
        }
    }

    EmojiSelectionSheet(
        selectedEmojiIndex = null,
        onEmojiPicked = {
            component.addLayer(
                UiMarkupLayer(
                    type = LayerType.Picture.Sticker(Emoji.allIcons[it])
                )
            )
            showEmojiPicker = false
        },
        visible = showEmojiPicker,
        onDismiss = {
            showEmojiPicker = false
        },
        icon = Icons.Outlined.EmojiSticky,
        useAnimatedEmojis = false
    )

    AddShapeLayerDialog(
        visible = showShapePicker,
        onDismiss = {
            showShapePicker = false
        },
        onShapePicked = { mode ->
            component.addLayer(
                UiMarkupLayer(
                    type = LayerType.Shape.Default.withPreferredInitialGeometryFor(mode)
                )
            )
            showShapePicker = false
        }
    )

    AddTextLayerDialog(
        visible = showTextEnteringDialog,
        onDismiss = { showTextEnteringDialog = false },
        onAddLayer = component::addLayer
    )
}

@Composable
private fun LayerStudioAction(
    icon: ImageVector,
    label: String,
    description: String = label,
    selected: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    EnhancedIconButton(
        onClick = onClick,
        onLongClick = onLongClick,
        enabled = enabled,
        modifier = Modifier.size(width = 62.dp, height = 50.dp),
        shape = MaterialTheme.shapes.medium,
        containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = description, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

@Composable
internal fun MarkupLayersUndoRedo(
    component: MarkupLayersComponent,
    color: Color,
    removePadding: Boolean
) {
    Row(
        modifier = Modifier.container(
            shape = ShapeDefaults.circle,
            color = color,
            resultPadding = if (removePadding) 0.dp else 4.dp
        )
    ) {
        EnhancedIconButton(
            onClick = component::undo,
            enabled = component.canUndo
        ) {
            Icon(
                imageVector = Icons.Rounded.Undo,
                contentDescription = stringResource(R.string.studio_a11y_undo)
            )
        }
        EnhancedIconButton(
            onClick = component::redo,
            enabled = component.canRedo
        ) {
            Icon(
                imageVector = Icons.Rounded.Redo,
                contentDescription = stringResource(R.string.studio_a11y_redo)
            )
        }
    }
}
