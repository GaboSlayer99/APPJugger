package com.jugger.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.jugger.app.ui.JuggerNavGraph
import com.jugger.app.ui.JuggerViewModel
import com.jugger.app.ui.theme.JuggerTheme

class MainActivity : ComponentActivity() {

    private val viewModel: JuggerViewModel by viewModels()

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Granted or denied; timer service continues functioning */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContent {
            val isDarkTheme by viewModel.isDarkTheme.collectAsState()
            val isArbitralLine by viewModel.isArbitralLine.collectAsState()

            JuggerTheme(darkTheme = isDarkTheme, arbitralLine = isArbitralLine) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    JuggerNavGraph(viewModel = viewModel)
                }
            }
        }
    }
}
