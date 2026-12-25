package tk.tkr.tkrcomics.ui.viewer

import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.IntSize
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import tk.tkr.tkrcomics.book.Book
import tk.tkr.tkrcomics.book.PageImage
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class AnimatedPageTest {
    @get:Rule
    val compose = createComposeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val file = File.createTempFile("animated", ".zip", context.cacheDir)

    @After
    fun deleteFile() {
        file.delete()
    }

    private fun load(gif: ByteArray): PageImage {
        ZipOutputStream(file.outputStream()).use {
            it.putNextEntry(ZipEntry("1.gif"))
            it.write(gif)
        }
        return Book.open(context.contentResolver, Uri.fromFile(file)).use {
            it.loadPageImage(0, VIEWPORT.width, VIEWPORT.height)
        }
    }

    @Test
    fun gifFramesAreShownInTurn() {
        val page = load(HEADER + LOOP + RED_FRAME + BLUE_FRAME + TRAILER)
        assertNotNull(page.animation)
        compose.setContent {
            ViewerScreen(
                state = ViewerState.Reading("GIF", pageCount = 1, page = 0, twoPages = false, pages = listOf(page)),
                actions = ViewerActions({}, {}, {}, {}, {}, {}),
            )
        }
        val seen = mutableSetOf<Color>()
        compose.waitUntil(TIMEOUT) {
            val pixels = compose.onNodeWithContentDescription("1 ページ目").captureToImage().toPixelMap()
            seen += pixels[pixels.width / 2, pixels.height / 2]
            Color.Red in seen && Color.Blue in seen
        }
    }

    @Test
    fun stillGifIsLoadedAsBitmap() {
        val page = load(HEADER + RED_FRAME + TRAILER)
        assertNull(page.animation)
        assertNotNull(page.bitmap)
    }

    /** 1×1の画像を、赤と青で0.3秒ごとに切り替えるGIF。 */
    private companion object {
        const val TIMEOUT = 15_000L
        val VIEWPORT = IntSize(100, 100)
        val HEADER = "GIF89a".toByteArray() + bytes("01000100800000" + "FF0000" + "0000FF")
        val LOOP = bytes("21FF0B") + "NETSCAPE2.0".toByteArray() + bytes("0301000000")
        val RED_FRAME = bytes("21F904041E000000" + "2C00000000010001000002024401" + "00")
        val BLUE_FRAME = bytes("21F904041E000000" + "2C00000000010001000002024C01" + "00")
        val TRAILER = bytes("3B")

        fun bytes(hex: String) = hex.chunked(2).map { it.toInt(radix = 16).toByte() }.toByteArray()
    }
}
