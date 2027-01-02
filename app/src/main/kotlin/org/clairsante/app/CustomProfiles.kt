package org.clairsante.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Departments changed on this phone replace the ones shipped with the app. */
object CustomProfiles {
    private fun file(context: Context) = File(context.filesDir, "profiles-custom.json")

    fun defaults(context: Context): List<Profile> =
        Profiles.parse(context.assets.open("profiles.json").bufferedReader().use { it.readText() })

    fun changed(context: Context): List<Profile> =
        file(context).takeIf { it.exists() }?.let { Profiles.parse(it.readText()) }.orEmpty()

    fun merge(defaults: List<Profile>, changed: List<Profile>): List<Profile> {
        val byId = changed.associateBy { it.id }
        return defaults.map { shipped ->
            val own = byId[shipped.id] ?: return@map shipped
            // The words for other languages are not edited on the phone, so they stay as shipped.
            val more = shipped.sections.associate { it.id to it.more }
            own.copy(sections = own.sections.map { it.copy(more = more[it.id].orEmpty()) })
        }
    }

    fun write(context: Context, profiles: List<Profile>) = file(context).writeText(toJson(profiles))

    fun toJson(profiles: List<Profile>): String = JSONObject().put(
        "profiles",
        JSONArray(
            profiles.map { profile ->
                JSONObject()
                    .put("id", profile.id)
                    .put("name", JSONObject(profile.names))
                    .put("items", JSONArray(profile.items.map { it.name }))
                    .put(
                        "sections",
                        JSONArray(
                            profile.sections.map {
                                JSONObject().put("id", it.id).put("priority", it.priority)
                                    .put("name", JSONObject(it.names)).put("keywords", JSONArray(it.keywords))
                            },
                        ),
                    )
            },
        ),
    ).toString()

    /** A heading as typed in the editor. Key words are stored the way sentences are compared. */
    fun edited(section: Section, language: String, name: String, keywords: String): Section {
        val names = if (name.isBlank() || name.trim() == section.name(language)) section.names
            else section.names + (language to name.trim())
        return section.copy(
            names = names,
            keywords = keywords.split(',', '，', '、').map(NoteSorter::normalise).filter { it.isNotEmpty() }.distinct(),
        )
    }
}
