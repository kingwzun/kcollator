package dev.kcollator

import android.os.Build
import java.text.Collator as JavaCollator
import java.util.Locale

actual fun createCollator(options: CollatorOptions): KCollator {
    val locale = options.localeTag?.takeIf { it.isNotBlank() }
        ?.let { Locale.forLanguageTag(it) }
        ?: Locale.getDefault()

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        val icuCollator = android.icu.text.Collator.getInstance(locale)
        if (icuCollator is android.icu.text.RuleBasedCollator) {
            val cloned = (icuCollator.clone() as android.icu.text.RuleBasedCollator).apply {
                setNumericCollation(options.numeric)
                strength = when (options.strength) {
                    CollationStrength.PRIMARY -> android.icu.text.Collator.PRIMARY
                    CollationStrength.SECONDARY -> android.icu.text.Collator.SECONDARY
                    CollationStrength.TERTIARY -> android.icu.text.Collator.TERTIARY
                    CollationStrength.IDENTICAL -> android.icu.text.Collator.IDENTICAL
                }
            }
            return object : KCollator {
                override val options: CollatorOptions = options
                override fun compare(a: String, b: String): Int =
                    if (a == b) 0 else cloned.compare(a, b)
            }
        }
    }

    val javaCollator = JavaCollator.getInstance(locale).apply {
        strength = when (options.strength) {
            CollationStrength.PRIMARY -> JavaCollator.PRIMARY
            CollationStrength.SECONDARY -> JavaCollator.SECONDARY
            CollationStrength.TERTIARY -> JavaCollator.TERTIARY
            CollationStrength.IDENTICAL -> JavaCollator.IDENTICAL
        }
    }
    return object : KCollator {
        override val options: CollatorOptions = options
        override fun compare(a: String, b: String): Int {
            if (a == b) return 0
            return if (options.numeric) {
                naturalCompareWith(a, b) { x, y -> javaCollator.compare(x, y) }
            } else {
                javaCollator.compare(a, b)
            }
        }
    }
}
