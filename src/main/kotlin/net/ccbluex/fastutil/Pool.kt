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

import java.util.function.Consumer
import java.util.function.Supplier

interface Pool<E> {

    fun borrow(): E

    fun borrowInto(target: MutableCollection<in E>, count: Int)

    fun recycle(value: E)

    fun recycleAll(values: Iterable<E>)

    fun clear(): Int

    fun clearInto(target: MutableCollection<in E>): Int

    fun sync(): Pool<E>

    fun synchronized(): Pool<E> = sync()

    private class ListBasedPool<E>(
        private val initializer: Supplier<out E>,
        private val finalizer: Consumer<in E>?,
    ) : Pool<E> {

        private val storage = ArrayDeque<E>()

        override fun borrow(): E =
            if (storage.isEmpty()) initializer.get() else storage.removeLast()

        override fun borrowInto(target: MutableCollection<in E>, count: Int) {
            repeat(count) {
                target.add(borrow())
            }
        }

        override fun recycle(value: E) {
            finalizer?.accept(value)
            storage.addLast(value)
        }

        override fun recycleAll(values: Iterable<E>) {
            for (value in values) {
                recycle(value)
            }
        }

        override fun clear(): Int {
            val size = storage.size
            storage.clear()
            return size
        }

        override fun clearInto(target: MutableCollection<in E>): Int {
            val size = storage.size
            target.addAll(storage)
            storage.clear()
            return size
        }

        override fun sync(): Pool<E> = SyncPool(this)
    }

    private class SyncPool<E>(private val delegate: Pool<E>) : Pool<E> {

        private val lock = Any()

        override fun borrow(): E = synchronized(lock) { delegate.borrow() }

        override fun borrowInto(target: MutableCollection<in E>, count: Int) =
            synchronized(lock) { delegate.borrowInto(target, count) }

        override fun recycle(value: E) = synchronized(lock) { delegate.recycle(value) }

        override fun recycleAll(values: Iterable<E>) = synchronized(lock) { delegate.recycleAll(values) }

        override fun clear(): Int = synchronized(lock) { delegate.clear() }

        override fun clearInto(target: MutableCollection<in E>): Int =
            synchronized(lock) { delegate.clearInto(target) }

        override fun sync(): Pool<E> = this
    }

    companion object {
        @JvmStatic
        fun <E> create(initializer: Supplier<out E>): Pool<E> =
            ListBasedPool(initializer, null)

        @JvmStatic
        fun <E> create(initializer: Supplier<out E>, finalizer: Consumer<in E>): Pool<E> =
            ListBasedPool(initializer, finalizer)

        operator fun <E> invoke(initializer: () -> E): Pool<E> =
            ListBasedPool(Supplier { initializer() }, null)

        operator fun <E> invoke(initializer: () -> E, finalizer: (E) -> Unit): Pool<E> =
            ListBasedPool(Supplier { initializer() }, Consumer { finalizer(it) })

        inline fun <E, R> Pool<E>.use(block: (E) -> R): R {
            val value = borrow()
            return try {
                block(value)
            } finally {
                recycle(value)
            }
        }
    }

}
