package com.alexmollard.launcher.platform

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.Bitmap
import androidx.core.graphics.drawable.toBitmap
import com.alexmollard.launcher.core.PixelBounds
import android.os.Build
import android.os.Process
import com.alexmollard.launcher.core.AppEntry
import com.alexmollard.launcher.core.LaunchRecord
import com.alexmollard.launcher.core.Rules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class Apps(context: Context) {
    private val appContext = context.applicationContext
    private val launcher = appContext.getSystemService(LauncherApps::class.java)
    private val profile = Process.myUserHandle()
    data class PreparedIcon(val bitmap: Bitmap, val monochrome: Boolean)
    private val icons = ConcurrentHashMap<String, PreparedIcon>()

    suspend fun load(): List<AppEntry> = withContext(Dispatchers.IO) {
        val activities = runCatching { launcher.getActivityList(null, profile) }.getOrDefault(emptyList())
        val loaded = activities.filter { it.componentName.packageName != appContext.packageName }.map { info ->
            val component = info.componentName
            val id = component.flattenToString()
            val label = runCatching { info.label.toString() }.getOrDefault(component.packageName)
            runCatching {
                val drawable = info.getIcon(0)
                val mono = if (Build.VERSION.SDK_INT >= 33 && drawable is AdaptiveIconDrawable) drawable.monochrome else null
                val rendered = (mono ?: drawable).toBitmap(96, 96)
                val bitmap = if (mono == null) rendered else {
                    val pixels = IntArray(rendered.width * rendered.height)
                    rendered.getPixels(pixels, 0, rendered.width, 0, 0, rendered.width, rendered.height)
                    val bounds = PixelBounds.find(pixels, rendered.width, rendered.height)
                    if (bounds == null) rendered else Bitmap.createBitmap(rendered, bounds.left, bounds.top, bounds.width, bounds.height)
                }
                icons[id] = PreparedIcon(bitmap, mono != null)
            }.onFailure { icons.remove(id) }
            AppEntry(id, component.packageName, component.className, label, Rules.group(component.packageName, label, info.applicationInfo.category))
        }.distinctBy { it.id }.sortedBy { it.label.lowercase() }
        val validIds = loaded.map { it.id }.toSet()
        icons.keys.retainAll(validIds)
        loaded
    }

    fun preparedIcon(app: AppEntry): PreparedIcon? = icons[app.id]

    fun launch(app: AppEntry): Boolean = try {
        launcher.startMainActivity(ComponentName(app.packageName, app.className), profile, null, null)
        true
    } catch (_: SecurityException) { false
    } catch (_: android.content.ActivityNotFoundException) { false
    } catch (_: IllegalArgumentException) { false }

    fun hasUsageAccess(): Boolean {
        val operations = appContext.getSystemService(AppOpsManager::class.java)
        return operations.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), appContext.packageName) == AppOpsManager.MODE_ALLOWED
    }

    suspend fun usageHistory(apps: List<AppEntry>): List<LaunchRecord> = withContext(Dispatchers.IO) {
        if (!hasUsageAccess()) return@withContext emptyList()
        val byComponent = apps.associateBy { ComponentName(it.packageName, it.className).flattenToString() }
        val byPackage = apps.groupBy { it.packageName }
        val now = System.currentTimeMillis()
        val events = try {
            appContext.getSystemService(UsageStatsManager::class.java).queryEvents(now - 30L * 24 * 60 * 60_000, now)
        } catch (_: SecurityException) { return@withContext emptyList() }
        val rows = mutableMapOf<String, LaunchRecord>()
        val event = UsageEvents.Event()
        var previousPackage = ""
        var previousTimestamp = 0L
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType != UsageEvents.Event.ACTIVITY_RESUMED) continue
            val packageName = event.packageName ?: continue
            // Multiple activities in the same app can resume during one launch.
            if (packageName == previousPackage && event.timeStamp - previousTimestamp < 1_000) continue
            previousPackage = packageName
            previousTimestamp = event.timeStamp
            val className = event.className.orEmpty()
            val app = byComponent[ComponentName(packageName, className).flattenToString()] ?: byPackage[packageName]?.firstOrNull() ?: continue
            val old = rows[app.id]
            rows[app.id] = LaunchRecord(app.id, event.timeStamp, (old?.count ?: 0) + 1)
        }
        rows.values.toList()
    }
}
