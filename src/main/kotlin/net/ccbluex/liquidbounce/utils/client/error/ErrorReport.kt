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
package net.ccbluex.liquidbounce.utils.client.error

import net.ccbluex.liquidbounce.LiquidBounce
import net.minecraft.ReportedException
import net.minecraft.SharedConstants
import java.net.URLEncoder

internal class ErrorReport(error: Throwable, private val additionalMessage: String?) {

    private val cause = (error as? ReportedException)?.cause ?: error

    val summary = cause.javaClass.simpleName.let { name -> cause.message?.let { "$it ($name)" } ?: name }

    val environment = listOf(
        "${LiquidBounce.CLIENT_NAME} ${LiquidBounce.clientVersion} (${LiquidBounce.clientCommit})",
        "Minecraft ${SharedConstants.getCurrentVersion().name()}",
        "Java ${System.getProperty("java.version")}",
        "${System.getProperty("os.name")} ${System.getProperty("os.arch")}",
    ).joinToString(" · ")

    fun issueUrl(): String {
        val trace = cause.stackTraceToString().lines()
        var traceLines = TRACE_LINES
        while (true) {
            val url = issueUrl(trace.take(traceLines).joinToString("\n"))
            if (url.length <= MAX_URL_LENGTH || traceLines == 0) {
                return url
            }
            traceLines--
        }
    }

    private fun issueUrl(trace: String): String {
        val description = buildString {
            append("The game stopped with an error: ${summary.take(SUMMARY_LENGTH)}")
            additionalMessage?.let { append("\n\nWhile: $it") }
        }

        val fields = mapOf(
            "title" to "[BUG] ${summary.take(TITLE_LENGTH)}",
            "branch" to "Nextgen",
            "version" to "${LiquidBounce.clientVersion} (${LiquidBounce.clientCommit})",
            "os" to operatingSystem(),
            "minecraft" to SharedConstants.getCurrentVersion().name(),
            "description" to description,
            "log" to trace,
        )
        return ISSUE_URL + fields.entries.joinToString("") { (key, value) ->
            "&$key=${URLEncoder.encode(value, Charsets.UTF_8)}"
        }
    }

    private fun operatingSystem(): String {
        val name = System.getProperty("os.name")
        return if (name.startsWith("Mac", ignoreCase = true)) "macOS" else name
    }

    private companion object {
        const val TRACE_LINES = 25
        const val TITLE_LENGTH = 80
        const val SUMMARY_LENGTH = 300
        const val MAX_URL_LENGTH = 2000
    }

}
