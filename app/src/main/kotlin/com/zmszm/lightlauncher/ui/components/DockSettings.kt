package com.zmszm.lightlauncher.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.zmszm.lightlauncher.config.P
import com.zmszm.lightlauncher.model.AppEntry

@Composable
internal fun DockConfigSection(
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  apps: List<AppEntry>,
  dockPackages: List<String>,
  onDockPackagesChange: (List<String>) -> Unit,
  dockIcons: Map<String, String>,
  onDockIconChange: (String, String) -> Unit,
  aiPackage: String?,
  onAiPackageChange: (String?) -> Unit,
  startAiPicker: Boolean,
  onAiPickerConsumed: () -> Unit,
) {
  val context = LocalContext.current
  var pickerSlot by remember { mutableStateOf<Int?>(null) }
  var aiPickerOpen by remember { mutableStateOf(false) }
  LaunchedEffect(startAiPicker) {
    if (startAiPicker) {
      aiPickerOpen = true
      onAiPickerConsumed()
    }
  }

  fun applySlot(slot: Int, pkg: String?) {
    val slots = MutableList<String?>(4) { dockPackages.getOrNull(it) }
    if (pkg == null) {
      slots[slot] = null
    } else {
      val existing = slots.indexOf(pkg)
      if (existing >= 0 && existing != slot) slots[existing] = slots[slot]
      slots[slot] = pkg
    }
    onDockPackagesChange(slots.filterNotNull().distinct().take(4))
  }

  fun iconFor(app: AppEntry): String =
    dockIcons[app.packageName]?.takeIf { LucideIcons.has(context, it) }
      ?: LucideIcons.autoIconFor(app)

  val aiApp = apps.firstOrNull { it.packageName == aiPackage }

  Column {
    Row(horizontalArrangement = Arrangement.spacedBy(d(8f))) {
      for (slot in 0 until 4) {
        val pkg = dockPackages.getOrNull(slot)
        val app = apps.firstOrNull { it.packageName == pkg }
        val shape = RoundedCornerShape(d(16f))
        Column(
          modifier =
            Modifier.weight(1f)
              .height(d(78f))
              .clip(shape)
              .background(P.actionBg)
              .border(1.dp, P.actionBorder, shape)
              .clickable { pickerSlot = slot }
              .padding(horizontal = d(4f), vertical = d(6f)),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          if (app != null) {
            LucideIcon(
              name = iconFor(app),
              tint = P.ink,
              modifier = Modifier.size(d(22f)),
              stroke = 1.75f,
            )
            Spacer(Modifier.height(d(6f)))
            Text(
              text = app.label,
              fontSize = t(11f),
              fontWeight = FontWeight.Medium,
              color = P.ink,
              lineHeight = t(14f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              textAlign = TextAlign.Center,
            )
          } else {
            Box(
              modifier =
                Modifier.size(d(28f))
                  .clip(CircleShape)
                  .background(P.optionBg)
                  .border(1.dp, P.optionBorder, CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              SvgIcon(PATH_PLUS, P.subInk, Modifier.size(d(15f)), stroke = 2f)
            }
            Spacer(Modifier.height(d(6f)))
            Text(
              text = "选择应用",
              fontSize = t(11f),
              fontWeight = FontWeight.Medium,
              color = P.subInk,
              lineHeight = t(14f),
              maxLines = 1,
            )
          }
        }
      }
    }
    Spacer(Modifier.height(d(6f)))
    Caption(
      d,
      t,
      "最多选择 4 个应用作为首屏导航；首屏内只显示内置 Lucide 线条图标与名称，不显示应用原图标。",
    )

    Spacer(Modifier.height(d(14f)))
    Text(text = "AI 入口（最右侧固定）", fontSize = t(11.5f), fontWeight = FontWeight.SemiBold, color = P.subInk)
    Spacer(Modifier.height(d(8f)))
    val aiShape = RoundedCornerShape(d(16f))
    Row(
      modifier =
        Modifier.fillMaxWidth()
          .clip(aiShape)
          .background(P.actionBg)
          .border(1.dp, P.actionBorder, aiShape)
          .clickable { aiPickerOpen = true }
          .padding(horizontal = d(12f), vertical = d(10f)),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier.size(d(38f))
            .clip(CircleShape)
            .background(P.optionBg)
            .border(1.dp, P.optionBorder, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        LucideIcon(name = "sparkles", tint = P.ink, modifier = Modifier.size(d(20f)), stroke = 1.6f)
      }
      Spacer(Modifier.width(d(12f)))
      Column(modifier = Modifier.weight(1f)) {
        Text(text = "AI 按钮打开", fontSize = t(13f), fontWeight = FontWeight.Medium, color = P.ink, maxLines = 1)
        Spacer(Modifier.height(d(2f)))
        Text(
          text = aiApp?.let { "${it.label} · ${it.packageName}" } ?: "未选择 AI 应用，点击选择",
          fontSize = t(11f),
          color = P.subInk,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(Modifier.width(d(8f)))
      Text(
        text = if (aiApp != null) "更换" else "选择",
        fontSize = t(12f),
        fontWeight = FontWeight.Medium,
        color = P.ink,
      )
    }
  }

  pickerSlot?.let { slot ->
    val current = dockPackages.getOrNull(slot)
    val currentApp = apps.firstOrNull { it.packageName == current }
    AppPickerDialog(
      title = "选择导航应用",
      clearLabel = "清除此位置",
      apps = apps,
      currentPackage = current,
      currentIconKey = currentApp?.let { iconFor(it) },
      onDismiss = { pickerSlot = null },
      onClear = {
        applySlot(slot, null)
        pickerSlot = null
      },
      onPick = { pkg ->
        applySlot(slot, pkg)
        pickerSlot = null
      },
      onPickIcon =
        if (currentApp != null) {
          { icon -> onDockIconChange(currentApp.packageName, icon) }
        } else {
          null
        },
      d = d,
      t = t,
    )
  }

  if (aiPickerOpen) {
    AppPickerDialog(
      title = "选择 AI 应用",
      clearLabel = "清除 AI 应用",
      apps = apps,
      currentPackage = aiPackage,
      currentIconKey = null,
      onDismiss = { aiPickerOpen = false },
      onClear = {
        onAiPackageChange(null)
        aiPickerOpen = false
      },
      onPick = { pkg ->
        onAiPackageChange(pkg)
        aiPickerOpen = false
      },
      onPickIcon = null,
      d = d,
      t = t,
    )
  }
}

@Composable
private fun AppPickerDialog(
  title: String,
  clearLabel: String,
  apps: List<AppEntry>,
  currentPackage: String?,
  currentIconKey: String?,
  onDismiss: () -> Unit,
  onClear: () -> Unit,
  onPick: (String) -> Unit,
  onPickIcon: ((String) -> Unit)?,
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
) {
  var query by remember { mutableStateOf("") }
  var choosingIcon by remember { mutableStateOf(false) }
  val filtered =
    remember(apps, query) {
      val q = query.trim()
      if (q.isEmpty()) apps
      else apps.filter { it.label.contains(q, true) || it.packageName.contains(q, true) }
    }
  Dialog(
    onDismissRequest = onDismiss,
    properties =
      DialogProperties(
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false,
      ),
  ) {
    val view = LocalView.current
    val lightBars = P.sheet.luminance() > 0.5f
    SideEffect {
      val window = (view.parent as? DialogWindowProvider)?.window
      if (window != null) {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, view).apply {
          isAppearanceLightStatusBars = lightBars
          isAppearanceLightNavigationBars = lightBars
        }
      }
    }
    Column(
      modifier =
        Modifier.fillMaxSize()
          .background(P.sheet)
          .statusBarsPadding()
          .navigationBarsPadding()
          .padding(horizontal = d(20f))
          .padding(top = d(10f), bottom = d(8f))
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = if (choosingIcon) "选择图标" else title,
          fontSize = t(22f),
          fontWeight = FontWeight.Bold,
          color = P.ink,
        )
        Spacer(Modifier.weight(1f))
        SheetPill(d, t, if (choosingIcon) "返回" else "取消") {
          if (choosingIcon) choosingIcon = false else onDismiss()
        }
      }
      if (choosingIcon) {
        Spacer(Modifier.height(d(12f)))
        LucideIconPickerContent(
          selected = currentIconKey,
          onSelect = { name ->
            onPickIcon?.invoke(name)
            choosingIcon = false
          },
          d = d,
          t = t,
        )
        return@Column
      }
      Spacer(Modifier.height(d(12f)))
      PickerSearchField(
        value = query,
        onValueChange = { query = it },
        placeholder = "搜索应用",
        d = d,
        t = t,
      )
      if (currentPackage != null && onPickIcon != null) {
        Spacer(Modifier.height(d(10f)))
        val iconShape = RoundedCornerShape(d(14f))
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clip(iconShape)
              .background(P.optionBg)
              .border(1.dp, P.optionBorder, iconShape)
              .clickable { choosingIcon = true }
              .padding(horizontal = d(10f), vertical = d(9f)),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          LucideIcon(
            name = currentIconKey ?: "layout-grid",
            tint = P.ink,
            modifier = Modifier.size(d(20f)),
            stroke = 1.75f,
          )
          Spacer(Modifier.width(d(10f)))
          Column(modifier = Modifier.weight(1f)) {
            Text(text = "显示图标（内置 Lucide）", fontSize = t(11f), color = P.subInk, maxLines = 1)
            Text(
              text = currentIconKey ?: "自动",
              fontSize = t(12.5f),
              fontWeight = FontWeight.Medium,
              color = P.ink,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Text(text = "更换", fontSize = t(12f), fontWeight = FontWeight.Medium, color = P.ink)
        }
      }
      if (currentPackage != null) {
        Spacer(Modifier.height(d(8f)))
        Text(
          text = clearLabel,
          fontSize = t(13f),
          fontWeight = FontWeight.Medium,
          color = Color(0xFFE5484D),
          modifier =
            Modifier.clip(RoundedCornerShape(50))
              .clickable { onClear() }
              .padding(horizontal = d(8f), vertical = d(8f)),
        )
      }
      Spacer(Modifier.height(d(4f)))
      if (filtered.isEmpty()) {
        Box(
          modifier = Modifier.fillMaxWidth().weight(1f),
          contentAlignment = Alignment.Center,
        ) {
          Text(text = "未找到应用", fontSize = t(14f), fontWeight = FontWeight.Medium, color = P.subInk)
        }
      } else {
        LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
          items(filtered, key = { it.packageName + "/" + it.activityName }) { app ->
            AppListRow(
              app = app,
              d = d,
              t = t,
              trailing =
                if (currentPackage == app.packageName) {
                  { Text(text = "当前", fontSize = t(11f), color = P.subInk) }
                } else {
                  null
                },
              onClick = { onPick(app.packageName) },
            )
          }
        }
      }
    }
  }
}

@Composable
internal fun AppListRow(
  app: AppEntry,
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  iconSize: Float = 38f,
  iconCircle: Boolean = false,
  subtitle: String? = app.packageName.takeIf { it != app.label },
  trailing: (@Composable () -> Unit)? = null,
  onClick: () -> Unit,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(d(16f)))
        .clickable { onClick() }
        .padding(horizontal = d(8f), vertical = d(8f)),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    val iconShape = if (iconCircle) CircleShape else RoundedCornerShape(d(11f))
    Image(
      bitmap = app.icon,
      contentDescription = app.label,
      contentScale = ContentScale.Crop,
      modifier = Modifier.size(d(iconSize)).clip(iconShape),
    )
    Spacer(Modifier.width(d(12f)))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = app.label,
        fontSize = t(15f),
        fontWeight = FontWeight.Medium,
        color = P.ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (subtitle != null) {
        Text(
          text = subtitle,
          fontSize = t(10.5f),
          color = P.subInk,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
    trailing?.invoke()
  }
}

@Composable
internal fun PickerSearchField(
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier.fillMaxWidth()
        .height(d(42f))
        .clip(RoundedCornerShape(50))
        .background(P.actionBg)
        .border(1.dp, P.actionBorder, RoundedCornerShape(50))
        .padding(horizontal = d(12f)),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    SvgIcon(PATH_SEARCH, P.subInk, Modifier.size(d(17f)), stroke = 2f)
    Spacer(Modifier.width(d(8f)))
    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
      if (value.isEmpty()) {
        Text(
          text = placeholder,
          fontSize = t(14f),
          fontWeight = FontWeight.Medium,
          color = P.subInk.copy(alpha = 0.75f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        textStyle = TextStyle(color = P.ink, fontSize = t(14f), fontWeight = FontWeight.Medium),
        cursorBrush = SolidColor(P.ink),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = {}),
      )
    }
    if (value.isNotEmpty()) {
      Box(
        modifier =
          Modifier.size(d(26f))
            .clip(RoundedCornerShape(50))
            .clickable { onValueChange("") },
        contentAlignment = Alignment.Center,
      ) {
        SvgIcon(PATH_CLOSE, P.subInk, Modifier.size(d(15f)), stroke = 2.2f)
      }
    }
  }
}

@Composable
private fun ColumnScope.LucideIconPickerContent(
  selected: String?,
  onSelect: (String) -> Unit,
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
) {
  val context = LocalContext.current
  val allNames = remember { LucideIcons.allNames(context) }
  var iconQuery by remember { mutableStateOf("") }
  val filtered =
    remember(allNames, iconQuery) {
      val q = iconQuery.trim()
      if (q.isEmpty()) {
        allNames
      } else {
        allNames
          .mapNotNull { name ->
            val score = LucideIcons.searchScore(name, q)
            if (score > 0) name to score else null
          }
          .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
          .map { it.first }
      }
    }
  PickerSearchField(
    value = iconQuery,
    onValueChange = { iconQuery = it },
    placeholder = "搜索 Lucide 图标（如 电话 / camera）",
    d = d,
    t = t,
  )
  Spacer(Modifier.height(d(10f)))
  if (filtered.isEmpty()) {
    Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
      Text(text = "未找到图标", fontSize = t(14f), fontWeight = FontWeight.Medium, color = P.subInk)
    }
  } else {
    LazyVerticalGrid(
      columns = GridCells.Fixed(5),
      modifier = Modifier.fillMaxWidth().weight(1f),
      horizontalArrangement = Arrangement.spacedBy(d(8f)),
      verticalArrangement = Arrangement.spacedBy(d(8f)),
    ) {
      gridItems(filtered, key = { it }) { name ->
        val isSelected = name == selected
        val tileShape = RoundedCornerShape(d(14f))
        Column(
          modifier =
            Modifier.height(d(66f))
              .clip(tileShape)
              .background(P.actionBg)
              .border(1.dp, if (isSelected) P.selectedBorder else P.actionBorder, tileShape)
              .clickable { onSelect(name) }
              .padding(horizontal = d(3f), vertical = d(5f)),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center,
        ) {
          LucideIcon(
            name = name,
            tint = P.ink,
            modifier = Modifier.size(d(22f)),
            stroke = 1.75f,
          )
          Spacer(Modifier.height(d(5f)))
          Text(
            text = name,
            fontSize = t(8f),
            color = P.subInk,
            lineHeight = t(10f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
          )
        }
      }
    }
  }
}
