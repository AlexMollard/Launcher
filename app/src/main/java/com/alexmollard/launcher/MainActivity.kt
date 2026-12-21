package com.alexmollard.launcher

import android.Manifest
import android.app.role.RoleManager
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import com.alexmollard.launcher.proton.ProtonNotificationService
import kotlinx.coroutines.flow.MutableStateFlow
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableIntStateOf
import com.alexmollard.launcher.content.ContentRepository
import com.alexmollard.launcher.core.LocalStore
import com.alexmollard.launcher.platform.Apps
import com.alexmollard.launcher.ui.LauncherApp
import com.alexmollard.launcher.widgets.WidgetController

class MainActivity : ComponentActivity() {
    lateinit var store: LocalStore
    lateinit var apps: Apps
    lateinit var content: ContentRepository
    lateinit var widgets: WidgetController
    val refreshTick = mutableIntStateOf(0)
    val homeRequest = mutableIntStateOf(0)
    private val calendarPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { refreshTick.intValue++ }
    private val contactsPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { refreshTick.intValue++ }
    private val wallpaperPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            store.wallpaperUri = uri.toString()
        }
    }
    private val homeRole = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { refreshTick.intValue++ }
    data class Uninstalled(val packageName: String, val label: String)
    /** Set when Launcher started the uninstall, so only those get the "also removed" message. */
    private var pendingUninstall: Pair<String, String>? = null
    val uninstalled = MutableStateFlow<Uninstalled?>(null)
    private val packagesChanged = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val packageName = intent?.data?.schemeSpecificPart
            if (intent?.action == Intent.ACTION_PACKAGE_REMOVED && packageName != null && !intent.getBooleanExtra(Intent.EXTRA_REPLACING, false)) {
                val ours = pendingUninstall?.takeIf { it.first == packageName }
                // Uninstalls made elsewhere keep their pin row so the gap is noticed; ours were asked for.
                store.removePackage(packageName, removePins = ours != null)
                if (ours != null) { pendingUninstall = null; uninstalled.value = Uninstalled(ours.first, ours.second) }
            }
            refreshTick.intValue++
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        window.isNavigationBarContrastEnforced = false
        store = LocalStore(this)
        apps = Apps(this)
        content = ContentRepository(this)
        widgets = WidgetController(this)
        registerReceiver(packagesChanged, IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        })
        setContent { LauncherApp(this) }
    }

    override fun onStart() { super.onStart(); widgets.start() }
    override fun onStop() { widgets.stop(); super.onStop() }
    override fun onResume() { super.onResume(); refreshTick.intValue++ }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // A HOME invocation should always lead back to the uncluttered home page.
        if (intent.hasCategory(Intent.CATEGORY_HOME)) homeRequest.intValue++
    }
    override fun onDestroy() { unregisterReceiver(packagesChanged); super.onDestroy() }

    fun showNotifications(): Boolean = runCatching {
        // Android exposes expansion to apps with EXPAND_STATUS_BAR, but omits the method from SDK stubs.
        val statusBar = getSystemService("statusbar") ?: return@runCatching false
        statusBar.javaClass.getMethod("expandNotificationsPanel").invoke(statusBar)
        true
    }.getOrDefault(false)

    fun pickWallpaper() = wallpaperPicker.launch(arrayOf("image/*"))
    fun requestCalendar() = calendarPermission.launch(Manifest.permission.READ_CALENDAR)
    fun requestUsageAccess() = open(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, Uri.parse("package:$packageName")))
    fun chooseDefaultHome() {
        val role = getSystemService(RoleManager::class.java)
        if (role.isRoleAvailable(RoleManager.ROLE_HOME) && !role.isRoleHeld(RoleManager.ROLE_HOME)) {
            homeRole.launch(role.createRequestRoleIntent(RoleManager.ROLE_HOME))
        } else open(Intent(Settings.ACTION_HOME_SETTINGS))
    }
    fun open(intent: Intent): Boolean = runCatching { startActivity(intent); true }.getOrDefault(false)
    /** Android shows its own confirmation; the receiver above reports the result. */
    fun uninstall(packageName: String, label: String): Boolean {
        pendingUninstall = packageName to label
        @Suppress("DEPRECATION") // ACTION_UNINSTALL_PACKAGE still shows the system dialog; PackageInstaller would need a session receiver for no gain here.
        return open(Intent(Intent.ACTION_UNINSTALL_PACKAGE, Uri.parse("package:$packageName")))
    }
    fun openPlayStore(packageName: String): Boolean =
        open(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")))
            || open(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName")))
    fun hasNotificationAccess(): Boolean =
        getSystemService(NotificationManager::class.java).isNotificationListenerAccessGranted(ComponentName(this, ProtonNotificationService::class.java))
    fun requestNotificationAccess() = open(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
    fun requestContacts() = contactsPermission.launch(Manifest.permission.READ_CONTACTS)
    fun hasContacts() = checkSelfPermission(Manifest.permission.READ_CONTACTS) == android.content.pm.PackageManager.PERMISSION_GRANTED
    fun isDefaultHome(): Boolean = getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_HOME)
}
