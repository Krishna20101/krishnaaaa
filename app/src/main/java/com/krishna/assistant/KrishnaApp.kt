package com.krishna.assistant

import android.app.Application

/**
 * Krishna — application entry.
 * Phase 0 me sirf context holder; aage services yahan init honge.
 */
class KrishnaApp : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: KrishnaApp
            private set

        /** Doosre app se share kiya text (read aloud ke liye). */
        var pendingText: String? = null

        /** Widget se "Talk" dabaya — seedha mic on. */
        var pendingListen: Boolean = false
    }
}
