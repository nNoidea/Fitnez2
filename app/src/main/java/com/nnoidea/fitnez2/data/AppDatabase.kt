package com.nnoidea.fitnez2.data

import androidx.room.Database
import androidx.room.RoomDatabase
import com.nnoidea.fitnez2.data.dao.ExerciseDao
import com.nnoidea.fitnez2.data.dao.RecordDao
import com.nnoidea.fitnez2.data.entities.Exercise
import com.nnoidea.fitnez2.data.entities.Record
import com.nnoidea.fitnez2.data.entities.Workout
import com.nnoidea.fitnez2.data.entities.WorkoutRecord
import com.nnoidea.fitnez2.data.dao.WorkoutDao

@Database(
    entities = [Exercise::class, Record::class, Workout::class, WorkoutRecord::class],
    version = 4,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun recordDao(): RecordDao
    abstract fun workoutDao(): WorkoutDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(
            context: android.content.Context,
            scope: kotlinx.coroutines.CoroutineScope,
            onSeeded: (suspend () -> Unit)? = null
        ): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: run {
                    val seeder = DatabaseSeeder(
                        applicationScope = scope,
                        databaseProvider = { INSTANCE ?: getDatabase(context, scope, onSeeded) },
                        onSeeded = onSeeded
                    )
                    val instance = androidx.room.Room.databaseBuilder(
                        context.applicationContext,
                        AppDatabase::class.java,
                        "fitnez2_database"
                    )
                        .addCallback(seeder)
                        .build()
                    INSTANCE = instance
                    instance
                }
            }
        }
    }
}
