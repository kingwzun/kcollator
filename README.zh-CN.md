# kcollator

[English](README.md) | 简体中文

面向 **Kotlin Multiplatform** 的零依赖本地化与自然数字序字符串排序库。

`kcollator` 直接在 `commonMain` 桥接各端操作系统内置的排序引擎，不打包任何 ICU 词库或拼音字典，即可开箱支持中文拼音排序、多语言 A–Z 排序以及 Finder 风格的自然数字序（`iPhone 2 < iPhone 10`、`第 2 集 < 第 10 集`）。

## 为什么要写这个库？

在 Room KMP 中使用 `BundledSQLiteDriver` 时，官方打包的 SQLite 只内置 `BINARY`、`NOCASE` 和 `RTRIM` 三种排序规则，Android 原生 SQLite 的 `COLLATE LOCALIZED` 不再可用，且 SQLite 本身不支持自然数字序。`kcollator` 补齐了 KMP 生态里缺失的本地化字符串排序（Collator）能力。

## 各平台底层实现

| 目标平台 | 原生实现 | 自然数字序 |
| --- | --- | --- |
| **Android (API 24+)** | `android.icu.text.RuleBasedCollator` | 原生 `setNumericCollation(true)` |
| **Android (API 21–23)** | `java.text.Collator` | 纯 Kotlin 防溢出数字分段比较 |
| **iOS / macOS (`appleMain`)** | `NSString.localizedStandardCompare` / `NSString.compare` | 原生 `NSNumericSearch` |
| **JVM / Desktop** | `java.text.Collator` | 纯 Kotlin 防溢出数字分段比较 |
| **JS / WasmJs** | `Intl.Collator` | 原生 `{ numeric: true }` |

## 安装引入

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

### Gradle Composite Build / 本地源码引入

```kotlin
// settings.gradle.kts
includeBuild("../kcollator")

// commonMain dependencies
implementation("io.github.kingwzun:kcollator")
```

## 快速上手

```kotlin
import dev.kcollator.CollationStrength
import dev.kcollator.CollatorOptions
import dev.kcollator.createCollator
import dev.kcollator.sortedLocalized
import dev.kcollator.sortedLocalizedBy

// 1. 直接对字符串列表排序（默认跟随系统语言、开启自然数字序、忽略大小写）
val sortedModels = listOf("iPhone 10", "iPhone 2", "iPhone 1").sortedLocalized()
// -> ["iPhone 1", "iPhone 2", "iPhone 10"]

// 2. 显式指定语言标签（例如中文拼音 + 自然集数）
val zhOptions = CollatorOptions(localeTag = "zh-CN", numeric = true)
val episodes = listOf("第 10 集", "第 2 集", "第 1 集").sortedLocalized(zhOptions)
// -> ["第 1 集", "第 2 集", "第 10 集"]

// 3. 对业务对象按字段排序（升序和降序均保持空值沉底 NULLS LAST）
data class Item(val id: String, val title: String?)
val sortedItems = items.sortedLocalizedBy(options = zhOptions) { it.title }

// 4. 在自定义 Comparator 或 Room ID-First 分页排序中复用单个 KCollator
val collator = createCollator(
    localeTag = "zh-CN",
    numeric = true,
    strength = CollationStrength.SECONDARY,
)
```

## Room KMP + Paging 3 接入示例（ID-First 排序）

在不改表结构、也不把整表大对象一次读进内存的前提下，在 `BundledSQLiteDriver` 上实现中文拼音与自然数字序分页：

```kotlin
// 1. 先从 Room 监听只含排序必需列的轻量键行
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

// 2. 将 orderedIds 交给自定义 PagingSource，按页回表并按 pageIds 重排：
//    val byId = dao.getSummariesByIds(pageIds).associateBy { it.id }
//    val orderedPage = pageIds.mapNotNull { byId[it] }
```

## 已知行为与使用边界

- **线程安全**：底层平台排序器（如 Android `android.icu.text.RuleBasedCollator`、JVM `java.text.Collator`）在多线程并发调用 `compare()` 时**不是线程安全的**。请按单次排序创建并复用一个 `KCollator` 实例（`sortedLocalized` 和 `sortedLocalizedBy` 已自动按此处理），不要将其缓存为跨线程共享的全局单例。
- **自然数字序范围**：自然数字比较针对连续的无符号 ASCII 整数段（`0`–`9`），与 Finder / ICU 的数字序行为一致（如 `v1.2 < v1.10`，且支持 30 位以上超长编号不溢出）；小数点与负号按普通标点字符处理，不会解析为带符号浮点数。
- **跨系统细节差异**：Android ICU、Apple Foundation、JDK `Collator` 与浏览器 `Intl.Collator` 均遵循 Unicode CLDR 规范，中文拼音与英文主序一致，但在标点符号、Emoji 与中英文混排时的次级优先级上，不同系统之间可能存在细微差异。

## 开源协议

Apache License 2.0，详见 [LICENSE](LICENSE)。
