package dev.kcollator

/**
 * Pure-Kotlin natural numeric segmentation comparator.
 *
 * Splits both strings into alternating runs of ASCII digits (`'0'..'9'`) and non-digit text:
 * - Matching digit runs are compared by numeric value without integer overflow (leading zeros are
 *   skipped, then significant length and digits are compared; numerically equal runs like `"2"` vs
 *   `"02"` break ties by original length for strict weak ordering).
 * - Non-digit runs (or mismatched digit vs non-digit runs) delegate to [textCompare].
 */
internal fun naturalCompareWith(
    a: String,
    b: String,
    textCompare: (String, String) -> Int,
): Int {
    if (a == b) return 0
    var i = 0
    var j = 0
    val lenA = a.length
    val lenB = b.length

    while (i < lenA && j < lenB) {
        val digitA = a[i].isAsciiDigit()
        val digitB = b[j].isAsciiDigit()

        if (digitA && digitB) {
            val startA = i
            while (i < lenA && a[i].isAsciiDigit()) i++
            val startB = j
            while (j < lenB && b[j].isAsciiDigit()) j++

            val cmp = compareAsciiDigitSlices(a, startA, i, b, startB, j)
            if (cmp != 0) return cmp
        } else {
            val startA = i
            while (i < lenA && !a[i].isAsciiDigit()) i++
            val startB = j
            while (j < lenB && !b[j].isAsciiDigit()) j++

            val segA = if (startA < i) a.substring(startA, i) else a.substring(startA, (++i).coerceAtMost(lenA))
            val segB = if (startB < j) b.substring(startB, j) else b.substring(startB, (++j).coerceAtMost(lenB))

            val cmp = textCompare(segA, segB)
            if (cmp != 0) return cmp
        }
    }

    return (lenA - i).compareTo(lenB - j)
}

private fun Char.isAsciiDigit(): Boolean = this in '0'..'9'

private fun compareAsciiDigitSlices(
    a: String,
    startA: Int,
    endA: Int,
    b: String,
    startB: Int,
    endB: Int,
): Int {
    var nonZeroA = startA
    while (nonZeroA < endA && a[nonZeroA] == '0') nonZeroA++
    var nonZeroB = startB
    while (nonZeroB < endB && b[nonZeroB] == '0') nonZeroB++

    val sigLenA = endA - nonZeroA
    val sigLenB = endB - nonZeroB
    if (sigLenA != sigLenB) return sigLenA.compareTo(sigLenB)

    for (k in 0 until sigLenA) {
        val diff = a[nonZeroA + k] - b[nonZeroB + k]
        if (diff != 0) return diff
    }

    return (endA - startA).compareTo(endB - startB)
}
