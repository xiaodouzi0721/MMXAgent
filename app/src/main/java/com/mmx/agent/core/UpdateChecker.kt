package com.mmx.agent.core

import android.content.Context
import com.mmx.agent.BuildConfig
import com.mmx.agent.capability.ShellGateway
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Update flow: GitHub Releases -> download APK -> silent install with root.
 *
 * The release pipeline publishes tag `v<versionName>` with `app-debug.apk`, so
 * "latest release" is the update source. Downloads try the GitHub URL first and
 * fall back to public mirrors (direct GitHub is unreliable on this network).
 */
class UpdateChecker(
    private val context: Context,
    private val repo: String = "xiaodouzi0721/MMXAgent",
) {
    data class Info(
        val version: String,
        val apkUrl: String,
        val pageUrl: String,
        val notes: String,
    )

    sealed class State {
        object Idle : State()
        object Checking : State()
        data class Available(val info: Info) : State()
        data class Downloading(val percent: Int) : State()
        object Installing : State()
        data class Done(val version: String) : State()
        data class Failed(val message: String) : State()
    }

    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    suspend fun check(): State = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url("https://api.github.com/repos/$repo/releases/latest")
                .addHeader("Accept", "application/vnd.github+json")
                .build()
            val body = http.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext State.Failed("GitHub 返回 ${response.code}")
                }
                response.body.string()
            }
            val json = JSONObject(body)
            val tag = json.optString("tag_name").removePrefix("v").removePrefix("V")
            val apkUrl = runCatching {
                val assets = json.optJSONArray("assets") ?: return@runCatching ""
                (0 until assets.length())
                    .map { assets.optJSONObject(it) }
                    .firstOrNull { it?.optString("name")?.endsWith(".apk") == true }
                    ?.optString("browser_download_url")
                    .orEmpty()
            }.getOrDefault("")

            if (apkUrl.isBlank()) return@withContext State.Failed("最新 release 里没有 APK")
            if (compare(tag, BuildConfig.VERSION_NAME) <= 0) {
                return@withContext State.Failed("已是最新版 v${BuildConfig.VERSION_NAME}")
            }
            State.Available(
                Info(
                    version = tag,
                    apkUrl = apkUrl,
                    pageUrl = json.optString("html_url"),
                    notes = json.optString("body").take(400),
                )
            )
        } catch (t: Throwable) {
            State.Failed(t.message ?: "检查更新失败")
        }
    }

    suspend fun downloadAndInstall(info: Info, onState: (State) -> Unit): State =
        withContext(Dispatchers.IO) {
            val dir = context.getExternalFilesDir("update") ?: context.cacheDir
            dir.mkdirs()
            val target = File(dir, "mmx-agent-${info.version}.apk")
            try {
                val urls = listOf(
                    info.apkUrl,
                    "https://ghfast.top/" + info.apkUrl,
                    "https://gh-proxy.com/" + info.apkUrl,
                )
                var lastError = "下载失败"
                for (url in urls) {
                    val ok = runCatching {
                        val request = Request.Builder().url(url).build()
                        http.newCall(request).execute().use { response ->
                            if (!response.isSuccessful) throw IllegalStateException("HTTP ${response.code}")
                            val total = response.body.contentLength()
                            response.body.byteStream().use { input ->
                                target.outputStream().use { output ->
                                    val buffer = ByteArray(64 * 1024)
                                    var read: Long = 0
                                    while (true) {
                                        val n = input.read(buffer)
                                        if (n <= 0) break
                                        output.write(buffer, 0, n)
                                        read += n
                                        if (total > 0) {
                                            onState(State.Downloading(((read * 100) / total).toInt()))
                                        }
                                    }
                                }
                            }
                        }
                        true
                    }.getOrElse { throwable ->
                        lastError = throwable.message ?: "下载失败"
                        false
                    }
                    if (ok && target.length() > 1_000_000) {
                        onState(State.Installing)
                        val result = install(target)
                        return@withContext result
                    }
                }
                State.Failed(lastError)
            } catch (t: Throwable) {
                State.Failed(t.message ?: "下载失败")
            }
        }

    private fun install(file: File): State {
        val path = file.absolutePath
        val direct = ShellGateway.exec("pm install -r -t '$path'", 90_000)
        if (direct.output.contains("Success") || direct.error.contains("Success")) {
            return State.Done("v")
        }
        val copied = ShellGateway.exec(
            "cp '$path' /data/local/tmp/mmx-update.apk && pm install -r -t /data/local/tmp/mmx-update.apk",
            90_000
        )
        return if (copied.output.contains("Success") || copied.error.contains("Success")) {
            State.Done("v")
        } else {
            State.Failed("安装失败：${copied.joined(300)}")
        }
    }

    /** -1 / 0 / 1 for dotted versions. "0.2.0" > "0.1.9". */
    private fun compare(a: String, b: String): Int {
        val pa = a.split(".", "-").mapNotNull { it.toIntOrNull() }
        val pb = b.split(".", "-").mapNotNull { it.toIntOrNull() }
        for (i in 0 until maxOf(pa.size, pb.size)) {
            val x = pa.getOrElse(i) { 0 }
            val y = pb.getOrElse(i) { 0 }
            if (x != y) return if (x > y) 1 else -1
        }
        return 0
    }
}
