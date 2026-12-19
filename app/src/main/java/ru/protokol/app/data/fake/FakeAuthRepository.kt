package ru.protokol.app.data.fake

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import ru.protokol.app.domain.model.Product
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import ru.protokol.app.domain.model.LoginProviders
import ru.protokol.app.domain.model.RegisterOutcome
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

    override suspend fun register(
        name: String,
        email: String,
        password: String,
        consentGiven: Boolean,
        termsAccepted: Boolean,
    ): Result<RegisterOutcome> {
        delay(800)
        user.value = FakeData.user.copy(name = name, email = email, minutesUsed = 0)
        return Result.success(RegisterOutcome.LoggedIn)
    }

    override suspend fun verifyEmail(email: String, code: String): Result<Unit> {
        user.value = FakeData.user.copy(email = email)
        return Result.success(Unit)
    }

    override suspend fun resendCode(email: String): Result<Unit> = Result.success(Unit)

    override suspend fun forgotPassword(email: String): Result<Unit> = Result.success(Unit)

    override suspend fun resetPassword(email: String, code: String, newPassword: String): Result<Unit> =
        verifyEmail(email, code)

    override suspend fun loginProviders(): Result<LoginProviders> = Result.success(LoginProviders())

    override fun externalLoginUrl(provider: String): String = ""

    override suspend fun completeExternalLogin(code: String): Result<Unit> = Result.success(Unit)

    override suspend fun refreshUser(): Result<Unit> = Result.success(Unit)

    override suspend fun updateName(name: String): Result<Unit> {
        user.update { it?.copy(name = name) }
        return Result.success(Unit)
    }

    /** В демо-режиме почта меняется сразу, без кода. */
    override suspend fun changeEmail(email: String): Result<Boolean> {
        user.update { it?.copy(email = email) }
        return Result.success(false)
    }

    override suspend fun confirmEmailChange(code: String): Result<Unit> = Result.success(Unit)

    /** Демо-покупка: минуты сразу на счёте. */
    fun applyPurchase(product: Product) {
        user.update { it?.copy(bonusMinutes = it.bonusMinutes + product.minutes) }
    }


    override suspend fun logout() {
        user.value = null
    }

    override suspend fun deleteAccount(): Result<Unit> {
        user.value = null
        return Result.success(Unit)
    }
}
