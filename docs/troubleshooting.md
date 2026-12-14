---
layout: default
title: Troubleshooting
description: Diagnose common SSoggyPvP-Manager setup and behavior issues
---

## Plugin Does Not Load

Check the following first:

- server is running Java 17+
- server jar is Bukkit/Paper/Spigot-compatible
- jar is in the correct `plugins/` directory
- no startup errors appear in console; search for `[ConfigMigration]` warnings on old configs

## Player Cannot Toggle PvP

Possible causes:

- missing `pvptoggle.use` permission (checked explicitly by `/pvp`, including menu click and tab completion)
- player is inside a forced PvP zone
- player has active playtime debt (unless `pvptoggle.bypass`)
- player is combat-tagged after a player hit

Validation steps:

```bash
/pvp status
/pvpadmin player Steve info
```

## Zone Will Not Create

Common reasons:

- selection was not fully set
- both corners are not in the same world
- a zone with that name already exists
- the name contains characters other than letters, digits, `-` or `_` (max 32 chars)

Useful commands:

```bash
/pvpadmin wand
/pvpadmin zone list
/pvpadmin zone info arena
```

## Config Changes Do Not Apply

Reload the plugin after edits:

```bash
/pvpadmin reload
```

If behavior still looks wrong, restart the server and verify the config syntax. Check
the server log for `[ConfigMigration]` messages and the `backups/` folder if an old
config was upgraded.

## Debt Does Not Seem to Count Down

By default debt counts down only while 2 or more players are online. That is intentional.
Set `playtime.solo-forced: true` to make debt count down while alone. Also check:

- `save-interval` (minimum 1 minute) for how often async saves run
- `pvpadmin player <name> info` for stored debt
- `playtime.minutes-per-cycle` / `forced-seconds` / `debt-ratio-seconds-per-minute` values

## Old Config Was Modified or Backup Needed

Before migration the plugin writes
`plugins/SSoggyPvP-Manager/backups/config.yml.<timestamp>.bak`. To roll back, stop the
server, restore the backup over `config.yml`, and install the older JAR. See
[Upgrade Notes](upgrade).

If the config is invalid YAML, migration is skipped and the file is left untouched;
fix the YAML syntax and reload/restart.

## Enable Debug Logging

For deeper diagnosis:

```yaml
debug: true
```

Then run:

```bash
/pvpadmin reload
```

Check console output, then disable debug mode again when finished.
