package com.t8rin.imagetoolbox.feature.weight_resize.presentation

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.domain.utils.humanFileSize
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ArrowBack
import com.t8rin.imagetoolbox.core.resources.icons.Stacks
import com.t8rin.imagetoolbox.core.settings.presentation.model.PicturePickerMode
import com.t8rin.imagetoolbox.core.ui.widget.export.StudioExportFacts
import com.t8rin.imagetoolbox.core.ui.widget.export.StudioExportReview
import com.t8rin.imagetoolbox.core.ui.widget.export.studioExportBaseName
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoir
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoirTheme
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFileCreator
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.feature.weight_resize.domain.BatchRecipe
import com.t8rin.imagetoolbox.feature.weight_resize.domain.BatchStep
import com.t8rin.imagetoolbox.feature.weight_resize.domain.ReadyUploadFormat
import com.t8rin.imagetoolbox.feature.weight_resize.domain.ReadyUploadRequirements
import com.t8rin.imagetoolbox.feature.weight_resize.presentation.screenLogic.BatchStudioComponent
import com.t8rin.imagetoolbox.feature.weight_resize.presentation.screenLogic.BatchStudioComponent.Status
import java.util.Locale

@Composable
fun BatchStudioContent(component: BatchStudioComponent) = GlassNoirTheme {
    var width by rememberSaveable { mutableStateOf("1200") }
    var height by rememberSaveable { mutableStateOf("1200") }
    var kb by rememberSaveable { mutableStateOf("500") }
    var format by rememberSaveable { mutableStateOf(ReadyUploadFormat.JPG) }
    var stepsText by rememberSaveable { mutableStateOf("Resize,Grayscale") }
    val steps = remember(stepsText) {
        stepsText.split(",").filter { it.isNotBlank() }.mapNotNull { name ->
            BatchStep.entries.firstOrNull { it.name == name }
        }
    }
    val recipe = BatchRecipe(ReadyUploadRequirements(width.toIntOrNull() ?: 0,
        height.toIntOrNull() ?: 0, kb.toIntOrNull() ?: 0, format), steps)
    var queue by rememberSaveable { mutableStateOf(false) }
    var exportReview by rememberSaveable { mutableStateOf(false) }
    var archiveFilename by rememberSaveable { mutableStateOf("ImageStudio-batch") }
    val archiveSize = component.preparedArchiveSize
    val validArchiveFilename = studioExportBaseName(archiveFilename)
    LaunchedEffect(archiveSize) { if (archiveSize == null) exportReview = false else exportReview = true }
    var showExit by rememberSaveable { mutableStateOf(false) }
    var presetName by rememberSaveable { mutableStateOf("") }
    var presetDialog by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("studio_batch_recipes_v1", 0) }
    fun getPresets(): Map<String, BatchRecipe> =
        prefs.all.mapNotNull { (name, value) ->
            (value as? String)?.let { BatchRecipe.decode(it) }?.let { name to it }
        }.toMap().toSortedMap()
    var presets by remember(prefs) { mutableStateOf(getPresets()) }
    val status = component.status
    val busy = component.busy
    val verifiedCount = component.results.count { it.verified }
    val sourceBytes by produceState<Long?>(null, component.sources) {
        value = runCatching { component.sourceBytes(component.sources.toList()) }.getOrNull()
    }

    val picker = rememberImagePicker(picker = Picker.Multiple) { uris: List<Uri> ->
        component.choose(uris)
    }
    val zipCreator = rememberFileCreator(MimeType.Zip, component::cancelDestination, component::saveArchive)
    val singleCreator = rememberFileCreator(component.recipe?.requirements?.format?.engine?.mimeType ?: MimeType.Jpeg,
        component::cancelDestination, component::saveIndividual)

    fun modifySteps(newSteps: List<BatchStep>) {
        stepsText = newSteps.joinToString(",") { it.name }
        component.invalidate()
    }
    fun loadPreset(value: BatchRecipe) {
        width = value.requirements.maxWidth.toString()
        height = value.requirements.maxHeight.toString()
        kb = value.requirements.maxKiB.toString()
        format = value.requirements.format
        modifySteps(value.steps)
        queue = false
    }

    val onBack: () -> Unit = {
        when {
            status == Status.Processing -> component.cancel()
            busy -> Unit
            exportReview -> exportReview = false
            component.results.any { it.verified } && !component.archiveSaved -> showExit = true
            else -> component.onGoBack()
        }
    }
    BackHandler(onBack = onBack)

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
        .windowInsetsPadding(WindowInsets.safeDrawing).imePadding().padding(horizontal = GlassNoir.ScreenPadding)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassPanel(radius = GlassNoir.TileRadius) {
                IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, stringResource(R.string.close)) }
            }
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(stringResource(R.string.studio_batch_title), fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.studio_batch_subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        key(exportReview) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (exportReview && archiveSize != null) {
                StudioExportReview(
                    facts = StudioExportFacts(bytes = archiveSize, format = "ZIP"),
                    filename = archiveFilename, extension = "zip",
                    onFilenameChange = { archiveFilename = it },
                    enabled = !busy, saved = component.archiveSaved,
                    preview = {
                        Text(stringResource(R.string.studio_export_archive_result, verifiedCount),
                            fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        LinearProgressIndicator(progress = { 1f }, modifier = Modifier.fillMaxWidth())
                    }
                )
                if (status == Status.SaveFailed) Text(stringResource(R.string.studio_ready_save_failed), color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { exportReview = false }, enabled = !busy) {
                    Text(stringResource(R.string.studio_batch_queue))
                }
            } else {

            GlassPanel(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.studio_batch_selected), Modifier.weight(1f), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.studio_batch_local), color = MaterialTheme.colorScheme.primary,
                            fontSize = 11.sp)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BatchStat(component.sources.size.toString(), stringResource(R.string.studio_batch_images), Modifier.weight(1f))
                        BatchStat(sourceBytes?.let { humanFileSize(it) } ?: "—", stringResource(R.string.studio_batch_original_size), Modifier.weight(1f))
                    }
                    if (component.sources.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            itemsIndexed(component.sources, key = { _, uri -> uri.toString() }) { i, uri ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    BatchThumb(uri)
                                    Text(stringResource(R.string.studio_batch_number, i + 1), fontSize = 10.sp)
                                }
                            }
                        }
                    }
                    OutlinedButton(onClick = { picker.pickImageWithMode(Picker.Multiple, PicturePickerMode.SafeEmbedded) },
                        enabled = !busy, modifier = Modifier.fillMaxWidth().heightIn(min = GlassNoir.Touch)) {
                        Text(stringResource(R.string.studio_choose_photos))
                    }
                    if (component.selectionRejected) Text(stringResource(R.string.studio_batch_selection_limit), color = MaterialTheme.colorScheme.error)
                    Text(stringResource(R.string.studio_batch_limits), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !queue, onClick = { queue = false }, label = { Text(stringResource(R.string.studio_batch_workflow)) },
                    modifier = Modifier.weight(1f).heightIn(min = GlassNoir.Touch))
                FilterChip(selected = queue, onClick = { queue = true }, label = { Text(stringResource(R.string.studio_batch_queue)) },
                    modifier = Modifier.weight(1.35f).heightIn(min = GlassNoir.Touch))
            }
            if (!queue) {
                GlassPanel(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.studio_batch_steps), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.studio_batch_order_note), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        steps.forEachIndexed { index, step ->
                            HorizontalDivider()
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("${index + 1}. ${stringResource(step.label())}", fontWeight = FontWeight.Bold)
                                    if (step == BatchStep.Resize) Text("$width × $height px", fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                BatchOrderButton("↑", R.string.studio_picker_move_up, !busy && index > 0) {
                                    modifySteps(steps.toMutableList().apply { add(index - 1, removeAt(index)) })
                                }
                                BatchOrderButton("↓", R.string.studio_picker_move_down, !busy && index < steps.lastIndex) {
                                    modifySteps(steps.toMutableList().apply { add(index + 1, removeAt(index)) })
                                }
                                BatchOrderButton("×", R.string.remove, !busy) {
                                    modifySteps(steps.toMutableList().apply { removeAt(index) })
                                }
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            BatchStep.entries.forEach { step ->
                                AssistChip(onClick = { modifySteps(steps + step) },
                                    enabled = !busy && steps.size < 8,
                                    modifier = Modifier.heightIn(min = GlassNoir.Touch),
                                    label = { Text("+ ${stringResource(step.label())}") })
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BatchNumber(width, R.string.studio_ready_max_width, !busy, Modifier.weight(1f)) { width = it; component.invalidate() }
                            BatchNumber(height, R.string.studio_ready_max_height, !busy, Modifier.weight(1f)) { height = it; component.invalidate() }
                        }
                    }
                }
                GlassPanel(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.studio_batch_output), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ReadyUploadFormat.entries.forEach { choice ->
                                FilterChip(selected = format == choice, enabled = !busy,
                                    modifier = Modifier.weight(1f).heightIn(min = GlassNoir.Touch),
                                    onClick = { format = choice; component.invalidate() }, label = { Text(choice.label) })
                            }
                        }
                        BatchNumber(kb, R.string.studio_ready_max_kb, !busy, Modifier.fillMaxWidth()) { kb = it; component.invalidate() }
                        Text(stringResource(R.string.studio_batch_encode_note), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (component.sources.isNotEmpty()) {
                    GlassPanel(Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth().padding(10.dp)) {
                            Text(stringResource(R.string.studio_picker_review), fontWeight = FontWeight.Bold, modifier = Modifier.padding(4.dp))
                            component.sources.forEachIndexed { index, uri ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    BatchThumb(uri, 42)
                                    Text(stringResource(R.string.studio_batch_number, index + 1), Modifier.weight(1f).padding(start = 8.dp))
                                    BatchOrderButton("↑", R.string.studio_picker_move_up, !busy && index > 0) { component.move(index, -1) }
                                    BatchOrderButton("↓", R.string.studio_picker_move_down, !busy && index < component.sources.lastIndex) { component.move(index, 1) }
                                    BatchOrderButton("×", R.string.remove, !busy) { component.remove(index) }
                                }
                            }
                        }
                    }
                }
                GlassPanel(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.studio_batch_presets), Modifier.weight(1f), fontWeight = FontWeight.Bold)
                            TextButton(onClick = { presetName = ""; presetDialog = true },
                                enabled = !busy && recipe.valid && presets.size < BatchRecipe.MAX_PRESETS) {
                                Text(stringResource(R.string.studio_batch_save_preset))
                            }
                        }
                        presets.forEach { (name, value) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = { loadPreset(value) }, enabled = !busy, modifier = Modifier.weight(1f)) { Text(name) }
                                BatchOrderButton("×", R.string.remove, !busy) {
                                    prefs.edit().remove(name).apply()
                                    presets = getPresets()
                                }
                            }
                        }
                        Text(stringResource(R.string.studio_batch_presets_note), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                GlassPanel(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.studio_batch_processing_queue), Modifier.weight(1f), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text(stringResource(R.string.studio_batch_attempted, component.results.size, component.sources.size), fontSize = 12.sp)
                        }
                        LinearProgressIndicator(progress = { if (component.sources.isEmpty()) 0f else component.results.size.toFloat() / component.sources.size },
                            modifier = Modifier.fillMaxWidth())
                        Text(stringResource(R.string.studio_batch_ready_count, verifiedCount, component.sources.size),
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        component.sources.forEachIndexed { index, uri ->
                            val result = component.results.firstOrNull { it.index == index + 1 }
                            HorizontalDivider()
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BatchThumb(uri, 42)
                                Column(Modifier.weight(1f)) {
                                    Text(stringResource(R.string.studio_batch_number, index + 1), fontWeight = FontWeight.Bold)
                                    if (result?.verified == true) {
                                        Text("${result.width} × ${result.height} · ${humanFileSize(result.bytes!!.size.toLong())}",
                                            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(stringResource(if (index + 1 in component.savedIndividuals) R.string.studio_ready_saved else R.string.studio_ready_verified),
                                            color = MaterialTheme.colorScheme.primary, fontSize = 11.sp)
                                    } else {
                                        Text(stringResource(result?.failure?.label() ?: if (status == Status.Cancelled) R.string.studio_batch_cancelled else R.string.studio_batch_waiting),
                                            color = if (result?.failure != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 12.sp)
                                    }
                                }
                                if (result?.verified == true) {
                                    TextButton(enabled = !busy, onClick = {
                                        if (component.requestDestination(index + 1)) singleCreator.make("ImageStudio-" +
                                            String.format(Locale.ROOT, "%03d", index + 1) + "." + checkNotNull(component.recipe).requirements.format.engine.extension)
                                    }) { Text(stringResource(R.string.save)) }
                                }
                            }
                        }
                        if (component.archiveSaved) Text(stringResource(R.string.studio_batch_archive_verified), color = MaterialTheme.colorScheme.primary)
                        if (status == Status.SaveFailed) Text(stringResource(R.string.studio_ready_save_failed), color = MaterialTheme.colorScheme.error)
                        if (status == Status.Cancelled) Text(stringResource(R.string.studio_batch_cancelled_note), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            }
            Spacer(Modifier.height(8.dp))
        }
        }
        Surface(color = MaterialTheme.colorScheme.background) {
            when {
                status == Status.PreparingArchive -> Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(stringResource(R.string.studio_export_archive_pending))
                }
                exportReview && archiveSize != null -> Button(
                    onClick = {
                        if (validArchiveFilename != null && component.requestDestination())
                            zipCreator.make("$validArchiveFilename.zip")
                    }, enabled = !busy && validArchiveFilename != null,
                    modifier = Modifier.fillMaxWidth().heightIn(min = GlassNoir.Touch)
                ) { Text(stringResource(R.string.studio_batch_save_zip)) }
                status == Status.Processing -> OutlinedButton(onClick = component::cancel, modifier = Modifier.fillMaxWidth().heightIn(min = GlassNoir.Touch)) {
                    Text(stringResource(R.string.cancel))
                }
                queue && verifiedCount > 0 -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { queue = false }, enabled = !busy, modifier = Modifier.weight(1f).heightIn(min = GlassNoir.Touch)) {
                        Text(stringResource(R.string.studio_batch_edit_workflow))
                    }
                    Button(onClick = { if (archiveSize == null) component.prepareArchive() else exportReview = true },
                        enabled = !busy, modifier = Modifier.weight(1.2f).heightIn(min = GlassNoir.Touch)) {
                        Text(stringResource(R.string.studio_export_review_zip))
                    }
                }
                else -> Button(onClick = { queue = true; component.process(recipe) }, enabled = !busy && recipe.valid && component.sources.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().heightIn(min = GlassNoir.Touch)) {
                    Text(stringResource(R.string.studio_batch_run))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
    if (showExit) {
        AlertDialog(onDismissRequest = { showExit = false }, title = { Text(stringResource(R.string.studio_batch_discard)) },
            text = { Text(stringResource(R.string.studio_batch_presets_note)) },
            confirmButton = { TextButton(onClick = { showExit = false; component.onGoBack() }) { Text(stringResource(R.string.studio_picker_discard_action)) } },
            dismissButton = { TextButton(onClick = { showExit = false }) { Text(stringResource(R.string.cancel)) } })
    }
    if (presetDialog) {
        AlertDialog(onDismissRequest = { presetDialog = false }, title = { Text(stringResource(R.string.studio_batch_save_preset)) },
            text = { OutlinedTextField(presetName, { presetName = it.take(32) }, singleLine = true,
                label = { Text(stringResource(R.string.studio_batch_preset_name)) }) },
            confirmButton = { TextButton(enabled = presetName.trim().isNotEmpty() && presetName.trim() !in presets && recipe.valid,
                onClick = {
                    prefs.edit().putString(presetName.trim(), recipe.encode()).apply()
                    presets = getPresets()
                    presetDialog = false
                }) { Text(stringResource(R.string.save)) } },
            dismissButton = { TextButton(onClick = { presetDialog = false }) { Text(stringResource(R.string.cancel)) } })
    }
}

@Composable
private fun BatchStat(value: String, label: String, modifier: Modifier) {
    GlassPanel(modifier, radius = GlassNoir.TileRadius) {
        Column(Modifier.fillMaxWidth().padding(11.dp)) {
            Text(value, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun BatchThumb(uri: Uri, size: Int = 53) {
    Picture(uri, Modifier.size(size.dp).clip(RoundedCornerShape(9.dp)), contentDescription = null,
        size = 144, shimmerEnabled = false, showTransparencyChecker = false, crossfadeEnabled = false)
}

@Composable
private fun BatchNumber(value: String, label: Int, enabled: Boolean, modifier: Modifier, onChange: (String) -> Unit) {
    OutlinedTextField(value, { onChange(it.filter(Char::isDigit).take(4)) }, enabled = enabled,
        modifier = modifier, label = { Text(stringResource(label)) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
}

@Composable
private fun BatchOrderButton(symbol: String, label: Int, enabled: Boolean, onClick: () -> Unit) {
    val desc = stringResource(label)
    Box(Modifier.size(GlassNoir.Touch), contentAlignment = Alignment.Center) {
        IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxSize().semantics { contentDescription = desc }) {
            Text(symbol, fontSize = 20.sp)
        }
    }
}

private fun BatchStep.label(): Int = when (this) {
    BatchStep.Resize -> R.string.studio_batch_resize
    BatchStep.Rotate90 -> R.string.studio_batch_rotate90
    BatchStep.Rotate180 -> R.string.studio_batch_rotate180
    BatchStep.Rotate270 -> R.string.studio_batch_rotate270
    BatchStep.Grayscale -> R.string.studio_batch_grayscale
}

private fun BatchStudioComponent.Failure.label(): Int = when (this) {
    BatchStudioComponent.Failure.DecodeOrProcessing -> R.string.studio_batch_decode_failure
    BatchStudioComponent.Failure.InputLimit -> R.string.studio_batch_input_limit
    BatchStudioComponent.Failure.OutputLimit -> R.string.studio_batch_output_limit
    BatchStudioComponent.Failure.Validation -> R.string.studio_batch_validation_failure
}
