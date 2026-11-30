package com.mattanis.onesec.core.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        InterceptionEventEntity::class,
        LimitGroupEntity::class,
        AppUsageSessionEntity::class,
        BlockEventEntity::class,
        PhoneUnlockEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class OneSecDatabase : RoomDatabase() {
    abstract fun interceptionEventDao(): InterceptionEventDao
    abstract fun limitGroupDao(): LimitGroupDao
    abstract fun appUsageSessionDao(): AppUsageSessionDao
    abstract fun blockEventDao(): BlockEventDao
    abstract fun phoneUnlockDao(): PhoneUnlockDao

    companion object {
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `limit_groups` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `packages_csv` TEXT NOT NULL,
                        `limit_minutes` INTEGER NOT NULL,
                        `scope` TEXT NOT NULL,
                        `period` TEXT NOT NULL,
                        `enabled` INTEGER NOT NULL,
                        `created_at_ms` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `app_usage_sessions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `package_name` TEXT NOT NULL,
                        `start_ms` INTEGER NOT NULL,
                        `end_ms` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_app_usage_sessions_package_name_end_ms` " +
                        "ON `app_usage_sessions` (`package_name`, `end_ms`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_app_usage_sessions_end_ms` " +
                        "ON `app_usage_sessions` (`end_ms`)",
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `block_events` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `group_id` INTEGER NOT NULL,
                        `group_name` TEXT NOT NULL,
                        `package_name` TEXT NOT NULL,
                        `timestamp_ms` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_block_events_timestamp_ms` " +
                        "ON `block_events` (`timestamp_ms`)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_block_events_group_id_timestamp_ms` " +
                        "ON `block_events` (`group_id`, `timestamp_ms`)",
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `phone_unlocks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `timestamp_ms` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_phone_unlocks_timestamp_ms` " +
                        "ON `phone_unlocks` (`timestamp_ms`)",
                )
            }
        }

        fun build(context: Context): OneSecDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                OneSecDatabase::class.java,
                "onesec_analytics.db",
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
    }
}
