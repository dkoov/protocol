package ru.protokol.app.core.network.dto

import kotlinx.serialization.Serializable

/** Тело любой ошибки сервера: `{code, message, details?}`. */
@Serializable
data class ErrorDto(
    val code: String,
    val message: String,
    val details: List<ErrorDetailDto>? = null,
)

@Serializable
data class ErrorDetailDto(
    val field: String,
    val message: String,
)
