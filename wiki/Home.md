# Uppercut

**Uppercut** is a lightweight, Folia-safe **Paper** and **Folia** plugin that launches players into the sky when punched. Ideal for hubs and lobbies, it pairs configurable launch power and per-target cooldowns with explosion effects, one-shot fall-damage protection, PlaceholderAPI support, and permission-gated persistent toggles — with no ProtocolLib dependency.

## Features

- **Native Paper and Folia support** — Uses Paper's `PrePlayerAttackEntityEvent` and per-entity region tasks so attacks, particle/sound effects, velocity launches, and messages stay completely Folia-safe without ProtocolLib.
- **Configurable power and cooldowns** — Tune upward launch `power` and per-target `cooldown` durations (`30s`, `1m`, `0s`) in `config.yml` and reload live without restarting.
- **One-shot fall-damage protection** — Uppercut targets are automatically protected from the next fall damage they take after being launched (cleared on landing or disconnect).
- **Flexible player toggles** — Players can opt out or back in with `/uppercut toggle [true|false]` (also accepting `on`/`off`), and admins can toggle other online players in either argument order.
- **Permission-gated persistence** — Players holding `uppercut.toggle.persist` keep their toggled-off state across server restarts in `toggled.yml`; everyone else's toggle resets on restart.
- **Rich formatting and injection safety** — Language files in `language/<language>.yml` support legacy `&` codes, hex (`&#RRGGBB`), CMI gradients (`{#a0a>}...{#fff<}`), MiniMessage tags, and optional PlaceholderAPI expansion while escaping player names safely.
- **PlaceholderAPI expansion** — Registers `%uppercut_toggled%`, `%uppercut_punchable%`, `%uppercut_cooldown%`, `%uppercut_puncher%`, and `%uppercut_target%` (plus bracket placeholder forwarding) read directly from memory.

## Requirements

| Software | Required | Notes |
|---|---|---|
| [Paper](https://papermc.io/downloads/paper) or [Folia](https://papermc.io/software/folia) `26.2+` (Java 25) | Yes | Runs `xali-uppercut-<version>-paper.jar` (Folia-safe). |
| [PlaceholderAPI](https://hangar.papermc.io/HelpChat/PlaceholderAPI) | Optional | Adds `%uppercut_...%` placeholders and expands `%...%` tags inside uppercut messages. |

## Quick Start

1. Drop `xali-uppercut-<version>-paper.jar` into `plugins/` and start your server once to create `config.yml` and `language/en-us.yml`.
2. Adjust `cooldown` and `power` in `config.yml` if desired:

   **File:** `plugins/Uppercut/config.yml`
   ```yaml
   debug: false
   language: en-us
   cooldown: 30s
   power: 2.5
   ```

3. Grant puncher and target permissions (for example, letting VIPs uppercut staff in a lobby):

   ```text
   /lp group vip permission set uppercut.puncher true
   /lp group staff permission set uppercut.target true
   /lp group staff permission set uppercut.toggle.persist true
   ```

4. Reload configuration after any edit and test in-game:

   ```text
   /uppercut reload
   /uppercut toggle false
   /uppercut toggle true
   ```

   **What you see in-game:**

   ```text
   UPPERCUT > Players cannot uppercut you!
   UPPERCUT > Players can now uppercut you!
   ```

> [!TIP]
> Players with `uppercut.puncher` and `uppercut.target` default to `op`, while `uppercut.toggle` defaults to `true`. Grant `uppercut.puncher` and `uppercut.target` to the groups you want participating before testing with non-OP accounts.

## Documentation

| Page | Contents |
|---|---|
| [Installation](Installation) | Requirements, Paper/Folia setup, generated files, upgrading from Spigot `0.2.x`, building from source, and uninstalling. |
| [Configuration](Configuration) | Full key reference for `config.yml`, `language/en-us.yml`, duration syntax, silencing messages, and `toggled.yml` persistence. |
| [Commands and Permissions](Commands-and-Permissions) | `/uppercut` command syntax, both toggle argument orders, vanish-aware completion, permissions, and LuckPerms recipes. |
| [Placeholders](Placeholders) | PlaceholderAPI `%uppercut_...%` placeholders, bracket forwarding, scoreboard/chat examples, and internal message variables. |
| [Troubleshooting](Troubleshooting) | Causes and fixes for ignored punches, non-persistent toggles, failed reloads, startup library downloads, and placeholders. |

## External Resources

- **License**: GPL-3.0-or-later ([`LICENSE`](https://github.com/Xalitoria/uppercut/blob/main/LICENSE))
- **GitHub**: [Xalitoria/uppercut](https://github.com/Xalitoria/uppercut) ([Releases](https://github.com/Xalitoria/uppercut/releases), [Issues](https://github.com/Xalitoria/uppercut/issues))
- **Documentation**: [PaperMC Docs](https://docs.papermc.io/paper/), [Folia Docs](https://docs.papermc.io/folia/), [PlaceholderAPI Wiki](https://wiki.placeholderapi.com/)
