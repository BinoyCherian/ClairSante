package org.clairsante.app

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class TranslationsTest {
    /** Every text of a language file, with the values that are filled in, such as %1$s. */
    private fun texts(folder: String): Map<String, List<String>> =
        Regex("<string name=\"(\\w+)\">(.*)</string>").findAll(File("src/main/res/$folder/strings.xml").readText())
            .associate { match ->
                match.groupValues[1] to Regex("""%\d\$[sd]""").findAll(match.groupValues[2]).map { it.value }.sorted().toList()
            }

    @Test fun frenchHasEveryTextWithTheSameValues() = assertEquals(texts("values"), texts("values-fr"))
}
