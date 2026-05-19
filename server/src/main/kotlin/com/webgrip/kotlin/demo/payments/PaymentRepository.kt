package com.webgrip.kotlin.demo.payments

import com.webgrip.kotlin.demo.fintech.IdempotencyKey
import com.webgrip.kotlin.demo.fintech.PaymentId
import com.webgrip.kotlin.demo.fintech.PaymentResponse

interface PaymentRepository {
    fun findById(id: PaymentId): PaymentResponse?

    fun findByIdempotencyKey(idempotencyKey: IdempotencyKey): PaymentResponse?

    fun save(
        payment: PaymentResponse,
        idempotencyKey: IdempotencyKey,
    ): PaymentResponse
}
