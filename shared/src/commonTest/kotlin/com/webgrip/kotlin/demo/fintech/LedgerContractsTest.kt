package com.webgrip.kotlin.demo.fintech

import kotlinx.serialization.encodeToString
import kotlin.test.Test
import kotlin.test.assertTrue

class LedgerContractsTest {
    @Test
    fun `serializes ledger entries`() {
        val encoded =
            fintechNetworkJson.encodeToString(
                LedgerEntry.serializer(),
                LedgerEntry(
                    id = LedgerEntryId("85c94df3-8d16-4d0f-bf36-dcb52107d968"),
                    paymentId = PaymentId("75c94df3-8d16-4d0f-bf36-dcb52107d961"),
                    accountId = AccountId("11111111-1111-1111-1111-111111111111"),
                    amount = MoneyAmount("10.00"),
                    currency = CurrencyCode("EUR"),
                    direction = LedgerDirection.DEBIT,
                    createdAt = "2026-01-01T00:00:00Z",
                ),
            )

        assertTrue(encoded.contains("\"direction\":\"DEBIT\""))
        assertTrue(encoded.contains("\"paymentId\":\"75c94df3-8d16-4d0f-bf36-dcb52107d961\""))
    }
}
