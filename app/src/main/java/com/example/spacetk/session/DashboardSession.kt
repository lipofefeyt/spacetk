package com.example.spacetk.session

import androidx.compose.runtime.mutableStateListOf
import com.example.spacetk.ui.CommandLogEntry
import com.example.spacetk.yamcs.DemoCommand
import com.example.spacetk.yamcs.WsConnectionState
import com.example.spacetk.yamcs.YamcsCommand
import com.example.spacetk.yamcs.YamcsConnection
import com.example.spacetk.yamcs.YamcsInstanceInfo
import com.example.spacetk.yamcs.YamcsResult
import com.example.spacetk.yamcs.YamcsWebSocketClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

/**
 * Everything belonging to one live connection: the telemetry subscription, the values received so
 * far and the command log. SpaceTkViewModel owns it, so it outlives activity recreation (such as
 * rotation) and the WebSocket stays open.
 */
class DashboardSession(
    connection: YamcsConnection,
    val info: YamcsInstanceInfo,
    httpClient: OkHttpClient,
    parentScope: CoroutineScope,
) {
    private val scope = CoroutineScope(
        parentScope.coroutineContext + SupervisorJob(parentScope.coroutineContext.job),
    )
    private val wsClient = YamcsWebSocketClient(connection, httpClient)
    private val yamcsCommand = YamcsCommand(connection, httpClient)

    val connectionState: StateFlow<WsConnectionState> = wsClient.connectionState
    val telemetry = TelemetryState()

    private val log = mutableStateListOf<CommandLogEntry>()
    val commandLog: List<CommandLogEntry> get() = log

    init {
        // Collect before subscribing, so the first values are not missed.
        scope.launch { wsClient.updates.collect(telemetry::apply) }
        wsClient.connectAndSubscribe(TelemetryState.PARAMETERS)
    }

    fun issue(command: DemoCommand, argValue: Double?) {
        scope.launch {
            val label = command.name + (argValue?.let { " ($it)" } ?: "")
            val entry = when (val result = yamcsCommand.issue(command, argValue)) {
                is YamcsResult.Success -> CommandLogEntry(
                    label = label,
                    outcome = "Sent to YAMCS at ${result.value.generationTime}, " +
                        "id=${result.value.id}. Spacecraft acceptance not checked.",
                    isError = false,
                )
                is YamcsResult.Failure ->
                    CommandLogEntry(label = label, outcome = result.message, isError = true)
            }
            log.add(entry)
        }
    }

    fun close() {
        scope.cancel()
        wsClient.disconnect()
    }
}
