package com.lockin.nobrainrot

import android.app.Application
import com.lockin.nobrainrot.data.repository.LockInRepository

class LockInApplication : Application() {

    lateinit var repository: LockInRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = LockInRepository(applicationContext)
    }
}
