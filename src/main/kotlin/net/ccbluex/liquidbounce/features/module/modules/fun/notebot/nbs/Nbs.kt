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
package net.ccbluex.liquidbounce.features.module.modules.`fun`.notebot.nbs

import java.io.DataInputStream
import java.io.IOException
import java.lang.Short as JavaShort

@Throws(IOException::class)
fun DataInputStream.readNbsData(): NbsData {
    val header = readNbsHeader()
    val noteBlocks = mutableListOf<NbsNoteBlock>()

    var tick = -1
    while (true) {
        val jumps = readShortLe()
        if (jumps.toInt() == 0) {
            break
        }
        tick += jumps.toInt()
        var layer = -1
        while (true) {
            val jumpsLayer = readShortLe()
            if (jumpsLayer.toInt() == 0) {
                break
            }

            layer += jumpsLayer.toInt()
            val instrument = readByte()
            val key = readByte()
            var velocity: Byte = 100
            var panning = 100
            var pitch: Short = 2
            if (header.version >= 4) {
                velocity = readByte()
                panning = readUnsignedByte()
                pitch = readShortLe()
            }
            noteBlocks.add(NbsNoteBlock(tick, layer, instrument, key, velocity, panning, pitch))
        }
    }

    return NbsData(header = header, noteBlocks = noteBlocks)
}

@Suppress("detekt:LongMethod")
@Throws(IOException::class)
private fun DataInputStream.readNbsHeader(): NbsHeader {
    val firstShort = readShortLe()
    val version: Byte
    val vanillaInstrumentCount: Byte
    val songLength: Short

    if (firstShort.toInt() == 0) {
        version = readByte()
        vanillaInstrumentCount = readByte()
        songLength = if (version >= 3) readShortLe() else 0
    } else {
        songLength = firstShort
        vanillaInstrumentCount = 10
        version = 0
    }

    val layerCount = readShortLe()
    val songName = readLengthPrefixedString()
    val songAuthor = readLengthPrefixedString()
    val songOriginalAuthor = readLengthPrefixedString()
    val songDescription = readLengthPrefixedString()
    val tempo = readShortLe()
    val autoSaving = readByte()
    val autoSavingDuration = readByte()
    val timeSignature = readByte()
    val minutesSpent = readIntLe()
    val leftClicks = readIntLe()
    val rightClicks = readIntLe()
    val noteBlocksAdded = readIntLe()
    val noteBlocksRemoved = readIntLe()
    val midiFileName = readLengthPrefixedString()

    var loopOnOff: Byte = 0
    var maxLoopCount: Byte = 0
    var loopStartTick: Short = 0
    if (version >= 4) {
        loopOnOff = readByte()
        maxLoopCount = readByte()
        loopStartTick = readShortLe()
    }

    return NbsHeader(
        version = version,
        vanillaInstrumentCount = vanillaInstrumentCount,
        songLength = songLength,
        layerCount = layerCount,
        songName = songName,
        songAuthor = songAuthor,
        songOriginalAuthor = songOriginalAuthor,
        songDescription = songDescription,
        tempo = tempo,
        autoSaving = autoSaving,
        autoSavingDuration = autoSavingDuration,
        timeSignature = timeSignature,
        minutesSpent = minutesSpent,
        leftClicks = leftClicks,
        rightClicks = rightClicks,
        noteBlocksAdded = noteBlocksAdded,
        noteBlocksRemoved = noteBlocksRemoved,
        midiFileName = midiFileName,
        loopOnOff = loopOnOff,
        maxLoopCount = maxLoopCount,
        loopStartTick = loopStartTick,
    )
}

@Throws(IOException::class)
private fun DataInputStream.readShortLe(): Short = JavaShort.reverseBytes(readShort())

@Throws(IOException::class)
private fun DataInputStream.readIntLe(): Int = Integer.reverseBytes(readInt())

@Throws(IOException::class)
private fun DataInputStream.readLengthPrefixedString(): String {
    val length = readIntLe()
    val bytes = ByteArray(length)
    readFully(bytes)
    return String(bytes, Charsets.UTF_8)
}
