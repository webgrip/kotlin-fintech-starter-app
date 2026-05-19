package com.webgrip.kotlin.demo.fintech

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class PaymentContractsTest {
    private val json = Json { prettyPrint = false }

    @Test
    fun `serializes a payment response`() {
        val response =
            PaymentResponse(
                id = PaymentId("85c94df3-8d16-4d0f-bf36-dcb52107d968"),
                debtorAccountId = AccountId("11111111-1111-1111-1111-111111111111"),
                creditorAccountId = AccountId("22222222-2222-2222-2222-222222222222"),
                amount = MoneyAmount("10.00"),
                currency = CurrencyCode("EUR"),
                status = PaymentStatus.AUTHORIZED,
                createdAt = "2026-01-01T00:00:00Z",
                updatedAt = "2026-01-01T00:00:00Z",
            )

        val encoded = json.encodeToString(PaymentResponse.serializer(), response)

        assertEquals(true, encoded.contains("\"status\":\"AUTHORIZED\""))
        assertEquals(true, encoded.contains("\"amount\":\"10.00\""))
    }

    @Test
    fun `rejects non-positive amounts`() {
        val error =
            assertFailsWith<IllegalArgumentException> {
                MoneyAmount("0.0000")
            }

        assertEquals("Amount must be greater than zero.", error.message)
    }

    @Test
    fun `rejects duplicate debtor and creditor account ids`() {
        val accountId = AccountId("11111111-1111-1111-1111-111111111111")

        val error =
            assertFailsWith<IllegalArgumentException> {
                CreatePaymentRequest(
                    debtorAccountId = accountId,
                    creditorAccountId = accountId,
                    amount = MoneyAmount("10.00"),
                    currency = CurrencyCode("EUR"),
                )
            }

        assertEquals("Debtor and creditor account IDs must be different.", error.message)
    }

    @Test
    fun `builds a payment lookup route`() {
        val path = FintechApiRoutes.paymentById(PaymentId("85c94df3-8d16-4d0f-bf36-dcb52107d968"))

        assertEquals("/payments/85c94df3-8d16-4d0f-bf36-dcb52107d968", path)
    }
}
