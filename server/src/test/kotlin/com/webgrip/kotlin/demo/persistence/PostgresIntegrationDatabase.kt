package com.webgrip.kotlin.demo.persistence

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.flywaydb.core.Flyway
import org.testcontainers.containers.PostgreSQLContainer
import java.util.UUID

internal object PostgresIntegrationDatabase {
    private val container =
        PostgreSQLContainer("postgres:16-alpine").apply {
            withDatabaseName("fintech_test")
            withUsername("fintech")
            withPassword("fintech")
            start()
        }

    init {
        Runtime.getRuntime().addShutdownHook(
            Thread {
                if (container.isRunning) {
                    container.stop()
                }
            },
        )
    }

    fun createDataSource(): HikariDataSource =
        HikariDataSource(
            HikariConfig().apply {
                jdbcUrl = container.jdbcUrl
                username = container.username
                password = container.password
                driverClassName = container.driverClassName
                maximumPoolSize = 2
                poolName = "jdbc-it-${UUID.randomUUID()}"
            },
        ).also { dataSource ->
            Flyway
                .configure()
                .cleanDisabled(false)
                .dataSource(dataSource)
                .load()
                .run {
                    clean()
                    migrate()
                }
        }
}
