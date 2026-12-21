package com.alexmollard.launcher.core

/** appfilter.xml rules from ADW / Nova format icon packs. */
object IconPackRules {
    private val component = Regex("""^ComponentInfo\{([^/}]+)/([^}]+)\}$""")

    /** Turns appfilter (component, drawable) pairs into "package/class" -> drawable; relative ".Class" names are expanded. */
    fun map(entries: List<Pair<String, String>>): Map<String, String> = buildMap {
        entries.forEach { (raw, drawable) ->
            val match = component.matchEntire(raw.trim()) ?: return@forEach
            val (pkg, cls) = match.destructured
            if (drawable.isBlank()) return@forEach
            putIfAbsent("$pkg/${if (cls.startsWith(".")) pkg + cls else cls}", drawable.trim())
        }
    }

    /** The exact activity wins; otherwise any icon the pack has for the same app. */
    fun drawableFor(map: Map<String, String>, packageName: String, className: String): String? =
        map["$packageName/$className"] ?: map.entries.firstOrNull { it.key.substringBefore('/') == packageName }?.value
}
