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

package com.t8rin.imagetoolbox.app.presentation

import android.content.Intent
import android.os.Bundle
import androidx.compose.runtime.Composable
import com.arkivanov.decompose.retainedComponent
import com.t8rin.imagetoolbox.core.ui.utils.ComposeActivity
import com.t8rin.imagetoolbox.feature.root.presentation.RootContent
import com.t8rin.imagetoolbox.feature.root.presentation.screenLogic.RootComponent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import java.util.UUID

@AndroidEntryPoint
class AppActivity : ComposeActivity() {

    @Inject
    lateinit var rootComponentFactory: RootComponent.Factory

    private val component: RootComponent by lazy {
        retainedComponent { componentContext ->
            rootComponentFactory(
                componentContext = componentContext,
                initialSettingsState = settingsState
            )
        }
    }

    private var restoringFromPreviousProcess = false

    override fun onCreate(savedInstanceState: Bundle?) {
        restoringFromPreviousProcess = savedInstanceState != null &&
            savedInstanceState.getString(PROCESS_GENERATION_KEY) != processGeneration

        // Recreate the workspace from Home after process death instead of rebuilding
        // the previous tool's navigation stack, image state and picker UI. A normal
        // rotation / activity recreation in the running process still retains state.
        super.onCreate(if (restoringFromPreviousProcess) null else savedInstanceState)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(PROCESS_GENERATION_KEY, processGeneration)
    }

    override fun onFirstLaunch() {
        // Do not reopen an old share/deep-link intent from the restored task.
        // Fresh launches and all onNewIntent external requests still work normally.
        if (!restoringFromPreviousProcess) super.onFirstLaunch()
    }

    override fun handleIntent(intent: Intent) = component.handleDeeplinks(intent)

    @Composable
    override fun Content() = RootContent(component = component)

    private companion object {
        const val PROCESS_GENERATION_KEY = "imagestudio.process_generation"
        val processGeneration: String = UUID.randomUUID().toString()
    }

}