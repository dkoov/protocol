package ru.protokol.app.data.remote

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ru.protokol.app.core.datastore.UserPreferencesDataSource
import ru.protokol.app.core.network.ProtokolApi
import ru.protokol.app.core.network.dto.AuthResponseDto
import ru.protokol.app.core.network.dto.LoginRequest
import ru.protokol.app.core.network.dto.RefreshRequest
import ru.protokol.app.core.network.dto.RegisterRequest
import ru.protokol.app.core.network.mapper.toDomain
import ru.protokol.app.core.network.runApi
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
    ): Result<Unit> =
        runApi { api.register(RegisterRequest(name, email, password, consentGiven)) }.map { startSession(it) }

    override suspend fun refreshUser(): Result<Unit> =
        runApi { api.getMe() }.map { user.value = it.toDomain() }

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
