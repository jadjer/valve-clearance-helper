package by.jadjer.valveclearance.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import by.jadjer.valveclearance.domain.repository.MeasurementStage
import by.jadjer.valveclearance.domain.repository.SessionStatus

@Entity(
    tableName = "measurement_sessions",
    foreignKeys = [
        ForeignKey(
            entity = VehicleEntity::class,
            parentColumns = ["id"],
            childColumns = ["vehicleId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("vehicleId")]
)
data class MeasurementSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vehicleId: Long,
    val timestamp: Long,
    /**
     * Резерв под комментарий к сессии. Колонка сохранена, чтобы не ломать схему БД
     * у уже установленных приложений: UI пока заметки не вводит.
     */
    val notes: String = "",

    /** [SessionStatus]: добавлено миграцией 1 → 2. */
    @ColumnInfo(defaultValue = "COMPLETED")
    val status: String = SessionStatus.COMPLETED.name,

    /** [MeasurementStage]: добавлено миграцией 1 → 2. */
    @ColumnInfo(defaultValue = "SHIMS")
    val stage: String = MeasurementStage.SHIMS.name,
)
