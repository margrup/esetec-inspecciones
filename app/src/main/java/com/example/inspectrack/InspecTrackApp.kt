package com.example.inspectrack

import android.app.Application
import com.example.inspectrack.di.AppContainer

class InspecTrackApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // true = login con Firebase. Por ahora el resto de los repositorios siguen siendo Fake.
        container = AppContainer(useRealRepositories = true)
    }
}
