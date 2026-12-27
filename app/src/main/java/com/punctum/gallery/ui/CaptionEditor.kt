package com.punctum.gallery.ui

import android.icu.text.BreakIterator
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.punctum.gallery.data.PhotoCaptionStore
import com.punctum.gallery.model.CaptionField
import com.punctum.gallery.model.FILM_INFO_SIDE_MARGIN
import com.punctum.gallery.model.Photo
import com.punctum.gallery.model.PhotoCaption
import com.punctum.gallery.model.canEditCaption
import com.punctum.gallery.ui.theme.Bone
import com.punctum.gallery.ui.theme.DetailSerif
import com.punctum.gallery.ui.theme.DialogSurface
import com.punctum.gallery.ui.theme.Gold
import com.punctum.gallery.ui.theme.Muted
import com.punctum.gallery.ui.theme.galleryTitleFont
import java.util.Locale
import kotlin.math.floor

internal class CaptionEditor(val text: PhotoCaption, val target: Modifier)

@Composable
internal fun rememberCaptionEditor(
    photo: Photo,
    place: String?,
    number: Int,
    enabled: Boolean,
): CaptionEditor = key(photo.uri) {
    val context = LocalContext.current
    val store = remember(context) { PhotoCaptionStore(context) }
    var changes by remember { mutableStateOf(store.read(photo.uri)) }
    var editing by remember { mutableStateOf(false) }
    val original = PhotoCaption(photo.dateTaken, place ?: photo.coordinateText, photo.device)
    val display = changes.displayOver(original)
    if (editing && enabled) {
        // Freeze inherited values while typing. A geocoder reply must not replace a draft
        // or turn untouched coordinates into a permanent override.
        val initial = remember { display }
        val defaults = remember { original }
        CaptionDialog(photo, number, initial, defaults, onDismiss = { editing = false }) { updated ->
            changes = updated
            store.write(photo.uri, updated)
            editing = false
        }
    }
    val haptics = LocalHapticFeedback.current
    val open by rememberUpdatedState {
        editing = true
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    val target = if (!enabled) Modifier else Modifier
        .testTag("caption-editor-target")
        .semantics {
            onLongClick("编辑展示信息") { open(); true }
        }
        .pointerInput(photo.uri) {
            // Only claim a completed hold. Short taps, quick cuts and swipes still go
            // through the detail and projection gesture handlers.
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
                open()
                do {
                    val event = awaitPointerEvent()
                    event.changes.forEach { it.consume() }
                } while (event.changes.any { it.pressed })
            }
        }
    CaptionEditor(display, target)
}

internal val FilmCameraStyle = TextStyle(fontSize = 11.sp, lineHeight = 15.sp)
internal val FilmDatePlaceStyle = TextStyle(fontSize = 9.sp, lineHeight = 14.sp)
internal val FilmNumberStyle = TextStyle(fontSize = 10.sp, lineHeight = 15.sp, fontFamily = DetailSerif)

internal class CaptionLimits(
    private val textWidth: (String, TextStyle) -> Float,
    private val portraitWidth: ((String) -> Float)?,
    private val columnWidth: Float,
    private val filmWidth: Float,
    private val filmCameraWidth: Float,
    private val filmStyle: TextStyle,
) {
    private val breaks = BreakIterator.getCharacterInstance(Locale.ROOT)

    fun fits(field: CaptionField, value: PhotoCaption): Boolean {
        val text = value[field]
        if (text.isEmpty()) return true
        // Bound pathological runs of combining marks before layout. Count extended
        // grapheme clusters, then measure the actual shaped line including its prefix.
        if (text.length > 512) return false
        val camera = field == CaptionField.CAMERA
        val prefix = if (camera) "Camera: " else ""
        val normal = detailBodyStyle(compact = false)
        val narrow = detailBodyStyle(compact = true, address = field == CaptionField.PLACE)
        val room = columnWidth - textWidth(prefix, normal)
        var maxCharacters = floor(room / textWidth("0", normal).coerceAtLeast(1f)).toInt()
        if (portraitWidth != null) {
            maxCharacters = minOf(maxCharacters, floor(PORTRAIT_TEXT_WIDTH / portraitWidth("0")).toInt())
            if (portraitWidth(text) > PORTRAIT_TEXT_WIDTH) return false
        }
        breaks.setText(text)
        var count = 0
        while (breaks.next() != BreakIterator.DONE) if (++count > maxCharacters) return false
        if (textWidth(prefix + text, normal) > columnWidth || textWidth(prefix + text, narrow) > columnWidth) return false
        return if (camera) {
            textWidth(text, FilmCameraStyle.copy(fontFamily = galleryTitleFont(text))) <= filmCameraWidth
        } else {
            textWidth(value.filmDatePlace, filmStyle) <= filmWidth
        }
    }
}

@Composable
internal fun rememberCaptionLimits(photo: Photo, number: Int): CaptionLimits {
    val measurer = rememberTextMeasurer(cacheSize = 24)
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val resources = LocalContext.current.resources
    val filmStyle = MaterialTheme.typography.bodyMedium.merge(FilmDatePlaceStyle)
    // Also account for rotation back to portrait, and both film captions sharing one line.
    val width = minOf(configuration.screenWidthDp, configuration.smallestScreenWidthDp
        .takeIf { it > 0 } ?: configuration.screenWidthDp)
    val portrait = detailCaptionLayout(true, photo.width, photo.height) == DetailCaptionLayout.PORTRAIT
    return remember(measurer, density, width, number, portrait, resources, filmStyle) {
        fun measure(text: String, style: TextStyle) =
            measurer.measure(text, style, softWrap = false, maxLines = 1).size.width.toFloat()
        val paint = if (portrait) compactBodyPaint(resources) else null
        with(density) {
            val filmWidth = (width.dp - (2 * FILM_INFO_SIDE_MARGIN).dp).toPx() - 2f
            CaptionLimits(
                textWidth = ::measure,
                portraitWidth = paint?.let { { text -> it.measureText(text) } },
                columnWidth = (width.dp - COLUMN_MARGIN * 2).toPx() - 2f,
                filmWidth = filmWidth,
                filmCameraWidth = filmWidth - 12.dp.toPx() - measure("No.$number", FilmNumberStyle),
                filmStyle = filmStyle,
            )
        }
    }
}

private val Warning = Color(0xFFFF8079)

@Composable
private fun CaptionDialog(
    photo: Photo,
    number: Int,
    initial: PhotoCaption,
    original: PhotoCaption,
    onDismiss: () -> Unit,
    onConfirm: (PhotoCaption) -> Unit,
) {
    val limits = rememberCaptionLimits(photo, number)
    val focus = LocalFocusManager.current
    var draft by remember { mutableStateOf(initial) }
    val inputs = remember { mutableStateMapOf<CaptionField, TextFieldValue>() }
    val rejected = remember { mutableStateMapOf<CaptionField, Boolean>() }
    fun valid(field: CaptionField, caption: PhotoCaption) = caption[field] == original[field] ||
        caption[field] == initial[field] || limits.fits(field, caption)
    val canConfirm = CaptionField.entries.all { valid(it, draft) }
    fun confirm() {
        if (canConfirm) onConfirm(draft.changesFrom(original))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.punctumDialogChrome(),
        shape = PunctumDialogShape,
        containerColor = DialogSurface,
        tonalElevation = 0.dp,
        title = { PunctumDialogTitle("展示信息") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                CaptionField.entries.forEach { field ->
                    val text = draft[field]
                    val invalid = rejected[field] == true || !valid(field, draft)
                    TextField(
                        value = inputs[field] ?: TextFieldValue(text, TextRange(text.length)),
                        onValueChange = { edit ->
                            val proposal = draft.replacing(field, edit.text)
                            if (canEditCaption(text, edit.text, valid(field, proposal))) {
                                inputs[field] = edit
                                if (edit.text != text) {
                                    draft = proposal
                                    rejected.remove(field)
                                }
                            } else {
                                rejected[field] = true
                            }
                        },
                        label = { Text(field.label, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp)) },
                        textStyle = MaterialTheme.typography.bodyMedium,
                        singleLine = true,
                        isError = invalid,
                        keyboardOptions = KeyboardOptions(imeAction =
                            if (field == CaptionField.CAMERA) ImeAction.Done else ImeAction.Next),
                        keyboardActions = KeyboardActions(
                            onDone = { confirm() },
                            onNext = { focus.moveFocus(androidx.compose.ui.focus.FocusDirection.Next) },
                        ),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            errorContainerColor = Color.Transparent,
                            focusedTextColor = Bone, unfocusedTextColor = Bone,
                            focusedLabelColor = Gold, unfocusedLabelColor = Muted,
                            focusedIndicatorColor = Gold, unfocusedIndicatorColor = Bone.copy(alpha = .18f),
                            errorTextColor = Warning, errorLabelColor = Warning,
                            errorIndicatorColor = Warning, errorCursorColor = Warning,
                        ),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                            .testTag("caption-${field.name}").semantics {
                                if (invalid) error("超过显示宽度")
                            },
                    )
                }
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = {
                    inputs.clear()
                    rejected.clear()
                    draft = original
                }) { Text("恢复原值", color = Muted) }
                TextButton(onClick = onDismiss) { Text("取消", color = Bone) }
            }
        },
        confirmButton = {
            TextButton(onClick = ::confirm, enabled = canConfirm) {
                Text("确定", color = if (canConfirm) Gold else Muted)
            }
        },
    )
}
