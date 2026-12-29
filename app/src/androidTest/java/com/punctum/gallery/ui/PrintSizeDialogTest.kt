package com.punctum.gallery.ui

import android.net.Uri
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import com.punctum.gallery.model.Photo
import com.punctum.gallery.model.PhotoCaption
import com.punctum.gallery.ui.theme.PunctumTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class PrintSizeDialogTest {
    @get:Rule val compose = createComposeRule()

    @Test fun ringFollowsActualWorkWithoutSpinningJumpingOrCompletingEarly() {
        val progress = mutableFloatStateOf(0f)
        compose.mainClock.autoAdvance = false
        compose.setContent { PunctumTheme { PrintProgressRing(progress) } }
        fun read(): Float {
            val node = compose.onNodeWithContentDescription("保存进度").fetchSemanticsNode()
            val info = node.config[SemanticsProperties.ProgressBarRangeInfo]
            assertNotEquals(ProgressBarRangeInfo.Indeterminate, info)
            return info.current
        }
        assertEquals(0f, read())
        progress.floatValue = .4f
        val steps = List(12) {
            compose.mainClock.advanceTimeByFrame()
            read()
        }
        assertTrue(steps.distinct().size > 4)
        assertTrue(steps.zipWithNext().all { (a, b) -> a <= b && b <= .4f })
        compose.mainClock.advanceTimeBy(1000)
        assertEquals(.4f, read(), .001f)
        progress.floatValue = .98f
        compose.mainClock.advanceTimeBy(1000)
        assertEquals(.98f, read(), .001f)
        progress.floatValue = 1f
        compose.mainClock.advanceTimeBy(140)
        assertEquals(1f, read())
    }

    @Test fun customSizeRequiresExplicitConfirmationAndReopeningDefaultsToOriginal() {
        val open = mutableStateOf(true)
        val requested = mutableListOf<Int?>()
        val photo = Photo(Uri.parse("content://punctum.test/portrait"), "portrait", 1200, 1800)
        compose.setContent {
            PunctumTheme {
                if (open.value) {
                    val page = DetailPage(photo, 1, PhotoCaption(), DetailCaptionLayout.PORTRAIT,
                        360.dp, 100.dp, LocalDensity.current)
                    PrintSizeDialog(page, onDismiss = { open.value = false }) {
                        requested.add(it)
                        open.value = false
                    }
                }
            }
        }
        val confirm = compose.onNodeWithText("确定")
        val original = compose.onNodeWithText("原尺寸")
        val custom = compose.onNodeWithText("自定义长边")
        val input = compose.onNodeWithTag("print-long-edge")
        original.assertIsSelected()
        compose.onNodeWithText("1200 × 2333 px", substring = true).assertIsDisplayed()
        custom.performClick()
        confirm.assertIsNotEnabled()
        for (bad in listOf("0", "-3", "19.2", "1920px", "65501", "999999999999", "")) {
            input.performTextReplacement(bad)
            confirm.assertIsNotEnabled()
        }
        input.performTextReplacement("1920")
        input.performImeAction()
        confirm.assertIsEnabled()
        compose.onNodeWithText("988 × 1920 px", substring = true).assertIsDisplayed()
        compose.onNodeWithText("取消").performClick()
        compose.runOnIdle {
            assertTrue(requested.isEmpty())
            open.value = true
        }
        original.assertIsSelected()
        custom.performClick()
        input.performTextReplacement("1920")
        confirm.performClick()
        compose.runOnIdle {
            assertEquals(listOf(1920), requested)
            open.value = true
        }
        original.assertIsSelected()
        custom.performClick()
        input.performTextReplacement("640")
        original.performClick()
        confirm.performClick()
        compose.runOnIdle { assertEquals(listOf(1920, null), requested) }
    }
}
