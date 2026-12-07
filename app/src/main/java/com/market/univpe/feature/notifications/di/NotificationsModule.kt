package com.market.univpe.feature.notifications.di

import com.google.firebase.messaging.FirebaseMessaging
import com.market.univpe.feature.notifications.data.repositories.NotificationTokenRepositoryImpl
import com.market.univpe.feature.notifications.domain.repositories.NotificationTokenRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class NotificationsModule {

    @Binds
    @Singleton
    abstract fun bindNotificationTokenRepository(
        impl: NotificationTokenRepositoryImpl
    ): NotificationTokenRepository

    companion object {
        @Provides
        @Singleton
        fun provideFirebaseMessaging(): FirebaseMessaging = FirebaseMessaging.getInstance()
    }
}
