package com.example

import android.app.Application
import com.example.data.local.MihogoDatabase
import com.example.di.MihogoAppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MihogoApplication : Application() {
    lateinit var container: MihogoAppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = MihogoAppContainer(this)
        appScope.launch {
            MihogoDatabase.seedIfNeeded(container.database)
        }
    }
}
