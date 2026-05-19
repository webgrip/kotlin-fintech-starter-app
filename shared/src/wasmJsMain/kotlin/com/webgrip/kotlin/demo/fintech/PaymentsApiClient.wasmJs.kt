package com.webgrip.kotlin.demo.fintech

actual class PaymentsApiClient actual constructor(
    private val baseUrl: String,
) {
    actual suspend fun health(): ApiCallResult<String> = unsupported()

    actual suspend fun createPayment(
        request: CreatePaymentRequest,
        idempotencyKey: IdempotencyKey,
    ): ApiCallResult<PaymentResponse> = unsupported()

    actual suspend fun getPayment(paymentId: PaymentId): ApiCallResult<PaymentResponse> = unsupported()

    private fun <T> unsupported(): ApiCallResult<T> =
        ApiCallResult.Failure(
            message =
                "Payments API client is not implemented for the Wasm web target yet. " +
                        "Use the desktop or Android target against $baseUrl for now.",
        )
}
