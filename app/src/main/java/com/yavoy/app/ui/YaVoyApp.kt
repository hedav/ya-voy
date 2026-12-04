package com.yavoy.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.yavoy.app.R
import com.yavoy.app.ui.screens.ExperimentScreen
import com.yavoy.app.ui.screens.HelpScreen
import com.yavoy.app.ui.screens.HomeScreen
import com.yavoy.app.ui.screens.NoteScreen
import com.yavoy.app.ui.screens.OnboardingScreen
import com.yavoy.app.ui.screens.PlanScreen
import com.yavoy.app.ui.screens.RecordDetailScreen
import com.yavoy.app.ui.screens.RecordWizardScreen
import com.yavoy.app.ui.screens.RecordsScreen
import com.yavoy.app.ui.screens.RescueScreen
import com.yavoy.app.ui.screens.ReviewScreen
import com.yavoy.app.ui.screens.SettingsScreen
import com.yavoy.app.ui.theme.LocalReduceMotion

@Composable
fun YaVoyApp(
    vm: AppViewModel,
    onRequestNotifications: () -> Unit,
    onShare: (String, String) -> Unit,
    onOpenAppSettings: () -> Unit,
    onExit: () -> Unit,
) {
    if (!vm.data.onboarded) {
        OnboardingScreen(vm, onRequestNotifications)
        return
    }

    BackHandler { if (!vm.back()) onExit() }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    val colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer)
                    listOf(
                        Triple(Tab.HOME, Icons.Rounded.Home, R.string.nav_home),
                        Triple(Tab.PLAN, Icons.Rounded.DateRange, R.string.nav_plan),
                        Triple(Tab.RECORDS, Icons.Rounded.Edit, R.string.nav_records),
                        Triple(Tab.SETTINGS, Icons.Rounded.Settings, R.string.nav_settings),
                    ).forEach { (t, icon, label) ->
                        NavigationBarItem(
                            selected = vm.tab == t,
                            onClick = { vm.tab = t },
                            icon = { Icon(icon, null) },
                            label = { Text(stringResource(label)) },
                            colors = colors,
                        )
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.background,
        ) { pad ->
            Box(Modifier.padding(pad)) {
                when (vm.tab) {
                    Tab.HOME -> HomeScreen(vm)
                    Tab.PLAN -> PlanScreen(vm)
                    Tab.RECORDS -> RecordsScreen(vm)
                    Tab.SETTINGS -> SettingsScreen(vm, onShare, onRequestNotifications, onOpenAppSettings)
                }
            }
        }

        // Pantallas encima de las pestañas (la última es la visible).
        vm.overlays.lastOrNull()?.let { o ->
            when (o) {
                Overlay.Rescue -> RescueScreen(vm) { vm.closeOverlay(o) }
                Overlay.RecordWizard -> RecordWizardScreen(vm) { vm.closeOverlay(o) }
                is Overlay.RecordDetail -> RecordDetailScreen(vm, o.id) { vm.closeOverlay(o) }
                is Overlay.Review -> ReviewScreen(vm, o.week) { vm.closeOverlay(o) }
                Overlay.Experiment -> ExperimentScreen(vm) { vm.closeOverlay(o) }
                is Overlay.Note -> NoteScreen(vm, o.taskId, o.key) { vm.closeOverlay(o) }
                Overlay.Help -> HelpScreen { vm.closeOverlay(o) }
            }
        }

        // Celebración: un mensaje amable que aparece y se va solo.
        val reduce = LocalReduceMotion.current
        AnimatedVisibility(
            visible = vm.toast != null,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 96.dp, start = 24.dp, end = 24.dp),
            enter = if (reduce) fadeIn() else fadeIn() + slideInVertically { it / 2 },
            exit = if (reduce) fadeOut() else fadeOut() + slideOutVertically { it / 2 },
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                shape = MaterialTheme.shapes.medium,
                shadowElevation = 4.dp,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                Row(Modifier.fillMaxWidth().padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Favorite, null, tint = MaterialTheme.colorScheme.secondary)
                    Text(vm.toast.orEmpty(), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 12.dp))
                }
            }
        }
    }
}
