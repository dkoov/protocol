package ru.protokol.app.core.network.dto

import kotlinx.serialization.Serializable

@Serializable
data class ProductDto(
    val id: String,
    /** subscription | pack */
    val kind: String,
    val title: String,
    val description: String,
    val priceRub: Int,
    val minutes: Int,
    val days: Int = 0,
)

@Serializable
data class ProductListDto(
    val items: List<ProductDto>,
    /** test | yookassa */
    val provider: String,
)

@Serializable
data class CreatePaymentRequest(
    val productId: String,
)

@Serializable
data class PaymentDto(
    val id: String,
    val productId: String,
    val amountRub: Int,
    /** pending | succeeded | canceled */
    val status: String,
    val confirmationUrl: String? = null,
    val createdAt: String,
    val paidAt: String? = null,
)
