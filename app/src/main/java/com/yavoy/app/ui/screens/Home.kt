package com.yavoy.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yavoy.app.R
import com.yavoy.app.data.PlanContent
import com.yavoy.app.data.PlanLogic
import com.yavoy.app.data.PlanTask
import com.yavoy.app.data.TaskKind
import com.yavoy.app.ui.AppViewModel
import com.yavoy.app.ui.Overlay
import com.yavoy.app.ui.Tab
import com.yavoy.app.ui.components.BigButton
import com.yavoy.app.ui.components.PathProgress
import com.yavoy.app.ui.components.SectionTitle
import com.yavoy.app.ui.components.SoftButton
import com.yavoy.app.ui.components.SoftCard
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun HomeScreen(vm: AppViewModel) {
    val d = vm.data
    val day = vm.day
    val week = vm.week
    val finished = day > PlanContent.TOTAL_DAYS
    val todayTask = PlanLogic.todayTask(d, day)
    val isSunday = LocalDate.ofEpochDay(vm.today).dayOfWeek == DayOfWeek.SUNDAY
    var stepInfo by remember { mutableStateOf<Int?>(null) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        val greet = when (LocalTime.now().hour) {
            in 5..11 -> R.string.greet_morning
            in 12..18 -> R.string.greet_afternoon
            else -> R.string.greet_night
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(greet), style = MaterialTheme.typography.displaySmall)
            if (!finished) {
                Text(stringResource(R.string.home_week, week, day), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text(
                    stringResource(R.string.home_goal, PlanContent.weeks[week - 1].goal),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Volver es fácil: una sola acción pequeña.
        if (vm.welcomeBack) {
            SoftCard(color = MaterialTheme.colorScheme.secondaryContainer) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        stringResource(R.string.home_welcome_back_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { vm.dismissWelcomeBack() }) { Icon(Icons.Rounded.Close, stringResource(R.string.close)) }
                }
                Text(stringResource(R.string.home_welcome_back_body), color = MaterialTheme.colorScheme.onSecondaryContainer)
                BigButton(stringResource(R.string.home_welcome_back_action), {
                    vm.dismissWelcomeBack(); vm.open(Overlay.Rescue)
                })
            }
        }

        if (isSunday && !finished && d.reviews[week] == null) {
            SoftCard(color = MaterialTheme.colorScheme.tertiaryContainer) {
                Text(stringResource(R.string.home_sunday_title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
                Text(stringResource(R.string.home_sunday_body), color = MaterialTheme.colorScheme.onTertiaryContainer)
                SoftButton(stringResource(R.string.home_sunday_action), { vm.open(Overlay.Review(week)) })
            }
        }

        // La tarea de hoy (una sola).
        when {
            finished -> SoftCard(color = MaterialTheme.colorScheme.primaryContainer) {
                Text(stringResource(R.string.home_finished_title), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text(stringResource(R.string.home_finished_body), color = MaterialTheme.colorScheme.onPrimaryContainer)
                SoftButton(stringResource(R.string.set_new_plan), { vm.tab = Tab.SETTINGS })
            }
            todayTask != null -> TodayTaskCard(todayTask, onInfo = { stepInfo = todayTask.step }) {
                if (todayTask.kind == TaskKind.CHECK) vm.setTaskDone(todayTask, day, true) else vm.openTask(todayTask, day)
            }
            else -> SoftCard(color = MaterialTheme.colorScheme.primaryContainer) {
                Text(stringResource(R.string.home_today_done_title), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text(stringResource(R.string.home_today_done_body), color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }

        // El botón de rescate, grande y siempre a la vista.
        Button(
            onClick = { vm.open(Overlay.Rescue) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
            shape = MaterialTheme.shapes.large,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ),
        ) {
            Icon(Icons.Rounded.Favorite, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(26.dp))
            Text(stringResource(R.string.home_rescue), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 12.dp))
        }

        SoftCard {
            SectionTitle(stringResource(R.string.home_progress_title))
            val practicedDays = d.practiced.map { (it - d.startEpochDay + 1).toInt() }.toSet()
            PathProgress(practicedDays, if (finished) -1 else day)
            Text(
                stringResource(R.string.home_progress, PlanLogic.practicedInPlan(d)),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(stringResource(R.string.home_progress_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        SoftButton(stringResource(R.string.home_record_quick), { vm.open(Overlay.RecordWizard) })

        if (d.pattern.isNotBlank()) {
            Text(
                stringResource(R.string.home_pattern, d.pattern),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    stepInfo?.let { StepDialog(it) { stepInfo = null } }
}

@Composable
private fun TodayTaskCard(task: PlanTask, onInfo: () -> Unit, onAction: () -> Unit) {
    SoftCard(color = MaterialTheme.colorScheme.primaryContainer) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionTitle(stringResource(R.string.home_today), Modifier.weight(1f))
            IconButton(onClick = onInfo) {
                Icon(Icons.Rounded.Info, stringResource(R.string.plan_step, task.step, PlanContent.step(task.step).title), tint = MaterialTheme.colorScheme.primary)
            }
        }
        Text(task.text, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
        val label = when (task.kind) {
            TaskKind.CHECK -> R.string.home_mark
            TaskKind.NOTE, TaskKind.PATTERN, TaskKind.RULE -> R.string.home_write
            else -> R.string.home_open
        }
        BigButton(stringResource(label), onAction)
    }
}
