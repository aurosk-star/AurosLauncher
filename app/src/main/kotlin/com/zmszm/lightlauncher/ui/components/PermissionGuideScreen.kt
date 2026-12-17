package com.zmszm.lightlauncher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.zmszm.lightlauncher.config.P

internal data class PermissionStep(
  val index: String,
  val title: String,
  val description: String,
  val granted: Boolean,
  val actionLabel: String,
  val onAction: () -> Unit,
  val note: String? = null,
  val secondaryLabel: String? = null,
  val onSecondary: (() -> Unit)? = null,
)

private val GrantedGreen = Color(0xFF34C759)

@Composable
internal fun PermissionGuideScreen(
  d: (Float) -> Dp,
  t: (Float) -> TextUnit,
  steps: List<PermissionStep>,
  onSkip: () -> Unit,
  onFinish: () -> Unit,
) {
  val doneCount = steps.count { it.granted }
  Column(
    modifier =
      Modifier.fillMaxSize()
        .background(P.sheet)
        .statusBarsPadding()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = d(20f))
        .padding(top = d(10f), bottom = d(24f))
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(text = "权限引导", fontSize = t(22f), fontWeight = FontWeight.Bold, color = P.ink)
      Spacer(Modifier.weight(1f))
      SheetPill(d, t, "跳过", onSkip)
    }
    Spacer(Modifier.height(d(8f)))
    Text(
      text = "按步骤完成以下授权，轻桌面可以正常显示壁纸玻璃、天气和音乐卡片。已完成 $doneCount / ${steps.size}",
      fontSize = t(12f),
      color = P.subInk,
      lineHeight = t(17f),
    )
    Spacer(Modifier.height(d(16f)))
    steps.forEachIndexed { index, step ->
      PermissionStepCard(d, t, step)
      if (index != steps.lastIndex) Spacer(Modifier.height(d(10f)))
    }
    Spacer(Modifier.height(d(18f)))
    SheetAction(
      d = d,
      t = t,
      label = if (doneCount == steps.size) "完成" else "完成并进入桌面",
      filled = true,
      onClick = onFinish,
    )
  }
}

@Composable
private fun PermissionStepCard(d: (Float) -> Dp, t: (Float) -> TextUnit, step: PermissionStep) {
  val shape = RoundedCornerShape(d(20f))
  Column(
    modifier =
      Modifier.fillMaxWidth()
        .clip(shape)
        .background(P.optionBg)
        .border(1.2.dp, if (step.granted) P.selectedBorder else P.optionBorder, shape)
        .padding(horizontal = d(14f), vertical = d(12f))
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(
        modifier =
          Modifier.size(d(26f))
            .clip(CircleShape)
            .background(if (step.granted) GrantedGreen else P.actionBg)
            .border(1.dp, if (step.granted) Color.Transparent else P.actionBorder, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        if (step.granted) {
          SvgIcon(PATH_CHECK, Color.White, Modifier.size(d(13f)), stroke = 2.6f)
        } else {
          Text(
            text = step.index,
            fontSize = t(11.5f),
            fontWeight = FontWeight.SemiBold,
            color = P.ink,
          )
        }
      }
      Spacer(Modifier.width(d(10f)))
      Text(
        text = step.title,
        fontSize = t(14f),
        fontWeight = FontWeight.SemiBold,
        color = P.ink,
        modifier = Modifier.weight(1f),
      )
      Text(
        text = if (step.granted) "已授权" else "未授权",
        fontSize = t(11f),
        fontWeight = FontWeight.Medium,
        color = if (step.granted) GrantedGreen else P.subInk,
      )
    }
    Spacer(Modifier.height(d(6f)))
    Text(text = step.description, fontSize = t(11.5f), color = P.subInk, lineHeight = t(16f))
    if (step.note != null) {
      Spacer(Modifier.height(d(4f)))
      Text(text = step.note, fontSize = t(11f), color = P.subInk.copy(alpha = 0.86f), lineHeight = t(15f))
    }
    if (!step.granted) {
      Spacer(Modifier.height(d(10f)))
      SheetAction(
        d = d,
        t = t,
        label = step.actionLabel,
        filled = true,
        onClick = step.onAction,
      )
      if (step.secondaryLabel != null && step.onSecondary != null) {
        Spacer(Modifier.height(d(6f)))
        SheetAction(
          d = d,
          t = t,
          label = step.secondaryLabel,
          filled = false,
          onClick = step.onSecondary,
        )
      }
    }
  }
}
