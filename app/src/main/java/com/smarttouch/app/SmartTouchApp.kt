package com.smarttouch.app

import android.app.Application
import com.smarttouch.app.connection.ConnectionManager
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class SmartTouchApp : Application() {

    @Inject lateinit var connectionManager: ConnectionManager

    override fun onCreate() {
        super.onCreate()
        // Si el sistema cerró el proceso, el servicio en primer plano vuelve a
        // arrancar y aquí se restaura la última conexión guardada.
        connectionManager.restoreLastConnection()
    }
}
