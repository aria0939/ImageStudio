package com.t8rin.imagetoolbox.core.ui.theme

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.border
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ArrowBack
import com.t8rin.imagetoolbox.core.ui.widget.modifier.clearFocusOnTap

/**
 * Native two-pane processing workbench: the image canvas is independent from the
 * scrollable controls, and the output actions remain accessible in either mode.
 */
@Composable
fun StudioProcessingWorkspace(
    workspaceTitle: String,
    title: @Composable () -> Unit,
    onGoBack: () -> Unit,
    shouldDisableBackHandler: Boolean,
    actions: @Composable RowScope.() -> Unit,
    topAppBarPersistentActions: @Composable RowScope.() -> Unit,
    imagePreview: @Composable () -> Unit,
    controls: @Composable ColumnScope.() -> Unit,
    buttons: @Composable (actions: @Composable RowScope.() -> Unit) -> Unit,
    noDataControls: @Composable () -> Unit,
    canShowScreenData: Boolean,
    underTopAppBarContent: @Composable ColumnScope.() -> Unit,
    isLoading: Boolean,
    controlsNavigation: (@Composable () -> Unit)? = null,
    jellyFocus: Boolean = false,
    controlsKey: Any? = null,
    previewFraction: Float = 0.30f,
    previewMaxHeight: Dp = 280.dp,
    clearFocusOnBackgroundTap: Boolean = true
) {
    var focusPreview by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = !shouldDisableBackHandler || focusPreview) {
        if (focusPreview) focusPreview = false else onGoBack()
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
        .windowInsetsPadding(WindowInsets.safeDrawing).imePadding().clearFocusOnTap(clearFocusOnBackgroundTap)
        .padding(horizontal = GlassNoir.CompactPadding)) {
        val wide = maxWidth >= 600.dp
        val compactHeight = maxHeight
        val keyboard = WindowInsets.ime.getBottom(LocalDensity.current) > 0
        val canvasHeight = (compactHeight * previewFraction).coerceIn(100.dp, previewMaxHeight)
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                GlassPanel(radius = GlassNoir.TileRadius) {
                    IconButton(onClick = onGoBack) { Icon(Icons.Rounded.ArrowBack, stringResource(R.string.exit)) }
                }
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(workspaceTitle, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    if (canShowScreenData) CompositionLocalProvider(LocalTextStyle provides MaterialTheme.typography.bodySmall) { title() }
                }
                topAppBarPersistentActions()
            }
            if (canShowScreenData) {
                if (wide) {
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.weight(1f).fillMaxWidth()) { imagePreview() }
                            if (compactHeight > 350.dp) underTopAppBarContent()
                        }
                        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            controlsNavigation?.invoke()
                            key(controlsKey) {
                                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)) { controls() }
                            }
                        }
                    }
                } else {
                    if (jellyFocus) StudioJellyGrid(
                        labels = listOf(stringResource(R.string.studio_processing_adjust), stringResource(R.string.studio_processing_canvas)),
                        selectedIndex = if (focusPreview) 1 else 0,
                        columns = 2,
                        onSelect = { focusPreview = it == 1 }
                    ) else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = !focusPreview, onClick = { focusPreview = false },
                            label = { Text(stringResource(R.string.studio_processing_adjust)) }, modifier = Modifier.weight(1f))
                        FilterChip(selected = focusPreview, onClick = { focusPreview = true },
                            label = { Text(stringResource(R.string.studio_processing_canvas)) }, modifier = Modifier.weight(1f))
                    }
                    if (focusPreview && !keyboard) {
                        Box(Modifier.weight(1f).fillMaxWidth()) { imagePreview() }
                        underTopAppBarContent()
                    } else {
                        if (!keyboard && compactHeight > 480.dp) Box(Modifier.fillMaxWidth().height(canvasHeight)) { imagePreview() }
                        controlsNavigation?.invoke()
                        key(controlsKey) {
                            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                controls()
                                underTopAppBarContent()
                            }
                        }
                    }
                }
            } else {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (isLoading) CircularProgressIndicator() else noDataControls()
                }
            }
            if (canShowScreenData || !isLoading) buttons(actions)
        }
    }
}

/** Persistent native actions with explicit alternate source and destination controls. */
@Composable
fun StudioProcessingActions(
    isNoData: Boolean,
    primaryButtonText: String,
    onSecondaryButtonClick: () -> Unit,
    onPrimaryButtonClick: () -> Unit,
    onPrimaryButtonLongClick: () -> Unit,
    onSecondaryButtonLongClick: () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    isPrimaryButtonVisible: Boolean = true,
    roundedSave: Boolean = false,
    isPrimaryButtonEnabled: Boolean = true,
    isSecondaryButtonVisible: Boolean = true,
    allowPrimaryOptions: Boolean = true
) {
    GlassPanel(Modifier.fillMaxWidth().padding(bottom = 4.dp), surface = GlassSurface.Navigation) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp)) {
            if (!isNoData) {
                // Each supplied tool action strip already has its own horizontal scroll.
                // Keep it width-bounded rather than nesting two scroll containers on the same axis.
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { actions() }
                    }
                    var showOptions by remember { mutableStateOf(false) }
                    if (isSecondaryButtonVisible || (isPrimaryButtonVisible && allowPrimaryOptions)) Box {
                        TextButton(onClick = { showOptions = true }) { Text(stringResource(R.string.studio_processing_options)) }
                        DropdownMenu(expanded = showOptions, onDismissRequest = { showOptions = false }) {
                            if (isSecondaryButtonVisible) DropdownMenuItem(text = { Text(stringResource(R.string.studio_editor_sources)) },
                                onClick = { showOptions = false; onSecondaryButtonLongClick() })
                            if (isPrimaryButtonVisible && allowPrimaryOptions) DropdownMenuItem(
                                text = { Text(stringResource(R.string.studio_editor_save_options)) },
                                onClick = { showOptions = false; onPrimaryButtonLongClick() })
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                if (isSecondaryButtonVisible) Box(Modifier.weight(1f).heightIn(min = GlassNoir.Touch)
                    .clip(RoundedCornerShape(GlassNoir.ActionRadius))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .combinedClickable(onClick = onSecondaryButtonClick, onLongClick = onSecondaryButtonLongClick,
                        onLongClickLabel = stringResource(R.string.studio_editor_sources), role = Role.Button)
                    .padding(8.dp), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.studio_choose_photos), fontWeight = FontWeight.SemiBold)
                }
                if (!isNoData && isPrimaryButtonVisible) {
                    val saveShape = RoundedCornerShape(if (roundedSave) 28.dp else GlassNoir.ActionRadius)
                    Box(Modifier.weight(1f).heightIn(min = GlassNoir.Touch)
                        .clip(saveShape)
                        .background(if (!isPrimaryButtonEnabled) Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surfaceVariant)) else if (roundedSave) Brush.horizontalGradient(listOf(Color(0xFF1767BF), Color(0xFF2342C8))) else GlassNoir.Action)
                        .then(if (roundedSave) Modifier.border(1.dp, Color(0xFF9CD9FF), saveShape) else Modifier)
                        .combinedClickable(enabled = isPrimaryButtonEnabled, onClick = onPrimaryButtonClick, onLongClick = if (allowPrimaryOptions) onPrimaryButtonLongClick else null,
                            onLongClickLabel = stringResource(R.string.studio_editor_save_options), role = Role.Button)
                        .padding(8.dp), contentAlignment = Alignment.Center) {
                        Text(primaryButtonText, fontWeight = FontWeight.Bold, color = if (isPrimaryButtonEnabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
