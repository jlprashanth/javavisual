package com.javavisual.app.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [SettingEntity::class], version = 1, exportSchema = true)
abstract class AppDatabase : RoomDatabase()
