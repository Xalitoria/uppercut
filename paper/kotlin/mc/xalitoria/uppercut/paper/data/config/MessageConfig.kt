package mc.xalitoria.uppercut.paper.data.config

import com.charleskorn.kaml.YamlComment
import com.xalitoria.util.serial.message.State
import com.xalitoria.util.strings.CommandMessages
import com.xalitoria.util.strings.SafeFiller
import com.xalitoria.util.strings.TimeWords
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private const val HEAD = "{#a0a>}&lUPPERCUT{#fff<} &7>"

private const val PREFIX = "$HEAD "

/**
 * Every message the plugin sends, stored in `language/<language>.yml`. Player-supplied text passes through [SafeFiller]
 * before formatting so untrusted input cannot inject color codes or MiniMessage tags.
 */
@Serializable
data class MessageConfig(
    val commands: Commands = Commands(),
    val uppercut: Uppercut = Uppercut(),
    val toggle: Toggle = Toggle(),
    @YamlComment("Time unit words used when formatting durations.")
    val words: TimeWords = TimeWords(),
) {
    /** Generic command, help, reload, and error templates. */
    @Serializable
    data class Commands(
        @SerialName("no-permission")
        val noPermission: String = CommandMessages.NO_PERMISSION,
        @SerialName("player-only")
        val playerOnly: String = CommandMessages.PLAYER_ONLY,
        @YamlComment("Placeholders: {name}")
        @SerialName("player-not-online")
        private val playerNotOnline: String = CommandMessages.PLAYER_NOT_ONLINE_NAME,
        @YamlComment("Placeholders: {usage}")
        private val usage: String = CommandMessages.USAGE,
        @YamlComment("Placeholders: {label}")
        private val help: String = """
            $HEAD ${CommandMessages.HELP_TITLE}
            &d/{label} &rtoggle [true|false] &7- toggle whether players can uppercut you
        """.trimIndent(),
        @YamlComment("Placeholders: {label}")
        @SerialName("others-help")
        private val othersHelp: String = "&d/{label} &rtoggle [true|false] <player> &7- toggle uppercuts for another player",
        @YamlComment("Placeholders: {label}")
        @SerialName("reload-help")
        private val reloadHelp: String = "&d/{label} &rreload &7- reload configuration and language files",
        @YamlComment("Placeholders: {label}")
        @SerialName("debug-help")
        private val debugHelp: String = "&d/{label} &rdebug &7- toggle debug logging",
        val reload: String = CommandMessages.RELOAD_PASS,
        @YamlComment("Placeholders: {reason}")
        @SerialName("reload-failed")
        private val reloadFailed: String = CommandMessages.RELOAD_FAIL,
        @YamlComment("Shown when /<command> debug turns debug logging on or off.")
        val debug: State = State(CommandMessages.DEBUG_ON, CommandMessages.DEBUG_OFF),
        @SerialName("unexpected-error")
        val unexpectedError: String = CommandMessages.UNEXPECTED_ERROR,
    ) {
        fun playerNotOnline(filler: SafeFiller, name: String): String = filler.fill(playerNotOnline, "name" to name)
        fun usage(filler: SafeFiller, text: String): String = filler.fill(usage, "usage" to text)
        fun reloadFailed(filler: SafeFiller, reason: String): String = filler.fill(reloadFailed, "reason" to reason)
        fun help(filler: SafeFiller, label: String, canToggleOthers: Boolean, canReload: Boolean, admin: Boolean): String = buildString {
            append(filler.fill(help, "label" to label))
            if (canToggleOthers) append('\n').append(filler.fill(othersHelp, "label" to label))
            if (canReload || admin) append('\n').append(filler.fill(reloadHelp, "label" to label))
            if (admin) append('\n').append(filler.fill(debugHelp, "label" to label))
        }
    }

    /** Messages shown to the puncher and target when an uppercut lands. Set either side to null to silence it. */
    @Serializable
    data class Uppercut(
        @YamlComment("Placeholders: {target}, {puncher}")
        private val puncher: String? = "&bYou uppercut &f{target} &binto the air &d>:3",
        @YamlComment("Placeholders: {puncher}, {target}")
        private val target: String? = "&bYou were uppercut by &f{puncher} &d>:3",
    ) {
        fun puncher(filler: SafeFiller, puncherName: String, targetName: String): String? =
            puncher?.let { filler.fill(it, "puncher" to puncherName, "target" to targetName) }

        fun target(filler: SafeFiller, puncherName: String, targetName: String): String? =
            target?.let { filler.fill(it, "puncher" to puncherName, "target" to targetName) }
    }

    /** Messages shown when uppercuts are enabled or disabled for yourself or another player. */
    @Serializable
    data class Toggle(
        @SerialName("self-enabled")
        val selfEnabled: String = "$PREFIX&bPlayers &acan now &buppercut you!",
        @SerialName("self-disabled")
        val selfDisabled: String = "$PREFIX&bPlayers &ccannot &buppercut you!",
        @YamlComment("Placeholders: {target}")
        @SerialName("other-enabled")
        private val otherEnabled: String = "$PREFIX&bEnabled uppercuts for &f{target}&b!",
        @YamlComment("Placeholders: {target}")
        @SerialName("other-disabled")
        private val otherDisabled: String = "$PREFIX&bDisabled uppercuts for &f{target}&b!",
    ) {
        fun self(enabled: Boolean): String = if (enabled) selfEnabled else selfDisabled
        fun other(filler: SafeFiller, target: String, enabled: Boolean): String =
            filler.fill(if (enabled) otherEnabled else otherDisabled, "target" to target)
    }
}
