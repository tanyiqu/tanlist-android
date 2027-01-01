package com.tanyiqu.tanlist.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserEntity::class,
        ListEntity::class,
        TagEntity::class,
        TaskEntity::class,
        ViewCacheEntity::class,
        KeyValueEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun listDao(): ListDao
    abstract fun tagDao(): TagDao
    abstract fun taskDao(): TaskDao
    abstract fun viewCacheDao(): ViewCacheDao
    abstract fun kvDao(): KvDao
}
