# kcollator

English | [简体中文](README.zh-CN.md)

Zero-dependency locale-aware & natural numeric string collation for **Kotlin Multiplatform**.

`kcollator` bridges each platform's native OS collator directly from `commonMain` — giving you Chinese Pinyin sorting, locale-aware A–Z ordering, and Finder-style natural numbers (`iPhone 2 < iPhone 10`, `第 2 集 < 第 10 集`) without bundling ICU data tables or Pinyin dictionaries.

## Why?

When using Room KMP with `BundledSQLiteDriver`, SQLite only ships with `BINARY`, `NOCASE`, and `RTRIM` — Android's `COLLATE LOCALIZED` is gone, and SQLite does not support natural numeric sorting. `kcollator` fills the missing collation piece in KMP alongside native-delegating formatting libraries.

## Platform Backing

| Target | Native Implementation | Numeric Collation |
| --- | --- | --- |
| **Android (API 24+)** | `android.icu.text.RuleBasedCollator` | Native `setNumericCollation(true)` |
| **Android (API 21–23)** | `java.text.Collator` | Pure-Kotlin overflow-safe segmentation |
| **iOS / macOS (`appleMain`)** | `NSString.localizedStandardCompare` / `NSString.compare` | Native `NSNumericSearch` |
| **JVM / Desktop** | `java.text.Collator` | Pure-Kotlin overflow-safe segmentation |
| **JS / WasmJs** | `Intl.Collator` | Native `{ numeric: true }` |

## Installation

### JitPack

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}

// commonMain dependencies
implementation("com.github.kingwzun:kcollator:0.1.0")
```

### Gradle Composite Build / Local Clone

```kotlin
// settings.gradle.kts
includeBuild("../kcollator")

// commonMain dependencies
implementation("io.github.kingwzun:kcollator")
```

## Quick Start

```kotlin
import dev.kcollator.CollationStrength
import dev.kcollator.CollatorOptions
import dev.kcollator.createCollator
import dev.kcollator.sortedLocalized
import dev.kcollator.sortedLocalizedBy

// 1. Sort strings directly (default: system locale, numeric = true, case-insensitive)
val sortedModels = listOf("iPhone 10", "iPhone 2", "iPhone 1").sortedLocalized()
// -> ["iPhone 1", "iPhone 2", "iPhone 10"]

// 2. Explicit locale (e.g. Chinese Pinyin + natural episode numbers)
val zhOptions = CollatorOptions(localeTag = "zh-CN", numeric = true)
val episodes = listOf("第 10 集", "第 2 集", "第 1 集").sortedLocalized(zhOptions)
// -> ["第 1 集", "第 2 集", "第 10 集"]

// 3. Sort domain objects with NULLS LAST in both ASC and DESC
data class Item(val id: String, val title: String?)
val sortedItems = items.sortedLocalizedBy(options = zhOptions) { it.title }

// 4. Reuse a single KCollator within a custom Comparator / Room ID-First Paging sort
val collator = createCollator(
    localeTag = "zh-CN",
    numeric = true,
    strength = CollationStrength.SECONDARY,
)
```

## Room KMP + Paging 3 Recipe (ID-First Sorting)

To get localized natural sorting on `BundledSQLiteDriver` without schema migrations or loading full rows into memory:

```kotlin
// 1. Query only lightweight sort keys from Room as a Flow
val orderedIdsFlow: Flow<List<String>> = dao.observeSortKeys(collectionId)
    .map { rows ->
        withContext(Dispatchers.Default) {
            val collator = createCollator()
            rows.sortedWith { a, b ->
                if (a.isPinned != b.isPinned) return@sortedWith if (a.isPinned) -1 else 1
                val textA = a.sortText?.trim().orEmpty()
                val textB = b.sortText?.trim().orEmpty()
                if (textA.isEmpty() != textB.isEmpty()) return@sortedWith if (textA.isEmpty()) 1 else -1
                if (textA.isNotEmpty()) {
                    val cmp = collator.compare(textA, textB)
                    if (cmp != 0) return@sortedWith cmp
                }
                b.createdAt.compareTo(a.createdAt)
            }.map { it.id }
        }
    }

// 2. Feed orderedIds into a PagingSource that loads full cards page by page:
//    val byId = dao.getSummariesByIds(pageIds).associateBy { it.id }
//    val orderedPage = pageIds.mapNotNull { byId[it] }
```

## Known Behavior & Boundaries

- **Thread safety**: Underlying platform collators (`android.icu.text.RuleBasedCollator`, `java.text.Collator`) are **not** thread-safe for concurrent `compare()` calls. Instantiate one `KCollator` per sort pass (which `sortedLocalized` and `sortedLocalizedBy` do automatically) instead of storing a shared global singleton.
- **Natural numeric scope**: Natural numeric collation compares contiguous unsigned ASCII integer runs (`0`–`9`), matching Finder / ICU numeric collation (`v1.2 < v1.10`, and 30+ digit serial numbers never overflow). Decimal points and minus signs are treated as standard text/punctuation separators rather than signed floating-point numbers.
- **Cross-OS edge differences**: Android ICU, Apple Foundation, JDK `Collator`, and browser `Intl.Collator` all follow Unicode CLDR rules for primary letter and Pinyin ordering, while minor punctuation or mixed-script tie-breaks may vary slightly across operating systems.

## License

Apache License 2.0 — see [LICENSE](LICENSE).
