package com.nuvio.app.features.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.nuvio.app.features.livetv.LiveTvConnectionTarget
import com.nuvio.app.features.livetv.LiveTvConnectionTestException
import com.nuvio.app.features.livetv.LiveTvConnectionTestState
import com.nuvio.app.features.livetv.LiveTvConnectionTester
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal data class LiveTvConnectionTestHarness(
    val states: Map<String, LiveTvConnectionTestState>,
    val onTestConnection: (LiveTvConnectionTarget) -> Unit,
)

@Composable
internal fun rememberLiveTvConnectionTestHarness(): LiveTvConnectionTestHarness {
    val scope = rememberCoroutineScope()
    var states by remember { mutableStateOf(emptyMap<String, LiveTvConnectionTestState>()) }
    val onTestConnection: (LiveTvConnectionTarget) -> Unit = { target ->
        val key = target.key
        states = states + (key to LiveTvConnectionTestState(isTesting = true))
        scope.launch {
            val result = try {
                val channelCount = LiveTvConnectionTester.channelCount(target)
                LiveTvConnectionTestState(success = true, channelCount = channelCount)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (error: Exception) {
                val message = when (error) {
                    is LiveTvConnectionTestException -> error.message
                    else -> error.message
                }
                LiveTvConnectionTestState(
                    error = message?.takeIf { it.isNotBlank() }
                        ?: error::class.simpleName.orEmpty(),
                )
            }
            states = states + (key to result)
        }
    }
    return LiveTvConnectionTestHarness(states, onTestConnection)
}