package com.feng.randomreminder.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.migration.Migration
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.feng.randomreminder.data.local.dao.NotificationLogDao
import com.feng.randomreminder.data.local.dao.ReminderDao
import com.feng.randomreminder.data.local.dao.ReminderPlanDao
import com.feng.randomreminder.data.local.entity.NotificationLogEntity
import com.feng.randomreminder.data.local.entity.ReminderEntity
import com.feng.randomreminder.data.local.entity.ReminderPlanEntity

@Database(
    entities = [ReminderEntity::class, ReminderPlanEntity::class, NotificationLogEntity::class],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun reminderDao(): ReminderDao
    abstract fun reminderPlanDao(): ReminderPlanDao
    abstract fun notificationLogDao(): NotificationLogDao

    companion object {
        private const val DATABASE_NAME = "random_reminder.db"

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `reminder_plans` (
                        `id` TEXT NOT NULL,
                        `reminderId` TEXT NOT NULL,
                        `planDate` TEXT NOT NULL,
                        `triggerAtMillis` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reminder_plans_reminderId_planDate` ON `reminder_plans` (`reminderId`, `planDate`)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `notification_logs` (
                        `id` TEXT NOT NULL,
                        `reminderId` TEXT NOT NULL,
                        `planId` TEXT,
                        `titleSnapshot` TEXT NOT NULL,
                        `contentSnapshot` TEXT,
                        `reminderTypeSnapshot` TEXT NOT NULL,
                        `repeatRuleSnapshot` TEXT NOT NULL,
                        `scheduledAtMillis` INTEGER,
                        `triggeredAtMillis` INTEGER NOT NULL,
                        `action` TEXT NOT NULL,
                        `actionAtMillis` INTEGER,
                        `snoozeUntilMillis` INTEGER,
                        `createdAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notification_logs_reminderId_planId` ON `notification_logs` (`reminderId`, `planId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notification_logs_triggeredAtMillis` ON `notification_logs` (`triggeredAtMillis`)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `reminders` ADD COLUMN `alertMode` TEXT NOT NULL DEFAULT 'NORMAL'")
            }
        }

        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { instance = it }
            }
    }
}
