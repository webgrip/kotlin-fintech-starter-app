package com.webgrip.kotlin.demo.fintech

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class PaymentsApiCoreTest {
    @Test
    fun `parses successful payment payloads`() =
        runTest {
            val core =
                PaymentsApiCore(
                    FakePaymentsHttpEngine(
                        RawApiResponse(
                            statusCode = 201,
                            body =
                                """
                                {
                                  "id": "85c94df3-8d16-4d0f-bf36-dcb52107d968",
                                  "debtorAccountId": "11111111-1111-1111-1111-111111111111",
                                  "creditorAccountId": "22222222-2222-2222-2222-222222222222",
                                  "amount": "10.00",
                                  "currency": "EUR",
                                  "status": "AUTHORIZED",
                                  "createdAt": "2026-01-01T00:00:00Z",
                                  "updatedAt": "2026-01-01T00:00:00Z"
                                }
                                """.trimIndent(),
                        ),
                    ),
                )

            val result = core.getPayment(PaymentId("85c94df3-8d16-4d0f-bf36-dcb52107d968"))

            val success = assertIs<ApiCallResult.Success<PaymentResponse>>(result)
            assertEquals("AUTHORIZED", success.value.status.name)
            assertEquals("10.00", success.value.amount.value)
        }

    @Test
    fun `parses backend error payloads into structured failure data`() =
        runTest {
            val core =
                PaymentsApiCore(
                    FakePaymentsHttpEngine(
                        RawApiResponse(
                            statusCode = 400,
                            body =
                                """
                                {
                                  "code": "validation_failed",
                                  "message": "Request validation failed",
                                  "details": {
                                    "currency": "must match ^[A-Z]{3}$",
                                    "amount": "must be greater than zero"
                                  }
                                }
                                """.trimIndent(),
                        ),
                    ),
                )

            val result =
                core.createPayment(
                    request =
                        CreatePaymentRequest(
                            debtorAccountId = AccountId("11111111-1111-1111-1111-111111111111"),
                            creditorAccountId = AccountId("22222222-2222-2222-2222-222222222222"),
                            amount = MoneyAmount("10.00"),
                            currency = CurrencyCode("EUR"),
                        ),
                    idempotencyKey = IdempotencyKey("desktop-key-12345678"),
                )

            val failure = assertIs<ApiCallResult.Failure>(result)
            assertEquals(400, failure.statusCode)
            assertEquals("validation_failed", failure.errorCode)
            assertEquals("Request validation failed", failure.message)
            assertEquals("must match ^[A-Z]{3}$", failure.details["currency"])
        }

    @Test
    fun `preserves replay header on duplicate responses`() =
        runTest {
            val core =
                PaymentsApiCore(
                    FakePaymentsHttpEngine(
                        RawApiResponse(
                            statusCode = 200,
                            body =
                                """
                                {
                                  "id": "85c94df3-8d16-4d0f-bf36-dcb52107d968",
                                  "debtorAccountId": "11111111-1111-1111-1111-111111111111",
                                  "creditorAccountId": "22222222-2222-2222-2222-222222222222",
                                  "amount": "10.00",
                                  "currency": "EUR",
                                  "status": "AUTHORIZED",
                                  "createdAt": "2026-01-01T00:00:00Z",
                                  "updatedAt": "2026-01-01T00:00:00Z"
                                }
                                """.trimIndent(),
                            headers = mapOf("Idempotent-Replay" to listOf("true")),
                        ),
                    ),
                )

            val result =
                core.createPayment(
                    request =
                        CreatePaymentRequest(
                            debtorAccountId = AccountId("11111111-1111-1111-1111-111111111111"),
                            creditorAccountId = AccountId("22222222-2222-2222-2222-222222222222"),
                            amount = MoneyAmount("10.00"),
                            currency = CurrencyCode("EUR"),
                        ),
                    idempotencyKey = IdempotencyKey("desktop-key-12345678"),
                )

            val success = assertIs<ApiCallResult.Success<PaymentResponse>>(result)
            assertEquals("true", success.headers["idempotent-replay"]?.firstOrNull())
            assertTrue(success.value.id.value.isNotBlank())
        }
}

private class FakePaymentsHttpEngine(
    private vararg val responses: RawApiResponse,
) : PaymentsHttpEngine {
    private var index = 0

    override suspend fun execute(
        method: String,
        path: String,
        body: String?,
        headers: Map<String, String>,
    ): RawApiResponse = responses[index++]
}
