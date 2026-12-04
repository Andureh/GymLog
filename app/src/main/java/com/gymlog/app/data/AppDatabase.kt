package com.gymlog.app.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.gymlog.app.i18n.Catalog

@Database(
    entities = [
        Exercise::class, Workout::class, WorkoutExercise::class, WorkoutSet::class,
        Routine::class, RoutineExercise::class, BodyWeight::class, Measurement::class, MeasurementType::class,
    ],
    version = 5,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun routineDao(): RoutineDao
    abstract fun bodyWeightDao(): BodyWeightDao
    abstract fun backupDao(): BackupDao
    abstract fun measurementDao(): MeasurementDao

    companion object {
        /** v1 guardava nomes, músculos e equipamento em português; v2 usa chaves traduzíveis. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE exercises ADD COLUMN nameKey TEXT")
                Catalog.legacyExerciseKeys.forEach { (pt, key) ->
                    db.execSQL("UPDATE exercises SET nameKey = ? WHERE name = ? AND isCustom = 0", arrayOf(key, pt))
                }
                Catalog.legacyMuscleKeys.forEach { (pt, key) ->
                    db.execSQL("UPDATE exercises SET muscle = ? WHERE muscle = ?", arrayOf(key, pt))
                }
                Catalog.legacyEquipmentKeys.forEach { (pt, key) ->
                    db.execSQL("UPDATE exercises SET equipment = ? WHERE equipment = ?", arrayOf(key, pt))
                }
            }
        }

        /** v3: ligação de cada treino à rotina de onde foi iniciado. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workouts ADD COLUMN routineId INTEGER REFERENCES routines(id) ON UPDATE NO ACTION ON DELETE SET NULL")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_workouts_routineId ON workouts (routineId)")
            }
        }

        /** v4: hora em que cada série foi concluída (para detetar treinos que ficaram abertos). */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE sets ADD COLUMN completedAt INTEGER")
            }
        }

        /** v5: medições do corpo (cintura, braço…) e medidas personalizadas. */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `measurements` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `date` INTEGER NOT NULL, `type` TEXT NOT NULL, `value` REAL NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_measurements_type_date` ON `measurements` (`type`, `date`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `measurement_types` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `percent` INTEGER NOT NULL)")
            }
        }
    }
}
