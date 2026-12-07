package com.market.univpe

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.google.firebase.Firebase
import com.google.firebase.initialize
import com.market.univpe.feature.chatbot.data.datasources.ChatbotAuthSessionCleaner
import com.market.univpe.feature.notifications.ui.NotificationChannels
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class MarketUniversitarioApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var chatbotAuthSessionCleaner: ChatbotAuthSessionCleaner

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        Firebase.initialize(this)

        // Debug: proveedor de depuración. Release: Play Integrity. Cada variante aporta su propia
        // implementación de AppCheckInstaller, así el código de release no referencia la librería de debug.
        AppCheckInstaller.install()

        chatbotAuthSessionCleaner.start()
        NotificationChannels.createAll(this)
    }
}
