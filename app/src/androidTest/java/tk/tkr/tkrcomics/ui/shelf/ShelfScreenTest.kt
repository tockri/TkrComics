package tk.tkr.tkrcomics.ui.shelf

import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import tk.tkr.tkrcomics.library.BookFile
import tk.tkr.tkrcomics.library.Folder

class ShelfScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val events = mutableListOf<String>()
    private val root = Folder("root", "漫画")
    private val sub = Folder("sub", "連載中")
    private val book = BookFile("book", Uri.EMPTY, "第1巻", size = 1, lastModified = 1)

    private fun show(state: ShelfState) = compose.setContent {
        ShelfScreen(
            state = state,
            actions = ShelfActions(
                openBook = { events += "book ${it.id}" },
                openFolder = { events += "folder ${it.id}" },
                goUp = { events += "up" },
                loadThumbnail = { null },
            ),
            onOpenSettings = { events += "settings" },
        )
    }

    @Test
    fun booksAndFoldersCanBeOpened() {
        show(ShelfState.Loaded(listOf(root), listOf(book), listOf(sub)))
        compose.onNodeWithText("第1巻").performClick()
        compose.onNodeWithText("連載中").performClick()
        assertEquals(listOf("book book", "folder sub"), events)
        compose.onNodeWithContentDescription("上へ").assertDoesNotExist()
    }

    @Test
    fun sidebarIsHiddenWithoutFolders() {
        show(ShelfState.Loaded(listOf(root, sub), listOf(book), emptyList()))
        compose.onNodeWithTag(ShelfTags.SIDEBAR).assertDoesNotExist()
        compose.onNodeWithContentDescription("上へ").performClick()
        assertEquals(listOf("up"), events)
    }

    @Test
    fun emptyShelfKeepsSidebar() {
        show(ShelfState.Loaded(listOf(root), emptyList(), listOf(sub)))
        compose.onNodeWithTag(ShelfTags.SIDEBAR).assertIsDisplayed()
        compose.onNodeWithText("このフォルダにはbookがありません").assertIsDisplayed()
    }

    @Test
    fun missingRootLeadsToSettings() {
        show(ShelfState.NoRoot)
        compose.onNodeWithText("設定を開く").performClick()
        assertEquals(listOf("settings"), events)
    }

    @Test
    fun unavailableRootLeadsToSettings() {
        show(ShelfState.Unavailable)
        compose.onNodeWithText("設定を開く").performClick()
        assertEquals(listOf("settings"), events)
    }
}
