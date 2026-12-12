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
package net.ccbluex.liquidbounce.utils.io

import java.io.BufferedWriter
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter

class AppendLog(private val file: File) : AutoCloseable {

    private var writer: BufferedWriter? = null
    private var closed = false

    @Synchronized
    fun append(block: BufferedWriter.() -> Unit) {
        if (closed) {
            return
        }

        val opened = writer ?: OutputStreamWriter(FileOutputStream(file, true), Charsets.UTF_8)
            .buffered()
            .also { writer = it }
        opened.block()
        opened.flush()
    }

    fun appendLine(line: String) = append {
        write(line)
        write('\n'.code)
    }

    @Synchronized
    override fun close() {
        closed = true
        writer?.close()
    }

}
