package com.anaplan.engineering.kazuki.core.test.semantics

import com.anaplan.engineering.kazuki.core.*
import com.anaplan.engineering.kazuki.core.BoundedSequence1_Module.mk_BoundedSequence1
import com.anaplan.engineering.kazuki.core.BoundedSequence_Module.mk_BoundedSequence
import com.anaplan.engineering.kazuki.core.Sequence1Extension_Module.mk_Sequence1Extension
import com.anaplan.engineering.kazuki.core.SequenceExtension_Module.mk_SequenceExtension
import org.junit.runner.RunWith
import org.junit.runners.Parameterized
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The sequence operators, by their definitions, for every short sequence over a small alphabet and every kind of
 * sequence. Indices start at 1, as in VDM.
 */
@RunWith(Parameterized::class)
class TestSequenceSemantics(
    @Suppress("unused") private val name: String,
    private val allowsEmpty: Boolean,
    private val create: (List<Int>) -> Sequence<Int>
) {

    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun creators(): List<Array<Any>> = listOf(
            creator("Sequence", true) { mk_Seq(*it.toTypedArray()) },
            creator("as_Seq", true) { as_Seq(it) },
            creator("Sequence1", false) { mk_Seq1(*it.toTypedArray()) },
            creator("as_Seq1", false) { as_Seq1(it) },
            creator("SequenceExtension", true) { mk_SequenceExtension(*it.toTypedArray()) },
            creator("Sequence1Extension", false) { mk_Sequence1Extension(*it.toTypedArray()) },
            creator("BoundedSequence", true) { mk_BoundedSequence(*it.toIntArray()) },
            creator("BoundedSequence1", false) { mk_BoundedSequence1(*it.toIntArray()) },
        )

        private fun creator(name: String, allowsEmpty: Boolean, fn: (List<Int>) -> Sequence<Int>) =
            arrayOf<Any>(name, allowsEmpty, fn)

        private val alphabet = listOf(1, 2, 3)
        private val all = listsOver(alphabet, 3)
    }

    private val models = all.filter { allowsEmpty || it.isNotEmpty() }

    /** Every pair of a sequence of this kind and a right operand, tried as a raw sequence and as this kind. */
    private fun forPairs(fn: (List<Int>, List<Int>, Sequence<Int>, Sequence<Int>) -> Unit) =
        models.forEach { a ->
            all.forEach { b ->
                fn(a, b, create(a), as_Seq(b))
                if (b in models) fn(a, b, create(a), create(b))
            }
        }

    private fun assertKeepsType(expected: List<Int>, left: Sequence<Int>, op: () -> Sequence<Int>) {
        if (expected.isEmpty() && !allowsEmpty) {
            isRefused("$left") { op() }
        } else {
            val result = op()
            assertEquals(expected, result.toList(), "$left")
            assertEquals(left::class, result::class)
        }
    }

    @Test
    fun emptySequence() {
        if (allowsEmpty) assertEquals(0uL, create(emptyList()).len) else isRefused { create(emptyList()) }
    }

    @Test
    fun lengthElementsAndIndices() = models.forEach { a ->
        val s = create(a)
        assertEquals(a.size.toULong(), s.len)
        assertElements(a.distinct(), s.elems)
        assertElements(a.indices.map { (it + 1).toULong() }, s.inds)
        assertEquals(a.mapIndexed { i, e -> mk_((i + 1).toULong(), e) }, s.tuples.toList())
        alphabet.forEach { assertEquals(a.contains(it), it in s) }
    }

    @Test
    fun application() = models.forEach { a ->
        val s = create(a)
        a.forEachIndexed { i, e -> assertEquals(e, s[(i + 1).toULong()]) }
        isRefused { s[0uL] }
        isRefused { s[s.len + 1uL] }
    }

    @Test
    fun orderAndRepetitionMatterForEquality() = forPairs { a, b, s, t ->
        assertEquals(a == b, s == t)
        assertEquals(a == b, t == s)
        assertEquals(a != b, s != t)
        if (a == b) assertEquals(s.hashCode(), t.hashCode())
    }

    @Test
    fun sequencesAreNotSets() = models.forEach { a ->
        assertEquals(false, create(a).equals(as_Set(a)))
        assertEquals(false, as_Set(a).equals(create(a)))
    }

    @Test
    fun headTailAndLast() = models.forEach { a ->
        val s = create(a)
        if (a.isEmpty()) {
            isRefused { s.head() }
            isRefused { s.first() }
            isRefused { s.last() }
            assertEquals(null, s.lastOrNull())
            assertEquals(7, s.firstOr(7))
        } else {
            assertEquals(a.first(), s.head())
            assertEquals(a.first(), s.first())
            assertEquals(a.first(), s.firstOr(7))
            assertEquals(a.last(), s.last())
            assertEquals(a.last(), s.lastOrNull())
        }
        if (a.size > 1) {
            assertKeepsType(a.drop(1), s) { s.tail() }
            assertEquals(s, as_Seq(listOf(s.head())) cat s.tail())
        }
        if (a.size == 1) assertEquals(a[0], s.single()) else isRefused { s.single() }
    }

    @Test
    fun concatenation() = forPairs { a, b, s, t ->
        assertKeepsType(a + b, s) { s cat t }
        assertKeepsType(a + b, s) { s + t }
        assertEquals(s.len + t.len, (s cat t).len)
        assertEquals(s.elems union t.elems, (s cat t).elems)
        assertEquals(a + b, conc(mk_Seq(s, t)).toList())
        assertEquals(a + b, dcat(mk_Seq1(s, t)).toList())
        assertEquals((s cat t).reverse(), as_Seq(t).reverse() cat as_Seq(s).reverse())
    }

    @Test
    fun appendAndReverse() = models.forEach { a ->
        val s = create(a)
        assertKeepsType(a + listOf(2), s) { s + 2 }
        assertKeepsType(a.reversed(), s) { s.reverse() }
        assertEquals(s, s.reverse().reverse())
    }

    /** VDM's s(i, ..., j) is [s(k) | k in set inds s & i <= k and k <= j] for any integers i and j. */
    @Test
    fun subsequence() = models.forEach { a ->
        val s = create(a)
        for (i in -1..5) for (j in -1..5) {
            assertKeepsType(a.filterIndexed { k, _ -> k + 1 in i..j }, s) { s.subsequence(i.toLong(), j.toLong()) }
        }
    }

    @Test
    fun takeAndDrop() = models.forEach { a ->
        val s = create(a)
        for (n in 0..4) {
            assertKeepsType(a.filterIndexed { k, _ -> k < n }, s) { s.take(n.toULong()) }
            assertKeepsType(a.filterIndexed { k, _ -> k >= n }, s) { s.drop(n.toULong()) }
        }
    }

    /** VDM's s ++ m, for every mapping from indices, including those outside the sequence. */
    @Test
    fun modification() = models.forEach { a ->
        val s = create(a)
        partialFunctions(listOf(0uL, 1uL, 2uL, 3uL, 4uL), listOf(8)).forEach { m ->
            val mapping = as_Mapping(m.maplets())
            if (m.keys.all { it >= 1uL && it <= s.len }) {
                assertKeepsType(a.mapIndexed { k, e -> m[(k + 1).toULong()] ?: e }, s) { s * mapping }
            } else {
                isRefused { s * mapping }
            }
        }
    }

    @Test
    fun insertion() = models.forEach { a ->
        val s = create(a)
        for (i in 1..a.size + 1) {
            assertKeepsType(a.take(i - 1) + listOf(8) + a.drop(i - 1), s) { s.insert(8, i.toULong()) }
            val t = create(listOf(8, 9))
            assertKeepsType(a.take(i - 1) + listOf(8, 9) + a.drop(i - 1), s) { s.insert(t, i.toULong()) }
        }
        isRefused { s.insert(8, 0uL) }
        isRefused { s.insert(8, s.len + 2uL) }
    }

    /** A sequence is restricted as the mapping from its indices, and the elements that are left close up. */
    @Test
    fun restrictionAndSubtraction() = models.forEach { a ->
        val s = create(a)
        subsetsOf(listOf(1, 2, 3)).forEach { r ->
            val indices = as_Set(r.map { it.toULong() })
            val elements = as_Set(r)
            assertKeepsType(a.filterIndexed { k, _ -> k + 1 in r }, s) { s drt indices }
            assertKeepsType(a.filterIndexed { k, _ -> k + 1 !in r }, s) { s dsub indices }
            assertKeepsType(a.filter { it in r }, s) { s rrt elements }
            assertKeepsType(a.filter { it !in r }, s) { s rsub elements }
        }
    }

    @Test
    fun filterTransformAndReplace() = models.forEach { a ->
        val s = create(a)
        assertKeepsType(a.filter { it != 2 }, s) { s.filter { it != 2 } }
        assertEquals(a.filter { it != 2 }, s.filter(retainType = false) { it != 2 }.toList())
        // unlike a set, a sequence keeps the repetitions made by a function that is not injective
        assertKeepsType(a.map { it % 2 }, s) { s.transform { it % 2 } }
        assertKeepsType(a.map { if (it == 2) 5 else it }, s) { s.replace(2, 5) }
        assertEquals(a.map { it % 2 }, seq(s) { it % 2 }.toList())
        assertEquals(a.filter { it > 1 }.map { it * 10 }, seq(s, filter = { it > 1 }) { it * 10 }.toList())
        assertEquals(a.count { it == 2 }.toULong(), s.count { it == 2 })
    }

    @Test
    fun indexOfElement() = models.forEach { a ->
        val s = create(a)
        alphabet.forEach { e ->
            if (e in a) {
                assertEquals((1..a.size).first { a[it - 1] == e }.toULong(), s.indexOf(e))
                assertEquals((1..a.size).last { a[it - 1] == e }.toULong(), s.lastIndexOf(e))
            } else {
                isRefused { s.indexOf(e) }
                isRefused { s.lastIndexOf(e) }
            }
        }
    }

    /** s subseq t when there are p and q with t = p ^ s ^ q, and indexOf is the least index where s starts. */
    @Test
    fun containedSequence() = forPairs { a, b, s, t ->
        fun starts(part: List<Int>, whole: List<Int>) =
            (0..whole.size - part.size).filter { whole.drop(it).take(part.size) == part }
        assertEquals(starts(a, b).isNotEmpty(), s subseq t, "$s subseq $t")
        val found = starts(a, b)
        if (a.isNotEmpty()) {
            if (found.isEmpty()) isRefused { t.indexOf(s) } else assertEquals((found[0] + 1).toULong(), t.indexOf(s))
        }
    }

    @Test
    fun operandsAreUnchanged() = forPairs { a, b, s, t ->
        s cat t
        s.reverse()
        s.insert(8, 1uL)
        assertEquals(a, s.toList())
        assertEquals(b, t.toList())
    }

    @Test
    fun tailOfASequence1MayBeEmpty() {
        assertEquals(mk_Seq(), mk_Seq1(1).tail())
        assertEquals(mk_Seq(), mk_Sequence1Extension(1).tail())
        assertEquals(mk_Seq(), mk_BoundedSequence1(1).tail())
    }

    @Test
    fun foldIsFromTheLeft() {
        assertEquals("abc", mk_Seq1("a", "b", "c").fold1 { x, y -> x + y })
        assertEquals(5, mk_BoundedSequence1(9, 3, 1).fold1 { x, y -> x - y })
    }
}
