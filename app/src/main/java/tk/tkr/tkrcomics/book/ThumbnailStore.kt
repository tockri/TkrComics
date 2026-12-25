package tk.tkr.tkrcomics.book

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import tk.tkr.tkrcomics.library.BookFile
import java.io.File
import java.io.IOException
import java.security.MessageDigest

/** book の最初のページを縮小して、アプリのキャッシュに保存する。 */
class ThumbnailStore(context: Context, private val io: CoroutineDispatcher = Dispatchers.IO) {
    private val resolver = context.contentResolver
    private val directory = File(context.cacheDir, "thumbnails")
    private val permits = Semaphore(MAX_CONCURRENT)
    private val memory = object : LruCache<String, Bitmap>(MEMORY_BYTES) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    /** 作れなければ null。 */
    suspend fun load(book: BookFile): Bitmap? {
        val key = cacheKey(book)
        memory[key]?.let { return it }
        return permits.withPermit {
            withContext(io) {
                val file = File(directory, key)
                BitmapFactory.decodeFile(file.path) ?: create(book)?.also { save(it, file) }
            }
        }?.also { memory.put(key, it) }
    }

    private fun create(book: BookFile): Bitmap? = try {
        Book.open(resolver, book.uri).use { it.loadPage(0, WIDTH, HEIGHT) }
    } catch (_: IOException) {
        null
    }

    private fun save(bitmap: Bitmap, file: File) {
        try {
            directory.mkdirs()
            // 途中まで書いたファイルを読まないよう、書き終えてから名前を変える
            val temporary = File.createTempFile("thumbnail", null, directory)
            temporary.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, QUALITY, it) }
            temporary.renameTo(file)
        } catch (_: IOException) {
            // 保存できなくても、次に作り直せばよい
        }
    }

    private fun cacheKey(book: BookFile): String {
        val source = "${book.id}|${book.size}|${book.lastModified}"
        return MessageDigest.getInstance("SHA-256").digest(source.toByteArray()).joinToString("") { "%02x".format(it) }
    }

    private companion object {
        const val MAX_CONCURRENT = 3
        const val MEMORY_BYTES = 48 * 1024 * 1024
        const val WIDTH = 360
        const val HEIGHT = 512
        const val QUALITY = 85
    }
}
