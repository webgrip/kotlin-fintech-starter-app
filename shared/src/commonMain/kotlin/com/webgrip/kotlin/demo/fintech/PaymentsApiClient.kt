package com.webgrip.kotlin.demo.fintech

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

sealed interface ApiCallResult<out T> {
    data class Success<T>(
        val value: T,
        val statusCode: Int,
        val headers: Map<String, List<String>> = emptyMap(),
    ) : ApiCallResult<T>

    data class Failure(
        val message: String,
        val statusCode: Int? = null,
        val body: String? = null,
        val errorCode: String? = null,
        val details: Map<String, String> = emptyMap(),
    ) : ApiCallResult<Nothing>
}

expect class PaymentsApiClient(baseUrl: String) {
    suspend fun health(): ApiCallResult<String>

    suspend fun createPayment(
        request: CreatePaymentRequest,
        idempotencyKey: IdempotencyKey,
    ): ApiCallResult<PaymentResponse>

    suspend fun getPayment(paymentId: PaymentId): ApiCallResult<PaymentResponse>
}

internal data class RawApiResponse(
    val statusCode: Int,
    val body: String,
    val headers: Map<String, List<String>> = emptyMap(),
)

internal interface PaymentsHttpEngine {
    suspend fun execute(
        method: String,
        path: String,
        body: String? = null,
        headers: Map<String, String> = emptyMap(),
    ): RawApiResponse
}

internal class PaymentsApiCore(
    private val engine: PaymentsHttpEngine,
) {
    suspend fun health(): ApiCallResult<String> =
        execute(
            method = "GET",
            path = "health",
        ) { response ->
            ApiCallResult.Success(
                value = response.body,
                statusCode = response.statusCode,
                headers = response.headers.lowercaseKeys(),
            )
        }

    suspend fun createPayment(
        request: CreatePaymentRequest,
        idempotencyKey: IdempotencyKey,
    ): ApiCallResult<PaymentResponse> =
        execute(
            method = "POST",
            path = FintechApiRoutes.PAYMENTS.removePrefix("/"),
            body = fintechNetworkJson.encodeToString(CreatePaymentRequest.serializer(), request),
            headers =
                mapOf(
                    "Content-Type" to "application/json",
                    "Accept" to "application/json",
                    "Idempotency-Key" to idempotencyKey.value,
                ),
        ) { response ->
            ApiCallResult.Success(
                value = fintechNetworkJson.decodeFromString(PaymentResponse.serializer(), response.body),
                statusCode = response.statusCode,
                headers = response.headers.lowercaseKeys(),
            )
        }

    suspend fun getPayment(paymentId: PaymentId): ApiCallResult<PaymentResponse> =
        execute(
            method = "GET",
            path = FintechApiRoutes.paymentById(paymentId).removePrefix("/"),
            headers = mapOf("Accept" to "application/json"),
        ) { response ->
            ApiCallResult.Success(
                value = fintechNetworkJson.decodeFromString(PaymentResponse.serializer(), response.body),
                statusCode = response.statusCode,
                headers = response.headers.lowercaseKeys(),
            )
        }

    private suspend inline fun <T> execute(
        method: String,
        path: String,
        body: String? = null,
        headers: Map<String, String> = emptyMap(),
        onSuccess: (RawApiResponse) -> ApiCallResult.Success<T>,
    ): ApiCallResult<T> =
        try {
            val response = engine.execute(method = method, path = path, body = body, headers = headers)
            if (response.statusCode in 200..299) {
                onSuccess(response)
            } else {
                response.toFailure()
            }
        } catch (error: Exception) {
            ApiCallResult.Failure(message = error.message ?: "Unexpected client failure.")
        }
}

internal val fintechNetworkJson =
    Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

internal fun parseErrorResponse(body: String): ErrorResponse? =
    try {
        fintechNetworkJson.decodeFromString(ErrorResponse.serializer(), body)
    } catch (_: SerializationException) {
        null
    }

internal fun Map<String, List<String>>.lowercaseKeys(): Map<String, List<String>> =
    entries.associate { entry ->
        entry.key.lowercase() to entry.value
    }

internal fun RawApiResponse.toFailure(): ApiCallResult.Failure {
    val parsed = parseErrorResponse(body)
    return ApiCallResult.Failure(
        message = parsed?.message ?: "Backend returned HTTP $statusCode.",
        statusCode = statusCode,
        body = body,
        errorCode = parsed?.code,
        details = parsed?.details ?: emptyMap(),
    )
}
