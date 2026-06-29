package com.example.todolockscreen.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduleDao {
    @Query(
        "SELECT * FROM schedule_items WHERE day_type = :dayType " +
            "ORDER BY start_minutes ASC, end_minutes ASC"
    )
    fun observeByDayType(dayType: String): Flow<List<ScheduleEntity>>

    @Query(
        "SELECT * FROM schedule_items WHERE day_type = :dayType " +
            "ORDER BY start_minutes ASC, end_minutes ASC"
    )
    suspend fun getByDayType(dayType: String): List<ScheduleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ScheduleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ScheduleEntity>)

    @Update
    suspend fun update(item: ScheduleEntity)

    @Delete
    suspend fun delete(item: ScheduleEntity)

    @Query("DELETE FROM schedule_items WHERE day_type = :dayType")
    suspend fun deleteByDayType(dayType: String)

    @Transaction
    suspend fun replaceDayType(dayType: String, items: List<ScheduleEntity>) {
        deleteByDayType(dayType)
        insertAll(items)
    }
}
