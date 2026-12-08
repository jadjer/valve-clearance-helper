package by.jadjer.valveclearance.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import by.jadjer.valveclearance.data.local.dao.VehicleDAO
import by.jadjer.valveclearance.data.local.entity.MeasurementSessionEntity
import by.jadjer.valveclearance.data.local.entity.ValveMeasurementEntity
import by.jadjer.valveclearance.data.local.entity.VehicleEntity

@Database(
    entities = [
        VehicleEntity::class,
        MeasurementSessionEntity::class,
        ValveMeasurementEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDAO

    companion object {
        /**
         * Версия 2 добавила двухэтапное измерение: статус сессии и этап,
         * на котором остановился пользователь.
         *
         * Старые записи становятся завершёнными: они и создавались только после
         * полного ввода замеров.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE measurement_sessions " +
                        "ADD COLUMN status TEXT NOT NULL DEFAULT 'COMPLETED'",
                )
                db.execSQL(
                    "ALTER TABLE measurement_sessions " +
                        "ADD COLUMN stage TEXT NOT NULL DEFAULT 'SHIMS'",
                )
            }
        }
    }
}
