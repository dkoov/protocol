package ru.protokol.app.data.fake

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import ru.protokol.app.domain.model.User
import ru.protokol.app.domain.repository.AuthRepository
import javax.inject.Inject
import javax.inject.Singleton

/** Демо-вход: любые данные считаются верными, сессия живёт до перезапуска. */
@Singleton
class FakeAuthRepository @Inject constructor() : AuthRepository {

    private val user = MutableStateFlow<User?>(null)

    override val currentUser: Flow<User?> = user.asStateFlow()

    override val isLoggedIn: Flow<Boolean> = user.map { it != null }

    override suspend fun login(email: String, password: String): Result<Unit> {
        delay(600) // имитация сети
        user.value = FakeData.user.copy(email = email.ifBlank { FakeData.user.email })
        return Result.success(Unit)
    }

    override suspend fun register(name: String, email: String, password: String, consentGiven: Boolean): Result<Unit> {
        delay(800)
        user.value = FakeData.user.copy(name = name, email = email, minutesUsed = 0)
        return Result.success(Unit)
    }

    override suspend fun refreshUser(): Result<Unit> = Result.success(Unit)

    override suspend fun logout() {
        user.value = null
    }

    override suspend fun deleteAccount(): Result<Unit> {
        user.value = null
        return Result.success(Unit)
    }
}
