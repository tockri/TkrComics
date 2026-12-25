package tk.tkr.tkrcomics.book

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.nio.channels.FileChannel
import java.nio.charset.Charset
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BookArchiveTest {
    @get:Rule
    val temporary = TemporaryFolder()

    private fun zip(vararg names: String, charset: Charset = Charsets.UTF_8): File {
        val file = temporary.newFile()
        ZipOutputStream(file.outputStream(), charset).use { zip ->
            names.forEach {
                zip.putNextEntry(ZipEntry(it))
                zip.write(it.toByteArray())
            }
        }
        return file
    }

    private fun open(file: File) = BookArchive.open(FileChannel.open(file.toPath()))

    @Test
    fun pagesAreSortedAcrossFolders() {
        open(zip("b/1.jpg", "a/10.png", "a/2.PNG", "a/", "a/readme.txt")).use {
            assertEquals(listOf("a/2.PNG", "a/10.png", "b/1.jpg"), it.pageNames)
        }
    }

    @Test
    fun pagesCanBeReadInAnyOrder() {
        open(zip("1.jpg", "2.jpg", "3.jpg")).use {
            assertArrayEquals("3.jpg".toByteArray(), it.readPage(2))
            assertArrayEquals("1.jpg".toByteArray(), it.readPage(0))
        }
    }

    @Test
    fun shiftJisNamesAreDecoded() {
        open(zip("表紙.jpg", charset = Charset.forName("windows-31j"))).use {
            assertEquals(listOf("表紙.jpg"), it.pageNames)
        }
    }

    @Test
    fun parentPathIsReadWithoutError() {
        open(zip("../1.jpg")).use { assertEquals(1, it.pageCount) }
    }

    @Test
    fun zipWithoutImagesFails() {
        val file = zip("readme.txt", "__MACOSX/1.jpg", "._1.jpg")
        assertThrows(IOException::class.java) { open(file) }
    }

    @Test
    fun brokenFilesFail() {
        val truncated = zip("1.jpg", "2.jpg").apply { writeBytes(readBytes().dropLast(40).toByteArray()) }
        val text = temporary.newFile().apply { writeText("not a zip") }
        val empty = temporary.newFile()
        listOf(truncated, text, empty).forEach { file ->
            assertThrows(IOException::class.java) { open(file) }
        }
    }

    @Test
    fun channelIsClosedOnFailure() {
        val channel = FileChannel.open(temporary.newFile().toPath())
        assertThrows(IOException::class.java) { BookArchive.open(channel) }
        assertFalse(channel.isOpen)
    }

    @Test
    fun pageNamesAreRecognizedByExtension() {
        assertTrue(listOf("1.jpg", "1.JPEG", "a.b/1.webp", "1.gif", "1.bmp", "1.avif").all(::isPageName))
        assertFalse(listOf("1", "jpg", "1.txt", "a.jpg/1", "a/._1.jpg", "a/__MACOSX/1.jpg").any(::isPageName))
    }

    @Test
    fun sampleSizeKeepsTheDisplayedSize() {
        assertEquals(1, sampleSize(1000, 1500, 2560, 1600))
        assertEquals(1, sampleSize(2000, 3000, 2560, 1600))
        assertEquals(2, sampleSize(2000, 3200, 2560, 1600))
        assertEquals(4, sampleSize(10240, 1000, 2560, 1600))
    }
}
