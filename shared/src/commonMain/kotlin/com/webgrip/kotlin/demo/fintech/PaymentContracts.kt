package com.webgrip.kotlin.demo.fintech

import kotlinx.serialization.Serializable

object FintechApiRoutes {
    const val PAYMENTS = "/payments"

    fun paymentById(paymentId: PaymentId): String = "$PAYMENTS/${paymentId.value}"
}

@Serializable
@JvmInline
value class AccountId(val value: String) {
    init {
        requireUuid(value, "Account ID")
    }
}

@Serializable
@JvmInline
value class PaymentId(val value: String) {
    init {
        requireUuid(value, "Payment ID")
    }
}

@Serializable
@JvmInline
value class IdempotencyKey(val value: String) {
    init {
        requireIdempotencyKey(value)
    }
}

@Serializable
@JvmInline
value class CurrencyCode(val value: String) {
    init {
        requireCurrencyCode(value)
    }
}

@Serializable
@JvmInline
value class MoneyAmount(val value: String) {
    init {
        requirePositiveAmount(value)
    }
}

@Serializable
enum class PaymentStatus {
    REQUESTED,
    AUTHORIZED,
    DECLINED,
}

@Serializable
data class CreatePaymentRequest(
    val debtorAccountId: AccountId,
    val creditorAccountId: AccountId,
    val amount: MoneyAmount,
    val currency: CurrencyCode,
) {
    init {
        require(debtorAccountId != creditorAccountId) {
            "Debtor and creditor account IDs must be different."
        }
    }
}

@Serializable
data class PaymentResponse(
    val id: PaymentId,
    val debtorAccountId: AccountId,
    val creditorAccountId: AccountId,
    val amount: MoneyAmount,
    val currency: CurrencyCode,
    val status: PaymentStatus,
    val createdAt: String,
    val updatedAt: String,
)

@Serializable
data class ErrorResponse(
    val code: String,
    val message: String,
    val details: Map<String, String> = emptyMap(),
)
