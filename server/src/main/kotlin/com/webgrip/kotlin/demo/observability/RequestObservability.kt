package com.webgrip.kotlin.demo.observability

import io.ktor.server.application.ApplicationCall
import io.ktor.server.application.createApplicationPlugin
import io.ktor.server.request.httpMethod
import io.ktor.server.request.path
import io.ktor.util.AttributeKey
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

private val CorrelationIdAttributeKey = AttributeKey<String>("correlation-id")

object RequestMetricsRegistry {
    private val totalRequests = AtomicLong(0)
    private val requestsByPath = ConcurrentHashMap<String, AtomicLong>()

    fun record(path: String) {
        totalRequests.incrementAndGet()
        requestsByPath.computeIfAbsent(path) { AtomicLong(0) }.incrementAndGet()
    }

    fun prometheusText(): String =
        buildString {
            appendLine("# HELP app_requests_total Total number of HTTP requests handled")
            appendLine("# TYPE app_requests_total counter")
            appendLine("app_requests_total ${totalRequests.get()}")

            appendLine("# HELP app_requests_by_path_total Total number of HTTP requests handled per path")
            appendLine("# TYPE app_requests_by_path_total counter")
            requestsByPath.toSortedMap().forEach { (path, counter) ->
                appendLine("app_requests_by_path_total{path=\"$path\"} ${counter.get()}")
            }
        }
}

val RequestObservabilityPlugin =
    createApplicationPlugin(name = "RequestObservabilityPlugin") {
        onCall { call ->
            val correlationId =
                call.request.headers["X-Correlation-Id"]?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
            call.attributes.put(CorrelationIdAttributeKey, correlationId)
        }

        onCallRespond { call, _ ->
            val correlationId = call.attributes[CorrelationIdAttributeKey]
            call.response.headers.append("X-Correlation-Id", correlationId)

            val path = call.request.path()
            RequestMetricsRegistry.record(path)
            call.application.environment.log.info(
                "Handled request correlationId={} method={} path={} status={}",
                correlationId,
                call.request.httpMethod.value,
                path,
                call.response.status()?.value,
            )
        }
    }

fun ApplicationCall.correlationId(): String = attributes[CorrelationIdAttributeKey]
