package dev.kcollator

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
private external interface JsIntlCollator : JsAny {
    fun compare(a: String, b: String): Int
}

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
private fun createWasmIntlCollator(
    localeTag: String?,
    numeric: Boolean,
    sensitivity: String,
): JsIntlCollator? = js(
    """
    (typeof Intl !== 'undefined' && typeof Intl.Collator === 'function')
        ? new Intl.Collator(localeTag || undefined, { numeric: numeric, sensitivity: sensitivity })
        : null
    """
)

@OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
actual fun createCollator(options: CollatorOptions): KCollator {
    val sensitivity = when (options.strength) {
        CollationStrength.PRIMARY -> "base"
        CollationStrength.SECONDARY -> "accent"
        CollationStrength.TERTIARY, CollationStrength.IDENTICAL -> "variant"
    }
    val intlCollator = runCatching {
        createWasmIntlCollator(options.localeTag, options.numeric, sensitivity)
    }.getOrNull()

    return object : KCollator {
        override val options: CollatorOptions = options
        override fun compare(a: String, b: String): Int {
            if (a == b) return 0
            if (intlCollator != null) {
                val cmp = intlCollator.compare(a, b)
                return if (cmp != 0 || options.strength != CollationStrength.IDENTICAL) {
                    cmp
                } else {
                    a.compareTo(b)
                }
            }
            val textCompare: (String, String) -> Int = when (options.strength) {
                CollationStrength.PRIMARY, CollationStrength.SECONDARY -> { x, y ->
                    x.lowercase().compareTo(y.lowercase())
                }
                CollationStrength.TERTIARY, CollationStrength.IDENTICAL -> { x, y ->
                    x.compareTo(y)
                }
            }
            return if (options.numeric) naturalCompareWith(a, b, textCompare) else textCompare(a, b)
        }
    }
}
