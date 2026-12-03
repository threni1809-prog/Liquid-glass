package com.example.glasslauncher.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LauncherDao {
    @Query("SELECT * FROM home_items ORDER BY page ASC, row ASC, col ASC, dockIndex ASC, sortOrderInFolder ASC")
    fun observeAllItems(): Flow<List<HomeItemEntity>>

    @Query("SELECT * FROM home_items")
    suspend fun getAllItemsSync(): List<HomeItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: HomeItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItems(items: List<HomeItemEntity>)

    @Query("DELETE FROM home_items WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM home_items WHERE folderId = :folderId")
    suspend fun deleteChildrenOfFolder(folderId: String)

    @Query("DELETE FROM home_items WHERE componentName = :componentName AND userSerial = :userSerial")
    suspend fun deleteByComponent(componentName: String, userSerial: Long)

    @Query("DELETE FROM home_items")
    suspend fun clearAll()
}
