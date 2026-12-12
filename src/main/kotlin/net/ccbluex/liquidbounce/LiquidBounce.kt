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
package net.ccbluex.liquidbounce

import com.mojang.blaze3d.systems.RenderSystem
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.InternalCoroutinesApi
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.future.future
import kotlinx.coroutines.internal.isMissing
import kotlinx.coroutines.withContext
import net.ccbluex.liquidbounce.api.core.HttpClient
import net.ccbluex.liquidbounce.api.core.ioScope
import net.ccbluex.liquidbounce.api.core.renderScope
import net.ccbluex.liquidbounce.config.ConfigSystem
import net.ccbluex.liquidbounce.config.types.Config
import net.ccbluex.liquidbounce.event.EventListener
import net.ccbluex.liquidbounce.event.EventManager
import net.ccbluex.liquidbounce.event.events.ClientShutdownEvent
import net.ccbluex.liquidbounce.event.events.ClientStartEvent
import net.ccbluex.liquidbounce.event.handler
import net.ccbluex.liquidbounce.features.blink.BlinkManager
import net.ccbluex.liquidbounce.features.command.CommandManager
import net.ccbluex.liquidbounce.features.global.GlobalManager
import net.ccbluex.liquidbounce.features.misc.FriendManager
import net.ccbluex.liquidbounce.features.misc.SelfDestruct
import net.ccbluex.liquidbounce.features.module.ModuleManager
import net.ccbluex.liquidbounce.features.spoofer.SpooferManager
import net.ccbluex.liquidbounce.lang.LanguageManager
import net.ccbluex.liquidbounce.render.FontManager
import net.ccbluex.liquidbounce.render.HAS_AMD_VEGA_APU
import net.ccbluex.liquidbounce.render.engine.BlurEffectRenderer
import net.ccbluex.liquidbounce.render.gui.ItemStackListRenderer
import net.ccbluex.liquidbounce.render.gui.indicator.IndicatorRenderer
import net.ccbluex.liquidbounce.utils.aiming.PostRotationExecutor
import net.ccbluex.liquidbounce.utils.aiming.RotationManager
import net.ccbluex.liquidbounce.utils.block.ChunkScanner
import net.ccbluex.liquidbounce.utils.client.GitInfo
import net.ccbluex.liquidbounce.utils.client.InteractionTracker
import net.ccbluex.liquidbounce.utils.client.KillDeathTracker
import net.ccbluex.liquidbounce.utils.client.PlayerStatisticsTracker
import net.ccbluex.liquidbounce.utils.client.ServerObserver
import net.ccbluex.liquidbounce.utils.client.Timer
import net.ccbluex.liquidbounce.utils.client.clientIdentifier
import net.ccbluex.liquidbounce.utils.client.error.ErrorHandler
import net.ccbluex.liquidbounce.utils.client.error.ErrorScreen
import net.ccbluex.liquidbounce.utils.client.mc
import net.ccbluex.liquidbounce.utils.combat.CombatManager
import net.ccbluex.liquidbounce.utils.combat.TotemPopTracker
import net.ccbluex.liquidbounce.utils.entity.RenderedEntities
import net.ccbluex.liquidbounce.utils.input.InputTracker
import net.ccbluex.liquidbounce.utils.inventory.EnderChestInventoryTracker
import net.ccbluex.liquidbounce.utils.inventory.InventoryManager
import net.ccbluex.liquidbounce.utils.io.readText
import net.ccbluex.liquidbounce.utils.kotlin.EventPriorityConvention.READ_FINAL_STATE
import net.ccbluex.liquidbounce.utils.kotlin.Minecraft
import net.ccbluex.liquidbounce.utils.network.LocalPlayerFallDamageTracker
import net.ccbluex.liquidbounce.utils.network.PositionPacketSeparator
import net.minecraft.client.gui.screens.TitleScreen
import net.minecraft.resources.Identifier
import net.minecraft.server.packs.resources.PreparableReloadListener
import net.minecraft.server.packs.resources.ReloadableResourceManager
import java.io.InputStream
import java.util.concurrent.CancellationException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor
import kotlin.time.measureTime
import net.minecraft.util.Unit as MinecraftUnit

@Suppress("TooManyFunctions")
object LiquidBounce : EventListener {

    const val CLIENT_NAME = "LiquidBounce"
    const val CLIENT_AUTHOR = "CCBlueX"

    private object Client : Config("Client") {
        val version = text("Version", GitInfo.version())
            .immutable()
        val commit = text("Commit", GitInfo.get("git.commit.id.abbrev")?.let { "git-$it" } ?: "unknown")
            .immutable()
        val branch = text("Branch", GitInfo.branch())
            .immutable()

        init {
            ConfigSystem.root(this)

            version.onChange { previousVersion ->
                runCatching {
                    ConfigSystem.backup("automatic_${previousVersion}-${version.inner}")
                }.onFailure {
                    logger.error("Unable to create backup", it)
                }

                previousVersion
            }
        }
    }

    val clientVersion by Client.version
    val clientCommit by Client.commit
    val clientBranch by Client.branch

    const val IN_DEVELOPMENT = true

    val logger get() = net.ccbluex.liquidbounce.utils.client.logger

    var isInitialized = false
        private set

    var hasStartedLate = false
        internal set

    @JvmStatic
    fun identifier(path: String): Identifier = clientIdentifier(path)

    @JvmStatic
    fun resource(path: String): InputStream =
        LiquidBounce::class.java.getResourceAsStream("/resources/liquidbounce/$path")
            ?: throw IllegalArgumentException("Resource $path not found")

    @JvmStatic
    fun resourceToString(path: String): String =
        resource(path).use { it.readText() }

    private var initialization: CompletableFuture<Void?>? = null

    @OptIn(InternalCoroutinesApi::class)
    internal fun enable(
        workerDispatcher: CoroutineDispatcher,
        renderThreadDispatcher: CoroutineDispatcher,
    ): CompletableFuture<Void?> = initialization ?: CoroutineScope(
        renderThreadDispatcher + CoroutineName("$CLIENT_NAME Initializer")
    ).future<Void?> {
        if (isInitialized) {
            return@future null
        }

        RenderSystem.assertOnRenderThread()
        check(!Dispatchers.Main.isMissing())

        Client
        loadManagers(renderThreadDispatcher)
        registerFeatures()
        loadResources(workerDispatcher)
        startGui(renderThreadDispatcher)

        Runtime.getRuntime().addShutdownHook(Thread(::disable))

        if (HAS_AMD_VEGA_APU) {
            logger.info("AMD Vega iGPU detected, enabling different line smooth handling.")
        }

        if (!ConfigSystem.isFirstLaunch && !Client.jsonFile.exists()) {
            runCatching {
                ConfigSystem.backup("automatic_${Client.version.inner}")
            }.onFailure {
                logger.error("Unable to create backup", it)
            }
        }

        ConfigSystem.loadAll()

        isInitialized = true
        logger.info("$CLIENT_NAME has been successfully initialized.")
        null
    }.also {
        initialization = it
    }.exceptionally { throwable ->
        if (throwable is CancellationException) {
            return@exceptionally null
        }
        ErrorHandler.fatal(throwable, additionalMessage = "$CLIENT_NAME initializer")
    }

    private suspend fun loadManagers(
        renderThreadDispatcher: CoroutineDispatcher,
    ) = withContext(renderThreadDispatcher) {
        ConfigSystem
        RenderedEntities
        ChunkScanner
        InputTracker

        ModuleManager
        CommandManager

        RotationManager
        BlinkManager
        Timer
        LocalPlayerFallDamageTracker
        PositionPacketSeparator
        InteractionTracker
        CombatManager
        TotemPopTracker
        FriendManager
        InventoryManager
        EnderChestInventoryTracker
        ConfigSystem.root(SpooferManager)
        ConfigSystem.root(GlobalManager)
        PostRotationExecutor
        ServerObserver
        KillDeathTracker
        PlayerStatisticsTracker
        ItemStackListRenderer
        IndicatorRenderer
    }

    private fun registerFeatures() {
        CommandManager.registerInbuilt()
        ModuleManager.registerInbuilt()
    }

    private suspend fun loadResources(
        dispatcher: CoroutineDispatcher,
    ) = withContext(dispatcher) {
        LanguageManager.loadDefault()
    }

    private suspend fun startGui(
        dispatcher: CoroutineDispatcher
    ) = withContext(dispatcher) {
        RenderSystem.assertOnRenderThread()

        BlurEffectRenderer
        ConfigSystem.load(GlobalManager)

        val glyphManager = FontManager.prepareGlyphManager()
        val duration = measureTime {
            FontManager.createGlyphManager(glyphManager)
        }
        logger.info("Completed loading fonts in ${duration.inWholeMilliseconds} ms.")
        logger.info("Fonts: [ ${FontManager.fontFaces.keys.joinToString()} ]")
    }

    private var hasInit = false
    private var initFailure: Throwable? = null

    fun init() {
        if (hasInit) {
            initFailure?.let { throw it }
            return
        }
        hasInit = true
        hasStartedLate = mc.isGameLoadFinished
        try {
            runCatching(::register).onFailure {
                ErrorHandler.fatal(it, additionalMessage = "Client start")
            }
            if (hasStartedLate) {
                mc.resizeGui()
                val initialization = enable(Dispatchers.Default, Dispatchers.Minecraft.immediate)
                initialization.getNow(null)
                initialization.thenRunAsync({
                    if (isInitialized) {
                        mc.reloadResourcePacks()
                    }
                }, mc)
            }
        } catch (e: Throwable) {
            initFailure = e
            runCatching { EventManager.callEvent(ClientShutdownEvent) }.onFailure(e::addSuppressed)
            throw e
        }
    }

    private fun register() {
        logger.info("Launching $CLIENT_NAME v$clientVersion by $CLIENT_AUTHOR")
        logger.info("Client Version: $clientVersion ($clientCommit)")
        logger.info("Client Branch: $clientBranch")
        logger.info("Operating System: ${System.getProperty("os.name")} (${System.getProperty("os.version")})")
        logger.info("Java Version: ${System.getProperty("java.version")}")
        logger.info("Screen Resolution: ${mc.window.screenWidth}x${mc.window.screenHeight}")
        logger.info("Refresh Rate: ${mc.window.activeVideoMode?.refreshRate} Hz")

        EventManager

        val resourceManager = mc.resourceManager
        if (resourceManager is ReloadableResourceManager) {
            resourceManager.registerReloadListener(ClientResourceReloader)
        } else {
            logger.warn("Failed to register resource reloader!")
            enable(
                workerDispatcher = Dispatchers.Default,
                renderThreadDispatcher = Dispatchers.Main,
            )
        }
    }

    private var isDisabled = false

    fun disable() {
        if (isDisabled) {
            return
        }
        isDisabled = true
        initialization?.cancel(true)
        val keepsRunning = mc.isRunning && RenderSystem.isOnRenderThread()
        if (keepsRunning) {
            ErrorScreen.dismiss()
        }

        if (isInitialized) {
            isInitialized = false
            logger.info("Shutting down client...")

            ChunkScanner.stopThread()
            if (RenderSystem.isOnRenderThread()) {
                FontManager.closeGlyphManager()
            }
            EventManager.unregisterAll()
            ConfigSystem.storeAll()
        }

        if (keepsRunning) {
            leaveGame()
        }
    }

    private fun leaveGame() {
        SelfDestruct.isDestructed = true
        val classLoader = javaClass.classLoader
        if (mc.gui.overlay()?.javaClass?.classLoader == classLoader) {
            mc.gui.setOverlay(null)
        }
        SelfDestruct.restoreVanilla()
        if (mc.gui.screen()?.javaClass?.classLoader == classLoader) {
            mc.gui.setScreen(if (mc.level == null) TitleScreen() else null)
        }
        SelfDestruct.removeTraces()
        SelfDestruct.disableModules()

        (mc.resourceManager as? ReloadableResourceManager)?.listeners?.removeIf {
            it.javaClass.classLoader == classLoader
        }
        ioScope.cancel()
        renderScope.cancel()
        HttpClient.shutdown()
    }

    @Suppress("unused")
    private val startHandler = handler<ClientStartEvent> {
        init()
    }

    private object ClientResourceReloader : PreparableReloadListener {
        override fun reload(
            store: PreparableReloadListener.SharedState,
            prepareExecutor: Executor,
            synchronizer: PreparableReloadListener.PreparationBarrier,
            applyExecutor: Executor
        ): CompletableFuture<Void> {
            return synchronizer.wait(MinecraftUnit.INSTANCE)
                .thenCompose {
                    val prepareDispatcher = prepareExecutor.asCoroutineDispatcher()
                    val applyDispatcher = applyExecutor.asCoroutineDispatcher()
                    enable(
                        workerDispatcher = prepareDispatcher,
                        renderThreadDispatcher = applyDispatcher,
                    )
                }
        }

        override fun getName() = CLIENT_NAME
    }

    @Suppress("unused")
    private val shutdownHandler = handler<ClientShutdownEvent>(priority = READ_FINAL_STATE) {
        disable()
    }

}

fun initInRunningGame() {
    if (mc.isGameLoadFinished) {
        LiquidBounce.init()
    }
}
