package mc.xalitoria.uppercut.paper.external

import mc.xalitoria.uppercut.paper.Uppercut
import me.clip.placeholderapi.PlaceholderAPI
import me.clip.placeholderapi.expansion.PlaceholderExpansion
import org.bukkit.OfflinePlayer

/**
 * PlaceholderAPI expansion (`%uppercut_...%`) answering toggle state, punchability, cooldown, and last puncher/target
 * purely from the in-memory state.
 */
class UppercutExpansion(private val plugin: Uppercut) : PlaceholderExpansion() {
    override fun getIdentifier(): String = "uppercut"
    override fun getAuthor(): String = "Xalitoria"
    override fun getVersion(): String = plugin.pluginMeta.version
    override fun persist(): Boolean = true

    override fun onRequest(offline: OfflinePlayer?, params: String): String? {
        offline ?: return null
        val service = plugin.service
        val key = params.substringBefore('_').lowercase()
        val rest = params.substringAfter('_', "")
        return when (key) {
            "puncher" -> {
                val puncher = service.lastPuncherOf(offline.uniqueId) ?: return ""
                if (rest.isEmpty()) puncher.name
                else PlaceholderAPI.setBracketPlaceholders(plugin.server.getOfflinePlayer(puncher.uuid), rest)
            }
            "target" -> {
                val target = service.lastTargetOf(offline.uniqueId) ?: return ""
                if (rest.isEmpty()) target.name
                else PlaceholderAPI.setBracketPlaceholders(plugin.server.getOfflinePlayer(target.uuid), rest)
            }
            "punchable" -> service.isPunchable(offline.uniqueId, System.currentTimeMillis()).toString()
            "toggled" -> service.isToggledOn(offline.uniqueId).toString()
            "cooldown" -> ((service.remainingCooldownMillis(offline.uniqueId, System.currentTimeMillis()) + 999) / 1000).toString()
            else -> null
        }
    }
}
