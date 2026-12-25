package tk.tkr.tkrcomics.ui.viewer

/**
 * 表示中の先頭ページから、一緒に表示する枚数と前後の位置を決める。
 *
 * [isWide] はファイルを読むことがあるため、メソッドはメインスレッドから呼ばない。
 */
class SpreadLayout(pageCount: Int, private val twoPages: Boolean, private val isWide: (Int) -> Boolean) {
    private val lastPage = pageCount - 1

    /** [page] を先頭にしたとき、一緒に表示する枚数（1か2）。 */
    fun countAt(page: Int): Int {
        val pair = twoPages && page > 0 && page < lastPage && !isWide(page) && !isWide(page + 1)
        return if (pair) 2 else 1
    }

    fun next(page: Int): Int {
        val next = page + countAt(page)
        return if (next > lastPage) page else next
    }

    fun previous(page: Int): Int {
        val pairStart = page - 2
        return if (pairStart > 0 && countAt(pairStart) == 2) pairStart else shift(page, -1)
    }

    /** 見開きのずれを直すために、[pages] ページだけ動かす。 */
    fun shift(page: Int, pages: Int): Int = (page + pages).coerceIn(0, lastPage)
}
