package com.aura.widgets

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.aura.widgets.data.AppSettings
import com.aura.widgets.ui.AuraTheme
import com.aura.widgets.ui.ExploreScreen
import com.aura.widgets.ui.HomeScreen
import com.aura.widgets.ui.LibraryViewModel
import com.aura.widgets.ui.auraViewModel
import kotlinx.coroutines.launch

private data class Tab(val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("Home", Icons.Default.Home),
    Tab("Explore", Icons.Default.Widgets),
    Tab("Apps", Icons.Default.Apps),
    Tab("System", Icons.Default.Tune),
    Tab("Settings", Icons.Default.Settings),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as AuraApp).container
        setContent {
            val s by container.settings.flow.collectAsState(AppSettings())
            AuraTheme(s) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val nav = rememberNavController()
                    val anim = s.animationIntensity
                    val enter = if (anim < 0.05f) androidx.compose.animation.EnterTransition.None else androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween((300 * anim).toInt()))
                    val exit = if (anim < 0.05f) androidx.compose.animation.ExitTransition.None else androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween((200 * anim).toInt()))
                    NavHost(nav, startDestination = "main", enterTransition = { enter }, exitTransition = { exit }, popEnterTransition = { enter }, popExitTransition = { exit }) {
                        composable(
                            "studio/{id}",
                            arguments = listOf(androidx.navigation.navArgument("id") { type = androidx.navigation.NavType.StringType }),
                        ) {
                            val vm = auraViewModel { app, saved -> com.aura.widgets.ui.StudioViewModel(app, saved) }
                            com.aura.widgets.ui.StudioScreen(vm, onBack = { nav.popBackStack() })
                        }
                        composable("main") { MainScreen(onStudio = { id -> nav.navigate("studio/$id") }, onAssistant = { nav.navigate("assistant") }, onExplorer = { nav.navigate("settings_explorer") }, onPermissions = { nav.navigate("permissions") }) }
                        composable("assistant") { com.aura.widgets.ui.AssistantScreen(onBack = { nav.popBackStack() }, onOpenStudio = { id -> nav.navigate("studio/$id") }) }
                        composable("permissions") { com.aura.widgets.ui.PermissionsScreen(onBack = { nav.popBackStack() }) }
                        composable("settings_explorer") { com.aura.widgets.ui.SettingsExplorerScreen(onBack = { nav.popBackStack() }) }
                    }
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun MainScreen(onStudio: (String) -> Unit, onAssistant: () -> Unit, onExplorer: () -> Unit, onPermissions: () -> Unit) {
    val lib = auraViewModel { app, _ -> LibraryViewModel(app) }
    val pager = rememberPagerState(pageCount = { tabs.size })
    val scope = rememberCoroutineScope()
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val haptics = com.aura.widgets.ui.LocalAuraStyle.current.haptics
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { i, t ->
                    NavigationBarItem(
                        selected = pager.currentPage == i,
                        onClick = { if (haptics) haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); scope.launch { pager.animateScrollToPage(i) } },
                        icon = { Icon(t.icon, t.label) },
                        label = { Text(t.label) },
                    )
                }
            }
        },
    ) { inner ->
        HorizontalPager(pager, Modifier.padding(inner).fillMaxSize()) { page ->
            Box(Modifier.fillMaxSize()) {
                when (page) {
                    0 -> HomeScreen(lib, onCreate = { onStudio("new") }, onAssistant = onAssistant, onExplore = { scope.launch { pager.animateScrollToPage(1) } }, onEdit = onStudio)
                    1 -> ExploreScreen(lib, onEdit = onStudio)
                    2 -> com.aura.widgets.ui.AppsScreen()
                    3 -> com.aura.widgets.ui.SystemScreen(onExplorer = onExplorer)
                    else -> com.aura.widgets.ui.SettingsScreen(onPermissions = onPermissions)
                }
            }
        }
    }
}
