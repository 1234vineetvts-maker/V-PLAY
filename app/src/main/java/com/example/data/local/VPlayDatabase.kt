package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [VideoItemEntity::class], version = 1, exportSchema = false)
abstract class VPlayDatabase : RoomDatabase() {
    abstract fun videoDao(): VideoDao

    companion object {
        @Volatile
        private var INSTANCE: VPlayDatabase? = null

        fun getInstance(context: Context): VPlayDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VPlayDatabase::class.java,
                    "vplay_database"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
