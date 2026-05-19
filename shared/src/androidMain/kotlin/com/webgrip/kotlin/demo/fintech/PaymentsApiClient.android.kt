package com.webgrip.kotlin.demo.fintech

import java.net.HttpURLConnection
import java.net.URL

actual class PaymentsApiClient actual constructor(
    baseUrl: String,
) {
    private val core = PaymentsApiCore(JavaNetPaymentsHttpEngine(baseUrl))

    actual suspend fun health(): ApiCallResult<String> = core.health()

    actual suspend fun createPayment(
        request: CreatePaymentRequest,
        idempotencyKey: IdempotencyKey,
    ): ApiCallResult<PaymentResponse> = core.createPayment(request, idempotencyKey)

    actual suspend fun getPayment(paymentId: PaymentId): ApiCallResult<PaymentResponse> = core.getPayment(paymentId)
}

private class JavaNetPaymentsHttpEngine(
    baseUrl: String,
) : PaymentsHttpEngine {
    private val normalizedBaseUrl = if (baseUrl.endsWith('/')) baseUrl else "$baseUrl/"

    override suspend fun execute(
        method: String,
        path: String,
        body: String?,
        headers: Map<String, String>,
    ): RawApiResponse {
        val connection =
            (URL(normalizedBaseUrl + path).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                doInput = true
                headers.forEach { (name, value) -> setRequestProperty(name, value) }
                if (body != null) {
                    doOutput = true
                    outputStream.bufferedWriter().use { writer ->
                        writer.write(body)
                    }
                }
            }

        return connection.useResponse { response -> response }
    }
}

private inline fun <T> HttpURLConnection.useResponse(block: (RawApiResponse) -> T): T {
    val isSuccess = responseCode in 200..299
    val responseBody =
        (if (isSuccess) inputStream else errorStream)
            ?.bufferedReader()
            ?.use { it.readText() }
            .orEmpty()
    val response =
        RawApiResponse(
            statusCode = responseCode,
            body = responseBody,
            headers =
                headerFields.filterKeys { it != null }
                    .mapKeys { it.key.orEmpty().lowercase() },
        )

    return try {
        block(response)
    } finally {
        disconnect()
    }
}
