package tk.tkr.tkrcomics.library

import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import tk.tkr.tkrcomics.book.NaturalOrder
import java.io.IOException

data class Folder(val id: String, val name: String)

data class BookFile(val id: String, val uri: Uri, val title: String, val size: Long, val lastModified: Long)

data class FolderContents(val books: List<BookFile>, val folders: List<Folder>)

/** ルートとして選ばれたディレクトリの中を読む。メソッドはメインスレッドから呼ばない。 */
class LibraryRepository(private val resolver: ContentResolver) {
    /** ルートのディレクトリ。開けなければ [IOException] を投げる。 */
    @Throws(IOException::class)
    fun root(treeUri: Uri): Folder = folder(treeUri, DocumentsContract.getTreeDocumentId(treeUri))

    /** [folderId] の直下にある book とサブディレクトリ。book は [order] の順に並べる。開けなければ [IOException] を投げる。 */
    @Throws(IOException::class)
    fun list(treeUri: Uri, folderId: String, order: BookOrder): FolderContents {
        // なくなったディレクトリは空の一覧として返ることがあるため、先に確かめる
        folder(treeUri, folderId)
        val books = mutableListOf<BookFile>()
        val folders = mutableListOf<Folder>()
        query(DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, folderId)) { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getString(ID)
                val name = cursor.getString(NAME).orEmpty()
                when {
                    name.startsWith(".") -> Unit

                    cursor.getString(MIME_TYPE) == Document.MIME_TYPE_DIR -> folders += Folder(id, name)

                    name.endsWith(".zip", ignoreCase = true) -> books += BookFile(
                        id = id,
                        uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, id),
                        title = name.dropLast(".zip".length),
                        size = cursor.getLong(SIZE),
                        lastModified = cursor.getLong(LAST_MODIFIED),
                    )
                }
            }
        }
        return FolderContents(
            books = books.sortedWith(order.comparator),
            folders = folders.sortedWith(compareBy(NaturalOrder) { it.name }),
        )
    }

    private fun folder(treeUri: Uri, id: String): Folder =
        query(DocumentsContract.buildDocumentUriUsingTree(treeUri, id)) { cursor ->
            if (!cursor.moveToFirst() || cursor.getString(MIME_TYPE) != Document.MIME_TYPE_DIR) {
                throw IOException("Not a directory")
            }
            Folder(id, cursor.getString(NAME).orEmpty())
        }

    private fun <T> query(uri: Uri, read: (Cursor) -> T): T = try {
        resolver.query(uri, Columns, null, null, null)?.use(read) ?: throw IOException("Not available")
    } catch (e: SecurityException) {
        throw IOException("Permission lost", e)
    } catch (e: IllegalArgumentException) {
        throw IOException("Not found", e)
    }

    private companion object {
        val Columns = arrayOf(
            Document.COLUMN_DOCUMENT_ID,
            Document.COLUMN_DISPLAY_NAME,
            Document.COLUMN_MIME_TYPE,
            Document.COLUMN_SIZE,
            Document.COLUMN_LAST_MODIFIED,
        )
        const val ID = 0
        const val NAME = 1
        const val MIME_TYPE = 2
        const val SIZE = 3
        const val LAST_MODIFIED = 4
    }
}
