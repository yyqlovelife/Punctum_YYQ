package com.punctum.gallery.model

import android.net.Uri

/** Both sources can be added to the home screen. Only a folder can receive a move. */
sealed interface AlbumChoice {
    val displayName: String
    val itemCount: Int
    val uri: Uri
}

/** The identifier never depends on a folder, the current count or a user rename. */
data class SystemFavorites(override val itemCount: Int) : AlbumChoice {
    override val displayName: String get() = TITLE
    override val uri: Uri get() = Uri.parse(KEY)

    companion object {
        const val KEY = "punctum://album/favorites"
        const val TITLE = "系统收藏夹"
    }
}

/** DCIM / Pictures 下的一个实体图集。 */
data class SystemAlbum(
    val bucketId: Long,
    override val displayName: String,
    val relativePath: String,
    override val itemCount: Int,
) : AlbumChoice {
    override val uri: Uri
        get() = albumUri(bucketId, relativePath, displayName)

    companion object {
        private const val SCHEME = "punctum"
        private const val HOST = "album"

        fun albumUri(bucketId: Long, relativePath: String, displayName: String): Uri =
            Uri.Builder()
                .scheme(SCHEME)
                .authority(HOST)
                .appendQueryParameter("id", bucketId.toString())
                .appendQueryParameter("path", relativePath)
                .appendQueryParameter("name", displayName)
                .build()

        fun isAlbumUri(uri: Uri): Boolean =
            uri.scheme == SCHEME && uri.host == HOST

        fun bucketId(uri: Uri): Long? =
            uri.getQueryParameter("id")?.toLongOrNull()
    }
}
