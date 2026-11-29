package dev.kcollator

/**
 * Controls how strict string comparison is with respect to accents and letter case.
 */
enum class CollationStrength {
    /**
     * Base letters only: ignores case and accent/diacritic differences (e.g., `a == A == á`).
     */
    PRIMARY,

    /**
     * Base letters and accents/pinyin: case-insensitive, accent-sensitive (e.g., `a == A`, `a != á`).
     * Recommended default for user-facing list sorting.
     */
    SECONDARY,

    /**
     * Base letters, accents, and case: distinguishes uppercase vs. lowercase (e.g., `a != A`).
     */
    TERTIARY,

    /**
     * Full comparison including code-point tie-breaking when all higher levels match.
     */
    IDENTICAL,
}

/**
 * Configuration for [createCollator].
 *
 * @property localeTag BCP-47 language tag (e.g. `"zh-CN"`, `"en-US"`, `"ja-JP"`), or `null` to use
 *   the platform's current default locale.
 * @property numeric When `true`, embedded ASCII digit runs are compared by numeric value rather than
 *   lexicographically (e.g. `"iPhone 2" < "iPhone 10"`, `"第 2 集" < "第 10 集"`).
 * @property strength Comparison strength for accents and case sensitivity.
 */
data class CollatorOptions(
    val localeTag: String? = null,
    val numeric: Boolean = true,
    val strength: CollationStrength = CollationStrength.SECONDARY,
)
