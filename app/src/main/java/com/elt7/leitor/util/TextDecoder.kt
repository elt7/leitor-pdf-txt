package com.elt7.leitor.util

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

data class DecodedText(
    val text: String,
    val charsetName: String,
)

object TextDecoder {
    private val utf8 = Charsets.UTF_8
    private val windows1252: Charset = charsetOrFallback("windows-1252", "ISO-8859-1")
    private val iso88591: Charset = Charset.forName("ISO-8859-1")

    fun decode(bytes: ByteArray): DecodedText {
        if (bytes.isEmpty()) {
            return DecodedText("", utf8.name())
        }
        if (hasUtf8Bom(bytes)) {
            val payload = bytes.copyOfRange(3, bytes.size)
            return DecodedText(String(payload, utf8), "UTF-8")
        }
        if (isStrictUtf8(bytes)) {
            return DecodedText(String(bytes, utf8), "UTF-8")
        }
        return try {
            DecodedText(String(bytes, windows1252), windows1252.name())
        } catch (_: Exception) {
            DecodedText(String(bytes, iso88591), iso88591.name())
        }
    }

    fun hasUtf8Bom(bytes: ByteArray): Boolean {
        return bytes.size >= 3 &&
            bytes[0] == 0xEF.toByte() &&
            bytes[1] == 0xBB.toByte() &&
            bytes[2] == 0xBF.toByte()
    }

    fun isStrictUtf8(bytes: ByteArray): Boolean {
        val decoder = utf8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        return try {
            decoder.decode(ByteBuffer.wrap(bytes))
            true
        } catch (_: CharacterCodingException) {
            false
        }
    }

    private fun charsetOrFallback(primary: String, fallback: String): Charset {
        return try {
            Charset.forName(primary)
        } catch (_: Exception) {
            Charset.forName(fallback)
        }
    }
}
