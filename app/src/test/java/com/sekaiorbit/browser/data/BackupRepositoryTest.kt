package com.sekaiorbit.browser.data

import org.json.JSONObject
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupRepositoryTest {

    @Test
    fun isValidBackupSchema_acceptsV1AndRejectsUnknown() {
        assertTrue(BackupRepository.isValidBackupSchema(JSONObject().put("schema", BackupRepository.SCHEMA_V1)))
        assertFalse(BackupRepository.isValidBackupSchema(JSONObject().put("schema", "other_v1")))
        assertFalse(BackupRepository.isValidBackupSchema(JSONObject()))
    }

    @Test
    fun isAutoBackupDue_respectsEnabledAndFrequencyDays() {
        val now = 1_000_000_000L
        assertFalse(
            BackupRepository.isAutoBackupDue(
                BackupSettings(autoBackupEnabled = false, frequencyDays = 1, lastAutoBackupMs = 0L),
                now,
            ),
        )
        assertTrue(
            BackupRepository.isAutoBackupDue(
                BackupSettings(autoBackupEnabled = true, frequencyDays = 10, lastAutoBackupMs = 0L),
                now,
            ),
        )
        assertTrue(
            BackupRepository.isAutoBackupDue(
                BackupSettings(autoBackupEnabled = true, frequencyDays = 0, lastAutoBackupMs = now - 1000L),
                now,
            ),
        )
        assertFalse(
            BackupRepository.isAutoBackupDue(
                BackupSettings(
                    autoBackupEnabled = true,
                    frequencyDays = 10,
                    lastAutoBackupMs = now - (9L * 86_400_000L),
                ),
                now,
            ),
        )
        assertTrue(
            BackupRepository.isAutoBackupDue(
                BackupSettings(
                    autoBackupEnabled = true,
                    frequencyDays = 10,
                    lastAutoBackupMs = now - (10L * 86_400_000L),
                ),
                now,
            ),
        )
    }
}
