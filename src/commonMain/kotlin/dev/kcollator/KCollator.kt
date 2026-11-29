package dev.kcollator

/**
 * Cross-platform locale-aware string comparator with optional natural numeric ordering.
 *
 * **Thread safety**: Underlying platform collators (such as Android ICU `RuleBasedCollator` and
 * JDK `java.text.Collator`) are not safe for concurrent `compare` calls across threads. Create one
 * instance per sort operation and reuse it within that single pass rather than sharing a global
 * singleton across threads.
 */
interface KCollator : Comparator<String> {
    val options: CollatorOptions
    override fun compare(a: String, b: String): Int
}

/**
 * Creates a platform-native [KCollator] for the given [options].
 *
 * Delegates directly to each OS's built-in collation engine with zero third-party dependencies:
 * - **Android (API 24+)**: `android.icu.text.RuleBasedCollator` (`setNumericCollation`)
 * - **Apple (iOS / macOS)**: Foundation `NSString.localizedStandardCompare` / `NSString.compare`
 * - **JVM / Desktop**: `java.text.Collator` + overflow-safe natural numeric segmentation
 * - **JS / WasmJs**: native `Intl.Collator` (`numeric: true`) with pure-Kotlin fallback
 */
expect fun createCollator(options: CollatorOptions = CollatorOptions()): KCollator

/**
 * Convenience overload for [createCollator].
 */
fun createCollator(
    localeTag: String? = null,
    numeric: Boolean = true,
    strength: CollationStrength = CollationStrength.SECONDARY,
): KCollator = createCollator(
    CollatorOptions(
        localeTag = localeTag,
        numeric = numeric,
        strength = strength,
    )
)

/**
 * Compares two strings using a newly created [KCollator].
 * For sorting collections, prefer [sortedLocalized] or [sortedLocalizedBy] so the collator is
 * instantiated once per pass.
 */
fun String.compareLocalizedTo(
    other: String,
    options: CollatorOptions = CollatorOptions(),
): Int = createCollator(options).compare(this, other)
