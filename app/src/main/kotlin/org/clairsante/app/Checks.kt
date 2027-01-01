package org.clairsante.app

/** Record keeping only: these point at entries that disagree. They give no clinical advice. */
object Checks {
    /** Substances recorded both as an allergy and as not one. */
    fun conflictingAllergies(allergies: List<Item>): List<String> {
        fun present(item: Item) = item.values[1].trim().lowercase() == "present"
        // "No known allergies" disagrees with every allergy recorded as present.
        val noneKnown = allergies.any { it.values[0] == "any known" && !present(it) }
        return allergies.groupBy { NoteSorter.normalise(it.values[0]) }
            .filter { (_, same) -> same.map(::present).toSet().size > 1 || (noneKnown && same.any(::present)) }
            .map { it.value.first().values[0] }
    }

    /** Other patients with the same name or hospital number. Never merged without a person. */
    fun duplicates(patient: Patient, all: List<Patient>): List<Patient> {
        val name = NoteSorter.normalise(patient.name)
        return all.filter {
            it.id != patient.id && (
                NoteSorter.normalise(it.name) == name ||
                    (patient.identifier.isNotBlank() && it.identifier.equals(patient.identifier, ignoreCase = true))
                )
        }
    }
}
