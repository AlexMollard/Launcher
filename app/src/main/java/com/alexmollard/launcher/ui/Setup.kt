package com.alexmollard.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alexmollard.launcher.MainActivity

/**
 * First run: four steps, each optional and each showing whether it is done. Done, Skip and Back all end it for good.
 * A restored backup marks setup done, so it never shows after a restore.
 */
@Composable fun SetupScreen(activity: MainActivity, p: Palette, chooseCity: () -> Unit, editDock: () -> Unit, restore: () -> Unit) {
    val store = activity.store
    val revision by store.revision.collectAsState()
    val tick by activity.refreshTick
    val home = remember(tick) { activity.isDefaultHome() }
    val city = remember(revision) { store.city != null }
    val dock = remember(revision) { store.favouritesConfigured }
    val usage = remember(tick) { activity.apps.hasUsageAccess() }
    fun finish() { store.setupDone = true }
    BackHandler(onBack = ::finish)
    Column(Modifier.fillMaxSize().background(p.surface).statusBarsPadding().navigationBarsPadding()
        .verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp)) {
        Text("Set up Launcher", color = p.ink, fontFamily = FontFamily.Serif, fontSize = 30.sp, lineHeight = 38.sp, modifier = Modifier.padding(top = 24.dp))
        Text("Each step is optional and can be changed later in Settings.", color = p.muted, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 6.dp, bottom = 16.dp))
        Step("Make Launcher your Home app", if (home) "Done" else "Pressing Home opens it", home, Icons.Outlined.Home, activity::chooseDefaultHome)
        Step("Choose a weather city", if (city) store.city?.name?.substringBefore(',') ?: "Done" else "Shows on Home and in Your space", city, Icons.Outlined.Cloud, chooseCity)
        Step("Pick your dock apps", if (dock) "Done" else "Five apps along the bottom of Home", dock, Icons.Outlined.Dock, editDock)
        Step("Allow Usage access", if (usage) "Done" else "Lets Recents include apps opened elsewhere", usage, Icons.Outlined.History, activity::requestUsageAccess)
        HorizontalDivider(Modifier.padding(vertical = 12.dp))
        MenuAction("Restore from a backup instead", onClick = restore, icon = Icons.Outlined.FileOpen)
        Row(Modifier.fillMaxWidth().padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, androidx.compose.ui.Alignment.End)) {
            TextButton(shape = Sharp, onClick = ::finish) { Text("Skip") }
            Button(shape = Sharp, onClick = ::finish) { Text("Done") }
        }
    }
}

@Composable private fun Step(title: String, subtitle: String, done: Boolean, icon: androidx.compose.ui.graphics.vector.ImageVector, action: () -> Unit) =
    MenuAction(title, onClick = action, subtitle = subtitle, icon = if (done) Icons.Outlined.CheckCircle else icon, showChevron = !done)
