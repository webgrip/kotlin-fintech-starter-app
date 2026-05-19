package com.webgrip.kotlin.demo.payments

import com.webgrip.kotlin.demo.events.DomainEventPublisher
import com.webgrip.kotlin.demo.events.PaymentAuthorizedEvent
import com.webgrip.kotlin.demo.fintech.CreatePaymentRequest
import com.webgrip.kotlin.demo.fintech.IdempotencyKey
import com.webgrip.kotlin.demo.fintech.LedgerDirection
import com.webgrip.kotlin.demo.fintech.LedgerEntry
import com.webgrip.kotlin.demo.fintech.LedgerEntryId
import com.webgrip.kotlin.demo.fintech.PaymentId
import com.webgrip.kotlin.demo.fintech.PaymentResponse
import com.webgrip.kotlin.demo.fintech.PaymentStatus
import com.webgrip.kotlin.demo.ledger.LedgerRepository
import java.time.Clock
import java.time.Instant
import java.util.UUID

sealed interface CreatePaymentResult {
    data class Created(val payment: PaymentResponse) : CreatePaymentResult

    data class Duplicate(val payment: PaymentResponse) : CreatePaymentResult
}

class PaymentService(
    private val repository: PaymentRepository,
    private val ledgerRepository: LedgerRepository,
    private val eventPublisher: DomainEventPublisher,
    private val clock: Clock = Clock.systemUTC(),
) {
    fun createPayment(
        request: CreatePaymentRequest,
        idempotencyKey: IdempotencyKey,
    ): CreatePaymentResult {
        val existing = repository.findByIdempotencyKey(idempotencyKey)
        if (existing != null) {
            return CreatePaymentResult.Duplicate(existing)
        }

        val now = Instant.now(clock).toString()
        val payment =
            PaymentResponse(
                id = PaymentId(UUID.randomUUID().toString()),
                debtorAccountId = request.debtorAccountId,
                creditorAccountId = request.creditorAccountId,
                amount = request.amount,
                currency = request.currency,
                status = PaymentStatus.AUTHORIZED,
                createdAt = now,
                updatedAt = now,
            )

        repository.save(payment, idempotencyKey)
        ledgerRepository.appendAuthorization(
            listOf(
                LedgerEntry(
                    id = LedgerEntryId(UUID.randomUUID().toString()),
                    paymentId = payment.id,
                    accountId = payment.debtorAccountId,
                    amount = payment.amount,
                    currency = payment.currency,
                    direction = LedgerDirection.DEBIT,
                    createdAt = now,
                ),
                LedgerEntry(
                    id = LedgerEntryId(UUID.randomUUID().toString()),
                    paymentId = payment.id,
                    accountId = payment.creditorAccountId,
                    amount = payment.amount,
                    currency = payment.currency,
                    direction = LedgerDirection.CREDIT,
                    createdAt = now,
                ),
            ),
        )
        eventPublisher.publish(PaymentAuthorizedEvent(paymentId = payment.id, occurredAt = now))
        return CreatePaymentResult.Created(payment)
    }

    fun getPayment(id: PaymentId): PaymentResponse? = repository.findById(id)
}
