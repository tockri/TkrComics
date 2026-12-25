package tk.tkr.tkrcomics

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import tk.tkr.tkrcomics.library.BookOrder
import tk.tkr.tkrcomics.settings.SettingsStore
import tk.tkr.tkrcomics.ui.settings.SettingsActions
import tk.tkr.tkrcomics.ui.settings.SettingsScreen
import tk.tkr.tkrcomics.ui.shelf.ShelfActions
import tk.tkr.tkrcomics.ui.shelf.ShelfScreen
import tk.tkr.tkrcomics.ui.shelf.ShelfViewModel
import tk.tkr.tkrcomics.ui.theme.TkrComicsTheme
import tk.tkr.tkrcomics.ui.viewer.ViewerActions
import tk.tkr.tkrcomics.ui.viewer.ViewerScreen
import tk.tkr.tkrcomics.ui.viewer.ViewerViewModel

class MainActivity : ComponentActivity() {
    private val shelf: ShelfViewModel by viewModels()
    private val viewer: ViewerViewModel by viewModels()
    private val settings by lazy { SettingsStore(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val viewerActions = ViewerActions(
            next = viewer::next,
            previous = viewer::previous,
            shift = viewer::shift,
            jumpTo = viewer::jumpTo,
            resize = viewer::resize,
            close = viewer::close,
        )
        val shelfActions = ShelfActions(
            openBook = viewer::open,
            openFolder = shelf::openFolder,
            goUp = shelf::goUp,
            loadThumbnail = shelf::loadThumbnail,
        )
        setContent {
            TkrComicsTheme { App(shelfActions, viewerActions) }
        }
    }

    override fun onStart() {
        super.onStart()
        // アプリを離れている間に、SDカードやファイルが変わることがある
        shelf.refresh()
    }

    @Composable
    private fun App(shelfActions: ShelfActions, viewerActions: ViewerActions) {
        var settingsVisible by rememberSaveable { mutableStateOf(false) }
        val screens = rememberSaveableStateHolder()
        val viewerState = viewer.state
        when {
            viewerState != null -> ViewerScreen(viewerState, viewerActions)

            settingsVisible -> Settings(onBack = { settingsVisible = false })

            // ビューアから戻ったときに、スクロールの位置を保つ
            else -> screens.SaveableStateProvider("shelf") {
                ShelfScreen(
                    state = shelf.state,
                    actions = shelfActions,
                    onOpenSettings = { settingsVisible = true },
                )
            }
        }
    }

    @Composable
    private fun Settings(onBack: () -> Unit) {
        var root by remember { mutableStateOf(settings.root) }
        var bookOrder by remember { mutableStateOf(settings.bookOrder) }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { selected ->
            if (selected != null) {
                changeRoot(selected)
                root = selected
            }
        }
        SettingsScreen(
            root = root,
            bookOrder = bookOrder,
            actions = SettingsActions(
                changeRoot = { picker.launch(root) },
                changeBookOrder = {
                    changeBookOrder(it)
                    bookOrder = it
                },
                back = onBack,
            ),
        )
    }

    private fun changeBookOrder(selected: BookOrder) {
        settings.bookOrder = selected
        shelf.refresh()
    }

    private fun changeRoot(selected: Uri) {
        // 端末を再起動しても読めるように、許可を保存する
        contentResolver.takePersistableUriPermission(selected, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        settings.root = selected
        shelf.refresh()
    }
}
