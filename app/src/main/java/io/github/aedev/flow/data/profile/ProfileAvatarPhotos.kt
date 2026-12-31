package io.github.aedev.flow.data.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.Build
import android.util.AtomicFile
import coil.Coil
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Scale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The photos profiles use as avatars: one square WebP per profile, named by its id. The registry only records that a
 * profile has one and when it changed, and that version is what tells a cached image apart from a new photo.
 * Adapted from Flow-Tube/Flow to use workspace Coil 2 and manual AppContainer DI.
 */
class ProfileAvatarPhotos(
    context: Context,
) {
    private val context = context.applicationContext

    fun file(id: String): File = fileFor(context, id)

    /** Saves the picked image as [id]'s photo and returns its version, or null when it can't be read. */
    suspend fun save(
        id: String,
        source: Uri,
    ): Long? =
        withContext(Dispatchers.IO) {
            val request =
                ImageRequest
                    .Builder(context)
                    .data(source)
                    .size(PHOTO_PX)
                    .scale(Scale.FILL)
                    .allowHardware(false)
                    .memoryCachePolicy(CachePolicy.DISABLED)
                    .diskCachePolicy(CachePolicy.DISABLED)
                    .build()
            val drawable = (Coil.imageLoader(context).execute(request) as? SuccessResult)?.drawable
                ?: return@withContext null
            val bitmap = (drawable as? BitmapDrawable)?.bitmap ?: return@withContext null
            write(file(id), centreSquare(bitmap, PHOTO_PX))
            System.currentTimeMillis()
        }

    fun delete(id: String): Boolean = file(id).delete()

    private fun write(
        target: File,
        bitmap: Bitmap,
    ) {
        target.parentFile?.mkdirs()
        val file = AtomicFile(target)
        val out = file.startWrite()
        try {
            bitmap.compress(webp(), PHOTO_QUALITY, out)
            file.finishWrite(out)
        } catch (e: Exception) {
            file.failWrite(out)
            throw e
        }
    }

    @Suppress("DEPRECATION")
    private fun webp(): Bitmap.CompressFormat =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP

    companion object {
        const val DIR = "profile_avatars"
        private const val PHOTO_PX = 256
        private const val PHOTO_QUALITY = 90

        fun fileFor(
            context: Context,
            id: String,
        ): File = fileIn(context.filesDir, id)

        internal fun fileIn(
            filesDir: File,
            id: String,
        ): File {
            require(isSafeProfileId(id)) { "Unsafe profile id" }
            return File(filesDir, "$DIR/$id.webp")
        }
    }
}

/** The middle square of [source], scaled to [side] pixels. */
private fun centreSquare(
    source: Bitmap,
    side: Int,
): Bitmap {
    val edge = minOf(source.width, source.height)
    val square = Bitmap.createBitmap(source, (source.width - edge) / 2, (source.height - edge) / 2, edge, edge)
    return if (edge == side) square else Bitmap.createScaledBitmap(square, side, side, true)
}
