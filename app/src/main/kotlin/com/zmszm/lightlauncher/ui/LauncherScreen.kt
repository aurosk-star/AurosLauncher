@file:OptIn(
  androidx.compose.material3.ExperimentalMaterial3Api::class,
  androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
)

package com.zmszm.lightlauncher.ui

import android.app.Activity
import android.app.WallpaperManager
import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.zmszm.lightlauncher.config.ambientTheme
import com.zmszm.lightlauncher.config.materialYouAmbientPalette
import com.zmszm.lightlauncher.config.materialYouPalette
import com.zmszm.lightlauncher.data.IconPackInfo
import com.zmszm.lightlauncher.data.NotificationRepository
import com.zmszm.lightlauncher.data.defaultDockPackages
import com.zmszm.lightlauncher.data.detectDefaultAiApp
import com.zmszm.lightlauncher.data.discoverIconPacks
import com.zmszm.lightlauncher.data.encodeDockIcons
import com.zmszm.lightlauncher.data.loadApps
import com.zmszm.lightlauncher.data.parseDockIcons
import com.zmszm.lightlauncher.data.parseDockPackages
import com.zmszm.lightlauncher.data.readThemePrefs
import com.zmszm.lightlauncher.util.snapClockOffset
import com.zmszm.lightlauncher.util.openSystemWallpaperPicker
import com.zmszm.lightlauncher.config.DarkPalette
import com.zmszm.lightlauncher.config.LightPalette
import com.zmszm.lightlauncher.config.LocalPalette
import com.zmszm.lightlauncher.config.MODE_AMBIENT
import com.zmszm.lightlauncher.config.MODE_CUSTOM
import com.zmszm.lightlauncher.config.MODE_NATIVE
import com.zmszm.lightlauncher.config.THEME_MODE_DARK
import com.zmszm.lightlauncher.config.THEME_MODE_LIGHT
import com.zmszm.lightlauncher.config.THEME_MODE_SYSTEM
import com.zmszm.lightlauncher.config.P
import com.zmszm.lightlauncher.data.hasWallpaperPermission
import com.zmszm.lightlauncher.data.loadCustomFontFamily
import com.zmszm.lightlauncher.data.customWallpaperFile
import com.zmszm.lightlauncher.data.loadCustomWallpaper
import com.zmszm.lightlauncher.data.loadSystemWallpaper
import com.zmszm.lightlauncher.data.loadWallpaperPaletteBackdrop
import com.zmszm.lightlauncher.data.hasLocationPermission
import com.zmszm.lightlauncher.data.loadWeather
import com.zmszm.lightlauncher.data.MusicRepository
import com.zmszm.lightlauncher.data.locationPermission
import com.zmszm.lightlauncher.data.readCachedWeather
import com.zmszm.lightlauncher.data.saveCachedWeather
import com.zmszm.lightlauncher.data.LEGACY_STORAGE_PERMISSION
import com.zmszm.lightlauncher.data.isAllFilesAccessGranted
import com.zmszm.lightlauncher.data.isLegacyStorageGranted
import com.zmszm.lightlauncher.data.needsLegacyStoragePermission
import com.zmszm.lightlauncher.data.openAllFilesAccessSettings
import com.zmszm.lightlauncher.data.wallpaperPermissions
import com.zmszm.lightlauncher.model.AppEntry
import com.zmszm.lightlauncher.model.LoadedWallpaper
import com.zmszm.lightlauncher.ui.components.AppDrawerSheet
import com.zmszm.lightlauncher.ui.components.AppLongPressDialog
import com.zmszm.lightlauncher.ui.components.DockSettingsState
import com.zmszm.lightlauncher.ui.components.DockSlot
import com.zmszm.lightlauncher.ui.components.NotificationSettings
import com.zmszm.lightlauncher.ui.components.GlassActionCluster
import com.zmszm.lightlauncher.ui.components.GlassParams
import com.zmszm.lightlauncher.ui.components.HomeDock
import com.zmszm.lightlauncher.ui.components.LucideIcons
import com.zmszm.lightlauncher.ui.components.NotificationStack
import com.zmszm.lightlauncher.ui.components.glassParamsFor
import com.zmszm.lightlauncher.ui.components.PermissionGuideScreen
import com.zmszm.lightlauncher.ui.components.PermissionStep
import com.zmszm.lightlauncher.ui.components.SettingsSheet
import com.zmszm.lightlauncher.ui.components.ThemeEditorScreen
import com.zmszm.lightlauncher.ui.components.WeatherLine
import com.zmszm.lightlauncher.util.isDefaultHome
import com.zmszm.lightlauncher.util.isRemovableApp
import com.zmszm.lightlauncher.util.launchApp
import com.zmszm.lightlauncher.util.openAlarmClock
import com.zmszm.lightlauncher.util.expandNotificationPanel
import com.zmszm.lightlauncher.util.openAppDetails
import com.zmszm.lightlauncher.util.openCalendarApp
import com.zmszm.lightlauncher.util.uninstallApp
import com.zmszm.lightlauncher.util.openHomeSettings
import com.zmszm.lightlauncher.util.openAppNotificationSettings
import com.zmszm.lightlauncher.util.openWeatherApp
import com.zmszm.lightlauncher.util.rememberClock
import com.zmszm.lightlauncher.util.hasNotificationPermission
import com.zmszm.lightlauncher.util.systemNotificationBadgesEnabled
import kotlin.math.roundToInt

private const val ACTION_WALLPAPER_CHANGED = "android.intent.action.WALLPAPER_CHANGED"

@Composable
internal fun LauncherScreen(
  themeMode: String = THEME_MODE_SYSTEM,
  onThemeModeChange: (String) -> Unit = {},
  materialYou: Boolean = false,
  onMaterialYouChange: (Boolean) -> Unit = {},
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val systemDark = isSystemInDarkTheme()
  val darkMode =
    when (themeMode) {
      THEME_MODE_LIGHT -> false
      THEME_MODE_DARK -> true
      else -> systemDark
    }
  val dynamicScheme =
    if (materialYou) {
      if (darkMode) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
      null
    }
  val palette = dynamicScheme?.let { materialYouPalette(it) } ?: if (darkMode) DarkPalette else LightPalette
  val dynamicAmbient = dynamicScheme?.let { materialYouAmbientPalette(it) }
  val prefs = remember(context) { context.getSharedPreferences("light_launcher", Context.MODE_PRIVATE) }
  val initialTheme = remember(prefs) { readThemePrefs(prefs) }

  var allApps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
  var refreshTick by remember { mutableIntStateOf(0) }
  // 0 = closed, 1 = app drawer
  var sheetPage by remember { mutableIntStateOf(0) }
  var drawerProgress by remember { mutableFloatStateOf(0f) }
  val drawerScope = rememberCoroutineScope()
  var isDefault by remember { mutableStateOf(isDefaultHome(context)) }
  var iconPackKey by remember { mutableStateOf(initialTheme.iconPackKey) }
  var iconPacks by remember { mutableStateOf<List<IconPackInfo>>(emptyList()) }
  var clockOffset by remember {
    mutableStateOf(Offset(prefs.getFloat("pos_clock_x", 0f), prefs.getFloat("pos_clock_y", 0f)))
  }
  var clockCentered by remember { mutableStateOf(initialTheme.clockCentered) }
  var clockSize by remember { mutableStateOf(IntSize.Zero) }
  var draggingComponent by remember { mutableStateOf(false) }
  var suppressSwipeUntil by remember { mutableStateOf(0L) }
  var contextMenuApp by remember { mutableStateOf<AppEntry?>(null) }
  var settingsOpen by remember { mutableStateOf(false) }
  var clockBounds by remember { mutableStateOf<Rect?>(null) }
  var musicBounds by remember { mutableStateOf<Rect?>(null) }
  var dockPackages by remember {
    mutableStateOf(parseDockPackages(prefs.getString("dock_packages", "")))
  }
  var dockIcons by remember { mutableStateOf(parseDockIcons(prefs.getString("dock_icons", ""))) }
  var aiPackage by remember {
    mutableStateOf(prefs.getString("dock_ai_package", "")?.takeIf { it.isNotBlank() })
  }
  var aiPickerAutoOpen by remember { mutableStateOf(false) }
  var dockConfigured by remember { mutableStateOf(prefs.contains("dock_packages")) }
  val dockSlots =
    remember(allApps, dockPackages, dockIcons) {
      dockPackages
        .mapNotNull { pkg ->
          val app = allApps.firstOrNull { it.packageName == pkg } ?: return@mapNotNull null
          val override = dockIcons[pkg]?.takeIf { LucideIcons.has(context, it) }
          DockSlot(app, override ?: LucideIcons.autoIconFor(app))
        }
        .take(4)
    }
  val aiApp =
    remember(allApps, aiPackage) {
      aiPackage?.let { pkg -> allApps.firstOrNull { it.packageName == pkg } }
    }

  var wallpaperMode by remember { mutableStateOf(initialTheme.wallpaperMode) }
  var glassStyleKey by remember { mutableStateOf(initialTheme.glassStyleKey) }
  var ambientThemeKey by remember { mutableStateOf(initialTheme.ambientThemeKey) }
  var iconStyleKey by remember { mutableStateOf(initialTheme.iconStyleKey) }
  var iconShapeKey by remember { mutableStateOf(initialTheme.iconShapeKey) }
  var editorOpen by remember { mutableStateOf(false) }
  var customWallpaper by remember { mutableStateOf<LoadedWallpaper?>(null) }
  var customFontFamily by remember { mutableStateOf(loadCustomFontFamily(context)) }
  val systemWallpaperState = remember { mutableStateOf<LoadedWallpaper?>(null) }
  var systemWallpaper by systemWallpaperState
  val paletteBackdropState = remember { mutableStateOf<LoadedWallpaper?>(null) }
  var systemWallpaperId by remember { mutableIntStateOf(-1) }
  var customWallpaperStamp by remember { mutableStateOf(-1L) }
  var wallpaperTick by remember { mutableIntStateOf(0) }
  var canReadWallpaper by remember { mutableStateOf(hasWallpaperPermission(context)) }
  var legacyStorageGranted by remember { mutableStateOf(isLegacyStorageGranted(context)) }
  var allFilesAccessGranted by remember { mutableStateOf(isAllFilesAccessGranted(context)) }
  var weather by remember { mutableStateOf(readCachedWeather(prefs)) }
  var weatherTick by remember { mutableIntStateOf(0) }
  var canLocate by remember { mutableStateOf(hasLocationPermission(context)) }
  var notificationAccess by remember { mutableStateOf(MusicRepository.hasAccess(context)) }
  var postNotificationsGranted by remember { mutableStateOf(hasNotificationPermission(context)) }
  var notificationBadgesEnabled by remember { mutableStateOf(systemNotificationBadgesEnabled(context)) }
  var notificationsEnabled by remember { mutableStateOf(prefs.getBoolean("notif_home_enabled", true)) }
  var hideStatusBar by remember { mutableStateOf(prefs.getBoolean("hide_status_bar", false)) }
  var dockBadgesEnabled by remember { mutableStateOf(prefs.getBoolean("notif_dock_badge", true)) }
  var hideOngoingNotifications by remember { mutableStateOf(prefs.getBoolean("notif_hide_ongoing", true)) }
  var privacyNotifications by remember { mutableStateOf(prefs.getBoolean("notif_privacy", false)) }
  var showSilentNotifications by remember { mutableStateOf(prefs.getBoolean("notif_show_silent", false)) }
  var notificationBounds by remember { mutableStateOf<Rect?>(null) }
  var notificationsExpanded by remember { mutableStateOf(false) }
  val notificationGroups = NotificationRepository.groups
  val dockNotificationCounts =
    remember(notificationGroups) {
      notificationGroups.associate { it.packageName to it.count }
    }
  var guideOpen by remember { mutableStateOf(false) }

  // Backdrop captured from the wallpaper layer; glass surfaces sample it. When Android 13+ blocks
  // direct wallpaper pixel access we sample a generated palette gradient instead; the real system
  // wallpaper still shows through the transparent window.
  val backdropDrawing: ContentDrawScope.() -> Unit = remember<ContentDrawScope.() -> Unit> {
    {
      val fallback = paletteBackdropState.value
      if (systemWallpaperState.value == null && fallback != null) {
        drawImage(
          image = fallback.image,
          srcOffset = IntOffset.Zero,
          srcSize = IntSize(fallback.image.width, fallback.image.height),
          dstOffset = IntOffset.Zero,
          dstSize = IntSize(size.width.toInt().coerceAtLeast(1), size.height.toInt().coerceAtLeast(1)),
          filterQuality = FilterQuality.Low,
        )
      } else {
        drawContent()
      }
    }
  }
  val backdrop = rememberLayerBackdrop(onDraw = backdropDrawing)
  val glassMaterial: GlassParams? = remember(glassStyleKey) { glassParamsFor(glassStyleKey) }
  // Every non-solid (glass) surface uses the unified dark glass + white controls treatment;
  // the solid fallback follows the regular light/dark theme palette.
  val glassDark = glassMaterial != null || darkMode

  val requestDefaultLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
      isDefault = isDefaultHome(context)
    }

  val requestLegacyStoragePermission =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      legacyStorageGranted = isLegacyStorageGranted(context)
      if (granted || hasWallpaperPermission(context)) {
        canReadWallpaper = true
        wallpaperTick++
      }
    }

  val requestWallpaperPermission =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
      val granted = result.values.any { it } || hasWallpaperPermission(context)
      canReadWallpaper = granted
      legacyStorageGranted = isLegacyStorageGranted(context)
      if (granted) wallpaperTick++
      // Android 13+ wallpapers pixels need legacy storage permission on some ROMs; ask separately
      // after the media dialog so the photos prompt is not affected.
      if (needsLegacyStoragePermission(context)) {
        try {
          requestLegacyStoragePermission.launch(LEGACY_STORAGE_PERMISSION)
        } catch (_: Exception) {}
      }
    }

  val requestLocationPermission =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      canLocate = granted
      if (granted) weatherTick++
    }

  val requestPostNotificationsPermission =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      postNotificationsGranted = granted
    }

  val clock = rememberClock()

  fun reloadThemePrefs() {
    val p = readThemePrefs(prefs)
    wallpaperMode = p.wallpaperMode
    glassStyleKey = p.glassStyleKey
    ambientThemeKey = p.ambientThemeKey
    iconStyleKey = p.iconStyleKey
    iconShapeKey = p.iconShapeKey
    iconPackKey = p.iconPackKey
    clockCentered = p.clockCentered
  }

  // Reload apps and default-home state every time we return to the home screen.
  DisposableEffect(lifecycleOwner, context) {
    val observer =
      LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_RESUME) {
          isDefault = isDefaultHome(context)
          canReadWallpaper = hasWallpaperPermission(context)
          legacyStorageGranted = isLegacyStorageGranted(context)
          allFilesAccessGranted = isAllFilesAccessGranted(context)
          canLocate = hasLocationPermission(context)
          notificationAccess = MusicRepository.hasAccess(context)
          postNotificationsGranted = hasNotificationPermission(context)
          notificationBadgesEnabled = systemNotificationBadgesEnabled(context)
          reloadThemePrefs()
          customFontFamily = loadCustomFontFamily(context)
        }
      }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  // Refresh the app list when apps are installed, removed, or updated + wallpaper changes.
  DisposableEffect(context) {
    val receiver =
      object : BroadcastReceiver() {
        override fun onReceive(c: Context?, intent: Intent?) {
          if (intent?.action == ACTION_WALLPAPER_CHANGED) {
            wallpaperTick++
          } else {
            refreshTick++
          }
        }
      }
    val filter =
      IntentFilter().apply {
        addAction(Intent.ACTION_PACKAGE_ADDED)
        addAction(Intent.ACTION_PACKAGE_REMOVED)
        addAction(Intent.ACTION_PACKAGE_REPLACED)
        addAction(ACTION_WALLPAPER_CHANGED)
        addDataScheme("package")
      }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      context.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
    } else {
      context.registerReceiver(receiver, filter)
    }
    onDispose { context.unregisterReceiver(receiver) }
  }

  LaunchedEffect(refreshTick) { allApps = loadApps(context) }

  LaunchedEffect(notificationsEnabled, hideOngoingNotifications, privacyNotifications, showSilentNotifications) {
    NotificationRepository.configure(
      context = context,
      enabled = notificationsEnabled,
      hideOngoing = hideOngoingNotifications,
      privacyMode = privacyNotifications,
      showSilent = showSilentNotifications,
    )
  }
  LaunchedEffect(allApps) {
    if (allApps.isNotEmpty()) NotificationRepository.setAppLookup(allApps)
  }
  LaunchedEffect(notificationGroups.isEmpty()) {
    if (notificationGroups.isEmpty()) notificationsExpanded = false
  }

  // Initialize the first-screen dock with common apps on first run, and drop uninstalled apps.
  LaunchedEffect(allApps) {
    if (allApps.isEmpty()) return@LaunchedEffect
    var packages = dockPackages
    if (!dockConfigured) {
      packages = defaultDockPackages(allApps)
      dockPackages = packages
      prefs.edit().putString("dock_packages", packages.joinToString(",")).apply()
      dockConfigured = true
    } else {
      val valid = packages.filter { pkg -> allApps.any { it.packageName == pkg } }
      if (valid != packages) {
        packages = valid
        dockPackages = valid
        prefs.edit().putString("dock_packages", valid.joinToString(",")).apply()
      }
    }
    val validIcons = dockIcons.filterKeys { pkg -> pkg in packages }
    if (validIcons != dockIcons) {
      dockIcons = validIcons
      prefs.edit().putString("dock_icons", encodeDockIcons(validIcons)).apply()
    }
    if (!prefs.contains("dock_ai_package")) {
      val auto = detectDefaultAiApp(allApps)
      aiPackage = auto?.packageName
      prefs.edit().putString("dock_ai_package", auto?.packageName ?: "").apply()
    } else {
      val cur = aiPackage
      if (cur != null && allApps.none { it.packageName == cur }) {
        aiPackage = null
        prefs.edit().putString("dock_ai_package", "").apply()
      }
    }
  }

  fun updateDockPackages(list: List<String>) {
    val clean = list.distinct().take(4)
    dockPackages = clean
    dockConfigured = true
    prefs.edit().putString("dock_packages", clean.joinToString(",")).apply()
    val keptIcons = dockIcons.filterKeys { it in clean }
    if (keptIcons != dockIcons) {
      dockIcons = keptIcons
      prefs.edit().putString("dock_icons", encodeDockIcons(keptIcons)).apply()
    }
  }

  fun updateDockIcon(pkg: String, iconKey: String) {
    val updated = dockIcons + (pkg to iconKey)
    dockIcons = updated
    prefs.edit().putString("dock_icons", encodeDockIcons(updated)).apply()
  }

  fun updateAiPackage(pkg: String?) {
    aiPackage = pkg
    prefs.edit().putString("dock_ai_package", pkg ?: "").apply()
  }

  // Dynamically discover installed icon packs (Niagara / ADW / GO / Nova style).
  LaunchedEffect(Unit) { iconPacks = discoverIconPacks(context) }

  // Load only the active wallpaper source and skip re-decoding when it has not changed.
  // (Decoding both wallpapers or re-decoding on every resume spikes native bitmap memory.)
  LaunchedEffect(wallpaperTick, canReadWallpaper, wallpaperMode) {
    if (wallpaperMode != MODE_NATIVE) {
      systemWallpaper = null
      systemWallpaperId = -1
      paletteBackdropState.value = null
    } else {
      if (!canReadWallpaper) {
        systemWallpaper = null
        systemWallpaperId = -1
      } else {
        val id =
          withContext(Dispatchers.IO) {
            try {
              WallpaperManager.getInstance(context).getWallpaperId(WallpaperManager.FLAG_SYSTEM)
            } catch (_: Exception) {
              -1
            }
          }
        if (systemWallpaper == null || id != systemWallpaperId) {
          systemWallpaperId = id
          systemWallpaper = withContext(Dispatchers.IO) { loadSystemWallpaper(context) }
        }
      }
      paletteBackdropState.value =
        if (systemWallpaper == null) {
          withContext(Dispatchers.IO) { loadWallpaperPaletteBackdrop(context) }
        } else {
          null
        }
    }
  }

  // Custom cropped wallpaper lives in app-private storage and needs no read permission.
  LaunchedEffect(wallpaperTick, wallpaperMode) {
    if (wallpaperMode != MODE_CUSTOM) {
      customWallpaper = null
      customWallpaperStamp = -1L
    } else {
      val file = customWallpaperFile(context)
      val stamp = if (file.exists()) file.lastModified() * 31L + file.length() else 0L
      if (customWallpaper == null || stamp != customWallpaperStamp) {
        customWallpaperStamp = stamp
        customWallpaper = withContext(Dispatchers.IO) { loadCustomWallpaper(context) }
      }
    }
  }

  // Weather: system provider first, else Open-Meteo with coarse location.
  LaunchedEffect(weatherTick, canLocate) {
    val loaded = withContext(Dispatchers.IO) { loadWeather(context) }
    if (loaded != null) {
      weather = loaded
      saveCachedWeather(prefs, loaded)
    }
  }

  // Refresh weather automatically every 5 minutes.
  LaunchedEffect(Unit) {
    while (true) {
      delay(5 * 60 * 1000L)
      weatherTick++
    }
  }

  // Walk through the permissions step by step instead of firing several dialogs at once.
  LaunchedEffect(Unit) {
    val missing = !canReadWallpaper || !canLocate || !notificationAccess || !postNotificationsGranted
    if (missing) guideOpen = true
  }

  // Refresh live permission state whenever the guide is opened so external changes show immediately.
  LaunchedEffect(guideOpen) {
    if (guideOpen) {
      canReadWallpaper = hasWallpaperPermission(context)
      legacyStorageGranted = isLegacyStorageGranted(context)
      allFilesAccessGranted = isAllFilesAccessGranted(context)
      canLocate = hasLocationPermission(context)
      notificationAccess = MusicRepository.hasAccess(context)
      postNotificationsGranted = hasNotificationPermission(context)
      notificationBadgesEnabled = systemNotificationBadgesEnabled(context)
    }
  }

  fun settleDrawer(open: Boolean, animated: Boolean = true) {
    if (!animated) {
      drawerProgress = if (open) 1f else 0f
      sheetPage = if (open) 1 else 0
      return
    }
    sheetPage = 1
    drawerScope.launch {
      animate(
        initialValue = drawerProgress,
        targetValue = if (open) 1f else 0f,
        animationSpec =
          if (open) {
            spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow)
          } else {
            tween(220)
          },
      ) { value, _ ->
        drawerProgress = value
      }
      if (!open) sheetPage = 0
    }
  }

  // Keep Back on Home when no sheet is open; sheets handle Back themselves.
  BackHandler(enabled = notificationsExpanded) { notificationsExpanded = false }
  BackHandler(enabled = sheetPage == 1) { settleDrawer(false) }
  BackHandler(enabled = sheetPage == 0 && !editorOpen && !settingsOpen && !guideOpen && !notificationsExpanded) {}
  BackHandler(enabled = editorOpen) { editorOpen = false }
  BackHandler(enabled = settingsOpen) { settingsOpen = false }
  BackHandler(enabled = guideOpen) {
    // The guide cannot be dismissed until every permission step is granted.
    if (canReadWallpaper && canLocate && notificationAccess && postNotificationsGranted) {
      prefs.edit().putBoolean("perm_guide_seen", true).apply()
      guideOpen = false
    }
  }

  fun onDefaultClick() {
    val roleManager = context.getSystemService(RoleManager::class.java)
    if (
      roleManager != null &&
        roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
        !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
    ) {
      try {
        requestDefaultLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
      } catch (_: Exception) {
        openHomeSettings(context)
      }
    } else {
      openHomeSettings(context)
    }
  }

  fun selectWallpaperMode(mode: String) {
    wallpaperMode = mode
    prefs.edit().putString("wallpaper_mode", mode).apply()
    if (mode == MODE_NATIVE && !canReadWallpaper) {
      try {
        requestWallpaperPermission.launch(wallpaperPermissions())
      } catch (_: Exception) {}
    }
  }

  fun selectGlassStyle(key: String) {
    glassStyleKey = key
    prefs.edit().putString("glass_style", key).apply()
  }

  fun selectAmbientTheme(key: String) {
    ambientThemeKey = key
    // Choosing a theme preset applies its ambient wallpaper immediately so the
    // changed palette is visible and sampled by the liquid-glass capsules.
    wallpaperMode = MODE_AMBIENT
    prefs.edit().putString("ambient_theme", key).putString("wallpaper_mode", MODE_AMBIENT).apply()
  }

  fun selectIconStyle(key: String) {
    iconStyleKey = key
    prefs.edit().putString("icon_style", key).apply()
    // Monochrome layers are only decoded for mono/Anycons styles; reload when the style changes.
    refreshTick++
  }

  fun selectIconShape(key: String) {
    iconShapeKey = key
    prefs.edit().putString("icon_shape", key).apply()
  }

  val nativeActive = wallpaperMode == MODE_NATIVE
  // Dark system theme always drives the UI; a dark wallpaper also flips the top block to light text.
  val wallpaperDark =
    darkMode ||
      (nativeActive && systemWallpaper?.dark == true) ||
      (nativeActive && systemWallpaper == null && paletteBackdropState.value?.dark == true) ||
      (wallpaperMode == MODE_CUSTOM && customWallpaper?.dark == true)

  // Status bar: dark icons on light surfaces; hide on home when the option is enabled.
  val view = LocalView.current
  val homeChromeVisible = sheetPage == 1 || editorOpen || settingsOpen || guideOpen
  DisposableEffect(wallpaperDark, darkMode, sheetPage, hideStatusBar, editorOpen, settingsOpen, guideOpen, view) {
    val window = (view.context as? Activity)?.window
    val controller = window?.let { WindowCompat.getInsetsController(it, view) }
    val applyBars = {
      if (controller != null) {
        val lightBars =
          if (sheetPage == 1) {
            if (glassMaterial != null) !wallpaperDark else !darkMode
          } else {
            !wallpaperDark
          }
        if (hideStatusBar && !homeChromeVisible) {
          controller.hide(WindowInsetsCompat.Type.statusBars())
        } else {
          controller.show(WindowInsetsCompat.Type.statusBars())
        }
        controller.isAppearanceLightStatusBars = lightBars
        controller.isAppearanceLightNavigationBars = lightBars
      }
    }
    applyBars()
    // Re-apply once the settings dialog window has finished dismissing and focus is back on home.
    val delayed = Runnable { applyBars() }
    view.postDelayed(delayed, 220)
    onDispose { view.removeCallbacks(delayed) }
  }

  val baseTextStyle = LocalTextStyle.current
  CompositionLocalProvider(
    LocalPalette provides palette,
    LocalTextStyle provides baseTextStyle.copy(fontFamily = customFontFamily ?: baseTextStyle.fontFamily),
  ) {
  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val s = maxWidth.value / 412f
    val d: (Float) -> Dp = { v -> (v * s).dp }
    val t: (Float) -> TextUnit = { v -> (v * s).sp }
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val screenWpx = with(density) { maxWidth.toPx() }
    val screenHpx = with(density) { maxHeight.toPx() }
    val statusTopPx = with(density) { WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding().toPx() }
    val navBottomPx = with(density) { WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding().toPx() }
    val dockReserveDp = 102f
    val unitPx = with(density) { d(1f).toPx() }
    val dockTopPx = screenHpx - navBottomPx - 94f * unitPx
    val musicVisible = musicBounds != null
    val stackAnchorTopPx = musicBounds?.top ?: dockTopPx
    val targetStackInsetPx = screenHpx - stackAnchorTopPx + with(density) { d(12f).toPx() }
    val animatedStackInsetPx by
      animateFloatAsState(
        targetValue = targetStackInsetPx,
        animationSpec = tween(durationMillis = 240),
        label = "notificationStackInset",
      )
    val availableAboveMusicPx = stackAnchorTopPx - statusTopPx

    // Clock block snaps: 5 equal vertical bands × left / center / right columns.
    fun snapClockToGrid() {
      if (clockSize.width == 0 || clockSize.height == 0) return
      clockOffset =
        snapClockOffset(
          current = clockOffset,
          clockSize = clockSize,
          screenWpx = screenWpx,
          screenHpx = screenHpx,
          screenScale = s,
          density = density.density,
          statusTopPx = statusTopPx,
          navBottomPx = navBottomPx,
          dockReserveDp = dockReserveDp,
          centered = clockCentered,
        )
      prefs
        .edit()
        .putFloat("pos_clock_x", clockOffset.x)
        .putFloat("pos_clock_y", clockOffset.y)
        .apply()
    }

    fun finishClockDrag() {
      snapClockToGrid()
      draggingComponent = false
      suppressSwipeUntil = SystemClock.uptimeMillis() + 250
    }

    Box(
      modifier =
        Modifier.fillMaxSize().pointerInput(Unit) {
          var total = 0f
          var startedInNotification = false
          var panelExpanded = false
          var draggingDrawer = false
          var drawerCandidate = false
          val openThreshold = 28.dp.toPx()
          val drawerHeightPx = screenHpx * 0.90f
          val drawerOpenThreshold = drawerHeightPx * 0.16f
          fun maybeOpenPanel() {
            if (
              !panelExpanded &&
                !draggingDrawer &&
                !draggingComponent &&
                !startedInNotification &&
                SystemClock.uptimeMillis() >= suppressSwipeUntil &&
                total >= openThreshold &&
                sheetPage == 0 &&
                !editorOpen &&
                !settingsOpen &&
                !guideOpen
            ) {
              panelExpanded = true
              notificationsExpanded = false
              expandNotificationPanel(context)
            }
          }
          detectVerticalDragGestures(
            onDragStart = { offset ->
              total = 0f
              panelExpanded = false
              draggingDrawer = false
              startedInNotification = notificationBounds?.contains(offset) == true
              drawerCandidate =
                !draggingComponent &&
                  !startedInNotification &&
                  SystemClock.uptimeMillis() >= suppressSwipeUntil &&
                  sheetPage == 0 &&
                  !editorOpen &&
                  !settingsOpen &&
                  !guideOpen
            },
            onVerticalDrag = { _, dragAmount ->
              if (!drawerCandidate || draggingComponent || startedInNotification) {
                total = 0f
              } else {
                total += dragAmount
                if (draggingDrawer || total < 0f) {
                  // Drawer follows the finger 1:1 until release.
                  draggingDrawer = true
                  val next = (-total / drawerHeightPx).coerceIn(0f, 1f)
                  if (sheetPage == 0) sheetPage = 1
                  drawerProgress = next
                } else {
                  maybeOpenPanel()
                }
              }
            },
            onDragEnd = {
              if (draggingDrawer) {
                settleDrawer(open = (-total) >= drawerOpenThreshold)
              } else {
                maybeOpenPanel()
              }
            },
            onDragCancel = {
              if (draggingDrawer) settleDrawer(open = false)
            },
          )
        }
        .pointerInput(Unit) {
          detectTapGestures(
            onTap = {
              if (notificationsExpanded) notificationsExpanded = false
            },
            onLongPress = { pos ->
              val onClock = clockBounds?.contains(pos) == true
              val onMusic = musicBounds?.contains(pos) == true
              val onNotification = notificationBounds?.contains(pos) == true
              if (!onClock && !onMusic && !onNotification && sheetPage == 0 && !editorOpen && !settingsOpen) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                notificationsExpanded = false
                settingsOpen = true
              }
            }
          )
        }
    ) {
      // Wallpaper + foreground share one full-screen blur layer so the drawer animation costs a
      // single RenderEffect pass instead of two.
      Box(
        modifier =
          Modifier.fillMaxSize().graphicsLayer {
            val p = drawerProgress
            renderEffect =
              if (p > 0.005f) {
                val radius = 14f * density.density * p
                BlurEffect(radius, radius, TileMode.Clamp)
              } else {
                null
              }
          }
      ) {
      // Backdrop source: pure wallpaper only (no veil/scrim baked in). Glass samples clean colours.
      // Drawn full-screen in every mode so the drawer can blur the whole wallpaper evenly.
      Box(modifier = Modifier.fillMaxSize().layerBackdrop(backdrop)) {
        WallpaperBackdrop(
          mode = wallpaperMode,
          systemWallpaper = systemWallpaper,
          darkMode = darkMode,
          ambientThemeKey = ambientThemeKey,
          customWallpaper = customWallpaper,
          ambientPaletteOverride = dynamicAmbient,
        )
      }
      // Foreground layer scales down as the app drawer opens; blur comes from the parent layer.
      Box(
        modifier =
          Modifier.fillMaxSize().graphicsLayer {
            val p = drawerProgress
            val scale = 1f - 0.08f * p
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0.5f, 0.5f)
          }
      ) {
      // Top-left: date, huge time, weather glass pill (long-press to drag freely)
      Column(
        modifier =
          Modifier.align(if (clockCentered) Alignment.TopCenter else Alignment.TopStart)
            .padding(top = WindowInsets.statusBarsIgnoringVisibility.asPaddingValues().calculateTopPadding())
            .padding(start = if (clockCentered) d(0f) else d(28f), top = d(30f))
            .offset(x = if (clockCentered) d(0f) else d(clockOffset.x), y = d(clockOffset.y))
            .onSizeChanged { clockSize = it }
            .onGloballyPositioned { clockBounds = it.boundsInRoot() }
            .pointerInput(clockSize, screenWpx, screenHpx, s, clockCentered) {
              detectDragGesturesAfterLongPress(
                onDragStart = {
                  haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                  draggingComponent = true
                },
                onDragEnd = { finishClockDrag() },
                onDragCancel = { finishClockDrag() },
                onDrag = { change, dragAmount ->
                  change.consume()
                  val unit = s * density.density
                  val defaultLeft =
                    if (clockCentered) (screenWpx - clockSize.width) / 2f else 28f * unit
                  val defaultTop = statusTopPx + 30f * unit
                  val curX = defaultLeft + if (clockCentered) 0f else clockOffset.x * unit
                  val curY = defaultTop + clockOffset.y * unit
                  val maxX = max(0f, screenWpx - clockSize.width)
                  val maxY =
                    max(statusTopPx, screenHpx - navBottomPx - dockReserveDp * unit - clockSize.height)
                  val nx =
                    if (clockCentered) defaultLeft else (curX + dragAmount.x).coerceIn(0f, maxX)
                  val ny = (curY + dragAmount.y).coerceIn(statusTopPx, maxY)
                  clockOffset =
                    Offset(
                      if (clockCentered) 0f else (nx - defaultLeft) / unit,
                      (ny - defaultTop) / unit,
                    )
                },
              )
            },
        horizontalAlignment = if (clockCentered) Alignment.CenterHorizontally else Alignment.Start,
      ) {
        Text(
          text = clock.date,
          modifier =
            Modifier.clip(RoundedCornerShape(50))
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
              ) { openCalendarApp(context) },
          fontSize = t(14f),
          fontWeight = FontWeight.Medium,
          color = if (wallpaperDark) Color.White.copy(alpha = 0.82f) else P.subInk,
          lineHeight = t(20f),
        )
        Spacer(Modifier.height(d(2f)))
        Text(
          text = clock.time,
          fontSize = t(76f),
          fontWeight = FontWeight.Bold,
          color = if (wallpaperDark) Color.White else P.ink,
          lineHeight = t(84f),
          // Optically align the big digits with the date glyph's left edge.
          modifier =
            Modifier.offset(x = if (clockCentered) d(0f) else d(-2.5f))
              .clip(RoundedCornerShape(50))
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
              ) { openAlarmClock(context) },
        )
        Spacer(Modifier.height(d(4f)))
        WeatherLine(
          weather = weather,
          lightOnDark = wallpaperDark,
          hasLocationPermission = canLocate,
          d = d,
          t = t,
          onClick = {
            if (weather == null) {
              if (!canLocate) {
                try {
                  requestLocationPermission.launch(locationPermission())
                } catch (_: Exception) {}
              } else {
                weatherTick++
              }
            } else {
              openWeatherApp(context)
            }
          },
        )
      }

      // Minimal dock scrim: transparent to 66% dark, keeps icon-only dock readable on any wallpaper.
      Box(
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .fillMaxWidth()
            .height(d(260f))
            .background(
              Brush.verticalGradient(
                listOf(Color.Transparent, Color(0x2E0A1020), Color(0xA80A1020))
              )
            )
      )

      // Bottom cluster: full-screen glass overlay so the music card can be dragged anywhere.
      GlassActionCluster(
        backdrop = backdrop,
        material = glassMaterial,
        darkMode = glassDark,
        d = d,
        t = t,
        initialMusicOffset =
          remember {
            Offset(prefs.getFloat("pos_music_x", 0f), prefs.getFloat("pos_music_y", 0f))
          },
        onMusicOffsetPersist = { off ->
          prefs
            .edit()
            .putFloat("pos_music_x", off.x)
            .putFloat("pos_music_y", off.y)
            .apply()
        },
        onDragStateChange = { dragging ->
          draggingComponent = dragging
          if (!dragging) suppressSwipeUntil = SystemClock.uptimeMillis() + 250
        },
        onMusicBoundsChange = { musicBounds = it },
        bottomReserveDp = dockReserveDp,
      )

      HomeDock(
        slots = dockSlots,
        lightOnDark = wallpaperDark,
        d = d,
        t = t,
        onLaunch = { launchApp(context, it) },
        onLongClick = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          contextMenuApp = it
        },
        onAiClick = {
          val target = aiApp
          if (target != null) {
            launchApp(context, target)
          } else {
            aiPickerAutoOpen = true
            settingsOpen = true
          }
        },
        onAiLongClick = {
          haptic.performHapticFeedback(HapticFeedbackType.LongPress)
          settingsOpen = true
        },
        notificationCounts = dockNotificationCounts,
        showNotificationBadges = dockBadgesEnabled,
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .fillMaxWidth()
            .padding(start = d(20f), end = d(20f), bottom = d(36f)),
      )

      if (notificationGroups.isNotEmpty()) {
        NotificationStack(
          groups = notificationGroups,
          expanded = notificationsExpanded,
          hasMusic = musicVisible,
          availableAbovePx = availableAboveMusicPx,
          backdrop = backdrop,
          material = glassMaterial,
          darkMode = glassDark,
          wallpaperDark = wallpaperDark,
          d = d,
          t = t,
          onExpandChange = { notificationsExpanded = it },
          onOpen = { group -> NotificationRepository.openLatest(context, group) },
          onClearEntry = { group, entry -> NotificationRepository.dismissEntry(group, entry) },
          onClearAll = {
            NotificationRepository.clearAll()
            notificationsExpanded = false
          },
          onBoundsChange = { bounds -> notificationBounds = bounds },
          modifier =
            Modifier.align(Alignment.BottomCenter)
              .offset { IntOffset(0, -animatedStackInsetPx.roundToInt()) },
        )
      }
      }
      }

      // Mask layer: dims the home screen (wallpaper + foreground) as the drawer opens.
      Box(
        modifier =
          Modifier.fillMaxSize()
            .graphicsLayer { alpha = (drawerProgress * 0.32f).coerceIn(0f, 1f) }
            .background(Color.Black)
      )

      if (sheetPage == 1) {
        // Tapping the exposed home area above the drawer closes it.
        Box(
          modifier =
            Modifier.align(Alignment.TopCenter)
              .fillMaxWidth()
              .layout { measurable, constraints ->
                // Read drawerProgress in the layout phase so dragging does not recompose the screen.
                val exposed = (1f - 0.90f * drawerProgress).coerceIn(0.01f, 1f)
                val height = (constraints.maxHeight * exposed).roundToInt().coerceAtLeast(1)
                val placeable = measurable.measure(Constraints.fixed(constraints.maxWidth, height))
                layout(constraints.maxWidth, height) { placeable.place(0, 0) }
              }
              .pointerInput(Unit) { detectTapGestures { settleDrawer(false) } }
        )
        AppDrawerSheet(
          d = d,
          t = t,
          apps = allApps,
          iconStyleKey = iconStyleKey,
          iconShapeKey = iconShapeKey,
          darkMode = glassDark,
          backdrop = backdrop,
          material = glassMaterial,
          onLaunch = { app ->
            drawerProgress = 0f
            sheetPage = 0
            launchApp(context, app)
          },
          onLongPress = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            contextMenuApp = it
          },
          onDragDelta = { dy ->
            val drawerHeightPx = screenHpx.coerceAtLeast(1f) * 0.90f
            drawerProgress = (drawerProgress - dy / drawerHeightPx).coerceIn(0f, 1f)
          },
          onDragEnd = { settleDrawer(open = drawerProgress > 0.65f) },
          onDragCancel = { settleDrawer(open = drawerProgress > 0.65f) },
          modifier =
            Modifier.align(Alignment.BottomCenter)
              .fillMaxWidth()
              .fillMaxHeight(0.90f)
              .graphicsLayer {
                translationY = (1f - drawerProgress) * screenHpx * 0.90f
              },
        )
      }

      if (editorOpen) {
        ThemeEditorScreen(
          d = d,
          t = t,
          darkMode = darkMode,
          themeMode = themeMode,
          ambientThemeKey = ambientThemeKey,
          ambientPalette =
            dynamicAmbient
              ?: if (darkMode) ambientTheme(ambientThemeKey).dark else ambientTheme(ambientThemeKey).light,
          glassStyleKey = glassStyleKey,
          iconStyleKey = iconStyleKey,
          iconShapeKey = iconShapeKey,
          iconPackKey = iconPackKey,
          iconPacks = iconPacks,
          materialYou = materialYou,
          wallpaperMode = wallpaperMode,
          customFontLoaded = customFontFamily != null,
          apps = allApps,
          onClose = { editorOpen = false },
          onSelectThemeMode = onThemeModeChange,
          onSelectAmbientTheme = ::selectAmbientTheme,
          onSelectGlassStyle = ::selectGlassStyle,
          onSelectIconStyle = ::selectIconStyle,
          onSelectIconShape = ::selectIconShape,
          onSelectIconPack = { key ->
            prefs.edit().putString("icon_pack", key).apply()
            iconPackKey = key
            refreshTick++
          },
          onToggleMaterialYou = onMaterialYouChange,
          onSelectWallpaperMode = ::selectWallpaperMode,
          onCustomWallpaperSaved = {
            wallpaperMode = MODE_CUSTOM
            prefs.edit().putString("wallpaper_mode", MODE_CUSTOM).apply()
            wallpaperTick++
          },
          onCustomIconSaved = { refreshTick++ },
          onFontChanged = { customFontFamily = loadCustomFontFamily(context) },
          onThemeImported = {
            reloadThemePrefs()
            onThemeModeChange(prefs.getString("theme_mode", THEME_MODE_SYSTEM) ?: THEME_MODE_SYSTEM)
            onMaterialYouChange(prefs.getBoolean("material_you", false))
            customFontFamily = loadCustomFontFamily(context)
            wallpaperTick++
            refreshTick++
          },
          onOpenSystemWallpaper = {
            editorOpen = false
            openSystemWallpaperPicker(context)
          },
        )
      }

      if (settingsOpen) {
        SettingsSheet(
          d = d,
          t = t,
          isDefault = isDefault,
          onOpenThemeEditor = {
            settingsOpen = false
            editorOpen = true
          },
          onOpenPermissionGuide = {
            settingsOpen = false
            guideOpen = true
          },
          onDefaultClick = ::onDefaultClick,
          onSystemSettings = { openHomeSettings(context) },
          onClose = { settingsOpen = false },
          dockSettings =
            DockSettingsState(
              apps = allApps,
              dockPackages = dockPackages,
              onDockPackagesChange = ::updateDockPackages,
              dockIcons = dockIcons,
              onDockIconChange = ::updateDockIcon,
              aiPackage = aiPackage,
              onAiPackageChange = ::updateAiPackage,
              startAiPicker = aiPickerAutoOpen,
              onAiPickerConsumed = { aiPickerAutoOpen = false },
            ),
          notificationSettings =
            NotificationSettings(
              enabled = notificationsEnabled,
              onEnabledChange = { value ->
                notificationsEnabled = value
                prefs.edit().putBoolean("notif_home_enabled", value).apply()
              },
              dockBadgesEnabled = dockBadgesEnabled,
              onDockBadgesEnabledChange = { value ->
                dockBadgesEnabled = value
                prefs.edit().putBoolean("notif_dock_badge", value).apply()
              },
              hideOngoing = hideOngoingNotifications,
              onHideOngoingChange = { value ->
                hideOngoingNotifications = value
                prefs.edit().putBoolean("notif_hide_ongoing", value).apply()
              },
              privacy = privacyNotifications,
              onPrivacyChange = { value ->
                privacyNotifications = value
                prefs.edit().putBoolean("notif_privacy", value).apply()
              },
              showSilent = showSilentNotifications,
              onShowSilentChange = { value ->
                showSilentNotifications = value
                prefs.edit().putBoolean("notif_show_silent", value).apply()
              },
            ),
          clockCentered = clockCentered,
          onClockCenteredChange = { value ->
            clockCentered = value
            if (value) {
              clockOffset = Offset(0f, clockOffset.y)
              prefs.edit().putBoolean("clock_center", true).putFloat("pos_clock_x", 0f).apply()
            } else {
              prefs.edit().putBoolean("clock_center", false).apply()
            }
          },
          hideStatusBar = hideStatusBar,
          onHideStatusBarChange = { value ->
            hideStatusBar = value
            prefs.edit().putBoolean("hide_status_bar", value).apply()
          },
        )
      }

      if (guideOpen) {
        PermissionGuideScreen(
          d = d,
          t = t,
          steps =
            listOf(
              PermissionStep(
                index = "1",
                title = "壁纸与照片权限",
                description =
                  when {
                    legacyStorageGranted || allFilesAccessGranted ->
                      "已获得壁纸读取权限，可读取系统壁纸，玻璃卡片使用真实壁纸模糊与折射采样。"
                    canReadWallpaper ->
                      "当前为壁纸主色调回退：Android 13+ 系统未授予存储权限（READ_EXTERNAL_STORAGE），无法读取壁纸像素。"
                    else -> "用于读取系统壁纸并给液态玻璃卡片采样；未授权时玻璃会使用壁纸主色调回退。"
                  },
                granted = canReadWallpaper,
                actionLabel = "去授权",
                onAction = {
                  try {
                    requestWallpaperPermission.launch(wallpaperPermissions())
                  } catch (_: Exception) {}
                },
                note =
                  if (!legacyStorageGranted && !allFilesAccessGranted) {
                    "Android 13+ 若系统未弹出存储权限窗口，可点击下方「开启所有文件访问权限」；开启后返回桌面会自动刷新为真实壁纸模糊。"
                  } else {
                    null
                  },
                secondaryLabel =
                  if (!legacyStorageGranted && !allFilesAccessGranted) "开启所有文件访问权限（真实壁纸模糊）" else null,
                onSecondary =
                  if (!legacyStorageGranted && !allFilesAccessGranted) {
                    { openAllFilesAccessSettings(context) }
                  } else {
                    null
                  },
              ),
              PermissionStep(
                index = "2",
                title = "定位权限",
                description = "用于获取所在城市的实时天气；未授权时天气会按缓存或手动刷新显示。",
                granted = canLocate,
                actionLabel = "去授权",
                onAction = {
                  try {
                    requestLocationPermission.launch(locationPermission())
                  } catch (_: Exception) {}
                },
              ),
              PermissionStep(
                index = "3",
                title = "通知使用权与系统通知权限",
                description = "用于读取系统媒体会话与系统通知，在桌面显示音乐卡片和主屏通知胶囊；同时需要允许 Auros Launcher 发送系统通知。",
                granted = notificationAccess && postNotificationsGranted,
                actionLabel = if (!postNotificationsGranted) "开启系统通知权限" else "去开启",
                onAction = {
                  if (!postNotificationsGranted && Build.VERSION.SDK_INT >= 33) {
                    try {
                      requestPostNotificationsPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    } catch (_: Exception) {}
                  } else {
                    MusicRepository.openAccessSettings(context)
                  }
                },
                note =
                  if (notificationAccess && !notificationBadgesEnabled) {
                    "系统通知圆点当前未开启，Dock 上的未读角标可能无法显示，可前往系统设置开启。"
                  } else {
                    null
                  },
                secondaryLabel =
                  if (notificationAccess && !notificationBadgesEnabled) "前往系统通知设置" else null,
                onSecondary =
                  if (notificationAccess && !notificationBadgesEnabled) {
                    { openAppNotificationSettings(context) }
                  } else {
                    null
                  },
              ),
            ),
          onFinish = {
            if (canReadWallpaper && canLocate && notificationAccess && postNotificationsGranted) {
              prefs.edit().putBoolean("perm_guide_seen", true).apply()
              guideOpen = false
            }
          },
        )
      }
    }

    contextMenuApp?.let { app ->
      AppLongPressDialog(
        app = app,
        canUninstall = remember(app.packageName) { isRemovableApp(context, app.packageName) },
        d = d,
        t = t,
        onDismiss = { contextMenuApp = null },
        onAppInfo = {
          contextMenuApp = null
          openAppDetails(context, app.packageName)
        },
        onUninstall = {
          uninstallApp(context, app.packageName)
          contextMenuApp = null
        },
      )
    }
  }
  }
}


