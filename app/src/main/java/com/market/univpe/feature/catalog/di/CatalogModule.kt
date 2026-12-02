package com.market.univpe.feature.catalog.di

import com.market.univpe.feature.catalog.data.repositories.FacultyRepositoryImpl
import com.market.univpe.feature.catalog.domain.repositories.FacultyRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CatalogModule {

    @Binds
    @Singleton
    abstract fun bindFacultyRepository(
        impl: FacultyRepositoryImpl
    ): FacultyRepository
}
