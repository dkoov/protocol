package ru.protokol.app.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ru.protokol.app.data.fake.FakeAuthRepository
import ru.protokol.app.data.fake.FakeMeetingRepository
import ru.protokol.app.data.fake.FakeTaskRepository
import ru.protokol.app.domain.repository.AuthRepository
import ru.protokol.app.domain.repository.MeetingRepository
import ru.protokol.app.domain.repository.TaskRepository
import javax.inject.Singleton

/** Привязка репозиториев. Сейчас — fake-реализации; при появлении сервера поменять здесь. */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindMeetingRepository(impl: FakeMeetingRepository): MeetingRepository

    @Binds
    @Singleton
    abstract fun bindTaskRepository(impl: FakeTaskRepository): TaskRepository

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: FakeAuthRepository): AuthRepository
}
