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

    var locked: Boolean
        get() = prefs.getBoolean("locked", false)
        set(value) = prefs.edit().putBoolean("locked", value).apply()

    /** One of APP_LANGUAGES. Follows the phone until chosen. */
    var speech: String
        get() = prefs.getString("speech", null) ?: Locale.getDefault().language.takeIf { it in APP_LANGUAGES } ?: "en"
        set(value) = prefs.edit().putString("speech", value).apply()
}
