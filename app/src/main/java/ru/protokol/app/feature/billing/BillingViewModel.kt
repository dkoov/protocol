package ru.protokol.app.feature.billing

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.protokol.app.R
import ru.protokol.app.core.ui.UiMessage
import ru.protokol.app.core.ui.toUiMessage
import ru.protokol.app.domain.model.PaymentStatus
import ru.protokol.app.domain.model.Product
import ru.protokol.app.domain.repository.AuthRepository
import ru.protokol.app.domain.repository.BillingRepository
import ru.protokol.app.navigation.BillingRoute
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

private const val KEY_PENDING = "pending_payment"
private const val CHECK_ATTEMPTS = 15
private const val CHECK_INTERVAL_MS = 2_000L

@HiltViewModel
class BillingViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val billing: BillingRepository,
    private val auth: AuthRepository,
) : ViewModel() {

    private val local = MutableStateFlow(BillingUiState())
    private var checkJob: Job? = null

    /** Платёж, который ждёт подтверждения. В SavedStateHandle — чтобы пережить уход в браузер. */
    private var pendingPaymentId: String?
        get() = savedStateHandle[KEY_PENDING]
        set(value) { savedStateHandle[KEY_PENDING] = value }

    val uiState: StateFlow<BillingUiState> = combine(auth.currentUser, local) { user, l -> l.copy(user = user) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BillingUiState())

    init {
        savedStateHandle.toRoute<BillingRoute>().paymentId?.let { if (pendingPaymentId == null) pendingPaymentId = it }
        loadCatalog()
        viewModelScope.launch { auth.refreshUser() }
    }

    fun loadCatalog() {
        local.update { it.copy(isLoading = true, loadError = null) }
        viewModelScope.launch {
            billing.catalog()
                .onSuccess { c -> local.update { it.copy(catalog = c, isLoading = false) } }
                .onFailure { e -> local.update { it.copy(isLoading = false, loadError = e.toUiMessage()) } }
        }
    }

    fun onBuy(product: Product) {
        if (local.value.buyingProductId != null) return
        local.update { it.copy(buyingProductId = product.id, result = null) }
        viewModelScope.launch {
            billing.startPayment(product.id)
                .onSuccess { payment ->
                    if (payment.status == PaymentStatus.SUCCEEDED) { // демо-режим: оплачено сразу
                        local.update { it.copy(buyingProductId = null, result = successFor(product)) }
                    } else {
                        pendingPaymentId = payment.id
                        local.update { it.copy(buyingProductId = null, openUrl = payment.confirmationUrl) }
                    }
                }
                .onFailure { e ->
                    local.update { it.copy(buyingProductId = null, result = BillingResult(e.toUiMessage(), false)) }
                }
        }
    }

    fun onUrlOpened() = local.update { it.copy(openUrl = null) }

    /** Экран снова виден (в том числе после браузера) — проверяем незавершённый платёж. */
    fun onResume() {
        val id = pendingPaymentId ?: return
        if (checkJob?.isActive == true) return
        checkJob = viewModelScope.launch {
            local.update { it.copy(isCheckingPayment = true, result = null) }
            repeat(CHECK_ATTEMPTS) {
                val payment = billing.payment(id).getOrNull()
                when (payment?.status) {
                    PaymentStatus.SUCCEEDED -> {
                        pendingPaymentId = null
                        val product = productFor(payment.productId)
                        local.update {
                            it.copy(
                                isCheckingPayment = false,
                                result = product?.let { p -> successFor(p) }
                                    ?: BillingResult(UiMessage.Res(R.string.billing_paid), true),
                            )
                        }
                        return@launch
                    }
                    PaymentStatus.CANCELED -> {
                        pendingPaymentId = null
                        local.update {
                            it.copy(isCheckingPayment = false, result = BillingResult(UiMessage.Res(R.string.billing_canceled), false))
                        }
                        return@launch
                    }
                    else -> delay(CHECK_INTERVAL_MS)
                }
            }
            // Банк ещё не ответил: платёж не забываем, проверим при следующем открытии экрана.
            local.update {
                it.copy(isCheckingPayment = false, result = BillingResult(UiMessage.Res(R.string.billing_still_pending), false))
            }
        }
    }

    fun onResultShown() = local.update { it.copy(result = null) }

    private suspend fun productFor(id: String): Product? =
        local.value.catalog?.products?.firstOrNull { it.id == id }
            ?: billing.catalog().getOrNull()?.products?.firstOrNull { it.id == id }

    private suspend fun successFor(product: Product): BillingResult {
        if (!product.isSubscription) {
            return BillingResult(UiMessage.Res(R.string.billing_paid_minutes, listOf(product.minutes)), true)
        }
        val until = auth.currentUser.first()?.proUntil
        val message = if (until != null) {
            UiMessage.Res(R.string.billing_paid_pro_until, listOf(formatLongDate(until)))
        } else {
            UiMessage.Res(R.string.billing_paid)
        }
        return BillingResult(message, true)
    }
}

private val LongDate = DateTimeFormatter.ofPattern("d MMMM", Locale.forLanguageTag("ru"))

/** «27 декабря». */
internal fun formatLongDate(dateTime: LocalDateTime): String = dateTime.format(LongDate)
