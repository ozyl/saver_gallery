package com.mhz.savegallery.saver_gallery

import android.os.Environment
import io.flutter.plugin.common.MethodChannel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test
import java.util.concurrent.CancellationException

class PrimaryGalleryVolumeTest {
    @Test
    fun `unmounted and read-only storage skip insert`() {
        for (state in listOf(Environment.MEDIA_UNMOUNTED, Environment.MEDIA_MOUNTED_READ_ONLY)) {
            val result = RecordingResult()
            val uri = insertIntoPrimaryVolume(state, result, 1024L) { error("Insert must not run") }

            assertNull(uri)
            assertEquals(
                Failure(
                    "gallery_save_failed",
                    "Primary external storage is not writable",
                    mapOf(
                        "stage" to "storage_check",
                        "storage_state" to state,
                        "volume" to "external_primary",
                        "input_bytes" to 1024L
                    )
                ),
                result.errors.single()
            )
        }
    }

    @Test
    fun `insert exceptions preserve their messages without classifying strings`() {
        val messages = listOf(
            "Volume external_primary not found",
            "java.io.FileNotFoundException: external_primary has no associated path",
            "external_primary has no associated path",
            "Unsupported media type",
            null,
        )
        for (message in messages) {
            val result = RecordingResult()
            val uri = insertIntoPrimaryVolume(Environment.MEDIA_MOUNTED, result) {
                throw IllegalArgumentException(message)
            }

            assertNull(uri)
            assertEquals(
                Failure(
                    "gallery_save_failed",
                    message ?: "IllegalArgumentException",
                    mapOf(
                        "stage" to "insert",
                        "storage_state" to Environment.MEDIA_MOUNTED,
                        "volume" to "external_primary",
                        "exception_type" to "IllegalArgumentException"
                    )
                ),
                result.errors.single()
            )
        }
    }

    @Test
    fun `missing URI returns an insert failure`() {
        val result = RecordingResult()
        val uri = insertIntoPrimaryVolume(Environment.MEDIA_MOUNTED, result) { null }

        assertNull(uri)
        assertEquals(
            Failure(
                "gallery_save_failed",
                "MediaStore insert returned no URI",
                mapOf(
                    "stage" to "insert",
                    "storage_state" to Environment.MEDIA_MOUNTED,
                    "volume" to "external_primary"
                )
            ),
            result.errors.single()
        )
    }

    @Test
    fun `cancellation is not reported as a save failure`() {
        val result = RecordingResult()
        val cancellation = CancellationException()
        val thrown = assertThrows(CancellationException::class.java) {
            insertIntoPrimaryVolume(Environment.MEDIA_MOUNTED, result) { throw cancellation }
        }

        assertSame(cancellation, thrown)
        assertEquals(emptyList<Failure>(), result.errors)
    }

    private data class Failure(val code: String, val message: String?, val details: Any?)

    private class RecordingResult : MethodChannel.Result {
        val errors = mutableListOf<Failure>()

        override fun error(code: String, message: String?, details: Any?) {
            errors.add(Failure(code, message, details))
        }

        override fun success(result: Any?) = error("Unexpected success")

        override fun notImplemented() = error("Unexpected notImplemented reply")
    }
}
