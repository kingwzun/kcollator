@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package dev.kcollator

import platform.Foundation.NSCaseInsensitiveSearch
import platform.Foundation.NSDiacriticInsensitiveSearch
import platform.Foundation.NSLocale
import platform.Foundation.NSMakeRange
import platform.Foundation.NSNumericSearch
import platform.Foundation.NSString
import platform.Foundation.NSStringCompareOptions
import platform.Foundation.compare
import platform.Foundation.currentLocale
import platform.Foundation.localizedStandardCompare

@Suppress("CAST_NEVER_SUCCEEDS")
actual fun createCollator(options: CollatorOptions): KCollator {
    if (options.localeTag.isNullOrBlank() && options.numeric && options.strength == CollationStrength.SECONDARY) {
        return object : KCollator {
            override val options: CollatorOptions = options
            override fun compare(a: String, b: String): Int =
                if (a == b) 0 else (a as NSString).localizedStandardCompare(b).toInt()
        }
    }

    val nsLocale = options.localeTag?.takeIf { it.isNotBlank() }
        ?.let { NSLocale(localeIdentifier = it) }
        ?: NSLocale.currentLocale

    var mask: NSStringCompareOptions = 0uL
    if (options.numeric) {
        mask = mask or NSNumericSearch
    }
    when (options.strength) {
        CollationStrength.PRIMARY -> {
            mask = mask or NSCaseInsensitiveSearch or NSDiacriticInsensitiveSearch
        }
        CollationStrength.SECONDARY -> {
            mask = mask or NSCaseInsensitiveSearch
        }
        CollationStrength.TERTIARY, CollationStrength.IDENTICAL -> Unit
    }

    return object : KCollator {
        override val options: CollatorOptions = options
        override fun compare(a: String, b: String): Int {
            if (a == b) return 0
            val nsA = a as NSString
            val cmp = nsA.compare(
                b,
                options = mask,
                range = NSMakeRange(0uL, nsA.length),
                locale = nsLocale,
            ).toInt()
            return if (cmp != 0 || options.strength != CollationStrength.IDENTICAL) {
                cmp
            } else {
                a.compareTo(b)
            }
        }
    }
}
