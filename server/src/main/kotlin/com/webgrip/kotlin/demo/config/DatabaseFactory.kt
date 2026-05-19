package com.webgrip.kotlin.demo.config

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.flywaydb.core.Flyway

object DatabaseFactory {
    fun createDataSource(): HikariDataSource {
        val config =
            HikariConfig().apply {
                jdbcUrl = env("DATABASE_URL", "jdbc:postgresql://localhost:5432/fintech")
                username = env("DATABASE_USERNAME", "fintech")
                password = env("DATABASE_PASSWORD", "fintech")
                maximumPoolSize = env("DATABASE_POOL_SIZE", "10").toInt()
                driverClassName = "org.postgresql.Driver"
            }

        return HikariDataSource(config).also { dataSource ->
            Flyway
                .configure()
                .dataSource(dataSource)
                .load()
                .migrate()
        }
    }

    private fun env(
        name: String,
        fallback: String,
    ): String = System.getenv(name)?.ifBlank { fallback } ?: fallback
}
