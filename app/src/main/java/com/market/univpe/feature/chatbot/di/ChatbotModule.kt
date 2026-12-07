package com.market.univpe.feature.chatbot.di

import com.market.univpe.feature.chatbot.data.remote.ChatbotTokenProvider
import com.market.univpe.feature.chatbot.data.remote.FirebaseChatbotTokenProvider
import com.market.univpe.feature.chatbot.data.repositories.ChatbotRepositoryImpl
import com.market.univpe.feature.chatbot.data.repositories.ChatbotSessionRepositoryImpl
import com.market.univpe.feature.chatbot.data.repositories.ChatbotUsageRepositoryImpl
import com.market.univpe.feature.chatbot.domain.repositories.ChatbotRepository
import com.market.univpe.feature.chatbot.domain.repositories.ChatbotSessionRepository
import com.market.univpe.feature.chatbot.domain.repositories.ChatbotUsageRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ChatbotModule {

    @Binds
    @Singleton
    abstract fun bindChatbotRepository(
        impl: ChatbotRepositoryImpl
    ): ChatbotRepository

    @Binds
    @Singleton
    abstract fun bindChatbotSessionRepository(
        impl: ChatbotSessionRepositoryImpl
    ): ChatbotSessionRepository

    @Binds
    @Singleton
    abstract fun bindChatbotUsageRepository(
        impl: ChatbotUsageRepositoryImpl
    ): ChatbotUsageRepository

    @Binds
    @Singleton
    abstract fun bindChatbotTokenProvider(
        impl: FirebaseChatbotTokenProvider
    ): ChatbotTokenProvider
}
