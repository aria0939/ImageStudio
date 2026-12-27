package com.t8rin.imagetoolbox.core.ui.widget

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.Icons
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.resources.icons.ArrowBack
import com.t8rin.imagetoolbox.core.ui.theme.GlassNoir
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface

/** Compact pinned workspace header; the existing title/action slots are retained. */
@Composable
fun StudioWorkspaceHeader(
    title: @Composable () -> Unit,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    below: (@Composable ColumnScope.() -> Unit)? = null
) {
    val compact = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    Column(
        Modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(start = 12.dp, end = 12.dp, top = if (compact) 0.dp else 6.dp, bottom = if (compact) 0.dp else 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        GlassPanel(Modifier.fillMaxWidth(), radius = 20.dp, surface = GlassSurface.Navigation) {
            TopAppBar(
                title = {
                    val typography = MaterialTheme.typography
                    val style = if (compact) typography.titleMedium else typography.titleLarge
                    ProvideTextStyle(style.copy(fontWeight = FontWeight.SemiBold)) {
                        title()
                    }
                },
                navigationIcon = {
                    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                    GlassPanel(Modifier.padding(horizontal = 5.dp), radius = GlassNoir.ActionRadius, onClick = onBack) {
                        Box(Modifier.size(GlassNoir.Touch), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.ArrowBack, stringResource(R.string.exit),
                                Modifier.graphicsLayer(scaleX = if (rtl) -1f else 1f))
                        }
                    }
                },
                actions = actions,
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent),
                windowInsets = WindowInsets(0, 0, 0, 0)
            )
        }
        below?.invoke(this)
    }
}
