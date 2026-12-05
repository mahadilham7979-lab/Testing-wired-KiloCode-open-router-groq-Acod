package com.sofi.universal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Single Compose activity. Shows live module/feature status rather than dummy
 * controls. The real control surface is layered on top of registered modules.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as SoFiApplication
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    StatusScreen(app)
                }
            }
        }
    }
}

@Composable
private fun StatusScreen(app: SoFiApplication) {
    val modules = app.engine.registered()
    Text(
        text = "SOFI v1.0\nModules: ${modules.joinToString(", ")}",
        modifier = Modifier.padding(24.dp),
    )
}