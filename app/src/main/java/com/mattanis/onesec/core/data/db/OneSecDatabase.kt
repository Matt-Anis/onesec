package com.mattanis.onesec.core.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [InterceptionEventEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class OneSecDatabase : RoomDatabase() {
    abstract fun interceptionEventDao(): InterceptionEventDao

    companion object {
        fun build(context: Context): OneSecDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                OneSecDatabase::class.java,
                "onesec_analytics.db",
            ).build()
    }
}
