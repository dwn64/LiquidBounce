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

import com.mojang.blaze3d.platform.NativeImage
import net.ccbluex.liquidbounce.utils.render.toBufferedImage
import net.minecraft.util.Util
import org.lwjgl.sdl.SDLClipboard
import org.lwjgl.sdl.SDL_ClipboardCleanupCallback
import org.lwjgl.sdl.SDL_ClipboardDataCallback
import org.lwjgl.system.MemoryUtil
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.channels.Channels
import java.util.concurrent.ConcurrentHashMap
import javax.imageio.ImageIO

private fun encodeClipboardData(image: NativeImage): ClipboardData {
    if (Util.getPlatform() != Util.OS.WINDOWS) {
        val output = ByteArrayOutputStream()
        image.writeToChannel(Channels.newChannel(output))
        return ClipboardData("image/png", output.toByteArray().toNativeBuffer())
    }

    val source = image.toBufferedImage()
    val bmpImage = BufferedImage(source.width, source.height, BufferedImage.TYPE_3BYTE_BGR)
    bmpImage.createGraphics().run {
        drawImage(source, 0, 0, null)
        dispose()
    }

    val output = ByteArrayOutputStream()
    check(ImageIO.write(bmpImage, "bmp", output)) { "No BMP image writer is available" }
    return ClipboardData("image/bmp", output.toByteArray().toNativeBuffer())
}

fun clipboardSet(image: NativeImage): Boolean {
    return SdlClipboard.set(encodeClipboardData(image))
}

fun clipboardCopyAction(image: NativeImage): Runnable {
    val data = encodeClipboardData(image)
    return Runnable { SdlClipboard.set(data) }
}

private class ClipboardData(
    private val mimeType: String,
    private val content: ByteBuffer,
) : AutoCloseable {
    private val userData = MemoryUtil.memAlloc(1)
    private val mimeTypeData = MemoryUtil.memASCII(mimeType)
    val mimeTypes = MemoryUtil.memAllocPointer(1).put(0, MemoryUtil.memAddress(mimeTypeData))
    val userDataAddress: Long
        get() = MemoryUtil.memAddress(userData)

    fun getData(requestedMimeType: Long, size: Long): Long {
        if (MemoryUtil.memASCII(requestedMimeType) != mimeType) {
            return MemoryUtil.NULL
        }

        MemoryUtil.memPutAddress(size, content.remaining().toLong())
        return MemoryUtil.memAddress(content)
    }

    override fun close() {
        MemoryUtil.memFree(userData)
        MemoryUtil.memFree(mimeTypeData)
        MemoryUtil.memFree(mimeTypes)
        MemoryUtil.memFree(content)
    }
}

private fun ByteArray.toNativeBuffer(): ByteBuffer {
    val buffer = MemoryUtil.memAlloc(size)
    try {
        return buffer.put(this).flip()
    } catch (throwable: Throwable) {
        MemoryUtil.memFree(buffer)
        throw throwable
    }
}

private object SdlClipboard {
    private val dataByUserData = ConcurrentHashMap<Long, ClipboardData>()

    private val dataCallback = object : SDL_ClipboardDataCallback() {
        override fun invoke(userdata: Long, mimeType: Long, size: Long): Long =
            dataByUserData[userdata]?.getData(mimeType, size) ?: MemoryUtil.NULL
    }

    private val cleanupCallback = object : SDL_ClipboardCleanupCallback() {
        override fun invoke(userdata: Long) {
            dataByUserData.remove(userdata)?.close()
        }
    }

    fun set(data: ClipboardData): Boolean {
        dataByUserData[data.userDataAddress] = data
        if (SDLClipboard.SDL_SetClipboardData(dataCallback, cleanupCallback, data.userDataAddress, data.mimeTypes)) {
            return true
        }

        dataByUserData.remove(data.userDataAddress)?.close()
        return false
    }
}
