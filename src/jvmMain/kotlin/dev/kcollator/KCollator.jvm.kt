package dev.kcollator

import java.text.Collator
import java.util.Locale

actual fun createCollator(options: CollatorOptions): KCollator {
    val locale = options.localeTag?.takeIf { it.isNotBlank() }
        ?.let { Locale.forLanguageTag(it) }
        ?: Locale.getDefault()

    val collator = Collator.getInstance(locale).apply {
        strength = when (options.strength) {
            CollationStrength.PRIMARY -> Collator.PRIMARY
            CollationStrength.SECONDARY -> Collator.SECONDARY
            CollationStrength.TERTIARY -> Collator.TERTIARY
            CollationStrength.IDENTICAL -> Collator.IDENTICAL
        }
    }

    return object : KCollator {
        override val options: CollatorOptions = options
        override fun compare(a: String, b: String): Int {
            if (a == b) return 0
            return if (options.numeric) {
                naturalCompareWith(a, b) { x, y -> collator.compare(x, y) }
            } else {
                collator.compare(a, b)
            }
        }
    }
}
