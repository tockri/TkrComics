package tk.tkr.tkrcomics.ui.viewer

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ViewerScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val events = mutableListOf<String>()

    private fun image(index: Int) = PageImage(index, Bitmap.createBitmap(70, 100, Bitmap.Config.ARGB_8888))

    private fun reading(vararg pages: PageImage, twoPages: Boolean = true) =
        ViewerState.Reading("第1巻", pageCount = 9, page = 3, twoPages = twoPages, pages = pages.toList())

    private fun show(state: ViewerState) = compose.setContent {
        ViewerScreen(
            state = state,
            actions = ViewerActions(
                next = { events += "next" },
                previous = { events += "previous" },
                shift = { events += "shift $it" },
                jumpTo = { events += "jump $it" },
                resize = {},
                close = { events += "close" },
            ),
        )
    }

    private fun tapAt(ratio: Float) = compose.onNodeWithTag(ViewerTags.VIEWER).performTouchInput {
        down(Offset(width * ratio, height / 2f))
        up()
    }

    @Test
    fun edgesTurnPagesAndCenterOpensMenu() {
        show(reading(image(3), image(4)))
        tapAt(0.81f)
        tapAt(0.19f)
        assertEquals(listOf("previous", "next"), events)
        tapAt(0.79f)
        compose.onNodeWithText("4 / 9").assertIsDisplayed()
        tapAt(0.21f)
        compose.onNodeWithText("4 / 9").assertDoesNotExist()
        assertEquals(2, events.size)
    }

    @Test
    fun firstPageIsOnTheRight() {
        show(reading(image(3), image(4)))
        val first = compose.onNodeWithContentDescription("4 ページ目").getUnclippedBoundsInRoot()
        val second = compose.onNodeWithContentDescription("5 ページ目").getUnclippedBoundsInRoot()
        assertTrue(second.right <= first.left)
    }

    @Test
    fun menuOffersShiftAndReturn() {
        show(reading(image(3), image(4)))
        tapAt(0.5f)
        compose.onNodeWithText("1ページだけ進む").performClick()
        compose.onNodeWithText("1ページだけ戻る").performClick()
        compose.onNodeWithContentDescription("本棚に戻る").performClick()
        assertEquals(listOf("shift 1", "shift -1", "close"), events)
    }

    @Test
    fun shiftIsHiddenForSinglePages() {
        show(reading(image(3), twoPages = false))
        tapAt(0.5f)
        compose.onNodeWithText("4 / 9").assertIsDisplayed()
        compose.onNodeWithText("1ページだけ進む").assertDoesNotExist()
    }

    @Test
    fun brokenPageShowsMessage() {
        show(reading(PageImage(3, null)))
        compose.onNodeWithText("4ページ目は表示できません").assertIsDisplayed()
    }

    @Test
    fun unavailableBookReturnsToShelf() {
        show(ViewerState.Failed("第1巻"))
        compose.onNodeWithText("本棚に戻る").performClick()
        assertEquals(listOf("close"), events)
    }
}
