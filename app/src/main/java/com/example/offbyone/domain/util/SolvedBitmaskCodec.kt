package com.example.offbyone.domain.util

import java.util.Base64

object SolvedBitmaskCodec {

    /**
     * Encodes 1-based API problem IDs into an unpadded Base64url bitmask string.
     * ID 1 maps to bit 0 of byte 0 (little-endian within each byte).
     */
    fun encode(apiIds: Collection<Int>): String {
        val validIds = apiIds.asSequence().filter { it > 0 }.toList()
        if (validIds.isEmpty()) return ""
        val maxId = validIds.max()
        val byteCount = ((maxId - 1) / 8) + 1
        val bytes = ByteArray(byteCount)
        for (id in validIds) {
            val bitIndex = id - 1
            val byteIndex = bitIndex / 8
            val bitOffset = bitIndex % 8
            bytes[byteIndex] = (bytes[byteIndex].toInt() or (1 shl bitOffset)).toByte()
        }
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun encodeOrNull(apiIds: Collection<Int>): String? =
        encode(apiIds).takeIf { it.isNotEmpty() }

    /**
     * Decodes an unpadded Base64url bitmask string back into 1-based API problem IDs.
     */
    fun decode(bitmask: String?): Set<Int> {
        val trimmed = bitmask?.trim().orEmpty()
        if (trimmed.isEmpty()) return emptySet()
        val bytes = Base64.getUrlDecoder().decode(trimmed)
        val result = LinkedHashSet<Int>()
        for (byteIndex in bytes.indices) {
            val value = bytes[byteIndex].toInt() and 0xFF
            if (value == 0) continue
            for (bitOffset in 0 until 8) {
                if ((value and (1 shl bitOffset)) != 0) {
                    result.add((byteIndex * 8) + bitOffset + 1)
                }
            }
        }
        return result
    }
}
