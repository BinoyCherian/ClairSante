package org.clairsante.app

/**
 * Patients whose name, or part of it, appears in what was said. These are only suggestions:
 * the doctor always picks the patient. Full-name matches come first.
 */
fun patientsHeard(patients: List<Patient>, sentences: List<String>): List<Patient> {
    val text = " " + sentences.joinToString(" ") { NoteSorter.normalise(it) } + " "
    return patients
        .map { patient ->
            val name = NoteSorter.normalise(patient.name)
            val score = when {
                name.isEmpty() -> 0
                // Chinese and Japanese are written without spaces between words.
                name.any(::unspaced) && name.replace(" ", "") in text.replace(" ", "") -> 2
                " $name " in text -> 2
                name.split(" ").any { it.length >= 3 && " $it " in text } -> 1
                else -> 0
            }
            patient to score
        }
        .filter { it.second > 0 }
        .sortedByDescending { it.second }
        .map { it.first }
}

private fun unspaced(letter: Char) = Character.UnicodeScript.of(letter.code) in listOf(
    Character.UnicodeScript.HAN, Character.UnicodeScript.HIRAGANA, Character.UnicodeScript.KATAKANA,
)
