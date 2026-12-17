package ru.protokol.app.data.remote

import ru.protokol.app.core.network.ProtokolApi
import ru.protokol.app.core.network.dto.CreatePaymentRequest
import ru.protokol.app.core.network.mapper.toDomain
import ru.protokol.app.core.network.runApi
import ru.protokol.app.domain.model.BillingCatalog
import ru.protokol.app.domain.model.Payment
import ru.protokol.app.domain.model.PaymentStatus
import ru.protokol.app.domain.repository.AuthRepository
import ru.protokol.app.domain.repository.BillingRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RemoteBillingRepository @Inject constructor(
    private val api: ProtokolApi,
    private val auth: AuthRepository,
) : BillingRepository {

    override suspend fun catalog(): Result<BillingCatalog> = runApi { api.getProducts().toDomain() }

    override suspend fun startPayment(productId: String): Result<Payment> =
        runApi { api.createPayment(CreatePaymentRequest(productId)).toDomain() }

    override suspend fun payment(paymentId: String): Result<Payment> =
        runApi { api.getPayment(paymentId).toDomain() }.onSuccess {
            // Оплачено — минуты и тариф поменялись, перечитываем профиль.
            if (it.status == PaymentStatus.SUCCEEDED) auth.refreshUser()
        }
}
