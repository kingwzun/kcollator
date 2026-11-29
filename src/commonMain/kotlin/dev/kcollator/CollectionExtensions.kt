package dev.kcollator

/**
 * Returns a new list of strings sorted with a single reusable [KCollator] instance.
 */
fun Iterable<String>.sortedLocalized(
    options: CollatorOptions = CollatorOptions(),
    descending: Boolean = false,
): List<String> {
    val collator = createCollator(options)
    return sortedWith { a, b ->
        val cmp = collator.compare(a, b)
        if (descending) -cmp else cmp
    }
}

/**
 * Returns a new list sorted by the string key returned by [selector] using a single [KCollator].
 *
 * `null` and blank keys are always placed at the end (`NULLS LAST`) regardless of [descending],
 * matching standard UI list expectations.
 */
inline fun <T> Iterable<T>.sortedLocalizedBy(
    options: CollatorOptions = CollatorOptions(),
    descending: Boolean = false,
    crossinline selector: (T) -> String?,
): List<T> {
    val items = this as? List<T> ?: toList()
    if (items.size <= 1) return items.toList()
    val collator = createCollator(options)
    val keyed = items.map { it to selector(it)?.trim().orEmpty() }
    return keyed.sortedWith { (_, keyA), (_, keyB) ->
        val aBlank = keyA.isEmpty()
        val bBlank = keyB.isEmpty()
        if (aBlank != bBlank) return@sortedWith if (aBlank) 1 else -1
        if (aBlank) return@sortedWith 0
        val cmp = collator.compare(keyA, keyB)
        if (descending) -cmp else cmp
    }.map { it.first }
}

/**
 * Descending convenience overload of [sortedLocalizedBy], preserving `NULLS LAST` for blank keys.
 */
inline fun <T> Iterable<T>.sortedLocalizedByDescending(
    options: CollatorOptions = CollatorOptions(),
    crossinline selector: (T) -> String?,
): List<T> = sortedLocalizedBy(options = options, descending = true, selector = selector)
