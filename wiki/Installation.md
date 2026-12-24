# Installation

Install Uppercut's Paper jar on any **Paper** or **Folia** `26.2+` server. No ProtocolLib or database is required.

> [!NOTE]
> Uppercut downloads its helper library (`com.xalitoria.util:paper`) automatically on first startup via Paper's plugin loader (`loader.json`). Make sure the server has internet access to `maven.xali.host` and Maven Central the first time you run a new version.

## Requirements

| Software | Required | Purpose |
|---|---|---|
| Java 25 | Yes | Required JVM version for Paper/Folia `26.2+` and Uppercut. |
| [Paper](https://papermc.io/downloads/paper) or [Folia](https://papermc.io/software/folia) `26.2+` | Yes | Server platform (`api-version: 26.2`, `folia-supported: true`). |
| [PlaceholderAPI](https://hangar.papermc.io/HelpChat/PlaceholderAPI) | Optional | Adds `%uppercut_...%` placeholders and expands `%...%` tags in uppercut chat messages. |

## Installing on Paper or Folia

1. Download `xali-uppercut-<version>-paper.jar` from [Releases](https://github.com/Xalitoria/uppercut/releases) (or [build from source](#building-from-source)).
2. Place the jar into your server's `plugins/` folder.
3. Start the server once. Uppercut creates:
   - `plugins/Uppercut/config.yml` — core settings (`debug`, `language`, `cooldown`, `power`).
   - `plugins/Uppercut/language/en-us.yml` — customizable command, toggle, and uppercut messages.
   - `plugins/Uppercut/toggled.yml` — created automatically once a player with `uppercut.toggle.persist` toggles uppercuts off.
4. Edit `plugins/Uppercut/config.yml` and `plugins/Uppercut/language/en-us.yml` to match your server, then run `/uppercut reload`.
5. Grant permissions (`uppercut.puncher`, `uppercut.target`, and optionally `uppercut.toggle.persist`) using your permissions plugin. See [Commands and Permissions](Commands-and-Permissions#quick-luckperms-setup).

> [!WARNING]
> If `config.yml`, the configured language file, or `toggled.yml` cannot be loaded or validated on startup, Uppercut logs the error and disables itself cleanly without overwriting your existing files.

## Upgrading from Legacy Spigot `0.2.x`

Version `0.3.0+` is a native Paper/Folia rewrite with a few changes compared to the legacy Spigot `0.2.x` jar:

- **No ProtocolLib needed:** Uppercut now listens to Paper's `PrePlayerAttackEntityEvent` directly. You can remove ProtocolLib if nothing else uses it.
- **Split config and language files:** Messages moved out of `config.yml` into `plugins/Uppercut/language/en-us.yml` with named placeholders (`{puncher}`, `{target}`).
- **Duration syntax:** `cooldown` now uses readable duration strings like `30s` or `1m` instead of a bare integer count of seconds.
- **Persistent toggles:** `plugins/Uppercut/toggled.yml` uses the same `toggled-off` UUID list format, gated by `uppercut.toggle.persist`.

Back up your old `plugins/Uppercut/config.yml` before upgrading so Uppercut can generate the new default `config.yml` and `language/en-us.yml`.

## Building from Source

Requires **Gradle 9.x** (via `./gradlew`) and **Java 25**:

```bash
git clone https://github.com/Xalitoria/uppercut.git
cd uppercut
./gradlew :paper:shadowJar
```

Output jar:

- `build/libs/xali-uppercut-<version>-paper.jar`

Run unit tests without a live server:

```bash
./gradlew test
```

## Uninstalling

1. Stop the server and remove `xali-uppercut-<version>-paper.jar` from `plugins/`.
2. Your configuration and saved toggle data in `plugins/Uppercut/` remain untouched unless you delete the folder yourself.
