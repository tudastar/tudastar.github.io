package com.example.tudastar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.tudastar.ui.TudastarApp
import com.example.tudastar.ui.theme.TudastarTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val container: AppContainer
        get() = (application as TudastarApplication).container

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // KÉPERNYŐIDŐ: csak akkor számol, amikor az app ténylegesen előtérben van
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    delay(1000)
                    container.screenTimeManager.tickOneSecond()
                }
            }
        }

        setContent {
            TudastarTheme {
                TudastarApp(container)
            }
        }
    }

    override fun onPause() {
        super.onPause()
        container.screenTimeManager.flush()
    }
}
