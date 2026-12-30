package com.sekaiorbit.browser

import android.net.Uri
import com.sekaiorbit.browser.engine.AndroidPermissionRequest
import com.sekaiorbit.browser.engine.EnginePromptRequest
import com.sekaiorbit.browser.engine.FilePickerRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineContractsTest {
    @Test
    fun permissionAndPromptCallbacksInvokeHandlers() {
        var granted = false
        val perm = AndroidPermissionRequest(listOf("android.permission.CAMERA")) { granted = it }
        perm.onResult(true)
        assertTrue(granted)

        var submitted = ""
        val textPrompt = EnginePromptRequest.TextInput(
            title = "Prompt",
            message = "Enter value",
            defaultValue = "abc",
            onSubmit = { submitted = it },
            onCancel = {}
        )
        textPrompt.onSubmit("xyz")
        assertEquals("xyz", submitted)

        var cancelled = false
        val picker = FilePickerRequest(
            mimeTypes = listOf("image/*"),
            allowMultiple = false,
            onFilesSelected = { _: List<Uri> -> },
            onCancel = { cancelled = true }
        )
        assertFalse(picker.allowMultiple)
        picker.onCancel()
        assertTrue(cancelled)
    }
}
