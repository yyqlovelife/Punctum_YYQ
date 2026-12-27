package com.punctum.gallery.model

/** Null follows the original value. An empty override intentionally hides that line. */
internal data class PhotoCaption(
    val date: String? = null,
    val place: String? = null,
    val camera: String? = null,
) {
    fun displayOver(original: PhotoCaption) = PhotoCaption(
        (date ?: original.date)?.takeIf(String::isNotBlank),
        (place ?: original.place)?.takeIf(String::isNotBlank),
        (camera ?: original.camera)?.takeIf(String::isNotBlank),
    )

    fun changesFrom(original: PhotoCaption): PhotoCaption {
        fun change(value: String?, default: String?): String? =
            value.orEmpty().trim().takeUnless { it == default.orEmpty().trim() }
        return PhotoCaption(change(date, original.date), change(place, original.place), change(camera, original.camera))
    }

    val filmDatePlace: String
        get() = listOfNotNull(date, place).filter(String::isNotBlank).joinToString("  ·  ")

    operator fun get(field: CaptionField) = when (field) {
        CaptionField.DATE -> date
        CaptionField.PLACE -> place
        CaptionField.CAMERA -> camera
    }.orEmpty()

    fun replacing(field: CaptionField, value: String): PhotoCaption = when (field) {
        CaptionField.DATE -> copy(date = value)
        CaptionField.PLACE -> copy(place = value)
        CaptionField.CAMERA -> copy(camera = value)
    }
}

internal enum class CaptionField(val label: String) { DATE("时间"), PLACE("地点"), CAMERA("机型") }

/** Reject an entire over-wide replacement. Never slice a paste, a surrogate pair or a ZWJ emoji. */
internal fun canEditCaption(before: String, after: String, fits: Boolean): Boolean {
    if (before == after) return true
    if (!fits && after.length >= before.length) return false
    if (after.any { it.isISOControl() || it == '\u2028' || it == '\u2029' }) return false
    var i = 0
    while (i < after.length) {
        val cp = after.codePointAt(i)
        if (cp in 0xd800..0xdfff) return false
        i += Character.charCount(cp)
    }
    if (fits) return true
    // An inherited camera/address may already be wider than the editor limit.
    // Backspace and selection deletion must still work one step at a time.
    val removed = before.length - after.length
    val first = after.commonPrefixWith(before).length
    return before.regionMatches(first + removed, after, first, after.length - first)
}
