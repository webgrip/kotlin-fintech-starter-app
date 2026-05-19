package com.webgrip.kotlin.demo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.webgrip.kotlin.demo.fintech.AccountId
import com.webgrip.kotlin.demo.fintech.ApiCallResult
import com.webgrip.kotlin.demo.fintech.CreatePaymentRequest
import com.webgrip.kotlin.demo.fintech.CurrencyCode
import com.webgrip.kotlin.demo.fintech.IdempotencyKey
import com.webgrip.kotlin.demo.fintech.MoneyAmount
import com.webgrip.kotlin.demo.fintech.PaymentId
import com.webgrip.kotlin.demo.fintech.PaymentResponse
import com.webgrip.kotlin.demo.fintech.PaymentsApiClient

data class FintechWorkbenchState(
    val baseUrl: String = "http://localhost:8080",
    val debtorAccountId: String = "11111111-1111-1111-1111-111111111111",
    val creditorAccountId: String = "22222222-2222-2222-2222-222222222222",
    val amount: String = "10.00",
    val currency: String = "EUR",
    val idempotencyKey: String = generateIdempotencyKey(),
    val paymentId: String = "",
    val statusMessage: String = "Ready",
    val latestPayment: PaymentResponse? = null,
    val activityLog: List<ActivityLogEntry> = emptyList(),
    val isBusy: Boolean = false,
)

data class ActivityLogEntry(
    val action: String,
    val detail: String,
)

class FintechWorkbenchStore(
    private val clientFactory: (String) -> PaymentsApiClient = ::PaymentsApiClient,
) {
    var state by mutableStateOf(FintechWorkbenchState())
        private set

    fun updateBaseUrl(value: String) = mutate { copy(baseUrl = value) }

    fun useLocalhost() = mutate { copy(baseUrl = "http://localhost:8080") }

    fun useAndroidEmulator() = mutate { copy(baseUrl = "http://10.0.2.2:8080") }

    fun updateDebtorAccountId(value: String) = mutate { copy(debtorAccountId = value) }

    fun updateCreditorAccountId(value: String) = mutate { copy(creditorAccountId = value) }

    fun updateAmount(value: String) = mutate { copy(amount = value) }

    fun updateCurrency(value: String) = mutate { copy(currency = value.uppercase()) }

    fun updateIdempotencyKey(value: String) = mutate { copy(idempotencyKey = value) }

    fun updatePaymentId(value: String) = mutate { copy(paymentId = value) }

    fun refreshIdempotencyKey() = mutate { copy(idempotencyKey = generateIdempotencyKey()) }

    suspend fun checkHealth() {
        submit("Health") { client ->
            client.health()
        }
    }

    suspend fun createPayment() {
        submit("Create payment") { client ->
            client.createPayment(
                request =
                    CreatePaymentRequest(
                        debtorAccountId = AccountId(state.debtorAccountId.trim()),
                        creditorAccountId = AccountId(state.creditorAccountId.trim()),
                        amount = MoneyAmount(state.amount.trim()),
                        currency = CurrencyCode(state.currency.trim().uppercase()),
                    ),
                idempotencyKey = IdempotencyKey(state.idempotencyKey.trim()),
            )
        }
    }

    suspend fun fetchPayment() {
        submit("Fetch payment") { client ->
            client.getPayment(PaymentId(state.paymentId.trim()))
        }
    }

    private suspend fun submit(
        action: String,
        operation: suspend (PaymentsApiClient) -> ApiCallResult<*>,
    ) {
        if (state.isBusy) {
            return
        }

        mutate { copy(isBusy = true) }
        val result =
            runCatching { operation(clientFactory(state.baseUrl.trim())) }
                .getOrElse { error ->
                    ApiCallResult.Failure(error.message ?: "Unexpected client failure.")
                }

        when (result) {
            is ApiCallResult.Success<*> -> handleSuccess(action, result)
            is ApiCallResult.Failure -> handleFailure(action, result)
        }

        mutate { copy(isBusy = false) }
    }

    private fun handleSuccess(
        action: String,
        result: ApiCallResult.Success<*>,
    ) {
        val replay = result.headers["idempotent-replay"]?.firstOrNull()
        val detail =
            buildString {
                append("HTTP ${result.statusCode}")
                if (replay != null) {
                    append(" | replay=$replay")
                }
                val value = result.value
                if (value is PaymentResponse) {
                    append(" | ${value.status}")
                    append(" | ${value.amount.value} ${value.currency.value}")
                }
            }

        mutate {
            val payment = result.value as? PaymentResponse
            copy(
                statusMessage = "$action succeeded",
                latestPayment = payment ?: latestPayment,
                paymentId = payment?.id?.value ?: paymentId,
                activityLog = prependLog(action, detail),
            )
        }
    }

    private fun handleFailure(
        action: String,
        result: ApiCallResult.Failure,
    ) {
        val detail =
            buildString {
                append(result.message)
                if (result.statusCode != null) {
                    append(" | HTTP ${result.statusCode}")
                }
                if (result.errorCode != null) {
                    append(" | ${result.errorCode}")
                }
                if (result.details.isNotEmpty()) {
                    append(" | ")
                    append(result.details.entries.joinToString { "${it.key}: ${it.value}" })
                }
            }

        mutate {
            copy(
                statusMessage = "$action failed",
                activityLog = prependLog(action, detail),
            )
        }
    }

    private fun FintechWorkbenchState.prependLog(
        action: String,
        detail: String,
    ): List<ActivityLogEntry> = (listOf(ActivityLogEntry(action = action, detail = detail)) + activityLog).take(8)

    private inline fun mutate(transform: FintechWorkbenchState.() -> FintechWorkbenchState) {
        state = state.transform()
    }
}

internal fun generateIdempotencyKey(): String {
    val chars = "abcdef0123456789"
    return buildString {
        append("demo-")
        repeat(20) {
            append(chars.random())
        }
    }
}
