package ru.protokol.app.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.protokol.app.BuildConfig
import ru.protokol.app.data.fake.FakeAuthRepository
import ru.protokol.app.data.fake.FakeBillingRepository
import ru.protokol.app.data.remote.RemoteBillingRepository
import ru.protokol.app.domain.repository.BillingRepository
import ru.protokol.app.data.fake.FakeMeetingRepository
import ru.protokol.app.data.fake.FakeTaskRepository
import ru.protokol.app.data.remote.RemoteAuthRepository
import ru.protokol.app.data.remote.RemoteMeetingRepository
import ru.protokol.app.data.remote.RemoteTaskRepository
import ru.protokol.app.domain.repository.AuthRepository
import ru.protokol.app.domain.repository.MeetingRepository
import ru.protokol.app.domain.repository.TaskRepository
import javax.inject.Provider
import javax.inject.Singleton

/**
 * Откуда приложение берёт данные. По умолчанию — сервер.
 * Демо-режим без сервера: `./gradlew assembleDebug -PfakeBackend=true`.
 * [Provider] нужен, чтобы ненужная реализация даже не создавалась.
 */
@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideMeetingRepository(
        remote: Provider<RemoteMeetingRepository>,
        fake: Provider<FakeMeetingRepository>,
    ): MeetingRepository = if (BuildConfig.FAKE_BACKEND) fake.get() else remote.get()

    @Provides
    @Singleton
    fun provideTaskRepository(
        remote: Provider<RemoteTaskRepository>,
        fake: Provider<FakeTaskRepository>,
    ): TaskRepository = if (BuildConfig.FAKE_BACKEND) fake.get() else remote.get()

    @Provides
    @Singleton
    fun provideAuthRepository(
        remote: Provider<RemoteAuthRepository>,
        fake: Provider<FakeAuthRepository>,
    ): AuthRepository = if (BuildConfig.FAKE_BACKEND) fake.get() else remote.get()

    @Provides
    @Singleton
    fun provideBillingRepository(
        remote: Provider<RemoteBillingRepository>,
        fake: Provider<FakeBillingRepository>,
    ): BillingRepository = if (BuildConfig.FAKE_BACKEND) fake.get() else remote.get()
}
