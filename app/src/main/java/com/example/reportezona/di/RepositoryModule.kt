package com.example.reportezona.di

import com.example.reportezona.data.repository.AuthRepositoryImpl
import com.example.reportezona.data.repository.HardwareRepositoryImpl
import com.example.reportezona.data.repository.IncidentRepositoryImpl
import com.example.reportezona.data.repository.SessionRepositoryImpl
import com.example.reportezona.domain.repository.AuthRepository
import com.example.reportezona.domain.repository.HardwareRepository
import com.example.reportezona.domain.repository.IncidentRepository
import com.example.reportezona.domain.repository.SessionRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindIncidentRepository(
        impl: IncidentRepositoryImpl
    ): IncidentRepository

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        impl: AuthRepositoryImpl
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindSessionRepository(
        impl: SessionRepositoryImpl
    ): SessionRepository

    @Binds
    @Singleton
    abstract fun bindHardwareRepository(
        impl: HardwareRepositoryImpl
    ): HardwareRepository
}
