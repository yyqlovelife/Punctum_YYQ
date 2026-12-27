package com.punctum.gallery.ui

import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorSpace
import android.graphics.Gainmap
import android.graphics.Paint
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.PixelCopy
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.test.filters.SdkSuppress
import coil.Coil
import coil.memory.MemoryCache
import com.punctum.gallery.data.DetailImagePipeline
import com.punctum.gallery.model.Photo
import com.punctum.gallery.ui.theme.PunctumTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.abs

@SdkSuppress(minSdkVersion = 34)
class DetailBackgroundTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun blackMarginsSurviveHdrAndSdrPaging() {
        val activity = compose.activity
        val window = activity.window
        val display = window.decorView.display
        assumeTrue(display.isHdr && window.decorView.height > window.decorView.width)

        // Seed the same decoded-image cache as the viewer. No media permissions or real photos.
        val cache = requireNotNull(Coil.imageLoader(activity).memoryCache)
        val photos = listOf("hdr", "sdr").map { name ->
            val photo = Photo(Uri.parse("content://punctum.test/$name"), name, 2048, 1024)
            val bitmap = Bitmap.createBitmap(photo.width, photo.height, Bitmap.Config.ARGB_8888)
            // Mirror two tones across the center. Only the right half receives gain.
            bitmap.eraseColor(Color.rgb(235, 235, 235))
            val white = Paint().apply { color = Color.WHITE }
            Canvas(bitmap).drawRect(512f, 0f, 1536f, 1024f, white)
            if (name == "hdr") {
                val map = Bitmap.createBitmap(128, 64, Bitmap.Config.ARGB_8888)
                map.eraseColor(Color.BLACK)
                Canvas(map).drawRect(64f, 0f, 128f, 64f, white)
                bitmap.gainmap = Gainmap(map).apply {
                    setRatioMax(4f, 4f, 4f)
                    displayRatioForFullHdr = 4f
                    minDisplayRatioForHdrTransition = 1f
                }
            }
            cache[MemoryCache.Key(DetailImagePipeline.cacheKey(activity, photo))] = MemoryCache.Value(bitmap)
            photo
        }
        try {
            compose.setContent {
                PunctumTheme {
                    DetailScreen(
                        returningToList = false, photos = photos, startIndex = 0,
                        currentAlbumKey = null, availableSystemAlbums = null,
                        completedMove = null, moveError = null, onDelete = { error("Unexpected delete") },
                        onClose = {}, onPhotoViewed = {}, onWarmImages = {},
                        onRequestSystemAlbums = {}, onMovePhoto = { _, _ -> },
                        onAcknowledgeMove = {}, onClearMoveError = {},
                    )
                }
            }
            checkFrame(hdr = true)
            compose.onRoot().performTouchInput { click(Offset(width * .9f, center.y)) }
            checkFrame(hdr = false)
            compose.onRoot().performTouchInput { click(Offset(width * .1f, center.y)) }
            checkFrame(hdr = true)
        } finally {
            photos.forEach { cache.remove(MemoryCache.Key(DetailImagePipeline.cacheKey(activity, it))) }
        }
    }

    private fun checkFrame(hdr: Boolean) {
        val window = compose.activity.window
        compose.waitUntil(10_000) { (window.colorMode == ActivityInfo.COLOR_MODE_HDR) == hdr }
        compose.waitForIdle()
        // The system brightness ramp continues after Compose has gone idle.
        // Allow a constrained display to stay at SDR white without blocking the test.
        val display = window.decorView.display
        if (hdr && display.isHdrSdrRatioAvailable) {
            val start = SystemClock.uptimeMillis()
            var changed = start
            var last = 1f
            compose.waitUntil(8_000) {
                val now = SystemClock.uptimeMillis()
                val ratio = display.hdrSdrRatio
                if (abs(ratio - last) > .02f) {
                    last = ratio
                    changed = now
                }
                (ratio > 1.1f && now - changed >= 500) || now - start >= 5_000
            }
        }
        val frame = Bitmap.createBitmap(180, 320, Bitmap.Config.RGBA_F16, false,
            ColorSpace.get(ColorSpace.Named.LINEAR_EXTENDED_SRGB))
        val copied = CountDownLatch(1)
        var result = PixelCopy.ERROR_UNKNOWN
        PixelCopy.request(window, frame, {
            result = it
            copied.countDown()
        }, Handler(Looper.getMainLooper()))
        assertTrue(copied.await(5, TimeUnit.SECONDS))
        assertEquals(PixelCopy.SUCCESS, result)

        // A dark or blank frame must not pass just because its margins are black.
        val gray = frame.getColor(30, 145).red()
        val white = frame.getColor(60, 145).red()
        val highlight = frame.getColor(120, 145).red()
        val boostedGray = frame.getColor(150, 145).red()
        val margins = listOf(6, 90, 174).map { frame.getColor(it, 56) } +
            listOf(6, 174).map { frame.getColor(it, 248) }
        val ratio = if (display.isHdrSdrRatioAvailable) display.hdrSdrRatio else 1f
        Log.i("DetailBlackTest", "HDR=$hdr ratio=$ratio gray=$gray boostedGray=$boostedGray " +
            "white=$white highlight=$highlight margins=$margins")
        // Some displays normalize the whole HDR capture to the panel peak.
        // Compare patches in the same frame instead of assuming an absolute white level.
        assertTrue(white > gray && gray > 0f)
        if (hdr && ratio > 1.5f) {
            assertTrue("Expected gain on the right half", boostedGray > gray && highlight > white)
        } else if (!hdr) {
            assertEquals(white, highlight, .01f)
            assertEquals(gray, boostedGray, .01f)
        }
        for (color in margins) {
            assertEquals(0f, color.red(), 0f)
            assertEquals(0f, color.green(), 0f)
            assertEquals(0f, color.blue(), 0f)
        }
        frame.recycle()
    }
}
