package com.nobi.launcher

import android.Manifest
import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.rule.GrantPermissionRule
import com.nobi.launcher.gallery.GalleryActivity
import com.nobi.launcher.gallery.MediaRepo
import com.nobi.launcher.phone.PhoneActivity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GalleryTest {
    @get:Rule(order = 0) val grant: GrantPermissionRule =
        GrantPermissionRule.grant(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VIDEO)
    @get:Rule(order = 1) val rule = createAndroidComposeRule<GalleryActivity>()

    @Test fun savedPhotoCanBeOpenedAndEdited() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bitmap = Bitmap.createBitmap(64, 48, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.RED) }
        assertTrue(runBlocking { MediaRepo.saveCopy(context, bitmap) })
        rule.activityRule.scenario.recreate()
        rule.waitUntil(15_000) { rule.onAllNodesWithText("Slideshow").fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodes(hasContentDescription("nobi_", substring = true))[0].performClick()
        rule.waitUntil(10_000) { rule.onAllNodesWithText("Edit").fetchSemanticsNodes().isNotEmpty() }
        rule.onNodeWithText("Edit").performClick()
        rule.onNodeWithText("Save copy").assertExists()
    }
}

@RunWith(AndroidJUnit4::class)
class PhoneTest {
    @get:Rule val rule = createAndroidComposeRule<PhoneActivity>()

    @Test fun keypadTypesAndTabsOpen() {
        "987".forEach { rule.onNodeWithContentDescription("Key $it").performClick() }
        rule.onNodeWithText("987").assertExists()
        rule.onNodeWithText("Recents").performClick()
        rule.onNodeWithText("Contacts").performClick()
        rule.onNodeWithText("Search contacts").assertExists()
    }
}
