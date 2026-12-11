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
            val action = intent.action ?: ""
            runCatching {
                if (action.contains("ICONS")) generateIcons(context) else report(context)
            }
            pending.finish()
        }.start()
    }


    /** 一次性：把 res 里的原图按各密度/用途生成 PNG，写到外部目录供打包使用。 */
    private fun generateIcons(context: Context) {
        val src = android.graphics.BitmapFactory.decodeResource(
            context.resources, com.mmx.agent.R.drawable.logo
        ) ?: return
        val dir = File(context.getExternalFilesDir(null) ?: context.filesDir, "icons").apply { mkdirs() }

        fun render(size: Int, heartRatio: Float, background: Int?): android.graphics.Bitmap {
            val out = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888)
            val canvas = android.graphics.Canvas(out)
            background?.let { canvas.drawColor(it) }
            val target = size * heartRatio
            val left = (size - target) / 2f
            val rect = android.graphics.RectF(left, left, left + target, left + target)
            val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG).apply {
                isAntiAlias = true
            }
            canvas.drawBitmap(src, null, rect, paint)
            return out
        }

        fun save(bitmap: android.graphics.Bitmap, name: String) {
            runCatching {
                File(dir, name).outputStream().use {
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
                }
            }
        }

        save(render(432, 0.58f, null), "ic_launcher_foreground.png")

        val densities = mapOf(
            "mdpi" to 48,
            "hdpi" to 72,
            "xhdpi" to 96,
            "xxhdpi" to 144,
            "xxxhdpi" to 192,
        )
        densities.forEach { (name, size) ->
            save(render(size, 0.82f, android.graphics.Color.WHITE), "ic_launcher_${name}.png")
        }
        save(render(432, 0.82f, android.graphics.Color.WHITE), "ic_launcher_432.png")
        ShellGateway.exec("ls -l '${dir.absolutePath}' | head -20", 8000)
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
