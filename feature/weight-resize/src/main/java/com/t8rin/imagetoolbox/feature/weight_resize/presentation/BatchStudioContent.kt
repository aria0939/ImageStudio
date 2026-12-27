/* SPDX-License-Identifier: Apache-2.0 */
package com.t8rin.imagetoolbox.feature.weight_resize.presentation

import com.t8rin.imagetoolbox.core.domain.utils.localizedPixelUnit

import com.t8rin.imagetoolbox.core.domain.utils.localizedFormatLabel

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.t8rin.imagetoolbox.core.domain.model.MimeType
import com.t8rin.imagetoolbox.core.domain.utils.humanFileSize
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.*
import com.t8rin.imagetoolbox.core.settings.presentation.model.PicturePickerMode
import com.t8rin.imagetoolbox.core.ui.widget.export.StudioExportFacts
import com.t8rin.imagetoolbox.core.ui.widget.export.StudioExportReview
import com.t8rin.imagetoolbox.core.ui.widget.export.studioExportBaseName
import com.t8rin.imagetoolbox.core.ui.theme.*
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.Picker
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberFileCreator
import com.t8rin.imagetoolbox.core.ui.utils.content_pickers.rememberImagePicker
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.feature.weight_resize.domain.*
import com.t8rin.imagetoolbox.feature.weight_resize.presentation.screenLogic.BatchStudioComponent
import com.t8rin.imagetoolbox.feature.weight_resize.presentation.screenLogic.BatchStudioComponent.Status
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatchStudioContent(component: BatchStudioComponent) = GlassNoirTheme {
    var width by rememberSaveable { mutableStateOf("1200") }
    var height by rememberSaveable { mutableStateOf("1200") }
    var kb by rememberSaveable { mutableStateOf("500") }
    var format by rememberSaveable { mutableStateOf(ReadyUploadFormat.JPG) }
    var stepsText by rememberSaveable { mutableStateOf("Resize") }
    var limitFileSize by rememberSaveable { mutableStateOf(false) }
    var bgMode by rememberSaveable { mutableStateOf(BatchBackgroundMode.Off) }
    var bgColor by rememberSaveable { mutableIntStateOf(-1) }
    var bgEndColor by rememberSaveable { mutableIntStateOf(0xffc7d7e8.toInt()) }
    var bgModel by rememberSaveable { mutableStateOf(BatchBackgroundModel.Balanced) }
    var bgMargin by rememberSaveable { mutableIntStateOf(8) }
    val steps = remember(stepsText) {
        stepsText.split(",").filter { it.isNotBlank() }.mapNotNull { name ->
            BatchStep.entries.firstOrNull { it.name == name }
        }
    }
    val background=BatchBackground(bgMode,bgColor,bgEndColor,bgModel,bgMargin)
    val recipe = BatchRecipe(ReadyUploadRequirements(width.toIntOrNull() ?: 0,
        height.toIntOrNull() ?: 0, if(limitFileSize) kb.toIntOrNull() ?: 0 else 500, format), steps,background,limitFileSize)
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var exportReview by rememberSaveable { mutableStateOf(false) }
    var archiveFilename by rememberSaveable { mutableStateOf("ImageStudio-batch") }
    val archiveSize = component.preparedArchiveSize
    val validArchiveFilename = studioExportBaseName(archiveFilename)
    LaunchedEffect(archiveSize) { exportReview = archiveSize != null }
    var showExit by rememberSaveable { mutableStateOf(false) }
    var presetName by rememberSaveable { mutableStateOf("") }
    var presetDialog by rememberSaveable { mutableStateOf(false) }
    var showPresets by rememberSaveable { mutableStateOf(false) }
    var showOrder by rememberSaveable { mutableStateOf(false) }
    var showBackground by rememberSaveable { mutableStateOf(false) }
    var rotateMenu by remember { mutableStateOf(false) }
    var encodeDetails by rememberSaveable { mutableStateOf(false) }
    var previewIndex by remember { mutableIntStateOf(0) }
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

    val picker = rememberImagePicker(picker = Picker.Multiple) { uris: List<Uri> -> component.choose(uris) }
    val bgPicker = rememberImagePicker(picker = Picker.Single) { uris: List<Uri> -> component.chooseBackground(uris.firstOrNull()) }
    val zipCreator = rememberFileCreator(MimeType.Zip, component::cancelDestination, component::saveArchive)
    val singleCreator = rememberFileCreator(component.recipe?.requirements?.format?.engine?.mimeType ?: MimeType.Jpeg,
        component::cancelDestination, component::saveIndividual)

    fun modifySteps(newSteps: List<BatchStep>) {
        stepsText = newSteps.joinToString(",") { it.name }
        component.invalidate()
    }
    fun setBackground(value: BatchBackground) {
        bgMode=value.mode; bgColor=value.color; bgEndColor=value.endColor; bgModel=value.model; bgMargin=value.paddingPercent
        if(value.mode==BatchBackgroundMode.Transparent && format==ReadyUploadFormat.JPG) format=ReadyUploadFormat.PNG
        component.invalidate()
    }
    fun loadPreset(value: BatchRecipe) {
        width = value.requirements.maxWidth.toString()
        height = value.requirements.maxHeight.toString()
        kb = value.requirements.maxKiB.toString()
        limitFileSize = value.limitFileSize
        format = value.requirements.format
        modifySteps(value.steps)
        component.chooseBackground(null) // Never persist or silently reuse a custom background URI.
        setBackground(value.background)
        if(value.background.model==BatchBackgroundModel.Detail) component.checkDetailModel()
        tab = 0
        showPresets=false
    }
    val canRun = !busy && recipe.valid && component.sources.isNotEmpty() &&
        (bgMode != BatchBackgroundMode.Image || component.backgroundUri!=null) &&
        (!background.enabled || bgModel!=BatchBackgroundModel.Detail || component.detailReady)
    val onBack: () -> Unit = {
        when {
            status == Status.Processing -> component.cancel()
            busy -> Unit
            component.refine!=null -> component.closeRefine()
            exportReview -> exportReview = false
            component.results.any { it.verified } && !component.archiveSaved -> showExit = true
            else -> component.onGoBack()
        }
    }
    BackHandler(onBack = onBack)

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
        .windowInsetsPadding(WindowInsets.safeDrawing).imePadding().padding(horizontal = GlassNoir.CompactPadding)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassPanel(radius = GlassNoir.TileRadius) {
                IconButton(onClick = onBack) { Icon(Icons.Rounded.ArrowBack, stringResource(R.string.close)) }
            }
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(stringResource(R.string.studio_batch_title), fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.studio_batch_subtitle), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize=12.sp)
            }
            GlassPanel(radius=GlassNoir.TileRadius) {
                IconButton(onClick={showPresets=true},enabled=!busy) { Icon(Icons.Rounded.Bookmark,stringResource(R.string.studio_batch_presets)) }
            }
        }
        if(!exportReview) {
            GlassPanel(Modifier.fillMaxWidth(),radius=GlassNoir.CardRadius) {
                Column(Modifier.fillMaxWidth().padding(11.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.studio_batch_selected),fontSize=16.sp,fontWeight=FontWeight.Bold)
                            Text(stringResource(R.string.studio_batch_source_info,component.sources.size,sourceBytes?.let{humanFileSize(it)}?:"—"),
                                color=MaterialTheme.colorScheme.onSurfaceVariant,fontSize=11.sp)
                        }
                        Text(stringResource(R.string.studio_batch_local),color=MaterialTheme.colorScheme.primary,fontSize=11.sp,fontWeight=FontWeight.Medium)
                    }
                    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(9.dp),verticalAlignment=Alignment.CenterVertically) {
                        if(component.sources.isNotEmpty()) LazyRow(Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                            itemsIndexed(component.sources,key={_,u->u.toString()}) { i,u->
                                Column(horizontalAlignment=Alignment.CenterHorizontally) {
                                    BatchThumb(u,60)
                                    Text(stringResource(R.string.studio_batch_number,i+1),fontSize=10.sp)
                                }
                            }
                        }
                        BatchActionTile(
                            text=stringResource(R.string.studio_choose_photos), icon=Icons.Rounded.Image,
                            enabled=!busy, modifier=if(component.sources.isEmpty()) Modifier.fillMaxWidth() else Modifier.width(108.dp),
                            onClick={picker.pickImageWithMode(Picker.Multiple,PicturePickerMode.SafeEmbedded)}
                        )
                    }
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Text(stringResource(R.string.studio_batch_limits),style=MaterialTheme.typography.labelSmall,
                            color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.weight(1f))
                        if(component.sources.isNotEmpty()) TextButton(onClick={showOrder=true},enabled=!busy,
                            contentPadding=PaddingValues(horizontal=4.dp)) {
                            Text(stringResource(R.string.studio_picker_review),fontSize=11.sp)
                        }
                    }
                    if(component.selectionRejected) Text(stringResource(R.string.studio_batch_selection_limit),color=MaterialTheme.colorScheme.error)
                }
            }
            Spacer(Modifier.height(9.dp))
            GlassPanel(Modifier.fillMaxWidth(),radius=GlassNoir.ActionRadius) {
                StudioJellyGrid(labels=listOf(stringResource(R.string.studio_batch_tab_workflow),
                    stringResource(R.string.studio_batch_tab_output),stringResource(R.string.studio_batch_tab_results)),
                    selectedIndex=tab,columns=3,icons=listOf(Icons.Rounded.Stacks,Icons.Rounded.File,Icons.Rounded.CheckCircle),
                    modifier=Modifier.padding(4.dp),enabled={ !busy || it==2 },onSelect={tab=it})
            }
            Spacer(Modifier.height(9.dp))
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (exportReview && archiveSize != null) {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    StudioExportReview(facts=StudioExportFacts(bytes=archiveSize,format="ZIP"),filename=archiveFilename,extension="zip",
                        onFilenameChange={archiveFilename=it},enabled=!busy,saved=component.archiveSaved,
                        preview={Text(stringResource(R.string.studio_export_archive_result,verifiedCount),fontSize=18.sp,fontWeight=FontWeight.Bold)
                            LinearProgressIndicator(progress={1f},modifier=Modifier.fillMaxWidth())})
                    if(status==Status.SaveFailed) Text(stringResource(R.string.studio_ready_save_failed),color=MaterialTheme.colorScheme.error)
                    TextButton(onClick={exportReview=false},enabled=!busy){Text(stringResource(R.string.studio_batch_queue))}
                }
            } else {
                AnimatedContent(targetState=tab,transitionSpec={fadeIn(spring(stiffness=Spring.StiffnessMedium)) togetherWith fadeOut()},
                    modifier=Modifier.fillMaxSize(),label="batch section") { section ->
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(9.dp)) {
                        when(section) {
                            0 -> GlassPanel(Modifier.fillMaxWidth(),radius=GlassNoir.CardRadius) {
                                Column(Modifier.fillMaxWidth().padding(11.dp).animateContentSize(spring(stiffness=Spring.StiffnessMediumLow)),
                                    verticalArrangement=Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment=Alignment.CenterVertically) {
                                        Text(stringResource(R.string.studio_batch_steps),Modifier.weight(1f),fontSize=18.sp,fontWeight=FontWeight.Bold)
                                        Text(stringResource(R.string.studio_batch_step_count,steps.size+if(background.enabled)1 else 0),
                                            fontSize=11.sp,color=MaterialTheme.colorScheme.primary)
                                    }
                                    Text(stringResource(R.string.studio_batch_order_note),fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                    steps.forEachIndexed { index,step->
                                        GlassPanel(Modifier.fillMaxWidth(),radius=12.dp,surface=if(step==BatchStep.Resize)GlassSurface.Hero else GlassSurface.Card) {
                                            Column(Modifier.fillMaxWidth().padding(8.dp),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                                                Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                                                    Text((index+1).toString(),fontSize=12.sp,color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold)
                                                    Icon(step.icon(),null,Modifier.size(20.dp),tint=MaterialTheme.colorScheme.primary)
                                                    Column(Modifier.weight(1f)) {
                                                        Text(stringResource(step.label()),fontWeight=FontWeight.Bold,fontSize=13.sp)
                                                        if(step==BatchStep.Resize) Text("$width × $height px".localizedPixelUnit(),fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                    BatchOrderButton(Icons.Rounded.ArrowDropUp,R.string.studio_picker_move_up,!busy&&index>0) {
                                                        modifySteps(steps.toMutableList().apply{add(index-1,removeAt(index))})
                                                    }
                                                    BatchOrderButton(Icons.Rounded.ArrowDropDown,R.string.studio_picker_move_down,!busy&&index<steps.lastIndex) {
                                                        modifySteps(steps.toMutableList().apply{add(index+1,removeAt(index))})
                                                    }
                                                    BatchOrderButton(Icons.Rounded.Close,R.string.remove,!busy) {modifySteps(steps.toMutableList().apply{removeAt(index)})}
                                                }
                                                if(step==BatchStep.Resize) Row(horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                                                    BatchNumber(width,R.string.studio_ready_max_width,!busy,Modifier.weight(1f)){width=it;component.invalidate()}
                                                    BatchNumber(height,R.string.studio_ready_max_height,!busy,Modifier.weight(1f)){height=it;component.invalidate()}
                                                }
                                            }
                                        }
                                    }
                                    if(background.enabled) GlassPanel(Modifier.fillMaxWidth(),radius=12.dp,surface=GlassSurface.Hero) {
                                        Row(Modifier.fillMaxWidth().padding(8.dp),verticalAlignment=Alignment.CenterVertically) {
                                            Icon(Icons.Outlined.BackgroundColor,null,Modifier.size(24.dp),tint=MaterialTheme.colorScheme.primary)
                                            Column(Modifier.weight(1f).padding(start=8.dp)) {
                                                Text(stringResource(R.string.studio_batch_bg),fontWeight=FontWeight.Bold,fontSize=13.sp)
                                                Text(stringResource(R.string.studio_batch_bg_final),fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            TextButton(onClick={showBackground=true},enabled=!busy){Text(stringResource(R.string.edit),fontSize=12.sp)}
                                            BatchOrderButton(Icons.Rounded.Close,R.string.remove,!busy){setBackground(background.copy(mode=BatchBackgroundMode.Off))}
                                        }
                                    }
                                    Text(stringResource(R.string.studio_batch_add_step),fontWeight=FontWeight.Bold,fontSize=14.sp)
                                    Row(horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                                        BatchActionTile(stringResource(R.string.studio_batch_resize),Icons.Outlined.ImageResize,!busy&&steps.size<8,Modifier.weight(1f).height(68.dp)){modifySteps(steps+BatchStep.Resize)}
                                        Box(Modifier.weight(1f)) {
                                            BatchActionTile(stringResource(R.string.studio_batch_rotate),Icons.Rounded.RotateRight,!busy&&steps.size<8,Modifier.fillMaxWidth().height(68.dp)){rotateMenu=true}
                                            DropdownMenu(expanded=rotateMenu,onDismissRequest={rotateMenu=false}) {
                                                listOf(BatchStep.Rotate90,BatchStep.Rotate180,BatchStep.Rotate270).forEach { step->
                                                    DropdownMenuItem(text={Text("+ "+stringResource(step.label()))},onClick={modifySteps(steps+step);rotateMenu=false})
                                                }
                                            }
                                        }
                                        BatchActionTile(stringResource(R.string.studio_batch_grayscale),Icons.Rounded.Palette,!busy&&steps.size<8,Modifier.weight(1f).height(68.dp)){modifySteps(steps+BatchStep.Grayscale)}
                                        BatchActionTile(stringResource(R.string.studio_batch_bg),Icons.Outlined.BackgroundColor,!busy,Modifier.weight(1f).height(68.dp)){showBackground=true}
                                    }
                                    Text(stringResource(if(background.enabled)R.string.studio_batch_bg_final else R.string.studio_batch_bg_off_note),
                                        fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            1 -> GlassPanel(Modifier.fillMaxWidth(),radius=GlassNoir.CardRadius) {
                                Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)) {
                                    Text(stringResource(R.string.studio_batch_output),fontSize=18.sp,fontWeight=FontWeight.Bold)
                                    StudioJellyGrid(ReadyUploadFormat.entries.map{it.label.localizedFormatLabel()},format.ordinal,3,onSelect={format=ReadyUploadFormat.entries[it];component.invalidate()},
                                        enabled={ !busy&&(bgMode!=BatchBackgroundMode.Transparent||it!=ReadyUploadFormat.JPG.ordinal) })
                                    GlassPanel(Modifier.fillMaxWidth(),radius=12.dp) {
                                        Column(Modifier.padding(10.dp),verticalArrangement=Arrangement.spacedBy(4.dp)) {
                                            Row(verticalAlignment=Alignment.CenterVertically) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(stringResource(R.string.studio_batch_limit_toggle),fontWeight=FontWeight.Bold)
                                                    Text(stringResource(R.string.studio_batch_limit_info),fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                Switch(checked=limitFileSize,onCheckedChange={limitFileSize=it;component.invalidate()},enabled=!busy)
                                            }
                                            androidx.compose.animation.AnimatedVisibility(limitFileSize) {
                                                BatchNumber(kb,R.string.studio_ready_max_kb,!busy,Modifier.fillMaxWidth()){kb=it;component.invalidate()}
                                            }
                                        }
                                    }
                                    if(background.enabled) {
                                        Text(stringResource(R.string.studio_batch_bg_canvas),fontWeight=FontWeight.Bold)
                                        Row(horizontalArrangement=Arrangement.spacedBy(7.dp)) {
                                            BatchNumber(width,R.string.studio_ready_max_width,!busy,Modifier.weight(1f)){width=it;component.invalidate()}
                                            BatchNumber(height,R.string.studio_ready_max_height,!busy,Modifier.weight(1f)){height=it;component.invalidate()}
                                        }
                                        Text(stringResource(R.string.studio_batch_bg_exact_note),fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                        if(recipe.requirements.maxWidth.toLong()*recipe.requirements.maxHeight>BatchRecipe.MAX_CANVAS_PIXELS)
                                            Text(stringResource(R.string.studio_batch_bg_canvas_limit),color=MaterialTheme.colorScheme.error,fontSize=12.sp)
                                        if(bgMode==BatchBackgroundMode.Image&&component.backgroundUri==null)
                                            Text(stringResource(R.string.studio_batch_bg_needs_image),color=MaterialTheme.colorScheme.error,fontSize=12.sp)
                                        if(bgModel==BatchBackgroundModel.Detail&&!component.detailReady)
                                            Text(stringResource(R.string.studio_batch_bg_model_needed),color=MaterialTheme.colorScheme.error,fontSize=12.sp)
                                    }
                                    GlassPanel(Modifier.fillMaxWidth(),radius=12.dp,surface=GlassSurface.Hero) {
                                        Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                                            Text(stringResource(R.string.studio_batch_summary),fontWeight=FontWeight.Bold)
                                            SummaryRow(stringResource(R.string.studio_batch_images),component.sources.size.toString())
                                            val stepLabels=steps.map{stringResource(it.label())}+if(background.enabled)listOf(stringResource(R.string.studio_batch_bg))else emptyList()
                                            SummaryRow(stringResource(R.string.studio_batch_steps),stepLabels.joinToString(" · ").ifEmpty{"—"})
                                            SummaryRow(stringResource(R.string.studio_batch_tab_output),
                                                (if(background.enabled)"$width × $height · ${format.label.localizedFormatLabel()}" else format.label.localizedFormatLabel()) +
                                                    " · " + if(limitFileSize)"$kb KB" else stringResource(R.string.studio_batch_limit_off))
                                            HorizontalDivider()
                                            Text(stringResource(R.string.studio_batch_originals_safe),color=MaterialTheme.colorScheme.primary,fontSize=12.sp)
                                        }
                                    }
                                    TextButton(onClick={encodeDetails=!encodeDetails},modifier=Modifier.fillMaxWidth()){
                                        Text(stringResource(R.string.studio_batch_format_help))
                                    }
                                    if(encodeDetails) Text(stringResource(R.string.studio_batch_encode_note),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            else -> BatchResults(component,verifiedCount,busy,status,save={ index ->
                                if(component.requestDestination(index))singleCreator.make("ImageStudio-"+String.format(Locale.ROOT,"%03d",index)+"."+checkNotNull(component.recipe).requirements.format.engine.extension)
                            },preview={previewIndex=it})
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }
        }
        GlassPanel(Modifier.fillMaxWidth(),radius=GlassNoir.NavigationRadius,surface=GlassSurface.Navigation) {
            Row(Modifier.fillMaxWidth().padding(7.dp),horizontalArrangement=Arrangement.spacedBy(7.dp),verticalAlignment=Alignment.CenterVertically) {
                when {
                    status==Status.PreparingArchive -> Column(Modifier.fillMaxWidth()){LinearProgressIndicator(Modifier.fillMaxWidth());Text(stringResource(R.string.studio_export_archive_pending))}
                    exportReview&&archiveSize!=null -> BatchPrimary(stringResource(R.string.studio_batch_save_zip),Icons.Rounded.Save,!busy&&validArchiveFilename!=null,Modifier.weight(1f)){
                        if(validArchiveFilename!=null&&component.requestDestination())zipCreator.make("$validArchiveFilename.zip")
                    }
                    status==Status.Processing -> BatchPrimary(stringResource(R.string.cancel),Icons.Rounded.Close,true,Modifier.weight(1f),component::cancel)
                    tab==2&&verifiedCount>0 -> {
                        BatchActionTile(stringResource(R.string.studio_batch_tab_workflow),Icons.Rounded.ArrowBack,!busy,Modifier.width(90.dp)){tab=0}
                        BatchPrimary(stringResource(R.string.studio_export_review_zip),Icons.Rounded.Save,!busy,Modifier.weight(1f)){
                            if(archiveSize==null)component.prepareArchive() else exportReview=true
                        }
                    }
                    tab==0 -> {
                        BatchActionTile(stringResource(R.string.studio_batch_save_preset),Icons.Rounded.Bookmark,!busy&&recipe.valid&&presets.size<BatchRecipe.MAX_PRESETS,Modifier.width(90.dp)){
                            presetName="";presetDialog=true
                        }
                        BatchPrimary(stringResource(R.string.studio_batch_continue_output),Icons.Rounded.ArrowRight,!busy,Modifier.weight(1f)){tab=1}
                    }
                    else -> {
                        BatchActionTile(stringResource(R.string.studio_batch_tab_workflow),Icons.Rounded.ArrowBack,!busy,Modifier.width(90.dp)){tab=0}
                        BatchPrimary(stringResource(R.string.studio_batch_run),Icons.Rounded.PlayCircle,canRun,Modifier.weight(1f)){tab=2;component.process(recipe)}
                    }
                }
            }
        }
        Spacer(Modifier.height(7.dp))
    }
    if(showBackground) BatchBackgroundSheet(
        initial=background,width=width,height=height,onWidth={width=it;component.invalidate()},onHeight={height=it;component.invalidate()},
        component=component,onChooseImage={bgPicker.pickImageWithMode(Picker.Single,PicturePickerMode.SafeEmbedded)},
        onDismiss={showBackground=false},onApply={setBackground(it);showBackground=false}
    )
    if(showOrder) ModalBottomSheet(onDismissRequest={if(!busy)showOrder=false}) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.studio_picker_review),fontSize=23.sp,fontWeight=FontWeight.Bold)
            LazyColumn(
                Modifier.fillMaxWidth().weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(component.sources, key = { _, uri -> uri.toString() }) { index, uri ->
                    GlassPanel(Modifier.fillMaxWidth(),radius=12.dp) {
                        Row(Modifier.padding(8.dp),verticalAlignment=Alignment.CenterVertically) {
                            BatchThumb(uri,46)
                            Text(stringResource(R.string.studio_batch_number,index+1),Modifier.weight(1f).padding(start=8.dp))
                            BatchOrderButton(Icons.Rounded.ArrowDropUp,R.string.studio_picker_move_up,!busy&&index>0){component.move(index,-1)}
                            BatchOrderButton(Icons.Rounded.ArrowDropDown,R.string.studio_picker_move_down,!busy&&index<component.sources.lastIndex){component.move(index,1)}
                            BatchOrderButton(Icons.Rounded.Close,R.string.remove,!busy){component.remove(index)}
                        }
                    }
                }
            }
            BatchPrimary(stringResource(R.string.studio_batch_done),Icons.Rounded.Check,!busy,Modifier.fillMaxWidth()){showOrder=false}
            Spacer(Modifier.height(16.dp))
        }
    }
    if(showPresets) ModalBottomSheet(onDismissRequest={showPresets=false}) {
        Column(Modifier.fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
            Text(stringResource(R.string.studio_batch_presets),fontSize=23.sp,fontWeight=FontWeight.Bold)
            if(presets.isEmpty())Text(stringResource(R.string.studio_batch_bg_no_presets))
            presets.forEach{(name,value)->Row(verticalAlignment=Alignment.CenterVertically){
                TextButton(onClick={loadPreset(value)},modifier=Modifier.weight(1f),enabled=!busy){Text(name)}
                BatchOrderButton(Icons.Rounded.Close,R.string.remove,!busy){prefs.edit().remove(name).apply();presets=getPresets()}
            }}
            Text(stringResource(R.string.studio_batch_presets_note),fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
            BatchPrimary(stringResource(R.string.studio_batch_save_preset),Icons.Rounded.Bookmark,!busy&&recipe.valid&&presets.size<BatchRecipe.MAX_PRESETS,Modifier.fillMaxWidth()){
                showPresets=false;presetName="";presetDialog=true
            }
        }
    }
    if(showExit) AlertDialog(onDismissRequest={showExit=false},title={Text(stringResource(R.string.studio_batch_discard))},
        text={Text(stringResource(R.string.studio_batch_presets_note))},
        confirmButton={TextButton(onClick={showExit=false;component.onGoBack()}){Text(stringResource(R.string.studio_picker_discard_action))}},
        dismissButton={TextButton(onClick={showExit=false}){Text(stringResource(R.string.cancel))}})
    if(presetDialog) AlertDialog(onDismissRequest={presetDialog=false},title={Text(stringResource(R.string.studio_batch_save_preset))},
        text={OutlinedTextField(presetName,{presetName=it.take(32)},singleLine=true,label={Text(stringResource(R.string.studio_batch_preset_name))})},
        confirmButton={TextButton(enabled=presetName.trim().isNotEmpty()&&presetName.trim() !in presets&&recipe.valid,onClick={
            prefs.edit().putString(presetName.trim(),recipe.encode()).apply();presets=getPresets();presetDialog=false
        }){Text(stringResource(R.string.save))}},dismissButton={TextButton(onClick={presetDialog=false}){Text(stringResource(R.string.cancel))}})
    if(component.refine!=null) BatchRefineDialog(component)
    if(component.refineBusy&&component.refine==null) AlertDialog(onDismissRequest={},title={Text(stringResource(R.string.studio_batch_bg_prepare))},text={LinearProgressIndicator(Modifier.fillMaxWidth())},confirmButton={})
    if(previewIndex!=0) BatchResultPreview(component.results.firstOrNull{it.index==previewIndex}?.file,onDismiss={previewIndex=0})
}

@Composable
private fun BatchResults(component:BatchStudioComponent,verifiedCount:Int,busy:Boolean,status:Status,save:(Int)->Unit,preview:(Int)->Unit) {
    GlassPanel(Modifier.fillMaxWidth(),radius=GlassNoir.CardRadius) {
        Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text(stringResource(R.string.studio_batch_processing_queue),Modifier.weight(1f),fontSize=18.sp,fontWeight=FontWeight.Bold)
                Text(stringResource(R.string.studio_batch_attempted,component.results.size,component.sources.size),fontSize=11.sp)
            }
            LinearProgressIndicator(progress={if(component.sources.isEmpty())0f else component.results.size.toFloat()/component.sources.size},modifier=Modifier.fillMaxWidth())
            Text(stringResource(R.string.studio_batch_ready_count,verifiedCount,component.sources.size),color=MaterialTheme.colorScheme.onSurfaceVariant)
            component.sources.forEachIndexed { index,uri->
                val result=component.results.firstOrNull{it.index==index+1}
                GlassPanel(Modifier.fillMaxWidth(),radius=12.dp) {
                    Column(Modifier.fillMaxWidth().padding(8.dp)) {
                        Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                            if(result?.verified==true) Box(Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)).clickable{preview(index+1)}) {
                                Picture(result.file,Modifier.fillMaxSize(),contentDescription=stringResource(R.string.studio_batch_bg_view_result),size=144,shimmerEnabled=false,showTransparencyChecker=true)
                            } else BatchThumb(uri,50)
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.studio_batch_number,index+1),fontWeight=FontWeight.Bold)
                                if(result?.verified==true) {
                                    Text("${result.width} × ${result.height} · ${humanFileSize(result.file!!.length())}",fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(stringResource(if(index+1 in component.savedIndividuals)R.string.studio_ready_saved else R.string.studio_ready_verified),color=MaterialTheme.colorScheme.primary,fontSize=11.sp)
                                } else Text(stringResource(result?.failure?.label()?:if(status==Status.Cancelled)R.string.studio_batch_cancelled else R.string.studio_batch_waiting),
                                    color=if(result?.failure!=null)MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,fontSize=12.sp)
                            }
                            if(result?.verified==true) TextButton(onClick={save(index+1)},enabled=!busy){Text(stringResource(R.string.save))}
                        }
                        if(result!=null&&component.recipe?.background?.enabled==true) Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick={component.openRefine(index+1)},enabled=!busy,modifier=Modifier.weight(1f)){
                                Icon(Icons.Outlined.BrushColor,null,Modifier.size(18.dp));Spacer(Modifier.width(5.dp));Text(stringResource(R.string.studio_batch_tap_refine))
                            }
                            TextButton(onClick={component.openRefine(index+1,true)},enabled=!busy,modifier=Modifier.weight(1f)){
                                Icon(Icons.Outlined.ImageResize,null,Modifier.size(18.dp));Spacer(Modifier.width(5.dp));Text(stringResource(R.string.studio_batch_position))
                            }
                        }
                    }
                }
            }
            if(component.refineError&&component.refine==null)Text(stringResource(R.string.studio_batch_refine_error),color=MaterialTheme.colorScheme.error)
            if(component.archiveSaved)Text(stringResource(R.string.studio_batch_archive_verified),color=MaterialTheme.colorScheme.primary)
            if(status==Status.SaveFailed)Text(stringResource(R.string.studio_ready_save_failed),color=MaterialTheme.colorScheme.error)
            if(status==Status.Cancelled)Text(stringResource(R.string.studio_batch_cancelled_note),color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable internal fun BatchPrimary(text:String,icon:ImageVector,enabled:Boolean,modifier:Modifier=Modifier,onClick:()->Unit) {
    val shape=RoundedCornerShape(28.dp)
    Row(modifier.heightIn(min=56.dp).clip(shape).background(if(enabled)Brush.horizontalGradient(listOf(Color(0xff2e94ff),Color(0xff3756d8),Color(0xff4431c3))) else Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.surfaceVariant,MaterialTheme.colorScheme.surfaceVariant)))
        .border(1.dp,if(enabled)Color(0xff77bcff) else MaterialTheme.colorScheme.outline,shape)
        .clickable(enabled=enabled,role=Role.Button,onClick=onClick).padding(horizontal=9.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.Center) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha=.14f)),contentAlignment=Alignment.Center){Icon(icon,null,tint=if(enabled)Color.White else MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.size(20.dp))}
        Spacer(Modifier.width(5.dp));Text(text,fontWeight=FontWeight.Bold,fontSize=14.sp,color=if(enabled)Color.White else MaterialTheme.colorScheme.onSurfaceVariant,textAlign=TextAlign.Center,maxLines=2)
    }
}
@Composable internal fun BatchActionTile(text:String,icon:ImageVector,enabled:Boolean,modifier:Modifier=Modifier,subtitle:String?=null,onClick:()->Unit) {
    val shape=RoundedCornerShape(12.dp)
    Column(modifier.heightIn(min=58.dp).clip(shape).background(MaterialTheme.colorScheme.surfaceContainerLow)
        .border(1.dp,MaterialTheme.colorScheme.outline,shape).clickable(enabled=enabled,role=Role.Button,onClick=onClick).padding(vertical=7.dp,horizontal=2.dp),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.Center){
        Icon(icon,null,tint=MaterialTheme.colorScheme.primary.copy(alpha=if(enabled)1f else .45f),modifier=Modifier.size(21.dp))
        Spacer(Modifier.height(4.dp));Text(text,fontSize=10.sp,fontWeight=FontWeight.SemiBold,textAlign=TextAlign.Center,maxLines=2,color=MaterialTheme.colorScheme.onSurface.copy(alpha=if(enabled)1f else .45f))
        subtitle?.let{Text(it,fontSize=9.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)}
    }
}
@Composable internal fun BatchNumber(value:String,label:Int,enabled:Boolean,modifier:Modifier,onChange:(String)->Unit) {
    OutlinedTextField(value,{onChange(it.filter(Char::isDigit).take(4))},enabled=enabled,modifier=modifier,label={Text(stringResource(label),fontSize=11.sp)},
        singleLine=true,shape=RoundedCornerShape(12.dp),keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number))
}
@Composable internal fun BatchThumb(uri:Uri,size:Int=53){Picture(uri,Modifier.size(size.dp).clip(RoundedCornerShape(10.dp)),contentDescription=null,
    size=144,shimmerEnabled=false,showTransparencyChecker=false,crossfadeEnabled=false)}
@Composable private fun BatchOrderButton(icon:ImageVector,label:Int,enabled:Boolean,onClick:()->Unit){IconButton(onClick=onClick,enabled=enabled,modifier=Modifier.size(GlassNoir.Touch)){Icon(icon,stringResource(label),Modifier.size(18.dp))}}
@Composable private fun SummaryRow(label:String,value:String){Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(label,Modifier.weight(1f),fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant);Text(value,Modifier.weight(1.25f),fontSize=12.sp,fontWeight=FontWeight.Bold,textAlign=TextAlign.End)}}

private fun BatchStep.label():Int=when(this){
    BatchStep.Resize->R.string.studio_batch_resize;BatchStep.Rotate90->R.string.studio_batch_rotate90
    BatchStep.Rotate180->R.string.studio_batch_rotate180;BatchStep.Rotate270->R.string.studio_batch_rotate270;BatchStep.Grayscale->R.string.studio_batch_grayscale
}
private fun BatchStep.icon():ImageVector=when(this){BatchStep.Resize->Icons.Outlined.ImageResize;BatchStep.Grayscale->Icons.Rounded.Palette;else->Icons.Rounded.RotateRight}
private fun BatchStudioComponent.Failure.label():Int=when(this){
    BatchStudioComponent.Failure.DecodeOrProcessing->R.string.studio_batch_decode_failure
    BatchStudioComponent.Failure.InputLimit->R.string.studio_batch_input_limit
    BatchStudioComponent.Failure.OutputLimit->R.string.studio_batch_output_limit
    BatchStudioComponent.Failure.Validation->R.string.studio_batch_validation_failure
    BatchStudioComponent.Failure.Background->R.string.studio_batch_bg_failure
    BatchStudioComponent.Failure.ExactSizeLimit->R.string.studio_batch_bg_exact_limit
}
