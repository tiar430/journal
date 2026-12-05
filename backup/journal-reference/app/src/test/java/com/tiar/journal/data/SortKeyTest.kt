package com.tiar.journal.data

import org.junit.Assert.assertTrue
import org.junit.Test

class SortKeyTest {

    @Test
    fun appendingKeepsOrder() {
        var last: String? = null
        repeat(200) {
            val next = SortKey.between(last, null)
            last?.let { assertTrue("$next must sort after $it", next > it) }
            last = next
        }
    }

    @Test
    fun insertingBetweenTheSamePairKeepsOrder() {
        val first = SortKey.between(null, null)
        var upper = SortKey.between(first, null)
        repeat(200) {
            val middle = SortKey.between(first, upper)
            assertTrue("$middle must sit between $first and $upper", first < middle && middle < upper)
            upper = middle
        }
    }

    @Test
    fun prependingKeepsOrder() {
        var first = SortKey.between(null, null)
        repeat(200) {
            val earlier = SortKey.between(null, first)
            assertTrue("$earlier must sort ahead of $first", earlier < first)
            first = earlier
        }
    }
}
