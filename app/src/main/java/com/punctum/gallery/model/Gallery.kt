package com.punctum.gallery.model

import android.net.Uri

/** A saved folder or a live selection from the system photo library. */
data class Gallery(
    val uri: Uri,
    val displayName: String,
    val styleId: String = GalleryStyle.ORIGINAL.id,
    val sortOrder: PhotoSortOrder = PhotoSortOrder.CAPTURE,
) {
    val isSystemFavorites: Boolean get() = uri.toString() == SystemFavorites.KEY
}

/** 画廊展示风格。V0.0.1 仅实现「原幅」，其余为后续扩展预留。 */
enum class GalleryStyle(val id: String, val label: String) {
    ORIGINAL("original", "原幅");

    companion object {
        fun from(id: String?): GalleryStyle = entries.firstOrNull { it.id == id } ?: ORIGINAL
    }
}
