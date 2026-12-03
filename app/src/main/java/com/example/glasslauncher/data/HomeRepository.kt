package com.example.glasslauncher.data

import com.example.glasslauncher.data.db.HomeItemEntity
import com.example.glasslauncher.data.db.HomeItemType
import com.example.glasslauncher.data.db.LauncherDao
import com.example.glasslauncher.platform.AppEntry
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class HomeRepository(private val dao: LauncherDao) {

    val allHomeItems: Flow<List<HomeItemEntity>> = dao.observeAllItems()

    suspend fun seedInitialLayoutIfEmpty(
        apps: List<AppEntry>,
        columns: Int,
        rows: Int,
        dockSize: Int
    ) {
        if (apps.isEmpty()) return
        val existing = dao.getAllItemsSync()
        if (existing.isNotEmpty()) return

        val dockCount = dockSize.coerceAtMost(apps.size)
        val initial = mutableListOf<HomeItemEntity>()

        for (i in 0 until dockCount) {
            val app = apps[i]
            initial += HomeItemEntity(
                id = UUID.randomUUID().toString(),
                type = HomeItemType.APP,
                page = 0,
                row = 0,
                col = 0,
                isDock = true,
                dockIndex = i,
                componentName = app.flattenedComponent,
                userSerial = app.userSerial
            )
        }

        val gridApps = apps.drop(dockCount).take((columns * rows).coerceAtMost(15))
        gridApps.forEachIndexed { idx, app ->
            val r = idx / columns
            val c = idx % columns
            if (r < rows) {
                initial += HomeItemEntity(
                    id = UUID.randomUUID().toString(),
                    type = HomeItemType.APP,
                    page = 0,
                    row = r,
                    col = c,
                    isDock = false,
                    dockIndex = -1,
                    componentName = app.flattenedComponent,
                    userSerial = app.userSerial
                )
            }
        }
        dao.upsertItems(initial)
    }

    suspend fun addAppToHome(app: AppEntry, columns: Int, rows: Int) {
        val all = dao.getAllItemsSync()
        val topLevel = all.filter { !it.isDock && it.folderId == null }
        val maxPage = (topLevel.maxOfOrNull { it.page } ?: 0).coerceAtLeast(0)

        for (p in 0..maxPage + 1) {
            for (r in 0 until rows) {
                for (c in 0 until columns) {
                    val occupied = topLevel.any { it.page == p && it.row == r && it.col == c }
                    if (!occupied) {
                        dao.upsertItem(
                            HomeItemEntity(
                                id = UUID.randomUUID().toString(),
                                type = HomeItemType.APP,
                                page = p,
                                row = r,
                                col = c,
                                componentName = app.flattenedComponent,
                                userSerial = app.userSerial
                            )
                        )
                        return
                    }
                }
            }
        }
    }

    suspend fun moveItemToCell(itemId: String, targetPage: Int, targetRow: Int, targetCol: Int) {
        val all = dao.getAllItemsSync()
        val source = all.find { it.id == itemId } ?: return
        val occupant = all.find {
            !it.isDock && it.folderId == null &&
                it.page == targetPage && it.row == targetRow && it.col == targetCol &&
                it.id != itemId
        }

        val updates = mutableListOf<HomeItemEntity>()
        if (occupant != null) {
            updates += if (source.isDock) {
                occupant.copy(
                    isDock = true,
                    dockIndex = source.dockIndex,
                    page = 0,
                    row = 0,
                    col = 0
                )
            } else {
                occupant.copy(
                    page = source.page,
                    row = source.row,
                    col = source.col,
                    folderId = source.folderId
                )
            }
        }

        updates += source.copy(
            isDock = false,
            dockIndex = -1,
            folderId = null,
            page = targetPage,
            row = targetRow,
            col = targetCol
        )
        dao.upsertItems(updates)
        cleanupFolderIfUnderpopulated(source.folderId)
    }

    suspend fun moveItemToDock(itemId: String, dockIndex: Int) {
        val all = dao.getAllItemsSync()
        val source = all.find { it.id == itemId } ?: return
        if (source.type == HomeItemType.FOLDER) return

        val occupant = all.find { it.isDock && it.dockIndex == dockIndex && it.id != itemId }
        val updates = mutableListOf<HomeItemEntity>()

        if (occupant != null) {
            updates += if (source.isDock) {
                occupant.copy(dockIndex = source.dockIndex)
            } else {
                occupant.copy(
                    isDock = false,
                    dockIndex = -1,
                    page = source.page,
                    row = source.row,
                    col = source.col,
                    folderId = source.folderId
                )
            }
        }

        updates += source.copy(
            isDock = true,
            dockIndex = dockIndex,
            folderId = null
        )
        dao.upsertItems(updates)
        cleanupFolderIfUnderpopulated(source.folderId)
    }

    suspend fun mergeIntoFolder(sourceItemId: String, targetItemId: String) {
        if (sourceItemId == targetItemId) return
        val all = dao.getAllItemsSync()
        val source = all.find { it.id == sourceItemId } ?: return
        val target = all.find { it.id == targetItemId } ?: return
        if (source.type == HomeItemType.FOLDER) return

        val updates = mutableListOf<HomeItemEntity>()
        if (target.type == HomeItemType.FOLDER) {
            val childCount = all.count { it.folderId == target.id }
            updates += source.copy(
                isDock = false,
                dockIndex = -1,
                folderId = target.id,
                sortOrderInFolder = childCount
            )
        } else {
            val folderId = "folder_${UUID.randomUUID()}"
            val folder = HomeItemEntity(
                id = folderId,
                type = HomeItemType.FOLDER,
                page = target.page,
                row = target.row,
                col = target.col,
                isDock = false,
                dockIndex = -1,
                title = "Folder"
            )
            updates += folder
            updates += target.copy(
                isDock = false,
                dockIndex = -1,
                folderId = folderId,
                sortOrderInFolder = 0
            )
            updates += source.copy(
                isDock = false,
                dockIndex = -1,
                folderId = folderId,
                sortOrderInFolder = 1
            )
        }
        dao.upsertItems(updates)
        cleanupFolderIfUnderpopulated(source.folderId)
    }

    suspend fun removeFromHome(itemId: String) {
        val all = dao.getAllItemsSync()
        val item = all.find { it.id == itemId } ?: return
        if (item.type == HomeItemType.FOLDER) {
            dao.deleteChildrenOfFolder(item.id)
        }
        dao.deleteById(itemId)
        cleanupFolderIfUnderpopulated(item.folderId)
    }

    suspend fun renameFolder(folderId: String, newTitle: String) {
        val all = dao.getAllItemsSync()
        val folder = all.find { it.id == folderId && it.type == HomeItemType.FOLDER } ?: return
        dao.upsertItem(folder.copy(title = newTitle.ifBlank { "Folder" }))
    }

    suspend fun removeUninstalledApp(flattenedComponent: String, userSerial: Long) {
        val affectedFolders = dao.getAllItemsSync()
            .filter { it.componentName == flattenedComponent && it.userSerial == userSerial }
            .mapNotNull { it.folderId }
            .distinct()
        dao.deleteByComponent(flattenedComponent, userSerial)
        affectedFolders.forEach { cleanupFolderIfUnderpopulated(it) }
    }

    private suspend fun cleanupFolderIfUnderpopulated(folderId: String?) {
        if (folderId == null) return
        val all = dao.getAllItemsSync()
        val folder = all.find { it.id == folderId } ?: return
        val children = all.filter { it.folderId == folderId }.sortedBy { it.sortOrderInFolder }
        when (children.size) {
            0 -> dao.deleteById(folderId)
            1 -> {
                val survivor = children.first().copy(
                    page = folder.page,
                    row = folder.row,
                    col = folder.col,
                    folderId = null,
                    sortOrderInFolder = 0
                )
                dao.upsertItem(survivor)
                dao.deleteById(folderId)
            }
        }
    }
}
