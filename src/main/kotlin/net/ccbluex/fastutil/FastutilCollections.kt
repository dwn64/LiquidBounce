/*
 * This file is part of LiquidBounce (https://github.com/CCBlueX/LiquidBounce)
 *
 * Copyright (c) 2015 - 2026 CCBlueX
 *
 * LiquidBounce is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * LiquidBounce is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with LiquidBounce. If not, see <https://www.gnu.org/licenses/>.
 */
@file:Suppress("TooManyFunctions", "LongParameterList", "NOTHING_TO_INLINE")

package net.ccbluex.fastutil

import it.unimi.dsi.fastutil.ints.Int2LongMap
import it.unimi.dsi.fastutil.ints.Int2LongMaps
import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap
import it.unimi.dsi.fastutil.ints.Int2ObjectMap
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps
import it.unimi.dsi.fastutil.ints.IntArrayList
import it.unimi.dsi.fastutil.ints.IntList
import it.unimi.dsi.fastutil.ints.IntLists
import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap
import it.unimi.dsi.fastutil.longs.LongArrayList
import it.unimi.dsi.fastutil.longs.LongList
import it.unimi.dsi.fastutil.longs.LongLists
import it.unimi.dsi.fastutil.objects.Object2DoubleMap
import it.unimi.dsi.fastutil.objects.Object2DoubleMaps
import it.unimi.dsi.fastutil.objects.Object2DoubleOpenHashMap
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap
import it.unimi.dsi.fastutil.objects.Object2ObjectMap
import it.unimi.dsi.fastutil.objects.Object2ObjectMaps
import it.unimi.dsi.fastutil.objects.ObjectArrayList
import it.unimi.dsi.fastutil.objects.ObjectArraySet
import it.unimi.dsi.fastutil.objects.ObjectLinkedOpenHashSet
import it.unimi.dsi.fastutil.objects.ObjectList
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet
import it.unimi.dsi.fastutil.objects.ObjectRBTreeSet
import it.unimi.dsi.fastutil.objects.ObjectSet
import it.unimi.dsi.fastutil.objects.ObjectSets
import it.unimi.dsi.fastutil.objects.ObjectSortedSet
import it.unimi.dsi.fastutil.objects.ObjectSortedSets
import it.unimi.dsi.fastutil.objects.Reference2BooleanArrayMap
import it.unimi.dsi.fastutil.objects.Reference2IntArrayMap
import it.unimi.dsi.fastutil.objects.ReferenceArraySet
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet
import it.unimi.dsi.fastutil.objects.ReferenceSet
import it.unimi.dsi.fastutil.objects.ReferenceSets
import it.unimi.dsi.fastutil.shorts.ShortArrayList
import it.unimi.dsi.fastutil.shorts.ShortList
import java.util.Collections
import java.util.EnumMap
import java.util.EnumSet
import java.util.SortedSet

inline fun <reified E : Enum<E>> enumSetOf(): EnumSet<E> = EnumSet.noneOf(E::class.java)

inline fun <reified E : Enum<E>> enumSetOf(e1: E): EnumSet<E> = EnumSet.of(e1)

inline fun <reified E : Enum<E>> enumSetOf(e1: E, e2: E): EnumSet<E> = EnumSet.of(e1, e2)

inline fun <reified E : Enum<E>> enumSetOf(e1: E, e2: E, e3: E): EnumSet<E> = EnumSet.of(e1, e2, e3)

inline fun <reified E : Enum<E>> enumSetOf(vararg elements: E): EnumSet<E> =
    EnumSet.noneOf(E::class.java).apply { addAll(elements) }

inline fun <reified E : Enum<E>> enumSetAllOf(): EnumSet<E> = EnumSet.allOf(E::class.java)

inline fun <reified E : Enum<E>> Array<out E>.toEnumSet(): EnumSet<E> =
    EnumSet.noneOf(E::class.java).apply { addAll(this@toEnumSet) }

inline fun <reified E : Enum<E>> Iterable<E>.toEnumSet(): EnumSet<E> =
    EnumSet.noneOf(E::class.java).apply { addAll(this@toEnumSet) }

inline fun <reified E : Enum<E>> Sequence<E>.toEnumSet(): EnumSet<E> =
    EnumSet.noneOf(E::class.java).apply { for (item in this@toEnumSet) add(item) }

inline fun <reified E : Enum<E>> Iterator<E>.toEnumSet(): EnumSet<E> =
    EnumSet.noneOf(E::class.java).apply { while (hasNext()) add(next()) }

fun <E : Enum<E>> EnumSet<E>.complement(): EnumSet<E> = EnumSet.complementOf(this)

inline fun <reified K : Enum<K>, V> enumMapOf(): EnumMap<K, V> = EnumMap(K::class.java)

inline fun <reified K : Enum<K>, V> enumMapOf(valueSelector: (K) -> V): EnumMap<K, V> =
    EnumMap<K, V>(K::class.java).apply {
        for (key in K::class.java.enumConstants) {
            put(key, valueSelector(key))
        }
    }

inline fun <reified K : Enum<K>, V> enumMapOf(k1: K, v1: V): EnumMap<K, V> =
    EnumMap<K, V>(K::class.java).apply { put(k1, v1) }

inline fun <reified K : Enum<K>, V> enumMapOf(k1: K, v1: V, k2: K, v2: V): EnumMap<K, V> =
    EnumMap<K, V>(K::class.java).apply {
        put(k1, v1)
        put(k2, v2)
    }

inline fun <reified K : Enum<K>, V> enumMapOf(k1: K, v1: V, k2: K, v2: V, k3: K, v3: V): EnumMap<K, V> =
    EnumMap<K, V>(K::class.java).apply {
        put(k1, v1)
        put(k2, v2)
        put(k3, v3)
    }

inline fun <reified K : Enum<K>, V> enumMapOf(
    k1: K,
    v1: V,
    k2: K,
    v2: V,
    k3: K,
    v3: V,
    k4: K,
    v4: V,
): EnumMap<K, V> = EnumMap<K, V>(K::class.java).apply {
    put(k1, v1)
    put(k2, v2)
    put(k3, v3)
    put(k4, v4)
}

inline fun IntArray.asIntList(): IntList = IntArrayList.wrap(this)

inline fun ShortArray.asShortList(): ShortList = ShortArrayList.wrap(this)

inline fun <T> Array<T>.asObjectList(): ObjectList<T> = ObjectArrayList.wrap(this)

fun intListOf(): IntList = IntLists.emptyList()

fun intListOf(vararg elements: Int): IntList = IntArrayList.wrap(elements)

fun longListOf(): LongList = LongLists.emptyList()

fun longListOf(vararg elements: Long): LongList = LongArrayList.wrap(elements)

fun <E> objectArraySetOf(): ObjectArraySet<E> = ObjectArraySet()

fun <E> objectArraySetOf(vararg elements: E): ObjectArraySet<E> = ObjectArraySet(elements)

fun <E> objectHashSetOf(): ObjectOpenHashSet<E> = ObjectOpenHashSet()

fun <E> objectHashSetOf(vararg elements: E): ObjectOpenHashSet<E> = ObjectOpenHashSet(elements)

fun <E> objectLinkedSetOf(): ObjectLinkedOpenHashSet<E> = ObjectLinkedOpenHashSet()

fun <E> objectLinkedSetOf(vararg elements: E): ObjectLinkedOpenHashSet<E> = ObjectLinkedOpenHashSet(elements)

fun <E : Comparable<E>> objectRBTreeSetOf(): ObjectRBTreeSet<E> = ObjectRBTreeSet()

fun <E : Comparable<E>> objectRBTreeSetOf(vararg elements: E): ObjectRBTreeSet<E> = ObjectRBTreeSet(elements)

fun <E> objectRBTreeSetOf(comparator: Comparator<in E>, vararg elements: E): ObjectRBTreeSet<E> =
    ObjectRBTreeSet(elements, comparator)

fun <E> referenceArraySetOf(): ReferenceArraySet<E> = ReferenceArraySet()

fun <E> referenceArraySetOf(vararg elements: E): ReferenceArraySet<E> = ReferenceArraySet(elements)

fun <E> referenceHashSetOf(): ReferenceOpenHashSet<E> = ReferenceOpenHashSet()

fun <E> referenceHashSetOf(vararg elements: E): ReferenceOpenHashSet<E> = ReferenceOpenHashSet(elements)

fun <E> referenceSetOf(): ReferenceSet<E> = ReferenceSets.emptySet()

fun <E> referenceSetOf(element: E): ReferenceSet<E> = ReferenceSets.singleton(element)

fun <E> referenceSetOf(vararg elements: E): ReferenceSet<E> = ReferenceSets.unmodifiable(ReferenceArraySet(elements))

fun <V> intObjectArrayMapOf(): Int2ObjectArrayMap<V> = Int2ObjectArrayMap()

fun <V> intObjectArrayMapOf(k1: Int, v1: V): Int2ObjectArrayMap<V> =
    Int2ObjectArrayMap<V>(1).apply { put(k1, v1) }

fun longDoubleHashMapOf(): Long2DoubleOpenHashMap = Long2DoubleOpenHashMap()

fun <K> objectDoubleMapOf(): Object2DoubleMap<K> = Object2DoubleMaps.emptyMap()

fun <K> objectDoubleHashMapOf(): Object2DoubleOpenHashMap<K> = Object2DoubleOpenHashMap()

fun <K> objectDoubleHashMapOf(
    k1: K,
    v1: Double,
    k2: K,
    v2: Double,
    k3: K,
    v3: Double,
    k4: K,
    v4: Double,
    k5: K,
    v5: Double,
): Object2DoubleOpenHashMap<K> = Object2DoubleOpenHashMap<K>(5).apply {
    put(k1, v1)
    put(k2, v2)
    put(k3, v3)
    put(k4, v4)
    put(k5, v5)
}

fun <K> objectIntHashMapOf(
    k1: K,
    v1: Int,
    k2: K,
    v2: Int,
    k3: K,
    v3: Int,
    k4: K,
    v4: Int,
    k5: K,
    v5: Int,
    k6: K,
    v6: Int,
    k7: K,
    v7: Int,
    k8: K,
    v8: Int,
    k9: K,
    v9: Int,
): Object2IntOpenHashMap<K> = Object2IntOpenHashMap<K>(9).apply {
    put(k1, v1)
    put(k2, v2)
    put(k3, v3)
    put(k4, v4)
    put(k5, v5)
    put(k6, v6)
    put(k7, v7)
    put(k8, v8)
    put(k9, v9)
}

fun <K, V> objectObjectMapOf(): Object2ObjectMap<K, V> = Object2ObjectMaps.emptyMap()

fun <K, V> objectObjectMapOf(k1: K, v1: V): Object2ObjectMap<K, V> = Object2ObjectMaps.singleton(k1, v1)

fun <K> referenceIntArrayMapOf(k1: K, v1: Int, k2: K, v2: Int): Reference2IntArrayMap<K> =
    Reference2IntArrayMap<K>(2).apply {
        put(k1, v1)
        put(k2, v2)
    }

fun <K> referenceBooleanArrayMapOf(
    k1: K,
    v1: Boolean,
    k2: K,
    v2: Boolean,
    k3: K,
    v3: Boolean,
    k4: K,
    v4: Boolean,
    k5: K,
    v5: Boolean,
    k6: K,
    v6: Boolean,
): Reference2BooleanArrayMap<K> = Reference2BooleanArrayMap<K>(6).apply {
    put(k1, v1)
    put(k2, v2)
    put(k3, v3)
    put(k4, v4)
    put(k5, v5)
    put(k6, v6)
}

inline fun Int2LongMap.synchronized(): Int2LongMap = Int2LongMaps.synchronize(this)

inline fun <V> Int2ObjectMap<V>.synchronized(): Int2ObjectMap<V> = Int2ObjectMaps.synchronize(this)

inline fun <E> ObjectSet<E>.synchronized(): ObjectSet<E> = ObjectSets.synchronize(this)

inline fun <E> ObjectSortedSet<E>.synchronized(): ObjectSortedSet<E> = ObjectSortedSets.synchronize(this)

inline fun <E> ReferenceSet<E>.synchronized(): ReferenceSet<E> = ReferenceSets.synchronize(this)

inline fun <E> SortedSet<E>.synchronized(): SortedSet<E> = Collections.synchronizedSortedSet(this)
