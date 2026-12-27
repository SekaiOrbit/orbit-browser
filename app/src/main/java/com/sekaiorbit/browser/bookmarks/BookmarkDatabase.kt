package com.sekaiorbit.browser.bookmarks

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

internal class BookmarkDatabase(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE $FOLDERS_TABLE (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_NAME TEXT NOT NULL,
                $COL_PARENT_ID INTEGER,
                $COL_POSITION INTEGER NOT NULL DEFAULT 0
            )"""
        )
        db.execSQL(
            """CREATE TABLE $BOOKMARKS_TABLE (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_URL TEXT NOT NULL UNIQUE,
                $COL_TITLE TEXT NOT NULL DEFAULT '',
                $COL_FAVICON TEXT NOT NULL DEFAULT '',
                $COL_LAST_VISIT INTEGER NOT NULL DEFAULT 0,
                $COL_ADDED_AT INTEGER NOT NULL DEFAULT 0,
                $COL_FOLDER_ID INTEGER
            )"""
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    companion object {
        private const val DB_NAME = "orbit_bookmarks.db"
        private const val DB_VERSION = 1
        const val BOOKMARKS_TABLE = "bookmarks"
        const val FOLDERS_TABLE = "bookmark_folders"
        const val COL_ID = "id"
        const val COL_URL = "url"
        const val COL_TITLE = "title"
        const val COL_FAVICON = "favicon_url"
        const val COL_LAST_VISIT = "last_visit"
        const val COL_ADDED_AT = "added_at"
        const val COL_FOLDER_ID = "folder_id"
        const val COL_NAME = "name"
        const val COL_PARENT_ID = "parent_id"
        const val COL_POSITION = "position"
    }
}
