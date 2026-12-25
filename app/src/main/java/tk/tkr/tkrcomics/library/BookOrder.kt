package tk.tkr.tkrcomics.library

import tk.tkr.tkrcomics.book.NaturalOrder

/** 本棚での book の並び順。 */
enum class BookOrder(val comparator: Comparator<BookFile>) {
    /** ファイル名の昇順。 */
    NAME(compareBy(NaturalOrder) { it.title }),

    /** 更新日時の降順。同じ日時ならファイル名の昇順。 */
    MODIFIED(compareByDescending<BookFile> { it.lastModified }.thenBy(NaturalOrder) { it.title }),
}
