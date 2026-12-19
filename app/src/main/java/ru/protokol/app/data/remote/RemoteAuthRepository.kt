package ru.protokol.app.data.remote

import ru.protokol.app.core.network.dto.UpdateMeRequest
import ru.protokol.app.core.network.dto.ChangeEmailRequest
import ru.protokol.app.core.network.dto.ConfirmEmailChangeRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ru.protokol.app.core.datastore.UserPreferencesDataSource
import ru.protokol.app.core.network.ApiBaseUrl
import ru.protokol.app.core.network.ProtokolApi
import ru.protokol.app.core.network.dto.AuthResponseDto
import ru.protokol.app.core.network.dto.EmailRequest
import ru.protokol.app.core.network.dto.LoginRequest
import ru.protokol.app.core.network.dto.OAuthExchangeRequest
import ru.protokol.app.core.network.dto.RefreshRequest
import ru.protokol.app.core.network.dto.RegisterRequest
import ru.protokol.app.core.network.dto.ResetPasswordRequest
import ru.protokol.app.core.network.dto.VerifyEmailRequest
import ru.protokol.app.core.network.mapper.toDomain
import ru.protokol.app.core.network.runApi
import ru.protokol.app.domain.model.LoginProviders
import ru.protokol.app.domain.model.RegisterOutcome
import ru.protokol.app.domain.model.User
import ru.protokol.app.domain.repository.AuthRepository
import ru.protokol.app.domain.repository.MeetingRepository
import ru.protokol.app.domain.repository.TaskRepository
import javax.inject.Inject
import javax.inject.Singleton

/** Вход, регистрация и профиль через сервер; токены хранятся в DataStore. */
@Singleton
class RemoteAuthRepository @Inject constructor(
    private val api: ProtokolApi,
    private val baseUrl: ApiBaseUrl,
    private val prefs: UserPreferencesDataSource,
    private val meetings: MeetingRepository,
    private val tasks: TaskRepository,
) : AuthRepository {

    private val user = MutableStateFlow<User?>(null)

    override val currentUser: Flow<User?> = channelFlow {
        launch { if (prefs.isLoggedIn.first()) refreshUser() }
        user.collect { send(it) }
    }

    override val isLoggedIn: Flow<Boolean> = prefs.isLoggedIn

    override suspend fun login(email: String, password: String): Result<Unit> =
        runApi { api.login(LoginRequest(email, password)) }.map { startSession(it) }

    override suspend fun register(
        name: String,
        email: String,
        password: String,
        consentGiven: Boolean,
        termsAccepted: Boolean,
    ): Result<RegisterOutcome> =
        runApi { api.register(RegisterRequest(name, email, password, consentGiven, termsAccepted)) }.map { r ->
            if (r.user != null && r.tokens != null) {
                startSession(AuthResponseDto(r.user, r.tokens))
                RegisterOutcome.LoggedIn
            } else {
                RegisterOutcome.NeedsVerification(r.email ?: email)
            }
        }

    override suspend fun verifyEmail(email: String, code: String): Result<Unit> =
        runApi { api.verifyEmail(VerifyEmailRequest(email, code.trim())) }.map { startSession(it) }

    override suspend fun resendCode(email: String): Result<Unit> = runApi { api.resendCode(EmailRequest(email)) }

    override suspend fun forgotPassword(email: String): Result<Unit> =
        runApi { api.forgotPassword(EmailRequest(email)) }

    override suspend fun resetPassword(email: String, code: String, newPassword: String): Result<Unit> =
        runApi { api.resetPassword(ResetPasswordRequest(email, code.trim(), newPassword)) }.map { startSession(it) }

    override suspend fun loginProviders(): Result<LoginProviders> =
        runApi { api.getAuthProviders() }.map { LoginProviders(yandex = it.yandex) }

    override fun externalLoginUrl(provider: String): String = baseUrl.value + "auth/oauth/$provider/start"

    override suspend fun completeExternalLogin(code: String): Result<Unit> =
        runApi { api.oauthExchange(OAuthExchangeRequest(code)) }.map { startSession(it) }

    override suspend fun refreshUser(): Result<Unit> =
        runApi { api.getMe() }.map { user.value = it.toDomain() }

    override suspend fun updateName(name: String): Result<Unit> =
        runApi { api.updateMe(UpdateMeRequest(name)) }.map { user.value = it.toDomain() }

    override suspend fun changeEmail(email: String): Result<Boolean> =
        runApi { api.changeEmail(ChangeEmailRequest(email)) }.map { r ->
            user.value = r.user.toDomain()
            r.verificationRequired
        }

    override suspend fun confirmEmailChange(code: String): Result<Unit> =
        runApi { api.confirmEmailChange(ConfirmEmailChangeRequest(code)) }.map { user.value = it.toDomain() }

    override suspend fun logout() {
        prefs.refreshToken.first()?.let { token -> runApi { api.logout(RefreshRequest(token)) } }
        clearLocalData()
    }

    override suspend fun deleteAccount(): Result<Unit> =
        runApi { api.deleteMe() }.map { clearLocalData() }

    private suspend fun startSession(response: AuthResponseDto) {
        clearLocalData() // кэш прошлого пользователя не должен попасть к новому
        prefs.setTokens(response.tokens.accessToken, response.tokens.refreshToken)
        user.value = response.user.toDomain()
    }

    private suspend fun clearLocalData() {
        prefs.clearSession()
        user.value = null
        meetings.clearLocal()
        tasks.clearLocal()
    }
}
