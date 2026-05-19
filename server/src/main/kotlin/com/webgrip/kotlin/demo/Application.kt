package com.webgrip.kotlin.demo

import com.webgrip.kotlin.demo.events.LoggingDomainEventPublisher
import com.webgrip.kotlin.demo.fintech.CreatePaymentRequest
import com.webgrip.kotlin.demo.fintech.FintechApiRoutes
import com.webgrip.kotlin.demo.http.parseIdempotencyKeyHeader
import com.webgrip.kotlin.demo.http.parsePaymentId
import com.webgrip.kotlin.demo.http.respondError
import com.webgrip.kotlin.demo.ledger.InMemoryLedgerRepository
import com.webgrip.kotlin.demo.observability.RequestMetricsRegistry
import com.webgrip.kotlin.demo.observability.RequestObservabilityPlugin
import com.webgrip.kotlin.demo.payments.CreatePaymentResult
import com.webgrip.kotlin.demo.payments.InMemoryPaymentRepository
import com.webgrip.kotlin.demo.payments.PaymentService
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.ContentTransformationException
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

fun main() {
    embeddedServer(Netty, port = SERVER_PORT, host = "0.0.0.0", module = Application::productionModule)
        .start(wait = true)
}

fun Application.module(
    paymentService: PaymentService =
        PaymentService(
            repository = InMemoryPaymentRepository(),
            ledgerRepository = InMemoryLedgerRepository(),
            eventPublisher = LoggingDomainEventPublisher(),
        ),
) {
    install(ContentNegotiation) {
        json(fintechJson)
    }
    install(RequestObservabilityPlugin)

    routing {
        get("/health") {
            call.respond(
                status = HttpStatusCode.OK,
                message = HealthResponse(status = "ok", service = "kotlin-demo-server", version = "1.0.0"),
            )
        }

        get("/metrics") {
            call.respondText(
                text = RequestMetricsRegistry.prometheusText(),
                contentType = ContentType.Text.Plain,
                status = HttpStatusCode.OK,
            )
        }

        post(FintechApiRoutes.PAYMENTS) {
            val idempotencyKey = call.parseIdempotencyKeyHeader() ?: return@post

            val request =
                try {
                    call.receive<CreatePaymentRequest>()
                } catch (_: ContentTransformationException) {
                    call.respondError(HttpStatusCode.BadRequest, "Request body must be valid JSON.")
                    return@post
                } catch (error: IllegalArgumentException) {
                    call.respondError(HttpStatusCode.BadRequest, error.message ?: "Invalid request")
                    return@post
                }

            when (val result = paymentService.createPayment(request, idempotencyKey)) {
                is CreatePaymentResult.Created -> {
                    call.response.headers.append(HttpHeaders.Location, FintechApiRoutes.paymentById(result.payment.id))
                    call.respond(HttpStatusCode.Created, result.payment)
                }

                is CreatePaymentResult.Duplicate -> {
                    call.response.headers.append("Idempotent-Replay", "true")
                    call.respond(HttpStatusCode.OK, result.payment)
                }
            }
        }

        get("${FintechApiRoutes.PAYMENTS}/{id}") {
            val paymentId = call.parsePaymentId(call.parameters["id"]) ?: return@get

            val payment = paymentService.getPayment(paymentId)
            if (payment == null) {
                call.respondError(HttpStatusCode.NotFound, "Payment not found.", code = "not_found")
                return@get
            }

            call.respond(HttpStatusCode.OK, payment)
        }
    }
}

@Serializable
private data class HealthResponse(
    val status: String,
    val service: String,
    val version: String,
)

private val fintechJson =
    Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }
