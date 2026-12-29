package ru.vik.spindel.core.database.impl

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import ru.vik.spindel.core.database.impl.model.DeviceDto

@Dao
internal interface DeviceDao {
    @Insert
    suspend fun insert(device: DeviceDto)

    @Upsert
    suspend fun upsertAll(list: List<DeviceDto>)

    @Update
    suspend fun update(device: DeviceDto)

    @Query("""
        SELECT * FROM devices
        ORDER BY id
    """)
    fun observeAll(): Flow<List<DeviceDto>>

    @Query("SELECT * FROM devices WHERE id = :deviceId")
    suspend fun findById(deviceId: Long): DeviceDto?

    @Query("DELETE FROM devices WHERE id = :deviceId")
    suspend fun deleteById(deviceId: Long)
}
