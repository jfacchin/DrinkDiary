package com.example.drinkdiary

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import java.io.File

// helpers for drink photos saved inside the app
object PhotoUtils {

    // biggest side of a saved photo, plenty for the screen and keeps files small
    private const val MAX_SIDE = 1600

    // shrinks big phone photos and turns them upright, returns false if the file isn't an image
    fun shrinkAndRotate(file: File): Boolean {
        return try {
            // read only the size first so we don't load a huge photo into memory
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false

            // load a smaller version, halving until it fits
            var sample = 1
            while (bounds.outWidth / sample > MAX_SIDE * 2 || bounds.outHeight / sample > MAX_SIDE * 2) {
                sample *= 2
            }
            val loaded = BitmapFactory.decodeFile(
                file.path,
                BitmapFactory.Options().apply { inSampleSize = sample }
            ) ?: return false

            // phones often save photos sideways and store the real direction separately
            val rotation = when (ExifInterface(file.path).getAttributeInt(
                ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
            )) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }

            // scale down to the max size and rotate in one step
            val scale = minOf(1f, MAX_SIDE.toFloat() / maxOf(loaded.width, loaded.height))
            val matrix = Matrix().apply {
                postScale(scale, scale)
                postRotate(rotation)
            }
            val fixed = Bitmap.createBitmap(loaded, 0, 0, loaded.width, loaded.height, matrix, true)

            // save it back over the same file as a jpeg
            file.outputStream().use { fixed.compress(Bitmap.CompressFormat.JPEG, 85, it) }
            if (fixed != loaded) fixed.recycle()
            loaded.recycle()
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
