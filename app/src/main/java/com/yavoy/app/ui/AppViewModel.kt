package com.yavoy.app.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yavoy.app.R
import com.yavoy.app.Reminders
import com.yavoy.app.data.AppData
import com.yavoy.app.data.Experiment
import com.yavoy.app.data.PlanContent
import com.yavoy.app.data.PlanLogic
import com.yavoy.app.data.PlanTask
import com.yavoy.app.data.ReminderFreq
import com.yavoy.app.data.Store
import com.yavoy.app.data.TaskKind
import com.yavoy.app.data.ThoughtRecord
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class Tab { HOME, PLAN, RECORDS, SETTINGS }

/** Pantallas que se abren encima de las pestañas. */
sealed interface Overlay {
    data object Rescue : Overlay
    data object RecordWizard : Overlay
    data class RecordDetail(val id: Long) : Overlay
    data class Review(val week: Int) : Overlay
    data object Experiment : Overlay
    /** Escribir: nota de tarea, patrón o regla. */
    data class Note(val taskId: String?, val key: String) : Overlay
    data object Help : Overlay
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val store = Store(app)

    var data by mutableStateOf(store.load())
        private set
    var today by mutableStateOf(LocalDate.now().toEpochDay())
        private set
    var tab by mutableStateOf(Tab.HOME)
    val overlays = mutableStateListOf<Overlay>()
    /** Mensaje amable que aparece un momento (celebración). */
    var toast by mutableStateOf<String?>(null)
        private set
    /** Llevaba 3 días o más sin abrir: se recibe con calma. */
    var welcomeBack by mutableStateOf(false)
        private set
    /** El temporizador terminó mientras la app estaba cerrada o en pantalla. */
    var timerJustFinished by mutableStateOf(false)
        private set

    private var toastJob: Job? = null

    val day get() = PlanLogic.planDay(data.startEpochDay, today)
    val week get() = PlanLogic.week(day)

    private fun update(f: (AppData) -> AppData) {
        data = f(data)
        store.save(data)
    }

    /** Al volver a la app: nuevo día, temporizador vencido, bienvenida si pasó tiempo. */
    fun onResume() {
        today = LocalDate.now().toEpochDay()
        if (data.onboarded && data.lastOpenEpochDay > 0 && today - data.lastOpenEpochDay >= 3) welcomeBack = true
        if (data.onboarded) update { it.copy(lastOpenEpochDay = today) }
        checkTimer()
    }

    fun open(o: Overlay) { overlays.add(o) }
    fun back(): Boolean {
        if (overlays.isNotEmpty()) { overlays.removeAt(overlays.lastIndex); return true }
        if (tab != Tab.HOME) { tab = Tab.HOME; return true }
        return false
    }
    fun closeOverlay(o: Overlay) { overlays.remove(o) }

    fun dismissWelcomeBack() { welcomeBack = false }

    private fun celebrate(msg: String? = null) {
        val list = getApplication<Application>().resources.getStringArray(R.array.celebrate)
        toast = msg ?: list.random()
        toastJob?.cancel()
        toastJob = viewModelScope.launch { delay(2800); toast = null }
    }

    private fun practiced(d: AppData) = d.copy(practiced = d.practiced + today)

    // ---------- Bienvenida ----------

    fun finishOnboarding(pattern: String, reminderOn: Boolean, hour: Int, minute: Int) {
        update {
            it.copy(
                onboarded = true,
                pattern = pattern.trim(),
                startEpochDay = today,
                lastOpenEpochDay = today,
                reminderOn = reminderOn,
                reminderHour = hour,
                reminderMinute = minute,
                done = if (pattern.isNotBlank()) it.done + "w1_patron" else it.done,
            )
        }
        Reminders.schedule(getApplication())
    }

    // ---------- Tareas ----------

    fun setTaskDone(task: PlanTask, day: Int, done: Boolean) {
        val key = PlanLogic.doneKey(task, day)
        update { d -> if (done) practiced(d.copy(done = d.done + key)) else d.copy(done = d.done - key) }
        if (done) celebrate()
    }

    /** Qué hacer al tocar "Vamos"/"Escribir" en una tarea. */
    fun openTask(task: PlanTask, day: Int) {
        welcomeBack = false
        when (task.kind) {
            TaskKind.CHECK -> setTaskDone(task, day, true)
            TaskKind.NOTE -> open(Overlay.Note(task.id, PlanLogic.doneKey(task, day)))
            TaskKind.PATTERN -> open(Overlay.Note(task.id, KEY_PATTERN))
            TaskKind.RULE -> open(Overlay.Note(task.id, KEY_RULE))
            TaskKind.RECORD -> open(Overlay.RecordWizard)
            TaskKind.RESCUE -> open(Overlay.Rescue)
            TaskKind.EXPERIMENT_PLAN, TaskKind.EXPERIMENT_RESULT -> open(Overlay.Experiment)
        }
    }

    fun noteText(key: String): String = when (key) {
        KEY_PATTERN -> data.pattern
        KEY_RULE -> data.rule
        else -> data.notes[key].orEmpty()
    }

    fun saveNote(taskId: String?, key: String, text: String) {
        val t = text.trim()
        update { d ->
            var n = when (key) {
                KEY_PATTERN -> d.copy(pattern = t)
                KEY_RULE -> d.copy(rule = t)
                else -> d.copy(notes = if (t.isEmpty()) d.notes - key else d.notes + (key to t))
            }
            val doneKey = when (key) {
                KEY_PATTERN -> "w1_patron"
                KEY_RULE -> "w3_regla"
                else -> if (taskId != null) key else null
            }
            if (doneKey != null && t.isNotEmpty()) n = practiced(n.copy(done = n.done + doneKey))
            n
        }
        if (t.isNotEmpty() && taskId != null) celebrate(getApplication<Application>().getString(R.string.note_saved))
    }

    // ---------- Registro ----------

    fun saveDraft(r: ThoughtRecord) {
        update { it.copy(draft = r) }
        toast = getApplication<Application>().getString(R.string.rec_draft_saved)
        toastJob?.cancel(); toastJob = viewModelScope.launch { delay(2500); toast = null }
    }

    /** Guarda el borrador sin avisar (al cambiar de paso). */
    fun keepDraft(r: ThoughtRecord) = update { it.copy(draft = r) }

    fun finishRecord(r: ThoughtRecord) {
        val rec = r.copy(epochDay = today)
        update { d ->
            val withRec = d.copy(records = d.records.filter { it.id != rec.id } + rec, draft = null)
            practiced(withRec.copy(done = PlanLogic.autoComplete(withRec, day, TaskKind.RECORD, rec)))
        }
        celebrate()
    }

    fun deleteRecord(id: Long) = update { d -> d.copy(records = d.records.filter { it.id != id }) }

    fun newRecord() = ThoughtRecord(id = System.currentTimeMillis(), epochDay = today)

    // ---------- Modo rescate ----------

    fun startTimer(minutes: Int) {
        val end = System.currentTimeMillis() + minutes * 60_000L
        timerJustFinished = false
        update { practiced(it.copy(timerEnd = end, timerStartedMinutes = minutes, timerMinutes = minutes)) }
        Reminders.scheduleTimerDone(getApplication(), end - System.currentTimeMillis())
    }

    fun stopTimer() {
        Reminders.cancelTimerDone(getApplication())
        update { it.copy(timerEnd = 0) }
        celebrate(getApplication<Application>().getString(R.string.timer_stopped))
    }

    /** Lo llama la pantalla cuando llega a 0, y onResume si terminó con la app cerrada. */
    fun checkTimer() {
        val end = data.timerEnd
        if (end > 0 && System.currentTimeMillis() >= end) {
            update { d ->
                val n = practiced(d.copy(timerEnd = 0))
                n.copy(done = PlanLogic.autoComplete(n, day, TaskKind.RESCUE))
            }
            timerJustFinished = true
            if (overlays.lastOrNull() != Overlay.Rescue) open(Overlay.Rescue)
        }
    }

    fun clearTimerFinished() { timerJustFinished = false }

    fun rule(): String = data.rule.ifBlank { PlanContent.defaultRule }

    // ---------- Revisión y experimento ----------

    fun saveReview(week: Int, answers: List<String>) =
        update { d -> practiced(d.copy(reviews = d.reviews + (week to answers))) }

    fun saveExperiment(e: Experiment) {
        update { d ->
            var done = d.done
            if (e.planned) done = done + "w4_experimento"
            if (e.finished) done = done + "w4_hacer"
            val n = d.copy(experiment = e, done = done)
            if (e.planned || e.finished) practiced(n) else n
        }
        celebrate(getApplication<Application>().getString(R.string.note_saved))
    }

    // ---------- Ajustes ----------

    fun setReminder(on: Boolean) { update { it.copy(reminderOn = on) }; Reminders.schedule(getApplication()) }
    fun setReminderTime(h: Int, m: Int) { update { it.copy(reminderHour = h, reminderMinute = m) }; Reminders.schedule(getApplication()) }
    fun setReminderFreq(f: ReminderFreq) = update { it.copy(reminderFreq = f) }
    fun setTheme(t: String) = update { it.copy(theme = t) }
    fun setTimerMinutes(m: Int) = update { it.copy(timerMinutes = m) }

    /** Nuevo mes con otro patrón: se queda el historial de registros. */
    fun newPlan(pattern: String) {
        update {
            it.copy(
                pattern = pattern.trim(), startEpochDay = today, done = if (pattern.isNotBlank()) setOf("w1_patron") else emptySet(),
                notes = emptyMap(), reviews = emptyMap(), experiment = Experiment(), rule = "", practiced = it.practiced,
            )
        }
        tab = Tab.HOME
    }

    fun deleteAll() {
        Reminders.cancelTimerDone(getApplication())
        store.clear()
        data = AppData()
        Reminders.schedule(getApplication())
        overlays.clear()
        tab = Tab.HOME
    }

    fun exportJson(): String = Store.toJson(data).toString(2)

    fun exportText(): String = buildString {
        val d = data
        appendLine("Ya voy — mis datos")
        appendLine()
        appendLine("Mi patrón: ${d.pattern}")
        if (d.rule.isNotBlank()) appendLine("Mi regla: ${d.rule}")
        appendLine("Días practicados este mes: ${PlanLogic.practicedInPlan(d)}")
        appendLine()
        if (d.notes.isNotEmpty()) {
            appendLine("== Lo que escribí ==")
            d.notes.forEach { (k, v) ->
                val t = PlanContent.task(k.substringBefore(':'))
                appendLine("• ${t?.text ?: k}${if (k.contains(':')) " (día ${k.substringAfter(':')})" else ""}")
                appendLine("  $v")
            }
            appendLine()
        }
        appendLine("== Registros de pensamientos ==")
        d.records.sortedBy { it.id }.forEach { r ->
            appendLine("— ${LocalDate.ofEpochDay(r.epochDay)}")
            appendLine("Situación: ${r.situation}")
            appendLine("Pensamiento: ${r.thought}")
            appendLine("Emoción: ${r.emotions.joinToString()} (${r.intensity}/10)")
            appendLine("Lo que hice: ${r.behavior}")
            if (r.distortions.isNotEmpty()) appendLine("Errores de pensamiento: ${r.distortions.mapNotNull { PlanContent.distortion(it)?.name }.joinToString()}")
            if (r.balanced.isNotBlank()) appendLine("Versión equilibrada: ${r.balanced}")
            if (r.after >= 0) appendLine("Después: ${r.after}/10")
            appendLine()
        }
        if (d.reviews.isNotEmpty()) {
            appendLine("== Revisiones semanales ==")
            d.reviews.toSortedMap().forEach { (w, ans) ->
                appendLine("Semana $w")
                PlanContent.reviewQuestions.forEachIndexed { i, q -> appendLine("$q\n  ${ans.getOrNull(i).orEmpty()}") }
                appendLine()
            }
        }
        val e = d.experiment
        if (e.planned || e.finished) {
            appendLine("== Experimento ==")
            appendLine("Creencia: ${e.belief}\nQué haré: ${e.action}\nQué creo que pasará: ${e.prediction}")
            appendLine("Qué pasó: ${e.result}\nQué aprendí: ${e.learned}")
        }
    }

    companion object {
        const val KEY_PATTERN = "__pattern"
        const val KEY_RULE = "__rule"
    }
}
