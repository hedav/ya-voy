package com.yavoy.app.data

/** Cálculos del plan, sin Android, para poder probarlos. */
object PlanLogic {

    /** Día del plan (1, 2, …). Puede pasar de 28 cuando el mes terminó. */
    fun planDay(startEpochDay: Long, today: Long): Int =
        (today - startEpochDay + 1).coerceAtLeast(1).toInt()

    /** Semana actual (1–4). Después del día 28 se queda en la 4. */
    fun week(day: Int): Int = ((day.coerceIn(1, PlanContent.TOTAL_DAYS) - 1) / 7) + 1

    fun doneKey(task: PlanTask, day: Int): String = if (task.daily) "${task.id}:$day" else task.id

    fun isDone(data: AppData, task: PlanTask, day: Int): Boolean = doneKey(task, day) in data.done

    /** Cuántos días del rango de una tarea diaria se marcaron. */
    fun dailyCount(data: AppData, task: PlanTask): Int =
        (task.dayFrom..task.dayTo).count { "${task.id}:$it" in data.done }

    /** Tareas que corresponden a un día. */
    fun tasksForDay(day: Int): List<PlanTask> =
        PlanContent.tasks.filter { day in it.dayFrom..it.dayTo }

    /**
     * La tarea de hoy: la primera del día que falta. Si todas están hechas, null
     * (“Hoy ya diste tu paso”). Fuera del mes también null.
     */
    fun todayTask(data: AppData, day: Int): PlanTask? {
        if (day > PlanContent.TOTAL_DAYS) return null
        return tasksForDay(day).firstOrNull { !isDone(data, it, day) }
    }

    /** Una tarea de un día que ya pasó y no se hizo: no es “atrasada”, es opcional. */
    fun isOptionalPast(data: AppData, task: PlanTask, day: Int): Boolean =
        !task.daily && task.dayTo < day && !isDone(data, task, day)

    /** Días practicados dentro del mes del plan (métrica principal, no se “rompe”). */
    fun practicedInPlan(data: AppData): Int =
        data.practiced.count { it >= data.startEpochDay && it < data.startEpochDay + PlanContent.TOTAL_DAYS }

    fun practicedInWeek(data: AppData, week: Int): Int {
        val from = data.startEpochDay + (week - 1) * 7
        return data.practiced.count { it in from until from + 7 }
    }

    /** Marca las tareas diarias que se cumplen solas (registro guardado, temporizador terminado). */
    fun autoComplete(data: AppData, day: Int, kind: TaskKind, record: ThoughtRecord? = null): Set<String> {
        val keys = tasksForDay(day)
            .filter { it.kind == kind && it.daily }
            .filter { !it.needsDistortion || (record?.distortions?.isNotEmpty() == true) }
            .map { doneKey(it, day) }
        return data.done + keys
    }

    /** Lo que más se repite: emociones, distorsiones y textos (sin mayúsculas ni puntos). */
    fun topCounts(values: List<String>, limit: Int = 3): List<Pair<String, Int>> =
        values.map { it.trim() }.filter { it.isNotEmpty() }
            .groupBy { it.lowercase().trimEnd('.', '!', '?') }
            .map { (_, v) -> v.first() to v.size }
            .sortedByDescending { it.second }
            .take(limit)

    /** Pensamientos equilibrados guardados (del registro y de la tarea del día 14), sin repetir. */
    fun balancedThoughts(data: AppData): List<String> {
        val fromNote = data.notes["w2_tres"].orEmpty().lines()
        val fromRecords = data.records.sortedByDescending { it.id }.map { it.balanced }
        return (fromNote + fromRecords).map { it.trim().trimStart('-', '•', '*', ' ') }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
    }
}
