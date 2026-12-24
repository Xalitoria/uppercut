package mc.xalitoria.uppercut.paper.service

import mc.xalitoria.uppercut.paper.data.ToggleStore
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/** Lightweight snapshot of a player involved in an uppercut, safe to read across threads without holding entity refs. */
data class PlayerRef(
    val uuid: UUID,
    val name: String,
)

/** Parsed arguments for `/uppercut toggle`. */
data class ToggleArgs(
    val targetName: String?,
    val desiredState: Boolean?,
)

/**
 * Pure runtime state and rules for Uppercut: cooldowns, fall-damage protection, toggle state, and last-uppercut
 * tracking for placeholders.
 */
class UppercutService(val toggles: ToggleStore) {
    private val cooldowns = ConcurrentHashMap<UUID, Long>()
    private val noFallDamage: MutableSet<UUID> = ConcurrentHashMap.newKeySet()
    private val lastPunchedBy = ConcurrentHashMap<UUID, PlayerRef>()
    private val lastTargeted = ConcurrentHashMap<UUID, PlayerRef>()

    /** Returns `true` when [targetUuid] is allowed to be uppercut at [nowMillis]. */
    fun canUppercut(
        puncherHasPermission: Boolean,
        targetHasPermission: Boolean,
        targetUuid: UUID,
        nowMillis: Long,
    ): Boolean = puncherHasPermission &&
        targetHasPermission &&
        toggles.isEnabled(targetUuid) &&
        cooldowns.getOrDefault(targetUuid, 0L) < nowMillis

    /**
     * Atomically checks eligibility and records an uppercut of [target] by [puncher].
     *
     * Returns `true` if the uppercut was accepted and state was updated.
     */
    fun tryUppercut(
        puncher: PlayerRef,
        target: PlayerRef,
        puncherHasPermission: Boolean,
        targetHasPermission: Boolean,
        cooldownMillis: Long,
        nowMillis: Long,
    ): Boolean {
        if (!puncherHasPermission || !targetHasPermission || toggles.isDisabled(target.uuid)) return false
        var accepted = false
        cooldowns.compute(target.uuid) { _, expiresAt ->
            if (expiresAt != null && expiresAt >= nowMillis) {
                expiresAt
            } else {
                accepted = true
                nowMillis + cooldownMillis
            }
        }
        if (!accepted) return false
        lastTargeted[puncher.uuid] = target
        lastPunchedBy[target.uuid] = puncher
        noFallDamage.add(target.uuid)
        return true
    }

    /** Consumes pending fall-damage protection for [uuid], returning `true` if fall damage should be canceled. */
    fun consumeFallProtection(uuid: UUID): Boolean = noFallDamage.remove(uuid)

    /** Clears transient cooldown and fall-protection state for [uuid] on disconnect and syncs toggle persistence. */
    fun onQuit(uuid: UUID, hasPersistPermission: Boolean): Boolean {
        cooldowns.remove(uuid)
        noFallDamage.remove(uuid)
        return toggles.sync(uuid, hasPersistPermission)
    }

    /** Clears all active cooldowns (called on `/uppercut reload`). */
    fun clearCooldowns() {
        cooldowns.clear()
    }

    /** Returns `true` if [uuid] currently allows being uppercut. */
    fun isToggledOn(uuid: UUID): Boolean = toggles.isEnabled(uuid)

    /** Returns the remaining cooldown for [uuid] in milliseconds (`0` when ready). */
    fun remainingCooldownMillis(uuid: UUID, nowMillis: Long): Long =
        (cooldowns.getOrDefault(uuid, 0L) - nowMillis).coerceAtLeast(0L)

    /** Returns `true` if [uuid] has uppercuts enabled and is not on cooldown at [nowMillis]. */
    fun isPunchable(uuid: UUID, nowMillis: Long): Boolean =
        toggles.isEnabled(uuid) && remainingCooldownMillis(uuid, nowMillis) == 0L

    /** Returns the player who most recently uppercut [targetUuid], or `null`. */
    fun lastPuncherOf(targetUuid: UUID): PlayerRef? = lastPunchedBy[targetUuid]

    /** Returns the player most recently uppercut by [puncherUuid], or `null`. */
    fun lastTargetOf(puncherUuid: UUID): PlayerRef? = lastTargeted[puncherUuid]

    companion object {
        /** Parses `true`/`on` or `false`/`off` case-insensitively, or `null` for any other token. */
        fun parseToggleState(arg: String): Boolean? = when (arg.lowercase()) {
            "true", "on" -> true
            "false", "off" -> false
            else -> null
        }

        /**
         * Parses zero, one, or two arguments after `toggle`, accepting either `[true|false] [player]` or
         * `[player] [true|false]`. Returns `null` when the argument combination is invalid.
         */
        fun parseToggleArgs(args: List<String>): ToggleArgs? = when (args.size) {
            0 -> ToggleArgs(targetName = null, desiredState = null)
            1 -> {
                val state = parseToggleState(args[0])
                if (state != null) ToggleArgs(targetName = null, desiredState = state)
                else ToggleArgs(targetName = args[0], desiredState = null)
            }
            2 -> {
                val first = parseToggleState(args[0])
                val second = parseToggleState(args[1])
                when {
                    first != null && second == null -> ToggleArgs(targetName = args[1], desiredState = first)
                    first == null && second != null -> ToggleArgs(targetName = args[0], desiredState = second)
                    else -> null
                }
            }
            else -> null
        }
    }
}
