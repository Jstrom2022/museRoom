package io.github.muserooms.muse.protocol

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import java.util.Base64

class Base64CompatTest {
    @Test
    fun `matches java util Base64 across lengths and byte values`() {
        val samples = listOf(
            ByteArray(0),
            byteArrayOf(0),
            byteArrayOf(0, 1),
            byteArrayOf(0, 1, 2),
            ByteArray(256) { it.toByte() },
            "MuseRooms Android 6.0 compatibility".toByteArray(Charsets.UTF_8),
        )
        for (raw in samples) {
            val std = Base64.getEncoder().encodeToString(raw)
            assertEquals(std, Base64Compat.encodeToString(raw))
            assertArrayEquals(std.toByteArray(Charsets.US_ASCII), Base64Compat.encode(raw))
            assertArrayEquals(raw, Base64Compat.decode(std))

            val url = Base64.getUrlEncoder().withoutPadding().encodeToString(raw)
            assertEquals(url, Base64Compat.encodeUrlNoPadding(raw))
            assertArrayEquals(raw, Base64Compat.decodeUrl(url))

            val mime = Base64.getMimeEncoder(64, byteArrayOf('\n'.code.toByte())).encodeToString(raw)
            assertEquals(mime, Base64Compat.encodeMime(raw, 64, "\n"))
        }
    }

    @Test
    fun `rejects malformed inputs`() {
        for (bad in listOf("A", "AB=", "A===", "AB!D", "ABCD=")) {
            try {
                Base64Compat.decode(bad)
                fail("Expected IllegalArgumentException for '$bad'")
            } catch (_: IllegalArgumentException) {
            }
        }
    }
}
