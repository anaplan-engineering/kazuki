package com.anaplan.engineering.kazuki.core.internal

import com.anaplan.engineering.kazuki.core.*
import kotlinx.collections.immutable.PersistentSet
import kotlin.reflect.KClass

interface _KSet<T, S : Set<T>> : Set<T>, _KazukiObject {
    fun construct(elements: Set<T>): S

    val elements: Set<T>

    val comparableWith: KClass<*>

}

/*
 * Whether other may be equal to this set. A set type with a comparable type limit or a comparable property is only equal
 * to sets of that type. The generated equals checks this for both operands, so equals of a raw set must check it for the
 * other operand, or equality would depend on which comes first. A set from outside Kazuki has no such limit.
 */
internal fun _KSet<*, *>.isComparableWith(other: Set<*>) =
    other !is _KSet<*, *> || other.comparableWith.java.isInstance(this)

// TODO - generate impls
internal class __KSet<T> private constructor(override val elements: PersistentSet<T>, unit: Unit) :
    Set<T> by elements, _KSet<T, Set<T>> {

    constructor(elements: Iterable<T>) : this(elements.toKSetState(), Unit)

    init {
        assert(elements !is _KazukiObject) {
            "Internal state should not be a Kazuki-generated object"
        }
    }

    override fun construct(elements: Set<T>) = __KSet(elements)

    override val comparableWith = Set::class

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Set<*> || !isComparableWith(other)) return false
        return elements == other
    }

    override fun hashCode(): Int {
        return elements.hashCode()
    }

    override fun toString() = "set$elements"

    override fun pretty() = "{${elements.joinToString(", ") { it.prettyOrDefault() }}}"
}

internal class __KSet1<T> private constructor(override val elements: PersistentSet<T>, unit: Unit) :
    _KSet<T, Set<T>>,
    Set1<T>,
    Set<T> by elements {

    constructor(elements: Iterable<T>) : this(elements.toKSetState(), Unit)

    init {
        assert(elements !is _KazukiObject) {
            "Internal state should not be a Kazuki-generated object"
        }
        if (!isValid()) {
            throw InvariantFailure()
        }
    }

    override val comparableWith = Set::class

    override fun construct(elements: Set<T>) = __KSet1(elements)

    protected fun isValid(): Boolean = atLeastOneElement()
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Set<*> || !isComparableWith(other)) return false
        return elements == other
    }

    override fun hashCode(): Int {
        return elements.hashCode()
    }

    override fun pretty() = "{${elements.joinToString(", ") { it.prettyOrDefault() }}}"

    override fun toString() = "set1$elements"
}

internal fun <T, S : Set<T>> S.transformSet(fn: (_KSet<T, S>) -> Collection<T>): S {
    val kSet = this as? _KSet<T, S> ?: throw PreconditionFailure("Set ${this::class} was implemented outside Kazuki")
    /*
     * fn already makes a new collection. When that is a set it becomes the new state as it is: copying it again would
     * change nothing. A Kazuki set is still copied, as Kazuki objects are never the state of another.
     */
    val elements = fn(kSet).let { if (it is Set<T> && it !is _KazukiObject) it else it.toSet() }
    if (kSet is Set1<*> && elements.isEmpty()) {
        throw PreconditionFailure("Cannot create set1 without elements")
    }
    return kSet.construct(elements)
}