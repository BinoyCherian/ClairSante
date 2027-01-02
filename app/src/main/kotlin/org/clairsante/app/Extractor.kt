package org.clairsante.app

enum class Kind(val title: Int, val labels: List<Int>) {
    // The labels are the fields; the doctor can edit each one.
    ALLERGY(R.string.kind_allergy, listOf(R.string.substance, R.string.status)),
    MEDICATION(R.string.kind_medication, listOf(R.string.name, R.string.dose, R.string.unit, R.string.details)),
    OBSERVATION(R.string.kind_observation, listOf(R.string.obs_type, R.string.value, R.string.unit)),
    TEST(R.string.kind_test, listOf(R.string.test_name, R.string.result, R.string.unit_range)),
    IMAGING(R.string.kind_imaging, listOf(R.string.exam, R.string.report)),
}

/** Stored as the substance of "no known allergies". */
const val ANY_KNOWN = "any known"

/** Stored codes. A prescription is not proof that a medicine was taken or given. */
val MEDICINE_STATUSES = listOf("taking", "given", "stopped")

/** A suggestion. Nothing is saved until the doctor has ticked it. */
data class Item(
    val kind: Kind,
    val values: List<String>,
    val source: String,
    val confirmed: Boolean = false,
    /** For a medicine: one of MEDICINE_STATUSES, or empty when not said. */
    val status: String = "",
) {
    val complete: Boolean
        get() = when (kind) {
            Kind.ALLERGY -> values[0].isNotBlank() && values[1].trim().lowercase() in listOf("present", "none")
            Kind.MEDICATION -> values[0].isNotBlank()
            Kind.OBSERVATION -> values[0].isNotBlank() && values[1].isNotBlank()
            Kind.TEST, Kind.IMAGING -> values[0].isNotBlank()
        }
}

/**
 * Strict English and French patterns, not AI. When a sentence is unclear (doubt, family,
 * several substances, stopped or planned medicine) it suggests nothing.
 */
object Extractor {
    private val options = setOf(RegexOption.IGNORE_CASE)
    private fun regex(pattern: String) = Regex(pattern, options)

    private fun words(list: String) = regex("(?<![\\p{L}])(?:$list)(?![\\p{L}])")

    private val doubt = words("peut-être|possible|possiblement|probable|maybe|might|perhaps|unsure|ne sait")
    private val family = words(
        "mère|père|frères?|sœurs?|soeurs?|fils|filles?|parents?|mari|épouse|oncle|tante|" +
            "mother|father|brothers?|sisters?|daughter|parents?|grandmother|grandfather|wife|husband|aunt|uncle|" +
            // "son" alone is also French for "his" or "her", so only the English uses count.
            "(?:my|his|her|their|our|the) son|son(?='s| (?:is|has|was|had|takes))",
    )
    private val negation = words(
        "pas|ne|jamais|aucun|aucune|arrêt|arrêté|arrêtée|arrête|arrêter|cessé|cessée|interrompu|interrompue|" +
            "stop|stopped|stopping|discontinue|discontinued|no|not|never|don't|doesn't",
    )
    private val intent = words("prescris|prescrire|prescribe|will|vais|allons|should|devrait")

    private val allergyWord = words("allergique|allergie|allergic|allergy")

    private const val SUBSTANCE = "([\\p{L}-]{3,})\\s*[.!]?$"
    private val noKnownAllergy = regex("^(?:pas d'allergies? connues?|aucune allergie connue|no known allerg(?:y|ies))\\s*[.!]?$")
    private val noAllergy = regex(
        "(?:pas d'allergie|aucune allergie|pas allergique|no allergy|not allergic)\\s+(?:à la |à l'|au |à |to )$SUBSTANCE",
    )
    private val allergy = regex("(?:allergique|allergie|allergic|allergy)\\s+(?:à la |à l'|au |à |to )$SUBSTANCE")

    // Accepts "1000", "1 000" and "2,5".
    private const val NUMBER = "(\\d{1,3}(?:[ \\u00a0\\u202f]\\d{3})+|\\d+(?:[.,]\\d+)?)"
    private const val UNIT = "(mg|milligrammes?|milligrams?|µg|mcg|microgrammes?|micrograms?|grammes?|grams?|g|ml)"
    private val dose = regex("([\\p{L}-]{4,})[, ]+$NUMBER\\s*$UNIT(?![\\p{L}/])(.*)$")
    private val anyDose = regex("\\d\\s*$UNIT(?![\\p{L}])")
    private val notAName = setOf("prends", "prend", "take", "takes", "taking", "dose", "puis", "then", "with", "avec", "environ", "about")

    private val pressure = regex("(?:tension(?: artérielle)?|blood pressure)\\s*(?:is |à |de |: ?)?(\\d{1,3})\\s*(?:/|sur |over | )\\s*(\\d{1,3})(?!\\d|[.,]\\d)")
    private val temperature = regex("(?:température|temperature)\\s*(?:is |à |de |: ?)?(\\d{2}(?:[.,]\\d)?)(?!\\d|[.,]\\d)")
    private val pulse = regex("(?:pouls|pulse|heart rate)\\s*(?:is |à |de |: ?)?(\\d{2,3})(?!\\d|[.,]\\d)")

    fun items(sentence: String): List<Item> {
        val text = sentence.trim().replace('’', '\'')
        if (doubt.containsMatchIn(text) || family.containsMatchIn(text) || text.endsWith("?")) return emptyList()
        fun item(kind: Kind, vararg values: String) = Item(kind, values.toList(), sentence)

        if (noKnownAllergy.matches(text)) return listOf(item(Kind.ALLERGY, ANY_KNOWN, "none"))
        noAllergy.find(text)?.let { return listOf(item(Kind.ALLERGY, it.groupValues[1], "none")) }
        if (allergyWord.containsMatchIn(text)) {
            val match = allergy.find(text)
            return if (match == null || negation.containsMatchIn(text)) emptyList()
            else listOf(item(Kind.ALLERGY, match.groupValues[1], "present"))
        }

        if (negation.containsMatchIn(text)) return emptyList()
        val found = mutableListOf<Item>()
        pressure.find(text)?.let { found += item(Kind.OBSERVATION, "Blood pressure", "${it.groupValues[1]}/${it.groupValues[2]}", "") }
        temperature.find(text)?.let { found += item(Kind.OBSERVATION, "Temperature", it.groupValues[1], "") }
        pulse.find(text)?.let { found += item(Kind.OBSERVATION, "Pulse", it.groupValues[1], "") }
        if (!intent.containsMatchIn(text) && anyDose.findAll(text).count() == 1) {
            dose.find(text)?.let {
                val (name, amount, unit, rest) = it.destructured
                if (name.lowercase() !in notAName) {
                    found += item(Kind.MEDICATION, name, amount, unit, rest.trim(' ', ',', '.'))
                }
            }
        }
        return found
    }
}
