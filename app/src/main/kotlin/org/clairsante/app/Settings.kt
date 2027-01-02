package org.clairsante.app

import org.json.JSONArray
import android.content.Context
import java.util.Locale

/** What is offered until the user writes their own, in the language being dictated. */
internal val DEFAULT_PHRASES = mapOf(
    "en" to listOf("Examination normal.", "No known allergies."),
    "fr" to listOf("Examen normal.", "Pas d'allergies connues."),
    "es" to listOf("Exploración normal.", "Sin alergias conocidas."),
    "de" to listOf("Untersuchung unauffällig.", "Keine bekannten Allergien."),
    "it" to listOf("Esame obiettivo nella norma.", "Nessuna allergia nota."),
    "nl" to listOf("Onderzoek zonder afwijkingen.", "Geen bekende allergieën."),
    "pt" to listOf("Exame normal.", "Sem alergias conhecidas."),
    "pl" to listOf("Badanie bez odchyleń.", "Brak znanych alergii."),
    "ro" to listOf("Examen clinic normal.", "Fără alergii cunoscute."),
    "uk" to listOf("Огляд без відхилень.", "Відомих алергій немає."),
    "zh" to listOf("检查未见异常。", "无已知过敏。"),
    "ja" to listOf("診察所見は正常です。", "既知のアレルギーはありません。"),
    "hi" to listOf("जाँच सामान्य है।", "कोई ज्ञात एलर्जी नहीं।"),
    "ml" to listOf("പരിശോധന സാധാരണ നിലയിലാണ്.", "അറിയപ്പെടുന്ന അലർജികളില്ല."),
    "ta" to listOf("பரிசோதனை இயல்பாக உள்ளது.", "அறியப்பட்ட ஒவ்வாமைகள் இல்லை."),
)

/** The choices made on the settings screen. */
class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("clairsante_settings", Context.MODE_PRIVATE)

    var profile: String
        get() = prefs.getString("profile", "general")!!
        set(value) = prefs.edit().putString("profile", value).apply()

    fun phrases(profile: String): List<String> {
        val stored = prefs.getString("phrases_$profile", null)
        if (stored != null) return JSONArray(stored).let { list -> (0 until list.length()).map(list::getString) }
        return DEFAULT_PHRASES[speech] ?: DEFAULT_PHRASES.getValue("en")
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
