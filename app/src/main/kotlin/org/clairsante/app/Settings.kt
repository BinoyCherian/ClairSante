package org.clairsante.app

import org.json.JSONArray
import android.content.Context
import java.util.Locale

/** The choices made on the settings screen. */
class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("clairsante_settings", Context.MODE_PRIVATE)

    var profile: String
        get() = prefs.getString("profile", "general")!!
        set(value) = prefs.edit().putString("profile", value).apply()

    fun phrases(profile: String): List<String> {
        val stored = prefs.getString("phrases_$profile", null)
        if (stored != null) return JSONArray(stored).let { list -> (0 until list.length()).map(list::getString) }
        return if (speech == "fr") listOf("Examen normal.", "Pas d'allergies connues.")
            else listOf("Examination normal.", "No known allergies.")
    }

    fun setPhrases(profile: String, phrases: List<String>) =
        prefs.edit().putString("phrases_$profile", JSONArray(phrases).toString()).apply()

    var authorName: String
        get() = prefs.getString("author_name", "")!!
        set(value) = prefs.edit().putString("author_name", value).apply()

    var authorRole: String
        get() = prefs.getString("author_role", "")!!
        set(value) = prefs.edit().putString("author_role", value).apply()

    var writer: String
        get() = prefs.getString("writer", RuleNoteWriter.id)!!
        set(value) = prefs.edit().putString("writer", value).apply()

    var locked: Boolean
        get() = prefs.getBoolean("locked", false)
        set(value) = prefs.edit().putBoolean("locked", value).apply()

    /** While the camera is open: the id of the unfinished visit, or -1 if nothing is written yet. */
    var photoFor: Long?
        get() = if (prefs.contains("photo_for")) prefs.getLong("photo_for", -1) else null
        set(value) = prefs.edit().apply { if (value == null) remove("photo_for") else putLong("photo_for", value) }.apply()

    /** One of APP_LANGUAGES. Follows the phone until chosen. */
    var speech: String
        get() = prefs.getString("speech", null) ?: Locale.getDefault().language.takeIf { it in APP_LANGUAGES } ?: "en"
        set(value) = prefs.edit().putString("speech", value).apply()
}
