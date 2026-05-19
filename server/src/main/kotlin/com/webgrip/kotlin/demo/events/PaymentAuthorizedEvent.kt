package com.webgrip.kotlin.demo.events

import com.webgrip.kotlin.demo.fintech.PaymentId

data class PaymentAuthorizedEvent(
    val paymentId: PaymentId,
    val occurredAt: String,
)
