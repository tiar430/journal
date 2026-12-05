package com.tiar.journal.data

// Fractional index keys. Each key sorts as text, and you can always make a new key
// between any two keys, so moving an item rewrites only that item's row.
object SortKey {
    private const val DIGITS = "0123456789abcdefghijklmnopqrstuvwxyz"

    // Returns a key that sorts after before and ahead of after. null means no limit on that side.
    fun between(before: String?, after: String?): String {
        require(before == null || after == null || before < after) { "before must sort ahead of after" }
        val key = StringBuilder()
        var followAfter = after != null
        var i = 0
        while (true) {
            val low = if (before != null && i < before.length) DIGITS.indexOf(before[i]) else 0
            val high = if (followAfter && after != null && i < after.length) DIGITS.indexOf(after[i]) else DIGITS.length
            if (high - low > 1) {
                key.append(DIGITS[(low + high) / 2])
                return key.toString()
            }
            key.append(DIGITS[low])
            if (high > low) followAfter = false
            i++
        }
    }
}
