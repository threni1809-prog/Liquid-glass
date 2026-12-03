package com.example.glasslauncher.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

object HomeItemType {
    const val APP = "APP"
    const val FOLDER = "FOLDER"
}

@Entity(tableName = "home_items")
data class HomeItemEntity(
    @PrimaryKey val id: String,
    val type: String,
    val page: Int,
    val row: Int,
    val col: Int,
    val isDock: Boolean = false,
    val dockIndex: Int = -1,
    val componentName: String? = null,
    val userSerial: Long = 0L,
    val folderId: String? = null,
    val title: String? = null,
    val sortOrderInFolder: Int = 0
)
