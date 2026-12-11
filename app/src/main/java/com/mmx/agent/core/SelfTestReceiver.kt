package com.mmx.agent.core

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mmx.agent.capability.DeviceTools
import com.mmx.agent.capability.ShellGateway
import com.mmx.agent.core.a11y.MmxA11yService
import com.mmx.agent.core.input.MmxImeService
import org.json.JSONObject
import java.io.File

/**
 * Self-test / external trigger hook.
 *
 * `adb shell am broadcast -a com.mmx.agent.action.SELFTEST -n com.mmx.agent/.core.SelfTestReceiver`
 * writes a capability report to /sdcard/mmx-selftest.txt. Used to verify the
 * device layer without unlocking the phone, and as an entry point for future
 * automation rules.
 */
class SelfTestReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        Thread {
            runCatching { report(context) }
            pending.finish()
        }.start()
    }

    private fun report(context: Context) {
        val builder = StringBuilder()
        builder.appendLine("MMX Agent self-test")
        builder.appendLine("time=${System.currentTimeMillis()}")
        builder.appendLine("root=${ShellGateway.rootGranted()}")
        builder.appendLine("a11y=${MmxA11yService.isReady()}")
        builder.appendLine("ime=${MmxImeService.instance != null}")

        val elements = runCatching { MmxA11yService.instance?.dump() }.getOrNull().orEmpty()
        builder.appendLine("elements=${elements.size}")
        elements.take(40).forEach { element ->
            builder.append("[e${element.index}] ${element.className} \"${element.text}\" ")
            builder.append("@${element.centerX},${element.centerY}")
            if (element.clickable) builder.append(" clickable")
            if (element.editable) builder.append(" editable")
            builder.appendLine()
        }

        val focus = ShellGateway.exec("dumpsys window | grep mCurrentFocus | head -1", 5000)
        builder.appendLine("focus=${focus.output.trim()}")

        val dir = context.getExternalFilesDir(null) ?: context.filesDir
        val file = File(dir, "selftest.txt")
        runCatching { file.writeText(builder.toString()) }
        ShellGateway.exec("cp '${file.absolutePath}' /sdcard/mmx-selftest.txt && chmod 644 /sdcard/mmx-selftest.txt", 8000)

        val tools = DeviceTools(context.applicationContext)
        val dump = runCatching { tools.execute("screen_dump", JSONObject()) }.getOrNull()
        if (dump != null) {
            val dumpFile = File(dir, "selftest-dump.txt")
            runCatching { dumpFile.writeText(dump.text) }
            ShellGateway.exec("cp '${dumpFile.absolutePath}' /sdcard/mmx-selftest-dump.txt", 8000)
        }
    }
}
