package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        ProjectEntity::class,
        ProjectFileEntity::class,
        ProjectSnapshotEntity::class,
        BuildJobEntity::class,
        NotificationEntity::class,
        SupportTicketEntity::class,
        SecurityAuditLogEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class AppForgeDatabase : RoomDatabase() {
    abstract fun appForgeDao(): AppForgeDao

    companion object {
        @Volatile
        private var INSTANCE: AppForgeDatabase? = null

        fun getInstance(context: Context): AppForgeDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppForgeDatabase::class.java,
                    "appforge_ai.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
