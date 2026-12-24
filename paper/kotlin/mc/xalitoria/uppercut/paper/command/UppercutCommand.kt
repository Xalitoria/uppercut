package mc.xalitoria.uppercut.paper.command

import com.mojang.brigadier.Command
import com.mojang.brigadier.arguments.StringArgumentType
import com.mojang.brigadier.builder.ArgumentBuilder
import com.mojang.brigadier.builder.LiteralArgumentBuilder
import com.mojang.brigadier.context.CommandContext
import com.xalitoria.util.message.fail
import com.xalitoria.util.message.pass
import com.xalitoria.util.message.send
import com.xalitoria.util.paper.findOnlinePlayer
import com.xalitoria.util.paper.hasAnyPermission
import com.xalitoria.util.paper.isVisibleTo
import com.xalitoria.util.paper.runTask
import com.xalitoria.util.paper.suggestMatching
import com.xalitoria.util.paper.visiblePlayerNames
import io.papermc.paper.command.brigadier.CommandSourceStack
import io.papermc.paper.command.brigadier.Commands.argument
import io.papermc.paper.command.brigadier.Commands.literal
import mc.xalitoria.uppercut.paper.Uppercut
import mc.xalitoria.uppercut.paper.data.constants.Permissions
import mc.xalitoria.uppercut.paper.service.UppercutService
import org.bukkit.Bukkit
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player

/** `/uppercut`: player toggle and administrative commands. */
class UppercutCommand(private val plugin: Uppercut) {
    val label = LABEL
    val aliases: List<String> = []
    val description = "Toggle uppercuts or manage Uppercut"

    private val msg get() = plugin.messageConfig.data

    private fun <T : ArgumentBuilder<CommandSourceStack, T>> T.executor(block: CommandContext<CommandSourceStack>.(CommandSender) -> Unit): T =
        executes { context ->
            val sender = context.source.sender
            try {
                context.block(sender)
            } catch (e: Exception) {
                plugin.logger.fail("Failed to run a command of ${sender.name}", e)
                sender fail msg.commands.unexpectedError
            }
            Command.SINGLE_SUCCESS
        }

    /** Builds the Paper-Brigadier command tree for `/uppercut`. */
    fun builder(): LiteralArgumentBuilder<CommandSourceStack> = literal(label)
        .requires { it.sender.hasAnyPermission(Permissions.TOGGLE, Permissions.TOGGLE_OTHERS, Permissions.RELOAD, Permissions.ADMIN) }
        .executor { help(it) }
        .then(literal("help").executor { help(it) })
        .then(toggle())
        .then(literal("reload")
            .requires { it.sender.hasAnyPermission(Permissions.RELOAD, Permissions.ADMIN) }
            .executor { reload(it) }
        )
        .then(literal("debug")
            .requires { it.sender.hasPermission(Permissions.ADMIN) }
            .executor { it send msg.commands.debug.get(plugin.toggleDebug()) }
        )

    private fun toggle(): LiteralArgumentBuilder<CommandSourceStack> = literal("toggle")
        .requires { it.sender.hasAnyPermission(Permissions.TOGGLE, Permissions.TOGGLE_OTHERS) }
        .executor { runToggle(it, []) }
        .then(argument("first", StringArgumentType.word())
            .suggests { context, builder ->
                val sender = context.source.sender
                val candidates = buildList {
                    if (sender.hasAnyPermission(Permissions.TOGGLE, Permissions.TOGGLE_OTHERS)) {
                        add("true")
                        add("false")
                    }
                    if (sender.hasPermission(Permissions.TOGGLE_OTHERS)) {
                        addAll(plugin.server.visiblePlayerNames(sender))
                    }
                }
                builder.suggestMatching(candidates)
            }
            .executor { runToggle(it, [getArgument("first", String::class.java)]) }
            .then(argument("second", StringArgumentType.word())
                .requires { it.sender.hasPermission(Permissions.TOGGLE_OTHERS) }
                .suggests { context, builder ->
                    val first = context.getArgument("first", String::class.java)
                    val candidates = if (UppercutService.parseToggleState(first) != null) {
                        plugin.server.visiblePlayerNames(context.source.sender)
                    } else {
                        ["true", "false"]
                    }
                    builder.suggestMatching(candidates)
                }
                .executor {
                    runToggle(
                        it,
                        [
                            getArgument("first", String::class.java),
                            getArgument("second", String::class.java),
                        ],
                    )
                }
            )
        )

    private fun help(sender: CommandSender) {
        sender send msg.commands.help(
            filler = plugin.filler,
            label = label,
            canToggleOthers = sender.hasPermission(Permissions.TOGGLE_OTHERS),
            canReload = sender.hasPermission(Permissions.RELOAD),
            admin = sender.hasPermission(Permissions.ADMIN),
        )
    }

    private fun reload(sender: CommandSender) {
        try {
            plugin.reload()
            sender pass msg.commands.reload
        } catch (e: Exception) {
            plugin.logger.fail("Failed to reload", e)
            sender fail msg.commands.reloadFailed(plugin.filler, e.message ?: e.javaClass.simpleName)
        }
    }

    private fun runToggle(sender: CommandSender, args: List<String>) {
        val parsed = UppercutService.parseToggleArgs(args)
        if (parsed == null) {
            val usage = if (sender.hasPermission(Permissions.TOGGLE_OTHERS)) "/$label toggle [true|false] [player]"
            else "/$label toggle [true|false]"
            sender fail msg.commands.usage(plugin.filler, usage)
            return
        }

        val targetName = parsed.targetName
        if (targetName == null) {
            val player = sender as? Player ?: return sender fail msg.commands.playerOnly
            if (!player.hasPermission(Permissions.TOGGLE)) return sender fail msg.commands.noPermission
            return applyToggle(sender, player, parsed.desiredState, isOther = false)
        }

        val target = plugin.server.findOnlinePlayer(targetName)?.takeIf { it.isVisibleTo(sender) }
            ?: return sender fail msg.commands.playerNotOnline(plugin.filler, targetName)
        val isOther = target != sender
        if (isOther && !sender.hasPermission(Permissions.TOGGLE_OTHERS)) return sender fail msg.commands.noPermission
        if (!isOther && !sender.hasPermission(Permissions.TOGGLE)) return sender fail msg.commands.noPermission
        applyToggle(sender, target, parsed.desiredState, isOther = isOther)
    }

    private fun applyToggle(sender: CommandSender, target: Player, desiredState: Boolean?, isOther: Boolean) {
        val action = {
            if (target.isOnline) {
                val update = plugin.service.toggles.apply(
                    uuid = target.uniqueId,
                    desiredState = desiredState,
                    persist = target.hasPermission(Permissions.TOGGLE_PERSIST),
                )
                if (update.persistedChanged) plugin.saveTogglesAsync()
                val text = if (isOther) msg.toggle.other(plugin.filler, target.name, update.enabled)
                else msg.toggle.self(update.enabled)
                sender send text
            }
        }
        // Folia: check target's "persist" permission on target's owning region thread.
        if (Bukkit.isOwnedByCurrentRegion(target)) action()
        else target.runTask(plugin) { action() }
    }

    companion object {
        const val LABEL = "uppercut"
    }
}
