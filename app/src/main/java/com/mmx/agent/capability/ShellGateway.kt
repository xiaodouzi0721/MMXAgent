package com.mmx.agent.capability

import android.content.pm.PackageManager
import rikka.shizuku.Shizuku
import java.io.File

/** 一次命令执行的结果（内部用）。 */
data class Exec(val exitCode: Int, val stdout: String, val stderr: String)

data class ShellResult(val code: Int, val output: String, val error: String) {
    val ok: Boolean get() = code == 0
    fun joined(limit: Int = 8000): String = output + if (error.isBlank()) "" else "\n[stderr]\n" + error
}

/**
 * 两条特权通道：
 *   1. ADB（Shizuku）：uid 2000 shell 身份，免 root
 *   2. root（su）：有 root 时更彻底
 * 优先 ADB，因为门槛低；不可用时回落 su。
 */
object ShellGateway {

    private val suCandidates = listOf(
        "/system/bin/su", "/system/xbin/su", "/sbin/su",
        "/debug_ramdisk/su", "/data/adb/ksu/bin/su", "/data/adb/ap/bin/su",
    )

    @Volatile private var cachedRoot: Boolean? = null
    @Volatile private var cachedAdb: Boolean? = null

    fun shizukuAlive(): Boolean = runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    fun shizukuGranted(): Boolean = runCatching {
        shizukuAlive() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    fun requestShizuku(code: Int = 4210) {
        runCatching {
            if (shizukuAlive() && !shizukuGranted()) Shizuku.requestPermission(code)
        }
    }

    val suPath: String? get() = suCandidates.firstOrNull { File(it).exists() }

    fun isRootAvailable(): Boolean = suPath != null

    fun adbReady(): Boolean {
        cachedAdb?.let { return it }
        val ok = shizukuGranted() && (shizukuExec("id")?.stdout?.contains("uid=2000") == true)
        cachedAdb = ok
        return ok
    }

    fun rootGranted(): Boolean = cachedRoot ?: checkRoot()

    fun checkRoot(): Boolean {
        val su = suPath
        if (su == null) {
            cachedRoot = false
            return false
        }
        val out = runCatching {
            val p = ProcessBuilder(su, "-c", "id").redirectErrorStream(true).start()
            val text = p.inputStream.bufferedReader().readText()
            p.waitFor()
            text
        }.getOrElse { "" }
        cachedRoot = out.contains("uid=0")
        return cachedRoot == true
    }

    fun invalidate() {
        cachedRoot = null
        cachedAdb = null
    }

    fun anyChannel(): Boolean = adbReady() || rootGranted()

    fun exec(command: String, timeoutMs: Long = 15000): ShellResult {
        if (shizukuGranted()) {
            val viaAdb = shizukuExec(command, timeoutMs)
            if (viaAdb != null) {
                cachedAdb = true
                return ShellResult(viaAdb.exitCode, viaAdb.stdout, viaAdb.stderr)
            }
        }
        val su = suPath ?: return ShellResult(-1, "", "没有 ADB（Shizuku）也没有 root，无法执行特权命令")
        return runCatching {
            val process = ProcessBuilder(su, "-c", command).start()
            val out = StringBuilder()
            val err = StringBuilder()
            val t1 = Thread { runCatching { process.inputStream.bufferedReader().forEachLine { out.appendLine(it) } } }
            val t2 = Thread { runCatching { process.errorStream.bufferedReader().forEachLine { err.appendLine(it) } } }
            t1.start(); t2.start()
            val finished = process.waitFor(timeoutMs, java.util.concurrent.TimeUnit.MILLISECONDS)
            if (!finished) {
                process.destroy()
                return ShellResult(-1, out.toString(), "命令超时（${timeoutMs}ms）")
            }
            t1.join(1000); t2.join(1000)
            ShellResult(process.exitValue(), out.toString(), err.toString())
        }.getOrElse { ShellResult(-1, "", it.message ?: "执行失败") }
    }

    /** Shizuku 13.x 把 newProcess 设为 private，这里用反射调用；失败返回 null。 */
    private fun shizukuExec(command: String, timeoutMs: Long = 15000): Exec? {
        val process = runCatching {
            val method = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            method.isAccessible = true
            method.invoke(null, arrayOf("sh", "-c", command), null, null) as? Process
        }.getOrNull() ?: return null

        return runCatching {
            val out = StringBuilder()
            val err = StringBuilder()
            val t1 = Thread { runCatching { process.inputStream.bufferedReader().forEachLine { out.appendLine(it) } } }
            val t2 = Thread { runCatching { process.errorStream.bufferedReader().forEachLine { err.appendLine(it) } } }
            t1.start(); t2.start()
            val finished = process.waitFor(timeoutMs, java.util.concurrent.TimeUnit.MILLISECONDS)
            if (!finished) {
                process.destroy()
                return Exec(-1, out.toString(), "命令超时（${timeoutMs}ms）")
            }
            t1.join(1000); t2.join(1000)
            Exec(process.exitValue(), out.toString(), err.toString())
        }.getOrElse { null }
    }
}
