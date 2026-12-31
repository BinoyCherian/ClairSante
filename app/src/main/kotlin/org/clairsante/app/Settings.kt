package org.clairsante.app

import android.content.Context
import java.util.Locale

/** The choices made on the settings screen. */
class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("clairsante_settings", Context.MODE_PRIVATE)

    var profile: String
        get() = prefs.getString("profile", "general")!!
        set(value) = prefs.edit().putString("profile", value).apply()

    /** "en" or "fr". Follows the phone until chosen. */
    var speech: String
        get() = prefs.getString("speech", null) ?: if (Locale.getDefault().language == "fr") "fr" else "en"
        set(value) = prefs.edit().putString("speech", value).apply()
}
