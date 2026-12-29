package com.punctum.gallery.ui

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorSpace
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
import com.punctum.gallery.data.writeStreamingPng
import com.punctum.gallery.model.OriginalOrientation
import com.punctum.gallery.model.OriginalPixelRect
import com.punctum.gallery.model.Photo
import com.punctum.gallery.model.PrintGeometry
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
    MEMORY("内存不足，无法按原分辨率保存"),
    PERMISSION("请允许访问照片后再保存"),
    WRITE_ERROR("保存失败，请检查可用存储空间"),
}

private class SourceError : IOException()
private class InsufficientMemory : IOException()
private val printMutex = Mutex()
private val srgb get() = ColorSpace.get(ColorSpace.Named.SRGB)

internal suspend fun saveDetailPageToPunctumAlbum(
    context: Context,
    page: DetailPage,
    progress: (Float) -> Unit,
): PrintResult {
    var published = false
    return try {
        withContext(Dispatchers.IO) {
            printMutex.withLock {
                val job = currentCoroutineContext()
                renderDetailPage(context, page, progress) { size, jpeg, render ->
                    publish(context, size, jpeg, render) { job.ensureActive() }
                    published = true
                }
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
    destination: (PrintGeometry, Boolean, (OutputStream) -> Unit) -> Unit,
) {
    val photo = page.photo
    val exif = readStillOrientation(context, photo)
    val info = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    val header = openStillStream(context, photo.uri, photo.stillImageByteCount) ?: throw SourceError()
    // Bounds-only decoding returns a null bitmap on success. Validate the dimensions below.
    header.use { BitmapFactory.decodeStream(it, null, info) }
    if (info.outWidth <= 0 || info.outHeight <= 0) throw SourceError()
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
        val size = PrintGeometry(orientation.width, orientation.height, caption.height)
        val remaining = budget - (full?.allocationByteCount ?: 0)
        val destinationBitmap = allocateJpeg(size, info, remaining)
        try {
            val job = currentCoroutineContext()
            destination(size, destinationBitmap != null) { output ->
                // A negative sentinel means the codec or MediaStore is finalizing; never
                // report 100% until publishing succeeds.
                val onBand: (Float) -> Unit = { fraction ->
                    job.ensureActive()
                    progress(fraction)
                }
                if (destinationBitmap == null) {
                    writeBands(output, size, source, caption, onBand)
                } else {
                    writeJpeg(output, size, source, caption, destinationBitmap, onBand)
                }
                onBand(-1f)
            }
        } finally {
            destinationBitmap?.recycle()
        }
    } finally {
        full?.recycle()
        region?.close()
    }
}

private fun allocateJpeg(size: PrintGeometry, info: BitmapFactory.Options, budget: Long): Bitmap? {
    if (!size.fitsJpeg(budget) || info.outMimeType == "image/png") return null
    val color = (info.outColorSpace as? ColorSpace.Rgb)?.takeIf { it.transferParameters != null } ?: srgb
    return try {
        Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888, false, color)
    } catch (_: OutOfMemoryError) {
        null // Retry as bounded lossless bands, without reducing image size.
    }
}

private fun writeJpeg(
    output: OutputStream,
    size: PrintGeometry,
    source: PrintSource,
    caption: CaptionDrawing,
    image: Bitmap,
    onBand: (Float) -> Unit,
) {
    val canvas = Canvas(image)
    canvas.drawColor(DetailBackground.toArgb())
    for (top in 0 until size.photoHeight step size.bandRows) {
        onBand(top.toFloat() / size.photoHeight)
        source.draw(canvas, top, minOf(size.photoHeight, top + size.bandRows), top)
    }
    canvas.translate(0f, size.photoHeight.toFloat())
    caption.draw(canvas)
    onBand(-1f)
    if (!image.compress(Bitmap.CompressFormat.JPEG, 95, output)) throw IOException()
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
    fun draw(canvas: Canvas, top: Int, bottom: Int, destinationY: Int) {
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
            canvas.translate(0f, destinationY.toFloat())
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
    size: PrintGeometry,
    source: PrintSource,
    caption: CaptionDrawing,
    onBand: (Float) -> Unit,
) {
    val band = Bitmap.createBitmap(size.width, size.bandRows, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(band)
    try {
        writeStreamingPng(output, size.width, size.height) { y, row ->
            val local = y % size.bandRows
            if (local == 0) {
                onBand(y.toFloat() / size.height)
                val bottom = minOf(size.height.toLong(), y.toLong() + size.bandRows).toInt()
                canvas.drawColor(DetailBackground.toArgb())
                if (y < size.photoHeight) source.draw(canvas, y, minOf(bottom, size.photoHeight), 0)
                if (bottom > size.photoHeight) {
                    canvas.save()
                    canvas.translate(0f, (size.photoHeight - y).toFloat())
                    caption.draw(canvas)
                    canvas.restore()
                }
            }
            band.getPixels(row, 0, size.width, 0, local, size.width, 1)
        }
    } finally {
        band.recycle()
    }
}

/** Only publish a new, complete file. The media being viewed is never opened for writing. */
private fun publish(
    context: Context,
    size: PrintGeometry,
    jpeg: Boolean,
    render: (OutputStream) -> Unit,
    checkActive: () -> Unit,
) {
    val resolver = context.contentResolver
    val filename = "Punctum_${System.currentTimeMillis()}.${if (jpeg) "jpg" else "png"}"
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, filename)
        put(MediaStore.Images.Media.MIME_TYPE, if (jpeg) "image/jpeg" else "image/png")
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
