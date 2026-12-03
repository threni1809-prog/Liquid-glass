package com.example.glasslauncher.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [HomeItemEntity::class], version = 1, exportSchema = false)
abstract class GlassLauncherDatabase : RoomDatabase() {
    abstract fun launcherDao(): LauncherDao
}
