package com.xateenergia.vendedoresminum.utils

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import java.io.File

/**
 * Reduz a foto da camera antes de guardar: lado maior de ate 1600 px e JPEG 80.
 * Uma foto de 4 MB vira algo perto de 300 KB, o que pesa menos no envio.
 *
 * Nunca perde a foto: grava num arquivo temporario e so troca pelo original
 * quando deu certo. Qualquer erro (arquivo corrompido, falta de memoria) deixa
 * a foto original como estava.
 */
object PhotoCompressor {
    private const val MAX_SIDE = 1600
    private const val QUALITY = 80

    /** Devolve true quando a foto foi reduzida; false deixa o original intacto. */
    fun compressInPlace(file: File): Boolean {
        if (!file.exists() || file.length() == 0L) return false
        val tmp = File(file.parentFile, file.name + ".tmp")
        return try {
            val output = decodeScaledAndRotated(file) ?: return false
            val written = try {
                tmp.outputStream().use { output.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }
            } finally {
                output.recycle()
            }
            if (written && tmp.length() > 0L && tmp.renameTo(file)) {
                true
            } else {
                tmp.delete()
                false
            }
        } catch (e: Exception) {
            Log.w("PhotoCompressor", "Foto mantida sem compressao", e)
            tmp.delete()
            false
        } catch (e: OutOfMemoryError) {
            Log.w("PhotoCompressor", "Sem memoria para comprimir; foto mantida", e)
            tmp.delete()
            false
        }
    }

    private fun decodeScaledAndRotated(file: File): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val largest = maxOf(bounds.outWidth, bounds.outHeight)
        if (largest <= 0) return null

        var sample = 1
        while (largest / (sample * 2) >= MAX_SIDE) sample *= 2
        val decoded = BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample }
        ) ?: return null

        val scale = MAX_SIDE.toFloat() / maxOf(decoded.width, decoded.height)
        val rotation = rotationOf(file)
        val matrix = Matrix().apply {
            if (scale < 1f) postScale(scale, scale)
            if (rotation != 0f) postRotate(rotation)
        }
        if (matrix.isIdentity) return decoded
        return try {
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        } finally {
            decoded.recycle()
        }
    }

    /** A camera grava a orientacao no EXIF; ao regravar, a rotacao vai para os pixels. */
    private fun rotationOf(file: File): Float = when (
        ExifInterface(file.absolutePath).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    ) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
}
