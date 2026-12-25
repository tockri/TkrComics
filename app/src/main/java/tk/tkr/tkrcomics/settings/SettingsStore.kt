package tk.tkr.tkrcomics.settings

import android.content.Context
import android.net.Uri
import androidx.core.content.edit
import androidx.core.net.toUri
import org.json.JSONArray
import org.json.JSONException
import tk.tkr.tkrcomics.library.BookOrder
import tk.tkr.tkrcomics.library.Folder

/** 設定値と、最後に見ていた場所を保存する。 */
class SettingsStore(context: Context) {
    private val settings = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val progress = context.getSharedPreferences("progress", Context.MODE_PRIVATE)

    /** ルートのディレクトリ。変えると、最後に見ていたディレクトリは忘れる。 */
    var root: Uri?
        get() = settings.getString(ROOT, null)?.toUri()
        set(value) = settings.edit {
            putString(ROOT, value?.toString())
            remove(FOLDERS)
        }

    /** 最後に見ていたディレクトリまでの道筋。ルート自身は含まない。 */
    var folders: List<Folder>
        get() = try {
            val saved = JSONArray(settings.getString(FOLDERS, null) ?: "[]")
            List(saved.length()) { i -> saved.getJSONArray(i).let { Folder(it.getString(0), it.getString(1)) } }
        } catch (_: JSONException) {
            emptyList()
        }
        set(value) = settings.edit {
            putString(FOLDERS, JSONArray(value.map { JSONArray(listOf(it.id, it.name)) }).toString())
        }

    /** 本棚の並び順。全ディレクトリで共通。 */
    var bookOrder: BookOrder
        get() = settings.getString(BOOK_ORDER, null).let { saved ->
            BookOrder.entries.find { it.name == saved } ?: BookOrder.NAME
        }
        set(value) = settings.edit { putString(BOOK_ORDER, value.name) }

    fun lastPage(bookId: String): Int = progress.getInt(bookId, 0)

    fun saveLastPage(bookId: String, page: Int) = progress.edit { putInt(bookId, page) }

    private companion object {
        const val ROOT = "root"
        const val FOLDERS = "folders"
        const val BOOK_ORDER = "book_order"
    }
}
