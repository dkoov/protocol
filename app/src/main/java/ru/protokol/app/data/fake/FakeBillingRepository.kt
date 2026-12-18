package ru.protokol.app.data.fake

import kotlinx.coroutines.delay
import ru.protokol.app.domain.model.BillingCatalog
import ru.protokol.app.domain.model.Payment
import ru.protokol.app.domain.model.PaymentStatus
import ru.protokol.app.domain.model.Product
import ru.protokol.app.domain.repository.BillingRepository
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** Демо-режим: покупка проходит сразу, без браузера. */
@Singleton
class FakeBillingRepository @Inject constructor(
    private val auth: FakeAuthRepository,
) : BillingRepository {

    private val products = listOf(
        Product("pack_60", "60 минут", "Не сгорают. Тратятся, когда бесплатные закончились.", 139, 60),
        Product("pack_300", "300 минут", "Не сгорают. Минута выходит вдвое дешевле.", 349, 300),
    )

    override suspend fun catalog(): Result<BillingCatalog> = Result.success(BillingCatalog(products, isTestMode = false, paymentsEnabled = false))

    override suspend fun startPayment(productId: String): Result<Payment> {
        delay(400)
        val product = products.first { it.id == productId }
        auth.applyPurchase(product)
        return Result.success(Payment(UUID.randomUUID().toString(), productId, PaymentStatus.SUCCEEDED, null))
    }

    override suspend fun payment(paymentId: String): Result<Payment> =
        Result.success(Payment(paymentId, "", PaymentStatus.SUCCEEDED, null))
}
