package com.example.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DiscoveredElementDao {
    @Query("SELECT * FROM discovered_elements")
    fun getAllDiscovered(): Flow<List<DiscoveredElement>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(element: DiscoveredElement)

    @Query("DELETE FROM discovered_elements")
    suspend fun clearAll()
}
