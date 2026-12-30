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

package com.t8rin.imagetoolbox.feature.duplicate_finder.presentation.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.text.font.FontWeight
import com.t8rin.imagetoolbox.core.ui.theme.GlassPanel
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.t8rin.imagetoolbox.core.resources.R
import com.t8rin.imagetoolbox.core.ui.utils.helper.ImageUtils.rememberHumanFileSize

@Composable
internal fun ResultSummary(
    exactGroupCount: Int,
    similarGroupCount: Int,
    reclaimableBytes: Long,
    modifier: Modifier = Modifier
) {
    GlassPanel(modifier, radius = 20.dp) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(stringResource(R.string.studio_duplicate_results_title), style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(exactGroupCount.toString(), style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.exact_copies), style = MaterialTheme.typography.bodySmall)
            }
            Column(Modifier.weight(1f)) {
                Text(similarGroupCount.toString(), style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(R.string.similar_images), style = MaterialTheme.typography.bodySmall)
            }
        }
        Text(stringResource(R.string.studio_duplicate_reclaim, rememberHumanFileSize(reclaimableBytes)),
            style = MaterialTheme.typography.bodyMedium)
    }
  }
}
