package com.yavoy.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.yavoy.app.R
import com.yavoy.app.data.PlanContent
import com.yavoy.app.data.PlanLogic
import com.yavoy.app.data.ThoughtRecord
import com.yavoy.app.ui.AppViewModel
import com.yavoy.app.ui.Overlay
import com.yavoy.app.ui.components.BigButton
import com.yavoy.app.ui.components.BigTextField
import com.yavoy.app.ui.components.LinkButton
import com.yavoy.app.ui.components.OverlayScaffold
import com.yavoy.app.ui.components.SectionTitle
import com.yavoy.app.ui.components.SoftButton
import com.yavoy.app.ui.components.SoftCard
import com.yavoy.app.ui.components.WizardProgress
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateFmt = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale("es"))
fun prettyDate(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(dateFmt).replaceFirstChar { it.uppercase() }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecordsScreen(vm: AppViewModel) {
    val d = vm.data
    val records = d.records.sortedByDescending { it.id }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { Text(stringResource(R.string.rec_title), style = MaterialTheme.typography.headlineMedium) }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (d.draft != null) BigButton(stringResource(R.string.rec_continue_draft), { vm.open(Overlay.RecordWizard) })
                else BigButton(stringResource(R.string.rec_new), { vm.open(Overlay.RecordWizard) })
            }
        }
        if (records.isEmpty()) {
            item { SoftCard { Text(stringResource(R.string.rec_empty), style = MaterialTheme.typography.bodyLarge) } }
        } else {
            item {
                SoftCard {
                    SectionTitle(stringResource(R.string.rec_summary_title))
                    SummaryLine(R.string.rec_summary_emotions, PlanLogic.topCounts(records.flatMap { it.emotions }))
                    SummaryLine(
                        R.string.rec_summary_distortions,
                        PlanLogic.topCounts(records.flatMap { r -> r.distortions.mapNotNull { PlanContent.distortion(it)?.name } }),
                    )
                    SummaryLine(R.string.rec_summary_situations, PlanLogic.topCounts(records.map { it.situation }, 2))
                    SummaryLine(R.string.rec_summary_thoughts, PlanLogic.topCounts(records.map { it.thought }, 2))
                }
            }
            item { SectionTitle(stringResource(R.string.rec_history)) }
            items(records, key = { it.id }) { r ->
                SoftCard(Modifier.clickable { vm.open(Overlay.RecordDetail(r.id)) }) {
                    Text(prettyDate(r.epochDay), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(r.situation.ifBlank { r.thought }, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                    if (r.thought.isNotBlank()) Text("“${r.thought}”", style = MaterialTheme.typography.bodyMedium, maxLines = 2)
                    if (r.emotions.isNotEmpty()) Text(
                        "${r.emotions.joinToString()} · ${r.intensity}/10" + if (r.after >= 0) " → ${r.after}/10" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryLine(label: Int, values: List<Pair<String, Int>>) {
    if (values.isEmpty()) return
    Column {
        Text(stringResource(label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(values.joinToString(" · ") { (v, n) -> if (n > 1) "$v (${n})" else v }, style = MaterialTheme.typography.bodyLarge)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecordWizardScreen(vm: AppViewModel, onClose: () -> Unit) {
    // Desde la semana 2 el registro es completo (7 pasos).
    val full = vm.week >= 2
    val total = if (full) 7 else 4
    var r by remember { mutableStateOf(vm.data.draft ?: vm.newRecord()) }
    var step by rememberSaveable { mutableIntStateOf(1) }
    var otherEmotion by rememberSaveable { mutableStateOf("") }

    fun hasContent() = r.situation.isNotBlank() || r.thought.isNotBlank() || r.behavior.isNotBlank() || r.emotions.isNotEmpty()
    fun leave() { if (hasContent()) vm.saveDraft(r); onClose() }
    fun go(to: Int) { if (hasContent()) vm.keepDraft(r); step = to }

    BackHandler { if (step > 1) go(step - 1) else leave() }

    OverlayScaffold(
        title = stringResource(R.string.rec_title),
        onBack = { leave() },
        bottom = {
            if (step < total) BigButton(stringResource(R.string.next), { go(step + 1) })
            else BigButton(stringResource(R.string.rec_finish), {
                val emo = if (otherEmotion.isNotBlank()) r.emotions + otherEmotion.trim() else r.emotions
                vm.finishRecord(r.copy(emotions = emo.distinct())); onClose()
            })
            if (step > 1) SoftButton(stringResource(R.string.previous), { go(step - 1) })
            if (hasContent()) LinkButton(stringResource(R.string.rec_save_later)) { leave() }
        },
    ) {
        WizardProgress(step, total, stringResource(R.string.rec_step, step, total))
        when (step) {
            1 -> Question(R.string.rec_q1) { BigTextField(r.situation, { r = r.copy(situation = it) }, stringResource(R.string.rec_q1_hint)) }
            2 -> Question(R.string.rec_q2) { BigTextField(r.thought, { r = r.copy(thought = it) }, stringResource(R.string.rec_q2_hint)) }
            3 -> Question(R.string.rec_q3) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    PlanContent.emotions.forEach { e ->
                        val sel = e in r.emotions
                        FilterChip(
                            selected = sel,
                            onClick = { r = r.copy(emotions = if (sel) r.emotions - e else r.emotions + e) },
                            label = { Text(e, style = MaterialTheme.typography.bodyMedium) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer),
                        )
                    }
                }
                BigTextField(otherEmotion, { otherEmotion = it }, stringResource(R.string.rec_q3_other), minLines = 1)
                Intensity(r.intensity) { r = r.copy(intensity = it) }
            }
            4 -> Question(R.string.rec_q4) { BigTextField(r.behavior, { r = r.copy(behavior = it) }, stringResource(R.string.rec_q4_hint)) }
            5 -> Question(R.string.rec_q5) {
                Text(stringResource(R.string.rec_q5_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                PlanContent.distortions.forEach { dist ->
                    val sel = dist.id in r.distortions
                    FilterChip(
                        selected = sel,
                        onClick = { r = r.copy(distortions = if (sel) r.distortions - dist.id else r.distortions + dist.id) },
                        label = {
                            Column {
                                Text(dist.name, style = MaterialTheme.typography.titleMedium)
                                Text(dist.sounds, style = MaterialTheme.typography.bodyMedium)
                            }
                        },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer),
                    )
                }
            }
            6 -> Question(R.string.rec_q6) {
                if (r.thought.isNotBlank()) Text("“${r.thought}”", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                SoftCard(color = MaterialTheme.colorScheme.tertiaryContainer) {
                    Text(stringResource(R.string.plan_help_questions), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    PlanContent.helpQuestions.forEach { Text("• $it", color = MaterialTheme.colorScheme.onTertiaryContainer) }
                    r.distortions.mapNotNull { PlanContent.distortion(it) }.forEach {
                        Text("• ${it.question}", color = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                }
                BigTextField(r.balanced, { r = r.copy(balanced = it) }, stringResource(R.string.rec_q6_hint))
            }
            7 -> Question(R.string.rec_q7) {
                val v = if (r.after < 0) r.intensity else r.after
                Intensity(v) { r = r.copy(after = it) }
                if (r.after < 0) LaunchAfterDefault { r = r.copy(after = v) }
            }
        }
    }
}

/** Al llegar al último paso, la intensidad "después" arranca en la de antes. */
@Composable
private fun LaunchAfterDefault(set: () -> Unit) {
    androidx.compose.runtime.LaunchedEffect(Unit) { set() }
}

@Composable
private fun Question(title: Int, content: @Composable () -> Unit) {
    Text(stringResource(title), style = MaterialTheme.typography.headlineSmall)
    content()
}

@Composable
private fun Intensity(value: Int, onChange: (Int) -> Unit) {
    val label = stringResource(R.string.rec_intensity, value)
    Text(label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    Slider(
        value = value.toFloat(),
        onValueChange = { onChange(it.toInt()) },
        valueRange = 0f..10f,
        steps = 9,
        modifier = Modifier.semantics { stateDescription = label },
    )
}

@Composable
fun RecordDetailScreen(vm: AppViewModel, id: Long, onClose: () -> Unit) {
    val r: ThoughtRecord? = vm.data.records.firstOrNull { it.id == id }
    if (r == null) {
        androidx.compose.runtime.LaunchedEffect(Unit) { onClose() }
        return
    }
    BackHandler { onClose() }
    OverlayScaffold(
        title = prettyDate(r.epochDay),
        onBack = onClose,
        bottom = { LinkButton(stringResource(R.string.rec_delete)) { vm.deleteRecord(id); onClose() } },
    ) {
        Field(R.string.rec_label_situation, r.situation)
        Field(R.string.rec_label_thought, r.thought)
        Field(R.string.rec_label_emotion, if (r.emotions.isEmpty()) "" else "${r.emotions.joinToString()} · ${r.intensity}/10")
        Field(R.string.rec_label_behavior, r.behavior)
        Field(R.string.rec_label_distortions, r.distortions.mapNotNull { PlanContent.distortion(it)?.name }.joinToString())
        Field(R.string.rec_label_balanced, r.balanced)
        if (r.after >= 0) Text(stringResource(R.string.rec_after, r.after), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun Field(label: Int, value: String) {
    if (value.isBlank()) return
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(stringResource(label), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
