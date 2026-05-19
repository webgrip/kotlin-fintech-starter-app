package com.webgrip.kotlin.demo.payments

import com.webgrip.kotlin.demo.events.DomainEventPublisher
import com.webgrip.kotlin.demo.fintech.AccountId
import com.webgrip.kotlin.demo.fintech.CreatePaymentRequest
import com.webgrip.kotlin.demo.fintech.CurrencyCode
import com.webgrip.kotlin.demo.fintech.IdempotencyKey
import com.webgrip.kotlin.demo.fintech.LedgerEntry
import com.webgrip.kotlin.demo.fintech.MoneyAmount
import com.webgrip.kotlin.demo.ledger.LedgerRepository
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class PaymentServiceTest {
    private val paymentRepository = InMemoryPaymentRepository()
    private val ledgerRepository = RecordingLedgerRepository()
    private val eventPublisher = RecordingDomainEventPublisher()
    private val service =
        PaymentService(
            repository = paymentRepository,
            ledgerRepository = ledgerRepository,
            eventPublisher = eventPublisher,
            clock = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC),
        )

    @Test
    fun `creates ledger entries and publishes an event for new payments`() {
        val result = service.createPayment(validRequest(), IdempotencyKey("demo-key-12345678"))

        val created = assertIs<CreatePaymentResult.Created>(result)
        assertEquals(2, ledgerRepository.entries.size)
        assertEquals(created.payment.id, ledgerRepository.entries.first().paymentId)
        assertEquals(1, eventPublisher.events.size)
    }

    @Test
    fun `replays duplicate requests without appending ledger or events`() {
        service.createPayment(validRequest(), IdempotencyKey("demo-key-12345678"))

        val duplicate = service.createPayment(validRequest(), IdempotencyKey("demo-key-12345678"))

        assertIs<CreatePaymentResult.Duplicate>(duplicate)
        assertEquals(2, ledgerRepository.entries.size)
        assertEquals(1, eventPublisher.events.size)
    }

    private fun validRequest(): CreatePaymentRequest =
        CreatePaymentRequest(
            debtorAccountId = AccountId("11111111-1111-1111-1111-111111111111"),
            creditorAccountId = AccountId("22222222-2222-2222-2222-222222222222"),
            amount = MoneyAmount("10.00"),
            currency = CurrencyCode("EUR"),
        )
}

private class RecordingLedgerRepository : LedgerRepository {
    val entries = mutableListOf<LedgerEntry>()

    override fun appendAuthorization(entries: List<LedgerEntry>) {
        this.entries += entries
    }
}

private class RecordingDomainEventPublisher : DomainEventPublisher {
    val events = mutableListOf<Any>()

    override fun publish(event: Any) {
        events += event
    }
}
