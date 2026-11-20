package com.garantiavault.app

import android.app.Application
import com.garantiavault.app.di.AppContainer

class GarantiaVaultApplication : Application() {

    lateinit var appContainer: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        appContainer = AppContainer(this)
    }
}
