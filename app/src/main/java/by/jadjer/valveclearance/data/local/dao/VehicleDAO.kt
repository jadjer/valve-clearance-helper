package by.jadjer.valveclearance.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import by.jadjer.valveclearance.data.local.entity.MeasurementSessionEntity
import by.jadjer.valveclearance.data.local.entity.ValveMeasurementEntity
import by.jadjer.valveclearance.data.local.entity.VehicleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDAO {
    @Query("SELECT * FROM vehicles ORDER BY lastCheckTimestamp DESC")
    fun getAllVehicles(): Flow<List<VehicleEntity>>

    @Query("SELECT * FROM vehicles WHERE id = :id")
    suspend fun getVehicleById(id: Long): VehicleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVehicle(vehicle: VehicleEntity): Long

    @Delete
    suspend fun deleteVehicle(vehicle: VehicleEntity)

    @Update
    suspend fun updateVehicle(vehicle: VehicleEntity)

    @Insert
    suspend fun insertSession(session: MeasurementSessionEntity): Long

    @Insert
    suspend fun insertMeasurements(measurements: List<ValveMeasurementEntity>)

    @Query("SELECT * FROM measurement_sessions WHERE vehicleId = :vehicleId ORDER BY timestamp DESC")
    fun getSessionsForVehicle(vehicleId: Long): Flow<List<MeasurementSessionEntity>>

    /** Разовый снимок истории: нужен для пересчёта вердиктов, а не для показа. */
    @Query("SELECT * FROM measurement_sessions WHERE vehicleId = :vehicleId")
    suspend fun getSessionsForVehicleOnce(vehicleId: Long): List<MeasurementSessionEntity>

    /** Все замеры транспорта разом: пересчёт вердиктов не должен идти запросом на запись. */
    @Query(
        "SELECT m.* FROM valve_measurements m " +
            "INNER JOIN measurement_sessions s ON s.id = m.sessionId " +
            "WHERE s.vehicleId = :vehicleId",
    )
    suspend fun getMeasurementsForVehicle(vehicleId: Long): List<ValveMeasurementEntity>

    @Query("SELECT * FROM measurement_sessions WHERE id = :id")
    suspend fun getSession(id: Long): MeasurementSessionEntity?

    @Query("SELECT * FROM valve_measurements WHERE sessionId = :sessionId")
    suspend fun getMeasurementsForSession(sessionId: Long): List<ValveMeasurementEntity>

    @Query("DELETE FROM valve_measurements WHERE sessionId = :sessionId")
    suspend fun deleteMeasurementsForSession(sessionId: Long)

    @Query("DELETE FROM measurement_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: Long)

    @Query(
        "UPDATE measurement_sessions " +
            "SET status = :status, stage = :stage, timestamp = :timestamp " +
            "WHERE id = :sessionId",
    )
    suspend fun updateSessionState(sessionId: Long, status: String, stage: String, timestamp: Long)

    @Update
    suspend fun updateSession(session: MeasurementSessionEntity)

    /**
     * Сохраняет транспорт вместе с пересчитанными вердиктами его истории.
     *
     * Одной транзакцией: иначе после падения посередине допуски были бы уже новыми,
     * а оценки старых замеров — ещё по прежнему диапазону.
     */
    @Transaction
    suspend fun updateVehicleWithSessions(
        vehicle: VehicleEntity,
        sessions: List<MeasurementSessionEntity>,
    ) {
        updateVehicle(vehicle)
        sessions.forEach { updateSession(it) }
    }

    /**
     * Сохраняет сессию, её замеры и метку последней проверки одной транзакцией.
     *
     * Без транзакции падение между вставками оставляло бы сессию без замеров
     * или устаревший `lastCheckTimestamp` у транспорта.
     *
     * @return идентификатор созданной сессии.
     */
    @Transaction
    suspend fun insertSessionWithMeasurements(
        session: MeasurementSessionEntity,
        measurements: List<ValveMeasurementEntity>,
        vehicle: VehicleEntity,
    ): Long {
        val sessionId = insertSession(session)
        insertMeasurements(measurements.map { it.copy(sessionId = sessionId) })
        updateVehicle(vehicle)
        return sessionId
    }

    /** Создаёт черновик измерения на первом этапе. */
    @Transaction
    suspend fun insertDraft(
        session: MeasurementSessionEntity,
        measurements: List<ValveMeasurementEntity>,
    ): Long {
        val sessionId = insertSession(session)
        insertMeasurements(measurements.map { it.copy(sessionId = sessionId) })
        return sessionId
    }

    /**
     * Перезаписывает замеры существующей записи, её вердикт, этап и время сохранения.
     *
     * Так правится уже сохранённое измерение: идентификатор остаётся прежним,
     * поэтому копия в истории не появляется.
     */
    @Transaction
    suspend fun replaceSessionReadings(
        sessionId: Long,
        status: String,
        stage: String,
        timestamp: Long,
        measurements: List<ValveMeasurementEntity>,
    ) {
        deleteMeasurementsForSession(sessionId)
        insertMeasurements(measurements.map { it.copy(sessionId = sessionId) })
        updateSessionState(sessionId, status, stage, timestamp)
    }

    /**
     * Закрывает черновик: пишет итоговые замеры, вердикт и обновляет дату проверки транспорта.
     *
     * @param status [by.jadjer.valveclearance.domain.repository.SessionStatus]: измерение
     * отрегулировано или регулировка не требуется.
     */
    @Transaction
    suspend fun closeDraft(
        sessionId: Long,
        status: String,
        stage: String,
        measurements: List<ValveMeasurementEntity>,
        vehicle: VehicleEntity,
        timestamp: Long,
    ) {
        deleteMeasurementsForSession(sessionId)
        insertMeasurements(measurements.map { it.copy(sessionId = sessionId) })
        updateSessionState(sessionId, status, stage, timestamp)
        updateVehicle(vehicle)
    }
}
