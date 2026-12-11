package com.mmx.agent.data

import com.mmx.agent.core.SecretStore

import android.content.Context

class AppPrefs(context: Context) {
    private val sp = context.getSharedPreferences("mmx_agent", Context.MODE_PRIVATE)

    var baseUrl: String
        get() = sp.getString("base_url", DEFAULT_BASE_URL) ?: DEFAULT_BASE_URL
        set(value) = sp.edit().putString("base_url", value).apply()

    var apiKey: String
        get() = SecretStore.decrypt(sp.getString("api_key", "") ?: "")
        set(value) = sp.edit().putString("api_key", SecretStore.encrypt(value)).apply()

    var model: String
        get() = sp.getString("model", DEFAULT_MODEL) ?: DEFAULT_MODEL
        set(value) = sp.edit().putString("model", value).apply()

    var effort: String
        get() = sp.getString("effort", "default") ?: "default"
        set(value) = sp.edit().putString("effort", value).apply()

    var adminKey: String
        get() = SecretStore.decrypt(sp.getString("admin_key", "") ?: "")
        set(value) = sp.edit().putString("admin_key", SecretStore.encrypt(value)).apply()

    var maxTokens: Int
        get() = sp.getInt("max_tokens", 8192)
        set(value) = sp.edit().putInt("max_tokens", value).apply()

    val thinkingBudget: Int
        get() = when (effort) {
            "low" -> 1024
            "medium" -> 4096
            "high" -> 8192
            else -> 0
        }

    /** 工具审批默认同意（默认开启，可在设置里关掉）。 */
    var autoApprove: Boolean
        get() = sp.getBoolean("auto_approve", true)
        set(value) = sp.edit().putBoolean("auto_approve", value).apply()

    var language: String
        get() = sp.getString("language", "") ?: ""
        set(value) = sp.edit().putString("language", value).apply()

    var theme: String
        get() = sp.getString("theme", "system") ?: "system"
        set(value) = sp.edit().putString("theme", value).apply()

    var shizukuGranted: Boolean
        get() = sp.getBoolean("shizuku_granted", false)
        set(value) = sp.edit().putBoolean("shizuku_granted", value).apply()

    companion object {
        const val DEFAULT_BASE_URL = "https://api.minimaxi.com/anthropic"
        const val DEFAULT_MODEL = "MiniMax-M4"
    }
}
