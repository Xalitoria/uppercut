# Placeholders

Show uppercut toggle status, cooldowns, and last puncher/target details on scoreboards, chat hovers, holograms, and custom messages. Uppercut provides placeholders in two places:

1. **PlaceholderAPI (`%uppercut_...%`)**
2. **Internal message templates (`language/<language>.yml`)**

## PlaceholderAPI (`%uppercut_...%`)

When **PlaceholderAPI** is installed, Uppercut registers the **`uppercut`** expansion (`%uppercut_<key>%`). It stays registered across `/papi reload` and answers every request directly from memory.

| Placeholder | Returns | Example |
|---|---|---|
| `%uppercut_toggled%` | `true` if players can uppercut this player, `false` if toggled off. | `true` |
| `%uppercut_punchable%` | `true` if toggled on and not currently on cooldown, `false` otherwise. | `false` |
| `%uppercut_cooldown%` | Remaining cooldown in whole seconds (rounded up), or `0` when ready. | `18` |
| `%uppercut_puncher%` | Username of the last player who uppercut this player in the current session, or `""` if none. | `Steve` |
| `%uppercut_puncher_{<placeholder>}%` | Evaluates PlaceholderAPI bracket placeholder `{<placeholder>}` against the last puncher, or `""` if none. | `[VIP] Steve` |
| `%uppercut_target%` | Username of the last player this player uppercut in the current session, or `""` if none. | `Alex` |
| `%uppercut_target_{<placeholder>}%` | Evaluates PlaceholderAPI bracket placeholder `{<placeholder>}` against the last target, or `""` if none. | `[Mod] Alex` |

> [!NOTE]
> - `%uppercut_puncher%` and `%uppercut_target%` track the most recent uppercut in memory for the current server session and return an empty string (`""`) until an uppercut occurs.
> - `%uppercut_puncher_{...}%` and `%uppercut_target_{...}%` use PlaceholderAPI **bracket** syntax (`{...}` instead of `%...%`) for the nested placeholder — for example `%uppercut_puncher_{luckperms_prefix}%` or `%uppercut_target_{player_displayname}%`.

### Usage Examples

#### Scoreboard / TAB Status

**File:** `plugins/TAB/config.yml` (excerpt)
```yaml
scoreboards:
  lobby:
    title: "&d&lLOBBY"
    lines:
      - "&fUppercuts: &a%uppercut_toggled%"
      - "&fCooldown: &d%uppercut_cooldown%s"
      - "&7Last puncher: &f%uppercut_puncher%"
```

**What you see in-game:**

```text
Uppercuts: true
Cooldown: 18s
Last puncher: Steve
```

#### Uppercut Message with LuckPerms Prefix

Because `uppercut.puncher` and `uppercut.target` in `language/en-us.yml` run through PlaceholderAPI when installed, you can include `%uppercut_...%` bracket placeholders right inside the launch messages:

**File:** `plugins/Uppercut/language/en-us.yml` (excerpt)
```yaml
uppercut:
  puncher: "&bYou uppercut %uppercut_target_{luckperms_prefix}%&f{target} &binto the sky!"
  target: "&bYou were uppercut by %uppercut_puncher_{luckperms_prefix}%&f{puncher}&b!"
```

## Internal Message Placeholders

Messages in `language/<language>.yml` use named `{placeholder}` variables filled through `SafeFiller`. Player names and untrusted values are escaped automatically so players cannot inject colors or MiniMessage click/hover events.

### Format Modifiers

Message placeholders support optional format helpers (`{name|format}`):

| Syntax | Input Type | Example | Output |
|---|---|---|---|
| `{name}` | Any | `{target}` | `Steve` |
| `{name\|upper}` | Text | `{target\|upper}` | `STEVE` |
| `{name\|lower}` | Text | `{target\|lower}` | `steve` |

### Available Placeholders by Message Key

| Message Keys (`language/<language>.yml`) | Placeholders |
|---|---|
| `uppercut.puncher`, `uppercut.target` | `{puncher}`, `{target}` *(plus PlaceholderAPI `%...%` tags when installed)* |
| `toggle.other-enabled`, `toggle.other-disabled` | `{target}` |
| `commands.help`, `commands.others-help`, `commands.reload-help`, `commands.debug-help` | `{label}` |
| `commands.player-not-online` | `{name}` |
| `commands.usage` | `{usage}` |
| `commands.reload-failed` | `{reason}` |
