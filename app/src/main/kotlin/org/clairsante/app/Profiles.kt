package org.clairsante.app

import org.json.JSONArray
import org.json.JSONObject

/** A heading of a note. [priority] decides which heading wins when several match. */
data class Section(
    val id: String,
    val names: Map<String, String>,
    val keywords: List<String>,
    val priority: Int,
    /** Further key words, used only when that language is being spoken. */
    val more: Map<String, List<String>> = emptyMap(),
) {
    fun name(language: String) = names[language] ?: names["en"] ?: id

    companion object {
        /** Where a sentence goes when no key word matches. */
        const val UNSORTED = "UNSORTED"
    }
}

/** What one department sees. Read from assets/profiles.json. */
data class Profile(val id: String, val names: Map<String, String>, val items: List<Kind>, val sections: List<Section>) {
    fun name(language: String) = names[language] ?: names["en"] ?: id
}

object Profiles {
    fun parse(json: String): List<Profile> = JSONObject(json).getJSONArray("profiles").objects().map { profile ->
        Profile(
            id = profile.getString("id"),
            names = profile.getJSONObject("name").strings(),
            items = profile.getJSONArray("items").texts().map(Kind::valueOf),
            sections = profile.getJSONArray("sections").objects().map {
                Section(it.getString("id"), it.getJSONObject("name").strings(), it.getJSONArray("keywords").texts(), it.getInt("priority"), it.more())
            },
        )
    }

    private fun JSONObject.more(): Map<String, List<String>> = optJSONObject("more")
        ?.let { all -> all.keys().asSequence().associateWith { all.getJSONArray(it).texts() } }
        .orEmpty()

    private fun JSONArray.objects() = (0 until length()).map(::getJSONObject)
    private fun JSONArray.texts() = (0 until length()).map(::getString)
    private fun JSONObject.strings() = keys().asSequence().associateWith(::getString)
}
