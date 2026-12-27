package com.sekaiorbit.browser.history

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class HistoryManager(context: Context) {
    private val dbHelper = HistoryDatabase(context)

    fun recordVisit(url: String, title: String) {
        if (url.isBlank() || url == "about:blank") return
        val cv = ContentValues().apply {
            put(HistoryDatabase.COL_URL, url)
            put(HistoryDatabase.COL_TITLE, title.ifBlank { url })
            put(HistoryDatabase.COL_VISITED_AT, System.currentTimeMillis())
        }
        dbHelper.writableDatabase.insert(HistoryDatabase.TABLE, null, cv)
    }

    fun listHistory(query: String = "", limit: Int = 200): List<HistoryItem> {
        val result = mutableListOf<HistoryItem>()
        val clean = query.trim()
        val selection = if (clean.isEmpty()) null else "${HistoryDatabase.COL_URL} LIKE ? OR ${HistoryDatabase.COL_TITLE} LIKE ?"
        val args = if (clean.isEmpty()) null else arrayOf("%$clean%", "%$clean%")
        dbHelper.readableDatabase.query(
            HistoryDatabase.TABLE,
            null,
            selection,
            args,
            null,
            null,
            "${HistoryDatabase.COL_VISITED_AT} DESC",
            limit.toString()
        ).use { c ->
            val idIdx = c.getColumnIndexOrThrow(HistoryDatabase.COL_ID)
            val urlIdx = c.getColumnIndexOrThrow(HistoryDatabase.COL_URL)
            val titleIdx = c.getColumnIndexOrThrow(HistoryDatabase.COL_TITLE)
            val atIdx = c.getColumnIndexOrThrow(HistoryDatabase.COL_VISITED_AT)
            while (c.moveToNext()) {
                result += HistoryItem(
                    id = c.getLong(idIdx),
                    url = c.getString(urlIdx),
                    title = c.getString(titleIdx),
                    visitedAt = c.getLong(atIdx)
                )
            }
        }
        return result
    }

    fun deleteEntry(id: Long) {
        dbHelper.writableDatabase.delete(HistoryDatabase.TABLE, "${HistoryDatabase.COL_ID} = ?", arrayOf(id.toString()))
    }

    fun clearAll() {
        dbHelper.writableDatabase.delete(HistoryDatabase.TABLE, null, null)
    }
}

private class HistoryDatabase(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "orbit_history.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE $TABLE (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_URL TEXT NOT NULL,
                $COL_TITLE TEXT NOT NULL DEFAULT '',
                $COL_VISITED_AT INTEGER NOT NULL
            )"""
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    companion object {
        const val TABLE = "history"
        const val COL_ID = "id"
        const val COL_URL = "url"
        const val COL_TITLE = "title"
        const val COL_VISITED_AT = "visited_at"
    }
}
