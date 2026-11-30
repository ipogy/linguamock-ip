package com.linguamock.jp.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/** Local Room database for LinguaMock IP sessions and study history. */
@Database(
    entities = [ExamSessionEntity::class],
    version = 1,
    exportSchema = false
)
abstract class LinguaMockDatabase : RoomDatabase() {
    abstract fun examSessionDao(): ExamSessionDao

    companion object {
        fun build(context: Context): LinguaMockDatabase = Room.databaseBuilder(
            context.applicationContext,
            LinguaMockDatabase::class.java,
            "linguamock_ip.db"
        ).build()
    }
}
