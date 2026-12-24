package mc.xalitoria.uppercut.paper.data.constants

/** Permission node constants for Uppercut actions and commands. */
object Permissions {
    /** Allows uppercutting players who hold [TARGET] and have uppercuts enabled. */
    const val PUNCHER = "uppercut.puncher"

    /** Allows other players with [PUNCHER] to uppercut this player. */
    const val TARGET = "uppercut.target"

    /** Allows toggling whether other players can uppercut you (`/uppercut toggle`). */
    const val TOGGLE = "uppercut.toggle"

    /** Allows toggling uppercuts for other players (`/uppercut toggle <player>`). */
    const val TOGGLE_OTHERS = "uppercut.toggle.others"

    /** Persists a player's toggled-off state in `toggled.yml` across server restarts. */
    const val TOGGLE_PERSIST = "uppercut.toggle.persist"

    /** Allows reloading configuration and language files (`/uppercut reload`). */
    const val RELOAD = "uppercut.reload"

    /** Allows all administrative commands (`/uppercut reload`, `/uppercut debug`). */
    const val ADMIN = "uppercut.admin"
}
