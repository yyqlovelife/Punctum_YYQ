package com.punctum.gallery.ui

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.toArgb
import com.punctum.gallery.data.OriginalImageSource
import com.punctum.gallery.data.openOriginalImage
import com.punctum.gallery.data.openStillStream
import com.punctum.gallery.data.orientationMatrix
import com.punctum.gallery.data.readStillOrientation
import com.punctum.gallery.data.resampledPhotoRows
import com.punctum.gallery.data.writeStreamingJpeg
import com.punctum.gallery.model.OriginalOrientation
import com.punctum.gallery.model.OriginalPixelRect
import com.punctum.gallery.model.Photo
import com.punctum.gallery.model.PrintGeometry
import com.punctum.gallery.model.PrintWork
import com.punctum.gallery.ui.theme.Ink
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream

internal enum class PrintResult(val message: String) {
    SAVED("已保存到系统相册 Punctum"),
    UNREADABLE("无法读取原图，请检查文件和授权"),
    MEMORY("内存不足，无法保存图片"),
    INVALID_SIZE("请调整长边尺寸后重试"),
    PERMISSION("请允许访问照片后再保存"),
    WRITE_ERROR("保存失败，请检查可用存储空间"),
}

private class SourceError : IOException()
private class InvalidSize : IOException()
private class InsufficientMemory : IOException()
private val printMutex = Mutex()

internal suspend fun saveDetailPageToPunctumAlbum(
    context: Context,
    page: DetailPage,
    longEdge: Int? = null,
    progress: (Float) -> Unit,
): PrintResult {
    var published = false
    return try {
        withContext(Dispatchers.IO) {
            printMutex.withLock {
                val job = currentCoroutineContext()
                renderDetailPage(context, page, progress, longEdge) { size, render ->
                    publish(context, size, render) { job.ensureActive() }
                    published = true
                }
                progress(1f) // The album now contains the completed file.
                PrintResult.SAVED
            }
        }
    } catch (cancelled: CancellationException) {
        // The user can cancel while a blocking MediaStore call is completing. If
        // the row was already published it belongs to the user; report success.
        if (published) PrintResult.SAVED else throw cancelled
    } catch (_: SecurityException) {
        PrintResult.PERMISSION
    } catch (_: SourceError) {
        PrintResult.UNREADABLE
    } catch (_: java.io.FileNotFoundException) {
        PrintResult.UNREADABLE
    } catch (_: InvalidSize) {
        PrintResult.INVALID_SIZE
    } catch (_: InsufficientMemory) {
        PrintResult.MEMORY
    } catch (_: OutOfMemoryError) {
        PrintResult.MEMORY
    } catch (_: Exception) {
        PrintResult.WRITE_ERROR
    }
}

/** Publish only after all source checks pass. Tests can also send the exact encoded bytes to a private file. */
internal suspend fun renderDetailPage(
    context: Context,
    page: DetailPage,
    progress: (Float) -> Unit = {},
    longEdge: Int? = null,
    destination: (PrintGeometry, (OutputStream) -> Unit) -> Unit,
) {
    val job = currentCoroutineContext()
    job.ensureActive()
    progress(0f)
    val photo = page.photo
    val exif = readStillOrientation(context, photo)
    job.ensureActive()
    progress(.01f)
    val info = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    val header = openStillStream(context, photo.uri, photo.stillImageByteCount) ?: throw SourceError()
    // Bounds-only decoding returns a null bitmap on success. Validate the dimensions below.
    header.use { BitmapFactory.decodeStream(it, null, info) }
    if (info.outWidth <= 0 || info.outHeight <= 0) throw SourceError()
    job.ensureActive()
    progress(.02f)
    val runtime = Runtime.getRuntime()
    val headroom = runtime.maxMemory() - (runtime.totalMemory() - runtime.freeMemory())
    val budget = minOf(128L * 1024 * 1024, headroom / 2)
    val region = openOriginalImage(context, photo, exif)
    if (region != null && (region.decoder.width != info.outWidth || region.decoder.height != info.outHeight)) {
        region.close()
        throw SourceError() // Never compose a smaller, embedded preview as the original.
    }
    val full = if (region == null) decodeNonTiled(context, photo, info, budget) else null
    val orientation = region?.orientation ?: OriginalOrientation(info.outWidth, info.outHeight, exif)
    val source = PrintSource(region, full, orientation)
    try {
        val caption = page.printCaption(context.resources, orientation.width)
        val original = PrintGeometry(orientation.width, orientation.height, caption.height)
        val size = original.withLongEdge(longEdge) ?: throw InvalidSize()
        job.ensureActive()
        progress(.03f)
        destination(size) { output ->
            val work = PrintWork(original, size) { fraction ->
                job.ensureActive()
                progress(.04f + .92f * fraction)
            }
            progress(.04f)
            writeBands(output, original, size, source, caption, work) { job.ensureActive() }
            job.ensureActive()
            progress(.98f) // JPEG is complete. Closing and publishing the file are still pending.
        }
    } finally {
        full?.recycle()
        region?.close()
    }
}

/** Some platform codecs (including supported RAW types) cannot supply regions. Never substitute a preview. */
private fun decodeNonTiled(
    context: Context,
    photo: Photo,
    info: BitmapFactory.Options,
    budget: Long,
): Bitmap {
    if (info.outWidth.toLong() * info.outHeight > budget / 4) throw InsufficientMemory()
    val image = openStillStream(context, photo.uri, photo.stillImageByteCount)?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inScaled = false })
    } ?: throw SourceError()
    if (image.width != info.outWidth || image.height != info.outHeight) {
        image.recycle()
        throw SourceError()
    }
    return image
}

private class PrintSource(
    private val region: OriginalImageSource?,
    private val full: Bitmap?,
    private val orientation: OriginalOrientation,
) {
    fun draw(canvas: Canvas, top: Int, bottom: Int) {
        val rect = orientation.encodedRect(OriginalPixelRect(0, top, orientation.width, bottom))
        val pixels = full ?: region?.decoder?.decodeRegion(
            Rect(rect.left, rect.top, rect.right, rect.bottom),
            BitmapFactory.Options().apply {
                inScaled = false
                inSampleSize = 1
                inPreferredConfig = Bitmap.Config.ARGB_8888
            },
        ) ?: throw SourceError()
        canvas.save()
        try {
            if (full == null && (pixels.width != rect.width || pixels.height != rect.height)) throw SourceError()
            canvas.clipRect(0, 0, orientation.width, bottom - top)
            // Keep the original matte under transparent source pixels, confined to the photo.
            if (pixels.hasAlpha()) canvas.drawColor(Ink.toArgb())
            if (full != null) canvas.translate(0f, -top.toFloat())
            if (orientation.exif in 2..8) canvas.concat(orientationMatrix(pixels.width, pixels.height, orientation.exif))
            // Explicit pixel rect skips Android's density scaling, even on non-mdpi devices.
            canvas.drawBitmap(pixels, null, Rect(0, 0, pixels.width, pixels.height), null)
        } finally {
            canvas.restore()
            if (full == null) pixels.recycle()
        }
    }
}

private fun writeBands(
    output: OutputStream,
    original: PrintGeometry,
    size: PrintGeometry,
    source: PrintSource,
    caption: CaptionDrawing,
    work: PrintWork,
    checkActive: () -> Unit,
) {
    // Reuse one bounded bitmap, first for the source, then for the output caption.
    val wider = if (size.width > original.width) size else original
    val rows = wider.bandRows
    val band = Bitmap.createBitmap(wider.width, rows, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(band)
    try {
        val photoRow = resampledPhotoRows(original.width, original.photoHeight, size.width, size.photoHeight) { y, row ->
            val local = y % rows
            if (local == 0) {
                checkActive()
                val bottom = y + minOf(rows, original.photoHeight - y)
                source.draw(canvas, y, bottom)
            }
            band.getPixels(row, 0, original.width, 0, local, original.width, 1)
            work.sourceRowRead()
        }
        writeStreamingJpeg(output, size.width, size.height) { y, row ->
            if (y % rows == 0) checkActive()
            if (y < size.photoHeight) {
                photoRow(y, row)
            } else {
                val offset = y - size.photoHeight
                val local = offset % rows
                if (local == 0) {
                    canvas.drawColor(DetailBackground.toArgb())
                    canvas.save()
                    canvas.translate(0f, -offset.toFloat())
                    // Keep the original line breaks and render glyphs at the final pixel density.
                    canvas.scale(size.width.toFloat() / original.width, size.captionHeight.toFloat() / original.captionHeight)
                    caption.draw(canvas)
                    canvas.restore()
                }
                band.getPixels(row, 0, size.width, 0, local, size.width, 1)
            }
            work.outputRowReady()
        }
    } finally {
        band.recycle()
    }
}

/** Only publish a new, complete file. The media being viewed is never opened for writing. */
private fun publish(
    context: Context,
    size: PrintGeometry,
    render: (OutputStream) -> Unit,
    checkActive: () -> Unit,
) {
    val resolver = context.contentResolver
    val filename = "Punctum_${System.currentTimeMillis()}.jpg"
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, filename)
        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
        put(MediaStore.Images.Media.WIDTH, size.width)
        put(MediaStore.Images.Media.HEIGHT, size.height)
    }
    val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    var pending: Uri? = null
    var legacy: File? = null
    var published = false
    try {
        checkActive()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_DCIM}/Punctum")
            values.put(MediaStore.Images.Media.IS_PENDING, 1)
            val uri = resolver.insert(collection, values) ?: throw IOException()
            pending = uri
            val stream = resolver.openOutputStream(uri, "w") ?: throw IOException()
            stream.buffered().use(render)
            checkActive()
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            if (resolver.update(uri, values, null, null) != 1) throw IOException()
        } else {
            @Suppress("DEPRECATION")
            val album = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM), "Punctum")
            if (!album.isDirectory && !album.mkdirs()) throw IOException()
            val file = File(album, filename)
            if (!file.createNewFile()) throw IOException()
            legacy = file
            FileOutputStream(file).buffered().use(render)
            checkActive()
            @Suppress("DEPRECATION")
            values.put(MediaStore.Images.Media.DATA, file.absolutePath)
            resolver.insert(collection, values) ?: throw IOException()
        }
        published = true
    } catch (error: java.io.FileNotFoundException) {
        throw IOException("Cannot open the new output file", error)
    } finally {
        if (!published) {
            pending?.let { uri -> runCatching { resolver.delete(uri, null, null) } }
            legacy?.delete()
        }
    }
}
