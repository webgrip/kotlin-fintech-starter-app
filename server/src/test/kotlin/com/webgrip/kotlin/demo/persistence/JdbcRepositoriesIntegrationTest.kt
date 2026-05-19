package com.webgrip.kotlin.demo.persistence

import com.webgrip.kotlin.demo.fintech.AccountId
import com.webgrip.kotlin.demo.fintech.CurrencyCode
import com.webgrip.kotlin.demo.fintech.IdempotencyKey
import com.webgrip.kotlin.demo.fintech.LedgerDirection
import com.webgrip.kotlin.demo.fintech.LedgerEntry
import com.webgrip.kotlin.demo.fintech.LedgerEntryId
import com.webgrip.kotlin.demo.fintech.MoneyAmount
import com.webgrip.kotlin.demo.fintech.PaymentId
import com.webgrip.kotlin.demo.fintech.PaymentResponse
import com.webgrip.kotlin.demo.fintech.PaymentStatus
import com.webgrip.kotlin.demo.ledger.JdbcLedgerRepository
import com.webgrip.kotlin.demo.payments.JdbcPaymentRepository
import com.zaxxer.hikari.HikariDataSource
import java.sql.SQLException
import javax.sql.DataSource
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull

class JdbcPaymentRepositoryIntegrationTest {
    private lateinit var dataSource: HikariDataSource
    private lateinit var repository: JdbcPaymentRepository

    @BeforeTest
    fun setUp() {
        dataSource = PostgresIntegrationDatabase.createDataSource()
        repository = JdbcPaymentRepository(dataSource)
    }

    @AfterTest
    fun tearDown() {
        dataSource.close()
    }

    @Test
    fun `saves and reloads payment by id and idempotency key`() {
        val payment = samplePayment()
        val idempotencyKey = IdempotencyKey("idempotency-key-0001")

        repository.save(payment, idempotencyKey)

        val byId = repository.findById(payment.id)
        val byIdempotencyKey = repository.findByIdempotencyKey(idempotencyKey)

        assertNotNull(byId)
        assertNotNull(byIdempotencyKey)
        assertEquals(payment, byId)
        assertEquals(payment, byIdempotencyKey)
    }

    @Test
    fun `rejects duplicate idempotency keys`() {
        val idempotencyKey = IdempotencyKey("idempotency-key-0002")

        repository.save(
            payment = samplePayment(id = PaymentId("11111111-1111-1111-1111-111111111111")),
            idempotencyKey = idempotencyKey,
        )

        assertFailsWith<SQLException> {
            repository.save(
                payment = samplePayment(id = PaymentId("22222222-2222-2222-2222-222222222222")),
                idempotencyKey = idempotencyKey,
            )
        }
    }
}

class JdbcLedgerRepositoryIntegrationTest {
    private lateinit var dataSource: HikariDataSource
    private lateinit var paymentRepository: JdbcPaymentRepository
    private lateinit var ledgerRepository: JdbcLedgerRepository

    @BeforeTest
    fun setUp() {
        dataSource = PostgresIntegrationDatabase.createDataSource()
        paymentRepository = JdbcPaymentRepository(dataSource)
        ledgerRepository = JdbcLedgerRepository(dataSource)
    }

    @AfterTest
    fun tearDown() {
        dataSource.close()
    }

    @Test
    fun `appends authorization entries for a persisted payment`() {
        val paymentId = PaymentId("33333333-3333-3333-3333-333333333333")
        paymentRepository.save(
            payment = samplePayment(id = paymentId),
            idempotencyKey = IdempotencyKey("idempotency-key-0003"),
        )

        ledgerRepository.appendAuthorization(sampleLedgerEntries(paymentId))

        assertEquals(
            listOf(
                StoredLedgerRow(
                    paymentId = paymentId.value,
                    accountId = "44444444-4444-4444-4444-444444444444",
                    amount = "125.5000",
                    currency = "USD",
                    direction = "DEBIT",
                ),
                StoredLedgerRow(
                    paymentId = paymentId.value,
                    accountId = "55555555-5555-5555-5555-555555555555",
                    amount = "125.5000",
                    currency = "USD",
                    direction = "CREDIT",
                ),
            ),
            dataSource.readLedgerRows(),
        )
    }

    @Test
    fun `rejects ledger entries for payments that do not exist`() {
        assertFailsWith<SQLException> {
            ledgerRepository.appendAuthorization(
                sampleLedgerEntries(
                    PaymentId("66666666-6666-6666-6666-666666666666"),
                ),
            )
        }
    }
}

private data class StoredLedgerRow(
    val paymentId: String,
    val accountId: String,
    val amount: String,
    val currency: String,
    val direction: String,
)

private fun samplePayment(id: PaymentId = PaymentId("77777777-7777-7777-7777-777777777777")): PaymentResponse =
    PaymentResponse(
        id = id,
        debtorAccountId = AccountId("44444444-4444-4444-4444-444444444444"),
        creditorAccountId = AccountId("55555555-5555-5555-5555-555555555555"),
        amount = MoneyAmount("125.50"),
        currency = CurrencyCode("USD"),
        status = PaymentStatus.AUTHORIZED,
        createdAt = "2026-01-01T00:00:00Z",
        updatedAt = "2026-01-01T00:00:00Z",
    )

private fun sampleLedgerEntries(paymentId: PaymentId): List<LedgerEntry> =
    listOf(
        LedgerEntry(
            id = LedgerEntryId("88888888-8888-8888-8888-888888888888"),
            paymentId = paymentId,
            accountId = AccountId("44444444-4444-4444-4444-444444444444"),
            amount = MoneyAmount("125.50"),
            currency = CurrencyCode("USD"),
            direction = LedgerDirection.DEBIT,
            createdAt = "2026-01-01T00:00:00Z",
        ),
        LedgerEntry(
            id = LedgerEntryId("99999999-9999-9999-9999-999999999999"),
            paymentId = paymentId,
            accountId = AccountId("55555555-5555-5555-5555-555555555555"),
            amount = MoneyAmount("125.50"),
            currency = CurrencyCode("USD"),
            direction = LedgerDirection.CREDIT,
            createdAt = "2026-01-01T00:00:00Z",
        ),
    )

private fun DataSource.readLedgerRows(): List<StoredLedgerRow> =
    connection.use { connection ->
        connection.prepareStatement(
            """
            select payment_id, account_id, amount, currency, direction
            from ledger_entries
            order by id asc
            """.trimIndent(),
        ).use { statement ->
            statement.executeQuery().use { resultSet ->
                buildList {
                    while (resultSet.next()) {
                        add(
                            StoredLedgerRow(
                                paymentId = resultSet.getObject("payment_id").toString(),
                                accountId = resultSet.getObject("account_id").toString(),
                                amount = resultSet.getBigDecimal("amount").toPlainString(),
                                currency = resultSet.getString("currency"),
                                direction = resultSet.getString("direction"),
                            ),
                        )
                    }
                }
            }
        }
    }
