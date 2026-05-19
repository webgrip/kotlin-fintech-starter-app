package com.webgrip.kotlin.demo.ledger

import com.webgrip.kotlin.demo.fintech.LedgerEntry

class InMemoryLedgerRepository : LedgerRepository {
    private val entries = mutableListOf<LedgerEntry>()

    override fun appendAuthorization(entries: List<LedgerEntry>) {
        this.entries += entries
    }

    fun allEntries(): List<LedgerEntry> = entries.toList()
}
