package io.github.muserooms.service

import io.github.muserooms.compat.CompatLocale
import io.github.muserooms.compat.CompatTrust
import io.github.muserooms.ui.Initials
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest
import java.util.Locale
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Verifies Android 6.0 (API 23) compatibility replacements match higher-API platform behavior. */
class CompatApi23Test {
    @Test
    fun `OwnerPin PBKDF2-HMAC-SHA256 matches JVM SecretKeyFactory byte for byte`() {
        val salt = byteArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16)
        val expected = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec("123456".toCharArray(), salt, 1_000, 256)).encoded
        val actual = OwnerPin.hash("123456", salt, 1_000)
        assertArrayEquals(expected, actual)
    }

    @Test
    fun `CompatLocale handles Traditional vs Simplified Chinese and list formatting`() {
        assertTrue(CompatLocale.isTraditionalChinese(Locale.forLanguageTag("zh-TW")))
        assertTrue(CompatLocale.isTraditionalChinese(Locale.forLanguageTag("zh-Hant")))
        assertTrue(CompatLocale.isTraditionalChinese(Locale.forLanguageTag("zh-HK")))
        assertFalse(CompatLocale.isTraditionalChinese(Locale.forLanguageTag("zh-CN")))
        assertFalse(CompatLocale.isTraditionalChinese(Locale.forLanguageTag("zh-Hans")))
        assertEquals("JP", CompatLocale.regionForTimeZone("Asia/Tokyo"))
        assertEquals("CN", CompatLocale.regionForTimeZone("Asia/Shanghai"))
        assertEquals("Play、Pause", CompatLocale.formatList(Locale.JAPANESE, listOf("Play", "Pause")))
        assertEquals("Play, Pause", CompatLocale.formatList(Locale.ENGLISH, listOf("Play", "Pause")))
    }

    @Test
    fun `Initials identifies Latin Greek Cyrillic without Character UnicodeScript`() {
        assertEquals("HY", Initials.of("Hanako Yamada"))
        assertEquals("山", Initials.of("山田 花子"))
        assertEquals("ΑΒ", Initials.of("Αλφα Βητα"))
        assertEquals("ИП", Initials.of("Иван Петров"))
    }

    @Test
    fun `CompatTrust loads official ISRG Root X1 and X2 certificates`() {
        val tm = CompatTrust.createCombinedTrustManager()
        val digest = MessageDigest.getInstance("SHA-256")
        val hashes = tm.acceptedIssuers.map { cert ->
            digest.digest(cert.encoded).joinToString("") { "%02x".format(it) }
        }.toSet()
        assertTrue("96bcec06264976f37460779acf28c5a7cfe8a3c0aae11a8ffcee05c0bddf08c6" in hashes)
        assertTrue("69729b8e15a86efc177a57afb7171dfc64add28c2fca8cf1507e34453ccb1470" in hashes)
    }
}
