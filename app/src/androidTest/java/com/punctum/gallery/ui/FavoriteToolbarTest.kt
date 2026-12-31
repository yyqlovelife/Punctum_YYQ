package com.punctum.gallery.ui

import android.content.ContentUris
import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.test.filters.SdkSuppress
import com.punctum.gallery.data.PhotoRepository
import com.punctum.gallery.model.Photo
import com.punctum.gallery.ui.theme.PunctumTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@SdkSuppress(minSdkVersion = 30)
class FavoriteToolbarTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val resolver get() = compose.activity.contentResolver
    private val created = mutableListOf<Uri>()

    private fun photo(): Photo {
        val name = "Punctum-test-${System.nanoTime()}.jpg"
        val uri = requireNotNull(resolver.insert(
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
            ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            },
        ))
        created.add(uri)
        val bitmap = Bitmap.createBitmap(480, 720, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(Color.DKGRAY)
        requireNotNull(resolver.openOutputStream(uri)).use {
            check(bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it))
        }
        bitmap.recycle()
        resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        // The album query uses the aggregate external volume, like a real gallery.
        val external = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, ContentUris.parseId(uri))
        return Photo(external, name, 480, 720)
    }

    private fun selected(uri: Uri): Boolean = requireNotNull(resolver.query(
        uri, arrayOf(MediaStore.MediaColumns.IS_FAVORITE), null, null, null,
    )).use { check(it.moveToFirst()); it.getInt(0) == 1 }

    private fun expect(action: String) {
        compose.waitUntil(5000) {
            compose.onAllNodesWithContentDescription(action).fetchSemanticsNodes().size == 1
        }
        compose.onNodeWithContentDescription(action).assertIsDisplayed()
    }

    @Test fun toolbarReadsAndWritesTheSystemItemAcrossPages() {
        try {
            val photos = listOf(photo(), photo())
            compose.setContent {
                PunctumTheme {
                    DetailScreen(false, photos, 0, null, emptyList(), null, null,
                        onDelete = { error("unexpected delete") }, onClose = {}, onPhotoViewed = {},
                        onWarmImages = {}, onRequestSystemAlbums = {}, onMovePhoto = { _, _ -> },
                        onAcknowledgeMove = {}, onClearMoveError = {})
                }
            }
            compose.onRoot().performTouchInput { click(center) }
            expect("收藏")
            val positions = listOf("返回", "收藏", "使用 Lightroom 编辑", "保存到 Punctum 图集", "移动到其他图集")
                .map { compose.onNodeWithContentDescription(it).fetchSemanticsNode().boundsInRoot.center }
            assertTrue(positions.zipWithNext().all { (a, b) -> a.x < b.x && kotlin.math.abs(a.y - b.y) <= 0.5f })
            compose.onNodeWithContentDescription("收藏").performTouchInput { click(center) }
            expect("取消收藏")
            assertTrue(selected(created.first()))
            compose.onRoot().performTouchInput { click(Offset(width * .9f, center.y)) }
            expect("收藏")
            assertEquals(false, selected(created.last()))
            // Model another gallery changing the item via its volume-specific URI.
            resolver.update(created.last(), ContentValues().apply {
                put(MediaStore.MediaColumns.IS_FAVORITE, 1)
            }, null, null)
            expect("取消收藏")
            compose.onNodeWithContentDescription("取消收藏").performTouchInput { click(center) }
            expect("收藏")
            assertEquals(false, selected(created.last()))
            assertTrue(selected(created.first()))
            compose.onRoot().performTouchInput { click(Offset(width * .1f, center.y)) }
            expect("取消收藏")
            compose.onNodeWithContentDescription("取消收藏").performTouchInput { click(center) }
            expect("收藏")
            assertEquals(false, selected(created.first()))
        } finally {
            created.forEach { resolver.delete(it, null, null) }
        }
    }

    @Test fun unindexedFilesHaveNoPrivateFavoriteState() {
        val uri = Uri.fromFile(compose.activity.cacheDir.resolve("not-in-media-store.jpg"))
        assertNull(runBlocking { PhotoRepository.readFavorite(compose.activity, uri) })
        compose.setContent { FavoriteButton(uri, true, Modifier) { error("unexpected write") } }
        compose.onNodeWithContentDescription("收藏").assertDoesNotExist()
        compose.onNodeWithContentDescription("取消收藏").assertDoesNotExist()
    }
}
