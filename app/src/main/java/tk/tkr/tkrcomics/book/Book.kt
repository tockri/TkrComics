package tk.tkr.tkrcomics.book

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.Closeable
import java.io.IOException
import java.nio.ByteBuffer
import java.util.concurrent.ConcurrentHashMap

/** 開いている book。メソッドはファイルを読むため、メインスレッドから呼ばない。 */
class Book private constructor(private val archive: BookArchive) : Closeable {
    private val wide = ConcurrentHashMap<Int, Boolean>()

    val pageCount: Int get() = archive.pageCount

    /** 横長の画像か。読めない画像は縦長とみなす。 */
    fun isWide(index: Int): Boolean = wide.getOrPut(index) {
        val bounds = readPage(index)?.let(::readBounds)
        bounds != null && bounds.outWidth > bounds.outHeight
    }

    /** [maxWidth] × [maxHeight] に収めて表示するのに十分な大きさで読む。読めなければ null。 */
    fun loadPage(index: Int, maxWidth: Int, maxHeight: Int): Bitmap? =
        readPage(index)?.let { decodeBitmap(index, it, maxWidth, maxHeight) }

    /** [loadPage] と同じ大きさで読む。GIFアニメは動く画像として読む。 */
    fun loadPageImage(index: Int, maxWidth: Int, maxHeight: Int): PageImage {
        val bytes = readPage(index) ?: return PageImage(index, null)
        val animation = if (isGif(bytes)) decodeAnimation(bytes, maxWidth, maxHeight) else null
        val bitmap = if (animation == null) decodeBitmap(index, bytes, maxWidth, maxHeight) else null
        animation?.let { wide[index] = it.intrinsicWidth > it.intrinsicHeight }
        return PageImage(index, bitmap, animation)
    }

    override fun close() = archive.close()

    private fun decodeBitmap(index: Int, bytes: ByteArray, maxWidth: Int, maxHeight: Int): Bitmap? {
        val bounds = readBounds(bytes)
        wide[index] = bounds.outWidth > bounds.outHeight
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxWidth, maxHeight)
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }

    /** 動かない画像や、壊れた画像なら null。 */
    private fun decodeAnimation(bytes: ByteArray, maxWidth: Int, maxHeight: Int): AnimatedImageDrawable? = try {
        ImageDecoder.decodeDrawable(ImageDecoder.createSource(ByteBuffer.wrap(bytes))) { decoder, info, _ ->
            decoder.setTargetSampleSize(sampleSize(info.size.width, info.size.height, maxWidth, maxHeight))
        } as? AnimatedImageDrawable
    } catch (_: IOException) {
        null
    }

    private fun readPage(index: Int): ByteArray? = try {
        archive.readPage(index)
    } catch (_: IOException) {
        null
    }

    private fun readBounds(bytes: ByteArray) = BitmapFactory.Options().apply {
        inJustDecodeBounds = true
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, this)
    }

    companion object {
        @Throws(IOException::class)
        fun open(resolver: ContentResolver, uri: Uri): Book {
            val descriptor = openDescriptor(resolver, uri) ?: throw IOException("Provider returned nothing")
            val channel = ParcelFileDescriptor.AutoCloseInputStream(descriptor).channel
            return Book(BookArchive.open(channel))
        }

        private fun openDescriptor(resolver: ContentResolver, uri: Uri): ParcelFileDescriptor? = try {
            resolver.openFileDescriptor(uri, "r")
        } catch (e: SecurityException) {
            throw IOException("Permission lost", e)
        } catch (e: IllegalArgumentException) {
            throw IOException("Not found", e)
        }
    }
}

private val GifHeader = "GIF8".toByteArray()

private fun isGif(bytes: ByteArray) =
    bytes.size > GifHeader.size && GifHeader.indices.all { bytes[it] == GifHeader[it] }

/** 縮小しても表示する大きさを下回らない、最大の縮小率（2の累乗）。 */
internal fun sampleSize(width: Int, height: Int, maxWidth: Int, maxHeight: Int): Int {
    val shrink = maxOf(width.toFloat() / maxWidth, height.toFloat() / maxHeight)
    var sample = 1
    while (sample * 2 <= shrink) sample *= 2
    return sample
}
