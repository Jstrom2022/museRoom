package io.github.muserooms.muse.protocol

/**
 * RFC 4648 Base64 codec working identically on Android 6.0+ (API 23) and host JVMs.
 * java.util.Base64 was added in Android API 26 and is not covered by core library desugaring,
 * while android.util.Base64 returns default stubs under host JVM unit tests.
 */
object Base64Compat {
    private const val STD = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
    private const val URL = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    private val STD_DEC = IntArray(128) { -1 }.apply {
        for (i in STD.indices) this[STD[i].code] = i
    }
    private val URL_DEC = IntArray(128) { -1 }.apply {
        for (i in URL.indices) this[URL[i].code] = i
    }

    fun encodeToString(data: ByteArray): String = encodeInternal(data, STD, pad = true)

    fun encode(data: ByteArray): ByteArray = encodeToString(data).toByteArray(Charsets.US_ASCII)

    fun encodeUrlNoPadding(data: ByteArray): String = encodeInternal(data, URL, pad = false)

    fun encodeMime(data: ByteArray, lineLength: Int = 64, lineSeparator: String = "\n"): String {
        require(lineLength > 0) { "lineLength must be positive" }
        val raw = encodeToString(data)
        if (raw.length <= lineLength) return raw
        val out = StringBuilder(raw.length + (raw.length / lineLength) * lineSeparator.length)
        var i = 0
        while (i < raw.length) {
            if (i > 0) out.append(lineSeparator)
            val end = minOf(i + lineLength, raw.length)
            out.append(raw, i, end)
            i = end
        }
        return out.toString()
    }

    fun decode(text: String): ByteArray = decodeInternal(text, STD_DEC)

    fun decodeUrl(text: String): ByteArray = decodeInternal(text, URL_DEC)

    private fun encodeInternal(data: ByteArray, alphabet: String, pad: Boolean): String {
        if (data.isEmpty()) return ""
        val out = StringBuilder(((data.size + 2) / 3) * 4)
        var i = 0
        while (i + 3 <= data.size) {
            val v = ((data[i].toInt() and 0xFF) shl 16) or
                ((data[i + 1].toInt() and 0xFF) shl 8) or
                (data[i + 2].toInt() and 0xFF)
            out.append(alphabet[(v ushr 18) and 0x3F])
            out.append(alphabet[(v ushr 12) and 0x3F])
            out.append(alphabet[(v ushr 6) and 0x3F])
            out.append(alphabet[v and 0x3F])
            i += 3
        }
        when (data.size - i) {
            1 -> {
                val v = data[i].toInt() and 0xFF
                out.append(alphabet[v ushr 2])
                out.append(alphabet[(v and 0x03) shl 4])
                if (pad) out.append("==")
            }
            2 -> {
                val v = ((data[i].toInt() and 0xFF) shl 8) or (data[i + 1].toInt() and 0xFF)
                out.append(alphabet[v ushr 10])
                out.append(alphabet[(v ushr 4) and 0x3F])
                out.append(alphabet[(v and 0x0F) shl 2])
                if (pad) out.append('=')
            }
        }
        return out.toString()
    }

    private fun decodeInternal(text: String, table: IntArray): ByteArray {
        val len = text.length
        if (len == 0) return ByteArray(0)
        var pad = 0
        var end = len
        while (end > 0 && text[end - 1] == '=') {
            pad++
            end--
        }
        if (pad > 2) throw IllegalArgumentException("Invalid base64 padding")
        if (pad > 0 && len % 4 != 0) throw IllegalArgumentException("Invalid padded base64 length")
        if (end % 4 == 1) throw IllegalArgumentException("Invalid base64 length")
        val fullGroups = end / 4
        val rem = end % 4
        val outLen = fullGroups * 3 + when (rem) {
            0 -> 0
            2 -> 1
            3 -> 2
            else -> throw IllegalArgumentException("Invalid base64 length")
        }
        val out = ByteArray(outLen)
        var src = 0
        var dst = 0
        fun digit(idx: Int): Int {
            val ch = text[idx].code
            val v = if (ch < 128) table[ch] else -1
            if (v < 0) throw IllegalArgumentException("Illegal base64 character at $idx")
            return v
        }
        repeat(fullGroups) {
            val v = (digit(src) shl 18) or (digit(src + 1) shl 12) or (digit(src + 2) shl 6) or digit(src + 3)
            out[dst] = (v ushr 16).toByte()
            out[dst + 1] = (v ushr 8).toByte()
            out[dst + 2] = v.toByte()
            src += 4
            dst += 3
        }
        when (rem) {
            2 -> {
                val v = (digit(src) shl 6) or digit(src + 1)
                out[dst] = (v ushr 4).toByte()
            }
            3 -> {
                val v = (digit(src) shl 12) or (digit(src + 1) shl 6) or digit(src + 2)
                out[dst] = (v ushr 10).toByte()
                out[dst + 1] = (v ushr 2).toByte()
            }
        }
        return out
    }
}
