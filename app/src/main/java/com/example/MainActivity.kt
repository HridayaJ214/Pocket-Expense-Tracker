package com.example

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.ui.ExpenseViewModel
import com.example.ui.HomeScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  private val viewModel: ExpenseViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    // Request 120 Hz / maximum available display refresh rate for ultra-smooth UI
    configureHighRefreshRate()

    setContent {
      MyApplicationTheme {
        HomeScreen(viewModel = viewModel)
      }
    }
  }

  private fun configureHighRefreshRate() {
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        window.setPreferMinimalPostProcessing(false)
        val display = display
        display?.supportedModes?.let { modes ->
          // Find 120Hz or highest available refresh rate mode
          val targetMode = modes
            .filter { it.refreshRate >= 119.0f }
            .maxByOrNull { it.refreshRate }
            ?: modes.maxByOrNull { it.refreshRate }

          if (targetMode != null && targetMode.refreshRate > 60f) {
            val params = window.attributes
            params.preferredDisplayModeId = targetMode.modeId
            params.preferredRefreshRate = targetMode.refreshRate
            window.attributes = params
          }
        }
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        @Suppress("DEPRECATION")
        val display = windowManager.defaultDisplay
        display?.supportedModes?.let { modes ->
          val targetMode = modes
            .filter { it.refreshRate >= 119.0f }
            .maxByOrNull { it.refreshRate }
            ?: modes.maxByOrNull { it.refreshRate }

          if (targetMode != null && targetMode.refreshRate > 60f) {
            val params = window.attributes
            params.preferredDisplayModeId = targetMode.modeId
            params.preferredRefreshRate = targetMode.refreshRate
            window.attributes = params
          }
        }
      }

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        val params = window.attributes
        params.preferredRefreshRate = 120.0f
        window.attributes = params
      }
    } catch (_: Exception) {
      // Gracefully fall back if device does not support display mode switching
    }
  }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
  Text(text = "Hello $name!", modifier = modifier)
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
  MyApplicationTheme { Greeting("Android") }
}

