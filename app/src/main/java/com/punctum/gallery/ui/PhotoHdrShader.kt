package com.punctum.gallery.ui

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Gainmap
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import kotlin.math.pow

// Linear 1.0 is SDR white. Leave all values below white untouched. Use one
// scale for RGB so a colored light keeps its hue. Above the knee, a rational
// shoulder with matching slope rolls off the brightest channel without clipping.
private const val HIGHLIGHTS = """
    uniform shader photo;
    uniform float range;
    const float strength = $HIGHLIGHT_STRENGTH;
    // Match both the slope at the halfway mark and the panel ceiling at 1.0.
    const float bend = 2.0 * (strength - 1.0) / (1.0 - 0.5 * strength);
    half4 main(float2 xy) {
        half4 c = photo.eval(xy);
        if (c.a <= 0.0) return c;
        float3 rgb = toLinearSrgb(c.rgb / c.a);
        float y = dot(rgb, float3(0.2126, 0.7152, 0.0722));
        if (y <= 1.0) return c;
        float peak = max(rgb.r, max(rgb.g, rgb.b));
        float t = max(0.0, (peak - 1.0) / range - 0.5);
        float ceiling = 1.0 + range * strength * (0.5 + t / (1.0 + bend * t));
        float scale = min(1.0 + (strength - 1.0) * (y - 1.0) / y, ceiling / peak);
        if (scale <= 1.0) return c;
        return half4(fromLinearSrgb(rgb * scale) * c.a, c.a);
    }
"""

@RequiresApi(34)
internal fun createHighlightShader(): RuntimeShader? = try {
    RuntimeShader(HIGHLIGHTS)
} catch (_: IllegalArgumentException) {
    // Keep native Ultra HDR if the vendor shader compiler rejects the effect.
    null
}

/** A draw-only override. The cached original, gain pixels and SDR colors never change. */
@RequiresApi(34)
internal class PhotoHdrShader(bitmap: Bitmap, private val source: Gainmap) {
    private val shader = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
        setFilterMode(BitmapShader.FILTER_MODE_LINEAR)
    }
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
    private val bounds = RectF(0f, 0f, bitmap.width.toFloat(), bitmap.height.toFloat())
    private val matrix = Matrix()
    private val map = if (Build.VERSION.SDK_INT >= 35) Gainmap(source, source.gainmapContents) else null
    private val low = source.ratioMin
    private val high = source.ratioMax
    private val sdr = source.epsilonSdr
    private val hdr = source.epsilonHdr
    private var lastGain = 1f
    private var lastAmount = 1f

    fun draw(canvas: Canvas, destination: RectF, amount: Float, pages: PhotoHdrPages) {
        val headroom = pages.headroom
        val effect = if (headroom > 1f && amount > 0f) pages.highlights else null
        if (Build.VERSION.SDK_INT >= 35 && map != null) {
            val weight = if (effect == null) 1f else referenceGainWeight(
                headroom, source.minDisplayRatioForHdrTransition, source.displayRatioForFullHdr,
            )
            val next = amount * weight
            if (next != lastGain || amount != lastAmount) {
                if (next == 1f) shader.setOverrideGainmap(null) else {
                    map.setRatioMin(low[0].pow(next), low[1].pow(next), low[2].pow(next))
                    map.setRatioMax(high[0].pow(next), high[1].pow(next), high[2].pow(next))
                    fun epsilon(i: Int) = sdr[i] + (hdr[i] - sdr[i]) * amount
                    map.setEpsilonHdr(epsilon(0), epsilon(1), epsilon(2))
                    shader.setOverrideGainmap(map)
                }
                lastGain = next
                lastAmount = amount
            }
        } else {
            // Android 14 crossfades over the matching SDR copy drawn by OriginalPhotoTiles.
            paint.alpha = (255 * amount).toInt()
            if (paint.alpha == 0) return
        }
        matrix.setRectToRect(bounds, destination, Matrix.ScaleToFit.FILL)
        shader.setLocalMatrix(matrix)
        if (effect != null) {
            effect.setInputShader("photo", shader)
            effect.setFloatUniform("range", headroom - 1f)
        }
        paint.shader = effect ?: shader
        canvas.drawRect(destination, paint)
    }
}

// Most recent region decoders supply their own gain map. If one only returns
// the SDR pixels, match its oriented, padded crop to the base map. Never apply
// a whole-photo map independently to each tile.
@RequiresApi(34)
internal fun Bitmap.restoreTileGainmap(
    base: Bitmap?, rect: com.punctum.gallery.model.OriginalPixelRect, width: Int, height: Int,
) {
    if (hasGainmap()) return
    val source = base?.gainmap ?: return
    val data = source.gainmapContents
    fun pixel(position: Int, extent: Int, pixels: Int) =
        ((position.toLong() * pixels + extent / 2) / extent).toInt()
    val left = pixel(rect.left, width, data.width).coerceAtMost(data.width - 1)
    val top = pixel(rect.top, height, data.height).coerceAtMost(data.height - 1)
    val right = pixel(rect.right, width, data.width).coerceAtLeast(left + 1)
    val bottom = pixel(rect.bottom, height, data.height).coerceAtLeast(top + 1)
    val crop = Bitmap.createBitmap(data, left, top, right - left, bottom - top)
    gainmap = if (Build.VERSION.SDK_INT >= 35) Gainmap(source, crop)
    else Gainmap(crop).apply {
        source.ratioMin.let { setRatioMin(it[0], it[1], it[2]) }
        source.ratioMax.let { setRatioMax(it[0], it[1], it[2]) }
        source.gamma.let { setGamma(it[0], it[1], it[2]) }
        source.epsilonSdr.let { setEpsilonSdr(it[0], it[1], it[2]) }
        source.epsilonHdr.let { setEpsilonHdr(it[0], it[1], it[2]) }
        displayRatioForFullHdr = source.displayRatioForFullHdr
        minDisplayRatioForHdrTransition = source.minDisplayRatioForHdrTransition
    }
}
