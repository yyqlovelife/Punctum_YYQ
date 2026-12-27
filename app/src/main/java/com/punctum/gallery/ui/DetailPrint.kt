package com.punctum.gallery.ui

import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.Paint
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.punctum.gallery.R
import com.punctum.gallery.model.Photo
import com.punctum.gallery.model.PhotoCaption
import com.punctum.gallery.ui.theme.Bone
import kotlin.math.roundToInt

internal val COLUMN_MARGIN = 30.dp

internal fun detailBodyStyle(compact: Boolean, address: Boolean = false, compression: Float = 0f) =
    if (!compact) DetailTextStyle else DetailTextStyle.copy(
        fontSize = 12.75.sp, lineHeight = (16.5f - compression).sp,
        letterSpacing = if (address) 0.35.sp else 0.12.sp,
    )

internal data class PrintLine(val text: String, val style: TextStyle, val spaceBefore: Dp = 0.dp)

/** Immutable snapshot of what was visible when the user tapped Save, including a resolved address. */
internal data class DetailPage(
    val photo: Photo,
    val number: Int,
    val caption: PhotoCaption,
    val layout: DetailCaptionLayout,
    val pageWidth: Dp,
    val availableHeight: Dp,
    val density: Density,
) {
    val fields = photo.detailFields(legacy = layout == DetailCaptionLayout.ORIGINAL)
    val body = detailBodyStyle(layout.useCompactCaptionType, compression = compression())
    val headings = buildList {
        val compact = compactSpacing()
        val compression = compression()
        val top = if (compact) 32.dp - 18.dp * compression else 34.dp
        val title = if (layout.useCompactCaptionType) CompactTitleStyle else DetailTitleStyle
        add(PrintLine("No.$number", title, top))
        var gap = if (compact) 6.dp else 18.dp
        caption.place?.let {
            add(PrintLine(it, detailBodyStyle(layout.useCompactCaptionType, true, compression), gap))
            gap = if (compact) 2.dp else 0.dp
        }
        caption.date?.let {
            add(PrintLine(it, body, gap))
            gap = 0.dp
        }
        if (caption.date == null && caption.place != null) gap = 0.dp
        gap += if (compact) 15.dp - 8.dp * compression else 19.dp
        caption.camera?.let { add(PrintLine("Camera: $it", body, gap)) }
        // With no editable rows keep the original gaps and a target for restoring them.
        if (caption.camera == null) add(PrintLine("", body, gap))
    }

    private val rows get() = fields.size + listOfNotNull(caption.place, caption.date, caption.camera).size

    private fun compactSpacing() = with(density) {
        useCompactCaptionSpacing(layout, availableHeight, 23.5.sp.toDp() + 16.5.sp.toDp() * rows)
    }

    private fun compression(): Float {
        if (!compactSpacing()) return 0f
        val dateGap = if (caption.place != null && caption.date != null) 2.dp else 0.dp
        val preferred = 32.dp + 6.dp + dateGap + 15.dp + 23.5.dp + 16.5.dp * rows + 11.dp
        return ((preferred - availableHeight) / 34.dp).coerceIn(0f, 1f)
    }
}

@Composable
internal fun SingleColumnCaption(page: DetailPage, modifier: Modifier = Modifier) {
    Column(Modifier.fillMaxWidth().padding(horizontal = COLUMN_MARGIN)) {
        Column(Modifier.fillMaxWidth().then(modifier)) {
            page.headings.forEach { line ->
                if (line.spaceBefore > 0.dp) Spacer(Modifier.height(line.spaceBefore))
                if (line.text.isNotEmpty()) Text(line.text, style = line.style, color = Bone)
            }
        }
        page.fields.forEach { (key, value) -> Text("$key: $value", style = page.body, color = Bone) }
        Spacer(Modifier.navigationBarsPadding().height(86.dp))
    }
}

internal class CaptionDrawing(val height: Int, val draw: (Canvas) -> Unit)

/** Typeset at output resolution. No status bars, navigation padding, photo centering or zoom. */
internal fun DetailPage.printCaption(resources: Resources, width: Int): CaptionDrawing {
    if (layout == DetailCaptionLayout.PORTRAIT) {
        val render = compactCaptionDrawing(resources, this)
        val height = (width.toDouble() * PORTRAIT_DESIGN_HEIGHT / PORTRAIT_DESIGN_WIDTH).roundToInt()
        return CaptionDrawing(height.coerceAtLeast(1)) { render(it, width.toFloat(), null) }
    }
    val scale = width / pageWidth.value
    val margin = COLUMN_MARGIN.value * scale
    val room = (width - 2 * margin).roundToInt().coerceAtLeast(1)
    val regular = resources.getFont(R.font.newsreader_regular)
    val bold = resources.getFont(R.font.newsreader_semibold)
    var y = 0f
    val lines = (headings + fields.map { (label, text) -> PrintLine("$label: $text", body) }).mapNotNull { line ->
        y += line.spaceBefore.value * scale
        if (line.text.isEmpty()) return@mapNotNull null
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = Bone.toArgb()
            typeface = if (line.style.fontWeight == FontWeight.SemiBold) bold else regular
            textSize = with(this@printCaption.density) { line.style.fontSize.toDp().value * scale }
            letterSpacing = line.style.letterSpacing.value / line.style.fontSize.value
        }
        val lineHeight = with(density) { line.style.lineHeight.toDp().value * scale }
        val metrics = paint.fontMetricsInt
        val extra = lineHeight - (metrics.descent - metrics.ascent)
        val layout = StaticLayout.Builder.obtain(line.text, 0, line.text.length, paint, room)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL).setIncludePad(false)
            .setLineSpacing(extra, 1f).build()
        val top = y + extra * .5f
        y += lineHeight * layout.lineCount
        layout to top
    }
    // Mirror the opening space under the last printed row. The UI's 86dp is a scroll affordance.
    val height = (y + headings.first().spaceBefore.value * scale).roundToInt().coerceAtLeast(1)
    return CaptionDrawing(height) { canvas ->
        lines.forEach { (line, top) ->
            canvas.save()
            canvas.translate(margin, top)
            line.draw(canvas)
            canvas.restore()
        }
    }
}
