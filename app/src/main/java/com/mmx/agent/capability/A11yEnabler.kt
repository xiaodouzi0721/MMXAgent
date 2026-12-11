package com.mmx.agent.capability

import com.mmx.agent.core.a11y.MmxA11yService

/**
 * Enables the accessibility service without walking through system settings.
 * Root can edit `secure` settings directly; when root is missing the caller
 * should fall back to opening [android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS].
 */
object A11yEnabler {

    fun isReady(): Boolean = MmxA11yService.isReady()

    /** Registers our service in the enabled list (keeps existing entries). */
    fun enableViaRoot(): Boolean {
        val id = MmxA11yService.SERVICE_ID
        val current = ShellGateway.exec(
            "settings get secure enabled_accessibility_services", 6000
        ).output.trim()

        val next = when {
            current.isBlank() || current == "null" -> id
            current.contains(id) -> current
            else -> "$current:$id"
        }
        val write = ShellGateway.exec(
            "settings put secure enabled_accessibility_services '$next'", 6000
        )
        val flag = ShellGateway.exec("settings put secure accessibility_enabled 1", 6000)
        if (!write.ok || !flag.ok) return false

        // give the system a moment to bind, then report whether it really worked
        repeat(10) {
            if (MmxA11yService.isReady()) return true
            Thread.sleep(150)
        }
        return MmxA11yService.isReady()
    }
}
