package com.punctum.gallery.ui

import android.app.Activity
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.punctum.gallery.data.PhotoRepository
import com.punctum.gallery.data.PhotoRepository.FavoriteResult
import kotlinx.coroutines.launch

@Composable
internal fun FavoriteButton(uri: Uri, enabled: Boolean, modifier: Modifier, onError: () -> Unit) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || uri.scheme != "content") return
    // Changing pages cancels the old item's query, observer and press together.
    key(uri) { SystemFavoriteButton(uri, enabled, modifier, onError) }
}

@Composable
private fun SystemFavoriteButton(uri: Uri, enabled: Boolean, modifier: Modifier, onError: () -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val scope = rememberCoroutineScope()
    var favorite by remember { mutableStateOf<PhotoRepository.Favorite?>(null) }
    var revision by remember { mutableIntStateOf(0) }
    var writing by remember { mutableStateOf(false) }
    var requested by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var expected by remember { mutableStateOf<Boolean?>(null) }
    val confirmation = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) expected = requested
        requested = null
        revision++
    }

    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) revision++
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(revision) {
        val actual = PhotoRepository.readFavorite(context, uri)
        favorite = actual
        if (expected != null && actual?.selected != expected) onError()
        expected = null
    }

    val item = favorite ?: return
    DisposableEffect(item.mediaUri) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { revision++ }
        }
        val resolver = context.contentResolver
        resolver.registerContentObserver(item.mediaUri, false, observer)
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    PressFeedbackIconButton(
        modifier = Modifier.semantics { selected = item.selected },
        enabled = enabled && !writing && requested == null && expected == null,
        activateImmediatelyOnRelease = true,
        onClick = {
            if (!writing && requested == null && expected == null) {
                writing = true
                val target = !item.selected
                scope.launch {
                    when (val result = PhotoRepository.setFavorite(context, item.mediaUri, target)) {
                        FavoriteResult.Updated -> {
                            expected = target
                            revision++
                        }
                        is FavoriteResult.NeedsUserAction -> {
                            requested = target
                            try {
                                confirmation.launch(IntentSenderRequest.Builder(result.pendingIntent).build())
                            } catch (_: RuntimeException) {
                                requested = null
                                onError()
                            }
                        }
                        FavoriteResult.Failed -> onError()
                    }
                    writing = false
                }
            }
        },
    ) {
        if (item.selected) {
            Icon(Icons.Filled.Favorite, contentDescription = "取消收藏", tint = Color(0xFFFF3B30))
        } else {
            Icon(
                Icons.Outlined.FavoriteBorder, contentDescription = "收藏",
                modifier = modifier, tint = Color.White,
            )
        }
    }
}
