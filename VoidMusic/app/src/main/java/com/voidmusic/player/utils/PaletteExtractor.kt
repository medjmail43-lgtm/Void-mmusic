package com.voidmusic.player.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.palette.graphics.Palette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object PaletteExtractor {

    private val defaultVoidAccent = Color(0xFF9D4EDD)

    suspend fun extractAccent(context: Context, artworkUri: Uri?): Color =
        withContext(Dispatchers.IO) {
            if (artworkUri == null) return@withContext defaultVoidAccent
            try {
                val bitmap = context.contentResolver.openInputStream(artworkUri)?.use { stream ->
                    val options = BitmapFactory.Options().apply {
                        inSampleSize = 4
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    BitmapFactory.decodeStream(stream, null, options)
                } ?: return@withContext defaultVoidAccent

                val palette = Palette.from(bitmap).generate()
                bitmap.recycle()

                val swatch = palette.vibrantSwatch
                    ?: palette.lightVibrantSwatch
                    ?: palette.mutedSwatch
                    ?: palette.dominantSwatch

                swatch?.let { Color(it.rgb) } ?: defaultVoidAccent
            } catch (_: Exception) {
                defaultVoidAccent
            }
        }
}
