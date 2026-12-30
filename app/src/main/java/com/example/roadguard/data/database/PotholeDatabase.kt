// app/src/main/java/com/roadguard/data/database/PotholeDatabase.kt
package com.roadguard.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [PotholeEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class PotholeDatabase : RoomDatabase() {

    abstract fun potholeDao(): PotholeDao

    companion object {
        @Volatile
        private var INSTANCE: PotholeDatabase? = null

        fun getDatabase(context: Context): PotholeDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    PotholeDatabase::class.java,
                    "pothole_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

class Converters {
    @androidx.room.TypeConverter
    fun fromTimestamp(value: Long?): Long? = value

    @androidx.room.TypeConverter
    fun dateToTimestamp(date: Long?): Long? = date
}