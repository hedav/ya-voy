package com.yavoy.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.yavoy.app.R
import com.yavoy.app.data.PlanContent
import com.yavoy.app.data.PlanLogic
import com.yavoy.app.ui.AppViewModel
import com.yavoy.app.ui.components.BigButton
import com.yavoy.app.ui.components.BigTextField
import com.yavoy.app.ui.components.OverlayScaffold
import com.yavoy.app.ui.components.SectionTitle
import com.yavoy.app.ui.components.SoftButton
import com.yavoy.app.ui.components.SoftCard
import com.yavoy.app.ui.components.WizardProgress

@Composable
fun ReviewScreen(vm: AppViewModel, week: Int, onClose: () -> Unit) {
    val qs = PlanContent.reviewQuestions
    val answers = remember {
        mutableStateListOf<String>().apply { addAll(vm.data.reviews[week] ?: List(qs.size) { "" }) }
    }
    var step by rememberSaveable { mutableIntStateOf(0) }
    var finished by rememberSaveable { mutableStateOf(false) }

    BackHandler { if (step > 0 && !finished) step-- else onClose() }

    if (finished) {
        val from = vm.data.startEpochDay + (week - 1) * 7
        val recs = vm.data.records.count { it.epochDay in from until from + 7 }
        OverlayScaffold(
            title = stringResource(R.string.review_title, week), onBack = onClose,
            bottom = { BigButton(stringResource(R.string.close), onClose) },
        ) {
            Text(stringResource(R.string.review_end_title), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            SoftCard(color = MaterialTheme.colorScheme.primaryContainer) {
                Text(stringResource(R.string.review_end_days, PlanLogic.practicedInWeek(vm.data, week)), style = MaterialTheme.typography.titleMedium)
                if (recs > 0) Text(stringResource(R.string.review_end_records, recs), style = MaterialTheme.typography.titleMedium)
                answers.getOrNull(4)?.takeIf { it.isNotBlank() }?.let {
                    Text(stringResource(R.string.review_end_win, it), style = MaterialTheme.typography.bodyLarge)
                }
            }
            Text(stringResource(R.string.review_end_body), style = MaterialTheme.typography.bodyLarge)
        }
        return
    }

    OverlayScaffold(
        title = stringResource(R.string.review_title, week), onBack = onClose,
        bottom = {
            if (step < qs.lastIndex) BigButton(stringResource(R.string.next), { step++ })
            else BigButton(stringResource(R.string.review_finish), { vm.saveReview(week, answers.toList()); finished = true })
            if (step > 0) SoftButton(stringResource(R.string.previous), { step-- })
        },
    ) {
        WizardProgress(step + 1, qs.size, stringResource(R.string.review_q, step + 1, qs.size))
        Text(qs[step], style = MaterialTheme.typography.headlineSmall)
        BigTextField(answers[step], { answers[step] = it }, stringResource(R.string.review_hint), minLines = 4)
    }
}

@Composable
fun ExperimentScreen(vm: AppViewModel, onClose: () -> Unit) {
    var e by remember { mutableStateOf(vm.data.experiment) }
    BackHandler { onClose() }
    OverlayScaffold(
        title = stringResource(R.string.exp_title), onBack = onClose,
        bottom = { BigButton(stringResource(R.string.save), { vm.saveExperiment(e); onClose() }) },
    ) {
        Text(stringResource(R.string.exp_intro), style = MaterialTheme.typography.bodyLarge)
        SectionTitle(stringResource(R.string.exp_before))
        Labeled(R.string.exp_belief) { BigTextField(e.belief, { e = e.copy(belief = it) }, stringResource(R.string.exp_belief_hint), minLines = 2) }
        Labeled(R.string.exp_action) { BigTextField(e.action, { e = e.copy(action = it) }, stringResource(R.string.exp_action_hint), minLines = 2) }
        Labeled(R.string.exp_prediction) { BigTextField(e.prediction, { e = e.copy(prediction = it) }, "", minLines = 2) }
        SectionTitle(stringResource(R.string.exp_after))
        Labeled(R.string.exp_result) { BigTextField(e.result, { e = e.copy(result = it) }, "", minLines = 2) }
        Labeled(R.string.exp_learned) { BigTextField(e.learned, { e = e.copy(learned = it) }, "", minLines = 2) }
    }
}

@Composable
private fun Labeled(label: Int, field: @Composable () -> Unit) {
    Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
    field()
}

/** Escribir una nota de tarea, el patrón o la regla. */
@Composable
fun NoteScreen(vm: AppViewModel, taskId: String?, key: String, onClose: () -> Unit) {
    var text by rememberSaveable { mutableStateOf(vm.noteText(key)) }
    val task = taskId?.let { PlanContent.task(it) }
    val title = when (key) {
        AppViewModel.KEY_PATTERN -> stringResource(R.string.set_pattern)
        AppViewModel.KEY_RULE -> stringResource(R.string.set_rule)
        else -> stringResource(R.string.home_write)
    }
    val hint = when (key) {
        AppViewModel.KEY_PATTERN -> stringResource(R.string.ob_pattern_hint)
        AppViewModel.KEY_RULE -> stringResource(R.string.note_rule_hint)
        else -> task?.hint.orEmpty()
    }
    BackHandler { onClose() }
    OverlayScaffold(
        title = title, onBack = onClose,
        bottom = { BigButton(stringResource(R.string.save), { vm.saveNote(taskId, key, text); onClose() }, enabled = text.isNotBlank()) },
    ) {
        if (task != null) Text(task.text, style = MaterialTheme.typography.headlineSmall)
        if (task != null) {
            val s = PlanContent.step(task.step)
            Text(s.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        BigTextField(text, { text = it }, hint, minLines = 5)
    }
}
