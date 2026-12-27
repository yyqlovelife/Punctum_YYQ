package com.punctum.gallery.data

import android.content.Context
import android.net.Uri
import com.punctum.gallery.model.PhotoCaption
import org.json.JSONObject

/** Per-media UI overrides live outside the replaceable EXIF / gallery caches. */
internal class PhotoCaptionStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("punctum_photo_captions", Context.MODE_PRIVATE)

    fun read(uri: Uri): PhotoCaption {
        val raw = prefs.getString(uri.toString(), null) ?: return PhotoCaption()
        return runCatching {
            val item = JSONObject(raw)
            fun field(key: String) = item.opt(key) as? String
            PhotoCaption(field("date"), field("place"), field("camera"))
        }.getOrDefault(PhotoCaption())
    }

    fun write(uri: Uri, changes: PhotoCaption) {
        val key = uri.toString()
        val editor = prefs.edit()
        if (changes == PhotoCaption()) {
            editor.remove(key)
        } else {
            val item = JSONObject().apply {
                put("date", changes.date)
                put("place", changes.place)
                put("camera", changes.camera)
            }
            editor.putString(key, item.toString())
        }
        editor.apply()
    }
}
