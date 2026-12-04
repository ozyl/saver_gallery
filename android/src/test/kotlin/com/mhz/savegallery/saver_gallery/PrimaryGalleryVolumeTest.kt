package com.mhz.savegallery.saver_gallery

import android.os.Environment
import io.flutter.plugin.common.MethodChannel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test

class PrimaryGalleryVolumeTest {
    @Test
    fun `unmounted and read-only storage skip insert`() {
        for (state in listOf(Environment.MEDIA_UNMOUNTED, Environment.MEDIA_MOUNTED_READ_ONLY)) {
            val result = RecordingResult()
            val uri = insertIntoPrimaryVolume(state, result) { error("Insert must not run") }

            assertNull(uri)
            assertEquals(listOf("gallery_volume_unavailable"), result.errors)
        }
    }

    @Test
    fun `primary volume lookup failures during insert return a storage error`() {
        val messages = listOf(
            "Volume external_primary not found",
            "java.io.FileNotFoundException: external_primary has no associated path",
            "external_primary has no associated path",
        )
        for (message in messages) {
            val result = RecordingResult()
            val uri = insertIntoPrimaryVolume(Environment.MEDIA_MOUNTED, result) {
                throw IllegalArgumentException(message)
            }

            assertNull(message, uri)
            assertEquals(message, listOf("gallery_volume_unavailable"), result.errors)
        }
    }

    @Test
    fun `unrelated insert exceptions retain their identity`() {
        val result = RecordingResult()
        val original = IllegalArgumentException("Unsupported media type")
        val thrown = assertThrows(IllegalArgumentException::class.java) {
            insertIntoPrimaryVolume(Environment.MEDIA_MOUNTED, result) { throw original }
        }

        assertSame(original, thrown)
        assertEquals(emptyList<String>(), result.errors)
    }

    private class RecordingResult : MethodChannel.Result {
        val errors = mutableListOf<String>()

        override fun error(code: String, message: String?, details: Any?) {
            errors.add(code)
        }

        override fun success(result: Any?) = error("Unexpected success")

        override fun notImplemented() = error("Unexpected notImplemented reply")
    }
}
