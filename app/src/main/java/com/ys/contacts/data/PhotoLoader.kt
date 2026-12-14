package com.ys.contacts.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

/**
 * Contact photos, bounded and cached. The app loads exactly one kind of image,
 * always from a content URI, so an LruCache and BitmapFactory are the whole
 * loader; Coil would bring a disk cache this app has no use for.
 */
object PhotoLoader {
    private val cache = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    @Volatile
    var revision: Int = 0
        private set

    fun invalidate() {
        synchronized(this) {
            cache.evictAll()
            revision += 1
        }
    }

    fun peek(uri: String?): Bitmap? = uri?.let { cache.get(it) }

    fun load(context: Context, uri: String, maxPx: Int = 512): Bitmap? {
        cache.get(uri)?.let { return it }
        val bitmap = runCatching {
            val resolver = context.contentResolver
            val parsed = Uri.parse(uri)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(parsed)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            var w = bounds.outWidth
            var h = bounds.outHeight
            while (w > 0 && h > 0 && (w / sample) > maxPx && (h / sample) > maxPx) sample *= 2
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val bmp = resolver.openInputStream(parsed)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return@runCatching null
            squareCrop(bmp, maxPx)
        }.getOrNull()
        if (bitmap != null) cache.put(uri, bitmap)
        return bitmap
    }

    private fun squareCrop(src: Bitmap, maxPx: Int): Bitmap {
        val size = minOf(src.width, src.height)
        val x = (src.width - size) / 2
        val y = (src.height - size) / 2
        val cropped = Bitmap.createBitmap(src, x, y, size, size)
        val scaled = if (size > maxPx) Bitmap.createScaledBitmap(cropped, maxPx, maxPx, true) else cropped
        if (scaled !== src) src.recycle()
        return scaled
    }
}

@Composable
fun rememberContactPhoto(uri: String?): ImageBitmap? {
    val context = LocalContext.current
    val key = remember(uri, PhotoLoader.revision) { uri }
    val state = produceState<ImageBitmap?>(initialValue = PhotoLoader.peek(key)?.asImageBitmap(), key1 = key, key2 = PhotoLoader.revision) {
        if (key != null && value == null) {
            value = withContext(Dispatchers.IO) { PhotoLoader.load(context.applicationContext, key)?.asImageBitmap() }
        }
    }
    return state.value
}

/** Turns a picked or captured image into a contact-sized JPEG/PNG under the provider's limit. */
object PhotoUtils {
    private const val MAX_EDGE = 720
    private const val MAX_BYTES = 900 * 1024

    fun prepareFromUri(context: Context, uri: Uri): ByteArray? = runCatching {
        val bmp = decodeBounded(context, uri, MAX_EDGE) ?: return@runCatching null
        val out = compress(bmp)
        bmp.recycle()
        out
    }.getOrNull()

    fun prepareFromBitmap(bitmap: Bitmap): ByteArray? = runCatching {
        val scaled = scaleToMax(bitmap, MAX_EDGE)
        val out = compress(scaled)
        if (scaled !== bitmap) scaled.recycle()
        out
    }.getOrNull()

    private fun decodeBounded(context: Context, uri: Uri, maxEdge: Int): Bitmap? {
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return runCatching {
                val source = android.graphics.ImageDecoder.createSource(resolver, uri)
                android.graphics.ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    val scale = minOf(1f, maxEdge.toFloat() / maxOf(w, h).toFloat())
                    if (scale < 1f) {
                        decoder.setTargetSize((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1))
                    }
                }
            }.getOrNull()
        }
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        var sample = 1
        while (maxOf(opts.outWidth, opts.outHeight) / (sample * 2) >= maxEdge) sample *= 2
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null
        val orientation = runCatching {
            ExifInterface(ByteArrayInputStream(bytes)).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        val rotated = applyOrientation(bmp, orientation)
        return scaleToMax(rotated, maxEdge)
    }

    private fun applyOrientation(src: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> { matrix.postRotate(90f); matrix.postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_TRANSVERSE -> { matrix.postRotate(270f); matrix.postScale(-1f, 1f) }
            else -> return src
        }
        val out = Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
        if (out !== src) src.recycle()
        return out
    }

    private fun scaleToMax(src: Bitmap, maxEdge: Int): Bitmap {
        val edge = maxOf(src.width, src.height)
        if (edge <= maxEdge) return src
        val scale = maxEdge.toFloat() / edge
        return Bitmap.createScaledBitmap(src, (src.width * scale).toInt().coerceAtLeast(1), (src.height * scale).toInt().coerceAtLeast(1), true)
    }

    private fun compress(src: Bitmap): ByteArray {
        var bitmap = src
        if (bitmap.hasAlpha()) {
            val png = ByteArrayOutputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.toByteArray()
            }
            if (png.size <= MAX_BYTES) return png
            // Too large for PNG: flatten onto white and continue as JPEG.
            val flat = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(flat)
            canvas.drawColor(Color.WHITE)
            canvas.drawBitmap(bitmap, 0f, 0f, null)
            if (bitmap !== src) bitmap.recycle()
            bitmap = flat
        }
        var quality = 88
        var out = ByteArrayOutputStream()
        while (true) {
            out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            if (out.size() <= MAX_BYTES || quality <= 55) break
            quality -= 8
        }
        if (out.size() > MAX_BYTES) {
            val smaller = Bitmap.createScaledBitmap(bitmap, bitmap.width * 3 / 4, bitmap.height * 3 / 4, true)
            out = ByteArrayOutputStream()
            smaller.compress(Bitmap.CompressFormat.JPEG, 78, out)
            smaller.recycle()
        }
        if (bitmap !== src) bitmap.recycle()
        return out.toByteArray()
    }
}
