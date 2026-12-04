package com.yavoy.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Guarda todo en SharedPreferences como un JSON (igual que Spur: sin servidor, sin cuentas).
 * El mismo JSON sirve para exportar.
 */
class Store(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("ya_voy", Context.MODE_PRIVATE)

    fun load(): AppData = sp.getString(KEY, null)?.let {
        runCatching { fromJson(JSONObject(it)) }.getOrNull()
    } ?: AppData()

    fun save(data: AppData) {
        sp.edit().putString(KEY, toJson(data).toString()).apply()
    }

    fun clear() {
        sp.edit().clear().apply()
    }

    companion object {
        private const val KEY = "data"

        fun toJson(d: AppData): JSONObject = JSONObject().apply {
            put("version", 1)
            put("onboarded", d.onboarded)
            put("pattern", d.pattern)
            put("startEpochDay", d.startEpochDay)
            put("reminderOn", d.reminderOn)
            put("reminderHour", d.reminderHour)
            put("reminderMinute", d.reminderMinute)
            put("reminderFreq", d.reminderFreq.key)
            put("theme", d.theme)
            put("timerMinutes", d.timerMinutes)
            put("rule", d.rule)
            put("notes", JSONObject().apply { d.notes.forEach { (k, v) -> put(k, v) } })
            put("done", JSONArray(d.done.toList()))
            put("practiced", JSONArray(d.practiced.sorted()))
            put("records", JSONArray(d.records.map { recordJson(it) }))
            d.draft?.let { put("draft", recordJson(it)) }
            put("reviews", JSONObject().apply { d.reviews.forEach { (k, v) -> put(k.toString(), JSONArray(v)) } })
            put("experiment", JSONObject().apply {
                put("belief", d.experiment.belief)
                put("action", d.experiment.action)
                put("prediction", d.experiment.prediction)
                put("result", d.experiment.result)
                put("learned", d.experiment.learned)
            })
            put("lastOpenEpochDay", d.lastOpenEpochDay)
            put("timerEnd", d.timerEnd)
            put("timerStartedMinutes", d.timerStartedMinutes)
        }

        private fun recordJson(r: ThoughtRecord) = JSONObject().apply {
            put("id", r.id)
            put("epochDay", r.epochDay)
            put("situation", r.situation)
            put("thought", r.thought)
            put("emotions", JSONArray(r.emotions))
            put("intensity", r.intensity)
            put("behavior", r.behavior)
            put("distortions", JSONArray(r.distortions))
            put("balanced", r.balanced)
            put("after", r.after)
        }

        private fun JSONArray?.strings(): List<String> =
            if (this == null) emptyList() else (0 until length()).map { getString(it) }

        private fun record(o: JSONObject) = ThoughtRecord(
            id = o.optLong("id"),
            epochDay = o.optLong("epochDay"),
            situation = o.optString("situation"),
            thought = o.optString("thought"),
            emotions = o.optJSONArray("emotions").strings(),
            intensity = o.optInt("intensity", 5),
            behavior = o.optString("behavior"),
            distortions = o.optJSONArray("distortions").strings(),
            balanced = o.optString("balanced"),
            after = o.optInt("after", -1),
        )

        fun fromJson(o: JSONObject): AppData {
            val notes = o.optJSONObject("notes")?.let { n -> n.keys().asSequence().associateWith { n.getString(it) } } ?: emptyMap()
            val practiced = o.optJSONArray("practiced")?.let { a -> (0 until a.length()).map { a.getLong(it) }.toSet() } ?: emptySet()
            val records = o.optJSONArray("records")?.let { a -> (0 until a.length()).map { record(a.getJSONObject(it)) } } ?: emptyList()
            val reviews = o.optJSONObject("reviews")?.let { r ->
                r.keys().asSequence().associate { it.toInt() to r.getJSONArray(it).strings() }
            } ?: emptyMap()
            val e = o.optJSONObject("experiment")
            return AppData(
                onboarded = o.optBoolean("onboarded"),
                pattern = o.optString("pattern"),
                startEpochDay = o.optLong("startEpochDay"),
                reminderOn = o.optBoolean("reminderOn", true),
                reminderHour = o.optInt("reminderHour", 19),
                reminderMinute = o.optInt("reminderMinute", 0),
                reminderFreq = ReminderFreq.fromKey(o.optString("reminderFreq")),
                theme = o.optString("theme", "system"),
                timerMinutes = o.optInt("timerMinutes", 10),
                rule = o.optString("rule"),
                notes = notes,
                done = o.optJSONArray("done").strings().toSet(),
                practiced = practiced,
                records = records,
                draft = o.optJSONObject("draft")?.let { record(it) },
                reviews = reviews,
                experiment = Experiment(
                    belief = e?.optString("belief").orEmpty(),
                    action = e?.optString("action").orEmpty(),
                    prediction = e?.optString("prediction").orEmpty(),
                    result = e?.optString("result").orEmpty(),
                    learned = e?.optString("learned").orEmpty(),
                ),
                lastOpenEpochDay = o.optLong("lastOpenEpochDay"),
                timerEnd = o.optLong("timerEnd"),
                timerStartedMinutes = o.optInt("timerStartedMinutes"),
            )
        }
    }
}
