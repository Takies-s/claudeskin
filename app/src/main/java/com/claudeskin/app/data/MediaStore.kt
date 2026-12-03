package com.claudeskin.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlin.math.max

/**
 * Copies picked images into app-private storage, downscales them to a size the
 * vision models accept, and turns them into data URLs for OpenRouter.
 */
object MediaStore {
    const val MAX_IMAGES = 4
    private const val MAX_EDGE = 1568
    private const val JPEG_QUALITY = 88
    private val acceptedMimes = setOf("image/jpeg", "image/png", "image/webp")

    private val dataUrlCache = object : LinkedHashMap<String, String>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean =
            size > 6
    }

    fun importImage(context: Context, uri: Uri): Attachment {
        val resolver = context.contentResolver
        val declared = resolver.getType(uri)?.lowercase()
        val mime = if (declared in acceptedMimes) declared!! else "image/jpeg"

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            ?: throw IOException("Couldn't read that image.")
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IOException("That file isn't an image this build can read.")
        }

        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_EDGE) sample *= 2

        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: throw IOException("Couldn't decode that image.")

        val rotation = runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                when (ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)

        val scaled = scaleDown(decoded, MAX_EDGE)
        val upright = if (rotation == 0f) scaled else rotate(scaled, rotation)

        val id = UUID.randomUUID().toString()
        val dir = File(context.filesDir, "attachments").apply { mkdirs() }
        val keepAlpha = mime == "image/png" && upright.hasAlpha()
        val file = File(dir, if (keepAlpha) "$id.png" else "$id.jpg")
        file.outputStream().use { out ->
            upright.compress(
                if (keepAlpha) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG,
                JPEG_QUALITY,
                out,
            )
        }
        if (upright !== scaled) upright.recycle()
        if (scaled !== decoded) scaled.recycle()
        decoded.recycle()

        return Attachment(
            id = id,
            path = file.relativeTo(context.filesDir).path,
            mime = if (keepAlpha) "image/png" else "image/jpeg",
        )
    }

    /** Saves a camera capture through the same downscale path as a picked image. */
    fun importBitmap(context: Context, bitmap: Bitmap): Attachment {
        val scaled = scaleDown(bitmap, MAX_EDGE)
        val id = UUID.randomUUID().toString()
        val dir = File(context.filesDir, "attachments").apply { mkdirs() }
        val file = File(dir, "$id.jpg")
        file.outputStream().use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        }
        if (scaled !== bitmap) scaled.recycle()
        return Attachment(id = id, path = file.relativeTo(context.filesDir).path, mime = "image/jpeg")
    }

    /** Reads a small text file into the composer, or returns null when it isn't text. */
    fun readText(context: Context, uri: Uri, maxChars: Int = 20_000): String? {
        val bytes = runCatching {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull() ?: return null
        if (bytes.size > maxChars * 4) return null
        val text = runCatching { String(bytes, Charsets.UTF_8) }.getOrNull() ?: return null
        if (text.any { it.code in 0..8 }) return null
        return text.take(maxChars)
    }

    fun file(context: Context, attachment: Attachment): File =
        File(context.filesDir, attachment.path)

    fun dataUrl(context: Context, attachment: Attachment): String? {
        dataUrlCache[attachment.id]?.let { return it }
        val file = file(context, attachment)
        if (!file.exists()) return null
        val bytes = runCatching { file.readBytes() }.getOrNull() ?: return null
        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
        val url = "data:${attachment.mime};base64,$encoded"
        dataUrlCache[attachment.id] = url
        return url
    }

    fun delete(context: Context, attachment: Attachment) {
        dataUrlCache.remove(attachment.id)
        runCatching { file(context, attachment).delete() }
    }

    fun deleteAll(context: Context) {
        dataUrlCache.clear()
        runCatching { File(context.filesDir, "attachments").deleteRecursively() }
    }

    private fun scaleDown(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val edge = max(bitmap.width, bitmap.height)
        if (edge <= maxEdge) return bitmap
        val ratio = maxEdge.toFloat() / edge
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).toInt().coerceAtLeast(1),
            (bitmap.height * ratio).toInt().coerceAtLeast(1),
            true,
        )
    }

    private fun rotate(bitmap: Bitmap, degrees: Float): Bitmap {
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
