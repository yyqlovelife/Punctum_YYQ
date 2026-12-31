package com.punctum.gallery.ui

import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Gainmap
import android.graphics.Paint
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color as UiColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.filters.SdkSuppress
import coil.Coil
import coil.memory.MemoryCache
import com.punctum.gallery.data.DetailImagePipeline
import com.punctum.gallery.model.Photo
import com.punctum.gallery.ui.theme.PunctumTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DetailToolbarRenderingTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val actions = listOf("返回", "使用 Lightroom 编辑", "保存到 Punctum 图集", "移动到其他图集")

    @Test fun buttonsStayWhiteWithoutShadowsOnEveryBackground() {
        val activity = compose.activity
        val cache = requireNotNull(Coil.imageLoader(activity).memoryCache)
        val dark = Color.rgb(64, 64, 64)
        val light = Color.rgb(224, 224, 224)
        val photos = listOf("dark", "light", "white", "split", "landscape").map { name ->
            val photo = Photo(Uri.parse("content://punctum.test/menu/$name"), name, 800,
                if (name == "landscape") 320 else 1200)
            val bitmap = Bitmap.createBitmap(photo.width, photo.height, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(when (name) {
                "dark" -> dark
                "light", "split" -> light
                else -> Color.WHITE
            })
            if (name == "split") {
                Canvas(bitmap).drawRect(400f, 0f, 800f, 1200f, Paint().apply { color = dark })
            }
            cache[MemoryCache.Key(DetailImagePipeline.cacheKey(activity, photo))] = MemoryCache.Value(bitmap)
            photo
        }
        try {
            show(photos)
            compose.onRoot().performTouchInput { click(center) }
            for (photo in photos) {
                if (photo !== photos.first()) {
                    compose.onRoot().performTouchInput { click(Offset(width * .9f, center.y)) }
                }
                compose.onNodeWithContentDescription(photo.name).assertIsDisplayed()
                val image = compose.onRoot().captureToImage().asAndroidBitmap()
                val r = (activity.resources.displayMetrics.density * 15).toInt()
                for (action in actions) {
                    val center = compose.onNodeWithContentDescription(action).assertIsDisplayed()
                        .fetchSemanticsNode().boundsInRoot.center
                    val pixels = IntArray(4 * r * r)
                    image.getPixels(pixels, 0, 2 * r, center.x.toInt() - r, center.y.toInt() - r, 2 * r, 2 * r)
                    val id = "${photo.name} / $action"
                    val background = when (photo.name) {
                        "dark" -> dark
                        "light" -> light
                        "split" -> if (center.x < image.width / 2) light else dark
                        "landscape" -> Color.BLACK
                        else -> Color.WHITE
                    }
                    assertTrue("$id missing white stroke", pixels.count { it == Color.WHITE } > 8)
                    // White can only lighten a flat background. A shadow or scrim darkens it.
                    assertTrue("$id missing background", pixels.any { it == background })
                    assertTrue("$id darkened the photo", pixels.all {
                        minOf(Color.red(it), Color.green(it), Color.blue(it)) >= Color.red(background) - 1
                    })
                }
            }
        } finally {
            photos.forEach { cache.remove(MemoryCache.Key(DetailImagePipeline.cacheKey(activity, it))) }
        }
    }

    @SdkSuppress(minSdkVersion = 34)
    @Test fun sharedModifierKeepsEachGlyphSeparateAcrossHdrChanges() {
        val hdr = PhotoHdrPages()
        val white = Modifier.detailToolbarWhite(hdr)
        compose.setContent {
            Row(Modifier.testTag("icons").background(UiColor(0xFF404040))) {
                repeat(2) { index ->
                    androidx.compose.foundation.Canvas(Modifier.size(40.dp).then(white)) {
                        drawRect(
                            UiColor.White,
                            topLeft = Offset(index * size.width / 2, 0f),
                            size = Size(size.width / 2, size.height),
                        )
                    }
                }
            }
        }
        // Even on an SDR emulator, exercise both the direct and cached drawing paths.
        for (amount in listOf(0f, 1f, .5f, 0f, 1f)) {
            runBlocking { hdr.amount.snapTo(amount) }
            compose.waitForIdle()
            val image = compose.onNodeWithTag("icons").captureToImage().asAndroidBitmap()
            for (i in 0..3) {
                val c = image.getPixel(image.width * (2 * i + 1) / 8, image.height / 2)
                assertEquals(if (i == 0 || i == 3) Color.WHITE else Color.rgb(64, 64, 64), c)
            }
        }
    }

    private fun show(photos: List<Photo>) {
        compose.setContent {
            PunctumTheme {
                DetailScreen(
                    returningToList = false, photos = photos, startIndex = 0, currentAlbumKey = null,
                    availableSystemAlbums = null, completedMove = null, moveError = null,
                    onDelete = { error("Unexpected delete") }, onClose = {}, onPhotoViewed = {},
                    onWarmImages = {}, onRequestSystemAlbums = {}, onMovePhoto = { _, _ -> },
                    onAcknowledgeMove = {}, onClearMoveError = {},
                )
            }
        }
    }

    @SdkSuppress(minSdkVersion = 34)
    @Test fun togglingToolbarPreservesHdrOnBrightAndDarkPhotos() {
        val activity = compose.activity
        val window = activity.window
        val normal = window.colorMode
        val hdr = if (window.decorView.display.isHdr) ActivityInfo.COLOR_MODE_HDR else normal
        val cache = requireNotNull(Coil.imageLoader(activity).memoryCache)
        val photos = listOf("sky", "night").map { name ->
            val photo = Photo(Uri.parse("content://punctum.test/menu/$name"), name, 800, 1200)
            val bitmap = Bitmap.createBitmap(800, 1200, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(if (name == "sky") Color.rgb(240, 245, 251) else Color.rgb(32, 34, 38))
            val gain = Bitmap.createBitmap(80, 80, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.WHITE) }
            bitmap.gainmap = Gainmap(gain).apply {
                setRatioMax(4f, 4f, 4f)
                displayRatioForFullHdr = 4f
            }
            cache[MemoryCache.Key(DetailImagePipeline.cacheKey(activity, photo))] = MemoryCache.Value(bitmap)
            photo
        }
        fun checkMode(expected: Int) {
            // Advance past both the toolbar fade and the debounced HDR transition.
            compose.waitForIdle()
            compose.mainClock.advanceTimeBy(800)
            compose.runOnIdle { assertEquals(expected, window.colorMode) }
        }
        fun tap(x: Float) = compose.onRoot().performTouchInput { click(Offset(width * x, height * .36f)) }
        try {
            show(photos)
            checkMode(hdr)
            tap(.5f)
            checkMode(hdr)
            actions.forEach { compose.onNodeWithContentDescription(it).assertIsDisplayed() }
            tap(.5f)
            checkMode(hdr)
            tap(.5f)
            checkMode(hdr)
            tap(.9f)
            compose.onNodeWithContentDescription("night").assertIsDisplayed()
            checkMode(hdr)
            tap(.5f)
            checkMode(hdr)
            tap(.5f)
            checkMode(hdr)
            tap(.1f)
            checkMode(hdr)
            tap(.5f)
            checkMode(hdr)
            assertTrue(requireNotNull(DetailImagePipeline.cachedBitmap(activity, photos.first())).hasGainmap())
        } finally {
            photos.forEach { cache.remove(MemoryCache.Key(DetailImagePipeline.cacheKey(activity, it))) }
        }
    }
}
