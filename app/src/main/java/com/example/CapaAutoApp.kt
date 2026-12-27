package com.example

import android.app.Application
import com.example.core.cleaner.SafeStorageScanner
import com.example.core.data.AppDatabase
import com.example.core.data.SettingsDataStore
import com.example.core.data.XtsRepository
import com.example.core.device.DeviceTelemetryProvider
import com.example.core.shizuku.ShizukuManager

class AppContainer(application: Application) {
    val database: AppDatabase = AppDatabase.getInstance(application)
    val settingsDataStore: SettingsDataStore = SettingsDataStore(application)
    val repository: XtsRepository = XtsRepository(database, settingsDataStore)
    val telemetryProvider: DeviceTelemetryProvider = DeviceTelemetryProvider(application)
    val shizukuManager: ShizukuManager = ShizukuManager(application)
    val storageScanner: SafeStorageScanner = SafeStorageScanner(application)
}

class CapaAutoApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
