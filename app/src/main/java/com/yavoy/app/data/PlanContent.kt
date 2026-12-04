package com.yavoy.app.data

/**
 * Todo el contenido del plan de 4 semanas en un solo lugar, para editarlo fácil.
 * Los textos de botones y pantallas están en res/values/strings.xml.
 */

/** Qué pasa al tocar una tarea. */
enum class TaskKind {
    /** Se marca con un toque. */
    CHECK,
    /** Abre un cuadro para escribir (se guarda en notas). */
    NOTE,
    /** Escribir tu patrón (Ajustes › Mi patrón). */
    PATTERN,
    /** Escribir la regla "si pasa X, hago Y" (la usa el modo rescate). */
    RULE,
    /** Abre el registro de pensamientos; se marca sola al guardar uno ese día. */
    RECORD,
    /** Abre el modo rescate; se marca sola al terminar el temporizador ese día. */
    RESCUE,
    /** Experimento de la semana 4: diseñarlo. */
    EXPERIMENT_PLAN,
    /** Experimento de la semana 4: comparar lo esperado con lo que pasó. */
    EXPERIMENT_RESULT,
}

data class PlanTask(
    val id: String,
    val week: Int,
    val dayFrom: Int,
    val dayTo: Int,
    val text: String,
    val step: Int,
    val kind: TaskKind,
    /** Pregunta o ejemplo que aparece al escribir (solo NOTE). */
    val hint: String = "",
    /** Solo RECORD: cuenta si el registro tiene marcada una distorsión. */
    val needsDistortion: Boolean = false,
) {
    /** Se repite cada día del rango (se marca por día). */
    val daily: Boolean get() = dayTo > dayFrom && kind != TaskKind.EXPERIMENT_RESULT
}

data class PlanWeek(val number: Int, val title: String, val goal: String)

data class Step(val number: Int, val title: String, val body: String)

data class Distortion(val id: String, val name: String, val sounds: String, val question: String)

object PlanContent {

    const val TOTAL_DAYS = 28

    val idea = "Lo que piensas cambia lo que sientes, y eso cambia lo que haces. " +
        "El autosabotaje es un círculo: situación → pensamiento → emoción → conducta → alivio rápido → " +
        "el problema crece y confirma “no soy capaz” → vuelve a empezar.\n\n" +
        "No hace falta más disciplina: basta con cortar el círculo en cualquier punto."

    val rules = listOf(
        "Trabaja un solo patrón a la vez.",
        "Pocos minutos todos los días valen más que una hora una vez.",
        "Fallar un día es información, no fracaso. Retoma al día siguiente.",
    )

    val weeks = listOf(
        PlanWeek(1, "Observar (sin cambiar nada)", "Ver tu patrón por escrito."),
        PlanWeek(2, "Entender y cuestionar", "Descubrir para qué te sirve el patrón y empezar a responderle."),
        PlanWeek(3, "Cambiar el entorno y actuar", "Hacer difícil la conducta de siempre y fácil la nueva."),
        PlanWeek(4, "Experimentar y consolidar", "Poner a prueba tu creencia y dejar un sistema que funcione solo."),
    )

    val steps = listOf(
        Step(1, "Elige un solo patrón", "Una frase concreta y observable. Ej.: “Cuando tengo que hacer el informe, agarro el celular y pierdo una hora”."),
        Step(2, "Detecta el disparador", "Cuándo, dónde, con quién y qué sentiste justo antes."),
        Step(3, "Atrapa el pensamiento automático", "¿Qué se te pasó por la cabeza justo antes? Ej.: “No sé por dónde empezar”."),
        Step(4, "Busca la “ganancia oculta”", "¿De qué te protege esa conducta? Ej.: “Si no lo hago, nadie puede juzgar que lo hice mal”."),
        Step(5, "Cuestiona el pensamiento", "Escribe una versión más equilibrada. Ej.: “Un borrador imperfecto es avance”."),
        Step(6, "Prepara el entorno y una alternativa", "Haz difícil lo malo y fácil lo bueno. Regla: “Si me dan ganas de agarrar el celular, trabajo 10 minutos y después decido”."),
        Step(7, "Revísalo con amabilidad", "¿Qué pasó y qué ajusto? Sin insultarte."),
    )

    val tasks = listOf(
        // Semana 1 — Observar
        PlanTask("w1_patron", 1, 1, 1, "Escribe tu patrón en una frase concreta.", 1, TaskKind.PATTERN),
        PlanTask("w1_registro", 1, 1, 7, "Cuando notes que te saboteas, regístralo: situación, pensamiento, emoción y qué hiciste.", 3, TaskKind.RECORD),
        PlanTask("w1_noche", 1, 1, 7, "En la noche, 5 minutos para revisar el día.", 7, TaskKind.CHECK),
        PlanTask("w1_resumen", 1, 7, 7, "Anota los 2 disparadores y los 2 pensamientos que más se repiten.", 2, TaskKind.NOTE,
            hint = "Disparadores: …\nPensamientos: …"),
        // Semana 2 — Entender y cuestionar
        PlanTask("w2_ganancia", 2, 8, 8, "Escribe tu “ganancia oculta”: ¿de qué te protege el patrón?", 4, TaskKind.NOTE,
            hint = "Ej.: “Si no lo hago, nadie puede juzgar que lo hice mal”."),
        PlanTask("w2_registro", 2, 8, 14, "Registro completo, con el pensamiento equilibrado y cómo te sientes después.", 5, TaskKind.RECORD),
        PlanTask("w2_distorsion", 2, 8, 14, "En cada registro, marca qué error de pensamiento aparece.", 5, TaskKind.RECORD, needsDistortion = true),
        PlanTask("w2_tres", 2, 14, 14, "Escribe 3 pensamientos equilibrados para tus situaciones más comunes.", 5, TaskKind.NOTE,
            hint = "Uno por línea. Ej.: “Un borrador imperfecto es avance”."),
        // Semana 3 — Cambiar el entorno y actuar
        PlanTask("w3_entorno", 3, 15, 15, "Haz 2 cambios en tu entorno (celular en otra habitación, bloquear apps…).", 6, TaskKind.NOTE,
            hint = "¿Qué 2 cambios hiciste?"),
        PlanTask("w3_regla", 3, 15, 15, "Escribe tu regla “si pasa X, hago Y”.", 6, TaskKind.RULE),
        PlanTask("w3_diez", 3, 15, 21, "Usa la regla de los 10 minutos al menos una vez.", 6, TaskKind.RESCUE),
        PlanTask("w3_logros", 3, 15, 21, "Anota también las veces que sí lo lograste.", 7, TaskKind.NOTE,
            hint = "¿Qué salió bien hoy, aunque sea pequeño?"),
        // Semana 4 — Experimentar y consolidar
        PlanTask("w4_experimento", 4, 22, 22, "Diseña un experimento: creencia, qué harás y qué crees que pasará.", 5, TaskKind.EXPERIMENT_PLAN),
        PlanTask("w4_hacer", 4, 22, 26, "Haz el experimento y compara lo esperado con lo que pasó.", 5, TaskKind.EXPERIMENT_RESULT),
        PlanTask("w4_reto", 4, 22, 28, "Sube un poco el reto: 20 minutos en lugar de 10.", 6, TaskKind.RESCUE),
        PlanTask("w4_mantenimiento", 4, 28, 28, "Escribe tu plan de mantenimiento.", 7, TaskKind.NOTE,
            hint = "Herramientas que sigo usando:\nSeñales de que el patrón vuelve:\nQué haré entonces:"),
        PlanTask("w4_decidir", 4, 28, 28, "Decide si sigues con este patrón o eliges uno nuevo (lo puedes cambiar en Ajustes).", 7, TaskKind.CHECK),
    )

    val distortions = listOf(
        Distortion("todo_nada", "Todo o nada", "“Si no queda perfecto, no sirve”", "¿Hay un punto medio entre perfecto y desastre?"),
        Distortion("catastrofizar", "Catastrofizar", "“Si fallo, va a ser terrible”", "¿Qué es lo más probable que pase, no lo peor?"),
        Distortion("adivinar", "Adivinar el futuro", "“Me va a salir mal”", "¿Qué pruebas tengo? ¿Siempre me ha salido mal?"),
        Distortion("leer_mente", "Leer la mente", "“Van a pensar que soy incapaz”", "¿Me lo dijeron, o lo estoy suponiendo?"),
        Distortion("deberia", "Los “debería”", "“Debería poder hacerlo sin esfuerzo”", "¿Quién dice que debería? ¿Le exigiría eso a otro?"),
        Distortion("etiquetarse", "Etiquetarse", "“Soy un desastre”", "¿Es lo que soy, o algo que hice una vez?"),
        Distortion("descartar", "Descartar lo positivo", "“Eso me salió bien de suerte”", "¿Qué hice yo para que saliera bien?"),
    )

    val helpQuestions = listOf(
        "¿Qué le diría a un amigo que pensara esto?",
        "¿Qué pruebas tengo a favor y en contra?",
        "¿Cuál es el paso más pequeño que sí puedo hacer ahora?",
    )

    val emotions = listOf("Ansiedad", "Miedo", "Frustración", "Culpa", "Vergüenza", "Tristeza", "Cansancio", "Aburrimiento", "Rabia", "Abrumado/a")

    val reviewQuestions = listOf(
        "¿Cuántas veces me saboteé esta semana, comparado con la anterior?",
        "¿Qué disparador y qué pensamiento se repitieron más?",
        "¿Qué herramienta me funcionó mejor?",
        "¿Qué no funcionó y qué voy a ajustar?",
        "¿Qué logré, aunque sea pequeño?",
    )

    const val defaultRule = "Trabajo 10 minutos y después decido."

    val whenToAskForHelp = listOf(
        "El patrón te genera problemas serios en el trabajo, los estudios, la salud o tus relaciones.",
        "Después de 4 semanas no notas ningún cambio, aunque hiciste las tareas.",
        "Aparecen tristeza, ansiedad o desgano casi todos los días.",
        "El autosabotaje incluye alcohol, drogas, atracones u otras conductas que te hacen daño.",
    )

    fun step(n: Int) = steps.first { it.number == n }
    fun task(id: String) = tasks.firstOrNull { it.id == id }
    fun distortion(id: String) = distortions.firstOrNull { it.id == id }
}
