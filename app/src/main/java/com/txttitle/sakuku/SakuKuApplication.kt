package com.txttitle.sakuku

import android.app.Application
import com.txttitle.sakuku.data.local.PreferencesManager
import com.txttitle.sakuku.data.local.SakuKuDatabase
import com.txttitle.sakuku.data.repository.SakuKuRepository
import com.txttitle.sakuku.notification.NotificationHelper

class SakuKuApplication : Application() {
    lateinit var database: SakuKuDatabase
        private set
    lateinit var preferencesManager: PreferencesManager
        private set
    lateinit var repository: SakuKuRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = SakuKuDatabase.getInstance(this)
        preferencesManager = PreferencesManager(this)
        repository = SakuKuRepository(this, database, preferencesManager)
        NotificationHelper.ensureChannels(this)
    }
}
