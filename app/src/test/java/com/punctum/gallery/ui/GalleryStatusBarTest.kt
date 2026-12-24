package com.punctum.gallery.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GalleryStatusBarTest {
    @Test fun onlyTheExactTopShowsTheBar() {
        assertTrue(showGalleryStatusBar(false, 0, 0))
        assertFalse(showGalleryStatusBar(false, 0, 1))
        assertFalse(showGalleryStatusBar(false, 1, 0))
        assertFalse(showGalleryStatusBar(false, 35, 200))
    }

    @Test fun scrolledListStaysImmersiveAcrossDetailAndReturn() {
        val visibility = listOf(false, true, false).map { showGalleryStatusBar(it, 2, 47) }
        assertEquals(listOf(false, false, false), visibility)
    }

    @Test fun returnUsesTheFinalListPositionAfterPagingThroughPhotos() {
        assertFalse(showGalleryStatusBar(true, 0, 0))
        assertFalse(showGalleryStatusBar(true, 3, 0))
        assertFalse(showGalleryStatusBar(false, 3, 0))
        assertTrue(showGalleryStatusBar(false, 0, 0))
    }
}
