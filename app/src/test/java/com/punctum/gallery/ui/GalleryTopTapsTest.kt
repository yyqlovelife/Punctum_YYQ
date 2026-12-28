package com.punctum.gallery.ui

import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GalleryTopTapsTest {
    private val point = Offset(70f, 20f)

    @Test fun ordinaryPhotoIsImmediateAndTopSingleFiresOnce() = runBlocking {
        val taps = GalleryTopTaps(this)
        var opened = 0
        taps.dispatch { opened++ }
        assertEquals(1, opened)
        val ready = CompletableDeferred<Unit>()
        taps.waitForSecond(point, 100, 25)
        taps.dispatch { opened++; ready.complete(Unit) }
        assertEquals(1, opened)
        withTimeout(2000) { ready.await() }
        assertEquals(2, opened)
        assertFalse(taps.start(point, 120, 25, 100f))
    }

    @Test fun secondTapAcrossCellBoundarySuppressesPhoto() = runBlocking {
        val taps = GalleryTopTaps(this)
        assertFalse(taps.start(point, 0, 300, 50f))
        taps.waitForSecond(point, 100, 300)
        taps.dispatch { error("must not open the first photo") }
        assertTrue(taps.start(Offset(85f, 19f), 250, 300, 50f))
        assertFalse(taps.start(point, 270, 300, 50f))
    }

    @Test fun lateDistantOrCancelledTouchesDoNotJump() = runBlocking {
        val taps = GalleryTopTaps(this)
        taps.waitForSecond(point, 100, 300)
        assertFalse(taps.start(point, 401, 300, 50f))
        taps.waitForSecond(point, 500, 300)
        assertFalse(taps.start(Offset(260f, 20f), 650, 300, 50f))
        taps.waitForSecond(point, 700, 300)
        taps.dispatch { error("must not open a photo after leaving the list") }
        taps.cancel()
        assertFalse(taps.start(point, 800, 300, 50f))
    }
}
