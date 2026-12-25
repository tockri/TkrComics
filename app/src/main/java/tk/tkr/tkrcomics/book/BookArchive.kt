package tk.tkr.tkrcomics.book

import org.apache.commons.compress.archivers.zip.ZipArchiveEntry
import org.apache.commons.compress.archivers.zip.ZipFile
import java.io.Closeable
import java.io.IOException
import java.nio.channels.SeekableByteChannel
import java.nio.charset.Charset

/** zipの中の画像を、ページの順に読み出す。 */
class BookArchive private constructor(private val zip: ZipFile, private val pages: List<ZipArchiveEntry>) : Closeable {
    val pageCount: Int get() = pages.size

    val pageNames: List<String> get() = pages.map { it.name }

    @Throws(IOException::class)
    fun readPage(index: Int): ByteArray = zip.getInputStream(pages[index]).use { it.readBytes() }

    override fun close() = zip.close()

    companion object {
        // UTF-8の印がない名前は、日本語のWindowsで作られたものとして読む
        private val LegacyCharset: Charset = Charset.forName("windows-31j")

        /** 開けなければ [IOException] を投げ、[channel] を閉じる。 */
        @Throws(IOException::class)
        fun open(channel: SeekableByteChannel): BookArchive {
            var opened = false
            try {
                val zip = ZipFile.builder()
                    .setSeekableByteChannel(channel)
                    .setCharset(LegacyCharset)
                    .setIgnoreLocalFileHeader(true)
                    .get()
                val pages = zip.entries.asSequence()
                    .filter { !it.isDirectory && isPageName(it.name) && zip.canReadEntryData(it) }
                    .sortedWith(compareBy(NaturalOrder) { it.name })
                    .toList()
                if (pages.isEmpty()) throw IOException("No readable images")
                opened = true
                return BookArchive(zip, pages)
            } catch (e: IllegalArgumentException) {
                throw IOException("Broken zip", e)
            } finally {
                if (!opened) channel.close()
            }
        }
    }
}

private val ImageExtensions = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "avif")

internal fun isPageName(path: String): Boolean {
    val segments = path.split('/')
    val name = segments.last()
    return "__MACOSX" !in segments &&
        !name.startsWith("._") &&
        name.substringAfterLast('.', "").lowercase() in ImageExtensions
}
