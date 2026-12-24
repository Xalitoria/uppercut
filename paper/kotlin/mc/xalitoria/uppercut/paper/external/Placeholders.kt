package mc.xalitoria.uppercut.paper.external

import me.clip.placeholderapi.PlaceholderAPI
import org.bukkit.entity.Player

/** PlaceholderAPI wrapper isolated in its own class, so the plugin loads cleanly without PlaceholderAPI installed. */
object Placeholders {
    /** Expands PlaceholderAPI placeholders in [text] for [player] when any `%` token is present. */
    fun parse(player: Player, text: String): String =
        if ('%' in text) PlaceholderAPI.setPlaceholders(player, text) else text
}
