package com.example.offbyone.domain.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SolvedBitmaskCodecTest {

    @Test
    fun `empty and non-positive IDs encode to empty string and null`() {
        assertEquals("", SolvedBitmaskCodec.encode(emptyList()))
        assertNull(SolvedBitmaskCodec.encodeOrNull(emptyList()))
        assertEquals("", SolvedBitmaskCodec.encode(listOf(0, -1, -42)))
        assertNull(SolvedBitmaskCodec.encodeOrNull(listOf(0, -5)))
    }

    @Test
    fun `single ID 1 encodes to AQ`() {
        assertEquals("AQ", SolvedBitmaskCodec.encode(listOf(1)))
        assertEquals(setOf(1), SolvedBitmaskCodec.decode("AQ"))
    }

    @Test
    fun `known multi-byte ID set encodes to exact little-endian unpadded base64url`() {
        val ids = listOf(2, 23, 24, 37, 41, 43, 58, 60)
        val encoded = SolvedBitmaskCodec.encode(ids)
        assertEquals("AgDAABAFAAo", encoded)
        assertEquals(ids.toSet(), SolvedBitmaskCodec.decode(encoded))
    }

    @Test
    fun `round trip preserves arbitrary sparse API IDs`() {
        val ids = setOf(1, 8, 9, 16, 17, 100, 512, 3907)
        val encoded = SolvedBitmaskCodec.encode(ids)
        assertEquals(ids, SolvedBitmaskCodec.decode(encoded))
    }

    @Test
    fun `decode handles null and blank strings safely`() {
        assertEquals(emptySet<Int>(), SolvedBitmaskCodec.decode(null))
        assertEquals(emptySet<Int>(), SolvedBitmaskCodec.decode(""))
        assertEquals(emptySet<Int>(), SolvedBitmaskCodec.decode("   "))
    }
}
