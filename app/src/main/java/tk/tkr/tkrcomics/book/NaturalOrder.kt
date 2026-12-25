package tk.tkr.tkrcomics.book

/** 数字の並びを数値として比べる順序。フォルダの区切りは、ほかのどの文字よりも前に並べる。 */
object NaturalOrder : Comparator<String> {
    override fun compare(a: String, b: String): Int {
        var i = 0
        var j = 0
        var result = 0
        while (result == 0 && i < a.length && j < b.length) {
            if (a[i].isDigit() && b[j].isDigit()) {
                val endA = a.endOfDigits(i)
                val endB = b.endOfDigits(j)
                result = compareNumbers(a.substring(i, endA), b.substring(j, endB))
                i = endA
                j = endB
            } else {
                result = a[i].sortKey().compareTo(b[j].sortKey())
                i++
                j++
            }
        }
        if (result == 0) result = (a.length - i).compareTo(b.length - j)
        return if (result == 0) a.compareTo(b) else result
    }

    private fun String.endOfDigits(start: Int): Int {
        var end = start
        while (end < length && this[end].isDigit()) end++
        return end
    }

    /** 桁数に上限がないよう、数値に変換せずに比べる。 */
    private fun compareNumbers(a: String, b: String): Int {
        val digitsA = a.significantDigits()
        val digitsB = b.significantDigits()
        return compareValuesBy(digitsA, digitsB, { it.length }, { it })
    }

    private fun String.significantDigits() = map { it.digitToInt() }.dropWhile { it == 0 }.joinToString("")

    private fun Char.sortKey() = if (this == '/') Char.MIN_VALUE else lowercaseChar()
}
