package com.sekaiorbit.browser.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdmDownloadTest {

    private class InMemoryAdmStore : AdmStore {
        var savedTasks: List<AdmTask> = emptyList()
        var savedConfig: AdmConfig = AdmConfig()

        override fun loadTasks(): List<AdmTask> = savedTasks
        override fun saveTasks(tasks: List<AdmTask>) {
            savedTasks = tasks
        }

        override fun loadConfig(): AdmConfig = savedConfig
        override fun saveConfig(config: AdmConfig) {
            savedConfig = config
        }
    }

    private fun createManager(
        store: InMemoryAdmStore = InMemoryAdmStore(),
        nowMs: Long = 1_700_000_000_000L,
    ): AdmDownloadManager = AdmDownloadManager(
        store = store,
        appContext = null,
        autoStartDownloads = false,
        clockMs = { nowMs },
    )

    @Test
    fun enqueue_supportsQueuedPausedAndScheduledStates() {
        val now = 1_700_000_000_000L
        val store = InMemoryAdmStore()
        val manager = createManager(store = store, nowMs = now)

        val queuedId = manager.enqueue(
            url = "https://example.com/archive.zip",
            fileName = "../archive.zip",
            mimeType = "application/zip",
            threads = 6,
        )
        val pausedId = manager.enqueue(
            url = "https://example.com/video.mp4",
            startPaused = true,
        )
        val scheduledId = manager.enqueue(
            url = "https://example.com/doc.pdf",
            scheduledDelayMinutes = 15,
        )

        val byId = manager.tasks.value.associateBy { it.id }

        val queued = byId.getValue(queuedId)
        assertEquals(AdmStatus.QUEUED, queued.status)
        assertEquals("..archive.zip", queued.fileName)
        assertEquals(6, queued.threads)
        assertNull(queued.scheduledAtMs)

        val paused = byId.getValue(pausedId)
        assertEquals(AdmStatus.PAUSED, paused.status)
        assertEquals("video.mp4", paused.fileName)

        val scheduled = byId.getValue(scheduledId)
        assertEquals(AdmStatus.SCHEDULED, scheduled.status)
        assertEquals(now + 15 * 60_000L, scheduled.scheduledAtMs)

        assertEquals(3, store.savedTasks.size)
    }

    @Test
    fun enqueue_rejectsUntrustedSchemes() {
        val manager = createManager()
        val jsId = manager.enqueue(url = "javascript:alert(1)")
        val fileId = manager.enqueue(url = "file:///etc/passwd")
        val intentId = manager.enqueue(url = "intent://scan/#Intent;end")

        val byId = manager.tasks.value.associateBy { it.id }
        assertEquals(AdmStatus.FAILED, byId.getValue(jsId).status)
        assertEquals(AdmStatus.FAILED, byId.getValue(fileId).status)
        assertEquals(AdmStatus.FAILED, byId.getValue(intentId).status)
    }

    @Test
    fun pauseResumeCancelAndRemove_updateTaskLifecycle() {
        val store = InMemoryAdmStore()
        val manager = createManager(store = store)

        val id = manager.enqueue(url = "https://example.com/installer.apk")
        assertEquals(AdmStatus.QUEUED, manager.tasks.value.single().status)

        manager.pause(id)
        assertEquals(AdmStatus.PAUSED, manager.tasks.value.single().status)
        assertEquals(0L, manager.tasks.value.single().speedBytesPerSec)

        manager.resume(id)
        assertEquals(AdmStatus.QUEUED, manager.tasks.value.single().status)

        manager.cancel(id)
        assertEquals(AdmStatus.CANCELED, manager.tasks.value.single().status)
        assertNull(manager.tasks.value.single().scheduledAtMs)

        manager.remove(id)
        assertTrue(manager.tasks.value.isEmpty())
        assertTrue(store.savedTasks.isEmpty())
    }

    @Test
    fun updateConfig_clampsAndPersistsSettings() {
        val store = InMemoryAdmStore()
        val manager = createManager(store = store)

        manager.updateConfig {
            it.copy(
                defaultThreads = 16,
                speedLimitKbps = 512,
                customFolderUri = "content://com.android.externalstorage.documents/tree/primary%3ADownloads",
                wifiOnly = true,
            )
        }

        val cfg = manager.config.value
        assertEquals(AdmDownloadManager.MAX_THREADS, cfg.defaultThreads)
        assertEquals(512, cfg.speedLimitKbps)
        assertNotNull(cfg.customFolderUri)
        assertTrue(cfg.wifiOnly)
        assertEquals(cfg, store.savedConfig)

        manager.updateConfig {
            it.copy(defaultThreads = 0, speedLimitKbps = -100, customFolderUri = "   ")
        }
        assertEquals(1, manager.config.value.defaultThreads)
        assertEquals(0, manager.config.value.speedLimitKbps)
        assertNull(manager.config.value.customFolderUri)
    }

    @Test
    fun calculateChunkRanges_splitsContiguouslyAndHandlesRemainders() {
        assertTrue(AdmDownloadManager.calculateChunkRanges(0L, 4).isEmpty())
        assertTrue(AdmDownloadManager.calculateChunkRanges(-5L, 4).isEmpty())

        val single = AdmDownloadManager.calculateChunkRanges(1000L, 1)
        assertEquals(listOf(AdmByteRange(0, 0L, 999L)), single)

        val even = AdmDownloadManager.calculateChunkRanges(1000L, 4)
        assertEquals(
            listOf(
                AdmByteRange(0, 0L, 249L),
                AdmByteRange(1, 250L, 499L),
                AdmByteRange(2, 500L, 749L),
                AdmByteRange(3, 750L, 999L),
            ),
            even,
        )

        val uneven = AdmDownloadManager.calculateChunkRanges(1003L, 4)
        assertEquals(4, uneven.size)
        assertEquals(0L, uneven.first().start)
        assertEquals(1002L, uneven.last().end)
        assertEquals(1003L, uneven.sumOf { it.length })

        val clampedThreads = AdmDownloadManager.calculateChunkRanges(10_000L, 32)
        assertEquals(AdmDownloadManager.MAX_THREADS, clampedThreads.size)
        assertEquals(10_000L, clampedThreads.sumOf { it.length })

        val tinyFile = AdmDownloadManager.calculateChunkRanges(3L, 8)
        assertEquals(3, tinyFile.size)
        assertEquals(3L, tinyFile.sumOf { it.length })
    }
}
