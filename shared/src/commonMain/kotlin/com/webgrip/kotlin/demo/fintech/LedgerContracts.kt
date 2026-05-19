package com.webgrip.kotlin.demo.fintech

import kotlinx.serialization.Serializable

@Serializable
@JvmInline
value class LedgerEntryId(val value: String) {
    init {
        requireUuid(value, "Ledger entry ID")
    }
}

@Serializable
enum class LedgerDirection {
    DEBIT,
    CREDIT,
}

@Serializable
data class LedgerEntry(
    val id: LedgerEntryId,
    val paymentId: PaymentId,
    val accountId: AccountId,
    val amount: MoneyAmount,
    val currency: CurrencyCode,
    val direction: LedgerDirection,
    val createdAt: String,
)
