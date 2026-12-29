package com.punctum.gallery.ui

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.key
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.punctum.gallery.data.PhotoCaptionStore
import com.punctum.gallery.model.Photo
import com.punctum.gallery.model.CaptionField
import com.punctum.gallery.model.PhotoCaption
import com.punctum.gallery.ui.theme.PunctumTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.security.MessageDigest

@RunWith(AndroidJUnit4::class)
class CaptionWorkflowTest {
    @get:Rule val compose = createComposeRule()

    private fun openEditor() {
        compose.onNodeWithTag("caption-editor-target", useUnmergedTree = true)
            .performScrollTo().performTouchInput { longClick() }
        compose.onNodeWithText("展示信息").assertIsDisplayed()
    }

    private fun field(name: String) = compose.onNodeWithTag("caption-$name")
    private fun text(name: String) =
        field(name).fetchSemanticsNode().config[SemanticsProperties.EditableText].text

    @Test fun limitsMeasureActualGlyphsAcrossCompactAndRegularPages() {
        lateinit var portrait: CaptionLimits
        lateinit var landscape: CaptionLimits
        val sample = Photo(Uri.parse("content://punctum.test/meter"), "meter", 3000, 4000)
        compose.setContent {
            PunctumTheme {
                val a = rememberCaptionLimits(sample, 123)
                val b = rememberCaptionLimits(sample.copy(width = 4000, height = 3000), 123)
                SideEffect { portrait = a; landscape = b }
            }
        }
        compose.runOnIdle {
            for ((name, limits) in listOf("portrait" to portrait, "landscape" to landscape)) {
                for (field in CaptionField.entries) {
                    fun max(glyph: String): Int {
                        val initial = PhotoCaption("2026.12.27 08:15", "梅里", "X2D")
                        return (1..128).first { !limits.fits(field, initial.replacing(field, glyph.repeat(it))) } - 1
                    }
                    val narrow = max("i")
                    val wide = max("W")
                    val chinese = max("雪")
                    val emoji = max("🏔️")
                    assertTrue("$name $field", narrow > wide && chinese > 0 && emoji > 0)
                    println("$name $field limits: i=$narrow W=$wide 雪=$chinese 🏔️=$emoji")
                }
            }
        }
    }

    @Test fun fullWidthPortraitKeepsTheVisibleLeftColumnEditable() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = PhotoCaptionStore(context)
        val file = printTestFile(context, 1, 1200, 1800)
        val photo = Photo(Uri.fromFile(file), file.name, 1200, 1800,
            dateTaken = "2026.12.29", device = "X2D", fileSizeBytes = file.length())
        val layout = detailCaptionLayout(true, photo.width, photo.height)
        fun holdLeftColumn() {
            compose.onNodeWithTag("caption-editor-target", useUnmergedTree = true)
                .assertIsDisplayed().performTouchInput { longClick() }
            compose.onNodeWithText("展示信息").assertIsDisplayed()
        }
        try {
            compose.setContent {
                PunctumTheme {
                    val editor = rememberCaptionEditor(photo, "林芝", 17, enabled = true)
                    val page = DetailPage(photo, 17, editor.text, layout, 360.dp, 100.dp, LocalDensity.current)
                    CompactPortraitCaption(page, Modifier.width(360.dp).height(100.dp), editor.target,
                        twoByThree = layout.isTwoByThree(photo.width, photo.height))
                }
            }
            holdLeftColumn()
            field("PLACE").performTextReplacement("拉萨")
            compose.onNodeWithText("取消").performClick()
            holdLeftColumn()
            assertEquals("林芝", text("PLACE"))
            field("PLACE").performTextReplacement("梅里 🏔️")
            compose.onNodeWithText("确定").performClick()
            compose.onNodeWithContentDescription("梅里 🏔️", substring = true).assertIsDisplayed()
            assertEquals("梅里 🏔️", store.read(photo.uri).place)
        } finally {
            store.write(photo.uri, PhotoCaption())
            file.delete()
        }
    }

    @Test fun longPressRejectCancelConfirmReopenSwitchPhotoAndRestore() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = PhotoCaptionStore(context)
        val files = listOf(printTestFile(context, 1), printTestFile(context, 1))
        val photos = files.map {
            Photo(Uri.fromFile(it), it.name, 1053, 733, dateTaken = "2026.12.27 08:15",
                device = "Original Camera", fileSizeBytes = it.length())
        }
        val hash = { MessageDigest.getInstance("SHA-256").digest(files.first().readBytes()) }
        val before = hash()
        val selected = mutableStateOf(0)
        try {
            compose.setContent {
                PunctumTheme {
                    key(selected.value) {
                        DetailScreen(
                            returningToList = false, photos = photos, startIndex = selected.value,
                            currentAlbumKey = null, availableSystemAlbums = null,
                            completedMove = null, moveError = null,
                            onDelete = { error("Long press must never delete") },
                            onClose = {}, onPhotoViewed = {}, onWarmImages = {},
                            onRequestSystemAlbums = {}, onMovePhoto = { _, _ -> },
                            onAcknowledgeMove = {}, onClearMoveError = {},
                        )
                    }
                }
            }
            openEditor()
            field("PLACE").performTextReplacement("丽江")
            compose.onNodeWithText("取消").performClick()
            compose.waitForIdle()
            assertEquals(PhotoCaption(), store.read(photos[0].uri))
            openEditor()
            assertEquals("", text("PLACE"))
            val valid = mapOf("DATE" to "Blue hour", "PLACE" to "梅里 🏔️", "CAMERA" to "X2D 100C")
            valid.forEach { (name, value) ->
                field(name).performTextReplacement(value)
                field(name).performTextReplacement("宽W👩🏽‍🚀".repeat(40))
                assertEquals(value, text(name))
                assertTrue(SemanticsProperties.Error in field(name).fetchSemanticsNode().config)
                field(name).performTextReplacement("")
                assertFalse(SemanticsProperties.Error in field(name).fetchSemanticsNode().config)
                field(name).performTextReplacement(value)
            }
            compose.onNodeWithText("确定").performClick()
            compose.onNodeWithText("Camera: X2D 100C").assertExists()
            compose.onNodeWithText("梅里 🏔️").assertExists()
            val edited = PhotoCaption("Blue hour", "梅里 🏔️", "X2D 100C")
            assertEquals(edited, PhotoCaptionStore(context).read(photos[0].uri))
            compose.runOnIdle { selected.value = 1 }
            openEditor()
            assertEquals("Original Camera", text("CAMERA"))
            assertEquals("", text("PLACE"))
            compose.onNodeWithText("取消").performClick()
            compose.runOnIdle { selected.value = 0 }
            openEditor()
            assertEquals("X2D 100C", text("CAMERA"))
            compose.onNodeWithText("恢复原值").performClick()
            compose.onNodeWithText("取消").performClick()
            compose.waitForIdle()
            assertEquals(edited, store.read(photos[0].uri))
            openEditor()
            compose.onNodeWithText("恢复原值").performClick()
            compose.onNodeWithText("确定").performClick()
            compose.onNodeWithText("Camera: Original Camera").assertExists()
            assertEquals(PhotoCaption(), store.read(photos[0].uri))
            assertArrayEquals(before, hash())
        } finally {
            photos.forEach { store.write(it.uri, PhotoCaption()) }
            files.forEach { it.delete() }
        }
    }
}
