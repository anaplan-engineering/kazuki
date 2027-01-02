package com.anaplan.engineering.kazuki.core

/*
 * Collection types with invariants, for checking that the operators of a generated type have the same meaning as those
 * of the raw types.
 *
 * The invariants of the Bounded types hold for every value that the general tests make, so those tests can run on them
 * unchanged.
 */

@Module
interface BoundedSet : Set<Int> {
    @Invariant
    fun elementsInBounds() = forall(this) { it in 0..9 }

    @Invariant
    fun notTooBig() = card <= 6u
}

@Module
interface BoundedSet1 : Set1<Int> {
    @Invariant
    fun elementsInBounds() = forall(this) { it in 0..9 }
}

@Module
interface EvenBoundedSet : BoundedSet {
    @Invariant
    fun elementsEven() = forall(this) { it % 2 == 0 }
}

@Module
interface BoundedSequence : Sequence<Int> {
    @Invariant
    fun elementsInBounds() = forall(this) { it in 0..9 }

    @Invariant
    fun notTooLong() = len <= 9u
}

@Module
interface BoundedSequence1 : Sequence1<Int> {
    @Invariant
    fun elementsInBounds() = forall(this) { it in 0..9 }
}

@Module
interface BoundedRelation : Relation<Int, Int> {
    @Invariant
    fun domainInBounds() = forall(dom) { it in 0..9 }

    @Invariant
    fun rangeInBounds() = forall(rng) { it in 0..9 }
}

@Module
interface BoundedMapping : Mapping<Int, Int> {
    @Invariant
    fun domainInBounds() = forall(dom) { it in 0..9 }

    @Invariant
    fun rangeInBounds() = forall(rng) { it in 0..9 }
}

@Module
interface BoundedMapping1 : Mapping1<Int, Int> {
    @Invariant
    fun domainInBounds() = forall(dom) { it in 0..9 }
}

@Module
interface BoundedInjectiveMapping : InjectiveMapping<Int, Int> {
    @Invariant
    fun domainInBounds() = forall(dom) { it in 0..9 }
}

@Module
interface BoundedInjectiveMapping1 : InjectiveMapping1<Int, Int> {
    @Invariant
    fun domainInBounds() = forall(dom) { it in 0..9 }
}

/*
 * The invariants below can hold for a value but not for part of it, so an operator that keeps the type may be refused
 * where one that gives a raw type is not.
 */

@Module
interface SetWithZero : Set<Int> {
    @Invariant
    fun hasZero() = 0 in this
}

@Module
interface SequenceOfAtLeastTwo : Sequence<Int> {
    @Invariant
    fun atLeastTwo() = len >= 2u
}

@Module
interface AtLeastTwoSequences : Sequence1<Sequence<Int>> {
    @Invariant
    fun atLeastTwo() = len >= 2u
}

@Module
interface AscendingSequence : Sequence<Int> {
    @Invariant
    fun ascending() = forall(inds) { i -> i == 1uL || this[i - 1u] < this[i] }
}

@Module
interface MappingWithZero : Mapping<Int, Int> {
    @Invariant
    fun zeroInDomain() = 0 in dom
}

@Module
interface RelationWithZero : Relation<Int, Int> {
    @Invariant
    fun zeroInDomain() = 0 in dom
}
