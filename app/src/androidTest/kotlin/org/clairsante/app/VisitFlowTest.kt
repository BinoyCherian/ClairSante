package org.clairsante.app

import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test

class VisitFlowTest {
    @get:Rule val app = createAndroidComposeRule<MainActivity>()

    private fun tap(text: String) = app.onNodeWithText(text).performClick()

    @Test fun addPatientCheckAVisitAndSeeItInTheHistory() {
        app.onNodeWithText("Search or new patient name").performTextInput("Flow Test")
        tap("Add patient")
        tap("New visit")
        app.onNodeWithText("Or type a sentence").performTextInput("Pas d'allergie à l'amoxicilline.")
        tap("Add")
        tap("Check and save")
        app.onNode(isToggleable()).performScrollTo().performClick()
        app.onNodeWithText("Confirm and save").performScrollTo().performClick()

        app.onNodeWithText("amoxicilline · none", substring = true).assertExists()
    }
}
