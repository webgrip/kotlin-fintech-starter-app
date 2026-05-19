package com.webgrip.kotlin.demo.payments

import com.webgrip.kotlin.demo.fintech.AccountId
import com.webgrip.kotlin.demo.fintech.CurrencyCode
import com.webgrip.kotlin.demo.fintech.IdempotencyKey
import com.webgrip.kotlin.demo.fintech.MoneyAmount
import com.webgrip.kotlin.demo.fintech.PaymentId
import com.webgrip.kotlin.demo.fintech.PaymentResponse
import com.webgrip.kotlin.demo.fintech.PaymentStatus
import java.sql.Timestamp
import javax.sql.DataSource

class JdbcPaymentRepository(
    private val dataSource: DataSource,
) : PaymentRepository {
    override fun findById(id: PaymentId): PaymentResponse? =
        queryOne(
            sql =
                """
                select id, debtor_account_id, creditor_account_id, amount, currency, status, created_at, updated_at
                from payments
                where id = ?
                """.trimIndent(),
        ) { statement ->
            statement.setObject(1, java.util.UUID.fromString(id.value))
        }

    override fun findByIdempotencyKey(idempotencyKey: IdempotencyKey): PaymentResponse? =
        queryOne(
            sql =
                """
                select id, debtor_account_id, creditor_account_id, amount, currency, status, created_at, updated_at
                from payments
                where idempotency_key = ?
                """.trimIndent(),
        ) { statement ->
            statement.setString(1, idempotencyKey.value)
        }

    override fun save(
        payment: PaymentResponse,
        idempotencyKey: IdempotencyKey,
    ): PaymentResponse {
        dataSource.connection.use { connection ->
            connection.prepareStatement(
                """
                insert into payments (
                    id, debtor_account_id, creditor_account_id, amount, currency, status, idempotency_key, created_at, updated_at
                ) values (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """.trimIndent(),
            ).use { statement ->
                var parameterIndex = 1
                statement.setObject(parameterIndex++, java.util.UUID.fromString(payment.id.value))
                statement.setObject(parameterIndex++, java.util.UUID.fromString(payment.debtorAccountId.value))
                statement.setObject(parameterIndex++, java.util.UUID.fromString(payment.creditorAccountId.value))
                statement.setBigDecimal(parameterIndex++, java.math.BigDecimal(payment.amount.value))
                statement.setString(parameterIndex++, payment.currency.value)
                statement.setString(parameterIndex++, payment.status.name)
                statement.setString(parameterIndex++, idempotencyKey.value)
                statement.setTimestamp(parameterIndex++, Timestamp.from(java.time.Instant.parse(payment.createdAt)))
                statement.setTimestamp(parameterIndex, Timestamp.from(java.time.Instant.parse(payment.updatedAt)))
                statement.executeUpdate()
            }
        }

        return payment
    }

    @Suppress("NestedBlockDepth")
    private fun queryOne(
        sql: String,
        bindParameters: (java.sql.PreparedStatement) -> Unit,
    ): PaymentResponse? =
        dataSource.connection.use { connection ->
            connection.prepareStatement(sql).use { statement ->
                bindParameters(statement)
                statement.executeQuery().use { resultSet ->
                    if (resultSet.next()) {
                        resultSet.toPaymentResponse()
                    } else {
                        null
                    }
                }
            }
        }
}

private fun java.sql.ResultSet.toPaymentResponse(): PaymentResponse =
    PaymentResponse(
        id = PaymentId(getObject("id").toString()),
        debtorAccountId = AccountId(getObject("debtor_account_id").toString()),
        creditorAccountId = AccountId(getObject("creditor_account_id").toString()),
        amount = MoneyAmount(getBigDecimal("amount").toMoneyAmountString()),
        currency = CurrencyCode(getString("currency")),
        status = PaymentStatus.valueOf(getString("status")),
        createdAt = getTimestamp("created_at").toInstant().toString(),
        updatedAt = getTimestamp("updated_at").toInstant().toString(),
    )

private fun java.math.BigDecimal.toMoneyAmountString(): String {
    val normalized = stripTrailingZeros().toPlainString()
    val fractionalDigits = normalized.substringAfter('.', missingDelimiterValue = "")

    return when {
        fractionalDigits.isEmpty() -> "$normalized.00"
        fractionalDigits.length == 1 -> "${normalized}0"
        else -> normalized
    }
}
