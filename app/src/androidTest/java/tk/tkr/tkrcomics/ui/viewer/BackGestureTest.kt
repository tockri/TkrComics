package tk.tkr.tkrcomics.ui.viewer

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** 端末のジェスチャーによる「戻る」。ジェスチャー操作に設定した端末でだけ確かめる。 */
class BackGestureTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val events = mutableListOf<String>()

    @Before
    fun requireGestureNavigation() {
        val mode = Settings.Secure.getInt(compose.activity.contentResolver, "navigation_mode", 0)
        assumeTrue(mode == GESTURE_NAVIGATION)
    }

    @Test
    fun edgeSwipeWithMenuReturnsToShelf() {
        compose.setContent {
            ViewerScreen(
                state = ViewerState.Reading("第1巻", pageCount = 9, page = 3, twoPages = false, pages = emptyList()),
                actions = ViewerActions(
                    next = { events += "next" },
                    previous = { events += "previous" },
                    shift = {},
                    jumpTo = {},
                    resize = {},
                    close = { events += "close" },
                ),
            )
        }
        compose.onNodeWithTag(ViewerTags.VIEWER).performClick()
        compose.waitUntil(TIMEOUT) { compose.onNodeWithText("4 / 9").isDisplayed() }
        Thread.sleep(SETTLE)
        swipeFromLeftEdge()
        compose.waitUntil(TIMEOUT) { events.isNotEmpty() }
        assertEquals(listOf("close"), events)
    }

    private fun swipeFromLeftEdge() {
        val metrics = compose.activity.resources.displayMetrics
        val y = metrics.heightPixels / 2
        InstrumentationRegistry.getInstrumentation().uiAutomation
            .executeShellCommand("input swipe 2 $y ${metrics.widthPixels / 3} $y 200")
            .close()
    }

    private companion object {
        const val GESTURE_NAVIGATION = 2
        const val TIMEOUT = 5_000L

        /** システムのバーの設定が反映されるまでの待ち時間。 */
        const val SETTLE = 1_000L
    }
}
