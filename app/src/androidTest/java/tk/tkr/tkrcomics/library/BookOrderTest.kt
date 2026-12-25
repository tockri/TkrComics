package tk.tkr.tkrcomics.library

import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Test

class BookOrderTest {
    private val books = listOf(
        book("第10巻", lastModified = 200),
        book("第2巻", lastModified = 100),
        book("第3巻", lastModified = 200),
        book("第1巻", lastModified = 300),
    )

    private fun book(title: String, lastModified: Long) =
        BookFile(title, Uri.EMPTY, title, size = 1, lastModified = lastModified)

    private fun sorted(order: BookOrder) = books.sortedWith(order.comparator).map { it.title }

    @Test
    fun nameIsAscending() {
        assertEquals(listOf("第1巻", "第2巻", "第3巻", "第10巻"), sorted(BookOrder.NAME))
    }

    @Test
    fun modifiedIsNewestFirstThenByName() {
        assertEquals(listOf("第1巻", "第3巻", "第10巻", "第2巻"), sorted(BookOrder.MODIFIED))
    }
}
