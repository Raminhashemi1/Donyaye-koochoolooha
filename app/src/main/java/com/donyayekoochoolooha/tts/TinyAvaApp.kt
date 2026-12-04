package com.donyayekoochoolooha.tts

import android.app.Application
import com.donyayekoochoolooha.tts.data.SettingsStore
import com.donyayekoochoolooha.tts.engine.TinyAvaEngine

class TinyAvaApp : Application() {
    lateinit var settingsStore: SettingsStore
        private set
    lateinit var engine: TinyAvaEngine
        private set

    override fun onCreate() {
        super.onCreate()
        settingsStore = SettingsStore(this)
        engine = TinyAvaEngine.getInstance(this)
    }
}
