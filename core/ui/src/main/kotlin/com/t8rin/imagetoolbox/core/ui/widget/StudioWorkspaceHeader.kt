package com.t8rin.imagetoolbox.core.ui.widget

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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
    Column(
        Modifier.fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        GlassPanel(Modifier.fillMaxWidth(), radius = 20.dp, surface = GlassSurface.Navigation) {
            TopAppBar(
                title = {
                    ProvideTextStyle(MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)) {
                        title()
                    }
                },
                navigationIcon = {
                    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                    GlassPanel(Modifier.padding(start = 5.dp, end = 5.dp), radius = 15.dp) {
                        IconButton(onClick = onBack, modifier = Modifier.size(GlassNoir.Touch)) {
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
