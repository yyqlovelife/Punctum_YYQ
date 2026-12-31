package com.punctum.gallery.ui

import android.graphics.Bitmap
import android.graphics.Gainmap
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.draw
import kotlin.math.roundToInt

// A white vector is SDR white in an HDR window. Give its opaque strokes
// a neutral gain map so Android maps white to the same range as the photo.
internal fun Modifier.detailToolbarWhite(hdr: PhotoHdrPages?): Modifier {
    if (hdr == null || Build.VERSION.SDK_INT < 34) return this
    return drawWithCache {
        var glyph: ImageBitmap? = null
        onDrawWithContent {
            if (hdr.amount.value <= 0f || size.isEmpty()) {
                drawContent()
            } else {
                drawImage(glyph ?: whiteGlyph().also { glyph = it })
            }
        }
    }
}

@RequiresApi(34)
private fun ContentDrawScope.whiteGlyph(): ImageBitmap {
    val bitmap = Bitmap.createBitmap(
        size.width.roundToInt(), size.height.roundToInt(), Bitmap.Config.ARGB_8888,
    )
    val image = bitmap.asImageBitmap()
    draw(this, layoutDirection, Canvas(image), size) { this@whiteGlyph.drawContent() }
    val gain = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).apply { eraseColor(android.graphics.Color.WHITE) }
    bitmap.gainmap = Gainmap(gain).apply {
        // Matching gain and display ratios makes white track the current HDR
        // range up to three stops. This never requests a change to the window.
        val peak = 8f
        setRatioMin(1f, 1f, 1f)
        setRatioMax(peak, peak, peak)
        setEpsilonSdr(0f, 0f, 0f)
        setEpsilonHdr(0f, 0f, 0f)
        minDisplayRatioForHdrTransition = 1f
        displayRatioForFullHdr = peak
    }
    return image
}
