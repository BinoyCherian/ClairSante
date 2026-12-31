package org.clairsante.app

import org.junit.Assert.assertEquals
import org.junit.Test

class NoteSorterTest {
    private fun check(expected: Section, sentence: String) =
        assertEquals(sentence, expected, NoteSorter.sectionFor(sentence))

    @Test fun sortsEnglish() {
        check(Section.REASON, "She has had a cough since Monday.")
        check(Section.HISTORY, "He is allergic to penicillin.")
        check(Section.MEDICATION, "She takes metformin 500mg twice a day.")
        check(Section.EXAM, "Blood pressure is 130 over 80.")
        check(Section.PLAN, "Come back in two weeks.")
    }

    @Test fun sortsFrenchWithAccents() {
        check(Section.REASON, "Il consulte pour une fièvre.")
        check(Section.HISTORY, "Antécédent d'asthme.")
        check(Section.PLAN, "À revoir dans une semaine.")
    }

    @Test fun matchesWholeWordsOnly() {
        check(Section.UNSORTED, "The painting is blue.")
    }

    @Test fun splitsSentencesWithoutChangingThem() {
        assertEquals(listOf("No fever.", "Temperature 37.2."), NoteSorter.sentences(" No fever. Temperature 37.2. "))
    }
}
