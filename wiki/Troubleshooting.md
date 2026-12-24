# Troubleshooting

Quick fixes for the most common Uppercut issues.

## Uppercut Gameplay

### Punching a Player Does Nothing

**Why this happens:** Uppercut silently ignores an attack when any eligibility check fails:

- The attacker does not have `uppercut.puncher` (defaults to `op`).
- The target does not have `uppercut.target` (defaults to `op`).
- The target has disabled uppercuts with `/uppercut toggle false`.
- The target is still on `cooldown` (default `30s`) from a previous uppercut.
- The target is in **Spectator** mode, or the attacker tried to hit themselves.
- Another plugin (such as a spawn protection or PvP plugin) canceled `PrePlayerAttackEntityEvent` before Uppercut ran.

**How to fix it:**

1. Verify permissions on both players:

   ```text
   /lp user <puncher> permission check uppercut.puncher
   /lp user <target> permission check uppercut.target
   ```

2. Check whether the target has toggled off or is on cooldown (if PlaceholderAPI is installed, run `/papi parse <target> %uppercut_toggled%` and `/papi parse <target> %uppercut_cooldown%`), or re-enable them with `/uppercut toggle true <target>`.
3. Turn on debug logging with `/uppercut debug` and punch the target again. If Uppercut accepts the hit, the console logs `<puncher> uppercut <target> (power=...)`. If nothing logs even when permissions, toggle, and cooldown are clear, check whether another lobby/region plugin is canceling attack events.

### Players Take Fall Damage After Being Uppercut

**Why this happens:** Uppercut grants one-shot fall-damage protection when it launches a target, canceling their next `EntityDamageEvent` with cause `FALL`. Protection is consumed on the first fall hit or cleared if the player disconnects.

**How to fix it:**

- Make sure no other plugin is un-canceling fall damage events at a higher listener priority.
- If a player lands in water or bounces off slime blocks and never triggers fall damage, the one-shot protection remains until their next fall or disconnect.

## Persistent Toggles

### Toggles Reset After a Server Restart

**Why this happens:**

- The player does not have the `uppercut.toggle.persist` permission (defaults to `op`), so their toggle is only kept in memory for the current session.
- `uppercut.toggle.persist` was revoked before the player quit or the server shut down — Uppercut syncs each online player's persist permission on quit and disable.
- A player manually edited `plugins/Uppercut/toggled.yml` with a username instead of a UUID (`Ignoring invalid UUID in toggled.yml: ...` appears in the console).

**How to fix it:**

1. Grant `uppercut.toggle.persist` to the groups or players whose toggles should persist:

   ```text
   /lp group staff permission set uppercut.toggle.persist true
   ```

2. Have the player run `/uppercut toggle false` again (or check `plugins/Uppercut/toggled.yml` after they quit or the server stops).
3. Ensure every entry under `toggled-off:` in `toggled.yml` is a valid dashed UUID (for example `069a79f4-44e9-4726-a5be-fca90e38aaf5`).

## Configuration and Startup

### Plugin Disables on Startup or `/uppercut reload` Fails

**Why this happens:** Uppercut validates `config.yml` before applying it:

- `cooldown` is not a valid non-negative duration (for example `tomorrow`, `-5s`, or an unquoted empty value).
- `power` is `0`, negative, or not a finite number.
- `language` is blank.
- `config.yml`, `language/<language>.yml`, or `toggled.yml` has broken YAML indentation or syntax.

**How to fix it:**

1. Read the validation message printed in chat (on `/uppercut reload`) or in the server console (on startup).
2. Fix the offending key in `plugins/Uppercut/config.yml`:

   **File:** `plugins/Uppercut/config.yml`
   ```yaml
   debug: false
   language: en-us
   cooldown: 30s
   power: 2.5
   ```

3. Run `/uppercut reload` (or restart the server if the plugin disabled itself during startup). During a live reload, a failed config check leaves your previous working settings intact.

### First Startup Fails Downloading Libraries

**Why this happens:** Paper downloads `com.xalitoria.util:paper` from `maven.xali.host` (and transitive dependencies from Maven Central) on first boot using `loader.json`. Air-gapped servers or strict firewalls block the initial download.

**How to fix it:**

- Allow outbound HTTPS access to `maven.xali.host` and `repo.maven.apache.org` on first startup so Paper can populate its `libraries/` cache.
- For offline production hosts, boot once on a staging server with internet access and copy the populated `libraries/` directory alongside `plugins/xali-uppercut-<version>-paper.jar`.

## Placeholders

### `%uppercut_...%` Shows Raw Text or Blank Output

**Why this happens:**

- **Shows raw `%uppercut_toggled%`:** PlaceholderAPI is not installed or failed to enable before Uppercut.
- **Shows empty string for `%uppercut_puncher%` or `%uppercut_target%`:** Nobody has uppercut (or been uppercut by) that player yet in the current server session.
- **Bracket placeholder returns literal text:** Nested placeholders must use curly braces (`%uppercut_puncher_{player_displayname}%`), not bare names (`%uppercut_puncher_player_displayname%`).

**How to fix it:**

1. Confirm PlaceholderAPI is installed and enabled, then check `Enabled: placeholders=true` in console when `debug: true` is set.
2. Test in-game with `/papi parse me %uppercut_toggled%` and `/papi parse me %uppercut_punchable%`.
3. Wrap nested placeholders in `{...}` — for example `%uppercut_puncher_{luckperms_prefix}%`.
