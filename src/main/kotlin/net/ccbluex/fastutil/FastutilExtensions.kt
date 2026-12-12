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
@file:Suppress("TooManyFunctions", "NOTHING_TO_INLINE")

package net.ccbluex.fastutil

import it.unimi.dsi.fastutil.Pair as FastutilPair
import it.unimi.dsi.fastutil.doubles.DoubleDoublePair
import it.unimi.dsi.fastutil.doubles.DoubleIterable
import it.unimi.dsi.fastutil.floats.FloatIterable
import it.unimi.dsi.fastutil.ints.Int2LongMap
import it.unimi.dsi.fastutil.ints.Int2LongMaps
import it.unimi.dsi.fastutil.ints.Int2ObjectMap
import it.unimi.dsi.fastutil.ints.Int2ObjectMaps
import it.unimi.dsi.fastutil.ints.IntCharPair
import it.unimi.dsi.fastutil.ints.IntIterable
import it.unimi.dsi.fastutil.ints.IntLongPair
import it.unimi.dsi.fastutil.longs.Long2BooleanMap
import it.unimi.dsi.fastutil.longs.Long2BooleanMaps
import it.unimi.dsi.fastutil.longs.Long2DoubleMap
import it.unimi.dsi.fastutil.longs.Long2DoubleMaps
import it.unimi.dsi.fastutil.longs.Long2IntMap
import it.unimi.dsi.fastutil.longs.Long2IntMaps
import it.unimi.dsi.fastutil.longs.Long2LongMap
import it.unimi.dsi.fastutil.longs.Long2LongMaps
import it.unimi.dsi.fastutil.longs.Long2ObjectMap
import it.unimi.dsi.fastutil.longs.Long2ObjectMaps
import it.unimi.dsi.fastutil.longs.LongDoublePair
import it.unimi.dsi.fastutil.longs.LongIterable
import it.unimi.dsi.fastutil.objects.Object2DoubleMap
import it.unimi.dsi.fastutil.objects.Object2DoubleMaps
import it.unimi.dsi.fastutil.objects.Object2IntMap
import it.unimi.dsi.fastutil.objects.Object2IntMaps
import it.unimi.dsi.fastutil.objects.Object2ObjectMap
import it.unimi.dsi.fastutil.objects.Object2ObjectMaps
import it.unimi.dsi.fastutil.objects.ObjectDoublePair
import it.unimi.dsi.fastutil.objects.ObjectFloatPair
import it.unimi.dsi.fastutil.objects.ObjectIterable
import it.unimi.dsi.fastutil.objects.ObjectIterator
import it.unimi.dsi.fastutil.objects.ObjectLongPair
import it.unimi.dsi.fastutil.objects.Reference2BooleanMap
import it.unimi.dsi.fastutil.objects.Reference2BooleanMaps
import it.unimi.dsi.fastutil.objects.Reference2IntMap
import it.unimi.dsi.fastutil.objects.Reference2IntMaps
import it.unimi.dsi.fastutil.objects.Reference2ObjectMap
import it.unimi.dsi.fastutil.objects.Reference2ObjectMaps

inline fun <K, V> Object2ObjectMap<K, V>.fastIterator(): ObjectIterator<Object2ObjectMap.Entry<K, V>> =
    Object2ObjectMaps.fastIterator(this)

inline fun <K, V> Object2ObjectMap<K, V>.fastIterable(): ObjectIterable<Object2ObjectMap.Entry<K, V>> =
    Object2ObjectMaps.fastIterable(this)

inline fun <V> Long2ObjectMap<V>.fastIterator(): ObjectIterator<Long2ObjectMap.Entry<V>> =
    Long2ObjectMaps.fastIterator(this)

inline fun <V> Long2ObjectMap<V>.fastIterable(): ObjectIterable<Long2ObjectMap.Entry<V>> =
    Long2ObjectMaps.fastIterable(this)

inline fun <V> Int2ObjectMap<V>.fastIterator(): ObjectIterator<Int2ObjectMap.Entry<V>> =
    Int2ObjectMaps.fastIterator(this)

inline fun <V> Int2ObjectMap<V>.fastIterable(): ObjectIterable<Int2ObjectMap.Entry<V>> =
    Int2ObjectMaps.fastIterable(this)

inline fun <K> Reference2BooleanMap<K>.fastIterator(): ObjectIterator<Reference2BooleanMap.Entry<K>> =
    Reference2BooleanMaps.fastIterator(this)

inline fun <K> Reference2BooleanMap<K>.fastIterable(): ObjectIterable<Reference2BooleanMap.Entry<K>> =
    Reference2BooleanMaps.fastIterable(this)

inline fun <K, V> Reference2ObjectMap<K, V>.fastIterator(): ObjectIterator<Reference2ObjectMap.Entry<K, V>> =
    Reference2ObjectMaps.fastIterator(this)

inline fun <K, V> Reference2ObjectMap<K, V>.fastIterable(): ObjectIterable<Reference2ObjectMap.Entry<K, V>> =
    Reference2ObjectMaps.fastIterable(this)

inline fun <K> Object2IntMap<K>.fastIterator(): ObjectIterator<Object2IntMap.Entry<K>> =
    Object2IntMaps.fastIterator(this)

inline fun <K> Object2DoubleMap<K>.fastIterator(): ObjectIterator<Object2DoubleMap.Entry<K>> =
    Object2DoubleMaps.fastIterator(this)

inline fun Long2DoubleMap.fastIterator(): ObjectIterator<Long2DoubleMap.Entry> =
    Long2DoubleMaps.fastIterator(this)

inline fun Long2BooleanMap.fastIterator(): ObjectIterator<Long2BooleanMap.Entry> =
    Long2BooleanMaps.fastIterator(this)

inline fun Long2IntMap.fastIterator(): ObjectIterator<Long2IntMap.Entry> =
    Long2IntMaps.fastIterator(this)

inline fun Long2LongMap.fastIterator(): ObjectIterator<Long2LongMap.Entry> =
    Long2LongMaps.fastIterator(this)

inline fun <K> Reference2IntMap<K>.fastIterator(): ObjectIterator<Reference2IntMap.Entry<K>> =
    Reference2IntMaps.fastIterator(this)

inline fun Int2LongMap.fastIterator(): ObjectIterator<Int2LongMap.Entry> =
    Int2LongMaps.fastIterator(this)

inline fun IntIterable.forEachInt(action: (Int) -> Unit) {
    val it = intIterator()
    while (it.hasNext()) {
        action(it.nextInt())
    }
}

inline fun LongIterable.forEachLong(action: (Long) -> Unit) {
    val it = longIterator()
    while (it.hasNext()) {
        action(it.nextLong())
    }
}

inline fun FloatIterable.forEachFloat(action: (Float) -> Unit) {
    val iter = iterator()
    while (iter.hasNext()) {
        action(iter.nextFloat())
    }
}

inline fun DoubleIterable.forEachDouble(action: (Double) -> Unit) {
    val it = doubleIterator()
    while (it.hasNext()) {
        action(it.nextDouble())
    }
}

inline operator fun DoubleDoublePair.component1(): Double = leftDouble()
inline operator fun DoubleDoublePair.component2(): Double = rightDouble()

inline operator fun IntLongPair.component1(): Int = leftInt()
inline operator fun IntLongPair.component2(): Long = rightLong()

inline operator fun IntCharPair.component1(): Int = leftInt()
inline operator fun IntCharPair.component2(): Char = rightChar()

inline operator fun LongDoublePair.component1(): Long = leftLong()
inline operator fun LongDoublePair.component2(): Double = rightDouble()

inline operator fun <K> ObjectDoublePair<K>.component1(): K = left()
inline operator fun <K> ObjectDoublePair<K>.component2(): Double = rightDouble()

inline operator fun <K> ObjectFloatPair<K>.component1(): K = left()
inline operator fun <K> ObjectFloatPair<K>.component2(): Float = rightFloat()

inline operator fun <K> ObjectLongPair<K>.component1(): K = left()
inline operator fun <K> ObjectLongPair<K>.component2(): Long = rightLong()

inline operator fun <L, R> FastutilPair<L, R>.component1(): L = left()
inline operator fun <L, R> FastutilPair<L, R>.component2(): R = right()

inline operator fun Long2DoubleMap.Entry.component1(): Long = longKey
inline operator fun Long2DoubleMap.Entry.component2(): Double = doubleValue

inline operator fun <V> Long2ObjectMap.Entry<V>.component1(): Long = longKey
inline operator fun <V> Long2ObjectMap.Entry<V>.component2(): V = value

inline operator fun <V> Int2ObjectMap.Entry<V>.component1(): Int = intKey
inline operator fun <V> Int2ObjectMap.Entry<V>.component2(): V = value

inline operator fun <K> Object2DoubleMap.Entry<K>.component1(): K = key
inline operator fun <K> Object2DoubleMap.Entry<K>.component2(): Double = doubleValue

inline operator fun <K> Object2IntMap.Entry<K>.component1(): K = key
inline operator fun <K> Object2IntMap.Entry<K>.component2(): Int = intValue

inline fun <T, reified R> Collection<T>.mapToArray(transform: (T) -> R): Array<R> {
    val iter = iterator()
    return Array(size) { transform(iter.next()) }
}

inline fun <T, reified R> Array<out T>.mapToArray(transform: (T) -> R): Array<R> =
    Array(size) { transform(this[it]) }

inline fun <T> Collection<T>.mapToIntArray(transform: (T) -> Int): IntArray {
    val iter = iterator()
    return IntArray(size) { transform(iter.next()) }
}

inline fun <T> Array<out T>.mapToIntArray(transform: (T) -> Int): IntArray =
    IntArray(size) { transform(this[it]) }

inline fun <T> Collection<T>.mapToDoubleArray(transform: (T) -> Double): DoubleArray {
    val iter = iterator()
    return DoubleArray(size) { transform(iter.next()) }
}

inline fun <T> Array<out T>.mapToDoubleArray(transform: (T) -> Double): DoubleArray =
    DoubleArray(size) { transform(this[it]) }

inline fun <T> Collection<T>.mapToShortArray(transform: (T) -> Short): ShortArray {
    val iter = iterator()
    return ShortArray(size) { transform(iter.next()) }
}

inline fun <T> Array<out T>.mapToShortArray(transform: (T) -> Short): ShortArray =
    ShortArray(size) { transform(this[it]) }

inline fun <reified R> Iterable<*>.filterIsInstance(predicate: (R) -> Boolean): List<R> {
    val result = ArrayList<R>()
    for (element in this) {
        if (element is R && predicate(element)) {
            result.add(element)
        }
    }
    return result
}

inline fun <reified R> Sequence<*>.filterIsInstance(crossinline predicate: (R) -> Boolean): Sequence<R> =
    filter { it is R && predicate(it) }.map { it as R }

inline fun <reified R> Iterable<*>.forEachIsInstance(action: (R) -> Unit) {
    for (element in this) {
        if (element is R) {
            action(element)
        }
    }
}

inline fun <reified R> Array<*>.forEachIsInstance(action: (R) -> Unit) {
    for (element in this) {
        if (element is R) {
            action(element)
        }
    }
}

fun <T> MutableList<T>.swap(i: Int, j: Int) {
    val tmp = this[i]
    this[i] = this[j]
    this[j] = tmp
}

fun <T> Array<T>.swap(i: Int, j: Int) {
    val tmp = this[i]
    this[i] = this[j]
    this[j] = tmp
}
