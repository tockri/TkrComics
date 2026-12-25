package tk.tkr.tkrcomics.ui.viewer

import org.junit.Assert.assertEquals
import org.junit.Test

class SpreadLayoutTest {
    private fun layout(pageCount: Int, twoPages: Boolean = true, wide: Set<Int> = emptySet()) =
        SpreadLayout(pageCount, twoPages) { it in wide }

    /** 端に着くまで動かしたときの、先頭ページの並び。 */
    private fun walk(start: Int, move: (Int) -> Int): List<Int> =
        generateSequence(start) { page -> move(page).takeIf { it != page } }.toList()

    @Test
    fun singlePageMovesOneByOne() {
        val layout = layout(4, twoPages = false)
        assertEquals(listOf(0, 1, 2, 3), walk(0, layout::next))
        assertEquals(listOf(3, 2, 1, 0), walk(3, layout::previous))
    }

    @Test
    fun coverIsAlone() {
        val layout = layout(5)
        assertEquals(1, layout.countAt(0))
        assertEquals(listOf(0, 1, 3), walk(0, layout::next))
        assertEquals(listOf(3, 1, 0), walk(3, layout::previous))
    }

    @Test
    fun lastPageCanBeAlone() {
        val layout = layout(4)
        assertEquals(listOf(0, 1, 3), walk(0, layout::next))
        assertEquals(1, layout.countAt(3))
    }

    @Test
    fun widePageIsAlone() {
        val layout = layout(8, wide = setOf(4))
        assertEquals(listOf(0, 1, 3, 4, 5, 7), walk(0, layout::next))
        assertEquals(listOf(1, 2, 1, 1, 2, 1), walk(0, layout::next).map(layout::countAt))
    }

    @Test
    fun shiftFixesFollowingSpreads() {
        val layout = layout(8)
        assertEquals(2, layout.shift(1, 1))
        assertEquals(listOf(2, 4, 6), walk(2, layout::next))
        assertEquals(listOf(6, 4, 2, 1, 0), walk(6, layout::previous))
    }

    @Test
    fun shiftStaysInsideTheBook() {
        val layout = layout(3)
        assertEquals(0, layout.shift(0, -1))
        assertEquals(2, layout.shift(2, 1))
    }

    @Test
    fun onePageBookDoesNotMove() {
        val layout = layout(1)
        assertEquals(0, layout.next(0))
        assertEquals(0, layout.previous(0))
    }
}
