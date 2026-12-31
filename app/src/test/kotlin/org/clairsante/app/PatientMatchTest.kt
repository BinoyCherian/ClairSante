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
}
