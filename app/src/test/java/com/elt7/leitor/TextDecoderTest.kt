package com.elt7.leitor

import com.elt7.leitor.util.TextDecoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.Charset

class TextDecoderTest {

    @Test
    fun decodesUtf8Portuguese() {
        val original = "coração, açúcar, você, órgão"
        val decoded = TextDecoder.decode(original.toByteArray(Charsets.UTF_8))
        assertEquals(original, decoded.text)
        assertEquals("UTF-8", decoded.charsetName)
    }

    @Test
    fun stripsUtf8Bom() {
        val original = "Olá, mundo"
        val body = original.toByteArray(Charsets.UTF_8)
        val withBom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + body
        assertTrue(TextDecoder.hasUtf8Bom(withBom))
        val decoded = TextDecoder.decode(withBom)
        assertEquals(original, decoded.text)
        assertFalse(decoded.text.startsWith("\uFEFF"))
    }

    @Test
    fun fallsBackToWindows1252ForPortugueseAccents() {
        val original = "informação, coração, açúcar, você, órgão, pão"
        val latin = original.toByteArray(Charset.forName("windows-1252"))
        assertFalse(TextDecoder.isStrictUtf8(latin))
        val decoded = TextDecoder.decode(latin)
        assertEquals(original, decoded.text)
    }

    @Test
    fun fallsBackToIso88591Bytes() {
        val original = "ação, pé, avó, útil"
        val latin = original.toByteArray(Charset.forName("ISO-8859-1"))
        val decoded = TextDecoder.decode(latin)
        assertEquals(original, decoded.text)
    }

    @Test
    fun emptyBytesDecodeToEmptyString() {
        val decoded = TextDecoder.decode(ByteArray(0))
        assertEquals("", decoded.text)
    }
}
