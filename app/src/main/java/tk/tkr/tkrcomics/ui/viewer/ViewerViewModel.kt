package tk.tkr.tkrcomics.ui.viewer

import android.app.Application
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import tk.tkr.tkrcomics.book.Book
import tk.tkr.tkrcomics.library.BookFile
import tk.tkr.tkrcomics.settings.SettingsStore
import java.io.IOException

/** 読み込んだページ。[bitmap] が null なら、画像が壊れている。 */
data class PageImage(val index: Int, val bitmap: Bitmap?)

sealed interface ViewerState {
    val title: String

    data class Loading(override val title: String) : ViewerState

    data class Failed(override val title: String) : ViewerState

    /** [pages] は読む順。最初の画像を読み終えるまでは空。 */
    data class Reading(
        override val title: String,
        val pageCount: Int,
        val page: Int,
        val twoPages: Boolean,
        val pages: List<PageImage>,
    ) : ViewerState
}

class ViewerViewModel @JvmOverloads constructor(
    application: Application,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : AndroidViewModel(application) {
    private class Session(val file: BookFile, val book: Book) {
        fun layout(twoPages: Boolean) = SpreadLayout(book.pageCount, twoPages, book::isWide)
    }

    private val settings = SettingsStore(application)
    private val resolver = application.contentResolver
    private val navigation = Mutex()
    private val images = LruCache<Int, PageImage>(CACHED_PAGES)
    private var viewport = IntSize.Zero
    private var session: Session? = null
    private var opening: Job? = null
    private var showing: Job? = null

    /** 本を開いていなければ null。 */
    var state: ViewerState? by mutableStateOf(null)
        private set

    fun open(file: BookFile) {
        close()
        state = ViewerState.Loading(file.title)
        opening = viewModelScope.launch {
            var opened: Book? = null
            try {
                withContext(io) {
                    opened = Book.open(
                        resolver,
                        file.uri,
                    )
                }
                val book = checkNotNull(opened)
                session = Session(file, book)
                opened = null
                val page = settings.lastPage(file.id).coerceIn(0, book.pageCount - 1)
                state = ViewerState.Reading(file.title, book.pageCount, page, viewport.isLandscape, emptyList())
                show()
            } catch (_: IOException) {
                state = ViewerState.Failed(file.title)
            } finally {
                // 開いている途中で本棚に戻ったとき
                opened?.close()
            }
        }
    }

    fun close() {
        opening?.cancel()
        showing?.cancel()
        val book = session?.book
        session = null
        state = null
        images.evictAll()
        if (book != null) viewModelScope.launch(io) { book.close() }
    }

    fun resize(size: IntSize) {
        if (size == viewport || size.width == 0 || size.height == 0) return
        viewport = size
        images.evictAll()
        val reading = state as? ViewerState.Reading ?: return
        state = reading.copy(twoPages = size.isLandscape)
        show()
    }

    fun next() = move { next(it) }

    fun previous() = move { previous(it) }

    fun shift(pages: Int) = move { shift(it, pages) }

    fun jumpTo(page: Int) = move { page }

    override fun onCleared() {
        session?.book?.close()
    }

    /** 続けてタップされても1回ずつ動くよう、順番に処理する。 */
    private fun move(target: SpreadLayout.(Int) -> Int) {
        viewModelScope.launch {
            navigation.withLock {
                val current = session ?: return@withLock
                val before = state as? ViewerState.Reading ?: return@withLock
                val layout = current.layout(before.twoPages)
                val page = withContext(io) { layout.target(before.page) }
                val after = state as? ViewerState.Reading
                if (session !== current || after == null || page == after.page) return@withLock
                state = after.copy(page = page)
                settings.saveLastPage(current.file.id, page)
                show()
            }
        }
    }

    /** 今のページの画像を読んで表示し、前後のページも先に読んでおく。 */
    private fun show() {
        val current = session
        val reading = state as? ViewerState.Reading
        if (current == null || reading == null || viewport == IntSize.Zero) return
        val book = current.book
        val layout = current.layout(reading.twoPages)
        val size = viewport
        showing?.cancel()
        showing = viewModelScope.launch {
            val pages = load(book, layout, reading.page, size)
            (state as? ViewerState.Reading)?.let { state = it.copy(pages = pages) }
            val (next, previous) = withContext(io) {
                layout.next(reading.page) to layout.previous(reading.page)
            }
            load(book, layout, next, size)
            load(book, layout, previous, size)
        }
    }

    private suspend fun load(book: Book, layout: SpreadLayout, page: Int, size: IntSize): List<PageImage> {
        val count = withContext(io) { layout.countAt(page) }
        return (page until page + count).map { index ->
            images.get(index) ?: withContext(io) {
                PageImage(index, book.loadPage(index, size.width, size.height))
            }.also { images.put(index, it) }
        }
    }

    private val IntSize.isLandscape get() = width > height

    private companion object {
        const val CACHED_PAGES = 8
    }
}
