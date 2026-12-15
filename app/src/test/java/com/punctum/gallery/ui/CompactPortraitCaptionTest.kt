package com.punctum.gallery.ui

import com.punctum.gallery.ui.DetailCaptionLayout.LANDSCAPE
import com.punctum.gallery.ui.DetailCaptionLayout.ORIGINAL
import com.punctum.gallery.ui.DetailCaptionLayout.PORTRAIT
import com.punctum.gallery.ui.DetailCaptionLayout.SQUARE
import org.junit.Assert.assertEquals
import org.junit.Test

class CompactPortraitCaptionTest {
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

    @Test fun disabledLayoutsPreserveEveryPhotoShape() {
        for (height in listOf(2000, 3072, 4080)) {
            assertEquals(ORIGINAL, detailCaptionLayout(false, 3072, height))
        }
    }
}
