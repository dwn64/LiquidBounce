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

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap
import java.util.function.BiConsumer

@Suppress("TooManyFunctions")
class LfuCache<K, V> @JvmOverloads constructor(
    private val maxCapacity: Int,
    val onDiscard: BiConsumer<in K, in V>? = null,
) : Map<K, V> {

    private class Node<K, V>(
        override val key: K,
        override var value: V,
        var freq: Int = 1,
    ) : Map.Entry<K, V>

    private val nodes = HashMap<K, Node<K, V>>(maxCapacity.coerceAtLeast(1))
    private val freqBuckets = Int2ObjectOpenHashMap<LinkedHashSet<Node<K, V>>>()
    private var minFreq = 0

    init {
        require(maxCapacity >= 0) { "Capacity must be non-negative: $maxCapacity" }
    }

    fun capacity(): Int = maxCapacity

    override val size: Int
        get() = nodes.size

    override fun isEmpty(): Boolean = nodes.isEmpty()

    override fun containsKey(key: K): Boolean = nodes.containsKey(key)

    override fun containsValue(value: V): Boolean = nodes.values.any { it.value == value }

    override fun get(key: K): V? {
        val node = nodes[key] ?: return null
        touch(node)
        return node.value
    }

    fun put(key: K, value: V): V? {
        if (maxCapacity == 0) {
            onDiscard?.accept(key, value)
            return null
        }

        val existing = nodes[key]
        if (existing != null) {
            val previous = existing.value
            existing.value = value
            touch(existing)
            return previous
        }

        if (nodes.size >= maxCapacity) {
            evictOne()
        }

        val node = Node(key, value)
        nodes[key] = node
        bucketFor(1).add(node)
        minFreq = 1
        return null
    }

    operator fun set(key: K, value: V) {
        put(key, value)
    }

    inline fun getOrPut(key: K, defaultValue: (K) -> V): V {
        val existing = get(key)
        if (existing != null) {
            return existing
        }
        val computed = defaultValue(key)
        put(key, computed)
        return computed
    }

    fun clear() {
        val discard = onDiscard
        if (discard != null) {
            for (node in nodes.values) {
                discard.accept(node.key, node.value)
            }
        }
        nodes.clear()
        freqBuckets.clear()
        minFreq = 0
    }

    override val entries: Set<Map.Entry<K, V>>
        get() = nodes.values.toSet()

    override val keys: Set<K>
        get() = nodes.keys

    override val values: Collection<V>
        get() = nodes.values.map { it.value }

    private fun touch(node: Node<K, V>) {
        val oldFreq = node.freq
        val oldBucket = freqBuckets.get(oldFreq)
        oldBucket?.remove(node)
        if (oldBucket != null && oldBucket.isEmpty()) {
            freqBuckets.remove(oldFreq)
            if (minFreq == oldFreq) {
                minFreq = oldFreq + 1
            }
        }
        node.freq = oldFreq + 1
        bucketFor(node.freq).add(node)
    }

    private fun evictOne() {
        val bucket = freqBuckets.get(minFreq) ?: return
        val victim = bucket.iterator().next()
        bucket.remove(victim)
        if (bucket.isEmpty()) {
            freqBuckets.remove(minFreq)
        }
        nodes.remove(victim.key)
        onDiscard?.accept(victim.key, victim.value)
    }

    private fun bucketFor(freq: Int): LinkedHashSet<Node<K, V>> {
        val existing = freqBuckets.get(freq)
        if (existing != null) {
            return existing
        }
        val created = LinkedHashSet<Node<K, V>>()
        freqBuckets.put(freq, created)
        return created
    }

}
