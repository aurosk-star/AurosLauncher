package com.zmszm.lightlauncher.ui.components

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.zmszm.lightlauncher.model.AppEntry

/**
 * Bundled Lucide icon pack (lucide-static, ISC license).
 * All icon path data lives in assets/lucide_icons.txt as `name|pathData` lines; it is parsed once
 * on demand so the launcher does not pay the cost until the dock icon picker / dock icons need it.
 */
internal object LucideIcons {
  private var loaded = false
  private val paths = HashMap<String, String>()
  private val names = ArrayList<String>()

  @Synchronized
  fun ensureLoaded(context: Context): List<String> {
    if (!loaded) {
      try {
        context.applicationContext.assets.open("lucide_icons.txt").bufferedReader().useLines { lines ->
          lines.forEach { line ->
            val idx = line.indexOf('|')
            if (idx > 0) {
              val name = line.substring(0, idx)
              names.add(name)
              paths[name] = line.substring(idx + 1)
            }
          }
        }
      } catch (_: Exception) {
        // Keep empty list if the asset is missing; callers fall back to a default glyph.
      }
      loaded = true
    }
    return names
  }

  fun allNames(context: Context): List<String> = ensureLoaded(context)

  fun path(context: Context, name: String): String? {
    ensureLoaded(context)
    return paths[name]
  }

  fun has(context: Context, name: String): Boolean = path(context, name) != null

  /** Default dock icon suggestion based on app label / package keywords. */
  fun autoIconFor(app: AppEntry): String {
    val label = app.label
    val pkg = app.packageName.lowercase()
    for (rule in IconRules) {
      if (rule.labels.any { label.contains(it) }) return rule.icon
    }
    for (rule in IconRules) {
      if (rule.packageHints.any { pkg.contains(it) } && IconPackageExcludes.none { pkg.contains(it) }) {
        return rule.icon
      }
    }
    return "layout-grid"
  }

  /** Search aliases so Chinese keywords can also find English Lucide icon names. */
  fun searchScore(name: String, query: String): Int {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return 1
    val n = name.lowercase()
    if (n == q) return 100
    if (n.startsWith(q)) return 80
    if (n.contains(q)) return 60
    val aliases = SearchAliases[q]
    if (aliases != null && aliases.any { n == it || n.contains(it) }) return 50
    return 0
  }

  private val SearchAliases =
    mapOf(
      "电话" to listOf("phone", "call"),
      "电话本" to listOf("contacts", "book-user"),
      "信息" to listOf("message", "sms"),
      "短信" to listOf("message", "sms"),
      "浏览器" to listOf("globe", "compass", "chrome"),
      "相机" to listOf("camera"),
      "拍照" to listOf("camera"),
      "设置" to listOf("settings", "sliders"),
      "相册" to listOf("image", "images", "photo"),
      "照片" to listOf("image", "images", "photo"),
      "音乐" to listOf("music"),
      "时钟" to listOf("clock", "timer"),
      "闹钟" to listOf("alarm-clock", "clock"),
      "邮件" to listOf("mail", "inbox"),
      "邮箱" to listOf("mail", "inbox"),
      "地图" to listOf("map", "navigation"),
      "日历" to listOf("calendar"),
      "便签" to listOf("notebook", "sticky-note", "notes"),
      "笔记" to listOf("notebook", "pen-line"),
      "天气" to listOf("cloud-sun", "sun", "cloud"),
      "计算器" to listOf("calculator"),
      "文件" to listOf("folder", "file"),
      "视频" to listOf("clapperboard", "video", "play"),
      "搜索" to listOf("search", "scan"),
      "微信" to listOf("message-circle", "message-square"),
      "支付宝" to listOf("wallet"),
      "AI" to listOf("sparkles", "bot", "brain"),
      "智能" to listOf("sparkles", "bot"),
    )
}

@Composable
internal fun LucideIcon(
  name: String,
  tint: Color,
  modifier: Modifier = Modifier,
  stroke: Float = 1.75f,
) {
  val context = LocalContext.current
  val path = remember(name) { LucideIcons.path(context, name) }
  if (path != null) {
    SvgIcon(path, tint, modifier, stroke = stroke)
  }
}

private data class IconRule(val labels: List<String>, val packageHints: List<String>, val icon: String)

private val IconPackageExcludes =
  listOf("manager", "cleaner", "assistant", "security", "guard", "housekeeper", "launcher", "theme", "market")

private val IconRules =
  listOf(
    IconRule(listOf("电话", "拨号"), listOf("dialer", "contacts", "telecom", "phone"), "phone"),
    IconRule(listOf("信息", "短信"), listOf("mms", "messaging", "sms", "message"), "message-square"),
    IconRule(listOf("微信", "WeChat"), listOf("tencent.mm", "wechat", "weixin"), "message-circle"),
    IconRule(listOf("浏览器"), listOf("browser"), "globe"),
    IconRule(listOf("相机", "拍照"), listOf("camera"), "camera"),
    IconRule(listOf("设置"), listOf("settings"), "settings"),
    IconRule(listOf("相册", "照片", "图库"), listOf("gallery", "photos", "album"), "images"),
    IconRule(listOf("音乐", "网易云", "QQ音乐", "酷狗"), listOf("music", "cloudmusic", "netease", "kugou"), "music"),
    IconRule(listOf("时钟", "闹钟", "时间"), listOf("clock", "alarm"), "clock"),
    IconRule(listOf("邮件", "邮箱", "电子邮件"), listOf("mail", "email", "gmail"), "mail"),
    IconRule(listOf("地图", "导航"), listOf("map", "amap", "baidumap", "maps"), "map"),
    IconRule(listOf("日历", "日程"), listOf("calendar", "schedule"), "calendar-days"),
    IconRule(listOf("便签", "笔记", "备忘录"), listOf("note", "memo", "keep"), "notebook-text"),
    IconRule(listOf("天气"), listOf("weather"), "cloud-sun"),
    IconRule(listOf("计算器"), listOf("calculator"), "calculator"),
    IconRule(listOf("文件", "文件管理"), listOf("file", "documents", "files"), "folder"),
    IconRule(listOf("视频", "播放器"), listOf("video", "player", "youtube", "bilibili"), "clapperboard"),
    IconRule(listOf("搜索", "浏览器搜索"), listOf("search"), "search"),
    IconRule(listOf("支付宝"), listOf("alipay"), "wallet"),
    IconRule(listOf("应用商店", "软件商店", "商城"), listOf("store", "market", "appstore"), "store"),
    IconRule(listOf("联系人", "通讯录"), listOf("contacts", "contact"), "book-user"),
    IconRule(listOf("录音", "录音机"), listOf("recorder", "record"), "mic"),
    IconRule(listOf("文件管理"), listOf("filemanager"), "folder-open"),
    IconRule(listOf("翻译"), listOf("translate"), "languages"),
    IconRule(listOf("健康", "运动"), listOf("health", "fitness", "sport"), "heart-pulse"),
    IconRule(listOf("钱包", "支付"), listOf("wallet", "pay"), "wallet"),
    IconRule(listOf("阅读", "小说", "图书"), listOf("reader", "novel"), "book-open"),
    IconRule(listOf("游戏"), listOf("game"), "gamepad-2"),
  )
