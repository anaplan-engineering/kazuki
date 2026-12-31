package com.anaplan.engineering.kazuki.core.internal

import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.mutate
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toPersistentMap
import kotlinx.collections.immutable.toPersistentSet

/*
 * The state of every Kazuki set and mapping is a persistent collection. A change makes a new collection that shares
 * almost all of its structure with the old one, so changing one element costs O(log n) rather than a copy.
 *
 * The ordered persistent collections keep insertion order, as the LinkedHashMap behind a mapping did. This is the one
 * place that chooses them: the unordered persistentHashSet and persistentHashMap are faster, if nothing comes to
 * depend on order.
 *
 * A collection that is already persistent is used as it is. A Kazuki set gives its own state, which is copied only if
 * it is not persistent.
 */
@Suppress("UNCHECKED_CAST")
internal fun <T> Iterable<T>.toKSetState(): PersistentSet<T> =
    when (this) {
        is PersistentSet<T> -> this
        is _KSet<*, *> -> (elements as Set<T>).toPersistentSet()
        else -> toPersistentSet()
    }

internal fun <K, V> Map<K, V>.toKMapState(): PersistentMap<K, V> =
    this as? PersistentMap<K, V> ?: toPersistentMap()

/*
 * The elements that pass retain, as the state of a new set. Only those elements are hashed and added.
 */
internal inline fun <T> Iterable<T>.filterToKSetState(retain: (T) -> Boolean): PersistentSet<T> =
    persistentSetOf<T>().mutate { s -> forEach { if (retain(it)) s.add(it) } }
