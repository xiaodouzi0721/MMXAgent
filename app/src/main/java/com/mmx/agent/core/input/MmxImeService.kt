package com.mmx.agent.core.input

import android.content.Context
import android.graphics.Color
import android.inputmethodservice.InputMethodService
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.LinearLayout
import android.widget.TextView

/**
 * A keyboard-less IME used as a text injection channel.
 *
 * `adb shell input text` cannot type Chinese, and clipboard paste depends on a
 * focused edit box that supports paste. This IME is enabled/selected on demand
 * by [com.mmx.agent.capability.DeviceTools] (root can switch the default IME),
 * commits any Unicode text through [InputConnection.commitText], and is then
 * switched back. Users who prefer it can also keep it as their daily keyboard.
 */
class MmxImeService : InputMethodService() {

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        instance = this
    }

    override fun onFinishInput() {
        super.onFinishInput()
        if (instance === this) instance = null
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    override fun onCreateInputView(): View {
        val context: Context = this
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
            val label = TextView(context).apply {
                text = "MMX 输入通道 · 正在由 Agent 输入"
                textSize = 12f
                setTextColor(Color.parseColor("#6E6E73"))
                setPadding(32, 18, 32, 18)
            }
            addView(label)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
    }

    companion object {
        @Volatile
        var instance: MmxImeService? = null
            private set

        const val IME_ID = "com.mmx.agent/.core.input.MmxImeService"

        fun isConnected(): Boolean = instance?.currentInputConnection != null

        /** Commits [text] into the focused editor. Returns false when not connected. */
        fun commit(text: String): Boolean {
            val service = instance ?: return false
            val connection = service.currentInputConnection ?: return false
            return runCatching {
                connection.commitText(text, 1)
                true
            }.getOrDefault(false)
        }

        fun hide(context: Context) {
            runCatching {
                val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                imm.hideSoftInputFromWindow(instance?.window?.window?.decorView?.windowToken, 0)
            }
        }
    }
}
