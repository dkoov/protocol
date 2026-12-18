package ru.protokol.app.feature.billing

import ru.protokol.app.core.ui.UiMessage
import ru.protokol.app.domain.model.BillingCatalog
import ru.protokol.app.domain.model.User

data class BillingUiState(
    val user: User? = null,
    val catalog: BillingCatalog? = null,
    val isLoading: Boolean = true,
    val loadError: UiMessage? = null,
    /** Для какого товара сейчас создаётся платёж (крутилка на кнопке). */
    val buyingProductId: String? = null,
    /** Вернулись из браузера — ждём подтверждения оплаты от сервера. */
    val isCheckingPayment: Boolean = false,
    /** Итог покупки или ошибка — показывается плашкой. */
    val result: BillingResult? = null,
    /** Ссылка на страницу оплаты, которую экран должен открыть в браузере. */
    val openUrl: String? = null,
)

data class BillingResult(val message: UiMessage, val isSuccess: Boolean)
