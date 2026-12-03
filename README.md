# Glass Launcher

A production-grade Android Home Launcher built with Kotlin, Jetpack Compose, Room, DataStore, and real-time AGSL (`RuntimeShader`) Liquid Glass optics.

## Architecture

- **Unified Dual-Layer Pipeline (`GlassRootContainer`)**:
  - **Layer A** renders the wallpaper, home grid, dock, folders, app drawer, Glass Studio controls, and all text inside a single `RenderEffect` (`RuntimeShader` on API 33+, with optional FXAA chain and 0.7× scale recording in `Low` quality mode).
  - **Layer B** renders un-refracted telemetry (`GlassDebugHud`).
- **Liquid Glass Engine (`com.example.glasslauncher.glass`)**:
  - `GlassAgslSources`: Signed-distance-field rounded rectangles, convex rim bending (`bend(d, b)`), chromatic dispersion, 16-tap golden-angle ign-rotated frost blur, top-left specular rim lighting, dark glass tinting, and shader debug visualizations (`Bounds`, `Field`, `Normals`, `Shift`).
  - `GlassSceneState`: Provider-based `GlassSpec` evaluation inside `graphicsLayer` / `drawWithContent` so spring physics animations and dragging never trigger Compose recompositions.
  - `FrameMonitor`: `Choreographer` frame-time monitor driving the `Auto` quality scaler (`Low` / `Balanced` / `High`) and debug HUD.
- **Launcher Core (`com.example.glasslauncher.platform` & `data`)**:
  - `AppCatalogManager`: `LauncherApps` multi-profile catalog (with work-profile badges), live install/uninstall/suspend updates, async `LruCache` icon loading, dynamic/manifest shortcuts, `RoleManager.ROLE_HOME` prompt, and safe `WallpaperManager` / Android Photo Picker support.
  - `HomeRepository` (Room) & `SettingsRepository` (DataStore Preferences).
  - Optional `GlassAccessibilityService` for swipe-down notification shade expansion when explicitly enabled by the user.

## Build & Run

1. Open the project in Android Studio (or run `gradle assembleDebug` on the CLI).
2. Run unit and Robolectric tests:
   ```bash
   gradle :app:testDebugUnitTest
   ```
3. Install on an Android 13+ (API 33+) device or emulator for full AGSL liquid refraction, or Android 8–12L (API 26–32) to verify the blur & specular gradient fallbacks.
4. Tap **Set Default** on the top prompt (or inside **Glass Studio → Style → Default Home**) to set Glass Launcher as the system Home app.

## API Notes

- **AGSL Uniform Arrays**: `GlassShaderEngine` prefers `float4 shp[12]` / `prm[12]` / `ext[12]` uniform arrays and automatically falls back to scalar uniforms (`shp0..shp11`) or API 31 blur fallback if an OEM GPU driver rejects array uniforms.
- **App Shortcuts**: `LauncherApps.getShortcuts()` requires being the active default Home launcher on Android; `AppCatalogManager` catches `SecurityException` safely until set as default.
- **System Wallpaper**: `WallpaperManager.getDrawable()` can throw `SecurityException` on Android 13+ without storage permissions; the launcher catches it cleanly and defaults to its three bundled original wallpapers or the zero-permission Android Photo Picker.
