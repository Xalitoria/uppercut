# Uppercut

**Uppercut** is a Folia-safe Paper plugin that launches players into the sky when punched, with configurable power, cooldowns, one-shot fall-damage protection, PlaceholderAPI support, and permission-gated persistent toggles. Uses Paper's native `PrePlayerAttackEntityEvent` — no ProtocolLib required.

**AI assistance:** We use AI to help write code, tests, and docs. A human carefully reviews and tests everything before release.

> [!WARNING]
> **0.x.x — Early Development:** Uppercut is on `0.3.0` and in active development. Configs, commands, and saved data can change between minor updates. Back up your server and check the release notes or commit log before updating.

## Documentation

Read the full guides on the **[Xalitoria Wiki](https://wiki.xalitoria.com/uppercut/)**, or browse the Markdown sources in [`wiki/`](wiki/):

- [Home](wiki/Home.md) — overview and quick start
- [Installation](wiki/Installation.md) — Paper and Folia setup and building from source
- [Configuration](wiki/Configuration.md) — `config.yml`, language files, and `toggled.yml`
- [Commands and Permissions](wiki/Commands-and-Permissions.md) — `/uppercut` usage, permissions, and LuckPerms setup
- [Placeholders](wiki/Placeholders.md) — PlaceholderAPI (`%uppercut_...%`) and message placeholders
- [Troubleshooting](wiki/Troubleshooting.md) — common fixes and debug logging

## Features

- **Native Paper & Folia support:** handles attacks via `PrePlayerAttackEntityEvent` with per-entity region scheduling — no ProtocolLib dependency.
- **Launch effects & safety:** plays explosion particles and sound, launches targets upward by configurable `power`, enforces per-target `cooldown`, and grants one-shot fall-damage protection.
- **Permission-gated persistent toggles:** `/uppercut toggle` lets players opt in or out, and players with `uppercut.toggle.persist` save their toggled-off state across restarts in `toggled.yml`.
- **PlaceholderAPI integration:** exposes `%uppercut_toggled%`, `%uppercut_punchable%`, `%uppercut_cooldown%`, `%uppercut_puncher%`, and `%uppercut_target%` (plus bracket placeholder forwarding).

## Commands

| Command | Permission | Description |
|---|---|---|
| `/uppercut help` | `uppercut.toggle`, `uppercut.toggle.others`, `uppercut.reload`, or `uppercut.admin` | Show command usage |
| `/uppercut toggle [true\|false]` | `uppercut.toggle` | Toggle whether players can uppercut you (also accepts `on`/`off`) |
| `/uppercut toggle [true\|false] <player>` | `uppercut.toggle.others` | Toggle uppercuts for another online player (also accepts `<player> [true\|false]`) |
| `/uppercut reload` | `uppercut.reload` or `uppercut.admin` | Reload `config.yml` and the language file, clearing cooldowns |
| `/uppercut debug` | `uppercut.admin` | Toggle debug logging until next reload |

## Permissions

| Node | Default | Description |
|---|---|---|
| `uppercut.puncher` | `op` | Allow uppercutting eligible targets |
| `uppercut.target` | `op` | Allow being uppercut by players with `uppercut.puncher` |
| `uppercut.toggle` | `true` | Allow toggling your own uppercut state |
| `uppercut.toggle.others` | `op` | Allow toggling other players' uppercut state |
| `uppercut.toggle.persist` | `op` | Save toggled-off state to `toggled.yml` across server restarts |
| `uppercut.reload` | `op` | Allow `/uppercut reload` |
| `uppercut.admin` | `op` | Allow `/uppercut reload` and `/uppercut debug` |

## Placeholders

When PlaceholderAPI is installed, Uppercut registers `%uppercut_...%`:

| Placeholder | Output |
|---|---|
| `%uppercut_toggled%` | `true` if players can uppercut you, `false` if toggled off |
| `%uppercut_punchable%` | `true` if toggled on and off cooldown |
| `%uppercut_cooldown%` | Remaining cooldown in seconds (`0` when ready) |
| `%uppercut_puncher%` | Name of the last player who uppercut you (empty if none) |
| `%uppercut_puncher_{<placeholder>}%` | Evaluates `{<placeholder>}` against the last puncher |
| `%uppercut_target%` | Name of the last player you uppercut (empty if none) |
| `%uppercut_target_{<placeholder>}%` | Evaluates `{<placeholder>}` against the last target |

## Requirements

- **Server:** Paper or Folia `26.2+` on **Java 25**.
- **Optional integrations:** PlaceholderAPI.

## Building

Standalone:

```console
user $ ./gradlew :paper:shadowJar
```

From the workspace root (see [`../README.md`](../README.md)):

```console
user $ scripts/xali build uppercut --jar
```

The plugin jar is written to `build/libs/` (or `build/libs/uppercut/` and `build/dist/paper/` in the workspace).

## License

Copyright (C) 2026 Xalitoria. Licensed under the **GNU General Public License v3.0 or later** (`GPL-3.0-or-later`), see [`LICENSE`](LICENSE).
