package com.example.offbyone.drills

import com.example.offbyone.feature.drills.COMPLEXITY_POOL
import com.example.offbyone.feature.drills.buildComplexityOptions
import com.example.offbyone.feature.drills.formatParsonsBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DrillsLogicTest {

    @Test
    fun `formatParsonsBlock prepends indentLevel times 4 spaces while preserving per-line leading spaces`() {
        val multiLineCode = "    return 1\nseen.add(num)"
        val formatted = formatParsonsBlock(multiLineCode, indentLevel = 2)
        val expected = "            return 1\n        seen.add(num)"
        assertEquals(expected, formatted)
    }

    @Test
    fun `formatParsonsBlock with zero indent preserves original lines`() {
        val code = "def contains_duplicates(nums):\n    seen = set()"
        assertEquals(code, formatParsonsBlock(code, indentLevel = 0))
    }

    @Test
    fun `buildComplexityOptions includes correct value and pool distractors`() {
        val options = buildComplexityOptions("O(n log n)", "ps-test")
        assertEquals(4, options.size)
        assertTrue("O(n log n)" in options)
        assertTrue(options.all { it in COMPLEXITY_POOL })
    }
}
