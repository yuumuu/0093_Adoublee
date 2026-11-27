package com.example.adoublee

import android.app.Application
import com.example.adoublee.di.AppContainer

class AdoubleeApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(applicationContext = this)
    }
}
