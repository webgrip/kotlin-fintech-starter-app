package com.webgrip.kotlin.demo.fintech

private val uuidPattern =
    Regex(
        pattern = "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$",
    )

private val currencyCodePattern = Regex(pattern = "^[A-Z]{3}$")
private val amountPattern = Regex(pattern = "^(0|[1-9]\\d*)(\\.\\d{1,4})?$")

internal fun requireUuid(
    value: String,
    fieldName: String,
) {
    require(uuidPattern.matches(value)) { "$fieldName must be a valid UUID." }
}

internal fun requireCurrencyCode(value: String) {
    require(currencyCodePattern.matches(value)) { "Currency must be a valid ISO 4217 code." }
}

internal fun requirePositiveAmount(value: String) {
    require(amountPattern.matches(value)) { "Amount must be a positive decimal with up to 4 fractional digits." }
    require(value.filter { it != '.' }.any { it != '0' }) { "Amount must be greater than zero." }
}

internal fun requireIdempotencyKey(value: String) {
    require(value.isNotBlank()) { "Idempotency key must not be blank." }
    require(value.length in 16..128) { "Idempotency key must be between 16 and 128 characters." }
}
