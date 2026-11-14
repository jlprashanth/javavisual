package com.javavisual.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LessonProgressEntity::class,
        ItemProgressEntity::class,
        AttemptEntity::class,
        DraftEntity::class,
        WarmupResultEntity::class,
        LabSnippetEntity::class,
        SettingEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun lessonProgressDao(): LessonProgressDao

    abstract fun itemProgressDao(): ItemProgressDao

    abstract fun attemptDao(): AttemptDao

    abstract fun draftDao(): DraftDao

    abstract fun warmupDao(): WarmupDao

    abstract fun labSnippetDao(): LabSnippetDao

    abstract fun settingDao(): SettingDao

    companion object {
        const val NAME = "javavisual.db"

        fun open(context: Context): AppDatabase = Room.databaseBuilder(context, AppDatabase::class.java, NAME).build()
    }
}
