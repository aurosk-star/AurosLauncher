package com.zmszm.lightlauncher.data

import com.zmszm.lightlauncher.model.AppEntry

internal fun parseDockPackages(raw: String?): List<String> =
  raw?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() }?.distinct()?.take(4) ?: emptyList()

internal fun parseDockIcons(raw: String?): Map<String, String> {
  if (raw.isNullOrBlank()) return emptyMap()
  val out = LinkedHashMap<String, String>()
  raw.split(';').forEach { entry ->
    val idx = entry.indexOf('=')
    if (idx > 0) {
      val pkg = entry.substring(0, idx).trim()
      val icon = entry.substring(idx + 1).trim()
      if (pkg.isNotEmpty() && icon.isNotEmpty()) out[pkg] = icon
    }
  }
  return out
}

internal fun encodeDockIcons(map: Map<String, String>): String =
  map.entries.joinToString(";") { "${it.key}=${it.value}" }

private val AiAppLabelKeywords =
  listOf(
    "豆包",
    "deepseek",
    "chatgpt",
    "kimi",
    "通义",
    "文心一言",
    "腾讯元宝",
    "gemini",
    "claude",
    "copilot",
    "doubao",
    "智谱清言",
    "讯飞星火",
    "perplexity",
  )

private val AiPackageHints =
  listOf(
    "doubao",
    "deepseek",
    "chatgpt",
    "openai",
    "moonshot",
    "kimi",
    "tongyi",
    "qwen",
    "ernie",
    "yiyan",
    "yuanbao",
    "gemini",
    "anthropic",
    "claude",
    "copilot",
    "perplexity",
    "xinghuo",
    "iflytek",
    "chatglm",
    "zhipu",
    "mistral",
  )

internal fun detectDefaultAiApp(apps: List<AppEntry>): AppEntry? =
  apps.firstOrNull { a -> AiAppLabelKeywords.any { a.label.contains(it, ignoreCase = true) } }
    ?: apps.firstOrNull { a ->
      val pkg = a.packageName.lowercase()
      AiPackageHints.any { pkg.contains(it) }
    }

private data class DockHint(val labels: List<String>, val packageHints: List<String>)

private val DockHints =
  listOf(
    DockHint(listOf("电话"), listOf("dialer", "contacts", "phone")),
    DockHint(listOf("信息", "短信"), listOf("mms", "messaging", "sms")),
    DockHint(listOf("浏览器"), listOf("browser")),
    DockHint(listOf("相机"), listOf("camera")),
    DockHint(listOf("设置"), listOf("settings")),
    DockHint(listOf("相册", "照片"), listOf("gallery", "photos")),
    DockHint(listOf("时钟", "闹钟"), listOf("clock")),
  )

private val DockPackageExcludes =
  listOf("manager", "cleaner", "assistant", "security", "guard", "housekeeper", "launcher", "theme", "store", "market")

internal fun defaultDockPackages(apps: List<AppEntry>): List<String> {
  val out = ArrayList<String>()
  for (hint in DockHints) {
    val app =
      apps.firstOrNull { a -> hint.labels.any { a.label.contains(it) } }
        ?: apps.firstOrNull { a ->
          val pkg = a.packageName.lowercase()
          hint.packageHints.any { pkg.contains(it) } &&
            DockPackageExcludes.none { pkg.contains(it) }
        }
        ?: continue
    if (app.packageName !in out) out.add(app.packageName)
    if (out.size >= 4) break
  }
  return out
}
