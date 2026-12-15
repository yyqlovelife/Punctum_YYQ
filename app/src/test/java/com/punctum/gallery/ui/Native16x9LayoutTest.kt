package com.punctum.gallery.ui

import androidx.compose.ui.unit.Density
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Native16x9LayoutTest {
    @Test fun nativeScreensOfDifferentSizesQualifyInPortrait() {
        assertTrue(native16x9Portrait(1440, 2560, 1440, 2560))
        assertTrue(native16x9Portrait(1920, 1080, 1080, 1920))
        assertTrue(native16x9Portrait(720, 1280, 720, 1280))
    }

    @Test fun otherPanelsNeverQualifyEvenWithMatchingWindow() {
        for (h in listOf(1919, 1921, 2160, 2340, 2400, 2412)) {
            assertFalse(native16x9Portrait(1080, h, 1080, 1920))
            assertFalse(native16x9Portrait(1080, h, 1080, h))
        }
        assertFalse(native16x9Portrait(0, 0, 1080, 1920))
        assertFalse(native16x9Portrait(1080, 1920, 1920, 1080))
        assertFalse(native16x9Portrait(1080, 1920, 1080, 1600))
    }

    @Test fun approvedHomeDimensionsMatchTheDevicePixels() {
        with(Density(3.5f)) {
            assertEquals(196, CompactPostcardFooterHeight.roundToPx())
            for (index in 0..3) assertEquals(70, filmAlbumGap(true, index).roundToPx())
        }
        with(Density(3f)) {
            assertEquals(165, filmAlbumGap(false, 0).roundToPx())
            assertEquals(166, filmAlbumGap(false, 1).roundToPx())
        }
    }
}
