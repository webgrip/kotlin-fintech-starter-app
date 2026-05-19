package com.webgrip.kotlin.demo

import com.webgrip.kotlin.demo.config.DatabaseFactory
import com.webgrip.kotlin.demo.events.LoggingDomainEventPublisher
import com.webgrip.kotlin.demo.ledger.JdbcLedgerRepository
import com.webgrip.kotlin.demo.payments.JdbcPaymentRepository
import com.webgrip.kotlin.demo.payments.PaymentService
import io.ktor.server.application.Application
import io.ktor.server.application.ApplicationStopped

fun Application.productionModule() {
    val dataSource = DatabaseFactory.createDataSource()
    environment.monitor.subscribe(ApplicationStopped) {
        dataSource.close()
    }

    module(
        paymentService =
            PaymentService(
                repository = JdbcPaymentRepository(dataSource),
                ledgerRepository = JdbcLedgerRepository(dataSource),
                eventPublisher = LoggingDomainEventPublisher(),
            ),
    )
}
