package com.example.spacetk

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.spacetk.session.DashboardSession
import com.example.spacetk.ui.ConnectStatus
import com.example.spacetk.yamcs.YamcsConnection
import com.example.spacetk.yamcs.YamcsRestClient
import com.example.spacetk.yamcs.YamcsResult
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

private const val LOCAL_NETWORK_DENIED =
    "Local network permission denied. Allow \"Nearby devices\" for SpaceTK in Android settings " +
        "to reach a server on your network."

/** Holds the connect form and the live session across activity recreation. */
class SpaceTkViewModel(application: Application) : AndroidViewModel(application) {
    private val settings = ServerSettings(
        application.getSharedPreferences("server", Context.MODE_PRIVATE),
    )
    private val httpClient = OkHttpClient()

    var host by mutableStateOf(settings.host)
    var port by mutableStateOf(settings.port)
    var username by mutableStateOf(settings.username)

    /** Kept in memory only. */
    var password by mutableStateOf("")

    var status by mutableStateOf<ConnectStatus>(ConnectStatus.Idle)
        private set

    /** Non-null while connected; the dashboard is shown for it. */
    var session by mutableStateOf<DashboardSession?>(null)
        private set

    fun connect() {
        if (status is ConnectStatus.Connecting) return
        val serverHost = host.trim()
        val serverPort = port.trim()
        val user = username
        val connection = YamcsConnection(
            baseUrl = "http://$serverHost:$serverPort",
            username = user.ifBlank { null },
            password = password.ifBlank { null },
        )
        status = ConnectStatus.Connecting
        viewModelScope.launch {
            when (val result = YamcsRestClient(connection, httpClient).connectAndFetchInstance()) {
                is YamcsResult.Success -> {
                    settings.save(serverHost, serverPort, user)
                    session = DashboardSession(connection, result.value, httpClient, viewModelScope)
                    status = ConnectStatus.Idle
                }
                is YamcsResult.Failure -> status = ConnectStatus.Error(result.message)
            }
        }
    }

    fun onLocalNetworkPermissionDenied() {
        status = ConnectStatus.Error(LOCAL_NETWORK_DENIED)
    }

    fun disconnect() {
        session?.close()
        session = null
    }

    override fun onCleared() {
        disconnect()
    }
}
