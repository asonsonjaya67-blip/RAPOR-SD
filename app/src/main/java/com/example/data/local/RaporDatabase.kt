package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        SchoolEntity::class,
        ClassConfigEntity::class,
        StudentEntity::class,
        SubjectEntity::class,
        LearningObjectiveEntity::class,
        StudentGradeEntity::class,
        ExtracurricularEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class RaporDatabase : RoomDatabase() {
    abstract fun raporDao(): RaporDao

    companion object {
        @Volatile
        private var INSTANCE: RaporDatabase? = null

        fun getInstance(context: Context): RaporDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    RaporDatabase::class.java,
                    "rapor_digital_sd_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
