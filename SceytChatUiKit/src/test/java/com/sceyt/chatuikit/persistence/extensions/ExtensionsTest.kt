package com.sceyt.chatuikit.persistence.extensions

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ExtensionsTest {
    private enum class Sample { First, Second, Third }

    @Test
    fun `or false returns the value when present`() {
        val truthy: Boolean? = true
        val falsy: Boolean? = false

        assertThat(truthy.orFalse()).isTrue()
        assertThat(falsy.orFalse()).isFalse()
    }

    @Test
    fun `or false returns false for null`() {
        val missing: Boolean? = null

        assertThat(missing.orFalse()).isFalse()
    }

    @Test
    fun `string equals ignore null treats null and blank as equal`() {
        val missing: String? = null

        assertThat(missing.equalsIgnoreNull(null)).isTrue()
        assertThat(missing.equalsIgnoreNull("")).isTrue()
        assertThat("".equalsIgnoreNull(null)).isTrue()
        assertThat("  ".equalsIgnoreNull(null)).isTrue()
    }

    @Test
    fun `string equals ignore null trims before comparing`() {
        assertThat(" a ".equalsIgnoreNull("a")).isTrue()
        assertThat("a".equalsIgnoreNull("a ")).isTrue()
        assertThat("a".equalsIgnoreNull("b")).isFalse()
        assertThat("a".equalsIgnoreNull(null)).isFalse()
        assertThat(null.equalsIgnoreNull("a")).isFalse()
    }

    @Test
    fun `list equals ignore null treats null and empty as equal`() {
        val missing: List<Int>? = null

        assertThat(missing.equalsIgnoreNull(null)).isTrue()
        assertThat(missing.equalsIgnoreNull(emptyList())).isTrue()
        assertThat(emptyList<Int>().equalsIgnoreNull(null)).isTrue()
    }

    @Test
    fun `list equals ignore null compares contents`() {
        assertThat(listOf(1, 2).equalsIgnoreNull(listOf(1, 2))).isTrue()
        assertThat(listOf(1, 2).equalsIgnoreNull(listOf(2, 1))).isFalse()
        assertThat(listOf(1).equalsIgnoreNull(null)).isFalse()
        assertThat(null.equalsIgnoreNull(listOf(1))).isFalse()
    }

    @Test
    fun `array equals ignore null treats null and empty as equal`() {
        val missing: Array<Int>? = null

        assertThat(missing.equalsIgnoreNull(null)).isTrue()
        assertThat(missing.equalsIgnoreNull(arrayOf())).isTrue()
        assertThat(arrayOf<Int>().equalsIgnoreNull(null)).isTrue()
    }

    @Test
    fun `array equals ignore null compares contents`() {
        assertThat(arrayOf(1, 2).equalsIgnoreNull(arrayOf(1, 2))).isTrue()
        assertThat(arrayOf(1, 2).equalsIgnoreNull(arrayOf(2, 1))).isFalse()
        assertThat(arrayOf(1).equalsIgnoreNull(null)).isFalse()
    }

    @Test
    fun `to enum maps ordinal to value`() {
        assertThat(0.toEnum<Sample>()).isEqualTo(Sample.First)
        assertThat(2.toEnum<Sample>()).isEqualTo(Sample.Third)
    }

    @Test(expected = ArrayIndexOutOfBoundsException::class)
    fun `to enum fails for an unknown ordinal`() {
        3.toEnum<Sample>()
    }

    @Test
    fun `to array list copies the elements`() {
        val source = listOf(1, 2, 3)
        val copy = source.toArrayList()

        assertThat(copy).containsExactly(1, 2, 3).inOrder()
        copy.add(4)
        assertThat(source).hasSize(3)
    }

    @Test
    fun `remove first if removes only the first match and returns its index`() {
        val items = mutableListOf(1, 2, 3, 2)

        val index = items.removeFirstIf { it == 2 }

        assertThat(index).isEqualTo(1)
        assertThat(items).containsExactly(1, 3, 2).inOrder()
    }

    @Test
    fun `remove first if returns minus one when nothing matches`() {
        val items = mutableListOf(1, 2, 3)

        assertThat(items.removeFirstIf { it == 9 }).isEqualTo(-1)
        assertThat(items).containsExactly(1, 2, 3).inOrder()
    }
}
