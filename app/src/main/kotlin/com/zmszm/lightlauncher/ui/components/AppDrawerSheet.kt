package com.zmszm.lightlauncher.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.zmszm.lightlauncher.config.glassControlBg
import com.zmszm.lightlauncher.config.glassControlBorder
import com.zmszm.lightlauncher.config.glassInk
import com.zmszm.lightlauncher.config.glassSubInk
import com.zmszm.lightlauncher.model.AppEntry
import com.zmszm.lightlauncher.util.letterOf
import kotlin.math.roundToInt

private const val MATCHED_LIMIT = 25

@Composable
internal fun AppDrawerSheet(
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  apps: List<AppEntry>,
  iconStyleKey: String,
  iconShapeKey: String,
  darkMode: Boolean,
  backdrop: Backdrop,
  material: GlassParams?,
  onLaunch: (AppEntry) -> Unit,
  onLongPress: (AppEntry) -> Unit,
  onDragDelta: (Float) -> Unit,
  onDragEnd: () -> Unit,
  onDragCancel: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var query by remember { mutableStateOf("") }
  val filteredApps =
    remember(apps, query) {
      val q = query.trim()
      if (q.isEmpty()) {
        apps
      } else {
        apps.filter {
          it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true)
        }
      }
    }
  val density = LocalDensity.current
  val sortedApps =
    remember(filteredApps) {
      filteredApps
        .map { letterOf(it.label) to it }
        .sortedWith(compareBy({ it.first }, { it.second.label.lowercase() }))
        .map { it.second }
    }
  val indexLetters =
    remember(sortedApps) {
      buildList {
        addAll('A'..'Z')
        if (sortedApps.any { letterOf(it.label) == '#' }) add('#')
      }
    }
  val scrollState = rememberScrollState()
  val currentSortedApps by rememberUpdatedState(sortedApps)
  val currentIndexLetters by rememberUpdatedState(indexLetters)
  val currentOnLaunch by rememberUpdatedState(onLaunch)
  var activeLetterIndex by remember { mutableIntStateOf(-1) }
  var hoveredGridIndex by remember { mutableIntStateOf(-1) }
  var rootSize by remember { mutableStateOf(IntSize.Zero) }
  var rootOrigin by remember { mutableStateOf(Offset.Zero) }
  var gridOrigin by remember { mutableStateOf(Offset.Zero) }
  var gridSize by remember { mutableStateOf(IntSize.Zero) }
  LaunchedEffect(sortedApps) {
    scrollState.scrollTo(0)
    activeLetterIndex = -1
    hoveredGridIndex = -1
  }
  val focusManager = LocalFocusManager.current
  val activeLetter = activeLetterIndex.takeIf { it >= 0 }?.let { indexLetters.getOrNull(it) }
  val matchedApps =
    remember(sortedApps, activeLetter) {
      if (activeLetter == null) {
        emptyList()
      } else {
        sortedApps.filter { letterOf(it.label) == activeLetter }.take(MATCHED_LIMIT)
      }
    }

  val indexEndPadding = d(10f)
  val indexWidth = d(28f)
  val indexHeightDp = d(430f)
  val indexWpx = with(density) { indexWidth.toPx() }
  val indexEndPaddingPx = with(density) { indexEndPadding.toPx() }
  val indexHeightPx = with(density) { indexHeightDp.toPx() }
  val indexTopPx = ((rootSize.height - indexHeightPx) / 2f).coerceAtLeast(0f)

  val matchedRows = (matchedApps.size + MatchedPanelMetrics.COLUMNS - 1) / MatchedPanelMetrics.COLUMNS
  val panel = MatchedPanelMetrics(rows = matchedRows, d = d, density = density)
  val panelOffset =
    panel.placement(
      gridWidthPx = gridSize.width.toFloat(),
      gridHeightPx = gridSize.height.toFloat(),
      letterCenterY =
        indexTopPx + (activeLetterIndex.coerceAtLeast(0) + 0.5f) * indexHeightPx / indexLetters.size,
      gridTopRootPx = gridOrigin.y - rootOrigin.y,
    )

  BackHandler(enabled = activeLetterIndex >= 0) {
    activeLetterIndex = -1
    hoveredGridIndex = -1
  }

  val shape = RoundedCornerShape(topStart = d(34f), topEnd = d(34f))
  Box(
    modifier =
      modifier
        .fillMaxSize()
        .onSizeChanged { rootSize = it }
        .onGloballyPositioned { rootOrigin = it.positionInRoot() }
        .then(
          glassSurface(
            backdrop = backdrop,
            material = material,
            darkMode = darkMode,
            shape = shape,
            d = d,
            shadowRadius = 24f,
            shadowOffsetY = 6f,
          )
        )
        .pointerInput(Unit) {
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val extraPx = with(density) { d(12f).toPx() }
            val indexLeft = rootSize.width - indexEndPaddingPx - indexWpx
            val indexTop = ((rootSize.height - indexHeightPx) / 2f).coerceAtLeast(0f)
            fun letterAt(y: Float): Int {
              val letters = currentIndexLetters
              if (letters.isEmpty()) return -1
              return (((y - indexTop) / indexHeightPx) * letters.size)
                .toInt()
                .coerceIn(0, letters.lastIndex)
            }
            fun matchedAppsNow(): List<AppEntry> {
              val letter = currentIndexLetters.getOrNull(activeLetterIndex) ?: return emptyList()
              return currentSortedApps.filter { letterOf(it.label) == letter }.take(MATCHED_LIMIT)
            }
            // Panel geometry and hit testing live in MatchedPanelMetrics so both stay in sync.
            fun livePanel(): MatchedPanelMetrics? {
              if (activeLetterIndex < 0 || matchedAppsNow().isEmpty()) return null
              val gridW = gridSize.width.toFloat()
              val gridH = gridSize.height.toFloat()
              if (gridW <= 0f || gridH <= 0f) return null
              val rows = (matchedAppsNow().size + MatchedPanelMetrics.COLUMNS - 1) / MatchedPanelMetrics.COLUMNS
              return MatchedPanelMetrics(rows = rows, d = d, density = density)
            }
            fun matchedPanelTopLeft(): Offset {
              val metrics = livePanel() ?: return Offset.Zero
              val letterCenter =
                indexTop + (activeLetterIndex + 0.5f) * indexHeightPx / currentIndexLetters.size
              val offset =
                metrics.placement(
                  gridWidthPx = gridSize.width.toFloat(),
                  gridHeightPx = gridSize.height.toFloat(),
                  letterCenterY = letterCenter,
                  gridTopRootPx = gridOrigin.y - rootOrigin.y,
                )
              // Pointer positions are local to the sheet root, so convert the window-space grid
              // origin back into root coordinates before adding the grid-relative panel offset.
              return Offset(
                gridOrigin.x - rootOrigin.x + offset.x,
                gridOrigin.y - rootOrigin.y + offset.y,
              )
            }
            fun hitMatched(x: Float, y: Float): Int? {
              val metrics = livePanel() ?: return null
              val topLeft = matchedPanelTopLeft()
              return metrics.hitTest(x, y, topLeft.x, topLeft.y)
            }
            val inIndex =
              down.position.x >= indexLeft - extraPx &&
                down.position.x <= rootSize.width + extraPx &&
                down.position.y >= indexTop - extraPx &&
                down.position.y <= indexTop + indexHeightPx + extraPx
            if (!inIndex) {
              if (activeLetterIndex >= 0) {
                val hit = hitMatched(down.position.x, down.position.y)
                if (hit != null) {
                  down.consume()
                  var active = true
                  while (active) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    change.consume()
                    if (!change.pressed) active = false
                  }
                  val matched = matchedAppsNow()
                  activeLetterIndex = -1
                  hoveredGridIndex = -1
                  if (hit in matched.indices) currentOnLaunch(matched[hit])
                } else {
                  activeLetterIndex = -1
                  hoveredGridIndex = -1
                }
              }
              return@awaitEachGesture
            }
            down.consume()
            activeLetterIndex = letterAt(down.position.y)
            hoveredGridIndex = -1
            var active = true
            while (active) {
              val event = awaitPointerEvent()
              val change = event.changes.firstOrNull { it.id == down.id } ?: break
              val pos = change.position
              if (pos.x >= indexLeft - extraPx) {
                val idx = letterAt(pos.y)
                if (idx != activeLetterIndex) {
                  activeLetterIndex = idx
                  hoveredGridIndex = -1
                }
              } else {
                val hit = hitMatched(pos.x, pos.y) ?: -1
                if (hit != hoveredGridIndex) hoveredGridIndex = hit
              }
              change.consume()
              if (!change.pressed) active = false
            }
            val hovered = hoveredGridIndex
            val matched = matchedAppsNow()
            hoveredGridIndex = -1
            if (hovered in matched.indices) {
              activeLetterIndex = -1
              currentOnLaunch(matched[hovered])
            }
          }
        }
  ) {
    Column(
      modifier =
        Modifier.fillMaxSize()
          .navigationBarsPadding()
          .padding(horizontal = d(20f))
          .padding(top = d(10f), bottom = d(14f))
    ) {
      // Drag handle + search bar area: drag down follows the finger to close the drawer.
      Column(
        modifier =
          Modifier.fillMaxWidth().pointerInput(Unit) {
            detectVerticalDragGestures(
              onVerticalDrag = { _, dragAmount -> onDragDelta(dragAmount) },
              onDragEnd = { onDragEnd() },
              onDragCancel = { onDragCancel() },
            )
          }
      ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
          Box(
            modifier =
              Modifier.width(d(42f))
                .height(d(4f))
                .clip(RoundedCornerShape(50))
                .background(glassInk(darkMode).copy(alpha = 0.32f))
          )
        }
        Spacer(Modifier.height(d(14f)))
        SearchField(
          query = query,
          onQueryChange = { query = it },
          isGlass = material != null,
          darkMode = darkMode,
          d = d,
          t = t,
          focusManager = focusManager,
        )
      }
      Spacer(Modifier.height(d(8f)))
      if (sortedApps.isEmpty()) {
        Box(
          modifier = Modifier.fillMaxWidth().weight(1f),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "未找到应用",
            fontSize = t(14f),
            fontWeight = FontWeight.Medium,
            color = glassSubInk(darkMode),
          )
        }
      } else {
        Box(
          modifier =
            Modifier.fillMaxWidth().weight(1f).padding(end = d(18f))
              .onSizeChanged { gridSize = it }
              .onGloballyPositioned { gridOrigin = it.positionInRoot() },
        ) {
          if (activeLetter != null) {
            if (gridSize.width > 0 && gridSize.height > 0) {
              MatchedLetterGrid(
                letter = activeLetter,
                apps = matchedApps,
                metrics = panel,
                hoveredIndex = hoveredGridIndex,
                iconStyleKey = iconStyleKey,
                iconShapeKey = iconShapeKey,
                darkMode = darkMode,
                d = d,
                t = t,
                modifier =
                  Modifier.offset {
                      IntOffset(panelOffset.x.roundToInt(), panelOffset.y.roundToInt())
                    }
                    .width(panel.panelW)
                    .height(panel.panelH),
              )
            }
          } else {
            AppGridCanvas(
              d = d,
              t = t,
              apps = sortedApps,
              iconStyleKey = iconStyleKey,
              iconShapeKey = iconShapeKey,
              darkMode = darkMode,
              scrollState = scrollState,
              onLaunch = onLaunch,
              onLongPress = onLongPress,
              modifier = Modifier.fillMaxSize(),
            )
          }
        }
      }
    }

    if (sortedApps.isNotEmpty()) {
      AlphabetIndex(
        letters = indexLetters,
        activeIndex = activeLetterIndex,
        darkMode = darkMode,
        d = d,
        t = t,
        modifier =
          Modifier.align(Alignment.CenterEnd)
            .padding(end = indexEndPadding)
            .width(indexWidth)
            .height(indexHeightDp),
      )
    }
  }
}

/** Rounded search pill: solid theme colours in solid mode, bordered glass control in glass mode. */
@Composable
private fun SearchField(
  query: String,
  onQueryChange: (String) -> Unit,
  isGlass: Boolean,
  darkMode: Boolean,
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  focusManager: androidx.compose.ui.focus.FocusManager,
) {
  val searchShape = RoundedCornerShape(50)
  val searchBg =
    when {
      isGlass -> glassControlBg(darkMode)
      darkMode -> Color(0xFF2B2D33)
      else -> Color(0xFFE7E8EE)
    }
  val searchBase = Modifier.fillMaxWidth().height(d(46f)).clip(searchShape).background(searchBg)
  Row(
    modifier =
      (if (isGlass) searchBase.border(1.dp, glassControlBorder(darkMode), searchShape) else searchBase)
        .padding(horizontal = d(16f)),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    SvgIcon(PATH_SEARCH, glassInk(darkMode).copy(alpha = 0.72f), Modifier.size(d(18f)), stroke = 2.2f)
    Spacer(Modifier.width(d(10f)))
    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
      if (query.isEmpty()) {
        Text(
          text = "搜索应用",
          fontSize = t(14f),
          fontWeight = FontWeight.Medium,
          color = glassInk(darkMode).copy(alpha = 0.58f),
          maxLines = 1,
        )
      }
      BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        textStyle =
          TextStyle(color = glassInk(darkMode), fontSize = t(14f), fontWeight = FontWeight.Medium),
        cursorBrush = SolidColor(glassInk(darkMode)),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
      )
    }
    if (query.isNotEmpty()) {
      Box(
        modifier =
          Modifier.size(d(28f))
            .clip(RoundedCornerShape(50))
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
            ) { onQueryChange("") },
        contentAlignment = Alignment.Center,
      ) {
        SvgIcon(PATH_CLOSE, glassSubInk(darkMode), Modifier.size(d(15f)), stroke = 2.2f)
      }
    }
  }
}
