package com.example.database

import com.example.game.ElementRegistry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ElementRepository(private val dao: DiscoveredElementDao) {

    private val startingSymbols = ElementRegistry.startingElements.map { it.symbol }.toSet()

    val discoveredSymbols: Flow<Set<String>> = dao.getAllDiscovered().map { list ->
        startingSymbols + list.map { it.symbol }.toSet()
    }

    suspend fun discover(symbol: String) {
        // Only insert if it's not a starting element (since starting elements are always unlocked)
        if (!startingSymbols.contains(symbol)) {
            dao.insert(DiscoveredElement(symbol = symbol))
        }
    }

    suspend fun resetDiscoveries() {
        dao.clearAll()
    }
}
