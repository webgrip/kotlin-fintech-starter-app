package com.webgrip.kotlin.demo

import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ApplicationTest {
    private val validCreatePaymentJson =
        """
        {
          "debtorAccountId": "11111111-1111-1111-1111-111111111111",
          "creditorAccountId": "22222222-2222-2222-2222-222222222222",
          "amount": "10.00",
          "currency": "EUR"
        }
        """.trimIndent()

    @Test
    fun healthEndpointReturnsJsonStatus() =
        testApplication {
            application {
                module()
            }

            val response = client.get("/health")

            assertEquals(HttpStatusCode.OK, response.status)
            assertTrue(response.bodyAsText().contains("\"status\":\"ok\""))
            assertTrue(response.headers["X-Correlation-Id"]?.isNotBlank() == true)
        }

    @Test
    fun createPaymentReturnsCreatedAndLocation() =
        testApplication {
            application {
                module()
            }

            val response =
                client.post("/payments") {
                    header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                    header("Idempotency-Key", "demo-key-12345678")
                    setBody(validCreatePaymentJson)
                }

            assertEquals(HttpStatusCode.Created, response.status)
            assertTrue(response.headers[HttpHeaders.Location]?.startsWith("/payments/") == true)
            assertTrue(response.bodyAsText().contains("\"status\":\"AUTHORIZED\""))
        }

    @Test
    fun duplicatePaymentReturnsReplayHeader() =
        testApplication {
            application {
                module()
            }

            client.post("/payments") {
                header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                header("Idempotency-Key", "demo-key-12345678")
                setBody(validCreatePaymentJson)
            }

            val replay =
                client.post("/payments") {
                    header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                    header("Idempotency-Key", "demo-key-12345678")
                    setBody(validCreatePaymentJson)
                }

            assertEquals(HttpStatusCode.OK, replay.status)
            assertEquals("true", replay.headers["Idempotent-Replay"])
        }

    @Test
    fun fetchPaymentReturnsStoredPayment() =
        testApplication {
            application {
                module()
            }

            val created =
                client.post("/payments") {
                    header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                    header("Idempotency-Key", "demo-key-12345678")
                    setBody(validCreatePaymentJson)
                }

            val paymentPath = created.headers[HttpHeaders.Location] ?: error("Missing location header")
            val response = client.get(paymentPath)

            assertEquals(HttpStatusCode.OK, response.status)
            assertTrue(response.bodyAsText().contains("\"currency\":\"EUR\""))
        }

    @Test
    fun createPaymentWithoutIdempotencyKeyReturnsBadRequest() =
        testApplication {
            application {
                module()
            }

            val response =
                client.post("/payments") {
                    header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
                    setBody(validCreatePaymentJson)
                }

            assertEquals(HttpStatusCode.BadRequest, response.status)
            assertTrue(response.bodyAsText().contains("Idempotency-Key header is required"))
        }
}
