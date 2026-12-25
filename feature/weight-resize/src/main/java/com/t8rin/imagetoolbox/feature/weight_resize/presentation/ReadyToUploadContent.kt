package com.t8rin.imagetoolbox.feature.weight_resize.presentation

import com.t8rin.imagetoolbox.core.domain.utils.localizedFormatLabel

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.domain.utils.humanFileSize
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ArrowBack
import com.t8rin.imagetoolbox.core.resources.icons.AutoFixHigh
import com.t8rin.imagetoolbox.core.settings.presentation.model.PicturePickerMode
import com.t8rin.imagetoolbox.core.ui.widget.export.StudioExportFacts
import com.t8rin.imagetoolbox.core.ui.widget.export.StudioExportReview
import com.t8rin.imagetoolbox.core.ui.widget.export.studioExportBaseName
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoir
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoirTheme
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFileCreator
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.feature.weight_resize.domain.ReadyUploadFormat
import com.t8rin.imagetoolbox.feature.weight_resize.domain.ReadyUploadRequirements
import com.t8rin.imagetoolbox.feature.weight_resize.presentation.screenLogic.WeightResizeComponent
import com.t8rin.imagetoolbox.feature.weight_resize.presentation.screenLogic.WeightResizeComponent.ReadyStatus

@Composable
internal fun ReadyToUploadContent(component: WeightResizeComponent) = GlassNoirTheme {
    var width by rememberSaveable { mutableStateOf("1920") }
    var height by rememberSaveable { mutableStateOf("1920") }
    var size by rememberSaveable { mutableStateOf("500") }
    var format by rememberSaveable { mutableStateOf(ReadyUploadFormat.JPG) }
    val request = ReadyUploadRequirements(width.toIntOrNull() ?: 0, height.toIntOrNull() ?: 0,
        size.toIntOrNull() ?: 0, format)
    val status = component.readyStatus
    val isBusy = status == ReadyStatus.Working || status == ReadyStatus.Saving || status == ReadyStatus.NeedsNewFile
    val output = component.readyOutput?.takeIf { it.request == request }
    var showExit by rememberSaveable { mutableStateOf(false) }
    var review by rememberSaveable { mutableStateOf(false) }
    var originalPreview by rememberSaveable { mutableStateOf(false) }
    var filename by rememberSaveable { mutableStateOf("ImageStudio-ready") }
    val validFilename = studioExportBaseName(filename)
    LaunchedEffect(output, status) {
        if (output == null) review = false
        else if (status == ReadyStatus.Validated || status == ReadyStatus.Saved) {
            review = true
            originalPreview = false
        }
    }
    val chooseImage = rememberImagePicker(picker = Picker.Single) { uris: List<Uri> ->
        uris.firstOrNull()?.let(component::selectReadySource)
    }
    val creator = rememberFileCreator(
        mimeType = output?.request?.format?.engine?.mimeType ?: MimeType.Jpeg,
        onFailure = component::cancelReadyDestination,
        onSuccess = component::saveReadyDestination
    )
    val onBack: () -> Unit = {
        when {
            status == ReadyStatus.Working -> component.cancelReadyProcessing()
            isBusy -> Unit
            review -> review = false
            output != null && status != ReadyStatus.Saved -> showExit = true
            else -> component.onGoBack()
        }
    }
    BackHandler(onBack = onBack)

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
        .windowInsetsPadding(WindowInsets.safeDrawing).imePadding()
        .padding(horizontal = GlassNoir.ScreenPadding)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassPanel(radius = GlassNoir.TileRadius) {
                IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, stringResource(R.string.close)) }
            }
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.studio_ready_title), fontWeight = FontWeight.Bold, fontSize = 23.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !review, onClick = { review = false }, enabled = !isBusy,
                modifier = Modifier.weight(1f).heightIn(min = GlassNoir.Touch),
                label = { Text(stringResource(R.string.studio_ready_requirements)) })
            FilterChip(selected = review, onClick = { review = true }, enabled = output != null && !isBusy,
                modifier = Modifier.weight(1f).heightIn(min = GlassNoir.Touch),
                label = { Text(stringResource(R.string.studio_export_title)) })
        }
        // Distinct scroll states ensure the review starts at its top, not below the inputs.
        key(review) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!review) {
            GlassPanel(Modifier.fillMaxWidth(), surface = GlassSurface.Hero) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.AutoFixHigh, null, tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp))
                    Text(stringResource(R.string.studio_ready_subtitle), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.studio_ready_explain), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = { chooseImage.pickImageWithMode(Picker.Single, PicturePickerMode.SafeEmbedded) }, enabled = !isBusy, modifier = Modifier.fillMaxWidth().heightIn(min = GlassNoir.Touch)) {
                        Text(stringResource(if (component.readySource == null) R.string.studio_choose_photos else R.string.studio_ready_change_image))
                    }
                    if (component.readySource != null) {
                        Text(stringResource(R.string.studio_ready_image_selected), color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            GlassPanel(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.studio_ready_requirements), fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReadyField(width, R.string.studio_ready_max_width, !isBusy, Modifier.weight(1f)) {
                            width = it
                            component.invalidateReadyOutput()
                        }
                        ReadyField(height, R.string.studio_ready_max_height, !isBusy, Modifier.weight(1f)) {
                            height = it
                            component.invalidateReadyOutput()
                        }
                    }
                    ReadyField(size, R.string.studio_ready_max_kb, !isBusy, Modifier.fillMaxWidth()) {
                        size = it
                        component.invalidateReadyOutput()
                    }
                    Text(stringResource(R.string.image_format), fontWeight = FontWeight.SemiBold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ReadyUploadFormat.entries.forEach { choice ->
                            FilterChip(selected = choice == format, enabled = !isBusy,
                                modifier = Modifier.weight(1f).heightIn(min = GlassNoir.Touch),
                                onClick = {
                                    format = choice
                                    component.invalidateReadyOutput()
                                }, label = { Text(choice.label.localizedFormatLabel()) })
                        }
                    }
                    Text(stringResource(R.string.studio_ready_safe_note), color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall)
                    if (!request.valid) Text(stringResource(R.string.studio_ready_invalid), color = MaterialTheme.colorScheme.error)
                }
            }
            }
            if (status == ReadyStatus.Working || status == ReadyStatus.Saving) {
                LinearProgressIndicator(Modifier.fillMaxWidth())
                Text(stringResource(if (status == ReadyStatus.Working) R.string.studio_ready_processing else R.string.studio_ready_saving))
            }
            if (status == ReadyStatus.Failed) {
                Text(stringResource(if (output != null) R.string.studio_ready_save_failed else R.string.studio_ready_failed), color = MaterialTheme.colorScheme.error)
            }
            if (review) output?.let { result ->
                Text(stringResource(if (status == ReadyStatus.Saved) R.string.studio_ready_saved else R.string.studio_ready_verified),
                    fontWeight = FontWeight.Bold, fontSize = 19.sp, color = MaterialTheme.colorScheme.primary)
                StudioExportReview(
                    facts = StudioExportFacts(
                        bytes = result.bytes.size.toLong(),
                        format = result.request.format.label,
                        width = result.width,
                        height = result.height,
                        originalBytes = result.originalBytes,
                        originalWidth = result.originalWidth,
                        originalHeight = result.originalHeight
                    ),
                    filename = filename,
                    extension = result.request.format.engine.extension,
                    onFilenameChange = { filename = it },
                    enabled = !isBusy,
                    saved = status == ReadyStatus.Saved,
                    preview = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(selected = originalPreview, onClick = { originalPreview = true },
                                    modifier = Modifier.weight(1f), label = { Text(stringResource(R.string.original)) })
                                FilterChip(selected = !originalPreview, onClick = { originalPreview = false },
                                    modifier = Modifier.weight(1f), label = { Text(stringResource(R.string.studio_compress_output_tab)) })
                            }
                            if (originalPreview) component.readySource?.let { uri ->
                                Picture(uri, Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(12.dp)),
                                    contentDescription = stringResource(R.string.original), size = 1024,
                                    shimmerEnabled = false, crossfadeEnabled = false)
                            } else result.preview?.let { bitmap ->
                                Image(bitmap.asImageBitmap(), contentDescription = stringResource(R.string.studio_compress_output_tab),
                                    modifier = Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(12.dp)),
                                    contentScale = ContentScale.Fit)
                            }
                        }
                    }
                )
                Text(stringResource(R.string.studio_ready_pass_note), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(8.dp))
        }
        }
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            // Confirmation must remain visible even after scrolling the review.
            if (review && output != null) {
                when (status) {
                    ReadyStatus.Saved -> Text(stringResource(R.string.studio_ready_saved),
                        color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    ReadyStatus.Failed -> Text(stringResource(R.string.studio_ready_save_failed),
                        color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    ReadyStatus.DestinationCancelled -> Text(stringResource(R.string.studio_ready_destination_cancelled),
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                    else -> Unit
                }
            }
            if (status == ReadyStatus.Working) {
                OutlinedButton(onClick = component::cancelReadyProcessing, modifier = Modifier.fillMaxWidth().heightIn(min = GlassNoir.Touch)) {
                    Text(stringResource(R.string.cancel))
                }
            } else if (review && output != null && status in listOf(ReadyStatus.Validated, ReadyStatus.Saved, ReadyStatus.DestinationCancelled, ReadyStatus.Failed)) {
                Button(onClick = {
                    if (validFilename != null && component.requestReadyDestination())
                        creator.make("$validFilename.${output.request.format.engine.extension}")
                }, enabled = validFilename != null, modifier = Modifier.fillMaxWidth().heightIn(min = GlassNoir.Touch)) {
                    Text(stringResource(if (status == ReadyStatus.Saved) R.string.studio_ready_save_another else R.string.studio_ready_save))
                }
            } else if (!review && output != null && status in listOf(ReadyStatus.Validated, ReadyStatus.Saved, ReadyStatus.DestinationCancelled, ReadyStatus.Failed)) {
                Button(onClick = { review = true }, modifier = Modifier.fillMaxWidth().heightIn(min = GlassNoir.Touch)) {
                    Text(stringResource(R.string.studio_export_title))
                }
            } else {
                Button(onClick = { component.prepareReadyOutput(request) },
                    enabled = request.valid && component.readySource != null && !isBusy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = GlassNoir.Touch)) {
                    Text(stringResource(R.string.studio_ready_prepare))
                }
            }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    if (showExit) {
        AlertDialog(onDismissRequest = { showExit = false },
            title = { Text(stringResource(R.string.studio_ready_discard)) },
            text = { Text(stringResource(R.string.studio_ready_safe_note)) },
            confirmButton = { TextButton(onClick = { showExit = false; component.onGoBack() }) { Text(stringResource(R.string.studio_picker_discard_action)) } },
            dismissButton = { TextButton(onClick = { showExit = false }) { Text(stringResource(R.string.cancel)) } })
    }
}

@Composable
private fun ReadyField(value: String, label: Int, enabled: Boolean, modifier: Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(value = value, onValueChange = { onChange(it.filter(Char::isDigit).take(5)) },
        label = { Text(stringResource(label)) }, modifier = modifier, enabled = enabled, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
}
