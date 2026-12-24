# Configuration

Uppercut stores its settings in `config.yml`, player-facing text in `language/<language>.yml`, and persisted toggles in `toggled.yml`. Default YAML files are generated on first startup and **your edits are never overwritten**. Any new keys added in future updates fall back to safe defaults until you add them.

## Configuration Files (`plugins/Uppercut/`)

| File | Purpose |
|---|---|
| `config.yml` | Core plugin settings: `debug`, `language`, `cooldown`, and `power`. |
| `language/en-us.yml` | Messages and time words for the active `language` (`en-us` by default). |
| `toggled.yml` | UUIDs of players with `uppercut.toggle.persist` who currently have uppercuts disabled. Created on first persistent save. |

## Main Configuration (`config.yml`)

Settings in `config.yml` are validated on startup and on `/uppercut reload`. If any value is invalid, `/uppercut reload` reports the error and keeps the previous working configuration active.

**File:** `plugins/Uppercut/config.yml`
```yaml
debug: false
language: en-us
# Minimum time before the same target can be uppercut again (for example, 30s, 1m, 0s).
cooldown: 30s
# Upward velocity applied to the target when uppercut.
power: 2.5
```

### Key Reference

| Key | Default | Validation | Description |
|---|---|---|---|
| `debug` | `false` | Boolean | Enables debug logs (`Enabled`, `Reloaded`, and every uppercut launch). Can also be toggled at runtime with `/uppercut debug` until the next reload. |
| `language` | `"en-us"` | Non-blank | Selects `plugins/Uppercut/language/<language>.yml` and sets the locale for number/time formatting. |
| `cooldown` | `"30s"` | Non-negative finite duration | Minimum time before the same target can be uppercut again. Examples: `0s`, `15s`, `30s`, `1m`, `1m 30s`, `2h`. Set to `0s` for no cooldown. Reloading clears active cooldowns. |
| `power` | `2.5` | Finite number `> 0` | Upward Y velocity vector (`Vector(0.0, power, 0.0)`) applied to the target when uppercut. Higher values launch players higher; `1.5`–`3.0` works well for most lobbies. |

> [!TIP]
> Cooldowns are tracked **per target** (not per puncher) so one player cannot be repeatedly launched mid-air by a crowd. A player's cooldown and pending fall-damage protection also clear if they disconnect.

## Language Files (`language/<language>.yml`)

Messages live in `plugins/Uppercut/language/<language>.yml` (default `language/en-us.yml`). You can create additional translations (for example `language/es-es.yml`) and switch `language: es-es` in `config.yml`.

### Formatting and Safety

- Supports legacy `&` color codes (`&b`, `&f`, `&l`), hex colors (`&#a0a0ff`), CMI gradients (`{#a0a>}&lUPPERCUT{#fff<}`), and [MiniMessage](https://docs.advntr.dev/minimessage/format.html) tags (`<gradient:...>`, `<hover:...>`, `<click:...>`).
- Player names and dynamic values are automatically escaped before formatting so players cannot inject colors or click actions.
- `uppercut.puncher` and `uppercut.target` also expand PlaceholderAPI `%...%` placeholders when PlaceholderAPI is installed.
- Set `uppercut.puncher` or `uppercut.target` to `null` (or `~`) to silence that side completely.

### Default `language/en-us.yml`

**File:** `plugins/Uppercut/language/en-us.yml`
```yaml
commands:
  no-permission: "You don't have permission to use this command."
  player-only: "You must be a player to use this command."
  # Placeholders: {name}
  player-not-online: "No online player called {name} was found."
  # Placeholders: {usage}
  usage: "Usage: {usage}"
  # Placeholders: {label}
  help: |-
    {#a0a>}&lUPPERCUT{#fff<} &7> &dHELP
    &d/{label} &rtoggle [true|false] &7- toggle whether players can uppercut you
  # Placeholders: {label}
  others-help: "&d/{label} &rtoggle [true|false] <player> &7- toggle uppercuts for another player"
  # Placeholders: {label}
  reload-help: "&d/{label} &rreload &7- reload configuration and language files"
  # Placeholders: {label}
  debug-help: "&d/{label} &rdebug &7- toggle debug logging"
  reload: "Configuration reloaded."
  # Placeholders: {reason}
  reload-failed: "The configuration was not reloaded: {reason}"
  # Shown when /<command> debug turns debug logging on or off.
  debug:
    true: "Debug logging is on."
    false: "Debug logging is off."
  unexpected-error: "An unexpected error occurred. Please try again."

uppercut:
  # Placeholders: {target}, {puncher}
  puncher: "&bYou uppercut &f{target} &binto the air &d>:3"
  # Placeholders: {puncher}, {target}
  target: "&bYou were uppercut by &f{puncher} &d>:3"

toggle:
  self-enabled: "{#a0a>}&lUPPERCUT{#fff<} &7> &bPlayers &acan now &buppercut you!"
  self-disabled: "{#a0a>}&lUPPERCUT{#fff<} &7> &bPlayers &ccannot &buppercut you!"
  # Placeholders: {target}
  other-enabled: "{#a0a>}&lUPPERCUT{#fff<} &7> &bEnabled uppercuts for &f{target}&b!"
  # Placeholders: {target}
  other-disabled: "{#a0a>}&lUPPERCUT{#fff<} &7> &bDisabled uppercuts for &f{target}&b!"

# Time unit words used when formatting durations.
words:
  day: "day"
  days: "days"
  hour: "hour"
  hours: "hours"
  minute: "minute"
  minutes: "minutes"
  second: "second"
  seconds: "seconds"
  separator: " "
```

### Silencing Uppercut Messages

To disable the chat message for either the puncher or the target while keeping the sound, particle, and launch effects, set the key to `null`:

**File:** `plugins/Uppercut/language/en-us.yml` (excerpt)
```yaml
uppercut:
  puncher: null
  target: "&bYou were uppercut by &f{puncher}&b!"
```

See [Placeholders](Placeholders#internal-message-placeholders) for all available message variables and format helpers.

## Persisted Toggles (`toggled.yml`)

Uppercut tracks toggled-off players in memory by default. When a player who holds `uppercut.toggle.persist` disables uppercuts, their UUID is also saved atomically to `plugins/Uppercut/toggled.yml`:

**File:** `plugins/Uppercut/toggled.yml`
```yaml
toggled-off:
  - 069a79f4-44e9-4726-a5be-fca90e38aaf5
  - 8667ba71-b85a-4004-af54-457a9734eed7
```

How persistence syncs:

- **On startup:** Every valid UUID in `toggled.yml` is loaded as toggled off (malformed entries are logged and skipped without failing startup).
- **On `/uppercut toggle`:** Toggling off adds the player to `toggled.yml` only if they have `uppercut.toggle.persist`; toggling back on removes them. Offline persisted UUIDs are always preserved.
- **On quit and server shutdown:** Online players' `uppercut.toggle.persist` permissions are re-checked so granting or revoking the permission mid-session is reflected cleanly on disk.
- **Without `uppercut.toggle.persist`:** Players can still toggle uppercuts off for the current server session (including across disconnects), and their toggle resets on server restart.
