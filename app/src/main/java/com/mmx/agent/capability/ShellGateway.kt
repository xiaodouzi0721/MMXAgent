package com.mmx.agent.capability

import java.io.File
import java.util.concurrent.TimeUnit

data class ShellResult(
    val code: Int,
    val output: String,
    val error: String,
) {
    val ok: Boolean get() = code == 0
    fun joined(limit: Int = 8000): String =
        output + if (error.isBlank()) "" else "\n[stderr]\n" + error
}

/**
 * Root shell gateway.
 *
 * This device runs KernelSU, so `/system/bin/su` is the shortest path to a root
 * shell — no Shizuku round-trip needed. The first call triggers the KernelSU
 * grant dialog; after that it is silent.
 */
object ShellGateway {

    private val suCandidates = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/debug_ramdisk/su",
        "/data/adb/ksu/bin/su",
        "/data/adb/ap/bin/su",
    )

    @Volatile
    private var cachedRoot: Boolean? = null

    val suPath: String? get() = suCandidates.firstOrNull { File(it).exists() }

    fun isRootAvailable(): Boolean = suPath != null

    fun rootGranted(): Boolean = cachedRoot ?: checkRoot()

    /** Runs `su -c id`; triggers the KernelSU prompt when not yet granted. */
    fun checkRoot(): Boolean {
        val su = suPath
        if (su == null) {
            cachedRoot = false
            return false
        }
        val output = runCatching {
            val process = ProcessBuilder(su, "-c", "id").redirectErrorStream(true).start()
            val text = process.inputStream.bufferedReader().readText()
            process.waitFor(20, TimeUnit.SECONDS)
            text
        }.getOrElse { "" }
        val granted = output.contains("uid=0")
        cachedRoot = granted
        return granted
    }

    fun exec(command: String, timeoutMs: Long = 15000): ShellResult {
        val su = suPath ?: return ShellResult(-1, "", "设备上没有 su，无法执行特权命令")
        return runCatching {
            val process = ProcessBuilder(su, "-c", command).start()
            val out = StringBuilder()
            val err = StringBuilder()
            val outThread = Thread {
                runCatching {
                    process.inputStream.bufferedReader().forEachLine { out.appendLine(it) }
                }
            }
            val errThread = Thread {
                runCatching {
                    process.errorStream.bufferedReader().forEachLine { err.appendLine(it) }
                }
            }
            outThread.start()
            errThread.start()
            val finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
            if (!finished) {
                process.destroy()
                cachedRoot = null
                return ShellResult(-1, out.toString(), "命令超时（${timeoutMs}ms），可能是在等 root 授权")
            }
            outThread.join(1000)
            errThread.join(1000)
            val code = process.exitValue()
            if (code != 0 && err.contains("permission denied", ignoreCase = true)) {
                cachedRoot = false
            }
            ShellResult(code, out.toString(), err.toString())
        }.getOrElse { ShellResult(-1, "", it.message ?: "执行失败") }
    }

    fun invalidate() {
        cachedRoot = null
    }
}
