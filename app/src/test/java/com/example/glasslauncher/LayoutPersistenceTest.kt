package com.example.glasslauncher

import android.content.ComponentName
import android.content.Context
import android.os.Process
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.glasslauncher.data.HomeRepository
import com.example.glasslauncher.data.db.GlassLauncherDatabase
import com.example.glasslauncher.data.db.HomeItemType
import com.example.glasslauncher.platform.AppEntry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LayoutPersistenceTest {

    private lateinit var db: GlassLauncherDatabase
    private lateinit var repo: HomeRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, GlassLauncherDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = HomeRepository(db.launcherDao())
    }

    @After
    fun teardown() {
        db.close()
    }

    private fun fakeApps(count: Int): List<AppEntry> = (1..count).map { i ->
        val pkg = "com.test.app$i"
        val cn = ComponentName(pkg, "$pkg.Main")
        AppEntry(cn, cn.flattenToString(), pkg, "App $i", Process.myUserHandle(), 0L, false)
    }

    @Test
    fun `seedInitialLayout creates dock and grid items`() = runBlocking {
        repo.seedInitialLayoutIfEmpty(fakeApps(10), columns = 5, rows = 6, dockSize = 4)
        val items = repo.allHomeItems.first()
        assertEquals(4, items.count { it.isDock })
        assertEquals(6, items.count { !it.isDock })
    }

    @Test
    fun `mergeIntoFolder creates folder and dissolves when reduced to one child`() = runBlocking {
        repo.seedInitialLayoutIfEmpty(fakeApps(6), columns = 5, rows = 6, dockSize = 4)
        val grid = repo.allHomeItems.first().filter { !it.isDock }
        val first = grid[0]
        val second = grid[1]

        repo.mergeIntoFolder(first.id, second.id)
        val afterMerge = repo.allHomeItems.first()
        val folder = afterMerge.first { it.type == HomeItemType.FOLDER }
        val children = afterMerge.filter { it.folderId == folder.id }
        assertEquals(2, children.size)

        // Remove one child -> folder should dissolve back to single cell
        repo.removeFromHome(children.first().id)
        val afterRemove = repo.allHomeItems.first()
        assertTrue(afterRemove.none { it.type == HomeItemType.FOLDER })
        assertTrue(afterRemove.any { it.id == children[1].id && it.folderId == null })
    }
}
