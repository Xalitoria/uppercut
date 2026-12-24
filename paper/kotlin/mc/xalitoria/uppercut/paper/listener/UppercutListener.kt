package mc.xalitoria.uppercut.paper.listener

import com.xalitoria.util.message.send
import com.xalitoria.util.paper.runTask
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent
import mc.xalitoria.uppercut.paper.Uppercut
import mc.xalitoria.uppercut.paper.Uppercut.Companion.debug
import mc.xalitoria.uppercut.paper.data.constants.Permissions
import mc.xalitoria.uppercut.paper.service.PlayerRef
import org.bukkit.Bukkit
import org.bukkit.Sound
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageEvent
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.util.Vector

/** Handles player attacks, landing fall-damage protection, and quit cleanup on Paper and Folia. */
class UppercutListener(private val plugin: Uppercut) : Listener {

    @EventHandler(ignoreCancelled = true)
    fun onAttack(event: PrePlayerAttackEntityEvent) {
        val puncher = event.player
        val target = event.attacked as? Player ?: return
        if (target.uniqueId == puncher.uniqueId) return
        if (!puncher.hasPermission(Permissions.PUNCHER)) return

        val puncherRef = PlayerRef(puncher.uniqueId, puncher.name)
        // Folia: touch target state and world effects strictly on target's owning region thread.
        if (Bukkit.isOwnedByCurrentRegion(target)) {
            launch(puncher, puncherRef, target)
        } else {
            target.runTask(plugin) { launch(puncher, puncherRef, target) }
        }
    }

    @EventHandler(ignoreCancelled = true)
    fun onFallDamage(event: EntityDamageEvent) {
        if (event.cause != FALL) return
        val player = event.entity as? Player ?: return
        if (plugin.service.consumeFallProtection(player.uniqueId)) {
            event.isCancelled = true
        }
    }

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) {
        val player = event.player
        if (plugin.service.onQuit(player.uniqueId, player.hasPermission(Permissions.TOGGLE_PERSIST))) {
            plugin.saveTogglesAsync()
        }
    }

    private fun launch(puncher: Player, puncherRef: PlayerRef, target: Player) {
        if (!target.isOnline || target.gameMode == SPECTATOR) return
        val targetRef = PlayerRef(target.uniqueId, target.name)
        val cfg = plugin.config.data
        val accepted = plugin.service.tryUppercut(
            puncher = puncherRef,
            target = targetRef,
            puncherHasPermission = true,
            targetHasPermission = target.hasPermission(Permissions.TARGET),
            cooldownMillis = cfg.cooldownMillis,
            nowMillis = System.currentTimeMillis(),
        )
        if (!accepted) return

        val location = target.location
        target.world.spawnParticle(EXPLOSION_EMITTER, location, 1)
        target.world.playSound(location, Sound.ENTITY_GENERIC_EXPLODE, 1.0f, 1.0f)
        target.velocity = Vector(0.0, cfg.power, 0.0)
        debug("{0} uppercut {1} (power={2})", puncherRef.name, targetRef.name, cfg.power)

        val msg = plugin.messageConfig.data.uppercut
        val filler = plugin.filler
        msg.target(filler, puncherRef.name, targetRef.name)?.let { text ->
            target send plugin.parsePlaceholders(target, text)
        }
        msg.puncher(filler, puncherRef.name, targetRef.name)?.let { text ->
            if (!plugin.hasPlaceholders || Bukkit.isOwnedByCurrentRegion(puncher)) {
                if (puncher.isOnline) puncher send plugin.parsePlaceholders(puncher, text)
            } else {
                puncher.runTask(plugin) {
                    if (puncher.isOnline) puncher send plugin.parsePlaceholders(puncher, text)
                }
            }
        }
    }
}
