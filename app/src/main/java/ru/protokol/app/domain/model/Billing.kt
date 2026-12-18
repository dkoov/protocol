package ru.protokol.app.domain.model

/** Пакет минут, который можно купить. */
data class Product(
    val id: String,
    val title: String,
    val description: String,
    val priceRub: Int,
    /** Сколько минут добавится на счёт. */
    val minutes: Int,
)

data class BillingCatalog(
    val products: List<Product>,
    /** Учебная оплата: деньги не списываются. */
    val isTestMode: Boolean,
    /** Оплата подключена. Если нет — цены показываются для справки, кнопки «Скоро». */
    val paymentsEnabled: Boolean = true,
)

enum class PaymentStatus { PENDING, SUCCEEDED, CANCELED }

data class Payment(
    val id: String,
    val productId: String,
    val status: PaymentStatus,
    /** Страница оплаты, которую надо открыть в браузере. */
    val confirmationUrl: String?,
)
