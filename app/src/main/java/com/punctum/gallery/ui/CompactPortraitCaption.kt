package com.punctum.gallery.ui

import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.text.TextPaint
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.punctum.gallery.R

private const val BODY = 41.5f
internal const val PORTRAIT_TEXT_WIDTH = 622f
internal const val PORTRAIT_DESIGN_WIDTH = 1440f
internal const val PORTRAIT_DESIGN_HEIGHT = 640f

internal fun compactBodyPaint(resources: Resources) =
    TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        typeface = resources.getFont(R.font.newsreader_regular)
        textSize = BODY
        color = 0xffd7d1c6.toInt()
    }

internal data class CaptionPlacement(val scale: Float, val left: Float, val top: Float)

/** Keep the approved print coordinates when there is room. A three-button navigation
 * bar can cover the last row, so lift the group together, shrinking only if a wrapped
 * original address cannot otherwise fit between the photograph and the bar. */
internal fun portraitPlacement(
    width: Float, inkTop: Float, inkBottom: Float, lastVisibleY: Float?,
): CaptionPlacement {
    val scale = width / PORTRAIT_DESIGN_WIDTH
    if (lastVisibleY == null || lastVisibleY <= 0f || inkBottom * scale <= lastVisibleY) {
        return CaptionPlacement(scale, 0f, 0f)
    }
    val fit = minOf(scale, lastVisibleY / (inkBottom - inkTop + 16f))
    return CaptionPlacement(fit, (width - PORTRAIT_DESIGN_WIDTH * fit) / 2, lastVisibleY - inkBottom * fit)
}

@Composable
internal fun CompactPortraitCaption(page: DetailPage, modifier: Modifier, target: Modifier) {
    val resources = LocalContext.current.resources
    val navigation = WindowInsets.navigationBars.getBottom(LocalDensity.current)
    val draw = remember(resources, page) { compactCaptionDrawing(resources, page) }
    val description = (listOfNotNull("No.${page.number}", page.caption.place, page.caption.date, page.caption.camera) +
        page.fields.map { (key, value) -> "$key $value" }).joinToString("\n")
    androidx.compose.foundation.layout.Box(modifier.semantics { contentDescription = description }.drawWithCache {
        val lastVisibleY = if (navigation > 0) size.height - navigation - 6.dp.toPx() else null
        onDrawBehind { draw(drawContext.canvas.nativeCanvas, size.width, lastVisibleY) }
    }) {
        Spacer(Modifier.fillMaxWidth(0.55f).aspectRatio(0.55f * PORTRAIT_DESIGN_WIDTH / PORTRAIT_DESIGN_HEIGHT).then(target))
    }
}

/** Baselines and ink edges from the approved 1440 × 2560 design, shared with original-pixel export. */
internal fun compactCaptionDrawing(resources: Resources, page: DetailPage): (Canvas, Float, Float?) -> Unit {
    val regular = resources.getFont(R.font.newsreader_regular)
    val semibold = resources.getFont(R.font.newsreader_semibold)
    val title = "No.${page.number}"
    val camera = page.caption.camera?.trim()
    val date = page.caption.date
    val location = page.caption.place
    val fields = page.fields
    fun paint(color: Int, heading: Boolean = false, tracked: Boolean = false) =
        TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            typeface = if (heading) semibold else regular
            textSize = if (heading) 83.5f else BODY
            this.color = color
            if (tracked) letterSpacing = 0.7f / BODY
        }
    val heading = paint(0xffede8dd.toInt(), heading = true)
    val caption = compactBodyPaint(resources)
    val label = paint(0xffbeb9ad.toInt(), tracked = true)
    val value = paint(0xffede8dd.toInt(), tracked = true)
    val lines = mutableListOf<String>()
    var line = ""
    for (part in location.orEmpty().split(" · ").filter { it.isNotBlank() }) {
        val next = if (line.isEmpty()) part else "$line · $part"
        if (line.isNotEmpty() && caption.measureText(next) > PORTRAIT_TEXT_WIDTH) {
            lines += line
            line = part
        } else line = next
    }
    if (line.isNotEmpty()) lines += line
    if (date != null) lines += date
    if (camera != null) lines += camera

    // Keep sparse captions compact. With all six fields the two columns
    // share their top and bottom ink edges, unless the address wraps.
    val count = fields.size
    val extra = (lines.size - 1).coerceIn(0, 5)
    val minHeight = intArrayOf(150, 228, 304, 359, 416, 466)[extra]
    val maxHeight = intArrayOf(210, 276, 340, 380, 416, 466)[extra]
    val leftHeight = intArrayOf(0, 0, 150, 176, 228, 275, 329)[count].coerceIn(minHeight, maxHeight)
    val rightHeight = when (count) {
        0, 1 -> 30
        6 -> 329
        else -> leftHeight.coerceIn(30 + (count - 1) * 60, 30 + (count - 1) * if (count == 2) 120 else 83)
    }
    val center = 309f
    val top = center - leftHeight / 2
    val bottom = top + leftHeight - 1
    val bounds = Rect()
    heading.getTextBounds(title, 0, title.length, bounds)
    val titleBase = top - bounds.top
    val rows = fields.map { (key, text) ->
        label.getTextBounds(key, 0, key.length, bounds)
        val start = 836f - bounds.left
        val room = 1337f - 836f - bounds.width() - 32f
        val fit = (room / value.measureText(text)).coerceAtMost(1f)
        value.getTextBounds(text, 0, text.length, bounds)
        Triple(start, 1337f - bounds.right * fit, fit)
    }
    val leftStep = ((leftHeight - 115f) / (lines.size - 1).coerceAtLeast(1)).coerceAtMost(55f)
    val leftBases = lines.indices.map { i ->
        val fromEnd = lines.lastIndex - i
        when {
            fromEnd == 0 -> {
                caption.getTextBounds(lines[i], 0, lines[i].length, bounds)
                bottom + 1 - bounds.bottom
            }
            fromEnd == 1 && camera != null -> bottom - 66f
            else -> bottom - (if (camera == null) 65f else 131f) -
                (fromEnd - if (camera == null) 1 else 2) * leftStep
        }
    }
    val leftFits = lines.map { (PORTRAIT_TEXT_WIDTH / caption.measureText(it)).coerceAtMost(1f) }
    val firstBase = center - rightHeight / 2 + 29f
    val step = (rightHeight - 30f) / (count - 1).coerceAtLeast(1)
    val inkTop = minOf(top, center - rightHeight / 2)
    val inkBottom = maxOf(bottom + 1, center + rightHeight / 2)
    return { canvas, width, lastVisibleY ->
        val placement = portraitPlacement(width, inkTop, inkBottom, lastVisibleY)
        canvas.save()
        canvas.translate(placement.left, placement.top)
        canvas.scale(placement.scale, placement.scale)
        canvas.drawText(title, 100f, titleBase, heading)
        lines.forEachIndexed { i, text ->
            caption.textScaleX = leftFits[i]
            canvas.drawText(text, 102f, leftBases[i], caption)
        }
        fields.forEachIndexed { i, (key, text) ->
            val (start, end, fit) = rows[i]
            val y = firstBase + i * step
            canvas.drawText(key, start, y, label)
            value.textScaleX = fit
            canvas.drawText(text, end, y, value)
        }
        canvas.restore()
    }
}
