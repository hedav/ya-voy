package com.yavoy.app.ui.screens

import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yavoy.app.R
import com.yavoy.app.Reminders
import com.yavoy.app.data.PlanContent
import com.yavoy.app.data.ReminderFreq
import com.yavoy.app.ui.AppViewModel
import com.yavoy.app.ui.Overlay
import com.yavoy.app.ui.components.BigTextField
import com.yavoy.app.ui.components.LinkButton
import com.yavoy.app.ui.components.OverlayScaffold
import com.yavoy.app.ui.components.SectionTitle
import com.yavoy.app.ui.components.SoftButton
import com.yavoy.app.ui.components.SoftCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    vm: AppViewModel,
    onShare: (String, String) -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenAppSettings: () -> Unit,
) {
    val d = vm.data
    val ctx = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    var newPlan by remember { mutableStateOf(false) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineMedium)

        SoftCard {
            SectionTitle(stringResource(R.string.set_pattern))
            Text(d.pattern.ifBlank { "—" }, style = MaterialTheme.typography.bodyLarge)
            LinkButton(stringResource(R.string.set_edit)) { vm.open(Overlay.Note(null, AppViewModel.KEY_PATTERN)) }
            SectionTitle(stringResource(R.string.set_rule))
            Text(vm.rule(), style = MaterialTheme.typography.bodyLarge)
            LinkButton(stringResource(R.string.set_edit)) { vm.open(Overlay.Note(null, AppViewModel.KEY_RULE)) }
        }

        SoftCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SectionTitle(stringResource(R.string.set_reminder))
                    Text(stringResource(R.string.set_reminder_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = d.reminderOn, onCheckedChange = { on ->
                    if (on) onRequestNotifications()
                    vm.setReminder(on)
                })
            }
            if (d.reminderOn) {
                if (!Reminders.canNotify(ctx)) {
                    Text(stringResource(R.string.enable_notifications), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                    LinkButton(stringResource(R.string.open_phone_settings), onOpenAppSettings)
                }
                LinkButton(stringResource(R.string.set_reminder_time, hhmm(d.reminderHour, d.reminderMinute))) {
                    TimePickerDialog(ctx, { _, h, m -> vm.setReminderTime(h, m) }, d.reminderHour, d.reminderMinute, true).show()
                }
                Text(stringResource(R.string.set_freq), style = MaterialTheme.typography.labelMedium)
                val freqs = listOf(ReminderFreq.DAILY to R.string.freq_daily, ReminderFreq.WEEKDAYS to R.string.freq_weekdays, ReminderFreq.THREE to R.string.freq_three)
                Column {
                    freqs.forEach { (f, label) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            androidx.compose.material3.RadioButton(selected = d.reminderFreq == f, onClick = { vm.setReminderFreq(f) })
                            Text(stringResource(label), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        }

        SoftCard {
            SectionTitle(stringResource(R.string.set_theme))
            val themes = listOf("system" to R.string.theme_system, "light" to R.string.theme_light, "dark" to R.string.theme_dark)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                themes.forEachIndexed { i, (k, label) ->
                    SegmentedButton(
                        selected = d.theme == k,
                        onClick = { vm.setTheme(k) },
                        shape = SegmentedButtonDefaults.itemShape(i, themes.size),
                        colors = segColors(),
                    ) { Text(stringResource(label)) }
                }
            }
            SectionTitle(stringResource(R.string.set_timer))
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf(5, 10, 20).forEachIndexed { i, m ->
                    SegmentedButton(
                        selected = d.timerMinutes == m,
                        onClick = { vm.setTimerMinutes(m) },
                        shape = SegmentedButtonDefaults.itemShape(i, 3),
                        colors = segColors(),
                    ) { Text(stringResource(R.string.rescue_minutes, m)) }
                }
            }
        }

        SoftButton(stringResource(R.string.set_help), { vm.open(Overlay.Help) })

        SoftCard {
            SectionTitle(stringResource(R.string.set_data))
            Text(stringResource(R.string.set_data_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            val title = stringResource(R.string.export_title)
            SoftButton(stringResource(R.string.set_export_text), { onShare(title, vm.exportText()) })
            SoftButton(stringResource(R.string.set_export_json), { onShare(title, vm.exportJson()) })
            SoftButton(stringResource(R.string.set_new_plan), { newPlan = true })
            LinkButton(stringResource(R.string.set_delete)) { confirmDelete = true }
        }

        Text(stringResource(R.string.disclaimer), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text(stringResource(R.string.set_delete_title)) },
        text = { Text(stringResource(R.string.set_delete_body)) },
        confirmButton = { TextButton(onClick = { confirmDelete = false; vm.deleteAll() }) { Text(stringResource(R.string.set_delete_yes)) } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
    )

    if (newPlan) {
        var p by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { newPlan = false },
            title = { Text(stringResource(R.string.set_new_plan)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.set_new_plan_body))
                    BigTextField(p, { p = it }, stringResource(R.string.ob_pattern_hint))
                }
            },
            confirmButton = { TextButton(enabled = p.isNotBlank(), onClick = { newPlan = false; vm.newPlan(p) }) { Text(stringResource(R.string.set_new_plan_yes)) } },
            dismissButton = { TextButton(onClick = { newPlan = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
fun HelpScreen(onClose: () -> Unit) {
    BackHandler { onClose() }
    OverlayScaffold(title = stringResource(R.string.set_help), onBack = onClose) {
        Text(stringResource(R.string.help_intro), style = MaterialTheme.typography.titleMedium)
        PlanContent.whenToAskForHelp.forEach { Text("• $it", style = MaterialTheme.typography.bodyLarge) }
        SoftCard(color = MaterialTheme.colorScheme.primaryContainer) {
            Text(stringResource(R.string.help_outro), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Text(stringResource(R.string.disclaimer), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun segColors() = SegmentedButtonDefaults.colors(
    activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
    activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
)
