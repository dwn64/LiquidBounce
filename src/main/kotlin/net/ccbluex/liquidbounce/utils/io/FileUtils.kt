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

import it.unimi.dsi.fastutil.objects.ObjectArraySet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.Font
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import javax.imageio.ImageIO

@Suppress("ThrowsCount")
@Throws(IOException::class, IllegalArgumentException::class)
fun InputStream.ensurePngOrConvertJpeg(): InputStream {
    val buffered = if (this is BufferedInputStream) this else BufferedInputStream(this)
    buffered.mark(PNG_MAGIC_LENGTH)
    val header = ByteArray(PNG_MAGIC_LENGTH)
    val read = buffered.readNBytes(header, 0, PNG_MAGIC_LENGTH)
    buffered.reset()

    if (read < JPEG_MAGIC_LENGTH) {
        throw IllegalArgumentException("Unsupported image format: file is too short")
    }

    if (read == PNG_MAGIC_LENGTH && isPngMagic(header)) {
        return buffered
    }

    if (isJpegMagic(header)) {
        val image = ImageIO.read(buffered)
            ?: throw IllegalArgumentException("Failed to decode JPEG image")
        val output = ByteArrayOutputStream()
        if (!ImageIO.write(image, "png", output)) {
            throw IllegalArgumentException("Failed to encode PNG image")
        }
        return ByteArrayInputStream(output.toByteArray())
    }

    throw IllegalArgumentException("Unsupported image format: only PNG and JPEG are allowed")
}

private const val PNG_MAGIC_LENGTH = 8
private const val JPEG_MAGIC_LENGTH = 3

private fun isPngMagic(header: ByteArray): Boolean =
    header[0] == 0x89.toByte() &&
        header[1] == 0x50.toByte() &&
        header[2] == 0x4E.toByte() &&
        header[3] == 0x47.toByte() &&
        header[4] == 0x0D.toByte() &&
        header[5] == 0x0A.toByte() &&
        header[6] == 0x1A.toByte() &&
        header[7] == 0x0A.toByte()

private fun isJpegMagic(header: ByteArray): Boolean =
    header[0] == 0xFF.toByte() &&
        header[1] == 0xD8.toByte() &&
        header[2] == 0xFF.toByte()

suspend fun File.createFont(fontFormat: Int = Font.TRUETYPE_FONT): Font =
    withContext(Dispatchers.IO) {
        Font.createFont(fontFormat, this@createFont)
    }

suspend fun InputStream.createFont(fontFormat: Int = Font.TRUETYPE_FONT): Font =
    withContext(Dispatchers.IO) {
        this@createFont.use {
            Font.createFont(fontFormat, it)
        }
    }

@JvmField
internal val PNG_AND_JPG: Set<String> = ObjectArraySet(arrayOf("png", "jpg", "jpeg"))
