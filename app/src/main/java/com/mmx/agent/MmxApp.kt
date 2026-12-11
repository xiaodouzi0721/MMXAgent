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

    override fun onCreate() {
        super.onCreate()
        prefs = AppPrefs(this)
        sessions = SessionStore(this)
        runtime = AgentRuntime(this, prefs, sessions)
    }
}
