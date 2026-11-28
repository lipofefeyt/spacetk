package com.example.spacetk

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.spacetk.ui.ConnectScreen
import com.example.spacetk.ui.DashboardScreen
import com.example.spacetk.ui.theme.SpacetkTheme

class MainActivity : ComponentActivity() {
    private val viewModel: SpaceTkViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SpacetkTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    SpaceTkApp(viewModel, modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
fun SpaceTkApp(viewModel: SpaceTkViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val localNetworkRequest = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) viewModel.connect() else viewModel.onLocalNetworkPermissionDenied()
    }

    val session = viewModel.session
    if (session != null) {
        DashboardScreen(
            session = session,
            onDisconnect = viewModel::disconnect,
            modifier = modifier,
        )
    } else {
        ConnectScreen(
            host = viewModel.host,
            onHostChange = { viewModel.host = it },
            port = viewModel.port,
            onPortChange = { viewModel.port = it },
            username = viewModel.username,
            onUsernameChange = { viewModel.username = it },
            password = viewModel.password,
            onPasswordChange = { viewModel.password = it },
            status = viewModel.status,
            onConnect = {
                if (needsLocalNetworkPermission(Build.VERSION.SDK_INT, viewModel.host) &&
                    context.checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) !=
                    PackageManager.PERMISSION_GRANTED
                ) {
                    localNetworkRequest.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
                } else {
                    viewModel.connect()
                }
            },
            modifier = modifier,
        )
    }
}
