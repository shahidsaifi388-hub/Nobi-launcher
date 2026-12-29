package com.nobi.launcher

import android.content.Intent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nobi.launcher.apps.AppEntry
import com.nobi.launcher.apps.AppRepository
import com.nobi.launcher.launcher.MainActivity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Runs on an emulator: walks every screen. */
@RunWith(AndroidJUnit4::class)
class SmokeTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    private fun waitFor(tag: String) = rule.waitUntil(10_000) {
        rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    }

    private fun waitForText(text: String) = rule.waitUntil(10_000) {
        rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
    }

    @Test fun everyScreenOpens() {
        waitFor("clock")
        rule.onNodeWithTag("home").performTouchInput { swipeUp(startY = bottom * 0.75f, endY = bottom * 0.25f) }
        waitForText("All apps")
        rule.onNodeWithText("Nobi settings").performClick()

        rule.onNodeWithText("Clock Studio").performClick()
        listOf("GRID", "SEGMENT", "ORBITAL", "MINIMAL", "LINEAR").forEach {
            rule.onNodeWithText(it).performScrollTo().performClick()
            rule.onNodeWithTag("clock").assertExists()
        }
        rule.onNodeWithText("← Back").performClick()

        rule.onNodeWithText("Gesture Studio").performClick()
        waitForText("← Back")
        rule.onNodeWithText("← Back").performClick()
        rule.onNodeWithText("Wallpaper").performClick()
        rule.onNodeWithText("Choose wallpaper").assertExists()
        rule.onNodeWithText("← Back").performClick()
        rule.onNodeWithText("Drawn shapes").performClick()
        rule.onNodeWithText("Add a shape").assertExists()
    }

    @Test fun homeHandlesSwipeDownSearch() {
        waitFor("home")
        rule.onNodeWithTag("home").performTouchInput { swipeDown(startY = bottom * 0.25f, endY = bottom * 0.75f) }
        waitFor("search")
        rule.onNodeWithTag("search").performTextInput("zzzznothing")
        waitForText("No app matches \"zzzznothing\".")
    }

    @Test fun isOfferedAsHomeAndListsApps() {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        assertTrue(context.packageManager.queryIntentActivities(home, 0).any { it.activityInfo.packageName == context.packageName })
        val repo = AppRepository(context)
        assertTrue(runBlocking { repo.load() }.isNotEmpty())
        assertFalse(repo.launch(AppEntry("Gone", "no.such.app", "no.such.app.Main")))
    }
}
