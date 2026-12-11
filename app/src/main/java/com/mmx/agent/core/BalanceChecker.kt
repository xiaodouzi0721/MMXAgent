package com.mmx.agent.core

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * 查询 MiniMax 账户余额。
 *
 * 官方只有国际站提供 `GET /v1/admin/balance`，且必须用**管理密钥**（Admin API Key），
 * 普通推理密钥会返回 403 token_type_mismatch。国内站目前没有该接口。
 */
class BalanceChecker(private val baseUrl: String) {

    data class Balance(
        val available: String,
        val cash: String,
        val voucher: String,
        val currency: String,
    )

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun query(adminKey: String): Result<Balance> = withContext(Dispatchers.IO) {
        runCatching {
            if (adminKey.isBlank()) error("没有填管理密钥")
            val root = baseUrl.trimEnd('/')
                .removeSuffix("/anthropic")
                .replace("api.minimaxi.com", "api.minimax.io")
            val request = Request.Builder()
                .url("$root/v1/admin/balance")
                .addHeader("Authorization", "Bearer $adminKey")
                .build()
            http.newCall(request).execute().use { response ->
                val text = response.body.string()
                if (!response.isSuccessful) {
                    val message = runCatching {
                        JSONObject(text).optJSONObject("error")?.optString("message")
                    }.getOrNull() ?: text.take(200)
                    error("HTTP ${response.code}：$message")
                }
                val json = JSONObject(text)
                Balance(
                    available = json.optString("available_amount", "-"),
                    cash = json.optString("cash_balance", "-"),
                    voucher = json.optString("voucher_balance", "-"),
                    currency = json.optString("currency", ""),
                )
            }
        }
    }
}
