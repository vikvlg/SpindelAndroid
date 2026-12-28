package ru.vik.spindel.core.database.impl

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow
import ru.vik.spindel.core.database.impl.model.BrewMetricCountTuple
import ru.vik.spindel.core.database.impl.model.BrewMetricStats
import ru.vik.spindel.core.database.impl.model.MetricDto

@Dao
internal interface MetricDao {
    @Insert
    suspend fun insert(metric: MetricDto)

    @Upsert
    suspend fun upsertAll(list: List<MetricDto>)

    @Query("DELETE FROM metrics WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("UPDATE metrics SET brew_id = :brewId WHERE id IN (:ids)")
    suspend fun updateBrewId(ids: List<Long>, brewId: Long?)

    @Query("""
        SELECT * FROM metrics
        WHERE brew_id IS :brewId
        ORDER BY id
        """)
    fun observe(brewId: Long?): Flow<List<MetricDto>>

    @Query("""
        SELECT brew_id, COUNT(id) AS count 
        FROM metrics 
        GROUP BY brew_id
    """)
    fun observeMetricCounts(): Flow<List<BrewMetricCountTuple>>

    @Query("""
        SELECT
            brew_id,
            MIN(gravity) as min_gravity, MAX(gravity) as max_gravity,
            MIN(temperature) as min_temperature, MAX(temperature) as max_temperature,
            MIN(date) as min_date, MAX(date) as max_date
        FROM metrics
        WHERE brew_id = :brewId
        GROUP BY brew_id
    """)
    suspend fun getBrewMetricStats(brewId: Long): BrewMetricStats?
}
