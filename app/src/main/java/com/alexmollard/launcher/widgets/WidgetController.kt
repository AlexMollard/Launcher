package com.alexmollard.launcher.widgets

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.os.Bundle
import android.util.SizeF
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.ceil

private const val HOST_ID = 20261019
private const val INVALID_ID = AppWidgetManager.INVALID_APPWIDGET_ID

data class HostedWidget(val id: Int, val heightDp: Int)

/** Activity scoped: construct before STARTED, listen in onStart/onStop, never delete on rotation. */
class WidgetController(private val activity: ComponentActivity) {
    private val prefs = activity.getSharedPreferences("hosted_widgets", 0)
    private val manager = AppWidgetManager.getInstance(activity)
    private val host = AppWidgetHost(activity, HOST_ID)
    private val mutableWidgets = MutableStateFlow(readWidgets())
    val widgets: StateFlow<List<HostedWidget>> = mutableWidgets.asStateFlow()
    private val mutableMessage = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = mutableMessage.asStateFlow()
    internal val picker = MutableStateFlow<List<AppWidgetProviderInfo>?>(null)
    internal val pending = MutableStateFlow(prefs.getInt("pending_id", INVALID_ID))
    private var listening = false

    private val binding = activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        finishStep(it.resultCode == Activity.RESULT_OK, configurationFinished = false)
    }
    private val configuration = activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        finishStep(it.resultCode == Activity.RESULT_OK, configurationFinished = true)
    }

    init {
        // Only this host's orphaned allocations are reclaimed. Saved and pending instances survive.
        val retained = widgets.value.map { it.id }.toSet() + pending.value
        host.appWidgetIds.filter { it !in retained }.forEach(host::deleteAppWidgetId)
    }

    fun add() {
        mutableMessage.value = null
        if (pending.value != INVALID_ID) {
            mutableMessage.value = "Widget setup is unfinished. Return to setup or discard it below."
            return
        }
        picker.value = manager.installedProviders
            .filter { it.widgetCategory and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN != 0 }
            .sortedBy { it.loadLabel(activity.packageManager).lowercase() }
    }

    fun addFor(packageName: String) {
        add()
        picker.value = picker.value?.filter { it.provider.packageName == packageName }
    }

    internal fun appLabel(info: AppWidgetProviderInfo): String = runCatching {
        activity.packageManager.getApplicationInfo(info.provider.packageName, 0).loadLabel(activity.packageManager).toString()
    }.getOrDefault(info.provider.packageName)

    internal fun dismissPicker() { picker.value = null }

    internal fun choose(info: AppWidgetProviderInfo) {
        dismissPicker()
        if (pending.value != INVALID_ID) return
        val id = host.allocateAppWidgetId()
        // Synchronous journal before leaving the Activity: process death cannot lose the allocation.
        prefs.edit().putInt("pending_id", id).putString("pending_stage", "bind").commit()
        pending.value = id
        try {
            val options = Bundle().apply {
                putInt(AppWidgetManager.OPTION_APPWIDGET_HOST_CATEGORY, AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN)
            }
            if (manager.bindAppWidgetIdIfAllowed(id, info.profile, info.provider, options)) {
                finishStep(accepted = true, configurationFinished = false)
            } else {
                binding.launch(Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_OPTIONS, options)
                })
            }
        } catch (_: RuntimeException) {
            failSetup("This widget could not be added. Its app may no longer be available.")
        }
    }

    private fun finishStep(accepted: Boolean, configurationFinished: Boolean) {
        val id = pending.value
        if (id == INVALID_ID) return
        val info = manager.getAppWidgetInfo(id)
        val optional = info != null &&
            info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL != 0 &&
            info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE != 0
        when (widgetSetupAction(accepted, info != null, info?.configure != null && !optional, configurationFinished)) {
            WidgetSetupAction.DELETE -> failSetup(if (accepted) "The widget is no longer available." else "Widget setup cancelled.")
            WidgetSetupAction.CONFIGURE -> {
                prefs.edit().putString("pending_stage", "configure").commit()
                try {
                    configuration.launch(Intent(activity, WidgetConfigurationActivity::class.java)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
                } catch (_: RuntimeException) {
                    failSetup("The widget's setup screen could not be opened.")
                }
            }
            WidgetSetupAction.PUBLISH -> {
                val initialHeight = heightFor(requireNotNull(info), null)
                mutableWidgets.value = widgets.value.filterNot { it.id == id } + HostedWidget(id, initialHeight)
                // Persist the tile and remove the pending journal in one transaction.
                persist(clearPending = true)
                pending.value = INVALID_ID
                mutableMessage.value = null
            }
        }
    }

    internal fun discardPending() { failSetup("Unfinished widget discarded.") }

    private fun failSetup(reason: String) {
        val id = pending.value
        if (id != INVALID_ID) host.deleteAppWidgetId(id)
        prefs.edit().remove("pending_id").remove("pending_stage").commit()
        pending.value = INVALID_ID
        mutableMessage.value = reason
    }

    fun remove(id: Int) {
        if (widgets.value.none { it.id == id }) return
        // Journal removal first; an interrupted delete is reclaimed as an orphan at next launch.
        mutableWidgets.value = widgets.value.filterNot { it.id == id }
        persist()
        host.deleteAppWidgetId(id)
    }

    fun move(id: Int, delta: Int) {
        val updated = widgets.value.toMutableList()
        val from = updated.indexOfFirst { it.id == id }
        if (from < 0) return
        val to = (from + delta).coerceIn(0, updated.lastIndex)
        if (from == to) return
        updated.add(to, updated.removeAt(from))
        mutableWidgets.value = updated
        persist()
    }

    fun resize(id: Int, heightDp: Int) {
        val info = manager.getAppWidgetInfo(id) ?: return
        val height = heightFor(info, heightDp)
        mutableWidgets.value = widgets.value.map { if (it.id == id) it.copy(heightDp = height) else it }
        persist()
    }

    fun start() {
        if (!listening) {
            try {
                host.startListening()
                listening = true
                // Refresh provider availability after app installs/removals and Activity restarts.
                mutableWidgets.value = readWidgets()
            } catch (_: RuntimeException) {
                mutableMessage.value = "Widget updates are unavailable. Try reopening Launcher."
            }
        }
    }

    fun stop() {
        if (listening) {
            host.stopListening()
            listening = false
        }
    }

    internal fun info(id: Int): AppWidgetProviderInfo? = manager.getAppWidgetInfo(id)
    internal fun label(info: AppWidgetProviderInfo): String = info.loadLabel(activity.packageManager)
    internal fun createView(widget: HostedWidget, info: AppWidgetProviderInfo): AppWidgetHostView =
        host.createView(activity, widget.id, info)

    internal fun updateSize(view: AppWidgetHostView, widthDp: Int, heightDp: Int) {
        view.updateAppWidgetSize(Bundle(), listOf(SizeF(widthDp.toFloat(), heightDp.toFloat())))
    }

    internal fun heightFor(info: AppWidgetProviderInfo, requested: Int?): Int {
        val padding = AppWidgetHostView.getDefaultPaddingForWidget(activity, info.provider, null)
        val extra = dp(padding.top + padding.bottom)
        return widgetHeight(requested?.minus(extra), dp(info.minHeight), dp(info.minResizeHeight),
            dp(info.maxResizeHeight), info.resizeMode and AppWidgetProviderInfo.RESIZE_VERTICAL != 0) + extra
    }

    internal fun widthFor(info: AppWidgetProviderInfo, available: Int): Int {
        val padding = AppWidgetHostView.getDefaultPaddingForWidget(activity, info.provider, null)
        val extra = dp(padding.left + padding.right)
        return widgetHeight(available - extra, dp(info.minWidth), dp(info.minResizeWidth),
            dp(info.maxResizeWidth), info.resizeMode and AppWidgetProviderInfo.RESIZE_HORIZONTAL != 0) + extra
    }

    private fun dp(px: Int): Int = ceil(px / activity.resources.displayMetrics.density).toInt()

    private fun readWidgets(): List<HostedWidget> = runCatching {
        val array = JSONArray(prefs.getString("widgets", "[]"))
        (0 until array.length()).map {
            val item = array.getJSONObject(it)
            HostedWidget(item.getInt("id"), item.getInt("height").coerceAtLeast(1))
        }.filter { it.id != INVALID_ID }.distinctBy { it.id }
    }.getOrDefault(emptyList())

    private fun persist(clearPending: Boolean = false) {
        val array = JSONArray()
        widgets.value.forEach { array.put(JSONObject().put("id", it.id).put("height", it.heightDp)) }
        prefs.edit().putString("widgets", array.toString()).apply {
            if (clearPending) remove("pending_id").remove("pending_stage")
        }.commit()
    }
}

/** Uses the platform-mediated configuration path, including non-exported provider activities. */
class WidgetConfigurationActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        if (savedInstanceState != null) return
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, INVALID_ID)
        if (id == INVALID_ID) { finish(); return }
        try {
            AppWidgetHost(this, HOST_ID).startAppWidgetConfigureActivityForResult(this, id, 0, CONFIGURE_REQUEST, null)
        } catch (_: Exception) {
            finish()
        }
    }

    @Deprecated("Platform configuration bridge uses its request-code callback")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == CONFIGURE_REQUEST) {
            setResult(resultCode, data)
            finish()
        }
    }

    private companion object { const val CONFIGURE_REQUEST = 41 }
}
