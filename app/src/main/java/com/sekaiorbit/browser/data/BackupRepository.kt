package com.sekaiorbit.browser.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import android.util.Base64
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

/**
 * Exports and restores Orbit Browser local profile, avatar, settings, bookmarks,
 * shortcuts, history, and Website Blocker custom domains as portable JSON backups.
 */
class BackupRepository(
    context: Context,
    private val browserStorage: BrowserStorage,
    private val websiteBlockerRepository: WebsiteBlockerRepository,
) {
    private val appContext = context.applicationContext

    fun buildBackupJsonString(): String {
        val payload = JSONObject().apply {
            put("schema", SCHEMA_V1)
            put("createdAtMs", System.currentTimeMillis())
            put("prefs", browserStorage.exportRawPrefsJson())
            put(
                "customBlockedDomains",
                JSONArray(websiteBlockerRepository.state.value.customDomains.toList()),
            )

            val avatarPath = browserStorage.profile.value.avatarPath
            if (!avatarPath.isNullOrBlank()) {
                val avatarFile = File(avatarPath)
                if (avatarFile.exists()) {
                    val encoded = Base64.encodeToString(avatarFile.readBytes(), Base64.NO_WRAP)
                    put("avatarBase64", encoded)
                }
            }
        }
        return payload.toString(2)
    }

    fun exportToDocumentUri(uri: Uri): Boolean = exportToUri(uri, password = null)

    fun exportToUri(uri: Uri, password: String? = null): Boolean {
        return runCatching {
            val json = buildBackupJsonString()
            val content = if (!password.isNullOrBlank()) {
                BackupCrypto.encrypt(json, password)
            } else {
                json
            }
            appContext.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: return false
            browserStorage.updateProfile { it.copy(backupCount = it.backupCount + 1) }
            browserStorage.updateBackupSettings {
                it.copy(lastAutoBackupMs = System.currentTimeMillis())
            }
            true
        }.getOrDefault(false)
    }

    fun restoreFromDocumentUri(uri: Uri): Boolean = restoreFromUri(uri, password = null)

    fun restoreFromUri(uri: Uri, password: String? = null): Boolean {
        return runCatching {
            val raw = appContext.contentResolver.openInputStream(uri)?.use { input ->
                input.readBytes().toString(Charsets.UTF_8)
            } ?: return false
            val json = if (BackupCrypto.isEncryptedBackup(raw)) {
                if (password.isNullOrBlank()) return false
                BackupCrypto.decrypt(raw, password)
            } else {
                raw
            }
            restoreFromJsonString(json)
        }.getOrDefault(false)
    }

    fun restoreFromJsonString(raw: String): Boolean {
        if (!isValidBackupSchema(raw)) return false
        val root = runCatching { JSONObject(raw) }.getOrNull() ?: return false
        if (root.optString("schema") != SCHEMA_V1) return false

        val prefsObj = root.optJSONObject("prefs")
        if (prefsObj != null) {
            browserStorage.restoreRawPrefsJson(prefsObj)
        }

        val domainsArray = root.optJSONArray("customBlockedDomains")
        if (domainsArray != null) {
            for (i in 0 until domainsArray.length()) {
                val domain = domainsArray.optString(i).trim()
                if (domain.isNotEmpty()) {
                    websiteBlockerRepository.addCustomDomain(domain)
                }
            }
        }

        val avatarBase64 = root.optString("avatarBase64", "")
        if (avatarBase64.isNotBlank()) {
            runCatching {
                val bytes = Base64.decode(avatarBase64, Base64.DEFAULT)
                val destFile = File(appContext.filesDir, "orbit_profile_avatar.jpg")
                destFile.writeBytes(bytes)
                browserStorage.updateProfile { it.copy(avatarPath = destFile.absolutePath) }
            }
        }
        return true
    }

    fun setBackupFolderTreeUri(treeUri: Uri) {
        runCatching {
            appContext.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
        val label = docId?.substringAfter(':')?.ifBlank { docId } ?: treeUri.toString()
        browserStorage.updateBackupSettings {
            it.copy(
                backupFolderUri = treeUri.toString(),
                backupFolderLabel = label,
            )
        }
    }

    /**
     * Runs an automatic backup if enabled and the configured [BackupSettings.frequencyDays]
     * interval has elapsed. Returns `true` if a backup was written.
     */
    fun runAutoBackupIfDue(nowMs: Long = System.currentTimeMillis()): Boolean {
        val settings = browserStorage.backupSettings.value
        if (!isAutoBackupDue(settings, nowMs)) return false

        val json = buildBackupJsonString()
        val fileName = if (settings.overwritePrevious) {
            "orbit_browser_backup.json"
        } else {
            "orbit_browser_backup_${nowMs}.json"
        }

        val treeUriStr = settings.backupFolderUri
        val wrote = if (!treeUriStr.isNullOrBlank()) {
            writeToTreeUri(Uri.parse(treeUriStr), fileName, json, settings.overwritePrevious)
        } else {
            writeToDefaultDownloadsDir(fileName, json)
        }

        if (wrote) {
            browserStorage.updateProfile { it.copy(backupCount = it.backupCount + 1) }
            browserStorage.updateBackupSettings { it.copy(lastAutoBackupMs = nowMs) }
        }
        return wrote
    }

    private fun writeToTreeUri(
        treeUri: Uri,
        fileName: String,
        content: String,
        overwrite: Boolean,
    ): Boolean {
        return runCatching {
            val resolver = appContext.contentResolver
            val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)

            if (overwrite) {
                val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(
                    treeUri,
                    parentDocId,
                )
                resolver.query(
                    childrenUri,
                    arrayOf(
                        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                    ),
                    null,
                    null,
                    null,
                )?.use { cursor ->
                    while (cursor.moveToNext()) {
                        val existingId = cursor.getString(0)
                        val existingName = cursor.getString(1)
                        if (existingName == fileName) {
                            val existingUri =
                                DocumentsContract.buildDocumentUriUsingTree(treeUri, existingId)
                            DocumentsContract.deleteDocument(resolver, existingUri)
                            break
                        }
                    }
                }
            }

            val createdUri = DocumentsContract.createDocument(
                resolver,
                parentDocUri,
                "application/json",
                fileName,
            ) ?: return false

            resolver.openOutputStream(createdUri, "wt")?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: return false
            true
        }.getOrDefault(false)
    }

    private fun writeToDefaultDownloadsDir(fileName: String, content: String): Boolean {
        return runCatching {
            val downloads =
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val backupDir = File(downloads, "Orbit Browser Backup")
            if (!backupDir.exists()) {
                backupDir.mkdirs()
            }
            File(backupDir, fileName).writeText(content, Charsets.UTF_8)
            true
        }.getOrDefault(false)
    }

    companion object {
        const val SCHEMA_V1 = "orbit_browser_backup_v1"

        fun isValidBackupSchema(rawJson: String): Boolean {
            return Regex("\"schema\"\\s*:\\s*\"${Regex.escape(SCHEMA_V1)}\"")
                .containsMatchIn(rawJson)
        }

        fun isAutoBackupDue(settings: BackupSettings, nowMs: Long): Boolean {
            if (!settings.autoBackupEnabled) return false
            if (settings.lastAutoBackupMs <= 0L) return true
            if (settings.frequencyDays <= 0) return true
            val intervalMs = settings.frequencyDays * 86_400_000L
            return (nowMs - settings.lastAutoBackupMs) >= intervalMs
        }
    }
}
