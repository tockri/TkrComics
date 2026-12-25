package tk.tkr.tkrcomics.book

import org.junit.Assert.assertEquals
import org.junit.Test

class NaturalOrderTest {
    private fun assertOrder(vararg expected: String) {
        assertEquals(expected.toList(), expected.reversed().sortedWith(NaturalOrder))
    }

    @Test
    fun numbersAreComparedByValue() = assertOrder("1.jpg", "2.jpg", "10.jpg", "100.jpg")

    @Test
    fun leadingZerosAreIgnored() = assertOrder("p001.jpg", "p02.jpg", "p3.jpg", "p010.jpg")

    @Test
    fun fullWidthDigitsAreNumbers() = assertOrder("第１巻", "第2巻", "第１０巻")

    @Test
    fun hugeNumbersDoNotOverflow() = assertOrder("99999999999999999999", "100000000000000000000")

    @Test
    fun folderComesBeforeLongerFolderName() = assertOrder("a/9.jpg", "a b/1.jpg")

    @Test
    fun caseIsIgnored() = assertOrder("a1", "B2", "c3")

    @Test
    fun prefixComesFirst() = assertOrder("vol", "vol 1")
}
