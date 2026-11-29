package dev.kcollator

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KCollatorTest {

    @Test
    fun `natural numeric ordering sorts embedded integers numerically`() {
        val input = listOf("iPhone 10", "iPhone 2", "iPhone 1", "iPhone 20", "iPhone 3")
        assertEquals(
            listOf("iPhone 1", "iPhone 2", "iPhone 3", "iPhone 10", "iPhone 20"),
            input.sortedLocalized(CollatorOptions(localeTag = "en-US", numeric = true)),
        )
    }

    @Test
    fun `numeric false falls back to lexicographical digit ordering`() {
        val input = listOf("Item 10", "Item 2", "Item 1")
        assertEquals(
            listOf("Item 1", "Item 10", "Item 2"),
            input.sortedLocalized(CollatorOptions(localeTag = "en-US", numeric = false)),
        )
    }

    @Test
    fun `huge serial numbers do not overflow`() {
        val collator = createCollator(localeTag = "en-US", numeric = true)
        val a = "SN-999999999999999999999999999999"
        val b = "SN-1000000000000000000000000000000"
        assertTrue(collator.compare(a, b) < 0)
    }

    @Test
    fun `Chinese zh-CN sorts by pinyin and episode numbers`() {
        val options = CollatorOptions(localeTag = "zh-CN", numeric = true)

        // 阿(a) < 芭(b) < 苹(p) < 香(x)
        val fruits = listOf("香蕉", "苹果", "阿克苏", "芭乐")
        assertEquals(
            listOf("阿克苏", "芭乐", "苹果", "香蕉"),
            fruits.sortedLocalized(options),
        )

        val episodes = listOf("第 10 集", "第 2 集", "第 100 集", "第 1 集")
        assertEquals(
            listOf("第 1 集", "第 2 集", "第 10 集", "第 100 集"),
            episodes.sortedLocalized(options),
        )
    }

    @Test
    fun `strength controls case and accent sensitivity`() {
        val secondary = createCollator(localeTag = "en-US", strength = CollationStrength.SECONDARY)
        assertEquals(0, secondary.compare("sony", "SONY"))

        val tertiary = createCollator(localeTag = "en-US", strength = CollationStrength.TERTIARY)
        assertTrue(tertiary.compare("sony", "SONY") != 0)

        val primary = createCollator(localeTag = "fr-FR", strength = CollationStrength.PRIMARY)
        assertEquals(0, primary.compare("cafe", "Café"))
    }

    @Test
    fun `sortedLocalizedBy keeps null and blank keys last in both directions`() {
        data class Item(val name: String?)

        val items = listOf(Item(null), Item("  "), Item("Model 10"), Item("Model 2"), Item("Model 1"))
        val options = CollatorOptions(localeTag = "en-US", numeric = true)

        val asc = items.sortedLocalizedBy(options = options) { it.name }.map { it.name?.trim().orEmpty() }
        assertEquals(listOf("Model 1", "Model 2", "Model 10", "", ""), asc)

        val desc = items.sortedLocalizedByDescending(options = options) { it.name }.map { it.name?.trim().orEmpty() }
        assertEquals(listOf("Model 10", "Model 2", "Model 1", "", ""), desc)
    }

    @Test
    fun `leading zeros remain ordered consistently`() {
        val collator = createCollator(localeTag = "en-US", numeric = true)
        // Native ICU / Intl.Collator / Foundation may treat "2" and "02" as numerically equal (0)
        // under SECONDARY strength, while always ordering both strictly before "10".
        assertTrue(collator.compare("Model 2", "Model 02") <= 0)
        assertTrue(collator.compare("Model 02", "Model 10") < 0)

        // Pure-Kotlin naturalCompareWith breaks equal-value leading-zero ties by length.
        val pureNatural = Comparator<String> { a, b ->
            naturalCompareWith(a, b) { x, y -> x.lowercase().compareTo(y.lowercase()) }
        }
        assertTrue(pureNatural.compare("Model 2", "Model 02") < 0)
        assertTrue(pureNatural.compare("Model 02", "Model 10") < 0)
    }
}
