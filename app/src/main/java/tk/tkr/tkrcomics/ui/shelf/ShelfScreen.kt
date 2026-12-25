package tk.tkr.tkrcomics.ui.shelf

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import tk.tkr.tkrcomics.R
import tk.tkr.tkrcomics.library.BookFile
import tk.tkr.tkrcomics.library.Folder

object ShelfTags {
    const val SIDEBAR = "sidebar"
}

/** 本棚の操作。 */
data class ShelfActions(
    val openBook: (BookFile) -> Unit,
    val openFolder: (Folder) -> Unit,
    val goUp: () -> Unit,
    val loadThumbnail: suspend (BookFile) -> Bitmap?,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShelfScreen(state: ShelfState, actions: ShelfActions, onOpenSettings: () -> Unit, modifier: Modifier = Modifier) {
    val loaded = state as? ShelfState.Loaded
    val canGoUp = loaded?.canGoUp == true
    BackHandler(enabled = canGoUp, onBack = actions.goUp)
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = loaded?.current?.name ?: stringResource(R.string.app_name),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    if (canGoUp) {
                        IconButton(onClick = actions.goUp) {
                            Icon(painterResource(R.drawable.ic_arrow_upward), stringResource(R.string.shelf_up))
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(painterResource(R.drawable.ic_settings), stringResource(R.string.settings))
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(Modifier.padding(innerPadding).fillMaxSize()) {
            when (state) {
                ShelfState.Loading -> Unit
                ShelfState.NoRoot -> Guidance(stringResource(R.string.shelf_no_root), onOpenSettings)
                ShelfState.Unavailable -> Guidance(stringResource(R.string.shelf_unavailable), onOpenSettings)
                is ShelfState.Loaded -> Shelf(state, actions)
            }
        }
    }
}

@Composable
private fun Guidance(message: String, onOpenSettings: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(message, textAlign = TextAlign.Center)
        Button(onClick = onOpenSettings) { Text(stringResource(R.string.settings_open)) }
    }
}

@Composable
private fun Shelf(state: ShelfState.Loaded, actions: ShelfActions, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxSize()) {
        if (state.folders.isNotEmpty()) {
            Sidebar(state.folders, actions.openFolder)
            VerticalDivider()
        }
        // ディレクトリを移動するか並び順を変えたら、先頭から表示する
        key(state.current.id, state.order) {
            Books(state.books, actions.openBook, actions.loadThumbnail, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Sidebar(folders: List<Folder>, onOpenFolder: (Folder) -> Unit, modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.width(156.dp).fillMaxHeight().testTag(ShelfTags.SIDEBAR),
        contentPadding = PaddingValues(8.dp),
    ) {
        items(folders, key = { it.id }) { folder ->
            NavigationDrawerItem(
                label = {
                    Text(
                        text = folder.name,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                icon = { Icon(painterResource(R.drawable.ic_folder), contentDescription = null) },
                selected = false,
                onClick = { onOpenFolder(folder) },
            )
        }
    }
}

@Composable
private fun Books(
    books: List<BookFile>,
    onOpenBook: (BookFile) -> Unit,
    loadThumbnail: suspend (BookFile) -> Bitmap?,
    modifier: Modifier = Modifier,
) {
    if (books.isEmpty()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.shelf_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 112.dp),
        modifier = modifier.fillMaxSize(),
        state = rememberLazyGridState(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        items(books, key = { it.id }) { book ->
            BookTile(book, onClick = { onOpenBook(book) }, loadThumbnail = loadThumbnail)
        }
    }
}

private sealed interface Thumbnail {
    data object Loading : Thumbnail

    data class Done(val bitmap: Bitmap?) : Thumbnail
}

@Composable
private fun BookTile(
    book: BookFile,
    onClick: () -> Unit,
    loadThumbnail: suspend (BookFile) -> Bitmap?,
    modifier: Modifier = Modifier,
) {
    val thumbnail by produceState<Thumbnail>(Thumbnail.Loading, book, loadThumbnail) {
        value = Thumbnail.Done(loadThumbnail(book))
    }
    Column(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(ASPECT)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            (thumbnail as? Thumbnail.Done)?.let { done ->
                if (done.bitmap == null) {
                    Icon(painterResource(R.drawable.ic_book_unavailable), contentDescription = null)
                } else {
                    val isWide = done.bitmap.width > done.bitmap.height
                    Image(
                        bitmap = done.bitmap.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        // 横長の画像は、左右を切って高さいっぱいに表示する
                        contentScale = if (isWide) ContentScale.Crop else ContentScale.Fit,
                    )
                }
            }
        }
        Text(
            text = book.title,
            style = MaterialTheme.typography.bodySmall,
            minLines = 2,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private const val ASPECT = 0.7f
