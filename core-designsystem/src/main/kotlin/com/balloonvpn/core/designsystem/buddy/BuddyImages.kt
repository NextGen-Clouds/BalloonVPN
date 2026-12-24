package com.balloonvpn.core.designsystem.buddy

import android.content.res.Resources
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalResources
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Decodes the 3D pictures off the main thread and keeps the recent ones. */
object BuddyImages {
    /** Screenshot tests cannot wait for a background thread. */
    var immediate = false

    private val cache = object : LruCache<Int, ImageBitmap>(36 * 1024) {
        override fun sizeOf(key: Int, value: ImageBitmap) = value.width * value.height * 4 / 1024
    }

    fun cached(@DrawableRes id: Int): ImageBitmap? = cache[id]

    fun decode(resources: Resources, @DrawableRes id: Int): ImageBitmap =
        cache[id] ?: BitmapFactory.decodeResource(resources, id, BitmapFactory.Options().apply { inScaled = false })
            .asImageBitmap().also {
                it.prepareToDraw()
                cache.put(id, it)
            }
}

/** The pictures, or null until all of them are ready. The last complete set stays until the next one is. */
@Composable
internal fun rememberPictures(ids: List<Int>): Map<Int, ImageBitmap>? {
    val resources = LocalResources.current
    var ready by remember {
        mutableStateOf(
            if (BuddyImages.immediate) ids.associateWith { BuddyImages.decode(resources, it) }
            else ids.mapNotNull { id -> BuddyImages.cached(id)?.let { id to it } }.toMap().takeIf { it.size == ids.size },
        )
    }
    if (BuddyImages.immediate) return remember(ids) { ids.associateWith { BuddyImages.decode(resources, it) } }
    LaunchedEffect(ids) {
        if (ready?.keys?.containsAll(ids) != true) ready = withContext(Dispatchers.Default) { ids.associateWith { BuddyImages.decode(resources, it) } }
    }
    return ready
}

/** A single 3D picture, such as a gift or a coin. */
@Composable
fun rememberPicture(@DrawableRes id: Int): ImageBitmap? = rememberPictures(remember(id) { listOf(id) })?.get(id)

/** The names of all rendered layers, for tests. */
internal val pictureNames: Set<String> get() = BuddyRig.parts.keys
