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
        Product("pro_month", true, "Про на 30 дней", "300 минут в месяц вместо 15.", 299, 300, 30),
        Product("pack_60", false, "60 минут", "Не сгорают.", 99, 60, 0),
        Product("pack_300", false, "300 минут", "Не сгорают. Выгоднее на 30%.", 349, 300, 0),
    )

    override suspend fun catalog(): Result<BillingCatalog> = Result.success(BillingCatalog(products, isTestMode = true))

    override suspend fun startPayment(productId: String): Result<Payment> {
        delay(400)
        val product = products.first { it.id == productId }
        auth.applyPurchase(product)
        return Result.success(Payment(UUID.randomUUID().toString(), productId, PaymentStatus.SUCCEEDED, null))
    }

    override suspend fun payment(paymentId: String): Result<Payment> =
        Result.success(Payment(paymentId, "", PaymentStatus.SUCCEEDED, null))
}
