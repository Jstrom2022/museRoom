package io.github.muserooms.compat

import android.annotation.TargetApi
import android.content.res.Configuration
import android.os.Build
import java.util.Locale

/** Locale, ICU and list-formatting helpers compatible with Android 6.0 (API 23+). */
internal object CompatLocale {
    fun primary(config: Configuration?): Locale {
        if (config == null) return Locale.getDefault()
        if (Build.VERSION.SDK_INT >= 24) {
            val locales = Api24.locales(config)
            if (locales != null) return locales
        }
        @Suppress("DEPRECATION")
        return config.locale ?: Locale.getDefault()
    }

    fun isTraditionalChinese(locale: Locale): Boolean {
        if (Build.VERSION.SDK_INT >= 24) {
            val icu = runCatching { Api24.isTraditionalChinese(locale) }.getOrNull()
            if (icu != null) return icu
        }
        val script = locale.script
        if (script.equals("Hant", ignoreCase = true)) return true
        if (script.equals("Hans", ignoreCase = true)) return false
        return locale.country.uppercase(Locale.US) in TRADITIONAL_REGIONS
    }

    fun formatList(locale: Locale, items: List<String>): String {
        if (items.isEmpty()) return ""
        if (items.size == 1) return items[0]
        if (Build.VERSION.SDK_INT >= 26) {
            val formatted = runCatching { Api26.formatList(locale, items) }.getOrNull()
            if (formatted != null) return formatted
        }
        val sep = when (locale.language) {
            "ja", "zh" -> "、"
            else -> ", "
        }
        return items.joinToString(sep)
    }

    fun regionForTimeZone(timeZone: String): String {
        if (Build.VERSION.SDK_INT >= 24) {
            val icu = runCatching { Api24.regionForTimeZone(timeZone) }.getOrNull()
            if (!icu.isNullOrBlank()) return icu
        }
        return TZ_REGIONS[timeZone] ?: ""
    }

    private val TRADITIONAL_REGIONS = setOf("TW", "HK", "MO")

    // Fallback region mapping for common IANA time zones when android.icu is unavailable (API 23).
    private val TZ_REGIONS = mapOf(
        "Asia/Tokyo" to "JP",
        "Asia/Shanghai" to "CN",
        "Asia/Chongqing" to "CN",
        "Asia/Harbin" to "CN",
        "Asia/Urumqi" to "CN",
        "Asia/Taipei" to "TW",
        "Asia/Hong_Kong" to "HK",
        "Asia/Macau" to "MO",
        "Asia/Seoul" to "KR",
        "Asia/Singapore" to "SG",
        "Asia/Bangkok" to "TH",
        "Asia/Jakarta" to "ID",
        "Asia/Manila" to "PH",
        "Asia/Ho_Chi_Minh" to "VN",
        "Asia/Kolkata" to "IN",
        "Asia/Dubai" to "AE",
        "Australia/Sydney" to "AU",
        "Australia/Melbourne" to "AU",
        "Pacific/Auckland" to "NZ",
        "Europe/London" to "GB",
        "Europe/Paris" to "FR",
        "Europe/Berlin" to "DE",
        "Europe/Rome" to "IT",
        "Europe/Madrid" to "ES",
        "Europe/Amsterdam" to "NL",
        "Europe/Zurich" to "CH",
        "Europe/Stockholm" to "SE",
        "America/New_York" to "US",
        "America/Chicago" to "US",
        "America/Denver" to "US",
        "America/Los_Angeles" to "US",
        "America/Phoenix" to "US",
        "America/Anchorage" to "US",
        "Pacific/Honolulu" to "US",
        "America/Toronto" to "CA",
        "America/Vancouver" to "CA",
        "America/Mexico_City" to "MX",
        "America/Sao_Paulo" to "BR",
    )

    @TargetApi(24)
    private object Api24 {
        fun locales(config: Configuration): Locale? =
            if (!config.locales.isEmpty) config.locales[0] else null

        fun isTraditionalChinese(locale: Locale): Boolean =
            android.icu.util.ULocale.addLikelySubtags(android.icu.util.ULocale.forLocale(locale)).script == "Hant"

        fun regionForTimeZone(timeZone: String): String =
            android.icu.util.TimeZone.getRegion(timeZone).orEmpty()
    }

    @TargetApi(26)
    private object Api26 {
        fun formatList(locale: Locale, items: List<String>): String =
            android.icu.text.ListFormatter.getInstance(locale).format(items)
    }
}
