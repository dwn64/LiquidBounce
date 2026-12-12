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
package net.ccbluex.fastutil

import it.unimi.dsi.fastutil.doubles.DoubleArrayList
import it.unimi.dsi.fastutil.doubles.DoubleList
import it.unimi.dsi.fastutil.floats.FloatArrayList
import it.unimi.dsi.fastutil.floats.FloatList
import it.unimi.dsi.fastutil.objects.ObjectDoubleImmutablePair
import kotlin.math.floor

infix fun ClosedRange<Double>.step(step: Double): DoubleList {
    require(step > 0.0) { "Step must be positive, was: $step." }
    if (isEmpty()) {
        return DoubleArrayList()
    }
    val count = floor((endInclusive - start) / step).toInt() + 1
    val list = DoubleArrayList(count)
    for (i in 0 until count) {
        val value = start + i * step
        if (value <= endInclusive) {
            list.add(value)
        }
    }
    return list
}

infix fun ClosedRange<Float>.step(step: Float): FloatList {
    require(step > 0.0F) { "Step must be positive, was: $step." }
    if (isEmpty()) {
        return FloatArrayList()
    }
    val count = floor((endInclusive - start) / step).toInt() + 1
    val list = FloatArrayList(count)
    for (i in 0 until count) {
        val value = start + i * step
        if (value <= endInclusive) {
            list.add(value)
        }
    }
    return list
}

inline fun <E> Iterable<E>.weightedFilterSortedByAtMost(
    maxWeight: Double,
    weight: (E) -> Double,
): List<E> {
    val weighted = ArrayList<ObjectDoubleImmutablePair<E>>()
    for (element in this) {
        val w = weight(element)
        if (w <= maxWeight) {
            weighted.add(ObjectDoubleImmutablePair(element, w))
        }
    }
    weighted.sortWith { a, b -> a.rightDouble().compareTo(b.rightDouble()) }
    return weighted.map { it.left() }
}

inline fun <E> Sequence<E>.weightedFilterSortedByAtMost(
    maxWeight: Double,
    weight: (E) -> Double,
): List<E> = asIterable().weightedFilterSortedByAtMost(maxWeight, weight)

inline fun <E> Iterable<E>.weightedMinByOrNullAtMost(
    maxWeight: Double,
    weight: (E) -> Double,
): E? {
    var best: E? = null
    var bestWeight = Double.POSITIVE_INFINITY
    for (element in this) {
        val w = weight(element)
        if (w <= maxWeight && w < bestWeight) {
            bestWeight = w
            best = element
        }
    }
    return best
}

inline fun <E> Sequence<E>.weightedMinByOrNullAtMost(
    maxWeight: Double,
    weight: (E) -> Double,
): E? = asIterable().weightedMinByOrNullAtMost(maxWeight, weight)
