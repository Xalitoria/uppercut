package mc.xalitoria.uppercut.paper

import com.xalitoria.util.config.YamlFile
import com.xalitoria.util.message.fail
import com.xalitoria.util.paper.register
import com.xalitoria.util.paper.runTaskAsynchronously
import com.xalitoria.util.strings.SafeFiller
import com.xalitoria.util.strings.formatArgs
import com.xalitoria.util.strings.localeOf
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents
import mc.xalitoria.uppercut.paper.command.UppercutCommand
import mc.xalitoria.uppercut.paper.data.ToggleStore
import mc.xalitoria.uppercut.paper.data.config.MainConfig
import mc.xalitoria.uppercut.paper.data.config.MessageConfig
import mc.xalitoria.uppercut.paper.data.constants.Permissions
import mc.xalitoria.uppercut.paper.external.Placeholders
import mc.xalitoria.uppercut.paper.external.UppercutExpansion
import mc.xalitoria.uppercut.paper.listener.UppercutListener
import mc.xalitoria.uppercut.paper.service.UppercutService
import org.bukkit.entity.Player
import org.bukkit.permissions.Permission
import org.bukkit.permissions.PermissionDefault
import org.bukkit.plugin.java.JavaPlugin
import java.util.Locale

/** Paper/Folia entry point for Uppercut: loads configuration and persisted toggles, registers commands and listeners, and hooks PlaceholderAPI. */
class Uppercut : JavaPlugin() {
    @Volatile
    lateinit var config: YamlFile<MainConfig>
        private set

    @Volatile
    lateinit var messageConfig: YamlFile<MessageConfig>
        private set

    lateinit var service: UppercutService
        private set

    /** Fills `{name}` placeholders in language templates with locale-aware formatting and tag-injection escaping. */
    @Volatile
    var filler: SafeFiller = SafeFiller(Locale.US)
        private set

    /** Whether PlaceholderAPI is enabled on this server. */
    var hasPlaceholders: Boolean = false
        private set

    private var expansion: UppercutExpansion? = null
    private var debugOn = false

    override fun onEnable() {
        try {
            config = loadConfig()
            messageConfig = loadMessages(config.data)
            rebuildFiller()
        } catch (e: Exception) {
            logger.fail("The configuration is wrong; disabling.", e)
            server.pluginManager.disablePlugin(this)
            return
        }
        applyDebug()

        val toggles = ToggleStore(dataPath.resolve("toggled.yml")) { bad ->
            logger.warning("Ignoring invalid UUID in toggled.yml: $bad")
        }
        try {
            toggles.load()
        } catch (e: Exception) {
            logger.fail("Failed to load toggled.yml; disabling.", e)
            server.pluginManager.disablePlugin(this)
            return
        }
        service = UppercutService(toggles)

        val pm = server.pluginManager
        registerPermission(Permissions.TOGGLE, TRUE)
        registerPermission(Permissions.PUNCHER, OP)
        registerPermission(Permissions.TARGET, OP)
        registerPermission(Permissions.TOGGLE_OTHERS, OP)
        registerPermission(Permissions.TOGGLE_PERSIST, OP)
        registerPermission(Permissions.RELOAD, OP)
        registerPermission(Permissions.ADMIN, OP)

        hasPlaceholders = pm.isPluginEnabled("PlaceholderAPI")
        if (hasPlaceholders) {
            expansion = UppercutExpansion(this).also { it.register() }
        }

        pm.registerEvents(UppercutListener(this), this)

        val command = UppercutCommand(this)
        lifecycleManager.registerEventHandler(LifecycleEvents.COMMANDS) { event ->
            event.registrar().register(this, command.builder().build(), command.description, command.aliases)
        }
        debug("Enabled: placeholders={0}", hasPlaceholders)
    }

    override fun onDisable() {
        expansion?.unregister()
        expansion = null
        if (::service.isInitialized) {
            for (player in server.onlinePlayers) {
                service.toggles.sync(player.uniqueId, player.hasPermission(Permissions.TOGGLE_PERSIST))
            }
            try {
                service.toggles.saveSync()
            } catch (e: Exception) {
                logger.fail("Failed to save toggled.yml", e)
            }
        }
    }

    /**
     * Reloads `config.yml` and the configured language file, clearing active cooldowns. If either file is invalid, the
     * previously loaded configuration stays in use and an exception is thrown.
     */
    fun reload() {
        val newConfig = loadConfig()
        val newMessages = loadMessages(newConfig.data)
        config = newConfig
        messageConfig = newMessages
        rebuildFiller()
        applyDebug()
        service.clearCooldowns()
        debug("Reloaded")
    }

    /** Schedules an asynchronous write of `toggled.yml`, or writes synchronously if the plugin is disabling. */
    fun saveTogglesAsync() {
        if (!isEnabled) {
            service.toggles.saveSync()
            return
        }
        runTaskAsynchronously {
            try {
                service.toggles.saveSync()
            } catch (e: Exception) {
                logger.fail("Failed to save toggled.yml", e)
            }
        }
    }

    /** Expands PlaceholderAPI placeholders in [text] for [player] when PlaceholderAPI is installed. */
    fun parsePlaceholders(player: Player, text: String): String =
        if (hasPlaceholders) Placeholders.parse(player, text) else text

    /** Toggles runtime debug logging until the next reload and returns whether it is now enabled. */
    fun toggleDebug(): Boolean {
        debugOn = !debugOn
        updateDebugger()
        return debugOn
    }

    private fun registerPermission(node: String, default: PermissionDefault) {
        val pm = server.pluginManager
        if (pm.getPermission(node) == null) pm.addPermission(Permission(node, default))
    }

    private fun loadConfig(): YamlFile<MainConfig> {
        val file = YamlFile(dataPath.resolve("config.yml"), MainConfig.serializer(), ::MainConfig)
        file.loadValidated(MainConfig::validate)
        return file
    }

    private fun loadMessages(cfg: MainConfig): YamlFile<MessageConfig> {
        val file = YamlFile(dataPath.resolve("language", "${cfg.language}.yml"), MessageConfig.serializer(), ::MessageConfig)
        file.load()
        return file
    }

    private fun rebuildFiller() {
        filler = SafeFiller(localeOf(config.data.language), messageConfig.data.words)
    }

    private fun applyDebug() {
        debugOn = config.data.debug
        updateDebugger()
    }

    private fun updateDebugger() {
        debugger =
            if (debugOn) { message: String, args: Array<out Any?> -> logger.info(message.formatArgs(*args)) }
            else { _: String, _: Array<out Any?> -> }
    }

    companion object {
        private var debugger: (String, Array<out Any?>) -> Unit = { _, _ -> }

        /** Writes a formatted debug log entry when debug logging is enabled. */
        fun debug(message: String, vararg args: Any?) = debugger(message, args)
    }
}
