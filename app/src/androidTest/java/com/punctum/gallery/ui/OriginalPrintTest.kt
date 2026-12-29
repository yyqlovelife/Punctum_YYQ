package com.punctum.gallery.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.exifinterface.media.ExifInterface
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.punctum.gallery.data.PhotoCaptionStore
import com.punctum.gallery.model.Photo
import com.punctum.gallery.model.PhotoCaption
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs

private val corners = intArrayOf(Color.RED, Color.GREEN, Color.BLUE, Color.YELLOW)

internal fun printTestFile(context: Context, orientation: Int, width: Int = 1053, height: Int = 733): File {
    val source = File.createTempFile("print", ".jpg", context.cacheDir)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    try {
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.DKGRAY)
        val paint = Paint()
        for (i in corners.indices) {
            val x = if (i % 2 == 1) width - 120f else 0f
            val y = if (i >= 2) height - 120f else 0f
            paint.color = corners[i]
            canvas.drawRect(x, y, x + 120, y + 120, paint)
        }
        source.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 98, it)) }
    } finally {
        bitmap.recycle()
    }
    // Set tags only on this newly generated, private fixture.
    ExifInterface(source.path).apply {
        setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
        setAttribute(ExifInterface.TAG_MODEL, "Original Camera")
        setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, "2026:12:27 08:15:00")
        saveAttributes()
    }
    return source
}

@RunWith(AndroidJUnit4::class)
class OriginalPrintTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()

    @Test fun bothJpegAndPngProduceJpegWithBlackCaptionMargins() = runBlocking {
        for (png in listOf(false, true)) {
            val width = 1080
            val height = if (png) 1440 else 720
            val suffix = if (png) ".png" else ".jpg"
            val format = if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            val source = File.createTempFile("source", suffix, context.cacheDir)
            val product = File.createTempFile("product", ".jpg", context.cacheDir)
            try {
                val image = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                try {
                    image.eraseColor(Color.WHITE)
                    if (png) image.setPixel(0, height - 1, Color.TRANSPARENT)
                    source.outputStream().use { check(image.compress(format, 95, it)) }
                } finally {
                    image.recycle()
                }
                val photo = Photo(Uri.fromFile(source), source.name, width, height, iso = "ISO 200")
                val page = DetailPage(photo, 1, PhotoCaption("冬日", "云南", "My Camera"),
                    detailCaptionLayout(true, width, height), 360.dp, 220.dp, Density(2f))
                renderDetailPage(context, page) { size, write ->
                    product.outputStream().buffered().use(write)
                    val options = BitmapFactory.Options()
                    val result = BitmapFactory.decodeFile(product.path, options)
                    try {
                        assertEquals("image/jpeg", options.outMimeType)
                        assertEquals(size.height, result.height)
                        assertEquals(Color.WHITE, result.getPixel(width / 2, height - 1))
                        if (png) assertEquals(Color.rgb(10, 10, 10), result.getPixel(0, height - 1))
                        // Sample clear margins across every caption band, away from glyphs.
                        for (y in height until result.height) {
                            assertEquals("$suffix row $y", Color.BLACK, result.getPixel(8, y))
                            assertEquals("$suffix row $y", Color.BLACK, result.getPixel(width - 9, y))
                        }
                    } finally {
                        result.recycle()
                    }
                }
            } finally {
                source.delete()
                product.delete()
            }
        }
    }

    @Test fun rotatedTwoByThreeScalesTheComposedImageAndKeepsTheCaptionBlack() = runBlocking {
        val input = printTestFile(context, 6, 1800, 1200)
        val product = File.createTempFile("portrait", ".jpg", context.cacheDir)
        try {
            val photo = Photo(Uri.fromFile(input), input.name, 1200, 1800)
            val page = DetailPage(photo, 1, PhotoCaption("冬日", "云南", "My Camera"),
                DetailCaptionLayout.PORTRAIT, 360.dp, 100.dp, Density(2f))
            for (edge in listOf(null, 1920, 2561)) {
                renderDetailPage(context, page, longEdge = edge) { size, write ->
                    product.outputStream().buffered().use(write)
                    val result = BitmapFactory.decodeFile(product.path)
                    try {
                        assertEquals(edge ?: 2333, result.height)
                        assertEquals(when (edge) { null -> 1200; 1920 -> 988; else -> 1317 }, result.width)
                        assertTrue(Color.blue(result.getPixel(30, 30)) > 240)
                        assertTrue(Color.red(result.getPixel(result.width - 30, 30)) > 240)
                        assertTrue(Color.green(result.getPixel(result.width - 30, size.photoHeight - 30)) > 240)
                        assertTrue(Color.red(result.getPixel(30, size.photoHeight - 30)) > 240)
                        for (y in size.photoHeight until result.height) {
                            assertEquals(Color.BLACK, result.getPixel(5, y))
                            assertEquals(Color.BLACK, result.getPixel(result.width - 6, y))
                        }
                    } finally {
                        result.recycle()
                    }
                }
            }
        } finally {
            input.delete()
            product.delete()
        }
    }

    @Test fun originalSizeKeepsFineColourDetailAcrossBandBoundaries() = runBlocking {
        val input = File.createTempFile("pattern", ".png", context.cacheDir)
        val product = File.createTempFile("full-colour", ".jpg", context.cacheDir)
        val width = 769
        val height = 1211
        val pattern = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        try {
            val random = java.util.Random(42)
            val row = IntArray(width)
            for (y in 0 until height) {
                for (x in row.indices) row[x] = random.nextInt() or Color.BLACK
                pattern.setPixels(row, 0, width, 0, y, width, 1)
            }
            input.outputStream().use { check(pattern.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            val photo = Photo(Uri.fromFile(input), input.name, width, height)
            val page = DetailPage(photo, 2, PhotoCaption(), DetailCaptionLayout.PORTRAIT,
                360.dp, 160.dp, Density(2f))
            renderDetailPage(context, page) { _, write ->
                product.outputStream().buffered().use(write)
                val result = BitmapFactory.decodeFile(product.path)
                val actual = IntArray(width)
                try {
                    for (y in 0 until height) {
                        pattern.getPixels(row, 0, width, 0, y, width, 1)
                        result.getPixels(actual, 0, width, 0, y, width, 1)
                        for (x in row.indices) {
                            for (shift in 0..16 step 8) {
                                val difference = abs((row[x] ushr shift and 255) - (actual[x] ushr shift and 255))
                                if (difference > 5) fail("pixel ($x,$y) channel $shift differs by $difference")
                            }
                        }
                    }
                } finally {
                    result.recycle()
                }
            }
        } finally {
            pattern.recycle()
            input.delete()
            product.delete()
        }
    }

    @Test fun everyExifTransformKeepsFourCornersAndLeavesSourceUntouched() {
        val order = listOf("0123", "1032", "3210", "2301", "0213", "2031", "3120", "1302")
        for (exif in 1..8) {
            val source = printTestFile(context, exif)
            val product = File.createTempFile("product", ".jpg", context.cacheDir)
            try {
                val hash = { MessageDigest.getInstance("SHA-256").digest(source.readBytes()) }
                val before = hash()
                val width = if (exif < 5) 1053 else 733
                val height = if (exif < 5) 733 else 1053
                val photo = Photo(Uri.fromFile(source), source.name, width, height, device = "Original Camera")
                val page = DetailPage(photo, 1, PhotoCaption("冬日", "云南", "My Camera"),
                    detailCaptionLayout(true, width, height), 360.dp, 220.dp, Density(2f))
                runBlocking {
                    renderDetailPage(context, page) { size, write ->
                        product.outputStream().buffered().use(write)
                        val result = BitmapFactory.decodeFile(product.path)
                        try {
                            assertEquals(width, result.width)
                            assertEquals(height + size.captionHeight, result.height)
                            assertTrue(result.height > height)
                            for (i in corners.indices) {
                                val color = result.getPixel(
                                    if (i % 2 == 1) width - 40 else 40,
                                    if (i >= 2) height - 40 else 40,
                                )
                                val expected = corners[order[exif - 1][i].digitToInt()]
                                for (shift in listOf(0, 8, 16)) {
                                    val delta = abs((color shr shift and 255) - (expected shr shift and 255))
                                    assertTrue("orientation $exif corner $i channel $shift: $delta", delta < 12)
                                }
                            }
                        } finally {
                            result.recycle()
                        }
                    }
                }
                assertArrayEquals(before, hash())
                assertEquals("Original Camera", ExifInterface(source.path).getAttribute(ExifInterface.TAG_MODEL))
            } finally {
                source.delete()
                product.delete()
            }
        }
    }

    @Test fun motionPhotoPrintsItsUprightStillAndReportsProgress() {
        val source = printTestFile(context, 6, 2200, 1500)
        val product = File.createTempFile("print-motion", ".jpg", context.cacheDir)
        try {
            val tail = ByteArray(4096) { (it % 127).toByte() }
            source.appendBytes(tail)
            val hash = { MessageDigest.getInstance("SHA-256").digest(source.readBytes()) }
            val before = hash()
            val photo = Photo(Uri.fromFile(source), source.name, 1500, 2200,
                fileSizeBytes = source.length(), motionPhotoVideoLength = tail.size.toLong())
            val page = DetailPage(photo, 3, PhotoCaption("冬日", "丽江", "胶片"),
                DetailCaptionLayout.PORTRAIT, 360.dp, 160.dp, Density(2f))
            val steps = mutableListOf<Float>()
            runBlocking {
                renderDetailPage(context, page, { steps.add(it) }) { _, write ->
                    product.outputStream().buffered().use(write)
                }
            }
            val info = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(product.path, info)
            assertEquals(1500, info.outWidth)
            assertEquals(2200 + 667, info.outHeight)
            assertTrue(steps.size > 100)
            assertEquals(0f, steps.first())
            assertTrue(steps.zipWithNext().all { (a, b) -> a < b && b < 1f })
            assertEquals(.98f, steps.last())
            assertArrayEquals(before, hash())
        } finally {
            source.delete()
            product.delete()
        }
    }

    @Test fun customPrintAdvancesBeforeTheFirstOutputBandAndNeverRevertsToASpinner() = runBlocking {
        val source = printTestFile(context, 1, 2400, 3600)
        val product = File.createTempFile("print-progress", ".jpg", context.cacheDir)
        try {
            val photo = Photo(Uri.fromFile(source), source.name, 2400, 3600)
            val page = DetailPage(photo, 1, PhotoCaption(), DetailCaptionLayout.PORTRAIT,
                360.dp, 160.dp, Density(2f))
            for (edge in listOf(384, 1920)) {
                val steps = mutableListOf<Float>()
                renderDetailPage(context, page, { steps.add(it) }, edge) { size, write ->
                    assertEquals(edge, size.height)
                    product.outputStream().buffered().use(write)
                }
                assertEquals(0f, steps.first())
                assertTrue(steps.count { it in .04f..0.25f } > 40)
                assertTrue(steps.zipWithNext().all { (a, b) -> b > a && b - a < .025f })
                // The renderer must not claim success before the album publishes the file.
                assertEquals(.98f, steps.last())
            }
        } finally {
            source.delete()
            product.delete()
        }
    }

    @Test fun interruptingABandAllowsAnImmediateRetry() {
        val source = printTestFile(context, 1)
        val product = File.createTempFile("print-again", ".jpg", context.cacheDir)
        try {
            val photo = Photo(Uri.fromFile(source), source.name, 1053, 733)
            val page = DetailPage(photo, 4, PhotoCaption("冬日", "丽江", "胶片"),
                DetailCaptionLayout.LANDSCAPE, 360.dp, 220.dp, Density(2f))
            runBlocking {
                suspend fun attempt(interrupt: Boolean) {
                    renderDetailPage(context, page, { if (interrupt && it > .25f) throw CancellationException() }) { _, write ->
                        product.outputStream().buffered().use(write)
                    }
                }
                try {
                    attempt(true)
                    fail("Cancellation must escape the renderer")
                } catch (_: CancellationException) { }
                attempt(false)
            }
            val info = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(product.path, info)
            assertEquals(1053, info.outWidth)
            assertTrue(info.outHeight > 733)
        } finally {
            source.delete()
            product.delete()
        }
    }

    @Test fun bothStylesLabelSensitivityOnceWithoutChangingTheSource() {
        val photo = Photo(Uri.parse("content://punctum.test/meter"), "test", 4000, 3000, iso = "ISO 400")
        assertEquals("400", photo.detailFields(legacy = true).toMap()["ISO"])
        assertEquals("400", photo.detailFields().toMap()["ISO Sensitivity"])
        assertEquals("ISO 400", photo.iso)
    }

    @Test fun captionOverridesSurviveNewStoreAreIsolatedAndCanBeReset() {
        val a = Uri.parse("content://punctum.test/${System.nanoTime()}/1")
        val b = Uri.withAppendedPath(a, "other")
        val values = PhotoCaption("最后一缕光", "梅里 🏔️", "")
        val store = PhotoCaptionStore(context)
        try {
            assertEquals(PhotoCaption(), store.read(a))
            store.write(a, values)
            assertEquals(values, PhotoCaptionStore(context).read(a))
            assertEquals(PhotoCaption(), store.read(b))
        } finally {
            store.write(a, PhotoCaption())
        }
        assertEquals(PhotoCaption(), PhotoCaptionStore(context).read(a))
    }
}
