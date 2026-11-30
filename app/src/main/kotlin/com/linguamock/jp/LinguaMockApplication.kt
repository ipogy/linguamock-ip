package com.linguamock.jp

import android.app.Application
import com.linguamock.jp.di.AppContainer

/** Application class hosting the app-wide dependency container and notification channels. */
class LinguaMockApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this).apply {
            examNotifier.createChannels()
        }
    }
}
