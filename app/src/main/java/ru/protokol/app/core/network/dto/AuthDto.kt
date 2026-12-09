package ru.protokol.app.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String,
    val consentGiven: Boolean,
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
data class UserDto(
    val id: String,
    val name: String,
    val email: String,
    val minutesUsed: Int,
    val minutesLimit: Int,
    /** ISO 8601, UTC. */
    val createdAt: String,
)
