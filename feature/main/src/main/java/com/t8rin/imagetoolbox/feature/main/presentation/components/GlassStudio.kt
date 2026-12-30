/*
 * ImageToolbox is an image editor for android
 * Copyright (c) 2026 T8RIN (Malik Mukhametzyanov)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.t8rin.imagetoolbox.feature.main.presentation.components

import com.t8rin.imagetoolbox.core.domain.utils.localizedFormatLabel

import android.content.ClipboardManager
import android.content.Context
import android.content.res.Configuration
import java.util.Locale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.ui.graphics.SolidColor
import com.t8rin.imagetoolbox.core.ui.utils.navigation.searchText
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.t8rin.imagetoolbox.core.domain.utils.humanFileSize
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.*
import com.t8rin.imagetoolbox.core.settings.presentation.provider.LocalSettingsState
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoir
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoirTheme
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface
import com.t8rin.imagetoolbox.core.ui.utils.helper.AppToastHost
import com.t8rin.imagetoolbox.core.ui.utils.helper.clipList
import com.t8rin.imagetoolbox.core.ui.utils.helper.rememberClipboardData
import com.t8rin.imagetoolbox.core.ui.utils.navigation.Screen
import com.t8rin.imagetoolbox.core.ui.utils.navigation.matchesSearchQuery
import com.t8rin.imagetoolbox.feature.settings.presentation.SettingsContent
import com.t8rin.imagetoolbox.feature.settings.presentation.screenLogic.SettingsComponent

private val searchWhitespace = Regex("""\s+""")

internal enum class StudioPage { Home, Tools, Favorites, Settings }
private enum class StudioLibraryTab(val label: Int) { Saved(R.string.studio_library_saved), Recent(R.string.studio_library_recent), Workflows(R.string.studio_library_workflows), Activity(R.string.studio_library_activity) }

@Composable
internal fun GlassStudio(
    onNavigate: (Screen) -> Unit,
    pageState: MutableState<StudioPage>,
    settingsComponent: SettingsComponent,
    onOrganize: () -> Unit,
    onToggleFavorite: (Screen) -> Unit,
    onGetClipList: (List<Uri>) -> Unit,
    onUpdate: () -> Unit,
    isUpdateAvailable: Boolean,
    lastUsedTools: List<UiLastUsedTool>,
    studioLibraryStats: Pair<Int, Long>
) {
    val context = LocalContext.current
    val settings = LocalSettingsState.current

    var page by pageState
    val tabStateHolder = rememberSaveableStateHolder()
    var libraryTab by rememberSaveable { mutableStateOf(StudioLibraryTab.Saved) }
    var category by rememberSaveable { mutableIntStateOf(R.string.all) }
    var query by rememberSaveable { mutableStateOf("") }
    var showMenu by remember { mutableStateOf(false) }
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    var pickerTargetId by rememberSaveable { mutableStateOf<Int?>(null) }

    fun openPicker(target: Screen? = null) {
        pickerTargetId = target?.id
        pickerOpen = true
    }

    var startSearch by remember { mutableStateOf(false) }
    val pageFocus = LocalFocusManager.current
    fun openTools(search: Boolean) {
        startSearch = search && settings.screensSearchEnabled
        pageFocus.clearFocus(force = true)
        category = R.string.all
        query = ""
        page = StudioPage.Tools
    }

    fun goBack() {
        if (query.isNotEmpty()) query = "" else page = StudioPage.Home
    }

    fun openSettings() {
        pageFocus.clearFocus(force = true)
        query = ""
        page = StudioPage.Settings
    }

    BackHandler(enabled = page != StudioPage.Home && !pickerOpen) { goBack() }

    GlassNoirTheme {
        val colors = MaterialTheme.colorScheme
        BoxWithConstraints(
            Modifier.fillMaxSize()
                .then(if (page == StudioPage.Tools && !pickerOpen) Modifier.catalogPage() else Modifier.background(colors.background))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
        ) {
            val shortWindow = maxHeight < 510.dp || LocalDensity.current.fontScale > 1.35f
            val wide = maxWidth >= 700.dp
            val padding = when {
                maxWidth < 360.dp -> GlassNoir.CompactPadding
                page == StudioPage.Tools -> 18.dp
                else -> GlassNoir.ScreenPadding
            }
            if (pickerOpen) {
                StudioImagePicker(
                    modifier = Modifier.fillMaxSize().padding(horizontal = padding),
                    target = Screen.entries.firstOrNull { it.id == pickerTargetId },
                    onExit = { pickerOpen = false },
                    onNavigate = { screen ->
                        pickerOpen = false
                        onNavigate(screen)
                    },
                    lastUsedTools = lastUsedTools
                )
                return@BoxWithConstraints
            }
            val navigation: @Composable (Boolean) -> Unit = { rail ->
                StudioNavigation(
                    rail = rail,
                    page = page,
                    onHome = { pageFocus.clearFocus(force = true); page = StudioPage.Home },
                    onTools = {
                        if (page != StudioPage.Tools) openTools(search = false)
                        else pageFocus.clearFocus(force = true)
                    },
                    onFavorites = {
                        if (page != StudioPage.Favorites) {
                            query = ""
                            pageFocus.clearFocus(force = true)
                            page = StudioPage.Favorites
                        }
                    },
                    onSettings = ::openSettings
                )
            }

            Row(Modifier.fillMaxSize().padding(horizontal = if (page == StudioPage.Settings) 5.dp else padding), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (wide) Box(Modifier.align(Alignment.CenterVertically)) { navigation(true) }
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    if (page == StudioPage.Home) {
                        StudioHome(
                            modifier = Modifier.weight(1f),
                            lastUsedTools = lastUsedTools,
                            onSettings = ::openSettings,
                            onPickPhotos = { openPicker() },
                            onNavigate = onNavigate,
                            onTools = ::openTools
                        )
                    } else if (page == StudioPage.Settings) {
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            tabStateHolder.SaveableStateProvider("studio-settings-tab") {
                                SettingsContent(
                                    component = settingsComponent,
                                    studioTab = true,
                                    disableBottomInsets = true,
                                    appBarNavigationIcon = { hasInnerPage, onInnerBack ->
                                        GlassIconButton(
                                            Icons.Rounded.ArrowBack,
                                            stringResource(if (hasInnerPage) R.string.exit else R.string.studio_home),
                                            onClick = {
                                                if (hasInnerPage) onInnerBack() else goBack()
                                            },
                                            mirror = LocalLayoutDirection.current == LayoutDirection.Rtl
                                        )
                                    }
                                )
                            }
                        }
                    } else {
                        val clipboard by rememberClipboardData()
                        val emptyClipboard = stringResource(R.string.clipboard_paste_invalid_empty)
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                            StudioHeaderAction(R.drawable.studio_catalog_back, stringResource(R.string.studio_home), {
                                pageFocus.clearFocus(force = true)
                                query = ""
                                page = StudioPage.Home
                            }, mirror = rtl)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stringResource(if (page == StudioPage.Tools) R.string.studio_all_tools else R.string.studio_library_title),
                                Modifier.weight(1f), fontSize = 24.sp, fontWeight = FontWeight.Bold
                            )
                            if (!settings.allowAutoClipboardPaste || clipboard.isNotEmpty()) {
                                StudioHeaderAction(R.drawable.studio_catalog_clipboard, stringResource(R.string.clipboard), {
                                    val uris = if (settings.allowAutoClipboardPaste) clipboard else
                                        context.getSystemService(ClipboardManager::class.java).clipList()
                                    if (uris.isEmpty()) {
                                        AppToastHost.showToast(emptyClipboard, icon = Icons.Rounded.ContentPasteOff)
                                    } else onGetClipList(uris)
                                }, prominent = true)
                                Spacer(Modifier.width(10.dp))
                            }
                            Box {
                                StudioHeaderAction(R.drawable.studio_catalog_more, stringResource(R.string.studio_tool_options), {
                                    showMenu = true
                                })
                                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.studio_choose_photos)) },
                                        onClick = { showMenu = false; openPicker() }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.studio_organize)) },
                                        onClick = { showMenu = false; onOrganize() }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.recently_used)) },
                                        onClick = { showMenu = false; onNavigate(Screen.UsageStatistics) }
                                    )
                                    if (settings.isAiAssistantEnabled) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.ai_assistant)) },
                                            onClick = { showMenu = false; onNavigate(Screen.Assistant(source = Screen.Main)) }
                                        )
                                    }
                                    if (isUpdateAvailable) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.update)) },
                                            onClick = { showMenu = false; onUpdate() }
                                        )
                                    }
                                }
                            }
                        }

                        val compactSearch = shortWindow || WindowInsets.ime.getBottom(LocalDensity.current) > 0
                        if (page == StudioPage.Tools && query.isEmpty() && !compactSearch) {
                            CatalogBatchBanner { onNavigate(Screen.BatchStudio()) }
                            Spacer(Modifier.height(12.dp))
                        }
                        if (page == StudioPage.Favorites) {
                            if (!compactSearch) {
                                Text(stringResource(R.string.studio_library_subtitle), color = colors.onSurfaceVariant)
                                Spacer(Modifier.height(8.dp))
                                StudioLibrarySummary(settings.favoriteScreenList.size, studioLibraryStats)
                                Spacer(Modifier.height(10.dp))
                            }
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StudioLibraryTab.entries.forEach { tab ->
                                    LayoutChip(tab.label, libraryTab == tab) { libraryTab = tab; query = "" }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                        if (settings.screensSearchEnabled && (page != StudioPage.Favorites || libraryTab == StudioLibraryTab.Saved || libraryTab == StudioLibraryTab.Recent)) {
                            val focusManager = LocalFocusManager.current
                            val searchLabel = stringResource(R.string.studio_find_tool)
                            key(page, libraryTab) {
                            val requester = remember { FocusRequester() }
                            LaunchedEffect(startSearch) {
                                if (startSearch) {
                                    requester.requestFocus()
                                    startSearch = false
                                }
                            }
                            val interaction = remember { MutableInteractionSource() }
                            val focused by interaction.collectIsFocusedAsState()
                            BasicTextField(
                                modifier = Modifier.focusRequester(requester).fillMaxWidth()
                                    .catalogGlass(26.dp)
                                    .then(if (focused) Modifier.border(1.dp, colors.primary, RoundedCornerShape(26.dp)) else Modifier)
                                    .semantics { contentDescription = searchLabel },
                                value = query, onValueChange = { query = it }, singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                                interactionSource = interaction, cursorBrush = SolidColor(colors.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                                decorationBox = { field ->
                                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 17.dp, end = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Icon(painterResource(R.drawable.studio_catalog_search), null,
                                            Modifier.size(22.dp), tint = colors.onSurfaceVariant)
                                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                            if (query.isEmpty()) Text(searchLabel, color = colors.onSurfaceVariant)
                                            field()
                                        }
                                        if (query.isNotEmpty()) TextButton(onClick = { query = "" }) {
                                            Text(stringResource(R.string.studio_clear))
                                        }
                                    }
                                }
                            )
                            }
                            Spacer(Modifier.height(8.dp))
                        }

                        if (page == StudioPage.Favorites && libraryTab != StudioLibraryTab.Saved) {
                            StudioLibraryDetail(
                                modifier = Modifier.weight(1f),
                                tab = libraryTab,
                                lastUsedTools = if (settings.showToolsHistory) lastUsedTools else emptyList(),
                                historyEnabled = settings.showToolsHistory,
                                query = query,
                                onNavigate = onNavigate
                            )
                        } else {
                            val preferences = remember(context) {
                                context.getSharedPreferences("glass_studio", Context.MODE_PRIVATE)
                            }
                            var listMode by remember(preferences) {
                                mutableStateOf(preferences.getBoolean("catalogue_list", false))
                            }
                            StudioCatalogue(
                                modifier = Modifier.weight(1f),
                                compactSearch = compactSearch,
                                favoritesOnly = page == StudioPage.Favorites,
                                category = category,
                                onCategory = { category = it },
                                query = if (settings.screensSearchEnabled) query.trim() else "",
                                listMode = listMode,
                                onListMode = {
                                    listMode = it
                                    preferences.edit().putBoolean("catalogue_list", it).apply()
                                },
                                onNavigate = { screen -> pageFocus.clearFocus(force = true); onNavigate(screen) },
                                onPickForTool = { pageFocus.clearFocus(force = true); openPicker(it) },
                                onToggleFavorite = onToggleFavorite
                            )
                        }
                    }
                    if (!wide && WindowInsets.ime.getBottom(LocalDensity.current) == 0) navigation(false)
                }
            }
        }
    }
}

@Composable
private fun StudioLibrarySummary(favoritesCount: Int, stats: Pair<Int, Long>) {
    GlassPanel(Modifier.fillMaxWidth()) {
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                R.string.studio_library_saved_tools to favoritesCount.toString(),
                R.string.studio_library_exports to stats.first.toString(),
                R.string.studio_library_volume to humanFileSize(stats.second)
            ).forEach { (label, value) ->
                Column(Modifier.weight(1f).widthIn(min = 90.dp)) {
                    Text(stringResource(label), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun StudioLibraryDetail(
    modifier: Modifier,
    tab: StudioLibraryTab,
    lastUsedTools: List<UiLastUsedTool>,
    historyEnabled: Boolean,
    query: String,
    onNavigate: (Screen) -> Unit
) {
    LazyColumn(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(GlassNoir.Gap)) {
        when (tab) {
            StudioLibraryTab.Recent -> {
                val results = if (historyEnabled) lastUsedTools.filter { it.screen.matchesSearchQuery(query.trim()) } else emptyList()
                if (results.isEmpty()) item {
                    GlassPanel(Modifier.fillMaxWidth()) {
                        Text(stringResource(if (historyEnabled) R.string.studio_recent_empty else R.string.studio_library_recent_hidden),
                            Modifier.padding(14.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                items(results, key = { it.screen.id }) { tool ->
                    StudioToolCard(tool.screen, onOpen = { onNavigate(tool.screen) }, listMode = true)
                }
            }
            StudioLibraryTab.Workflows -> {
                item {
                    GlassPanel(Modifier.fillMaxWidth(), surface = GlassSurface.Hero) {
                        Text(stringResource(R.string.studio_library_workflow_note), Modifier.padding(14.dp))
                    }
                }
                items(listOf(Screen.ResizeAndConvert(), Screen.WeightResize(), Screen.SingleEdit(), Screen.PdfTools.ImagesToPdf(), Screen.BatchStudio(), Screen.BatchRename()), key = { it.id }) { screen ->
                    StudioToolCard(screen, onOpen = { onNavigate(screen) }, listMode = true)
                }
            }
            StudioLibraryTab.Activity -> item {
                GlassPanel(Modifier.fillMaxWidth(), surface = GlassSurface.Hero) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.studio_library_activity_note), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(modifier = Modifier.fillMaxWidth(), onClick = { onNavigate(Screen.UsageStatistics) }) {
                            Text(stringResource(R.string.usage_statistics))
                        }
                    }
                }
            }
            StudioLibraryTab.Saved -> Unit
        }
    }
}

@Composable
private fun StudioHome(
    modifier: Modifier,
    lastUsedTools: List<UiLastUsedTool>,
    onSettings: () -> Unit,
    onPickPhotos: () -> Unit,
    onNavigate: (Screen) -> Unit,
    onTools: (Boolean) -> Unit
) {
    val settings = LocalSettingsState.current
    val colors = MaterialTheme.colorScheme
    val fontScale = LocalDensity.current.fontScale
    val configuredTitle = settings.mainScreenTitle
    val quickTools = remember {
        listOf(
            Screen.WeightResize() to R.string.studio_compress,
            Screen.ResizeAndConvert() to R.string.studio_resize,
            Screen.FormatConversion() to R.string.studio_convert,
            Screen.PdfTools.ImagesToPdf() to R.string.studio_create_pdf,
            Screen.EraseBackground() to R.string.studio_remove_bg,
            Screen.DocumentScanner to R.string.document_scanner
        )
    }

    LazyColumn(
        modifier.fillMaxWidth(),
        contentPadding = PaddingValues(top = 12.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item("brand") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PhotoArt(Modifier.size(48.dp), stacked = false)
                Column(Modifier.weight(1f)) {
                    val brand = stringResource(R.string.studio_brand)
                    val title = if (configuredTitle == stringResource(R.string.app_name) || configuredTitle.isBlank()) {
                        buildAnnotatedString {
                            val split = brand.lastIndexOf(' ')
                            if (split < 0) append(brand) else {
                                append(brand.substring(0, split + 1))
                                withStyle(SpanStyle(color = colors.primary)) { append(brand.substring(split + 1)) }
                            }
                        }
                    } else AnnotatedString(configuredTitle.localizedFormatLabel())
                    Text(title, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                    Text(stringResource(R.string.studio_tagline), fontSize = 13.sp, color = colors.onSurfaceVariant)
                }
                GlassIconButton(Icons.Outlined.Settings, stringResource(R.string.settings), onSettings)
            }
        }
        item("search") {
            GlassPanel(Modifier.fillMaxWidth(), onClick = { onTools(settings.screensSearchEnabled) }) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = 15.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Search, null, tint = colors.onSurfaceVariant)
                    Text(
                        stringResource(if (settings.screensSearchEnabled) R.string.studio_find_tool else R.string.studio_all_tools),
                        Modifier.weight(1f), color = colors.onSurfaceVariant
                    )
                    if (settings.screensSearchEnabled && fontScale < 1.4f) {
                        Text(stringResource(R.string.studio_all_tools), modifier = Modifier.border(1.dp, colors.outline, RoundedCornerShape(8.dp)).padding(horizontal = 7.dp, vertical = 4.dp), color = colors.onSurfaceVariant, fontSize = 11.sp)
                    }
                }
            }
        }
        item("hero") {
            GlassPanel(Modifier.fillMaxWidth(), radius = GlassNoir.HeroRadius, surface = GlassSurface.Hero) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 176.dp).padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.studio_start_image), fontSize = 22.sp, lineHeight = 25.sp, fontWeight = FontWeight.ExtraBold)
                        Text(stringResource(R.string.studio_choose_description), color = colors.onSurfaceVariant, fontSize = 13.sp, lineHeight = 19.sp)
                        Row(
                                Modifier.heightIn(min = GlassNoir.Touch)
                                    .clip(RoundedCornerShape(GlassNoir.ActionRadius))
                                    .background(GlassNoir.Action)
                                    .combinedClickable(role = Role.Button, onClick = onPickPhotos)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Outlined.PhotoPrints, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                Text(stringResource(R.string.studio_choose_photos), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                    if (fontScale <= 1.3f) {
                        PhotoArt(Modifier.weight(0.62f, fill = false).widthIn(max = 132.dp)
                            .fillMaxWidth().aspectRatio(150f / 140), stacked = true)
                    }
                }
            }
        }
        item("ready") {
            GlassPanel(Modifier.fillMaxWidth(), radius = GlassNoir.TileRadius,
                onClick = { onNavigate(Screen.WeightResize(readyToUpload = true)) }) {
                Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.AutoFixHigh, null, tint = colors.primary, modifier = Modifier.size(26.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.studio_ready_title), fontWeight = FontWeight.Bold)
                        Text(stringResource(R.string.studio_ready_subtitle), color = colors.onSurfaceVariant, fontSize = 12.sp)
                    }
                    Icon(Icons.Rounded.ArrowForwardIos, null, tint = colors.onSurfaceVariant)
                }
            }
        }
        item("pdf") {
            StudioToolCard(Screen.PdfTools, onOpen = { onNavigate(Screen.PdfTools) }, listMode = true,
                title = stringResource(R.string.studio_pdf_studio))
        }
        item("batch") {
            StudioToolCard(Screen.BatchStudio(), onOpen = { onNavigate(Screen.BatchStudio()) }, listMode = true)

        }
        item("quick_title") {
            StudioSection(R.string.studio_quick_tools, R.string.studio_view_all) { onTools(false) }
        }
        item("quick") {
            BoxWithConstraints {
                val columns = if (maxWidth < 270.dp || fontScale >= 1.4f) 2 else 3
                Column(verticalArrangement = Arrangement.spacedBy(GlassNoir.Gap)) {
                    quickTools.chunked(columns).forEach { group ->
                        Row(horizontalArrangement = Arrangement.spacedBy(GlassNoir.Gap)) {
                            group.forEach { (screen, title) ->
                                GlassPanel(Modifier.weight(1f), radius = GlassNoir.TileRadius, onClick = { onNavigate(screen) }) {
                                    Column(
                                        Modifier.fillMaxWidth().studioCardHeight(102).padding(horizontal = 4.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                                    ) {
                                        ToolIcon(screen, size = 29.dp)
                                        Text(stringResource(title), textAlign = TextAlign.Center, fontSize = 13.sp,
                                            lineHeight = 16.sp, fontWeight = FontWeight.Bold,
                                            maxLines = studioLines(2), overflow = TextOverflow.Ellipsis)
                                        Text(stringResource(screen.studioSummary()), textAlign = TextAlign.Center, fontSize = 10.sp,
                                            lineHeight = 13.sp, color = colors.onSurfaceVariant,
                                            maxLines = studioLines(2), overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (settings.showToolsHistory) {
            item("recent_title") {
                StudioSection(R.string.recently_used, R.string.studio_see_all) { onNavigate(Screen.UsageStatistics) }
            }
            if (lastUsedTools.isEmpty()) {
                item("recent_empty") {
                    GlassPanel(Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.studio_recent_empty), Modifier.padding(14.dp),
                            color = colors.onSurfaceVariant)
                    }
                }
            } else {
                items(lastUsedTools.take(2)) { tool ->
                    StudioToolCard(tool.screen, onOpen = { onNavigate(tool.screen) }, listMode = true)
                }
            }
        }
    }
}

@Composable
private fun StudioSection(title: Int, action: Int, onAction: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(title), Modifier.weight(1f), fontSize = 19.sp, fontWeight = FontWeight.Bold)
        TextButton(onClick = onAction) { Text(stringResource(action)) }
    }
}

@Composable
private fun StudioCatalogue(
    modifier: Modifier,
    compactSearch: Boolean,
    favoritesOnly: Boolean,
    category: Int,
    onCategory: (Int) -> Unit,
    query: String,
    listMode: Boolean,
    onListMode: (Boolean) -> Unit,
    onNavigate: (Screen) -> Unit,
    onPickForTool: (Screen) -> Unit,
    onToggleFavorite: (Screen) -> Unit
) {
    val settings = LocalSettingsState.current
    val topLevel = remember { Screen.typedEntries.flatMap { it.entries }.distinctBy { it.id } }
    val sections = remember {
        Screen.typedEntries.map { it.title to it.entries } + (R.string.studio_pdf to Screen.PdfTools.options)
    }
    val order = if (settings.groupOptionsByTypes && !favoritesOnly && query.isEmpty()) {
        settings.groupedScreenOrder
    } else settings.screenList
    val favoriteIds = settings.favoriteScreenList
    val favorites = remember(favoriteIds) { favoriteIds.toHashSet() }
    val rank = remember(order) { order.withIndex().associate { it.value to it.index } }
    val filterFavorites = if (favoritesOnly) favorites else null
    val candidates = remember(category, filterFavorites, query.isNotEmpty(), rank) {
        val source = when {
            filterFavorites != null -> Screen.entries.filter { it.id in filterFavorites }
            category != R.string.all -> sections.firstOrNull { it.first == category }?.second.orEmpty()
            query.isNotEmpty() -> Screen.entries
            else -> topLevel
        }
        source.distinctBy { it.id }.sortedBy { rank[it.id] ?: Int.MAX_VALUE }
    }
    // Build once on first search, without keeping an Activity or a stale locale across recreation.
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val searchIndex = remember(context, configuration) {
        lazy {
            val english = context.createConfigurationContext(Configuration(configuration).apply {
                setLocale(Locale.ENGLISH)
            })
            Screen.entries.associate { screen ->
                screen.id to (screen.searchText(context::getString) + " " + screen.searchText(english::getString))
            }
        }
    }
    val results = remember(candidates, query, searchIndex) {
        if (query.isEmpty()) candidates else {
            val words = query.split(searchWhitespace)
            val index = searchIndex.value
            candidates.filter { screen ->
                val text = index[screen.id].orEmpty()
                words.all { text.contains(it, ignoreCase = true) }
            }
        }
    }

    val categories = remember { listOf(R.string.all) + sections.map { it.first } }
    val categoryIcons = remember { Screen.typedEntries.associate { it.title to it.baseIcon } }
    // Keep the tab strip's scroll position outside the keyed result grid.
    val categoryScroll = rememberLazyListState()
    val minColumn = (140 * LocalDensity.current.fontScale.coerceAtLeast(1f)).dp
    val resultSections = remember(results, favoritesOnly, category, settings.groupOptionsByTypes) {
        if (favoritesOnly || category != R.string.all || !settings.groupOptionsByTypes) {
            listOf(null to results)
        } else {
            val sectionById = buildMap {
                sections.forEach { (title, entries) ->
                    entries.forEach { putIfAbsent(it.id, title) }
                }
                Screen.SvgTools.options.forEach { putIfAbsent(it.id, R.string.tools) }
            }
            val bySection = results.groupBy { sectionById[it.id] }
            (sections.map { it.first } + null).mapNotNull { title ->
                bySection[title]?.let { title to it }
            }
        }
    }
    val categoryStrip: @Composable () -> Unit = {
        LazyRow(
            modifier = Modifier.fillMaxWidth().selectableGroup(),
            state = categoryScroll,
            contentPadding = PaddingValues(horizontal = 1.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(categories, key = { it }) { label ->
                StudioGlassChip(
                    label, category == label, categoryIcons[label],
                    onClick = { onCategory(label) }
                )
            }
        }
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!favoritesOnly && !compactSearch) categoryStrip()
        val resultHeader: @Composable () -> Unit = {
            FlowRow(Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    pluralStringResource(
                        if (query.isEmpty()) R.plurals.studio_tools_count else R.plurals.studio_matches_count,
                        results.size, results.size
                    ),
                    Modifier.weight(1f).widthIn(min = 70.dp), fontSize = 21.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold
                )
                Box(Modifier.catalogGlass(26.dp)) {
                    Row(Modifier.padding(horizontal = 4.dp).selectableGroup()) {
                        StudioGlassChip(R.string.studio_grid, !listMode, compact = true) { onListMode(false) }
                        StudioGlassChip(R.string.studio_list, listMode, compact = true) { onListMode(true) }
                    }
                }
            }
        }
        if (!compactSearch) resultHeader()
        key(favoritesOnly, category, listMode) {
        val grid = rememberLazyGridState()
        var lastQuery by rememberSaveable { mutableStateOf(query) }
        LaunchedEffect(query) {
            if (query != lastQuery) {
                grid.scrollToItem(0)
                lastQuery = query
            }
        }
        LazyVerticalGrid(
            state = grid,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            columns = if (listMode) GridCells.Fixed(1) else GridCells.Adaptive(minColumn),
            contentPadding = PaddingValues(top = 2.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (compactSearch && !favoritesOnly) {
                item(key = "filters", span = { GridItemSpan(maxLineSpan) }) { categoryStrip() }
            }
            if (compactSearch) item(span = { GridItemSpan(maxLineSpan) }) { resultHeader() }
            if (compactSearch && !favoritesOnly && query.isEmpty() && category == R.string.all) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    CatalogBatchBanner { onNavigate(Screen.BatchStudio()) }
                }
            }
            if (results.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    GlassPanel(Modifier.fillMaxWidth()) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                stringResource(
                                    if (favoritesOnly && query.isEmpty()) R.string.no_favorite_options_selected
                                    else R.string.nothing_found_by_search
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!favoritesOnly && category != R.string.all) {
                                TextButton(onClick = { onCategory(R.string.all) },
                                    modifier = Modifier.heightIn(min = GlassNoir.Touch)) {
                                    Text(stringResource(R.string.studio_all_tools))
                                }
                            }
                        }
                    }
                }
            }
            resultSections.forEach { (heading, screens) ->
                if (heading != null) {
                    item(key = "heading-$heading", span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            stringResource(heading),
                            Modifier.padding(top = 1.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                items(screens, key = { it.id }, contentType = { "tool" }) { screen ->
                    StudioToolCard(
                        screen = screen,
                        onOpen = { onNavigate(screen) },
                        listMode = listMode,
                        onPickImages = when (screen) {
                            is Screen.SingleEdit, is Screen.ResizeAndConvert, is Screen.WeightResize,
                            is Screen.FormatConversion, is Screen.BatchStudio, is Screen.PdfTools.ImagesToPdf -> { { onPickForTool(screen) } }
                            else -> null
                        },
                        favorite = screen.id in favorites,
                        onFavorite = { onToggleFavorite(screen) }
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun StudioGlassChip(
    label: Int, selected: Boolean, icon: ImageVector? = null,
    compact: Boolean = false, onClick: () -> Unit
) {
    val color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
    val scale = animateFloatAsState(if (selected) 1f else .975f, spring(dampingRatio = .72f, stiffness = 550f))
    val surface = if (selected) CatalogSurface.Selected else CatalogSurface.Card
    val glyph = catalogGlyph(label)
    Row(
        Modifier.heightIn(min = GlassNoir.Touch)
            .selectable(selected, role = Role.Tab, onClick = onClick)
            .padding(vertical = 4.dp)
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .then(if (compact && !selected) Modifier else Modifier.catalogGlass(22.dp, surface, 3.dp))
            .widthIn(min = if (compact) 72.dp else 66.dp)
            .padding(horizontal = if (compact) 10.dp else 16.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (glyph != null) Icon(painterResource(glyph), null, Modifier.size(18.dp), tint = color)
        else if (icon != null) Icon(icon, null, Modifier.size(18.dp), tint = color)
        Text(stringResource(label), color = color, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun StudioHeaderAction(icon: Int, label: String, onClick: () -> Unit, prominent: Boolean = false, mirror: Boolean = false) {
    Box(Modifier.size(48.dp).clip(RoundedCornerShape(15.dp)).combinedClickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center) {
        Box(Modifier.size(44.dp).catalogGlass(14.dp, if (prominent) CatalogSurface.Tile else CatalogSurface.Card),
            contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), label, Modifier.size(23.dp).graphicsLayer { scaleX = if (mirror) -1f else 1f },
                tint = if (prominent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun LayoutChip(label: Int, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(stringResource(label)) },
        modifier = Modifier.heightIn(min = GlassNoir.Touch)
    )
}

@Composable
internal fun StudioToolCard(
    screen: Screen,
    onOpen: () -> Unit,
    listMode: Boolean,
    title: String = stringResource(screen.title),
    favorite: Boolean = false,
    onFavorite: (() -> Unit)? = null,
    onPickImages: (() -> Unit)? = null
) {
    val openModifier = Modifier.combinedClickable(
        role = Role.Button, onClick = onOpen, onLongClick = onPickImages,
        onLongClickLabel = if (onPickImages == null) null else stringResource(R.string.studio_choose_photos)
    )
    Box(Modifier.fillMaxWidth().catalogGlass(18.dp)) {
        if (!listMode) CatalogWave()
        if (listMode) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    Modifier.weight(1f).heightIn(min = 58.dp)
                        .then(openModifier).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CatalogToolTile(screen)
                    Column {
                        StudioToolCopy(screen, title)
                    }
                }
                if (onFavorite != null) FavoriteButton(title, favorite, onFavorite)
            }
        } else {
            Column(
                Modifier.fillMaxWidth().heightIn(min = 110.dp)
                    .then(openModifier)
                    .padding(horizontal = 13.dp, vertical = 9.dp)
            ) {
                CatalogToolTile(screen)
                Spacer(Modifier.height(4.dp))
                StudioToolCopy(screen, title)
            }
            if (onFavorite != null) {
                Box(Modifier.align(Alignment.TopEnd)) { FavoriteButton(title, favorite, onFavorite) }
            }
        }
    }
}

@Composable
private fun Modifier.studioCardHeight(height: Int): Modifier = if (LocalDensity.current.fontScale <= 1.1f) {
    height(height.dp)
} else {
    heightIn(min = height.dp)
}

@Composable
private fun studioLines(defaultLines: Int): Int =
    if (LocalDensity.current.fontScale <= 1.1f) defaultLines else Int.MAX_VALUE

@Composable
private fun StudioToolCopy(screen: Screen, title: String) {
    Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 18.sp,
        maxLines = studioLines(2), overflow = TextOverflow.Ellipsis)
    val summary = screen.studioSummary()
    if (summary != 0) {
        Text(stringResource(summary), color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp, lineHeight = 16.sp, maxLines = studioLines(2), overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun FavoriteButton(title: String, favorite: Boolean, onClick: () -> Unit) {
    IconToggleButton(checked = favorite, onCheckedChange = { onClick() }, modifier = Modifier.size(GlassNoir.Touch)) {
        val label = stringResource(if (favorite) R.string.studio_unfavorite else R.string.studio_favorite, title)
        Box(Modifier.size(29.dp).catalogGlass(15.dp, elevation = 2.dp), contentAlignment = Alignment.Center) {
            if (favorite) Icon(Icons.Rounded.Star, label, Modifier.size(19.dp), tint = MaterialTheme.colorScheme.primary)
            else Icon(painterResource(R.drawable.studio_catalog_star), label, Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CatalogToolTile(screen: Screen) {
    Box(Modifier.size(40.dp).catalogGlass(12.dp, CatalogSurface.Tile, 2.dp), contentAlignment = Alignment.Center) {
        val glyph = catalogGlyph(screen.title)
        if (glyph == null) ToolIcon(screen)
        else Icon(painterResource(glyph), null, Modifier.size(25.dp), tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun ToolIcon(screen: Screen, size: androidx.compose.ui.unit.Dp = 24.dp) {
    val pdf = screen == Screen.PdfTools || Screen.PdfTools.options.any { it.id == screen.id }
    Icon(
        screen.icon ?: Icons.Outlined.ServiceToolbox,
        contentDescription = null,
        modifier = Modifier.size(size),
        tint = if (pdf) GlassNoir.pdfAccent else MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun GlassIconButton(icon: ImageVector, label: String, onClick: () -> Unit, mirror: Boolean = false) {
    GlassPanel(radius = GlassNoir.TileRadius) {
        IconButton(onClick = onClick, modifier = Modifier.size(GlassNoir.Touch)) {
            Icon(icon, label, modifier = if (mirror) Modifier.graphicsLayer(scaleX = -1f) else Modifier)
        }
    }
}

@Composable
private fun StudioNavigation(
    rail: Boolean,
    page: StudioPage,
    onHome: () -> Unit,
    onTools: () -> Unit,
    onFavorites: () -> Unit,
    onSettings: () -> Unit
) {
    val jelly = !rail && LocalDensity.current.fontScale <= 1.25f
    val content: @Composable (Modifier) -> Unit = { itemModifier ->
        StudioNavItem(R.drawable.studio_catalog_home, R.string.studio_home, page == StudioPage.Home, rail, onHome, itemModifier, !jelly)
        StudioNavItem(R.drawable.studio_catalog_tools, R.string.tools, page == StudioPage.Tools, rail, onTools, itemModifier, !jelly)
        StudioNavItem(R.drawable.studio_catalog_favorites, R.string.gallery_favorites, page == StudioPage.Favorites, rail, onFavorites, itemModifier, !jelly)
        StudioNavItem(R.drawable.studio_catalog_settings, R.string.settings, page == StudioPage.Settings, rail, onSettings, itemModifier, !jelly)
    }

    val navModifier = if (rail) Modifier.widthIn(min = 76.dp) else Modifier.fillMaxWidth().padding(bottom = 6.dp)
    Box(navModifier.catalogGlass(30.dp)) {
        if (rail) {
            Column(Modifier.padding(5.dp).selectableGroup(), content = { content(Modifier) })
        } else if (jelly) {
            Box(Modifier.fillMaxWidth().padding(5.dp)) {
                StudioJellySelection(page.ordinal, Modifier.matchParentSize())
                Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    content(Modifier.weight(1f))
                }
            }
        } else {
            // Flow allows labels and targets to stay readable at large font scales.
            FlowRow(
                Modifier.fillMaxWidth().padding(5.dp).selectableGroup(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) { content(Modifier) }
        }
    }
}

@Composable
private fun StudioNavItem(icon: Int, label: Int, selected: Boolean?, rail: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, paintSelection: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    val active = selected == true
    val color = if (active) Color.White else colors.onSurfaceVariant
    Column(
        modifier.widthIn(min = if (rail) 68.dp else GlassNoir.Touch)
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(GlassNoir.TileRadius))
            .then(if (active && paintSelection) Modifier.background(GlassNoir.Action) else Modifier)
            .then(
                if (selected == null) Modifier.combinedClickable(role = Role.Button, onClick = onClick)
                else Modifier.selectable(selected = active, role = Role.Tab, onClick = onClick)
            )
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(painterResource(icon), null, tint = color, modifier = Modifier.size(22.dp))
        Text(stringResource(label), color = color, fontSize = 11.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.SemiBold)
    }
}

/** One moving elastic indicator; both edges settle independently. Relative coordinates honor RTL. */
@Composable
private fun StudioJellySelection(selectedIndex: Int, modifier: Modifier = Modifier) {
    val target = selectedIndex.coerceIn(0, 3).toFloat()
    val leading by animateFloatAsState(targetValue = target,
        animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMedium), label = "studio-jelly-front")
    val trailing by animateFloatAsState(targetValue = target,
        animationSpec = spring(dampingRatio = 0.69f, stiffness = Spring.StiffnessLow), label = "studio-jelly-back")
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier) {
        val gap = 3.dp.toPx()
        val cell = ((size.width - 3 * gap) / 4).coerceAtLeast(1f)
        val pitch = cell + gap
        val center = (leading * 0.65f + trailing * 0.35f).coerceIn(0f, 3f) * pitch + cell / 2f
        val stretch = kotlin.math.abs(leading - trailing).coerceIn(0f, 0.65f)
        val width = (cell + stretch * cell * 0.9f).coerceAtMost(size.width)
        val height = size.height * (1f - stretch * 0.14f)
        val logicalLeft = (center - width / 2f).coerceIn(0f, (size.width - width).coerceAtLeast(0f))
        val x = if (rtl) size.width - logicalLeft - width else logicalLeft
        val radius = minOf(19.dp.toPx() + stretch * 5.dp.toPx(), height / 2)
        drawRoundRect(
            brush = catalogBlue,
            topLeft = Offset(x, (size.height - height) / 2f),
            size = Size(width, height), cornerRadius = CornerRadius(radius, radius)
        )
    }
}

// Exact artwork from the approved Glass Noir reference, rasterized at 4x.
@Composable
private fun PhotoArt(modifier: Modifier, stacked: Boolean) {
    Image(
        painter = painterResource(if (stacked) R.drawable.studio_hero_art else R.drawable.studio_brand_mark),
        contentDescription = null,
        modifier = modifier,
        contentScale = ContentScale.Fit
    )
}
