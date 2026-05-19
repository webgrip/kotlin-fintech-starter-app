package com.webgrip.kotlin.demo.ledger

import com.webgrip.kotlin.demo.fintech.LedgerEntry
import java.sql.Timestamp
import javax.sql.DataSource

class JdbcLedgerRepository(
    private val dataSource: DataSource,
) : LedgerRepository {
    override fun appendAuthorization(entries: List<LedgerEntry>) {
        dataSource.connection.use { connection ->
            connection.prepareStatement(
                """
                insert into ledger_entries (
                    id, payment_id, account_id, amount, currency, direction, created_at
                ) values (?, ?, ?, ?, ?, ?, ?)
                """.trimIndent(),
            ).use { statement ->
                entries.forEach { entry ->
                    var parameterIndex = 1
                    statement.setObject(parameterIndex++, java.util.UUID.fromString(entry.id.value))
                    statement.setObject(parameterIndex++, java.util.UUID.fromString(entry.paymentId.value))
                    statement.setObject(parameterIndex++, java.util.UUID.fromString(entry.accountId.value))
                    statement.setBigDecimal(parameterIndex++, java.math.BigDecimal(entry.amount.value))
                    statement.setString(parameterIndex++, entry.currency.value)
                    statement.setString(parameterIndex++, entry.direction.name)
                    statement.setTimestamp(parameterIndex, Timestamp.from(java.time.Instant.parse(entry.createdAt)))
                    statement.addBatch()
                }
                statement.executeBatch()
            }
        }
    }
}
