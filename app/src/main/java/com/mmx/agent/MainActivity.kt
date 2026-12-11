package com.mmx.agent

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import com.mmx.agent.capability.ShellGateway
import com.mmx.agent.ui.App
import com.mmx.agent.ui.MmxTheme
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        // Touch root once at startup so the KernelSU grant dialog shows up early.
        thread(name = "root-probe") {
            runCatching { ShellGateway.checkRoot() }
        }

        setContent {
            MmxTheme {
                App()
            }
        }
    }
}
