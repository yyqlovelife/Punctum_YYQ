package com.punctum.gallery.ui

import com.punctum.gallery.ui.DetailCaptionLayout.LANDSCAPE
import com.punctum.gallery.ui.DetailCaptionLayout.ORIGINAL
import com.punctum.gallery.ui.DetailCaptionLayout.PORTRAIT
import com.punctum.gallery.ui.DetailCaptionLayout.SQUARE
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class CompactPortraitCaptionTest {
    @Test fun squareAndFilmFramesAlwaysUseLandscapeType() {
        assertEquals(true, LANDSCAPE.useCompactCaptionType)
        assertEquals(true, layout(5008, 5008).useCompactCaptionType)
        assertEquals(true, layout(1000, 1020).useCompactCaptionType)
        assertEquals(true, layout(1020, 1000).useCompactCaptionType)
        assertEquals(false, detailCaptionLayout(false, 5008, 5008).useCompactCaptionType)
        assertEquals(false, PORTRAIT.useCompactCaptionType)
    }

    @Test fun squareKeepsFilmGapsUnlessSpaceIsTight() {
        val fullText = (23.5 + 9 * 16.5).dp
        assertEquals(false, useCompactCaptionSpacing(SQUARE, 320.dp, fullText))
        assertEquals(true, useCompactCaptionSpacing(SQUARE, 249.dp, fullText))
        assertEquals(false, useCompactCaptionSpacing(SQUARE, 249.dp, 80.dp))
        assertEquals(false, useCompactCaptionSpacing(ORIGINAL, 200.dp, fullText))
        assertEquals(true, useCompactCaptionSpacing(LANDSCAPE, 320.dp, fullText))
    }

    private fun layout(width: Int, height: Int) =
        detailCaptionLayout(true, width, height)

    @Test fun orientedDimensionsSelectLayoutOutsideTwoPercentTolerance() {
        assertEquals(PORTRAIT, layout(3072, 4080))
        assertEquals(PORTRAIT, layout(1440, 2560))
        assertEquals(LANDSCAPE, layout(5780, 4352))
        assertEquals(PORTRAIT, layout(1000, 1021))
        assertEquals(LANDSCAPE, layout(1021, 1000))
    }

    @Test fun squareToleranceIncludesBothBoundariesAndFilmBorders() {
        assertEquals(SQUARE, layout(1000, 1020))
        assertEquals(SQUARE, layout(2058, 2087)) // 120 film border
        assertEquals(SQUARE, layout(1000, 1000))
        assertEquals(SQUARE, layout(2087, 2058))
        assertEquals(SQUARE, layout(1020, 1000))
    }

    @Test fun unknownDimensionsKeepOriginalLayout() {
        assertEquals(ORIGINAL, layout(0, 1000))
        assertEquals(ORIGINAL, layout(1000, 0))
        assertEquals(ORIGINAL, layout(0, 0))
    }

    @Test fun squareAndBothFilmBorderOrientationsStartAtTheTop() {
        for (width in listOf(1000, 1020)) {
            for (height in listOf(1000, 1020)) {
                assertEquals(true, layout(width, height).alignPhotoToTop(width.toFloat() / height))
            }
        }
        assertEquals(false, layout(1021, 1000).alignPhotoToTop(1.021f))
        assertEquals(true, layout(1000, 1021).alignPhotoToTop(0.98f))
    }

    @Test fun otherScreensRetainOriginalPhotoPositions() {
        assertEquals(false, ORIGINAL.alignPhotoToTop(1f))
        assertEquals(false, ORIGINAL.alignPhotoToTop(1.01f))
        assertEquals(true, ORIGINAL.alignPhotoToTop(0.99f))
    }

    @Test fun disabledLayoutsPreserveEveryPhotoShape() {
        for (height in listOf(2000, 3072, 4080)) {
            assertEquals(ORIGINAL, detailCaptionLayout(false, 3072, height))
        }
    }

    @Test fun printAndGestureNavigationKeepApprovedPortraitCoordinates() {
        assertEquals(CaptionPlacement(1f, 0f, 0f), portraitPlacement(1440f, 144.5f, 473.5f, null))
        assertEquals(CaptionPlacement(.375f, 0f, 0f), portraitPlacement(540f, 144.5f, 473.5f, 195f))
    }

    @Test fun threeButtonsLiftAllRowsClearOfTheSystemBarWithoutChangingTextSize() {
        // 540 x 960 device, 720 px photo, 72 px navigation bar, 9 px gap.
        val visible = 960f - 720f - 72f - 9f
        val p = portraitPlacement(540f, 144.5f, 473.5f, visible)
        assertEquals(.375f, p.scale, .0001f)
        assertEquals(0f, p.left, .0001f)
        assertEquals(visible, 473.5f * p.scale + p.top, .0001f)
        assertEquals(true, 144.5f * p.scale + p.top > 0)
    }

    @Test fun wrappedLegacyAddressCanStillFitAboveThreeButtons() {
        val p = portraitPlacement(540f, 76f, 542f, 159f)
        assertEquals(true, p.left > 0 && p.scale < .375f)
        assertEquals(true, 76f * p.scale + p.top > 0f)
        assertEquals(159f, 542f * p.scale + p.top, .001f)
    }
}
