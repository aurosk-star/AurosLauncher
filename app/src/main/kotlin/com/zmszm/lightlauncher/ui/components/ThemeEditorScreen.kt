package com.zmszm.lightlauncher.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.zmszm.lightlauncher.config.AmbientPalette
import com.zmszm.lightlauncher.config.GlassStyleItems
import com.zmszm.lightlauncher.config.ICON_SHAPE_ROUNDED
import com.zmszm.lightlauncher.config.ICON_SOURCE_DEFAULT
import com.zmszm.lightlauncher.config.ICON_SOURCE_SYSTEM
import com.zmszm.lightlauncher.config.ICON_STYLE_ANYCONS
import com.zmszm.lightlauncher.config.ICON_STYLE_MONO
import com.zmszm.lightlauncher.config.MODE_AMBIENT
import com.zmszm.lightlauncher.config.MODE_CUSTOM
import com.zmszm.lightlauncher.config.MODE_NATIVE
import com.zmszm.lightlauncher.config.P
import com.zmszm.lightlauncher.data.IconPackInfo
import com.zmszm.lightlauncher.data.ThemeShareState
import com.zmszm.lightlauncher.data.clearCustomFont
import com.zmszm.lightlauncher.data.decodeScaledFromUri
import com.zmszm.lightlauncher.data.deleteCustomIcon
import com.zmszm.lightlauncher.data.exportThemeJson
import com.zmszm.lightlauncher.data.hasCustomIcon
import com.zmszm.lightlauncher.data.hasCustomWallpaper
import com.zmszm.lightlauncher.data.importThemeJson
import com.zmszm.lightlauncher.data.saveCroppedWallpaper
import com.zmszm.lightlauncher.data.saveCustomFont
import com.zmszm.lightlauncher.data.saveCustomIcon
import com.zmszm.lightlauncher.model.AppEntry
import kotlin.math.max
import kotlin.math.roundToInt

private val EditorWallpaperChoices =
  listOf(
    ChoiceItem(MODE_NATIVE, "系统原生"),
    ChoiceItem(MODE_AMBIENT, "氛围玻璃"),
    ChoiceItem(MODE_CUSTOM, "自定义"),
  )

@Composable
internal fun ThemeEditorScreen(
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  darkMode: Boolean,
  themeMode: String,
  ambientThemeKey: String,
  ambientPalette: AmbientPalette,
  glassStyleKey: String,
  iconStyleKey: String,
  iconShapeKey: String,
  iconPackKey: String,
  iconPacks: List<IconPackInfo>,
  materialYou: Boolean,
  wallpaperMode: String,
  customFontLoaded: Boolean,
  apps: List<AppEntry>,
  onClose: () -> Unit,
  onSelectThemeMode: (String) -> Unit,
  onSelectAmbientTheme: (String) -> Unit,
  onSelectGlassStyle: (String) -> Unit,
  onSelectIconStyle: (String) -> Unit,
  onSelectIconShape: (String) -> Unit,
  onSelectIconPack: (String) -> Unit,
  onToggleMaterialYou: (Boolean) -> Unit,
  onSelectWallpaperMode: (String) -> Unit,
  onCustomWallpaperSaved: () -> Unit,
  onCustomIconSaved: () -> Unit,
  onFontChanged: () -> Unit,
  onThemeImported: () -> Unit,
  onOpenSystemWallpaper: () -> Unit,
) {
  val context = LocalContext.current
  var cropBitmap by remember { mutableStateOf<Bitmap?>(null) }
  var showAppPicker by remember { mutableStateOf(false) }
  var pendingIconApp by remember { mutableStateOf<AppEntry?>(null) }
  var iconRevision by remember { mutableIntStateOf(0) }
  var message by remember { mutableStateOf<String?>(null) }

  val wallpaperPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        val bmp = decodeScaledFromUri(context, uri, 2048)
        if (bmp != null) {
          cropBitmap?.recycle()
          cropBitmap = bmp
        } else {
          message = "图片读取失败，请换一张图片"
        }
      }
    }

  val iconPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      val app = pendingIconApp
      pendingIconApp = null
      if (uri != null && app != null) {
        val bmp = decodeScaledFromUri(context, uri, 640)
        if (bmp != null && saveCustomIcon(context, app.packageName, app.activityName, bmp)) {
          iconRevision++
          onCustomIconSaved()
          message = "已更新「${app.label}」的自定义图标"
        } else {
          message = "自定义图标保存失败"
        }
      }
    }

  val fontPicker =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        if (saveCustomFont(context, uri)) {
          onFontChanged()
          message = "已应用自定义字体"
        } else {
          message = "字体文件无法加载，请选择有效的 TTF / OTF 字体"
        }
      }
    }

  val exportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
      if (uri != null) {
        val ok =
          try {
            val json =
              exportThemeJson(
                context,
                ThemeShareState(
                  themeMode = themeMode,
                  ambientThemeKey = ambientThemeKey,
                  glassStyleKey = glassStyleKey,
                  iconStyleKey = iconStyleKey,
                  iconShapeKey = iconShapeKey,
                  materialYou = materialYou,
                  wallpaperMode = wallpaperMode,
                  customFont = customFontLoaded,
                ),
              )
            context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            true
          } catch (_: Exception) {
            false
          }
        message = if (ok) "主题文件已导出" else "主题导出失败"
      }
    }

  val importLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        val json = try {
          context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        } catch (_: Exception) {
          null
        }
        if (json != null && importThemeJson(context, json)) {
          iconRevision++
          onThemeImported()
          message = "主题已导入并应用"
        } else {
          message = "不是有效的轻桌面主题文件"
        }
      }
    }

  val bmpForCrop = cropBitmap
  if (bmpForCrop != null) {
    WallpaperCropScreen(
      bitmap = bmpForCrop,
      d = d,
      t = t,
      onCancel = {
        cropBitmap?.recycle()
        cropBitmap = null
      },
      onApply = { zoom, offsetXFraction, offsetYFraction, viewportAspect ->
        val ok = saveCroppedWallpaper(context, bmpForCrop, zoom, offsetXFraction, offsetYFraction, viewportAspect)
        if (ok) {
          bmpForCrop.recycle()
          cropBitmap = null
          onCustomWallpaperSaved()
          message = "已保存自定义裁剪壁纸"
        } else {
          message = "壁纸裁剪保存失败"
        }
      },
    )
    return
  }

  Box(modifier = Modifier.fillMaxSize().background(P.sheet)) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .statusBarsPadding()
          .navigationBarsPadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = d(20f))
          .padding(top = d(6f), bottom = d(30f))
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = "主题编辑器", fontSize = t(22f), fontWeight = FontWeight.Bold, color = P.ink)
        Spacer(Modifier.weight(1f))
        SheetPill(d, t, "完成", onClose)
      }
      Spacer(Modifier.height(d(10f)))

      ThemePreviewCard(
        d = d,
        t = t,
        darkMode = darkMode,
        ambientPalette = ambientPalette,
        glassStyleKey = glassStyleKey,
        iconStyleKey = iconStyleKey,
        iconShapeKey = iconShapeKey,
        apps = apps,
      )
      message?.let { msg ->
        Spacer(Modifier.height(d(6f)))
        Text(text = msg, fontSize = t(11f), color = P.subInk)
      }

      Spacer(Modifier.height(d(16f)))
      SectionLabel(d, t, "外观模式")
      Spacer(Modifier.height(d(6f)))
      SegmentedSelector(d, t, ThemeModeChoices, themeMode, onSelectThemeMode)

      Spacer(Modifier.height(d(10f)))
      ToggleRow(
        d = d,
        t = t,
        title = "Material You 动态取色",
        subtitle = "面板与氛围壁纸跟随当前壁纸取色（Android 12+）",
        checked = materialYou,
        onToggle = { onToggleMaterialYou(!materialYou) },
      )

      Spacer(Modifier.height(d(14f)))
      SectionLabel(d, t, "主题配色")
      Spacer(Modifier.height(d(6f)))
      AmbientThemeSelector(d, t, ambientThemeKey, onSelectAmbientTheme)

      Spacer(Modifier.height(d(14f)))
      SectionLabel(d, t, "玻璃样式")
      Spacer(Modifier.height(d(6f)))
      GlassStyleSelector(d, t, glassStyleKey, onSelectGlassStyle)

      // ---------------- 壁纸与裁剪 ----------------
      Spacer(Modifier.height(d(20f)))
      Text(text = "壁纸与裁剪", fontSize = t(12f), fontWeight = FontWeight.SemiBold, color = P.subInk)
      Spacer(Modifier.height(d(8f)))
      SegmentedSelector(
        d = d,
        t = t,
        items = EditorWallpaperChoices,
        selectedKey = wallpaperMode,
        onSelect = { key ->
          if (key == MODE_CUSTOM && !hasCustomWallpaper(context)) {
            wallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          } else {
            onSelectWallpaperMode(key)
          }
        },
      )
      Spacer(Modifier.height(d(8f)))
      SheetAction(
        d = d,
        t = t,
        label = if (hasCustomWallpaper(context)) "更换自定义壁纸（裁剪）" else "选择图片并裁剪壁纸",
        filled = false,
        onClick = {
          wallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
      )
      Spacer(Modifier.height(d(8f)))
      SheetAction(d = d, t = t, label = "更换系统原生壁纸", filled = false, onClick = onOpenSystemWallpaper)
      Spacer(Modifier.height(d(5f)))
      Caption(
        d,
        t,
        "自定义壁纸支持拖动平移与双指缩放，保存为竖屏 1080 宽裁剪图并按封面比例铺满。",
      )

      // ---------------- 图标 ----------------
      Spacer(Modifier.height(d(20f)))
      Text(text = "图标包 / Anycons", fontSize = t(12f), fontWeight = FontWeight.SemiBold, color = P.subInk)
      Spacer(Modifier.height(d(8f)))
      SegmentedSelector(d, t, IconStyleChoices, iconStyleKey, onSelectIconStyle)
      Spacer(Modifier.height(d(5f)))
      Caption(
        d,
        t,
        when (iconStyleKey) {
          ICON_STYLE_MONO -> "单色图标：优先使用系统单色图层并着色，缺少单色资源的应用回退原图标。"
          ICON_STYLE_ANYCONS -> "Anycons 风格：单色图标配柔和彩色底，按应用包名分配配色；缺单色资源时回退原图标。"
          else -> "原色图标：显示应用自带彩色图标。"
        },
      )
      Spacer(Modifier.height(d(10f)))
      SectionLabel(d, t, "图标形状")
      Spacer(Modifier.height(d(6f)))
      SegmentedSelector(d, t, IconShapeChoices, iconShapeKey, onSelectIconShape)

      Spacer(Modifier.height(d(12f)))
      SectionLabel(d, t, "图标来源 / 动态图标包")
      Spacer(Modifier.height(d(6f)))
      WallpaperOption(
        d = d,
        t = t,
        title = "跟随 ColorOS 系统图标风格",
        subtitle = "直接调用系统 UX 图标接口，跟随系统设置里的图标风格",
        selected = iconPackKey == ICON_SOURCE_SYSTEM,
        onClick = { onSelectIconPack(ICON_SOURCE_SYSTEM) },
      )
      Spacer(Modifier.height(d(6f)))
      WallpaperOption(
        d = d,
        t = t,
        title = "应用原图标",
        subtitle = "使用应用自带图标，不做系统风格转换",
        selected = iconPackKey == ICON_SOURCE_DEFAULT,
        onClick = { onSelectIconPack(ICON_SOURCE_DEFAULT) },
      )
      if (iconPacks.isNotEmpty()) {
        Spacer(Modifier.height(d(6f)))
        iconPacks.forEach { pack ->
          WallpaperOption(
            d = d,
            t = t,
            title = pack.label,
            subtitle = "图标包 · ${pack.pkg}",
            selected = iconPackKey == pack.pkg,
            onClick = { onSelectIconPack(pack.pkg) },
          )
          Spacer(Modifier.height(d(6f)))
        }
      }
      Spacer(Modifier.height(d(4f)))
      Caption(
        d,
        t,
        if (iconPacks.isEmpty()) "未发现已安装的图标包（支持 ADW / GO / Nova 等格式），安装后会自动出现在这里。"
        else "已动态发现 ${iconPacks.size} 个图标包；通过 appfilter.xml 匹配应用，未匹配的应用回退原图标。",
      )

      Spacer(Modifier.height(d(12f)))
      val customCount =
        remember(apps, iconRevision) { apps.count { hasCustomIcon(context, it.packageName, it.activityName) } }
      SheetAction(
        d = d,
        t = t,
        label = if (customCount > 0) "自定义应用图标（已设置 $customCount 个）" else "自定义应用图标",
        filled = false,
        onClick = { showAppPicker = true },
      )
      Spacer(Modifier.height(d(5f)))
      Caption(d, t, "为单个应用选择图片，自动居中裁切为 168×168；可随时重置。")

      // ---------------- 字体 ----------------
      Spacer(Modifier.height(d(20f)))
      Text(text = "字体", fontSize = t(12f), fontWeight = FontWeight.SemiBold, color = P.subInk)
      Spacer(Modifier.height(d(8f)))
      if (customFontLoaded) {
        Row(horizontalArrangement = Arrangement.spacedBy(d(8f))) {
          SheetAction(
            d = d,
            t = t,
            label = "更换字体",
            filled = false,
            modifier = Modifier.weight(1f),
            onClick = { fontPicker.launch(arrayOf("*/*")) },
          )
          SheetAction(
            d = d,
            t = t,
            label = "恢复系统字体",
            filled = false,
            modifier = Modifier.weight(1f),
            onClick = {
              clearCustomFont(context)
              onFontChanged()
              message = "已恢复系统字体"
            },
          )
        }
        Spacer(Modifier.height(d(5f)))
        Caption(d, t, "正在使用自定义字体，时钟、日期、抽屉标签与面板文字会同步应用。")
      } else {
        SheetAction(
          d = d,
          t = t,
          label = "选择自定义字体（TTF / OTF）",
          filled = false,
          onClick = { fontPicker.launch(arrayOf("*/*")) },
        )
        Spacer(Modifier.height(d(5f)))
        Caption(d, t, "默认使用系统字体；导入字体仅保存在本机应用私有目录。")
      }

      // ---------------- 主题分享 ----------------
      Spacer(Modifier.height(d(20f)))
      Text(text = "主题分享", fontSize = t(12f), fontWeight = FontWeight.SemiBold, color = P.subInk)
      Spacer(Modifier.height(d(8f)))
      Row(horizontalArrangement = Arrangement.spacedBy(d(8f))) {
        SheetAction(
          d = d,
          t = t,
          label = "导出主题",
          filled = false,
          modifier = Modifier.weight(1f),
          onClick = { exportLauncher.launch("lightlauncher-theme.json") },
        )
        SheetAction(
          d = d,
          t = t,
          label = "导入主题",
          filled = false,
          modifier = Modifier.weight(1f),
          onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) },
        )
      }
      Spacer(Modifier.height(d(5f)))
      Caption(
        d,
        t,
        "导出的主题 JSON 包含外观、主题配色、玻璃样式、图标风格/形状、Material You、自定义壁纸与字体（Base64 内嵌），仅在本机文件间传输。",
      )
    }

    if (showAppPicker) {
      AppPickerOverlay(
        d = d,
        t = t,
        apps = apps,
        iconRevision = iconRevision,
        onDismiss = { showAppPicker = false },
        onPick = { app ->
          showAppPicker = false
          pendingIconApp = app
          iconPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onReset = { app ->
          deleteCustomIcon(context, app.packageName, app.activityName)
          iconRevision++
          onCustomIconSaved()
          message = "已重置「${app.label}」的图标"
        },
      )
    }
  }
}

@Composable
private fun ThemePreviewCard(
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  darkMode: Boolean,
  ambientPalette: AmbientPalette,
  glassStyleKey: String,
  iconStyleKey: String,
  iconShapeKey: String,
  apps: List<AppEntry>,
) {
  val palette = P
  val shape = RoundedCornerShape(d(26f))
  val ink = if (darkMode) Color.White else Color(0xFF17181C)
  val glassLabel = GlassStyleItems.firstOrNull { it.key == glassStyleKey }?.label ?: "标准"
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .height(d(210f))
        .clip(shape)
        .background(
          Brush.linearGradient(
            listOf(
              ambientPalette.top,
              ambientPalette.glowTop,
              ambientPalette.glowLeft,
              ambientPalette.glowRight,
            )
          )
        )
        .border(1.dp, palette.optionBorder, shape)
        .padding(d(16f))
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      Text(
        text = "12月18日 · 星期五",
        fontSize = t(11f),
        color = ink.copy(alpha = 0.82f),
        lineHeight = t(15f),
      )
      Text(
        text = "02:33",
        fontSize = t(42f),
        fontWeight = FontWeight.Bold,
        color = ink,
        lineHeight = t(46f),
      )
      Text(
        text = "咸阳市 · 阴 0°",
        fontSize = t(11f),
        color = ink.copy(alpha = 0.86f),
        lineHeight = t(15f),
      )
      Spacer(Modifier.weight(1f))
      Row(verticalAlignment = Alignment.CenterVertically) {
        apps.take(4).forEach { app ->
          val visual = iconVisual(app, iconStyleKey, palette, darkMode)
          val iconShape = if (iconShapeKey == ICON_SHAPE_ROUNDED) RoundedCornerShape(d(13f)) else CircleShape
          Box(
            modifier =
              Modifier.size(d(36f))
                .clip(iconShape)
                .background(visual.bg)
                .border(1.dp, visual.border, iconShape),
            contentAlignment = Alignment.Center,
          ) {
            val mono = if (visual.monochrome) app.monochrome else null
            if (mono != null) {
              Image(
                bitmap = mono,
                contentDescription = app.label,
                modifier = Modifier.fillMaxSize().padding(d(5f)),
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(visual.tint),
              )
            } else {
              Image(
                bitmap = app.icon,
                contentDescription = app.label,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
              )
            }
          }
          Spacer(Modifier.width(d(8f)))
        }
        Spacer(Modifier.weight(1f))
      }
      Spacer(Modifier.height(d(10f)))
      val pillShape = RoundedCornerShape(d(17f))
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .height(d(34f))
            .clip(pillShape)
            .background(palette.pillBg)
            .border(1.dp, palette.pillBorder, pillShape)
            .padding(horizontal = d(12f)),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "问 AI：今天做什么？",
          fontSize = t(12f),
          fontWeight = FontWeight.Medium,
          color = palette.ink,
          modifier = Modifier.weight(1f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(text = "${glassLabel}玻璃", fontSize = t(10f), color = palette.subInk, maxLines = 1)
      }
    }
  }
}

@Composable
private fun AppPickerOverlay(
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  apps: List<AppEntry>,
  iconRevision: Int,
  onDismiss: () -> Unit,
  onPick: (AppEntry) -> Unit,
  onReset: (AppEntry) -> Unit,
) {
  val context = LocalContext.current
  Box(modifier = Modifier.fillMaxSize().background(P.sheet).statusBarsPadding().navigationBarsPadding()) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = d(20f), vertical = d(8f))) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = "自定义应用图标", fontSize = t(20f), fontWeight = FontWeight.Bold, color = P.ink)
        Spacer(Modifier.weight(1f))
        SheetPill(d, t, "返回", onDismiss)
      }
      Spacer(Modifier.height(d(4f)))
      Text(
        text = "点击应用为其选择新图标；已自定义的应用可单独重置。",
        fontSize = t(11f),
        color = P.subInk,
        lineHeight = t(15f),
      )
      Spacer(Modifier.height(d(8f)))
      Column(modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())) {
        apps.forEach { app ->
          val customized = remember(app, iconRevision) { hasCustomIcon(context, app.packageName, app.activityName) }
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(d(16f)))
                .clickable { onPick(app) }
                .padding(horizontal = d(6f), vertical = d(6f)),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Image(
              bitmap = app.icon,
              contentDescription = app.label,
              modifier = Modifier.size(d(40f)).clip(CircleShape),
              contentScale = ContentScale.Crop,
            )
            Spacer(Modifier.width(d(12f)))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = app.label,
                fontSize = t(13f),
                fontWeight = FontWeight.Medium,
                color = P.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = if (customized) "已自定义图标" else app.packageName,
                fontSize = t(10f),
                color = P.subInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            if (customized) {
              Text(
                text = "重置",
                fontSize = t(12f),
                fontWeight = FontWeight.Medium,
                color = P.ink,
                modifier =
                  Modifier.clip(RoundedCornerShape(d(14f)))
                    .clickable { onReset(app) }
                    .padding(horizontal = d(10f), vertical = d(6f)),
              )
            } else {
              Text(text = "选择", fontSize = t(12f), color = P.subInk)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun WallpaperCropScreen(
  bitmap: Bitmap,
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  onCancel: () -> Unit,
  onApply: (zoom: Float, offsetXFraction: Float, offsetYFraction: Float, viewportAspect: Float) -> Unit,
) {
  val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
  var zoom by remember { mutableFloatStateOf(1f) }
  var offset by remember { mutableStateOf(Offset.Zero) }
  var viewportSize by remember { mutableStateOf(IntSize.Zero) }

  fun baseScaleFor(width: Int, height: Int): Float =
    if (width <= 0 || height <= 0) 1f
    else max(width / bitmap.width.toFloat(), height / bitmap.height.toFloat())

  fun clampOffset(next: Offset, nextZoom: Float, width: Int, height: Int): Offset {
    if (width <= 0 || height <= 0) return Offset.Zero
    val scale = baseScaleFor(width, height) * nextZoom
    val maxX = ((bitmap.width * scale - width) / 2f).coerceAtLeast(0f)
    val maxY = ((bitmap.height * scale - height) / 2f).coerceAtLeast(0f)
    return Offset(next.x.coerceIn(-maxX, maxX), next.y.coerceIn(-maxY, maxY))
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(Color.Black)
        .onSizeChanged { viewportSize = it }
  ) {
    Canvas(
      modifier =
        Modifier.fillMaxSize().pointerInput(bitmap) {
          detectTransformGestures { _, pan, zoomChange, _ ->
            val nextZoom = (zoom * zoomChange).coerceIn(1f, 4f)
            zoom = nextZoom
            offset = clampOffset(offset + pan, nextZoom, viewportSize.width, viewportSize.height)
          }
        }
    ) {
      val base = baseScaleFor(size.width.toInt(), size.height.toInt())
      val scale = base * zoom
      val dw = bitmap.width * scale
      val dh = bitmap.height * scale
      val left = (size.width - dw) / 2f + offset.x
      val top = (size.height - dh) / 2f + offset.y
      drawImage(
        image = imageBitmap,
        dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
        dstSize = IntSize(dw.roundToInt().coerceAtLeast(1), dh.roundToInt().coerceAtLeast(1)),
        filterQuality = FilterQuality.High,
      )
      // Subtle inner frame to indicate the crop viewport (actual crop is the whole viewport).
      drawRoundRect(
        color = Color.White.copy(alpha = 0.22f),
        style = Stroke(width = 1.5.dp.toPx()),
      )
    }

    Row(
      modifier =
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = d(16f), vertical = d(10f)),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(text = "裁剪壁纸", fontSize = t(16f), fontWeight = FontWeight.Bold, color = Color.White)
      Spacer(Modifier.weight(1f))
      val pill = RoundedCornerShape(d(18f))
      Box(
        modifier =
          Modifier.clip(pill).background(Color.Black.copy(alpha = 0.45f)).clickable { onCancel() }
            .padding(horizontal = d(14f), vertical = d(8f))
      ) {
        Text(text = "取消", fontSize = t(13f), color = Color.White)
      }
      Spacer(Modifier.width(d(8f)))
      Box(
        modifier =
          Modifier.clip(pill).background(Color.White.copy(alpha = 0.92f)).clickable {
            val vw = viewportSize.width
            val vh = viewportSize.height
            if (vw > 0 && vh > 0) {
              onApply(
                zoom,
                offset.x / vw,
                offset.y / vh,
                vh.toFloat() / vw.toFloat(),
              )
            }
          }.padding(horizontal = d(16f), vertical = d(8f))
      ) {
        Text(text = "完成", fontSize = t(13f), fontWeight = FontWeight.Medium, color = Color(0xFF17181C))
      }
    }
    Text(
      text = "拖动平移 · 双指缩放",
      fontSize = t(12f),
      color = Color.White.copy(alpha = 0.82f),
      modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = d(20f)),
    )
  }
}
