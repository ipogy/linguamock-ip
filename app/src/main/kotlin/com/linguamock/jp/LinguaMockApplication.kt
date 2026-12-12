package com.linguamock.jp

import android.app.Application
import com.linguamock.jp.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Application class hosting the app-wide dependency container and notification channels. */
class LinguaMockApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this).apply {
            examNotifier.createChannels()
        }
        appScope.launch {
            container.settingsRepository.migrateLegacyOpenRouterTtsToQwen()
        }
    }
}
