/* SPDX-License-Identifier: Apache-2.0 */
package com.t8rin.imagetoolbox.feature.weight_resize.presentation

import com.t8rin.imagetoolbox.core.domain.utils.localizedFormatLabel

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.*
import com.t8rin.imagetoolbox.core.ui.theme.*
import com.t8rin.imagetoolbox.core.ui.widget.image.Picture
import com.t8rin.imagetoolbox.feature.weight_resize.domain.*
import com.t8rin.imagetoolbox.feature.weight_resize.presentation.screenLogic.BatchStudioComponent
import kotlin.math.min
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BatchBackgroundSheet(initial:BatchBackground,width:String,height:String,onWidth:(String)->Unit,onHeight:(String)->Unit,
    component:BatchStudioComponent,onChooseImage:()->Unit,onDismiss:()->Unit,onApply:(BatchBackground)->Unit) {
    var enabled by remember { mutableStateOf(initial.enabled) }
    var mode by remember { mutableStateOf(initial.mode.takeUnless { it==BatchBackgroundMode.Off }?:BatchBackgroundMode.Solid) }
    var color by remember { mutableIntStateOf(initial.color) }
    var endColor by remember { mutableIntStateOf(initial.endColor) }
    var model by remember { mutableStateOf(initial.model) }
    var margin by remember {mutableIntStateOf(initial.paddingPercent)}
    var draftW by remember {mutableStateOf(width)}
    var draftH by remember {mutableStateOf(height)}
    var showCanvas by remember {mutableStateOf(false)}
    val downloading=component.modelDownload
    LaunchedEffect(Unit){component.checkDetailModel()}
    val okayCanvas=(draftW.toIntOrNull()?:0) in 1..8192&&(draftH.toIntOrNull()?:0) in 1..8192&&
        (draftW.toLongOrNull()?:0L)*(draftH.toLongOrNull()?:0L)<=BatchRecipe.MAX_CANVAS_PIXELS
    val canAdd=downloading==null&&(!enabled||(okayCanvas&&(mode!=BatchBackgroundMode.Image||component.backgroundUri!=null)&&
        (model!=BatchBackgroundModel.Detail||component.detailReady)))
    ModalBottomSheet(onDismissRequest={if(downloading==null)onDismiss()},containerColor=MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.fillMaxWidth().padding(horizontal=16.dp).imePadding(),
            verticalArrangement=Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically){
                Column(Modifier.weight(1f)){
                    Text(stringResource(R.string.studio_batch_bg),fontSize=24.sp,fontWeight=FontWeight.Bold)
                    Text(stringResource(R.string.studio_batch_bg_desc),fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick=onDismiss,enabled=downloading==null){Icon(Icons.Rounded.Close,stringResource(R.string.close))}
            }
            Column(Modifier.weight(1f,fill=false).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement=Arrangement.spacedBy(10.dp)) {
            GlassPanel(Modifier.fillMaxWidth(),radius=14.dp,surface=GlassSurface.Hero) {
                Row(Modifier.fillMaxWidth().padding(11.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                    Icon(Icons.Outlined.BackgroundColor,null,tint=MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f)){
                        Text(stringResource(R.string.studio_batch_bg_enabled),fontWeight=FontWeight.Bold,fontSize=14.sp)
                        Text(stringResource(R.string.studio_batch_bg_on_note),fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked=enabled,onCheckedChange={enabled=it},enabled=downloading==null)
                }
            }
            AnimatedVisibility(enabled) {
                Column(Modifier.fillMaxWidth().animateContentSize(),verticalArrangement=Arrangement.spacedBy(10.dp)){
                    StudioJellyGrid(labels=listOf(stringResource(R.string.studio_batch_bg_remove),stringResource(R.string.studio_batch_bg_replace)),
                        selectedIndex=if(mode==BatchBackgroundMode.Transparent)0 else 1,columns=2,
                        icons=listOf(Icons.Outlined.ContractImage,Icons.Rounded.Image),onSelect={mode=if(it==0)BatchBackgroundMode.Transparent else BatchBackgroundMode.Solid})
                    if(mode==BatchBackgroundMode.Transparent) {
                        GlassPanel(Modifier.fillMaxWidth(),radius=14.dp,surface=GlassSurface.Hero){
                            Row(Modifier.fillMaxWidth().padding(11.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){
                                Box(Modifier.size(48.dp).clip(RoundedCornerShape(8.dp))){Checkerboard(Modifier.fillMaxSize())}
                                Column(Modifier.weight(1f)){
                                    Text(stringResource(R.string.studio_batch_bg_transparent),fontWeight=FontWeight.Bold)
                                    Text(stringResource(R.string.studio_batch_bg_alpha_note),fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    } else {
                        Text(stringResource(R.string.studio_batch_bg_choose),fontWeight=FontWeight.Bold)
                        StudioJellyGrid(labels=listOf(stringResource(R.string.studio_batch_bg_color),stringResource(R.string.studio_batch_bg_gradient),stringResource(R.string.studio_batch_bg_image)),
                            selectedIndex=when(mode){BatchBackgroundMode.Gradient->1;BatchBackgroundMode.Image->2;else->0},
                            columns=3,icons=listOf(Icons.Rounded.Palette,Icons.Outlined.BackgroundColor,Icons.Rounded.Image),
                            onSelect={mode=listOf(BatchBackgroundMode.Solid,BatchBackgroundMode.Gradient,BatchBackgroundMode.Image)[it]})
                        when(mode){
                            BatchBackgroundMode.Solid -> ColorPickerRow(color,stringResource(R.string.studio_batch_bg_replacement_color)){color=it}
                            BatchBackgroundMode.Gradient -> {
                                Box(Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(12.dp)).background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(color),Color(endColor)))))
                                ColorPickerRow(color,stringResource(R.string.studio_batch_bg_start_color)){color=it}
                                ColorPickerRow(endColor,stringResource(R.string.studio_batch_bg_end_color)){endColor=it}
                            }
                            BatchBackgroundMode.Image -> GlassPanel(Modifier.fillMaxWidth(),radius=12.dp){
                                Row(Modifier.fillMaxWidth().padding(9.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)){
                                    component.backgroundUri?.let{BatchThumb(it,56)}
                                    OutlinedButton(onClick=onChooseImage,enabled=downloading==null,modifier=Modifier.weight(1f)){
                                        Text(stringResource(R.string.studio_batch_bg_choose_image))
                                    }
                                }
                            }
                            else -> Unit
                        }
                    }
                    GlassPanel(Modifier.fillMaxWidth(),radius=14.dp) {
                        Column(Modifier.fillMaxWidth().padding(9.dp).animateContentSize(),verticalArrangement=Arrangement.spacedBy(6.dp)){
                            Row(Modifier.fillMaxWidth().clickable(role=Role.Button){showCanvas=!showCanvas}.padding(3.dp),verticalAlignment=Alignment.CenterVertically){
                                Column(Modifier.weight(1f)){
                                    Text(stringResource(R.string.studio_batch_bg_canvas),fontWeight=FontWeight.Bold)
                                    Text("$draftW × $draftH ${"px".localizedFormatLabel()} · ${stringResource(R.string.studio_batch_bg_margin,margin)}",fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(if(showCanvas)Icons.Rounded.ArrowDropUp else Icons.Rounded.ArrowDropDown,null)
                            }
                            AnimatedVisibility(showCanvas){
                                Column(verticalArrangement=Arrangement.spacedBy(7.dp)){
                                    Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                                        BatchNumber(draftW,R.string.studio_ready_max_width,true,Modifier.weight(1f)){draftW=it}
                                        BatchNumber(draftH,R.string.studio_ready_max_height,true,Modifier.weight(1f)){draftH=it}
                                    }
                                    Slider(value=margin.toFloat(),onValueChange={margin=it.roundToInt()},valueRange=0f..30f,steps=29)
                                    Text(stringResource(R.string.studio_batch_position_hint),fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if(!okayCanvas) Text(stringResource(R.string.studio_batch_bg_canvas_limit),color=MaterialTheme.colorScheme.error,fontSize=11.sp)
                        }
                    }
                    Text(stringResource(R.string.studio_batch_bg_quality),fontWeight=FontWeight.Bold)
                    StudioJellyGrid(listOf(stringResource(R.string.studio_batch_bg_balanced),stringResource(R.string.studio_batch_bg_detail)),
                        model.ordinal,2,onSelect={model=BatchBackgroundModel.entries[it]},enabled={downloading==null})
                    if(model==BatchBackgroundModel.Detail){
                        Text(stringResource(R.string.studio_batch_bg_model_note),fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                        if(downloading!=null) {
                            LinearProgressIndicator(progress={downloading},modifier=Modifier.fillMaxWidth())
                            OutlinedButton(onClick=component::cancelModelDownload,modifier=Modifier.fillMaxWidth()){Text(stringResource(R.string.cancel))}
                        } else if(component.detailReady) Text(stringResource(R.string.studio_batch_bg_model_ready),color=MaterialTheme.colorScheme.primary,fontSize=12.sp)
                        else OutlinedButton(onClick=component::downloadDetailModel,modifier=Modifier.fillMaxWidth()){Text(stringResource(R.string.studio_batch_bg_download))}
                        if(component.modelError)Text(stringResource(R.string.studio_batch_bg_model_error),color=MaterialTheme.colorScheme.error,fontSize=12.sp)
                    }
                    GlassPanel(Modifier.fillMaxWidth(),radius=14.dp,surface=GlassSurface.Hero){
                        Row(Modifier.fillMaxWidth().padding(10.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(9.dp)){
                            Icon(Icons.Outlined.BrushColor,null,tint=MaterialTheme.colorScheme.primary)
                            Column(Modifier.weight(1f)){
                                Text(stringResource(R.string.studio_batch_bg_refine),fontWeight=FontWeight.Bold)
                                Text(stringResource(R.string.studio_batch_bg_refine_note),fontSize=11.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            }
            BatchPrimary(stringResource(if(!enabled)R.string.studio_batch_done else if(initial.enabled)R.string.studio_batch_bg_update else R.string.studio_batch_bg_add),
                Icons.Rounded.Check,canAdd,Modifier.fillMaxWidth()){
                if(enabled){onWidth(draftW);onHeight(draftH)}
                onApply(BatchBackground(if(enabled)mode else BatchBackgroundMode.Off,color,endColor,model,margin))
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@Composable
private fun ColorPickerRow(color:Int,label:String,onChoose:(Int)->Unit){
    var custom by remember{mutableStateOf(false)}
    var hex by remember(color){mutableStateOf((color and 0xffffff).toString(16).padStart(6,'0').uppercase())}
    Text(label,fontSize=12.sp,fontWeight=FontWeight.Medium)
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp),verticalAlignment=Alignment.CenterVertically){
        listOf(-1,0xff121820.toInt(),0xffb1becd.toInt(),0xff22ae80.toInt(),0xff397adf.toInt()).forEach{choice->
            val selected=color==choice;val shape=RoundedCornerShape(10.dp)
            Box(Modifier.weight(1f).height(42.dp).clip(shape).background(Color(choice))
                .border(if(selected)2.dp else 1.dp,if(selected)MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,shape)
                .semantics { contentDescription = "#"+(choice and 0xffffff).toString(16).padStart(6,'0').uppercase() }.clickable(role=Role.Button){onChoose(choice)},contentAlignment=Alignment.Center){
                if(selected)Icon(Icons.Rounded.Check,null,tint=if(choice==-1)Color(0xff1263bb) else Color.White,modifier=Modifier.size(20.dp))
            }
        }
        OutlinedButton(onClick={custom=true},modifier=Modifier.heightIn(min=42.dp),contentPadding=PaddingValues(horizontal=7.dp)){
            Text(stringResource(R.string.custom),fontSize=10.sp)
        }
    }
    if(custom) AlertDialog(onDismissRequest={custom=false},title={Text(stringResource(R.string.studio_batch_bg_custom))},
        text={OutlinedTextField(hex,{hex=it.filter{c->c.isDigit()||c.lowercaseChar() in 'a'..'f'}.take(6)},singleLine=true,label={Text(stringResource(R.string.studio_batch_bg_hex))})},
        confirmButton={TextButton(enabled=hex.length==6&&hex.toIntOrNull(16)!=null,onClick={onChoose(hex.toInt(16) or 0xff000000.toInt());custom=false}){Text(stringResource(R.string.studio_batch_done))}},
        dismissButton={TextButton(onClick={custom=false}){Text(stringResource(R.string.cancel))}})
}

@Composable
internal fun Checkerboard(modifier:Modifier=Modifier){
    Canvas(modifier){
        val cell=10.dp.toPx()
        val rows=(size.height/cell).toInt()+1
        val cols=(size.width/cell).toInt()+1
        for(y in 0 until rows)for(x in 0 until cols)drawRect(
            if((x+y)%2==0)Color(0xffb4c0cf) else Color(0xff6d7f94),
            topLeft=Offset(x*cell,y*cell),size=androidx.compose.ui.geometry.Size(cell,cell))
    }
}

@Composable
internal fun BatchRefineDialog(component:BatchStudioComponent) {
    val draft=component.refine?:return
    var positionMode by remember(draft.index){mutableStateOf(draft.positionFirst)}
    var erase by remember{mutableStateOf(true)}
    var guide by remember{mutableStateOf(true)}
    var panMode by remember{mutableStateOf(false)}
    var zoom by remember{mutableFloatStateOf(1f)}
    var pan by remember{mutableStateOf(Offset.Zero)}
    var radius by remember{mutableFloatStateOf(.035f)}
    val live=remember{mutableStateListOf<Offset>()}
    val busy=component.refineBusy
    Dialog(onDismissRequest={component.closeRefine()},properties=DialogProperties(usePlatformDefaultWidth=false,dismissOnBackPress=!busy,dismissOnClickOutside=false)){
        GlassNoirTheme {
            Surface(modifier=Modifier.fillMaxWidth().padding(8.dp),shape=RoundedCornerShape(22.dp),color=MaterialTheme.colorScheme.background){
                Column(Modifier.fillMaxWidth().padding(12.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
                    Row(verticalAlignment=Alignment.CenterVertically){Text(stringResource(R.string.studio_batch_refine_title,draft.index),Modifier.weight(1f),fontSize=20.sp,fontWeight=FontWeight.Bold)
                        IconButton(onClick=component::closeRefine,enabled=!busy){Icon(Icons.Rounded.Close,stringResource(R.string.close))}}
                    StudioJellyGrid(listOf(stringResource(R.string.studio_batch_tap_refine),stringResource(R.string.studio_batch_position)),
                        if(positionMode)1 else 0,2,onSelect={positionMode=it==1},enabled={!busy})
                    if(positionMode) {
                        BatchPositionEditor(component,draft,busy)
                    } else {
                    Text(stringResource(R.string.studio_batch_refine_guide),fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                        Text(stringResource(R.string.studio_batch_refine_original),Modifier.weight(1f),fontSize=12.sp)
                        Switch(checked=guide,onCheckedChange={guide=it})
                        TextButton(onClick={component.undoBrush()},enabled=!busy&&draft.undo!=null){Text(stringResource(R.string.studio_batch_undo))}
                    }
                    BoxWithConstraints(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center){
                        val ratio=draft.original.width.toFloat()/draft.original.height
                        val displayW=minOf(maxWidth,350.dp*ratio)
                        val shape=RoundedCornerShape(12.dp)
                        val canvasLabel=stringResource(R.string.studio_batch_refine_canvas)
                        Box(Modifier.width(displayW).aspectRatio(ratio).clip(shape).border(1.dp,MaterialTheme.colorScheme.outline,shape)
                            .semantics{contentDescription=canvasLabel}
                            .pointerInput(draft.index,busy,erase,panMode,zoom,radius){
                                if(!busy)awaitEachGesture {
                                    val down=awaitFirstDown(requireUnconsumed=false)
                                    val path=mutableListOf<Pair<Float,Float>>()
                                    fun point(p:Offset):Pair<Float,Float> {
                                        val center=Offset(size.width/2f,size.height/2f)
                                        val translated=(p-center-pan)/zoom+center
                                        return (translated.x/size.width).coerceIn(0f,1f) to (translated.y/size.height).coerceIn(0f,1f)
                                    }
                                    var previous=down.position
                                    if(!panMode){live.clear();live.add(previous);path.add(point(previous))}
                                    down.consume()
                                    do {
                                        val event=awaitPointerEvent()
                                        val change=event.changes.firstOrNull{it.id==down.id}?:break
                                        if(panMode){
                                            val dx=(size.width*(zoom-1)/2).coerceAtLeast(0f)
                                            val dy=(size.height*(zoom-1)/2).coerceAtLeast(0f)
                                            val next=pan+change.position-previous
                                            pan=Offset(next.x.coerceIn(-dx,dx),next.y.coerceIn(-dy,dy))
                                        } else {
                                            live.add(change.position);path.add(point(change.position))
                                        }
                                        previous=change.position;change.consume()
                                    }while(change.pressed)
                                    live.clear()
                                    if(!panMode&&path.isNotEmpty())component.brush(path,radius/zoom,erase)
                                }
                            }){
                            Checkerboard(Modifier.fillMaxSize())
                            Box(Modifier.fillMaxSize().graphicsLayer{scaleX=zoom;scaleY=zoom;translationX=pan.x;translationY=pan.y}){
                                if(guide)Image(draft.original.asImageBitmap(),null,Modifier.fillMaxSize(),contentScale=ContentScale.FillBounds,alpha=.32f)
                                Image(draft.cutout.asImageBitmap(),null,Modifier.fillMaxSize(),contentScale=ContentScale.FillBounds)
                            }
                            Canvas(Modifier.fillMaxSize()){
                                val stroke=radius*minOf(size.width,size.height)*2
                                val tint=if(erase)Color(0xffff7479).copy(alpha=.65f) else Color(0xff5fe2a4).copy(alpha=.65f)
                                live.zipWithNext().forEach{(a,b)->drawLine(tint,a,b,strokeWidth=stroke,cap=androidx.compose.ui.graphics.StrokeCap.Round)}
                                live.firstOrNull()?.let{drawCircle(tint,stroke/2,it)}
                            }
                        }
                    }
                    StudioJellyGrid(listOf(stringResource(R.string.studio_batch_refine_erase),stringResource(R.string.studio_batch_refine_restore),stringResource(R.string.studio_batch_pan)),
                        if(panMode)2 else if(erase)0 else 1,3,onSelect={panMode=it==2;if(it!=2)erase=it==0},enabled={!busy})
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Text(stringResource(R.string.studio_batch_refine_brush),fontSize=12.sp,modifier=Modifier.width(90.dp))
                        Slider(value=radius,onValueChange={radius=it},valueRange=.01f.. .15f,modifier=Modifier.weight(1f),enabled=!busy)
                    }
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Text(stringResource(R.string.studio_batch_zoom,zoom),fontSize=12.sp,modifier=Modifier.width(90.dp))
                        Slider(value=zoom,onValueChange={zoom=it;pan=Offset.Zero},valueRange=1f..3f,modifier=Modifier.weight(1f),enabled=!busy)
                    }
                    }
                    if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
                    if(component.refineError)Text(stringResource(R.string.studio_batch_refine_error),color=MaterialTheme.colorScheme.error,fontSize=12.sp)
                    BatchPrimary(stringResource(R.string.studio_batch_refine_apply),Icons.Rounded.Check,!busy,Modifier.fillMaxWidth(),component::applyRefine)
                }
            }
        }
    }
}

@Composable
internal fun BatchResultPreview(file:java.io.File?,onDismiss:()->Unit) {
    if(file==null)return
    Dialog(onDismissRequest=onDismiss,properties=DialogProperties(usePlatformDefaultWidth=false)){
        GlassNoirTheme {
            Surface(Modifier.fillMaxWidth().padding(15.dp),shape=RoundedCornerShape(18.dp),color=MaterialTheme.colorScheme.surface){
                Column(Modifier.padding(12.dp)){
                    Row(verticalAlignment=Alignment.CenterVertically){
                        Text(stringResource(R.string.studio_batch_bg_view_result),Modifier.weight(1f),fontWeight=FontWeight.Bold)
                        IconButton(onClick=onDismiss){Icon(Icons.Rounded.Close,stringResource(R.string.close))}
                    }
                    Picture(file,Modifier.fillMaxWidth().heightIn(min=150.dp,max=570.dp),contentDescription=null,showTransparencyChecker=true,contentScale=ContentScale.Fit)
                }
            }
        }
    }
}

/** Touch the actual clipped foreground on the final aspect-ratio canvas; no inference on drag. */
@Composable
private fun BatchPositionEditor(component: BatchStudioComponent,draft: BatchStudioComponent.RefineDraft,busy:Boolean) {
    val recipe=component.recipe ?: return
    val bounds=draft.bounds
    val width=recipe.requirements.maxWidth
    val height=recipe.requirements.maxHeight
    val ratio=width.toFloat()/height
    val label=stringResource(R.string.studio_batch_position_canvas)
    Text(stringResource(R.string.studio_batch_position_hint),fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
    if(bounds==null){
        Text(stringResource(R.string.studio_batch_bg_failure),color=MaterialTheme.colorScheme.error)
        return
    }
    val place=BatchSubjectLayout.transformedPlacement(bounds,width,height,recipe.background.paddingPercent,draft.transform)
    val image=remember(draft.cutout){draft.cutout.asImageBitmap()}
    val bg=remember(draft.backgroundPreview){draft.backgroundPreview?.asImageBitmap()}
    BoxWithConstraints(Modifier.fillMaxWidth(),contentAlignment=Alignment.Center){
        val displayWidth=minOf(maxWidth,380.dp*ratio)
        val shape=RoundedCornerShape(12.dp)
        Box(Modifier.width(displayWidth).aspectRatio(ratio).clip(shape).border(1.dp,MaterialTheme.colorScheme.outline,shape)
            .semantics{contentDescription=label}
            .pointerInput(draft.index,bounds,busy,width,height){
                if(!busy)detectTransformGestures { centroid,pan,zoom,_ ->
                    val current=component.refine?.transform ?: return@detectTransformGestures
                    component.updateTransform(BatchSubjectLayout.gesture(bounds,width,height,recipe.background.paddingPercent,current,
                        centroid.x/size.width,centroid.y/size.height,pan.x/size.width,pan.y/size.height,zoom))
                }
            }){
            Checkerboard(Modifier.fillMaxSize())
            Canvas(Modifier.fillMaxSize()){
                when(recipe.background.mode){
                    BatchBackgroundMode.Solid -> drawRect(Color(recipe.background.color or 0xff000000.toInt()))
                    BatchBackgroundMode.Gradient -> drawRect(Brush.linearGradient(
                        listOf(Color(recipe.background.color or 0xff000000.toInt()),Color(recipe.background.endColor or 0xff000000.toInt())),
                        start=Offset.Zero,end=Offset(size.width,size.height)))
                    BatchBackgroundMode.Image -> bg?.let { bitmap ->
                        val scale=maxOf(size.width/bitmap.width,size.height/bitmap.height)
                        val w=(bitmap.width*scale).roundToInt();val h=(bitmap.height*scale).roundToInt()
                        drawRect(Color.White)
                        drawImage(bitmap,dstOffset=IntOffset(((size.width-w)/2).roundToInt(),((size.height-h)/2).roundToInt()),dstSize=IntSize(w,h))
                    }
                    else -> Unit
                }
                val sx=size.width/width;val sy=size.height/height
                drawImage(image,srcOffset=IntOffset(bounds.left,bounds.top),srcSize=IntSize(bounds.width,bounds.height),
                    dstOffset=IntOffset((place.left*sx).roundToInt(),(place.top*sy).roundToInt()),
                    dstSize=IntSize((place.width*sx).roundToInt().coerceAtLeast(1),(place.height*sy).roundToInt().coerceAtLeast(1)))
                val line=Color(0xff419bff).copy(alpha=.45f)
                drawLine(line,Offset(size.width/2f,0f),Offset(size.width/2f,size.height),strokeWidth=1.dp.toPx())
                drawLine(line,Offset(0f,size.height/2f),Offset(size.width,size.height/2f),strokeWidth=1.dp.toPx())
            }
        }
    }
    val marginX=(minOf(place.left,width-place.left-place.width)*100f/width).roundToInt().coerceAtLeast(0)
    val marginY=(minOf(place.top,height-place.top-place.height)*100f/height).roundToInt().coerceAtLeast(0)
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
        Text(stringResource(R.string.studio_batch_position_metrics,marginX,marginY),Modifier.weight(1f),fontSize=12.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick={component.updateTransform(SubjectTransform())},enabled=!busy){
            Text(stringResource(R.string.studio_batch_position_reset))
        }
    }
}
