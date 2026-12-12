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
package net.ccbluex.liquidbounce.features.module.modules.misc.nameprotect

import it.unimi.dsi.fastutil.chars.Char2ObjectOpenHashMap

data class NameProtectEmit(
    val start: Int,
    val end: Int,
    val keyword: String,
)

class NameProtectTrie(keywords: Collection<String>) {

    private class Node {
        val children = Char2ObjectOpenHashMap<Node>()
        var failure: Node? = null
        val outputs = ArrayList<String>()
    }

    private val root = Node()

    init {
        for (keyword in keywords) {
            if (keyword.isEmpty()) {
                continue
            }
            var current = root
            for (i in 0 until keyword.length) {
                val ch = keyword[i]
                var next = current.children.get(ch)
                if (next == null) {
                    next = Node()
                    current.children.put(ch, next)
                }
                current = next
            }
            current.outputs.add(keyword)
        }
        buildFailureLinks()
    }

    private fun buildFailureLinks() {
        val queue = ArrayDeque<Node>()
        for (child in root.children.values) {
            child.failure = root
            queue.addLast(child)
        }

        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            for (entry in current.children.char2ObjectEntrySet()) {
                val ch = entry.charKey
                val child = entry.value
                queue.addLast(child)

                var fail = current.failure
                while (fail != null && fail !== root && !fail.children.containsKey(ch)) {
                    fail = fail.failure
                }
                val target = fail?.children?.get(ch) ?: root
                child.failure = target
                child.outputs.addAll(target.outputs)
            }
        }
    }

    fun parseText(text: CharSequence): List<NameProtectEmit> {
        val raw = ArrayList<NameProtectEmit>()
        var state = root

        for (i in 0 until text.length) {
            val ch = text[i]
            while (state !== root && !state.children.containsKey(ch)) {
                state = state.failure ?: root
            }
            state = state.children.get(ch) ?: root
            for (keyword in state.outputs) {
                raw.add(NameProtectEmit(i - keyword.length + 1, i, keyword))
            }
        }

        if (raw.size <= 1) {
            return raw
        }

        return removeOverlaps(raw)
    }

    private fun removeOverlaps(emits: MutableList<NameProtectEmit>): List<NameProtectEmit> {
        emits.sortWith(
            compareByDescending<NameProtectEmit> { it.end - it.start }
                .thenBy { it.start }
        )

        val accepted = ArrayList<NameProtectEmit>(emits.size)
        for (candidate in emits) {
            val overlaps = accepted.any { existing ->
                candidate.start <= existing.end && existing.start <= candidate.end
            }
            if (!overlaps) {
                accepted.add(candidate)
            }
        }

        accepted.sortBy { it.start }
        return accepted
    }

}
