package com.solook.mizan

import android.app.Application
import com.solook.mizan.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Application entry point owning the manual dependency container and running initial
 * catalog seeding + offline gap-day catch-up safely on a background IO scope.
 */
class MizanApplication : Application() {

    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            runCatching {
                container.repository.ensureInitializedAndCatchUp()
            }
        }
    }
}
