package com.yavoy.app.data

/** Un registro de pensamiento (situación → pensamiento → emoción → conducta, y desde la semana 2 algo más). */
data class ThoughtRecord(
    val id: Long,
    val epochDay: Long,
    val situation: String = "",
    val thought: String = "",
    val emotions: List<String> = emptyList(),
    val intensity: Int = 5,
    val behavior: String = "",
    val distortions: List<String> = emptyList(),
    val balanced: String = "",
    /** Intensidad después (0–10), -1 si no se respondió. */
    val after: Int = -1,
)

data class Experiment(
    val belief: String = "",
    val action: String = "",
    val prediction: String = "",
    val result: String = "",
    val learned: String = "",
) {
    val planned get() = belief.isNotBlank() || action.isNotBlank() || prediction.isNotBlank()
    val finished get() = result.isNotBlank() || learned.isNotBlank()
}

enum class ReminderFreq(val key: String) {
    DAILY("daily"), WEEKDAYS("weekdays"), THREE("three");

    companion object {
        fun fromKey(k: String?) = entries.firstOrNull { it.key == k } ?: DAILY
    }
}

/** Todo lo que guarda la app, solo en el teléfono. */
data class AppData(
    val onboarded: Boolean = false,
    val pattern: String = "",
    val startEpochDay: Long = 0,
    val reminderOn: Boolean = true,
    val reminderHour: Int = 19,
    val reminderMinute: Int = 0,
    val reminderFreq: ReminderFreq = ReminderFreq.DAILY,
    /** system | light | dark */
    val theme: String = "system",
    val timerMinutes: Int = 10,
    val rule: String = "",
    /** Notas de tareas: clave = id de tarea (o id:día para las diarias). */
    val notes: Map<String, String> = emptyMap(),
    /** Tareas hechas: id (una vez) o id:día (diarias, día 1–28 del plan). */
    val done: Set<String> = emptySet(),
    /** Días (epochDay) en que practicaste algo. */
    val practiced: Set<Long> = emptySet(),
    val records: List<ThoughtRecord> = emptyList(),
    val draft: ThoughtRecord? = null,
    /** Revisión semanal: semana → 5 respuestas. */
    val reviews: Map<Int, List<String>> = emptyMap(),
    val experiment: Experiment = Experiment(),
    val lastOpenEpochDay: Long = 0,
    /** Fin del temporizador en curso (millis), 0 si no hay. */
    val timerEnd: Long = 0,
    val timerStartedMinutes: Int = 0,
)
