package com.alexmollard.launcher.platform

import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.graphics.drawable.Drawable
import com.alexmollard.launcher.core.IconPackRules
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

/** Installed icon pack apps (ADW / Nova format) and the icons they provide. */
object IconPacks {
    private val actions = listOf("org.adw.launcher.THEMES", "com.novalauncher.THEME")
    data class Pack(val packageName: String, val label: String)

    fun installed(context: Context): List<Pack> {
        val pm = context.packageManager
        return actions.flatMap { action -> runCatching { pm.queryIntentActivities(Intent(action), 0) }.getOrDefault(emptyList()) }
            .map { Pack(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
            .distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
    }

    class Loaded(private val resources: Resources, private val packageName: String, private val map: Map<String, String>) {
        val size get() = map.size
        fun drawable(appPackage: String, appClass: String): Drawable? {
            val name = IconPackRules.drawableFor(map, appPackage, appClass) ?: return null
            val id = resources.getIdentifier(name, "drawable", packageName).takeIf { it != 0 } ?: return null
            return runCatching { resources.getDrawableForDensity(id, android.util.DisplayMetrics.DENSITY_XXHIGH, null) }.getOrNull()
        }
    }

    /** Null when the pack is gone or has no readable appfilter. */
    fun load(context: Context, packageName: String): Loaded? = runCatching {
        val resources = context.packageManager.getResourcesForApplication(packageName)
        val entries = mutableListOf<Pair<String, String>>()
        val xmlId = resources.getIdentifier("appfilter", "xml", packageName)
        val parser: XmlPullParser = if (xmlId != 0) resources.getXml(xmlId) else
            XmlPullParserFactory.newInstance().newPullParser().apply { setInput(resources.assets.open("appfilter.xml"), "UTF-8") }
        // shortcut: reads only <item> entries; iconback/mask theming for unmatched apps is not applied, add it if packs look patchy.
        while (parser.next() != XmlPullParser.END_DOCUMENT && entries.size < 50_000) {
            if (parser.eventType == XmlPullParser.START_TAG && parser.name == "item") {
                val component = parser.getAttributeValue(null, "component")
                val drawable = parser.getAttributeValue(null, "drawable")
                if (component != null && drawable != null) entries += component to drawable
            }
        }
        Loaded(resources, packageName, IconPackRules.map(entries)).takeIf { it.size > 0 }
    }.getOrNull()
}
