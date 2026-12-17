package ru.protokol.app.domain.model

/** Что можно купить: «Про» на срок или пакет минут. */
data class Product(
    val id: String,
    val isSubscription: Boolean,
    val title: String,
    val description: String,
    val priceRub: Int,
    /** Для «Про» — минут в месяц, для пакета — сколько добавится. */
    val minutes: Int,
    val days: Int,
)

data class BillingCatalog(
    val products: List<Product>,
    /** Учебная оплата: деньги не списываются. */
    val isTestMode: Boolean,
)

enum class PaymentStatus { PENDING, SUCCEEDED, CANCELED }

data class Payment(
    val id: String,
    val productId: String,
    val status: PaymentStatus,
    /** Страница оплаты, которую надо открыть в браузере. */
    val confirmationUrl: String?,
)
