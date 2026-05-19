package com.webgrip.kotlin.demo.events

interface DomainEventPublisher {
    fun publish(event: Any)
}
