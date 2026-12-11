package com.mmx.agent.core.a11y

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Accessibility bridge: fast screen reading and node-level actions.
 *
 * `uiautomator dump` takes 1-3 s and steals the UI thread; the accessibility
 * tree is instant and lets us click / type / scroll the exact node instead of a
 * coordinate. The service is enabled by root (`settings put secure …`) from the
 * settings screen, so the user never has to walk through system UI.
 */
class MmxA11yService : AccessibilityService() {

    data class Element(
        val index: Int,
        val text: String,
        val className: String,
        val clickable: Boolean,
        val editable: Boolean,
        val scrollable: Boolean,
        val focused: Boolean,
        val bounds: Rect,
    ) {
        val centerX get() = bounds.centerX()
        val centerY get() = bounds.centerY()
    }

    private val nodes = mutableListOf<AccessibilityNodeInfo>()

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        serviceContext = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    fun dump(): List<Element> {
        nodes.clear()
        val root = rootInActiveWindow ?: return emptyList()
        collect(root, 0)
        return nodes.mapIndexed { i, node ->
            val bounds = Rect()
            node.getBoundsInScreen(bounds)
            Element(
                index = i + 1,
                text = label(node),
                className = node.className?.toString()?.substringAfterLast('.') ?: "",
                clickable = node.isClickable,
                editable = node.isEditable,
                scrollable = node.isScrollable,
                focused = node.isFocused,
                bounds = bounds,
            )
        }
    }

    private fun collect(node: AccessibilityNodeInfo, depth: Int) {
        if (depth > 25 || nodes.size > 160) return
        if (node.isPassword) {
            // 密码/验证码输入框一律不读
        } else if (node.isVisibleToUser) {
            val label = label(node)
            if (label.isNotBlank() || node.isClickable || node.isEditable) {
                nodes.add(node)
            }
        }
        for (i in 0 until node.childCount) {
            val child = runCatching { node.getChild(i) }.getOrNull() ?: continue
            collect(child, depth + 1)
        }
    }

    private fun label(node: AccessibilityNodeInfo): String {
        val text = node.text?.toString()?.trim().orEmpty()
        if (text.isNotEmpty()) return text.take(60)
        val desc = node.contentDescription?.toString()?.trim().orEmpty()
        if (desc.isNotEmpty()) return desc.take(60)
        val hint = node.hintText?.toString()?.trim().orEmpty()
        return hint.take(60)
    }


    /** 直接把文字写进当前聚焦的输入框；不需要 root，也不需要切换输入法。 */
    fun setTextOnFocused(text: String): Boolean {
        if (nodes.isEmpty()) dump()
        val target = nodes.firstOrNull { it.isEditable && it.isFocused }
            ?: nodes.firstOrNull { it.isEditable }
            ?: return false
        val args = android.os.Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        return runCatching { target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args) }
            .getOrNull() == true
    }
    fun node(index: Int): AccessibilityNodeInfo? = nodes.getOrNull(index - 1)

    fun click(index: Int): Boolean {
        val node = node(index) ?: return false
        var target: AccessibilityNodeInfo? = node
        var guard = 0
        while (target != null && !target.isClickable && guard < 6) {
            target = target.parent
            guard++
        }
        return runCatching { target?.performAction(AccessibilityNodeInfo.ACTION_CLICK) }.getOrNull() == true
    }

    fun setText(index: Int, text: String): Boolean {
        val node = node(index) ?: return false
        val args = android.os.Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        return runCatching { node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args) }
            .getOrNull() == true
    }

    fun scroll(index: Int, forward: Boolean): Boolean {
        val node = node(index) ?: return false
        var target: AccessibilityNodeInfo? = node
        var guard = 0
        while (target != null && !target.isScrollable && guard < 6) {
            target = target.parent
            guard++
        }
        val action = if (forward) {
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
        } else {
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
        }
        return runCatching { target?.performAction(action) }.getOrNull() == true
    }

    fun tap(x: Float, y: Float): Boolean = gesture(x, y, x, y, 60)

    fun swipe(x1: Float, y1: Float, x2: Float, y2: Float, durationMs: Long): Boolean =
        gesture(x1, y1, x2, y2, durationMs)

    private fun gesture(x1: Float, y1: Float, x2: Float, y2: Float, durationMs: Long): Boolean {
        val path = Path().apply {
            moveTo(x1, y1)
            lineTo(x2, y2)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0, durationMs)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return runCatching { dispatchGesture(gesture, null, null) }.getOrNull() == true
    }

    companion object {
        const val SERVICE_ID = "com.mmx.agent/com.mmx.agent.core.a11y.MmxA11yService"

        @Volatile
        var instance: MmxA11yService? = null
            private set

        @Volatile
        var serviceContext: android.content.Context? = null

        fun isReady(): Boolean {
            if (instance != null) return true
            // 实例还没绑上但系统已经启用：也算可用，避免误弹“去开权限”
            return runCatching {
                val ctx = serviceContext ?: return false
                val enabled = android.provider.Settings.Secure.getString(
                    ctx.contentResolver,
                    android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                ) ?: ""
                enabled.contains(ctx.packageName + "/")
            }.getOrDefault(false)
        }
    }
}
