package com.punctum.gallery.ui

import android.content.ContentUris
import android.content.ContentValues
import android.graphics.Bitmap
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.filters.SdkSuppress
import com.punctum.gallery.data.PhotoRepository
import com.punctum.gallery.model.AlbumChoice
import com.punctum.gallery.model.Gallery
import com.punctum.gallery.model.GalleryOverview
import com.punctum.gallery.model.InvitationCardStyle
import com.punctum.gallery.model.SystemAlbum
import com.punctum.gallery.model.SystemFavorites
import com.punctum.gallery.ui.theme.PunctumTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@SdkSuppress(minSdkVersion = 30)
class SystemFavoritesAlbumTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    private val context get() = compose.activity
    private val resolver get() = context.contentResolver
    private val created = mutableListOf<Uri>()
    private val folder = "Punctum-${System.nanoTime()}"

    private fun insert(directory: String, favorite: Boolean, pending: Boolean = false): Uri {
        val collection = if (directory == "Download") {
            MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        }
        val uri = requireNotNull(resolver.insert(
            collection,
            ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "sample-${created.size}.jpg")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "$directory/$folder/")
                put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            },
        ))
        created += uri
        val image = Bitmap.createBitmap(48, 72, Bitmap.Config.ARGB_8888)
        requireNotNull(resolver.openOutputStream(uri)).use {
            check(image.compress(Bitmap.CompressFormat.JPEG, 95, it))
        }
        image.recycle()
        resolver.update(uri, ContentValues().apply {
            put(MediaStore.MediaColumns.IS_PENDING, if (pending) 1 else 0)
            put(MediaStore.MediaColumns.IS_FAVORITE, if (favorite) 1 else 0)
        }, null, null)
        return ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, ContentUris.parseId(uri))
    }

    @After fun removeOnlyTestImages() {
        created.forEach { resolver.delete(it, null, null) }
    }

    @Test fun membershipSpansFoldersAndRefreshesEvenWhenTheCountIsUnchanged() = runBlocking {
        val a = insert("DCIM", favorite = true)
        val b = insert("Pictures", favorite = true)
        val c = insert("Download", favorite = false)
        val pending = insert("Pictures", favorite = true, pending = true)
        val samples = setOf(a, b, c, pending)
        val folders = PhotoRepository.listDcimAndPicturesAlbums(context)
        val choices = PhotoRepository.albumChoices(context, folders).first()
        val favorites = choices.first() as SystemFavorites
        assertEquals(folders, choices.drop(1))
        assertTrue(SystemAlbum.isAlbumUri(favorites.uri))
        assertNull(SystemAlbum.bucketId(favorites.uri))
        assertNotEquals(SystemAlbum(0L, favorites.displayName, "Pictures/", 1).uri, favorites.uri)
        val gallery = Gallery(favorites.uri, "重命名")
        val original = PhotoRepository.loadPhotos(context, gallery.uri)
        assertEquals(favorites.itemCount, original.size)
        assertEquals(setOf(a, b), original.map { it.uri }.intersect(samples))
        assertEquals(PhotoRepository.FavoriteResult.Updated, PhotoRepository.setFavorite(context, b, false))
        assertEquals(PhotoRepository.FavoriteResult.Updated, PhotoRepository.setFavorite(context, c, true))
        val updated = PhotoRepository.loadPhotos(context, gallery.uri, original)
        assertEquals(setOf(a, c), updated.map { it.uri }.intersect(samples))
        val home = PhotoRepository.loadOverview(context, gallery, original, includeLegacyCovers = false)
        assertEquals(updated.size, home.count)
        assertFalse(b in home.coverUris || pending in home.coverUris)
        val physical = folders.first { it.relativePath.contains(folder) && it.relativePath.startsWith("Pictures") }
        assertTrue(PhotoRepository.loadPhotos(context, physical.uri).any { it.uri == b })
    }

    @Test fun selectionSurvivesCountChangesAndCannotBeAddedTwiceOrUsedAsAMoveTarget() {
        val sample = insert("Pictures", favorite = false)
        val folders = listOf(SystemAlbum(7, "测试相机", "DCIM/Camera/", 1000000))
        val existing = mutableStateOf(emptySet<String>())
        val moving = mutableStateOf(false)
        var chosen = emptyList<AlbumChoice>()
        compose.setContent {
            PunctumTheme {
                if (moving.value) {
                    MoveAlbumPickerDialog(folders, SystemFavorites.KEY, {}, {}, {})
                } else {
                    AlbumPickerDialog(folders, existing.value, {}, { chosen = it }, {})
                }
            }
        }
        fun expect(text: String) {
            compose.waitUntil(5000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
        }
        expect(SystemFavorites.TITLE)
        val first = compose.onNodeWithText(SystemFavorites.TITLE)
        assertTrue(first.fetchSemanticsNode().boundsInRoot.top <
            compose.onNodeWithText("测试相机").fetchSemanticsNode().boundsInRoot.top)
        first.performClick()
        val count = runBlocking {
            PhotoRepository.setFavorite(context, sample, true)
            PhotoRepository.albumChoices(context, folders).first().first().itemCount
        }
        expect("$count 项")
        compose.onNodeWithText("确定").performClick()
        assertEquals(listOf(SystemFavorites(count)), chosen)
        compose.runOnIdle { existing.value = setOf(SystemFavorites.KEY) }
        compose.onNodeWithText("已添加").assertIsDisplayed()
        compose.onNodeWithText("确定").assertIsNotEnabled()
        compose.runOnIdle { moving.value = true }
        compose.onNodeWithText("移动到图集").assertIsDisplayed()
        compose.onNodeWithText("测试相机").assertIsDisplayed()
        compose.onNodeWithText(SystemFavorites.TITLE).assertDoesNotExist()
    }

    @Test fun removingFavoritesLeavesTheNextFolderInPlaceEvenWithTheSameName() {
        val camera = SystemAlbum(11, "相机", "DCIM/Camera/", 1)
        val sameName = SystemAlbum(12, SystemFavorites.TITLE, "Pictures/系统收藏夹/", 1)
        val items = listOf(camera, SystemFavorites(0), sameName).map {
            GalleryOverview(Gallery(it.uri, it.displayName), loading = false)
        }
        val rows = mutableStateOf(items)
        val removed = mutableListOf<String>()
        compose.setContent {
            PunctumTheme {
                SwitcherScreen(
                    overviews = rows.value, canClose = false, title = "Your Punctums",
                    invitationStyle = InvitationCardStyle.TICKET,
                    postcardListState = rememberLazyListState(),
                    ticketListState = rememberLazyListState(),
                    reversalFilmGridState = rememberLazyGridState(),
                    onSelect = {}, onAdd = {}, onToggleInvitationStyle = {}, onShuffleSubtitle = {},
                    onRename = {}, onMove = { _, _ -> }, onClose = {},
                    onDelete = { key ->
                        removed += key
                        rows.value = rows.value.filterNot { it.gallery.uri.toString() == key }
                    },
                )
            }
        }
        compose.onNodeWithContentDescription("调整排序").performTouchInput { click() }
        val removeButtons = compose.onAllNodesWithContentDescription("删除画廊")
        compose.waitUntil(5000) { removeButtons.fetchSemanticsNodes().size == 3 }
        removeButtons[1].performTouchInput { click() }
        compose.onAllNodesWithContentDescription("删除画廊").assertCountEquals(2)
        assertEquals(listOf(SystemFavorites.KEY), removed)
        assertEquals(listOf(camera.uri, sameName.uri), rows.value.map { it.gallery.uri })
    }
}
