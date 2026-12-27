package com.sekaiorbit.browser.bookmarks

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase

class BookmarkManager(context: Context) {
    private val dbHelper = BookmarkDatabase(context)

    fun listBookmarks(folderId: Long? = null, includeAll: Boolean = false): List<Bookmark> {
        val result = mutableListOf<Bookmark>()
        val selection = when {
            includeAll -> null
            folderId == null -> "${BookmarkDatabase.COL_FOLDER_ID} IS NULL"
            else -> "${BookmarkDatabase.COL_FOLDER_ID} = ?"
        }
        val args = if (!includeAll && folderId != null) arrayOf(folderId.toString()) else null
        dbHelper.readableDatabase.query(
            BookmarkDatabase.BOOKMARKS_TABLE,
            null,
            selection,
            args,
            null,
            null,
            "${BookmarkDatabase.COL_ADDED_AT} DESC"
        ).use { c ->
            val idIdx = c.getColumnIndexOrThrow(BookmarkDatabase.COL_ID)
            val urlIdx = c.getColumnIndexOrThrow(BookmarkDatabase.COL_URL)
            val titleIdx = c.getColumnIndexOrThrow(BookmarkDatabase.COL_TITLE)
            val favIdx = c.getColumnIndexOrThrow(BookmarkDatabase.COL_FAVICON)
            val lastIdx = c.getColumnIndexOrThrow(BookmarkDatabase.COL_LAST_VISIT)
            val addedIdx = c.getColumnIndexOrThrow(BookmarkDatabase.COL_ADDED_AT)
            val folderIdx = c.getColumnIndexOrThrow(BookmarkDatabase.COL_FOLDER_ID)
            while (c.moveToNext()) {
                result += Bookmark(
                    id = c.getLong(idIdx),
                    url = c.getString(urlIdx),
                    title = c.getString(titleIdx),
                    faviconUrl = c.getString(favIdx),
                    lastVisit = c.getLong(lastIdx),
                    addedAt = c.getLong(addedIdx),
                    folderId = if (c.isNull(folderIdx)) null else c.getLong(folderIdx)
                )
            }
        }
        return result
    }

    fun listFolders(): List<BookmarkFolder> {
        val result = mutableListOf<BookmarkFolder>()
        dbHelper.readableDatabase.query(
            BookmarkDatabase.FOLDERS_TABLE,
            null,
            null,
            null,
            null,
            null,
            "${BookmarkDatabase.COL_POSITION} ASC, ${BookmarkDatabase.COL_NAME} ASC"
        ).use { c ->
            val idIdx = c.getColumnIndexOrThrow(BookmarkDatabase.COL_ID)
            val nameIdx = c.getColumnIndexOrThrow(BookmarkDatabase.COL_NAME)
            val parentIdx = c.getColumnIndexOrThrow(BookmarkDatabase.COL_PARENT_ID)
            val posIdx = c.getColumnIndexOrThrow(BookmarkDatabase.COL_POSITION)
            while (c.moveToNext()) {
                result += BookmarkFolder(
                    id = c.getLong(idIdx),
                    name = c.getString(nameIdx),
                    parentId = if (c.isNull(parentIdx)) null else c.getLong(parentIdx),
                    position = c.getInt(posIdx)
                )
            }
        }
        return result
    }

    fun isBookmarked(url: String): Boolean {
        if (url.isBlank()) return false
        dbHelper.readableDatabase.query(
            BookmarkDatabase.BOOKMARKS_TABLE,
            arrayOf(BookmarkDatabase.COL_ID),
            "${BookmarkDatabase.COL_URL} = ?",
            arrayOf(url),
            null,
            null,
            null,
            "1"
        ).use { return it.moveToFirst() }
    }

    fun addOrUpdateBookmark(url: String, title: String, folderId: Long? = null) {
        if (url.isBlank()) return
        val now = System.currentTimeMillis()
        val cv = ContentValues().apply {
            put(BookmarkDatabase.COL_URL, url)
            put(BookmarkDatabase.COL_TITLE, title.ifBlank { url })
            put(BookmarkDatabase.COL_ADDED_AT, now)
            if (folderId != null) put(BookmarkDatabase.COL_FOLDER_ID, folderId) else putNull(BookmarkDatabase.COL_FOLDER_ID)
        }
        dbHelper.writableDatabase.insertWithOnConflict(
            BookmarkDatabase.BOOKMARKS_TABLE,
            null,
            cv,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun removeBookmark(url: String) {
        dbHelper.writableDatabase.delete(
            BookmarkDatabase.BOOKMARKS_TABLE,
            "${BookmarkDatabase.COL_URL} = ?",
            arrayOf(url)
        )
    }

    fun toggleBookmark(url: String, title: String): Boolean {
        return if (isBookmarked(url)) {
            removeBookmark(url)
            false
        } else {
            addOrUpdateBookmark(url, title)
            true
        }
    }

    fun createFolder(name: String, parentId: Long? = null): Long {
        val clean = name.trim().ifBlank { return -1L }
        val cv = ContentValues().apply {
            put(BookmarkDatabase.COL_NAME, clean)
            if (parentId != null) put(BookmarkDatabase.COL_PARENT_ID, parentId) else putNull(BookmarkDatabase.COL_PARENT_ID)
        }
        return dbHelper.writableDatabase.insert(BookmarkDatabase.FOLDERS_TABLE, null, cv)
    }

    fun deleteFolder(folderId: Long) {
        val db = dbHelper.writableDatabase
        val cv = ContentValues().apply { putNull(BookmarkDatabase.COL_FOLDER_ID) }
        db.update(BookmarkDatabase.BOOKMARKS_TABLE, cv, "${BookmarkDatabase.COL_FOLDER_ID} = ?", arrayOf(folderId.toString()))
        db.delete(BookmarkDatabase.FOLDERS_TABLE, "${BookmarkDatabase.COL_ID} = ?", arrayOf(folderId.toString()))
    }

    fun importHtml(html: String): Int {
        val parsed = BookmarksImportExport.parseHtml(html)
        parsed.forEach { (url, title) -> addOrUpdateBookmark(url, title) }
        return parsed.size
    }
}
