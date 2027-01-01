package org.clairsante.app

import android.graphics.Bitmap
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import java.io.File

class VisitFlowTest {
    @get:Rule val app = createAndroidComposeRule<MainActivity>()

    private fun tap(text: String) = app.onNodeWithText(text).performClick()

    /** For buttons that can be below the bottom of a small screen, where a plain tap misses without failing. */
    private fun scrollAndTap(text: String) = app.onNodeWithText(text).performScrollTo().performClick()

    private fun type(label: String, value: String) = app.onNodeWithText(label).performTextInput(value)

    /** Kept with the build so the screens can be looked at. */
    private fun shot(name: String) {
        app.waitForIdle()
        Thread.sleep(700) // The emulator can be a frame or more behind.
        val folder = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir") ?: return
        val image = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        File(folder, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun speakFirstThenPickThePatientAndSave() {
        shot("0-today")
        tap("Settings")
        shot("0-settings")
        scrollAndTap("Edit headings and key words")
        shot("0-editor")
        scrollAndTap("Save")
        tap("Patients")
        type("Search name or birth date", "Marie Demo")
        scrollAndTap("Add patient")
        app.onNodeWithText("All patients").assertExists()

        tap("Visit")
        shot("1-new-visit")
        tap("Type")
        listOf("Marie Demo has had a cough since Monday.", "Pas d'allergie à l'amoxicilline.").forEach {
            type("Type a sentence", it)
            tap("Add")
        }
        tap("Hide")
        shot("2-note")
        scrollAndTap("Finish later")
        scrollAndTap("Resume")
        app.onNodeWithText("Finish later").assertExists()

        tap("Review")
        shot("3-patient-suggested")
        app.onNodeWithText("This is the patient").performScrollTo().performClick()
        app.onNode(isToggleable()).performScrollTo().performClick()
        tap("Confirm and save")

        app.onNodeWithText("amoxicilline · Not allergic", substring = true).assertExists()
        shot("4-patient-record")
        scrollAndTap("Tap to read")
        app.onNodeWithText("Share PDF").performScrollTo().assertExists()
        shot("4-visit-note")
        scrollAndTap("Referral letter")
        shot("7-letter")
        tap("Cancel")
        scrollAndTap("Tap to read")
        scrollAndTap("Correct this visit")
        app.onNodeWithText("Take a photo").performScrollTo().assertExists()
        shot("8-correction")
        scrollAndTap("Discard visit")
        tap("Discard")
        tap("Patients")
        tap("Today")
        shot("6-today-saved")
        tap("Patients")
        shot("5-patient-search")
        tap("Settings")
        scrollAndTap("Activity log")
        app.onNodeWithText("Visit saved", substring = true).assertExists()
        shot("9-activity")
    }
}
