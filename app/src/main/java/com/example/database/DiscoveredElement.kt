package com.example.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "discovered_elements")
data class DiscoveredElement(
    @PrimaryKey val symbol: String,
    val discoveredAt: Long = System.currentTimeMillis()
)
