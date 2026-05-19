package com.webgrip.kotlin.demo.http

import com.webgrip.kotlin.demo.fintech.ErrorResponse
import com.webgrip.kotlin.demo.fintech.IdempotencyKey
import com.webgrip.kotlin.demo.fintech.PaymentId
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.response.respond

suspend fun ApplicationCall.parseIdempotencyKeyHeader(): IdempotencyKey? {
    val header = request.headers["Idempotency-Key"]
    if (header == null) {
        respondError(HttpStatusCode.BadRequest, "Idempotency-Key header is required")
        return null
    }

    return try {
        IdempotencyKey(header)
    } catch (error: IllegalArgumentException) {
        respondError(HttpStatusCode.BadRequest, error.message ?: "Invalid idempotency key.")
        null
    }
}

suspend fun ApplicationCall.parsePaymentId(pathValue: String?): PaymentId? {
    val rawValue =
        pathValue
            ?: run {
                respondError(HttpStatusCode.BadRequest, "Payment ID is required.")
                return null
            }

    return try {
        PaymentId(rawValue)
    } catch (error: IllegalArgumentException) {
        respondError(HttpStatusCode.BadRequest, error.message ?: "Invalid payment ID.")
        null
    }
}

suspend fun ApplicationCall.respondError(
    status: HttpStatusCode,
    message: String,
    code: String = "bad_request",
) {
    respond(status, ErrorResponse(code = code, message = message))
}
