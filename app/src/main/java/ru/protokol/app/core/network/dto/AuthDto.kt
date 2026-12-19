package ru.protokol.app.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String,
    val consentGiven: Boolean,
    val termsAccepted: Boolean,
)

@Serializable
data class LoginRequest(
    val email: String,
    val password: String,
)

@Serializable
data class RefreshRequest(
    val refreshToken: String,
)

@Serializable
data class TokenPairDto(
    val accessToken: String,
    val refreshToken: String,
    val expiresInSec: Int,
)

@Serializable
data class AuthResponseDto(
    val user: UserDto,
    val tokens: TokenPairDto,
)

@Serializable
data class UpdateMeRequest(val name: String)

@Serializable
data class ChangeEmailRequest(val email: String)

@Serializable
data class ConfirmEmailChangeRequest(val code: String)

/** [verificationRequired] — на новую почту ушёл код, почта сменится после его ввода. */
@Serializable
data class ChangeEmailResponseDto(
    val user: UserDto,
    val verificationRequired: Boolean,
)

@Serializable
data class UserDto(
    val id: String,
    val name: String,
    /** Нет, если при входе через Яндекс не дан доступ к почте. */
    val email: String? = null,
    val minutesUsed: Int,
    val minutesLimit: Int,
    val bonusMinutes: Int = 0,
    /** ISO 8601, UTC. */
    val createdAt: String,
)

/**
 * Ответ на регистрацию: либо сразу вход (201, есть [user] и [tokens]),
 * либо нужно подтвердить почту кодом (202, [verificationRequired] = true).
 */
@Serializable
data class RegisterResponseDto(
    val user: UserDto? = null,
    val tokens: TokenPairDto? = null,
    val verificationRequired: Boolean = false,
    val email: String? = null,
)

@Serializable
data class EmailRequest(val email: String)

@Serializable
data class VerifyEmailRequest(val email: String, val code: String)

@Serializable
data class ResetPasswordRequest(val email: String, val code: String, val newPassword: String)

@Serializable
data class OAuthExchangeRequest(val code: String)

@Serializable
data class AuthProvidersDto(
    val email: Boolean = true,
    val yandex: Boolean = false,
)
