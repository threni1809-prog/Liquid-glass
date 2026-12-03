package com.example.glasslauncher.platform

import android.app.ActivityOptions
import android.app.WallpaperManager
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.Collator
import java.util.Locale

data class AppEntry(
    val componentName: ComponentName,
    val flattenedComponent: String,
    val packageName: String,
    val label: String,
    val userHandle: UserHandle,
    val userSerial: Long,
    val isWorkProfile: Boolean
) {
    val stableKey: String get() = "$flattenedComponent#$userSerial"
}

data class AppShortcutItem(
    val id: String,
    val shortLabel: String,
    val packageName: String,
    val userHandle: UserHandle
)

data class AppDiffResult(
    val added: List<AppEntry>,
    val removed: List<AppEntry>,
    val updated: List<AppEntry>
)

object AppCatalogHelper {
    private val collator: Collator by lazy {
        Collator.getInstance(Locale.getDefault()).apply {
            strength = Collator.PRIMARY // Case- and diacritic-insensitive
        }
    }

    fun sortApps(apps: List<AppEntry>): List<AppEntry> {
        return apps.sortedWith { a, b ->
            val cmp = collator.compare(a.label, b.label)
            if (cmp != 0) cmp else a.stableKey.compareTo(b.stableKey)
        }
    }

    fun diffApps(oldList: List<AppEntry>, newList: List<AppEntry>): AppDiffResult {
        val oldMap = oldList.associateBy { it.stableKey }
        val newMap = newList.associateBy { it.stableKey }
        val added = newList.filter { it.stableKey !in oldMap }
        val removed = oldList.filter { it.stableKey !in newMap }
        val updated = newList.filter { entry ->
            val prev = oldMap[entry.stableKey]
            prev != null && prev.label != entry.label
        }
        return AppDiffResult(added = added, removed = removed, updated = updated)
    }
}

class AppCatalogManager(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onAppRemovedFromSystem: suspend (String, Long) -> Unit = { _, _ -> }
) {
    private val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager
    private val myUserHandle = Process.myUserHandle()

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val iconCache = LruCache<String, ImageBitmap>(120)
    private var callbackRegistered = false

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) {
            val serial = userManager.getSerialNumberForUser(user)
            val removed = _apps.value.filter { it.packageName == packageName && it.userSerial == serial }
            removed.forEach { entry ->
                iconCache.remove(entry.stableKey)
                scope.launch { onAppRemovedFromSystem(entry.flattenedComponent, entry.userSerial) }
            }
            reloadApps()
        }

        override fun onPackageAdded(packageName: String, user: UserHandle) {
            reloadApps()
        }

        override fun onPackageChanged(packageName: String, user: UserHandle) {
            val serial = userManager.getSerialNumberForUser(user)
            _apps.value.filter { it.packageName == packageName && it.userSerial == serial }
                .forEach { iconCache.remove(it.stableKey) }
            reloadApps()
        }

        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
            reloadApps()
        }

        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
            reloadApps()
        }

        override fun onPackagesSuspended(packageNames: Array<out String>, user: UserHandle) {
            reloadApps()
        }

        override fun onPackagesUnsuspended(packageNames: Array<out String>, user: UserHandle) {
            reloadApps()
        }
    }

    fun start() {
        if (!callbackRegistered) {
            try {
                launcherApps.registerCallback(callback)
                callbackRegistered = true
            } catch (_: SecurityException) {
            }
        }
        reloadApps()
    }

    fun stop() {
        if (callbackRegistered) {
            try {
                launcherApps.unregisterCallback(callback)
            } catch (_: Throwable) {
            }
            callbackRegistered = false
        }
    }

    fun reloadApps() {
        scope.launch(Dispatchers.IO) {
            val profiles = try {
                userManager.userProfiles
            } catch (_: Throwable) {
                listOf(myUserHandle)
            }
            val collected = mutableListOf<AppEntry>()
            val ownPackage = context.packageName
            for (profile in profiles) {
                val serial = userManager.getSerialNumberForUser(profile)
                val isWork = profile != myUserHandle
                val activities: List<LauncherActivityInfo> = try {
                    launcherApps.getActivityList(null, profile)
                } catch (_: Throwable) {
                    emptyList()
                }
                for (info in activities) {
                    val component = info.componentName
                    if (component.packageName == ownPackage) continue
                    collected += AppEntry(
                        componentName = component,
                        flattenedComponent = component.flattenToString(),
                        packageName = component.packageName,
                        label = info.label.toString().ifBlank { component.packageName },
                        userHandle = profile,
                        userSerial = serial,
                        isWorkProfile = isWork
                    )
                }
            }
            _apps.value = AppCatalogHelper.sortApps(collected)
        }
    }

    fun getCachedIcon(app: AppEntry): ImageBitmap? = iconCache.get(app.stableKey)

    suspend fun loadIcon(app: AppEntry, targetPx: Int): ImageBitmap? {
        iconCache.get(app.stableKey)?.let { return it }
        return withContext(Dispatchers.IO) {
            iconCache.get(app.stableKey)?.let { return@withContext it }
            val size = targetPx.coerceIn(72, 256)
            val activityInfo = try {
                launcherApps.getActivityList(app.packageName, app.userHandle)
                    .firstOrNull { it.componentName == app.componentName }
            } catch (_: Throwable) {
                null
            }
            val rawDrawable: Drawable? = try {
                activityInfo?.getBadgedIcon(0)
                    ?: context.packageManager.getActivityIcon(app.componentName)
            } catch (_: Throwable) {
                null
            }
            val bitmap = rawDrawable?.let { renderIconBitmap(it, size, app.isWorkProfile) }
                ?: return@withContext null
            val imageBitmap = bitmap.asImageBitmap()
            iconCache.put(app.stableKey, imageBitmap)
            imageBitmap
        }
    }

    private fun renderIconBitmap(drawable: Drawable, sizePx: Int, isWorkProfile: Boolean): Bitmap {
        val base = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable) {
            drawable.toBitmap(width = sizePx, height = sizePx, config = Bitmap.Config.ARGB_8888)
        } else {
            drawable.toBitmap(width = sizePx, height = sizePx, config = Bitmap.Config.ARGB_8888)
        }
        if (!isWorkProfile) return base

        val out = base.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val r = sizePx * 0.16f
        val cx = sizePx - r - 2f
        val cy = sizePx - r - 2f
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1E293B.toInt() }
        val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF5AC8FA.toInt() }
        canvas.drawCircle(cx, cy, r, bgPaint)
        canvas.drawRect(cx - r * 0.48f, cy - r * 0.35f, cx + r * 0.48f, cy + r * 0.38f, fgPaint)
        return out
    }

    fun launchApp(app: AppEntry, sourceBounds: Rect?): Boolean {
        return try {
            val options = if (sourceBounds != null) {
                ActivityOptions.makeScaleUpAnimation(
                    android.view.View(context),
                    sourceBounds.left,
                    sourceBounds.top,
                    sourceBounds.width().coerceAtLeast(1),
                    sourceBounds.height().coerceAtLeast(1)
                ).toBundle()
            } else {
                null
            }
            launcherApps.startMainActivity(app.componentName, app.userHandle, sourceBounds, options)
            true
        } catch (_: Throwable) {
            try {
                val launchIntent = context.packageManager.getLaunchIntentForPackage(app.packageName)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(launchIntent)
                    true
                } else {
                    false
                }
            } catch (_: Throwable) {
                false
            }
        }
    }

    suspend fun loadShortcuts(app: AppEntry): List<AppShortcutItem> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return@withContext emptyList()
        try {
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(app.packageName)
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
            }
            val list: List<ShortcutInfo> = launcherApps.getShortcuts(query, app.userHandle) ?: emptyList()
            list.take(4).mapNotNull { info ->
                val label = info.shortLabel?.toString()?.takeIf { it.isNotBlank() }
                    ?: info.longLabel?.toString()?.takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null
                AppShortcutItem(
                    id = info.id,
                    shortLabel = label,
                    packageName = app.packageName,
                    userHandle = app.userHandle
                )
            }
        } catch (_: SecurityException) {
            // Normal until user sets Glass Launcher as default Home app
            emptyList()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun launchShortcut(shortcut: AppShortcutItem) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return
        try {
            launcherApps.startShortcut(shortcut.packageName, shortcut.id, null, null, shortcut.userHandle)
        } catch (_: Throwable) {
        }
    }

    fun openAppInfo(app: AppEntry) {
        try {
            launcherApps.startAppDetailsActivity(app.componentName, app.userHandle, null, null)
        } catch (_: Throwable) {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", app.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun requestUninstall(app: AppEntry) {
        try {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.fromParts("package", app.packageName, null)
                putExtra(Intent.EXTRA_USER, app.userHandle)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
        }
    }

    fun isDefaultHomeApp(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val roleManager = context.getSystemService(RoleManager::class.java)
                roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true
            } catch (_: Throwable) {
                false
            }
        } else {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            val resolved = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            resolved?.activityInfo?.packageName == context.packageName
        }
    }

    fun createDefaultHomeIntent(): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val roleManager = context.getSystemService(RoleManager::class.java)
                if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                    return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                }
            } catch (_: Throwable) {
            }
        }
        return Intent(Settings.ACTION_HOME_SETTINGS)
    }

    suspend fun loadSystemWallpaper(): ImageBitmap? = withContext(Dispatchers.IO) {
        try {
            val wm = WallpaperManager.getInstance(context)
            val drawable = wm.drawable ?: return@withContext null
            val bmp = (drawable as? BitmapDrawable)?.bitmap
                ?: drawable.toBitmap(
                    width = drawable.intrinsicWidth.coerceIn(256, 1440),
                    height = drawable.intrinsicHeight.coerceIn(256, 2560),
                    config = Bitmap.Config.ARGB_8888
                )
            bmp.asImageBitmap()
        } catch (_: SecurityException) {
            // System wallpaper access is restricted on Android 13+ without storage permissions; fall back cleanly.
            null
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun importCustomWallpaper(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val outFile = File(context.filesDir, "custom_wallpaper.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            }
            outFile.absolutePath
        } catch (_: Throwable) {
            null
        }
    }

    suspend fun loadCustomWallpaperBitmap(path: String?): ImageBitmap? = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext null
        try {
            val file = File(path)
            if (!file.exists()) return@withContext null
            val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
            BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }
}
