package tk.tkr.tkrcomics.ui.shelf

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import tk.tkr.tkrcomics.book.ThumbnailStore
import tk.tkr.tkrcomics.library.BookFile
import tk.tkr.tkrcomics.library.BookOrder
import tk.tkr.tkrcomics.library.Folder
import tk.tkr.tkrcomics.library.LibraryRepository
import tk.tkr.tkrcomics.settings.SettingsStore
import java.io.IOException

sealed interface ShelfState {
    data object Loading : ShelfState

    /** ルートが未設定。 */
    data object NoRoot : ShelfState

    /** SDカードがない、または許可が失われた。 */
    data object Unavailable : ShelfState

    /** [path] はルートから今のディレクトリまで。 */
    data class Loaded(
        val path: List<Folder>,
        val books: List<BookFile>,
        val folders: List<Folder>,
        val order: BookOrder = BookOrder.NAME,
    ) : ShelfState {
        val current: Folder get() = path.last()
        val canGoUp: Boolean get() = path.size > 1
    }
}

class ShelfViewModel @JvmOverloads constructor(
    application: Application,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : AndroidViewModel(application) {
    private val settings = SettingsStore(application)
    private val library = LibraryRepository(application.contentResolver)
    private val thumbnails = ThumbnailStore(application)
    private var loading: Job? = null

    var state: ShelfState by mutableStateOf(ShelfState.Loading)
        private set

    /** 最後に見ていたディレクトリを読み直す。開けなければルートを開く。 */
    fun refresh() = open(settings.folders)

    fun openFolder(folder: Folder) {
        val path = (state as? ShelfState.Loaded)?.path ?: return
        open(path.drop(1) + folder)
    }

    fun goUp() {
        val path = (state as? ShelfState.Loaded)?.path ?: return
        open(path.drop(1).dropLast(1))
    }

    suspend fun loadThumbnail(book: BookFile): Bitmap? = thumbnails.load(book)

    private fun open(folders: List<Folder>) {
        loading?.cancel()
        loading = viewModelScope.launch {
            val root = settings.root
            state = if (root == null) {
                ShelfState.NoRoot
            } else {
                withContext(io) {
                    load(root, folders) ?: load(root, emptyList()) ?: ShelfState.Unavailable
                }
            }
            (state as? ShelfState.Loaded)?.let { settings.folders = it.path.drop(1) }
        }
    }

    private fun load(root: Uri, folders: List<Folder>): ShelfState.Loaded? = try {
        val path = listOf(library.root(root)) + folders
        val order = settings.bookOrder
        val contents = library.list(root, path.last().id, order)
        ShelfState.Loaded(path, contents.books, contents.folders, order)
    } catch (_: IOException) {
        null
    }
}
