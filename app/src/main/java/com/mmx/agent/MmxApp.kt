package com.mmx.agent

import android.app.Application
import com.mmx.agent.core.AgentRuntime
import com.mmx.agent.core.SessionStore
import com.mmx.agent.data.AppPrefs

class MmxApp : Application() {

    lateinit var prefs: AppPrefs
        private set

    lateinit var sessions: SessionStore
        private set

    lateinit var runtime: AgentRuntime
        private set

    /** 由 UI 注册：返回 true 表示已处理，false 表示交给系统（退出到桌面）。 */
    var backHandler: (() -> Boolean)? = null

    override fun onCreate() {
        super.onCreate()
        prefs = AppPrefs(this)
        sessions = SessionStore(this)
        runtime = AgentRuntime(this, prefs, sessions)
    }
}
