package com.webgrip.kotlin.demo.events

import org.slf4j.LoggerFactory

class LoggingDomainEventPublisher : DomainEventPublisher {
    private val logger = LoggerFactory.getLogger(LoggingDomainEventPublisher::class.java)

    override fun publish(event: Any) {
        logger.info("Published domain event: {}", event)
    }
}
