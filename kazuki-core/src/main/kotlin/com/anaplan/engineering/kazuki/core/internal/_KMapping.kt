package com.anaplan.engineering.kazuki.core.internal

import com.anaplan.engineering.kazuki.core.*
import kotlinx.collections.immutable.PersistentMap

interface _KMapping<D, R, M : Mapping<D, R>> : Mapping<D, R>, _KRelation<D, R, M> {
    fun construct(baseMap: Map<D, R>): M

    override fun construct(elements: Set<Tuple2<D, R>>): M =
        construct(LinkedHashMap<D, R>().apply {
            elements.forEach {
                if (containsKey(it._1)) {
                    throw PreconditionFailure("${it._1} is already present in mapping domain")
                }
                put(it._1, it._2)
            }
        })

    val baseMap: Map<D, R>

    /*
     * The maplets are a view over baseMap, not a copy: making the set costs nothing, and each maplet is made only as
     * the view is iterated. Iterating, hashing and comparing a mapping all go through elements.
     */
    override val elements: Set<Tuple2<D, R>>
        get() = _MapletView(baseMap)

}

/*
 * Two mappings have the same maplets exactly when their base maps have the same domain, with each element mapped to the
 * same value. Comparing the maps looks each key up once, where comparing elements makes a tuple for every maplet and
 * then looks that up.
 *
 * The equals of two persistent maps cannot be relied on to say so: it compares their tries, and the shape of a trie
 * depends on how the map was made. A mapping with an element removed from it can have a different trie from one made
 * with the same maplets directly, and equals then reports them unequal. So when the maps are not equal by equals, which
 * is still right whenever it says they are, each key of one is looked up in the other.
 *
 * A set or relation that is not a mapping has no base map, so it is still compared by its maplets. A mapping hashes its
 * maplets, as a relation and a generated mapping type do, so that mappings equal here also have equal hash codes.
 */
fun _KMapping<*, *, *>.equalMaplets(other: Set<*>) =
    if (other is _KMapping<*, *, *>) sameEntries(baseMap, other.baseMap) else elements == other

private fun sameEntries(a: Map<*, *>, b: Map<*, *>) =
    a == b || (a.size == b.size && b.all { (k, v) -> a.containsKey(k) && (a as Map<Any?, Any?>)[k] == v })

/*
 * A read-only set of the maplets in baseMap. It is not a Kazuki object, so it can be the state of a Kazuki set.
 */
internal class _MapletView<D, R>(private val baseMap: Map<D, R>) : AbstractSet<Tuple2<D, R>>() {

    override val size get() = baseMap.size

    override fun isEmpty() = baseMap.isEmpty()

    override fun contains(element: Tuple2<D, R>) =
        baseMap.containsKey(element._1) && baseMap[element._1] == element._2

    override fun iterator(): Iterator<Tuple2<D, R>> = baseMap.entries.iterator().let { entries ->
        object : Iterator<Tuple2<D, R>> {
            override fun hasNext() = entries.hasNext()
            override fun next() = entries.next().let { (k, v) -> mk_(k, v) }
        }
    }
}


interface _KInjectiveMapping<D, R, M : InjectiveMapping<D, R>> : InjectiveMapping<D, R>, _KMapping<D, R, M> {

    override fun construct(elements: Set<Tuple2<D, R>>): M =
        construct(LinkedHashMap<D, R>().apply {
            elements.forEach {
                if (containsKey(it._1)) {
                    throw PreconditionFailure("${it._1} is already present in mapping domain")
                }
                if (containsValue(it._2)) {
                    throw PreconditionFailure("${it._2} is already present in mapping range")
                }
                put(it._1, it._2)
            }
        })

}

// TODO - generate impls for consistency
internal class __KMapping<D, R> private constructor(override val baseMap: PersistentMap<D, R>, unit: Unit) :
    _KMapping<D, R, Mapping<D, R>>,
    _KSet<Tuple2<D, R>, Mapping<D, R>> {

    constructor(baseMap: Map<D, R>) : this(baseMap.toKMapState(), Unit)

    init {
        assert(baseMap !is _KazukiObject) {
            "Internal state should not be a Kazuki-generated object"
        }
    }

    override fun pretty() = "{${
        elements.joinToString(", ") {
            "${it._1.prettyOrDefault()} ↦ ${it._2.prettyOrDefault()}"
        }
    }}"

    override fun construct(elements: Set<Tuple2<D, R>>) = super.construct(elements)

    override val elements: Set<Tuple2<D, R>> get() = super.elements

    override val comparableWith = Set::class

    override fun construct(baseMap: Map<D, R>) = __KMapping(baseMap)


    override fun get(d: D) = if (baseMap.containsKey(d)) baseMap.getValue(d) else throw PreconditionFailure("$d not in mapping domain")

    override fun contains(element: Tuple2<D, R>) = baseMap.containsKey(element._1) && baseMap[element._1] == element._2

    override fun containsAll(elements: Collection<Tuple2<D, R>>) = forall(elements) { contains(it) }

    override val dom by lazy { as_Set(baseMap.keys) }

    override val rng by lazy { as_Set(baseMap.values) }

    override val size by baseMap::size

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Set<*> || !isComparableWith(other)) return false
        return equalMaplets(other)
    }

    override fun hashCode() = hash

    private val hash by lazy { elements.hashCode() }

    override fun isEmpty() = baseMap.isEmpty()

    override fun iterator() = elements.iterator()

    override fun toString() = "map$baseMap"
}

internal class __KInjectiveMapping<D, R> private constructor(
    override val baseMap: PersistentMap<D, R>,
    unit: Unit,
) :
    InjectiveMapping<D, R>,
    _KInjectiveMapping<D, R, InjectiveMapping<D, R>>,
    _KSet<Tuple2<D, R>, InjectiveMapping<D, R>> {

    constructor(baseMap: Map<D, R>) : this(baseMap.toKMapState(), Unit)

    init {
        assert(baseMap !is _KazukiObject) {
            "Internal state should not be a Kazuki-generated object"
        }
    }

    override fun pretty() = "{${
        elements.joinToString(", ") {
            "${it._1.prettyOrDefault()} ↔ ${it._2.prettyOrDefault()}"
        }
    }}"

    override fun construct(elements: Set<Tuple2<D, R>>) = super.construct(elements)

    override val elements: Set<Tuple2<D, R>> get() = super.elements

    protected fun isValid(): Boolean = noDuplicatesInRange()

    override val comparableWith = Set::class

    override fun construct(baseMap: Map<D, R>) = __KInjectiveMapping(baseMap)

    override fun get(d: D) = if (baseMap.containsKey(d)) baseMap.getValue(d) else throw PreconditionFailure("$d not in mapping domain")

    override fun contains(element: Tuple2<D, R>) = baseMap.containsKey(element._1) && baseMap[element._1] == element._2

    override fun containsAll(elements: Collection<Tuple2<D, R>>) = forall(elements) { contains(it) }

    override val inverse by lazy { as_Mapping(elements.map { (d, r) -> mk_(r, d) }) }

    override val dom by lazy { as_Set(baseMap.keys) }

    override val rng by lazy { as_Set(baseMap.values) }

    override val size by baseMap::size

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Set<*> || !isComparableWith(other)) return false
        return equalMaplets(other)
    }

    override fun hashCode() = hash

    private val hash by lazy { elements.hashCode() }

    override fun isEmpty() = baseMap.isEmpty()

    override fun iterator() = elements.iterator()

    override fun toString() = "map$baseMap"

    init {
        if (!isValid()) {
            throw InvariantFailure()
        }
    }
}

internal class __KInjectiveMapping1<D, R> private constructor(
    override val baseMap: PersistentMap<D, R>,
    unit: Unit,
) :
    InjectiveMapping1<D, R>,
    _KInjectiveMapping<D, R, InjectiveMapping1<D, R>>,
    _KSet<Tuple2<D, R>, InjectiveMapping1<D, R>> {

    constructor(baseMap: Map<D, R>) : this(baseMap.toKMapState(), Unit)

    init {
        assert(baseMap !is _KazukiObject) {
            "Internal state should not be a Kazuki-generated object"
        }
    }

    override fun pretty() = super<_KInjectiveMapping>.pretty()

    override fun construct(elements: Set<Tuple2<D, R>>) = super.construct(elements)

    override val elements: Set<Tuple2<D, R>> get() = super.elements

    protected fun isValid(): Boolean = noDuplicatesInRange() && atLeastOneElement()

    override val comparableWith = Set::class

    override fun construct(baseMap: Map<D, R>) = __KInjectiveMapping1(baseMap)

    override fun get(d: D) = if (baseMap.containsKey(d)) baseMap.getValue(d) else throw PreconditionFailure("$d not in mapping domain")

    override fun contains(element: Tuple2<D, R>) = baseMap.containsKey(element._1) && baseMap[element._1] == element._2

    override fun containsAll(elements: Collection<Tuple2<D, R>>) = forall(elements) { contains(it) }

    override val inverse by lazy { as_Mapping(elements.map { (d, r) -> mk_(r, d) }) }

    override val card: nat1 by lazy { baseMap.size.toNat1() }

    override val dom by lazy { as_Set1(baseMap.keys) }

    override val rng by lazy { as_Set1(baseMap.values) }

    override val size by baseMap::size

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Set<*> || !isComparableWith(other)) return false
        return equalMaplets(other)
    }

    override fun hashCode() = hash

    private val hash by lazy { elements.hashCode() }

    override fun isEmpty() = baseMap.isEmpty()

    override fun iterator() = elements.iterator()

    override fun toString() = "map$baseMap"

    init {
        if (!isValid()) {
            throw InvariantFailure()
        }
    }

}

internal class __KMapping1<D, R> private constructor(override val baseMap: PersistentMap<D, R>, unit: Unit) :
    Mapping1<D, R>,
    _KMapping<D, R, Mapping1<D, R>>, _KSet<Tuple2<D, R>, Mapping1<D, R>> {

    constructor(baseMap: Map<D, R>) : this(baseMap.toKMapState(), Unit)

    init {
        assert(baseMap !is _KazukiObject) {
            "Internal state should not be a Kazuki-generated object"
        }
    }

    override fun pretty() = super<_KMapping>.pretty()

    override fun construct(elements: Set<Tuple2<D, R>>) = super.construct(elements)

    override val elements: Set<Tuple2<D, R>> get() = super.elements

    protected fun isValid(): Boolean = atLeastOneElement()

    override val comparableWith = Set::class

    override fun get(d: D) = if (baseMap.containsKey(d)) baseMap.getValue(d) else throw PreconditionFailure("$d not in mapping domain")

    override fun construct(baseMap: Map<D, R>) = __KMapping1(baseMap)

    override val card: nat1 by lazy { baseMap.size.toNat1() }

    override val dom by lazy { as_Set1(baseMap.keys) }

    override val rng by lazy { as_Set1(baseMap.values) }

    override val size by baseMap::size

    override fun contains(element: Tuple2<D, R>) = baseMap.containsKey(element._1) && baseMap[element._1] == element._2

    override fun containsAll(elements: Collection<Tuple2<D, R>>) = forall(elements) { contains(it) }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Set<*> || !isComparableWith(other)) return false
        return equalMaplets(other)
    }

    override fun hashCode() = hash

    private val hash by lazy { elements.hashCode() }

    override fun isEmpty() = baseMap.isEmpty()

    override fun iterator() = elements.iterator()

    override fun toString() = "map1$baseMap"

    init {
        if (!isValid()) {
            throw InvariantFailure()
        }
    }
}

internal fun <D, R, T : Mapping<D, R>> T.transformMapping(fn: (_KMapping<D, R, T>) -> Map<D, R>): T {
    val kMap = this as? _KMapping<D, R, T> ?: throw PreconditionFailure("Mapping was implemented outside Kazuki")
    val base = fn(kMap)
    if (kMap is Mapping1<*, *> && base.isEmpty()) {
        throw PreconditionFailure("Cannot create Mapping1 without elements")
    }
    return kMap.construct(base)
}