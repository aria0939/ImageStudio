package com.t8rin.imagetoolbox.core.ui.widget.export

import com.t8rin.imagetoolbox.core.domain.utils.localizedFormatLabel

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.t8rin.imagetoolbox.core.domain.utils.humanFileSize
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import com.t8rin.imagetoolbox.core.ui.theme.GlassSurface

/** All supplied sizes are actual encoded bytes, never estimated savings or requested limits. */
data class StudioExportFacts(
    val bytes: Long,
    val format: String,
    val width: Int? = null,
    val height: Int? = null,
    val originalBytes: Long? = null,
    val originalWidth: Int? = null,
    val originalHeight: Int? = null
) {
    val valid: Boolean get() = bytes > 0 && format.isNotBlank() &&
        ((width == null && height == null) || (width != null && width > 0 && height != null && height > 0))
}

/** A save suggestion, not a path. Android CreateDocument owns destination/collision selection. */
fun studioExportBaseName(raw: String): String? {
    val name = raw.trim()
    return name.takeIf {
        it.length in 1..64 && it != "." && it != ".." &&
            it.none { ch -> ch.isISOControl() || ch in "/\\:*?\"<>|" }
    }
}

@Composable
fun StudioExportReview(
    facts: StudioExportFacts,
    filename: String,
    extension: String,
    onFilenameChange: (String) -> Unit,
    enabled: Boolean,
    saved: Boolean,
    modifier: Modifier = Modifier,
    preview: @Composable (() -> Unit)? = null
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.studio_export_title), fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text(stringResource(if (saved) R.string.studio_export_confirmed else R.string.studio_export_review_subtitle),
            color = if (saved) colors.primary else colors.onSurfaceVariant)
        GlassPanel(Modifier.fillMaxWidth(), surface = GlassSurface.Hero) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (preview != null) preview()
                ExportFactRow(stringResource(R.string.studio_export_output_size), humanFileSize(facts.bytes))
                ExportFactRow(stringResource(R.string.image_format), facts.format.localizedFormatLabel())
                if (facts.width != null && facts.height != null)
                    ExportFactRow(stringResource(R.string.studio_export_dimensions), "${facts.width} × ${facts.height} px")
                if (facts.originalBytes != null && facts.originalBytes > 0L) {
                    ExportFactRow(stringResource(R.string.studio_export_original_size), humanFileSize(facts.originalBytes))
                    if (facts.bytes < facts.originalBytes) {
                        val reduction = ((facts.originalBytes - facts.bytes) * 100.0 / facts.originalBytes).toInt()
                        ExportFactRow(stringResource(R.string.studio_export_reduction), "$reduction%")
                    } else if (facts.bytes > facts.originalBytes) {
                        val growth = ((facts.bytes - facts.originalBytes) * 100.0 / facts.originalBytes).toInt()
                        ExportFactRow(stringResource(R.string.studio_export_growth), "$growth%")
                    }
                }
                if (facts.originalWidth != null && facts.originalHeight != null)
                    ExportFactRow(stringResource(R.string.studio_export_original_dimensions), "${facts.originalWidth} × ${facts.originalHeight} px")
                if (facts.valid) Text(stringResource(R.string.studio_export_byte_verified),
                    color = colors.primary, fontWeight = FontWeight.SemiBold)
            }
        }
        OutlinedTextField(
            value = filename, onValueChange = { onFilenameChange(it.take(64)) },
            enabled = enabled, modifier = Modifier.fillMaxWidth(), singleLine = true,
            isError = studioExportBaseName(filename) == null,
            label = { Text(stringResource(R.string.studio_export_filename)) },
            suffix = { Text(".$extension") },
            supportingText = if (studioExportBaseName(filename) == null) {
                { Text(stringResource(R.string.studio_export_invalid_name)) }
            } else null
        )
        GlassPanel(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.studio_export_destination), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.studio_export_safe_destination), color = colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ExportFactRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.SemiBold)
    }
}
