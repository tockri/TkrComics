package tk.tkr.tkrcomics.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import tk.tkr.tkrcomics.library.BookOrder

class SettingsScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var order by mutableStateOf(BookOrder.NAME)

    @Test
    fun bookOrderCanBeChanged() {
        compose.setContent {
            SettingsScreen(
                root = null,
                bookOrder = order,
                actions = SettingsActions(changeRoot = {}, changeBookOrder = { order = it }, back = {}),
            )
        }
        compose.onNodeWithText("ファイル名（昇順）").assertIsSelected()
        compose.onNodeWithText("更新日時（新しい順）").performClick()
        compose.onNodeWithText("更新日時（新しい順）").assertIsSelected()
        compose.onNodeWithText("ファイル名（昇順）").assertIsNotSelected()
    }
}
