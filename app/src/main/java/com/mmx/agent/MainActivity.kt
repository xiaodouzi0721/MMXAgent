package com.mmx.agent

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import com.mmx.agent.capability.ShellGateway
import com.mmx.agent.ui.App
import kotlin.concurrent.thread
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {

    private val backCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            val handler = (application as? MmxApp)?.backHandler
            if (handler != null && handler()) return
            // 没人处理 → 退回桌面
            finish()
        }
    }

    private val shizukuListener = Shizuku.OnRequestPermissionResultListener { _, result ->
        if (result == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            com.mmx.agent.capability.ShellGateway.invalidate()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        onBackPressedDispatcher.addCallback(this, backCallback)

        runCatching { Shizuku.addRequestPermissionResultListener(shizukuListener) }
        thread(name = "adb-probe") {
            runCatching { ShellGateway.requestShizuku() }
        }

        thread(name = "root-probe") {
            runCatching { ShellGateway.checkRoot() }
        }

        setContent {
            App()
        }
    }
}
