@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.zmszm.lightlauncher.ui.components

import android.icu.text.Transliterator
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import com.kyant.backdrop.Backdrop
import com.zmszm.lightlauncher.config.ICON_SHAPE_ROUNDED
import com.zmszm.lightlauncher.config.P
import com.zmszm.lightlauncher.config.glassControlBg
import com.zmszm.lightlauncher.config.glassControlBorder
import com.zmszm.lightlauncher.config.glassInk
import com.zmszm.lightlauncher.config.glassSubInk
import com.zmszm.lightlauncher.model.AppEntry
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch

private val elastrator: Transliterator? by lazy {
  try {
    Transliterator.getInstance("Han-Latin; Latin-ASCII")
  } catch (_: Exception) {
    null
  }
}

private fun letterOf(label: String): Char {
  val first = label.trim().firstOrNull() ?: return '#'
  if (first in 'A'..'Z' || first in 'a'..'z') return first.uppercaseChar()
  val latin = try {
    elastrator?.transliterate(first.toString()).orEmpty()
  } catch (_: Exception) {
    ""
  }
  return latin.firstOrNull { it in 'a'..'z' || it in 'A'..'Z' }?.uppercaseChar() ?: '#'
}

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
  val sections =
    remember(sortedApps) {
      val map = LinkedHashMap<Char, Int>()
      sortedApps.forEachIndexed { index, app ->
        val letter = letterOf(app.label)
        if (!map.containsKey(letter)) map[letter] = index
      }
      map
    }
  val indexLetters =
    remember(sections) {
      buildList {
        addAll('A'..'Z')
        if (sections.containsKey('#')) add('#')
      }
    }
  val scrollState = rememberScrollState()
  val scope = rememberCoroutineScope()
  var activeLetterIndex by remember { mutableIntStateOf(-1) }
  LaunchedEffect(sortedApps) {
    scrollState.scrollTo(0)
    activeLetterIndex = -1
  }
  fun scrollToLetter(index: Int) {
    val letter = indexLetters.getOrNull(index) ?: return
    val appIndex = sections[letter] ?: return
    val row = appIndex / 4
    val topPad = with(density) { d(10f).toPx() }
    val rowStep = with(density) { (d(82f) + d(6f)).toPx() }
    val target = (topPad + row * rowStep).toInt()
    scope.launch { scrollState.scrollTo(target.coerceIn(0, scrollState.maxValue)) }
  }
  val focusManager = LocalFocusManager.current
  val shape = remember(d) { RoundedCornerShape(topStart = d(34f), topEnd = d(34f)) }
  val glassModifier =
    Modifier.fillMaxSize()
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
  Box(modifier = modifier.fillMaxSize().then(glassModifier)) {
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
        val searchShape = remember(d) { RoundedCornerShape(50) }
        val isGlass = material != null
        val searchBg =
          when {
            isGlass -> glassControlBg(darkMode)
            darkMode -> Color(0xFF2B2D33)
            else -> Color(0xFFE7E8EE)
          }
        val searchBase =
          Modifier.fillMaxWidth().height(d(46f)).clip(searchShape).background(searchBg)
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
              onValueChange = { query = it },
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
                  ) { query = "" },
              contentAlignment = Alignment.Center,
            ) {
              SvgIcon(PATH_CLOSE, glassSubInk(darkMode), Modifier.size(d(15f)), stroke = 2.2f)
            }
          }
        }
      }
      Spacer(Modifier.height(d(8f)))
      val activeLetter = activeLetterIndex.takeIf { it >= 0 }?.let { indexLetters.getOrNull(it) }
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
      } else if (activeLetter != null) {
        val matchedApps =
          remember(sortedApps, activeLetter) {
            sortedApps.filter { letterOf(it.label) == activeLetter }
          }
        val letterScrollState = rememberScrollState()
        Column(modifier = Modifier.fillMaxWidth().weight(1f)) {
          Text(
            text = activeLetter.toString(),
            fontSize = t(28f),
            fontWeight = FontWeight.Bold,
            color = glassInk(darkMode).copy(alpha = 0.88f),
            modifier = Modifier.fillMaxWidth().padding(top = d(10f), bottom = d(6f)),
            textAlign = TextAlign.Center,
          )
          if (matchedApps.isNotEmpty()) {
            AppGridCanvas(
              d = d,
              t = t,
              apps = matchedApps,
              iconStyleKey = iconStyleKey,
              iconShapeKey = iconShapeKey,
              darkMode = darkMode,
              scrollState = letterScrollState,
              onLaunch = onLaunch,
              onLongPress = onLongPress,
              modifier = Modifier.fillMaxWidth().weight(1f).padding(end = d(18f)),
            )
          }
        }
      } else {
        Box(
          modifier = Modifier.fillMaxWidth().weight(1f).padding(end = d(18f)),
        ) {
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
    if (sortedApps.isNotEmpty()) {
      AlphabetIndex(
        letters = indexLetters,
        activeIndex = activeLetterIndex,
        darkMode = darkMode,
        d = d,
        t = t,
        onActiveChange = { index ->
          activeLetterIndex = index
          if (index >= 0) scrollToLetter(index)
        },
        modifier =
          Modifier.align(Alignment.CenterEnd)
            .padding(end = d(10f))
            .width(d(28f))
            .height(d(430f)),
      )
    }
  }
}

@Composable
private fun AlphabetIndex(
  letters: List<Char>,
  activeIndex: Int,
  darkMode: Boolean,
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  onActiveChange: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val infinite = rememberInfiniteTransition(label = "alphabetWave")
  val phase by
    infinite.animateFloat(
      initialValue = 0f,
      targetValue = (2 * PI).toFloat(),
      animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
      label = "alphabetWavePhase",
    )
  val textMeasurer = rememberTextMeasurer()
  val density = LocalDensity.current
  val activeColor = glassInk(darkMode)
  val waveAmp = with(density) { d(6f).toPx() }
  Box(
    modifier =
      modifier.pointerInput(letters) {
        awaitEachGesture {
          val down = awaitFirstDown()
          fun update(y: Float) {
            val h = size.height.toFloat().coerceAtLeast(1f)
            val idx = ((y / h) * letters.size).toInt().coerceIn(0, letters.lastIndex)
            onActiveChange(idx)
          }
          update(down.position.y)
          var pressed = true
          while (pressed) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
            if (change == null) {
              pressed = false
            } else {
              update(change.position.y)
              change.consume()
              if (!change.pressed) pressed = false
            }
          }
          onActiveChange(-1)
        }
      }
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val spacing = size.height / letters.size
      letters.forEachIndexed { i, letter ->
        val isActive = i == activeIndex
        val dist = if (activeIndex >= 0) abs(i - activeIndex) else 99
        val wave = if (activeIndex >= 0) (1f - dist / 4f).coerceIn(0f, 1f) else 0f
        val waveX = if (wave > 0f) sin(phase + i * 0.75f) * waveAmp * wave else 0f
        val alpha =
          when {
            isActive -> 1f
            activeIndex < 0 -> 0.55f
            dist <= 3 -> 0.85f
            else -> 0.35f
          }
        val layout =
          textMeasurer.measure(
            letter.toString(),
            style =
              TextStyle(
                color = activeColor.copy(alpha = alpha),
                fontSize = if (isActive) t(12.5f) else t(10f),
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
              ),
          )
        val cx = size.width / 2f + waveX
        val cy = spacing * (i + 0.5f)
        drawText(
          textLayoutResult = layout,
          topLeft = Offset(cx - layout.size.width / 2f, cy - layout.size.height / 2f),
        )
      }
    }
  }
}

/**
 * Draws the whole app grid in a single [Canvas] instead of ~30 composable tiles.
 * This removes per-tile composition / semantics / ripple overhead on the first frame,
 * so the native sheet slide-in animation stays smooth.
 */
@Composable
private fun AppGridCanvas(
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  apps: List<AppEntry>,
  iconStyleKey: String,
  iconShapeKey: String,
  darkMode: Boolean,
  scrollState: ScrollState,
  onLaunch: (AppEntry) -> Unit,
  onLongPress: (AppEntry) -> Unit,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val rows = (apps.size + 3) / 4

  val padTop = d(10f)
  val padBottom = d(16f)
  val gap = d(4f)
  val rowHeight = d(82f)
  val rowGap = d(6f)
  val cellWidth = d(90f)
  val totalHeight = padTop + rowHeight * rows + rowGap * (rows - 1).coerceAtLeast(0) + padBottom

  val labelSize = t(11f)
  val palette = P
  val ink = glassInk(darkMode)
  val actionBg = ink.copy(alpha = 0.10f)
  val textMeasurer = rememberTextMeasurer()
  val labelLayouts =
    remember(apps, cellWidth, labelSize, ink, density) {
      val style =
        TextStyle(
          color = ink,
          fontSize = labelSize,
          fontWeight = FontWeight.Medium,
          textAlign = TextAlign.Center,
        )
      val maxWidth = with(density) { cellWidth.roundToPx() }.coerceAtLeast(1)
      apps.map { app ->
        textMeasurer.measure(
          text = app.label,
          style = style,
          overflow = TextOverflow.Ellipsis,
          softWrap = false,
          maxLines = 1,
          constraints = Constraints(maxWidth = maxWidth),
        )
      }
    }

  var pressedIndex by remember { mutableIntStateOf(-1) }

  Box(modifier = modifier.clipToBounds()) {
    Canvas(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(scrollState)
          .height(totalHeight)
          .pointerInput(apps) {
            fun indexAt(pos: Offset): Int? {
              val topPad = padTop.toPx()
              val rowStep = (rowHeight + rowGap).toPx()
              val rowHeightPx = rowHeight.toPx()
              val y = pos.y - topPad
              if (y < 0f) return null
              val row = (y / rowStep).toInt()
              if (row >= rows) return null
              if (y - row * rowStep > rowHeightPx) return null
              val gapPx = gap.toPx()
              val cw = (size.width - gapPx * 3f) / 4f
              if (pos.x < 0f || pos.x > size.width) return null
              val col = (pos.x / (cw + gapPx)).toInt().coerceIn(0, 3)
              val within = pos.x - col * (cw + gapPx)
              if (within > cw) return null
              return (row * 4 + col).takeIf { it < apps.size }
            }

            detectTapGestures(
              onPress = { pos ->
                pressedIndex = indexAt(pos) ?: -1
                try {
                  tryAwaitRelease()
                } finally {
                  pressedIndex = -1
                }
              },
              onTap = { pos -> indexAt(pos)?.let { onLaunch(apps[it]) } },
              onLongPress = { pos -> indexAt(pos)?.let { onLongPress(apps[it]) } },
            )
          }
    ) {
      val gapPx = gap.toPx()
      val cw = (size.width - gapPx * 3f) / 4f
      val iconSize = d(50f).toPx()
      val iconRadius = iconSize / 2f
      val tilePad = d(6f).toPx()
      val labelGap = d(5f).toPx()
      val rowStep = (rowHeight + rowGap).toPx()
      val topPad = padTop.toPx()
      val tileCorner = CornerRadius(d(18f).toPx())

      apps.forEachIndexed { index, app ->
        val row = index / 4
        val col = index % 4
        val left = col * (cw + gapPx)
        val top = topPad + row * rowStep

        if (pressedIndex == index) {
          drawRoundRect(
            color = actionBg,
            topLeft = Offset(left, top),
            size = Size(cw, rowHeight.toPx()),
            cornerRadius = tileCorner,
          )
        }

        val cx = left + cw / 2f
        val iconLeft = cx - iconRadius
        val iconTop = top + tilePad
        val iconCenter = Offset(cx, iconTop + iconRadius)
        val rounded = iconShapeKey == ICON_SHAPE_ROUNDED
        val iconCorner = CornerRadius(iconSize * 0.30f)
        val visual = iconVisual(app, iconStyleKey, palette, darkMode)

        // Only monochrome / Anycons icons need a tinted tile behind the glyph;
        // full-color icons render with no background at all.
        if (visual.monochrome) {
          if (rounded) {
            drawRoundRect(
              color = visual.bg,
              topLeft = Offset(iconLeft, iconTop),
              size = Size(iconSize, iconSize),
              cornerRadius = iconCorner,
            )
          } else {
            drawCircle(color = visual.bg, radius = iconRadius, center = iconCenter)
          }
        }

        val iconClip =
          Path().apply {
            if (rounded) {
              addRoundRect(
                RoundRect(iconLeft, iconTop, iconLeft + iconSize, iconTop + iconSize, iconCorner)
              )
            } else {
              addOval(Rect(iconLeft, iconTop, iconLeft + iconSize, iconTop + iconSize))
            }
          }
        val mono = if (visual.monochrome) app.monochrome else null
        clipPath(iconClip) {
          if (mono != null) {
            drawImage(
              image = mono,
              dstOffset = IntOffset(iconLeft.roundToInt(), iconTop.roundToInt()),
              dstSize = IntSize(iconSize.roundToInt(), iconSize.roundToInt()),
              filterQuality = FilterQuality.Low,
              colorFilter = ColorFilter.tint(visual.tint),
            )
          } else {
            drawImage(
              image = app.icon,
              dstOffset = IntOffset(iconLeft.roundToInt(), iconTop.roundToInt()),
              dstSize = IntSize(iconSize.roundToInt(), iconSize.roundToInt()),
              filterQuality = FilterQuality.Low,
            )
          }
        }
        val layout = labelLayouts[index]
        val labelTop = iconTop + iconSize + labelGap
        val labelLeft = left + (cw - layout.size.width) / 2f
        drawText(textLayoutResult = layout, topLeft = Offset(labelLeft, labelTop))
      }
    }
  }
}
