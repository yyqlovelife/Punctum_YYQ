package com.punctum.gallery.data

import android.content.Context
import android.graphics.BitmapRegionDecoder
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import com.punctum.gallery.model.OriginalOrientation
import com.punctum.gallery.model.Photo
import java.io.Closeable

/** Read the same static image and EXIF transform for a zoom tile and for a full-size print. */
internal fun readStillOrientation(context: Context, photo: Photo): Int = try {
    openStillStream(context, photo.uri, photo.stillImageByteCount)?.use {
        ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    } ?: ExifInterface.ORIENTATION_NORMAL
} catch (_: Exception) {
    ExifInterface.ORIENTATION_NORMAL
}

internal class OriginalImageSource(
    val decoder: BitmapRegionDecoder,
    val orientation: OriginalOrientation,
    private val handle: Closeable,
) : Closeable {
    override fun close() {
        decoder.recycle()
        runCatching { handle.close() }
    }
}

@Suppress("DEPRECATION")
internal fun openOriginalImage(
    context: Context,
    photo: Photo,
    exif: Int = readStillOrientation(context, photo),
): OriginalImageSource? {
    var handle: Closeable? = null
    try {
        val file = if (photo.stillImageByteCount == null) {
            try { context.contentResolver.openFileDescriptor(photo.uri, "r") } catch (_: Exception) { null }
        } else null
        handle = file
        val fromFile = if (file != null) {
            try { BitmapRegionDecoder.newInstance(file.fileDescriptor, false) } catch (_: Exception) { null }
        } else null
        val decoder = fromFile ?: run {
            file?.close()
            // Provider pipes and Motion Photo JPEG prefixes intentionally use a stream.
            val stream = openStillStream(context, photo.uri, photo.stillImageByteCount) ?: return null
            handle = stream
            BitmapRegionDecoder.newInstance(stream, false)
        } ?: return null
        val orientation = OriginalOrientation(decoder.width, decoder.height, exif)
        return OriginalImageSource(decoder, orientation, checkNotNull(handle)).also { handle = null }
    } catch (_: Exception) {
        return null
    } finally {
        runCatching { handle?.close() }
    }
}

internal fun orientationMatrix(width: Int, height: Int, exif: Int): Matrix {
    val w = width.toFloat()
    val h = height.toFloat()
    val values = when (exif) {
        2 -> floatArrayOf(-1f, 0f, w, 0f, 1f, 0f, 0f, 0f, 1f)
        3 -> floatArrayOf(-1f, 0f, w, 0f, -1f, h, 0f, 0f, 1f)
        4 -> floatArrayOf(1f, 0f, 0f, 0f, -1f, h, 0f, 0f, 1f)
        5 -> floatArrayOf(0f, 1f, 0f, 1f, 0f, 0f, 0f, 0f, 1f)
        6 -> floatArrayOf(0f, -1f, h, 1f, 0f, 0f, 0f, 0f, 1f)
        7 -> floatArrayOf(0f, -1f, h, -1f, 0f, w, 0f, 0f, 1f)
        8 -> floatArrayOf(0f, 1f, 0f, -1f, 0f, w, 0f, 0f, 1f)
        else -> return Matrix()
    }
    return Matrix().apply { setValues(values) }
}
