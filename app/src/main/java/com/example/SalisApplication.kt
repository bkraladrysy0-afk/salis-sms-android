package com.example

import android.app.Application
import com.example.data.PreferencesManager
import com.example.data.SalisDatabase
import com.example.data.SalisRepository
import com.example.telephony.NotificationHelper

class SalisApplication : Application() {

    lateinit var repository: SalisRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = SalisDatabase.getInstance(this)
        val prefs = PreferencesManager(this)
        repository = SalisRepository(this, database.dao(), prefs)
        NotificationHelper.ensureChannels(this)
    }
}
