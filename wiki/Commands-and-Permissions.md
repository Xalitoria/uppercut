# Commands and Permissions

Players use `/uppercut toggle` to control whether others can launch them, while staff and admins can toggle other online players, reload configuration, and toggle debug logging.

## Commands

**Main command:** `/uppercut`

| Command | Permission | Description |
|---|---|---|
| `/uppercut` | Any Uppercut command permission | Shows help lines matching the sender's permissions. |
| `/uppercut help` | Any Uppercut command permission | Same as `/uppercut`. |
| `/uppercut toggle` | `uppercut.toggle` | Flips your own uppercut state on or off (player only). |
| `/uppercut toggle <true\|false>` | `uppercut.toggle` | Explicitly enables (`true`/`on`) or disables (`false`/`off`) uppercuts on yourself (player only). |
| `/uppercut toggle <player>` | `uppercut.toggle.others` | Flips uppercuts on or off for another online player. |
| `/uppercut toggle <true\|false> <player>` | `uppercut.toggle.others` | Explicitly sets uppercuts on or off for another online player. Also accepts `<player> <true\|false>`. |
| `/uppercut reload` | `uppercut.reload` or `uppercut.admin` | Validates and reloads `config.yml` and the active language file, clearing all active cooldowns. |
| `/uppercut debug` | `uppercut.admin` | Toggles debug logging on or off until the next reload or restart. |

> [!NOTE]
> - `/uppercut toggle` accepts `true`, `false`, `on`, and `off` (case-insensitive) in either argument order: `/uppercut toggle false Steve` and `/uppercut toggle Steve false` work identically.
> - Online player lookups and tab-completion respect vanish visibility (`canSee`), so vanished players are hidden from senders who cannot see them.
> - Console can run `/uppercut help`, `/uppercut toggle <player> [true|false]`, `/uppercut reload`, and `/uppercut debug`.

## Common Examples

- Flip whether players can uppercut you: `/uppercut toggle`
- Explicitly disable uppercuts on yourself: `/uppercut toggle false` *(or `/uppercut toggle off`)*
- Explicitly enable uppercuts on yourself: `/uppercut toggle true` *(or `/uppercut toggle on`)*
- Disable uppercuts for Steve: `/uppercut toggle false Steve` *(or `/uppercut toggle Steve off`)*
- Reload `config.yml` and `language/<language>.yml`: `/uppercut reload`
- Toggle runtime debug logging: `/uppercut debug`

**What you see in-game for `/uppercut help` (as an admin):**

```text
UPPERCUT > HELP
/uppercut toggle [true|false] - toggle whether players can uppercut you
/uppercut toggle [true|false] <player> - toggle uppercuts for another player
/uppercut reload - reload configuration and language files
/uppercut debug - toggle debug logging
```

**What you see in-game for `/uppercut toggle false Steve`:**

```text
UPPERCUT > Disabled uppercuts for Steve!
```

## Permissions

| Permission | Default | Grants |
|---|---|---|
| `uppercut.puncher` | `op` | Allows uppercutting players who hold `uppercut.target` and have uppercuts enabled. |
| `uppercut.target` | `op` | Allows being uppercut by players who hold `uppercut.puncher`. |
| `uppercut.toggle` | `true` | Allows `/uppercut toggle [true\|false]` for yourself. |
| `uppercut.toggle.others` | `op` | Allows `/uppercut toggle [true\|false] <player>` for other online players. |
| `uppercut.toggle.persist` | `op` | Saves a player's toggled-off state to `toggled.yml` across server restarts. |
| `uppercut.reload` | `op` | Allows `/uppercut reload`. |
| `uppercut.admin` | `op` | Allows `/uppercut reload` and `/uppercut debug`. |

> [!TIP]
> Uppercut checks `uppercut.puncher` on the attacker and `uppercut.target` + toggle state on the victim. Disabling uppercuts with `/uppercut toggle false` prevents others from launching you, while still letting you uppercut other eligible targets if you hold `uppercut.puncher`.

## Quick LuckPerms Setup

### Lobby Setup: VIPs Punch Staff (with Persistent Staff Toggles)

Allow VIP donors to uppercut staff members, and let staff save their toggle preference across restarts:

```text
/lp group vip permission set uppercut.puncher true
/lp group staff permission set uppercut.target true
/lp group staff permission set uppercut.toggle.persist true
```

### Hub Free-for-All: Everyone Can Uppercut Everyone

```text
/lp group default permission set uppercut.puncher true
/lp group default permission set uppercut.target true
```

### Admin Commands and Toggling Others

```text
/lp group admin permission set uppercut.admin true
/lp group admin permission set uppercut.toggle.others true
```

### Restrict Toggling on a Specific Group

Because `uppercut.toggle` defaults to `true`, explicitly negate it if you want a group to always remain punchable:

```text
/lp group staff permission set uppercut.toggle false
```
