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

import it.unimi.dsi.fastutil.ints.IntIterator
import it.unimi.dsi.fastutil.longs.LongArrayList
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.util.Spliterator
import java.util.Spliterators
import java.util.stream.IntStream
import java.util.stream.StreamSupport

private const val NEWLINE: Byte = '\n'.code.toByte()
private const val REPLACEMENT_CHAR = 0xFFFD

private val READ = setOf(StandardOpenOption.READ)

internal class CodePointReader(
    private val path: Path,
    private val cyclic: Boolean,
) : IntIterator, Closeable {

    private val channel = FileChannel.open(path, READ)
    private val raw = ByteArray(DEFAULT_BUFFER_SIZE)
    private val byteBuffer = ByteBuffer.wrap(raw)
    private var bufPos = 0
    private var bufLimit = 0
    private var fileOffset = 0L
    private var lookahead = 0
    private var hasLookahead = false

    private fun advance(): Int {
        var rewinds = 0
        while (true) {
            if (bufPos < bufLimit) {
                val decoded = tryDecodeUtf8()
                if (decoded >= 0) {
                    return decoded
                }
            }
            if (refill()) {
                continue
            }
            if (!cyclic || rewinds++ > 0) {
                return -1
            }
            rewind()
        }
    }

    private fun tryDecodeUtf8(): Int {
        val available = bufLimit - bufPos
        val b0 = raw[bufPos].toInt() and 0xFF
        val expectedLength = utf8SequenceLength(b0)
        if (expectedLength == 0) {
            bufPos++
            return REPLACEMENT_CHAR
        }
        if (available < expectedLength) {
            return -1
        }
        if (expectedLength == 1) {
            bufPos++
            return b0
        }
        return decodeMultiByte(b0, expectedLength)
    }

    private fun decodeMultiByte(firstByte: Int, length: Int): Int {
        var codePoint = when (length) {
            2 -> firstByte and 0x1F
            3 -> firstByte and 0x0F
            else -> firstByte and 0x07
        }
        for (i in 1 until length) {
            val next = raw[bufPos + i].toInt() and 0xFF
            if ((next and 0xC0) != 0x80) {
                bufPos += i
                return REPLACEMENT_CHAR
            }
            codePoint = (codePoint shl 6) or (next and 0x3F)
        }
        bufPos += length
        return codePoint
    }

    private fun utf8SequenceLength(firstByte: Int): Int = when {
        firstByte < 0x80 -> 1
        (firstByte and 0xE0) == 0xC0 -> 2
        (firstByte and 0xF0) == 0xE0 -> 3
        (firstByte and 0xF8) == 0xF0 -> 4
        else -> 0
    }

    private fun refill(): Boolean {
        val remaining = bufLimit - bufPos
        if (remaining > 0 && bufPos > 0) {
            raw.copyInto(raw, destinationOffset = 0, startIndex = bufPos, endIndex = bufLimit)
        }
        bufPos = 0
        bufLimit = remaining
        byteBuffer.limit(raw.size)
        byteBuffer.position(remaining)

        val read = channel.read(byteBuffer, fileOffset)
        if (read <= 0) {
            return false
        }
        fileOffset += read
        bufLimit += read
        return true
    }

    private fun rewind() {
        fileOffset = 0L
        bufPos = 0
        bufLimit = 0
    }

    override fun hasNext(): Boolean {
        if (hasLookahead) {
            return true
        }

        val codePoint = advance()
        if (codePoint < 0) {
            return false
        }

        lookahead = codePoint
        hasLookahead = true
        return true
    }

    override fun nextInt(): Int {
        check(hasNext()) { "No more code points to read from $path" }
        hasLookahead = false
        return lookahead
    }

    override fun remove() = throw UnsupportedOperationException("remove")

    override fun close() = channel.close()

    fun stream(): IntStream = StreamSupport
        .intStream(Spliterators.spliteratorUnknownSize(this, Spliterator.ORDERED), false)
        .onClose(this::close)

}

internal fun readUtf8LineAt(path: Path, offset: Long): String {
    FileChannel.open(path, READ).use { channel ->
        channel.position(offset)
        val output = ByteArrayOutputStream()
        val buffer = ByteBuffer.allocate(DEFAULT_BUFFER_SIZE)
        val backing = buffer.array()
        while (true) {
            buffer.clear()
            val read = channel.read(buffer)
            if (read <= 0) {
                return String(output.toByteArray(), Charsets.UTF_8).trimEnd('\r')
            }
            val newlineIdx = findNewline(backing, read)
            if (newlineIdx >= 0) {
                output.write(backing, 0, newlineIdx)
                return String(output.toByteArray(), Charsets.UTF_8).trimEnd('\r')
            }
            output.write(backing, 0, read)
        }
    }
}

private fun findNewline(bytes: ByteArray, length: Int): Int {
    for (i in 0 until length) {
        if (bytes[i] == NEWLINE) {
            return i
        }
    }
    return -1
}

internal fun scanLineStarts(file: Path): LongArrayList {
    val starts = LongArrayList()
    var size = 0L

    FileChannel.open(file, READ).use { channel ->
        val buffer = ByteBuffer.allocate(DEFAULT_BUFFER_SIZE)
        val backing = buffer.array()
        while (true) {
            buffer.clear()
            val read = channel.read(buffer)
            if (read <= 0) {
                break
            }

            for (i in 0 until read) {
                if (backing[i] == NEWLINE) {
                    starts.add(size + i + 1)
                }
            }

            size += read
        }
    }

    if (starts.isNotEmpty() && starts.getLong(starts.size - 1) >= size) {
        starts.removeLong(starts.size - 1)
    }
    if (size > 0L) {
        starts.add(0, 0L)
    }

    return starts
}
