package com.example.inspectrack

import android.app.Application
import com.example.inspectrack.di.AppContainer

class InspecTrackApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(useRealRepositories = false)
    }
}
