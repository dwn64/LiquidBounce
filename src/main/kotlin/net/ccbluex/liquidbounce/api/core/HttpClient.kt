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
package net.ccbluex.liquidbounce.api.core

import com.google.gson.JsonParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.ccbluex.liquidbounce.LiquidBounce
import net.ccbluex.liquidbounce.utils.client.mc
import net.ccbluex.liquidbounce.utils.kotlin.CommonCoroutineExceptionHandler
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient as JdkHttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.time.Duration
import java.util.UUID

val renderScope = CoroutineScope(
    Dispatchers.Main + SupervisorJob() + CommonCoroutineExceptionHandler.Default
)

val ioScope = CoroutineScope(
    Dispatchers.IO + SupervisorJob() + CommonCoroutineExceptionHandler.Default
)

fun withScope(block: suspend CoroutineScope.() -> Unit) = ioScope.launch(block = block)

object HttpClient {

    @JvmField
    val DEFAULT_AGENT = "${LiquidBounce.CLIENT_NAME}/${LiquidBounce.clientVersion}" +
        " (${LiquidBounce.clientCommit}, ${LiquidBounce.clientBranch})"

    private val jdkClient: JdkHttpClient = JdkHttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .followRedirects(JdkHttpClient.Redirect.NORMAL)
        .build()

    suspend fun getString(url: String): String = withContext(Dispatchers.IO) {
        val request = HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(15))
            .header("User-Agent", DEFAULT_AGENT)
            .GET()
            .build()
        val response = jdkClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
        if (response.statusCode() !in 200..299) {
            throw IOException("HTTP ${response.statusCode()} for $url")
        }
        response.body()
    }

    suspend fun lookupUuidByName(username: String): UUID? = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(username, StandardCharsets.UTF_8)
        val body = runCatching {
            getString("https://api.mojang.com/users/profiles/minecraft/$encoded")
        }.getOrNull() ?: return@withContext null
        val id = runCatching {
            JsonParser.parseString(body).asJsonObject.get("id")?.asString
        }.getOrNull() ?: return@withContext null
        parseUndashedUuid(id)
    }

    suspend fun lookupNameByUuid(undashedUuid: String): String {
        val body = getString("https://sessionserver.mojang.com/session/minecraft/profile/$undashedUuid")
        val obj = JsonParser.parseString(body).asJsonObject
        return obj.get("name")?.asString ?: throw IOException("Missing name field")
    }

    suspend fun changeMojangSkin(variant: String, url: String) = withContext(Dispatchers.IO) {
        val payload = "{\"variant\":\"$variant\",\"url\":\"$url\"}"
        val request = HttpRequest.newBuilder(URI.create("https://api.minecraftservices.com/minecraft/profile/skins"))
            .timeout(Duration.ofSeconds(15))
            .header("User-Agent", DEFAULT_AGENT)
            .header("Authorization", "Bearer ${mc.user.accessToken}")
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
            .build()
        val response = jdkClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
        if (response.statusCode() !in 200..299) {
            throw IOException("HTTP ${response.statusCode()}: ${response.body()}")
        }
    }

    suspend fun uploadMojangSkin(variant: String, file: File) = withContext(Dispatchers.IO) {
        val boundary = "----LiquidBounceBoundary${System.nanoTime()}"
        val bodyBytes = ByteArrayOutputStream().apply {
            write("--$boundary\r\n".toByteArray(StandardCharsets.UTF_8))
            write("Content-Disposition: form-data; name=\"variant\"\r\n\r\n".toByteArray(StandardCharsets.UTF_8))
            write("$variant\r\n".toByteArray(StandardCharsets.UTF_8))
            write("--$boundary\r\n".toByteArray(StandardCharsets.UTF_8))
            write(
                "Content-Disposition: form-data; name=\"file\"; filename=\"skin.png\"\r\n".toByteArray(
                    StandardCharsets.UTF_8
                )
            )
            write("Content-Type: image/png\r\n\r\n".toByteArray(StandardCharsets.UTF_8))
            write(file.readBytes())
            write("\r\n--$boundary--\r\n".toByteArray(StandardCharsets.UTF_8))
        }.toByteArray()

        val request = HttpRequest.newBuilder(URI.create("https://api.minecraftservices.com/minecraft/profile/skins"))
            .timeout(Duration.ofSeconds(15))
            .header("User-Agent", DEFAULT_AGENT)
            .header("Authorization", "Bearer ${mc.user.accessToken}")
            .header("Content-Type", "multipart/form-data; boundary=$boundary")
            .POST(HttpRequest.BodyPublishers.ofByteArray(bodyBytes))
            .build()
        val response = jdkClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
        if (response.statusCode() !in 200..299) {
            throw IOException("HTTP ${response.statusCode()}: ${response.body()}")
        }
    }

    private fun parseUndashedUuid(raw: String): UUID? {
        if (raw.length != 32) {
            return null
        }
        return runCatching {
            val formatted = "${raw.substring(0, 8)}-${raw.substring(8, 12)}-${raw.substring(12, 16)}" +
                "-${raw.substring(16, 20)}-${raw.substring(20, 32)}"
            UUID.fromString(formatted)
        }.getOrNull()
    }

    internal fun shutdown() {
        jdkClient.close()
    }

}
