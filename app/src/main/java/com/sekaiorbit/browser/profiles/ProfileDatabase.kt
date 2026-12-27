package com.sekaiorbit.browser.profiles

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class ProfileDatabase(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE $TABLE (
                $COL_ID TEXT PRIMARY KEY,
                $COL_NAME TEXT NOT NULL,
                $COL_COLOR INTEGER NOT NULL,
                $COL_IS_DEFAULT INTEGER NOT NULL DEFAULT 0
            )"""
        )
        val defaultValues = ContentValues().apply {
            put(COL_ID, WebProfiles.DEFAULT_ID)
            put(COL_NAME, "Default")
            put(COL_COLOR, 0xFF4A86E8.toInt())
            put(COL_IS_DEFAULT, 1)
        }
        db.insert(TABLE, null, defaultValues)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun listProfiles(): List<BrowserProfile> {
        val result = mutableListOf<BrowserProfile>()
        readableDatabase.query(TABLE, null, null, null, null, null, "$COL_IS_DEFAULT DESC, $COL_NAME ASC").use { c ->
            val idIdx = c.getColumnIndexOrThrow(COL_ID)
            val nameIdx = c.getColumnIndexOrThrow(COL_NAME)
            val colorIdx = c.getColumnIndexOrThrow(COL_COLOR)
            val defIdx = c.getColumnIndexOrThrow(COL_IS_DEFAULT)
            while (c.moveToNext()) {
                result += BrowserProfile(
                    id = c.getString(idIdx),
                    name = c.getString(nameIdx),
                    colorArgb = c.getInt(colorIdx),
                    isDefault = c.getInt(defIdx) == 1
                )
            }
        }
        return result
    }

    fun upsertProfile(profile: BrowserProfile) {
        val values = ContentValues().apply {
            put(COL_ID, profile.id)
            put(COL_NAME, profile.name)
            put(COL_COLOR, profile.colorArgb)
            put(COL_IS_DEFAULT, if (profile.isDefault) 1 else 0)
        }
        writableDatabase.insertWithOnConflict(TABLE, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun deleteProfile(profileId: String) {
        if (profileId == WebProfiles.DEFAULT_ID) return
        writableDatabase.delete(TABLE, "$COL_ID = ?", arrayOf(profileId))
    }

    companion object {
        private const val DB_NAME = "orbit_profiles.db"
        private const val DB_VERSION = 1
        private const val TABLE = "profiles"
        private const val COL_ID = "id"
        private const val COL_NAME = "name"
        private const val COL_COLOR = "color"
        private const val COL_IS_DEFAULT = "is_default"
    }
}
