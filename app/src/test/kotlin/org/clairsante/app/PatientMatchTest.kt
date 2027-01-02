package org.clairsante.app

import org.junit.Assert.assertEquals
import org.junit.Test

class PatientMatchTest {
    private val marie = Patient(1, "Marie Lefèvre", "")
    private val paul = Patient(2, "Paul Martin", "")
    private val anne = Patient(3, "Anne Martin", "")

    private fun heard(sentence: String) = patientsHeard(listOf(marie, paul, anne), listOf(sentence))

    @Test fun findsANameWithoutAccents() = assertEquals(listOf(marie), heard("Madame Lefevre consulte pour une toux."))

    @Test fun fullNameComesFirst() = assertEquals(listOf(anne, paul), heard("I am seeing Anne Martin today."))

    @Test fun matchesWholeWordsOnly() = assertEquals(emptyList<Patient>(), heard("The paulownia is blooming."))

    @Test fun namesAreFoundInTextWithoutSpaces() {
        val patients = listOf(Patient(1, "王 小明", ""), Patient(2, "李雷", ""))
        assertEquals(listOf(1L), patientsHeard(patients, listOf("今天王小明来复诊。")).map { it.id })
    }
}
