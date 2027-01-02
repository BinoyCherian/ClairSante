package org.clairsante.app

import org.json.JSONArray
import org.json.JSONObject

data class Entry(val id: Int, val text: String, val section: String)

/** A visit that has not been saved to a patient yet. */
data class Draft(
    val profile: String,
    val agreed: Boolean,
    val patientId: Long?,
    val entries: List<Entry>,
    val items: List<Item>,
    val extracted: Set<String>,
    val amends: Long? = null,
    val followUps: List<Planned> = emptyList(),
    val photos: List<Long> = emptyList(),
    /** Some of the note came from speech recognition. */
    val dictated: Boolean = false,
    /** The patient said no to being recorded. */
    val declined: Boolean = false,
    /** The professional dictated with the patient not present. */
    val alone: Boolean = false,
) {
    fun toJson(): String = JSONObject()
        .put("profile", profile)
        .put("agreed", agreed)
        .put("patient", patientId ?: -1L)
        .put("entries", JSONArray(entries.map { JSONObject().put("id", it.id).put("text", it.text).put("section", it.section) }))
        .put(
            "items",
            JSONArray(
                items.map {
                    JSONObject().put("kind", it.kind.name).put("values", JSONArray(it.values))
                        .put("source", it.source).put("confirmed", it.confirmed).put("status", it.status)
                },
            ),
        )
        .put("extracted", JSONArray(extracted.toList()))
        .put("amends", amends ?: -1L)
        .put(
            "followUps",
            JSONArray(
                followUps.map {
                    JSONObject().put("days", it.days).put("text", it.text).put("source", it.source).put("confirmed", it.confirmed)
                },
            ),
        )
        .put("photos", JSONArray(photos))
        .put("dictated", dictated)
        .put("declined", declined)
        .put("alone", alone)
        .toString()

    companion object {
        fun fromJson(json: String): Draft {
            val root = JSONObject(json)
            fun array(name: String) = root.getJSONArray(name)
            fun JSONArray.texts() = (0 until length()).map(::getString)
            return Draft(
                profile = root.getString("profile"),
                agreed = root.getBoolean("agreed"),
                patientId = root.getLong("patient").takeIf { it >= 0 },
                entries = (0 until array("entries").length()).map { array("entries").getJSONObject(it) }
                    .map { Entry(it.getInt("id"), it.getString("text"), it.getString("section")) },
                items = (0 until array("items").length()).map { array("items").getJSONObject(it) }.map {
                    Item(Kind.valueOf(it.getString("kind")), it.getJSONArray("values").texts(), it.getString("source"), it.getBoolean("confirmed"), it.optString("status"))
                },
                extracted = array("extracted").texts().toSet(),
                amends = root.optLong("amends", -1).takeIf { it >= 0 },
                followUps = root.optJSONArray("followUps")?.let { list ->
                    (0 until list.length()).map(list::getJSONObject).map {
                        Planned(it.getInt("days"), it.getString("text"), it.getString("source"), it.getBoolean("confirmed"))
                    }
                }.orEmpty(),
                photos = root.optJSONArray("photos")?.let { list -> (0 until list.length()).map(list::getLong) }.orEmpty(),
                dictated = root.optBoolean("dictated"),
                declined = root.optBoolean("declined"),
                alone = root.optBoolean("alone"),
            )
        }
    }
}

data class SavedDraft(val id: Long, val updatedAt: Long, val draft: Draft)
