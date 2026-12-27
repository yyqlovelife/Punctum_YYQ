package com.punctum.gallery.ui

import android.content.Context
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.punctum.gallery.data.PhotoCaptionStore
import com.punctum.gallery.model.Gallery
import com.punctum.gallery.model.Photo
import com.punctum.gallery.model.PhotoCaption
import com.punctum.gallery.ui.theme.PunctumTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FilmCaptionTest {
    @get:Rule val ui = createComposeRule()

    @Test fun lampProjectionCaptionDoesNotDeleteOrChangeTheNextPhoto() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sources = listOf(printTestFile(context, 1), printTestFile(context, 1))
        val photos = sources.map {
            Photo(Uri.fromFile(it), it.name, 1053, 733, dateTaken = "2026.12.27",
                device = "Original", fileSizeBytes = it.length())
        }
        val gallery = Gallery(Uri.parse("content://punctum.test/film"), "December")
        val store = PhotoCaptionStore(context)
        try {
            ui.setContent {
                PunctumTheme {
                    FilmReviewScreen(
                        gallery, photos, null, false, false, emptySet(), false,
                        onExit = {}, onRename = {}, onToggleSort = {},
                        onDelete = { error("Caption triggered delete") }, onRequestListDelete = { error("Unexpected queue") },
                        onWarmImages = {}, onWarmThumbnails = { _, _ -> }, onPauseThumbnails = {}, onContentReady = {},
                        isEntranceComplete = { true },
                    )
                }
            }
            ui.onNodeWithContentDescription("看片台灯光开关").performClick()
            ui.onNodeWithContentDescription("图集更多操作").performClick()
            ui.onNodeWithText("显示影像参数").performClick()
            ui.onNodeWithContentDescription("胶片 1 ${photos[0].name}").performClick()
            ui.waitUntil(30000) {
                ui.onAllNodesWithTag("caption-editor-target", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
            }
            ui.onNodeWithTag("caption-editor-target", useUnmergedTree = true).performTouchInput { longClick() }
            ui.onNodeWithText("展示信息").assertIsDisplayed()
            ui.onNodeWithTag("caption-DATE").performTextReplacement("日出")
            ui.onNodeWithTag("caption-PLACE").performTextReplacement("梅里 🏔️")
            ui.onNodeWithTag("caption-CAMERA").performTextReplacement("X2D 100C")
            ui.onNodeWithText("确定").performClick()
            ui.onNodeWithText("X2D 100C").assertIsDisplayed()
            ui.onNodeWithText("日出  ·  梅里 🏔️").assertIsDisplayed()
            assertEquals(PhotoCaption("日出", "梅里 🏔️", "X2D 100C"), store.read(photos[0].uri))
            assertEquals(PhotoCaption(), store.read(photos[1].uri))
        } finally {
            photos.forEach { store.write(it.uri, PhotoCaption()) }
            sources.forEach { it.delete() }
        }
    }
}
