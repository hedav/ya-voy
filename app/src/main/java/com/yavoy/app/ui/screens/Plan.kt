package com.yavoy.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.yavoy.app.R
import com.yavoy.app.data.PlanContent
import com.yavoy.app.data.PlanLogic
import com.yavoy.app.data.PlanTask
import com.yavoy.app.data.TaskKind
import com.yavoy.app.ui.AppViewModel
import com.yavoy.app.ui.Overlay
import com.yavoy.app.ui.components.CheckDot
import com.yavoy.app.ui.components.Pill
import com.yavoy.app.ui.components.SectionTitle
import com.yavoy.app.ui.components.SoftCard

@Composable
fun PlanScreen(vm: AppViewModel) {
    val d = vm.data
    val day = vm.day
    var expanded by rememberSaveable { mutableStateOf<String?>(null) }

    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { Text(stringResource(R.string.plan_title), style = MaterialTheme.typography.headlineMedium) }

        items(PlanContent.weeks) { w ->
            val current = w.number == vm.week && day <= PlanContent.TOTAL_DAYS
            SoftCard(color = if (current) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer) {
                if (current) Pill(stringResource(R.string.plan_current), MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)
                Text(stringResource(R.string.plan_week, w.number, w.title), style = MaterialTheme.typography.titleLarge)
                Text(w.goal, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                PlanContent.tasks.filter { it.week == w.number }.forEach { t ->
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    TaskRow(vm, t, day, expanded == t.id) { expanded = if (expanded == t.id) null else t.id }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                val reviewed = d.reviews[w.number] != null
                Row(
                    Modifier.fillMaxWidth().clickable { vm.open(Overlay.Review(w.number)) }.padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CheckDot(reviewed)
                    Text(
                        stringResource(if (reviewed) R.string.plan_review_done else R.string.plan_review),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(start = 14.dp),
                    )
                }
            }
        }

        item {
            SoftCard {
                SectionTitle(stringResource(R.string.plan_idea_title))
                Text(PlanContent.idea, style = MaterialTheme.typography.bodyLarge)
                SectionTitle(stringResource(R.string.plan_rules_title))
                PlanContent.rules.forEach { Text("• $it", style = MaterialTheme.typography.bodyLarge) }
            }
        }
        item {
            SoftCard {
                SectionTitle(stringResource(R.string.plan_distortions_title))
                PlanContent.distortions.forEach {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(it.name, style = MaterialTheme.typography.titleMedium)
                        Text(it.sounds, style = MaterialTheme.typography.bodyMedium)
                        Text(stringResource(R.string.plan_distortion_question, it.question), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
                SectionTitle(stringResource(R.string.plan_help_questions))
                PlanContent.helpQuestions.forEachIndexed { i, q -> Text("${i + 1}. $q", style = MaterialTheme.typography.bodyLarge) }
            }
        }
    }
}

@Composable
private fun TaskRow(vm: AppViewModel, t: PlanTask, day: Int, open: Boolean, onToggle: () -> Unit) {
    val d = vm.data
    // Para las diarias, la marca refleja hoy si hoy está en el rango; si no, si se hizo algún día.
    val inRange = day in t.dayFrom..t.dayTo
    val count = if (t.daily) PlanLogic.dailyCount(d, t) else 0
    val done = if (t.daily) (if (inRange) PlanLogic.isDone(d, t, day) else count > 0) else PlanLogic.isDone(d, t, day)
    val optional = PlanLogic.isOptionalPast(d, t, day)
    val stateDesc = stringResource(if (done) R.string.cd_task_done else R.string.cd_task_pending)

    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(vertical = 10.dp).semantics { stateDescription = stateDesc },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CheckDot(done)
            Column(Modifier.weight(1f).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(t.text, style = MaterialTheme.typography.bodyLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (t.dayFrom == t.dayTo) stringResource(R.string.plan_day, t.dayFrom) else stringResource(R.string.plan_days, t.dayFrom, t.dayTo),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (t.daily) Text(
                        stringResource(R.string.plan_daily_count, count, t.dayTo - t.dayFrom + 1),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (optional) Pill(stringResource(R.string.optional_label))
                }
            }
            Icon(if (open) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        AnimatedVisibility(open) {
            Column(Modifier.padding(start = 46.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val step = PlanContent.step(t.step)
                Text(stringResource(R.string.plan_step, step.number, step.title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text(step.body, style = MaterialTheme.typography.bodyMedium)
                // Las notas guardadas se ven aquí.
                val note = when (t.kind) {
                    TaskKind.PATTERN -> d.pattern
                    TaskKind.RULE -> d.rule
                    TaskKind.NOTE -> d.notes[PlanLogic.doneKey(t, day.coerceIn(t.dayFrom, t.dayTo))].orEmpty()
                    else -> ""
                }
                if (note.isNotBlank()) Text("“$note”", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    val markDay = day.coerceIn(t.dayFrom, t.dayTo)
                    val doneMark = PlanLogic.isDone(d, t, markDay)
                    if (t.kind != TaskKind.CHECK) {
                        TextButton(onClick = { vm.openTask(t, markDay) }) { Text(stringResource(R.string.plan_go)) }
                    }
                    TextButton(onClick = { vm.setTaskDone(t, markDay, !doneMark) }) {
                        Text(stringResource(if (doneMark) R.string.plan_mark_undo else R.string.plan_mark))
                    }
                }
            }
        }
    }
}

@Composable
fun StepDialog(stepNumber: Int, onDismiss: () -> Unit) {
    val s = PlanContent.step(stepNumber)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.close)) } },
        title = { Text(stringResource(R.string.plan_step, s.number, s.title)) },
        text = { Text(s.body, style = MaterialTheme.typography.bodyLarge) },
    )
}
