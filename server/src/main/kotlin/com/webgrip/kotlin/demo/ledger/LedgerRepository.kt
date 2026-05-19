package com.webgrip.kotlin.demo.ledger

import com.webgrip.kotlin.demo.fintech.LedgerEntry

interface LedgerRepository {
    fun appendAuthorization(entries: List<LedgerEntry>)
}
