package com.zmszm.lightlauncher.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.Xml
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import java.io.InputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser

internal data class IconPackInfo(
  val pkg: String,
  val label: String,
  val icon: ImageBitmap?,
)

// Niagara / Nova / Lawnchair style icon pack discovery: any installed package advertising
// one of the common launcher icon-pack intent actions is treated as a pack.
private val ICON_PACK_ACTIONS =
  arrayOf(
    "org.adw.launcher.THEMES",
    "com.gau.go.launcherex.theme",
    "com.anddoes.launcher.THEME",
    "com.teslacoilsw.launcher.THEME",
    "com.novalauncher.THEME",
  )

internal suspend fun discoverIconPacks(context: Context): List<IconPackInfo> =
  withContext(Dispatchers.IO) {
    val pm = context.packageManager
    val seen = LinkedHashMap<String, IconPackInfo>()
    ICON_PACK_ACTIONS.forEach { action ->
      val intent = Intent(action)
      val resolved =
        try {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
          } else {
            pm.queryIntentActivities(intent, 0)
          }
        } catch (_: Exception) {
          emptyList()
        }
      resolved.forEach { ri ->
        val ai = ri.activityInfo ?: return@forEach
        val pkg = ai.packageName
        if (pkg == context.packageName || seen.containsKey(pkg)) return@forEach
        val label = (try { ri.loadLabel(pm) } catch (_: Exception) { null })?.toString()?.trim().orEmpty().ifEmpty { pkg }
        val icon =
          try {
            ri.loadIcon(pm).toBitmap(96, 96).asImageBitmap()
          } catch (_: Exception) {
            null
          }
        seen[pkg] = IconPackInfo(pkg, label, icon)
      }
    }
    seen.values.sortedBy { it.label.lowercase() }
  }

/**
 * Resolves app icons from an ADW-compatible icon pack (res/xml/appfilter.xml or assets/appfilter.xml).
 * appfilter entries look like `<icon name="ComponentInfo{pkg/pkg.Activity}" drawable="res_name"/>`
 * or `<icon name="pkg" drawable="res_name"/>`.
 */
internal class IconPackResolver(context: Context, private val packPkg: String) {
  private val pm = context.packageManager
  private val res: Resources? =
    try {
      pm.getResourcesForApplication(packPkg)
    } catch (_: Exception) {
      null
    }
  private val mapping: Map<String, String> by lazy { loadMapping() }

  fun resolve(packageName: String, activityName: String): Drawable? {
    val r = res ?: return null
    val name = lookup(packageName, activityName) ?: return null
    var id = r.getIdentifier(name, "drawable", packPkg)
    if (id == 0) id = r.getIdentifier(name, "mipmap", packPkg)
    if (id == 0) return null
    return try {
      r.getDrawable(id, null)
    } catch (_: Exception) {
      null
    }
  }

  private fun lookup(packageName: String, activityName: String): String? {
    val full =
      when {
        activityName.startsWith(".") -> packageName + activityName
        else -> activityName
      }
    val short =
      if (full.startsWith("$packageName.")) full.removePrefix(packageName) else full
    val keys =
      listOf(
        "ComponentInfo{$packageName/$full}",
        "ComponentInfo{$packageName/$activityName}",
        "ComponentInfo{$packageName/$short}",
        "$packageName/$full",
        "$packageName/$activityName",
        "$packageName/$short",
        packageName,
      )
    for (key in keys) mapping[key]?.let { return it }
    return null
  }

  private fun loadMapping(): Map<String, String> {
    val r = res ?: return emptyMap()
    val out = HashMap<String, String>()
    val parser = openAppFilter(r) ?: return out
    try {
      var event = parser.eventType
      while (event != XmlPullParser.END_DOCUMENT) {
        if (event == XmlPullParser.START_TAG && parser.name.equals("icon", ignoreCase = true)) {
          val name = parser.getAttributeValue(null, "name")
          val drawable = parser.getAttributeValue(null, "drawable")
          if (!name.isNullOrBlank() && !drawable.isNullOrBlank()) register(out, name.trim(), drawable.trim())
        }
        event = parser.next()
      }
    } catch (_: Exception) {
    }
    return out
  }

  private fun register(out: MutableMap<String, String>, rawName: String, drawable: String) {
    out[rawName] = drawable
    if (!rawName.startsWith("ComponentInfo{") || !rawName.endsWith("}")) return
    val inner = rawName.substring("ComponentInfo{".length, rawName.length - 1)
    out[inner] = drawable
    val slash = inner.indexOf('/')
    if (slash <= 0) return
    val pkg = inner.substring(0, slash)
    val cls = inner.substring(slash + 1)
    if (!out.containsKey(pkg)) out[pkg] = drawable
    val full = if (cls.startsWith(".")) pkg + cls else cls
    out["$pkg/$full"] = out["$pkg/$full"] ?: drawable
    if (full.startsWith("$pkg.")) out["$pkg/${full.removePrefix(pkg)}"] = out["$pkg/${full.removePrefix(pkg)}"] ?: drawable
  }

  private fun openAppFilter(r: Resources): XmlPullParser? {
    try {
      val xmlId = r.getIdentifier("appfilter", "xml", packPkg)
      if (xmlId != 0) return r.getXml(xmlId)
    } catch (_: Exception) {
    }
    val assets = r.assets
    val candidates = listOf("appfilter.xml", "appfilter")
    for (name in candidates) {
      try {
        val stream: InputStream = assets.open(name)
        val parser = Xml.newPullParser()
        parser.setInput(stream, "utf-8")
        return parser
      } catch (_: Exception) {
      }
    }
    return null
  }
}
