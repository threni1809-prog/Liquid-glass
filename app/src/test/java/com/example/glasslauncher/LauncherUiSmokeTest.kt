package com.example.glasslauncher

import android.content.ComponentName
import android.os.Process
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.glasslauncher.glass.GlassSceneState
import com.example.glasslauncher.glass.GlassSettings
import com.example.glasslauncher.glass.LocalGlassScene
import com.example.glasslauncher.platform.AppCatalogManager
import com.example.glasslauncher.platform.AppEntry
import com.example.glasslauncher.ui.screens.AppDrawerScreen
import com.example.glasslauncher.ui.screens.HomeScreen
import com.example.glasslauncher.ui.screens.SettingsStudioScreen
import com.example.ui.theme.GlassLauncherTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LauncherUiSmokeTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleApps(): List<AppEntry> {
        val user = Process.myUserHandle()
        return listOf("Camera", "Calendar", "Notes", "Settings").map { label ->
            val pkg = "com.demo.${label.lowercase()}"
            val cn = ComponentName(pkg, "$pkg.Main")
            AppEntry(cn, cn.flattenToString(), pkg, label, user, 0L, false)
        }
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Test
    fun `home screen drawer and settings studio smoke flow`() {
        val context = ApplicationProvider.getApplicationContext<android.app.Application>()
        val catalog = AppCatalogManager(context, CoroutineScope(SupervisorJob() + Dispatchers.Main))
        val apps = sampleApps()
        var drawerOpened = false
        var settingsOpened = false
        var launchedAppLabel: String? = null

        composeRule.setContent {
            val scene = remember { GlassSceneState() }
            var showDrawer by remember { mutableStateOf(false) }
            var showSettings by remember { mutableStateOf(false) }
            var query by remember { mutableStateOf("") }
            var tab by remember { mutableStateOf(SettingsTab.STYLE) }
            var settings by remember { mutableStateOf(GlassSettings()) }

            GlassLauncherTheme {
                CompositionLocalProvider(LocalGlassScene provides scene) {
                    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
                    when {
                        showDrawer -> {
                            AppDrawerScreen(
                                apps = apps,
                                searchQuery = query,
                                settings = settings,
                                appCatalog = catalog,
                                contextMenu = null,
                                onSearchQueryChange = { query = it },
                                onCloseDrawer = { showDrawer = false },
                                onLaunchApp = { app, _ -> launchedAppLabel = app.label },
                                onLongPressApp = {},
                                onDismissContextMenu = {},
                                onAddAppToHome = {},
                                onLaunchShortcut = {},
                                onAppInfo = {},
                                onUninstall = {}
                            )
                        }
                        showSettings -> {
                            SettingsStudioScreen(
                                settings = settings,
                                activeTab = tab,
                                playgroundPieces = emptyList(),
                                onSelectTab = { tab = it },
                                onClose = { showSettings = false },
                                onUpdateSettings = { t -> settings = t(settings) },
                                onResetSettings = { settings = GlassSettings() },
                                onPickCustomWallpaper = {},
                                onSelectSystemWallpaper = {},
                                onRequestDefaultHome = {},
                                onShufflePieces = {},
                                onBringPieceToFront = {},
                                onMovePiece = { _, _, _ -> }
                            )
                        }
                        else -> {
                            HomeScreen(
                                pagerState = pagerState,
                                pageCount = 2,
                                settings = settings,
                                apps = apps,
                                homeItems = emptyList(),
                                appCatalog = catalog,
                                isDefaultHome = true,
                                dragState = null,
                                expandedFolderId = null,
                                contextMenu = null,
                                onRequestDefaultHome = {},
                                onDismissDefaultHome = {},
                                onOpenDrawer = {
                                    drawerOpened = true
                                    showDrawer = true
                                },
                                onOpenSettings = {
                                    settingsOpened = true
                                    showSettings = true
                                },
                                onSwipeDown = {},
                                onSelectPage = {},
                                onLaunchApp = { _, _ -> },
                                onOpenFolder = {},
                                onCloseFolder = {},
                                onRenameFolder = { _, _ -> },
                                onLongPressApp = { _, _ -> },
                                onStartDrag = { _, _, _, _ -> },
                                onUpdateDrag = { _, _ -> },
                                onDropToCell = { _, _, _, _ -> },
                                onDropToDock = {},
                                onCancelDrag = {},
                                onDismissContextMenu = {},
                                onLaunchShortcut = {},
                                onAppInfo = {},
                                onUninstall = {},
                                onRemoveFromHome = {}
                            )
                        }
                    }
                }
            }
        }

        composeRule.mainClock.autoAdvance = false
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.onNodeWithTag("home_pager").assertIsDisplayed()
        composeRule.onNodeWithTag("home_dock").assertIsDisplayed()

        // Open drawer, search, and launch filtered app
        composeRule.onNodeWithTag("open_drawer_button").performClick()
        composeRule.mainClock.advanceTimeBy(300)
        assertTrue(drawerOpened)
        composeRule.onNodeWithTag("drawer_search_input").performTextInput("Cam")
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.onNodeWithText("Camera").performClick()
        composeRule.mainClock.advanceTimeBy(300)
        assertTrue(launchedAppLabel == "Camera")

        // Close drawer and open Glass Studio
        composeRule.onNodeWithTag("close_drawer_button").performClick()
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.onNodeWithTag("open_settings_button").performClick()
        composeRule.mainClock.advanceTimeBy(300)
        assertTrue(settingsOpened)
        composeRule.onNodeWithTag("settings_studio_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Play").performClick()
        composeRule.mainClock.advanceTimeBy(300)
        composeRule.onNodeWithTag("playground_canvas").assertIsDisplayed()
    }
}
