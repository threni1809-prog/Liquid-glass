package com.example.glasslauncher

import android.content.ComponentName
import android.os.Process
import com.example.glasslauncher.platform.AppCatalogHelper
import com.example.glasslauncher.platform.AppEntry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppListDiffTest {

    private fun entry(pkg: String, label: String): AppEntry {
        val cn = ComponentName(pkg, "$pkg.Main")
        return AppEntry(
            componentName = cn,
            flattenedComponent = cn.flattenToString(),
            packageName = pkg,
            label = label,
            userHandle = Process.myUserHandle(),
            userSerial = 0L,
            isWorkProfile = false
        )
    }

    @Test
    fun `sortApps is case and diacritic insensitive`() {
        val list = listOf(
            entry("com.z", "Zebra"),
            entry("com.e2", "éclair"),
            entry("com.a", "alpha"),
            entry("com.e1", "Edge")
        )
        val sorted = AppCatalogHelper.sortApps(list).map { it.label }
        assertEquals(listOf("alpha", "éclair", "Edge", "Zebra"), sorted)
    }

    @Test
    fun `diffApps detects added removed and renamed apps`() {
        val oldList = listOf(
            entry("com.a", "Alpha"),
            entry("com.b", "Beta"),
            entry("com.c", "Gamma")
        )
        val newList = listOf(
            entry("com.a", "Alpha"),
            entry("com.b", "Beta Prime"),
            entry("com.d", "Delta")
        )
        val diff = AppCatalogHelper.diffApps(oldList, newList)
        assertEquals(listOf("com.d"), diff.added.map { it.packageName })
        assertEquals(listOf("com.c"), diff.removed.map { it.packageName })
        assertEquals(listOf("com.b"), diff.updated.map { it.packageName })
    }
}
