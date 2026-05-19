package com.webgrip.kotlin.demo.payments

import com.webgrip.kotlin.demo.fintech.IdempotencyKey
import com.webgrip.kotlin.demo.fintech.PaymentId
import com.webgrip.kotlin.demo.fintech.PaymentResponse

class InMemoryPaymentRepository : PaymentRepository {
    private val paymentsById = linkedMapOf<PaymentId, PaymentResponse>()
    private val paymentsByIdempotencyKey = linkedMapOf<IdempotencyKey, PaymentResponse>()

    override fun findById(id: PaymentId): PaymentResponse? = paymentsById[id]

    override fun findByIdempotencyKey(idempotencyKey: IdempotencyKey): PaymentResponse? =
        paymentsByIdempotencyKey[idempotencyKey]

    override fun save(
        payment: PaymentResponse,
        idempotencyKey: IdempotencyKey,
    ): PaymentResponse {
        paymentsById[payment.id] = payment
        paymentsByIdempotencyKey[idempotencyKey] = payment
        return payment
    }
}
