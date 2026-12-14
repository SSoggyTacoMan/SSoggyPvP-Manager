---
layout: default
title: FAQ
description: Answers to common SSoggyPvP-Manager questions
---

## Does this plugin work on Paper, Spigot and Purpur?

Yes. The plugin targets the Bukkit/Spigot/Paper/Purpur 1.20.4 API and uses only
Bukkit/Spigot API calls. The build compiles against Paper API 1.20.4 because MockBukkit
requires it; see [Known Limitations](known-limitations) for platform notes.

## What version of Minecraft and Java are supported?

Minecraft 1.20+ (compiled/tested against API 1.20.4) and Java 17+.

## Can players disable PvP anywhere?

No. Forced PvP zones and active playtime debt override the player's manual toggle. There
is also a combat tag: after being hit by another player, `/pvp off` is blocked for
`combat-tag.seconds` (default 10), so nobody can become immune mid-fight. Creative and
spectator players are exempt from PvP-toggle combat handling (vanilla protects them).

## How do I create a PvP zone?

```bash
/pvpadmin wand
# left-click corner 1, right-click corner 2
/pvpadmin zone create <name>
```

Both corners must be in the same world. Zone names use 1-32 letters, digits, `-` or `_`.

## How do I test the playtime system quickly?

Grant yourself forced PvP debt directly:

```bash
/pvpadmin player YourName setdebt 20m
```

Check `/pvp status`; clear with `setdebt 0`.

## What is the difference between `solo-accumulate` and `solo-forced`?

- `solo-accumulate` (default `true`): whether playtime accumulates while alone. Set
  `false` to require 2+ players online for playtime cycles to advance.
- `solo-forced` (default `false`): whether active debt counts down while alone. Set
  `true` to let solo players burn off debt; default pauses debt countdown while solo.

## Where is player data stored?

In `plugins/SSoggyPvP-Manager/`:

- `playerdata.yml` - PvP toggles, playtime, debt, scoreboard choice
- `zones.yml` - zone definitions
- `backups/` - timestamped `config.yml` backups created before migration

## What permission bypasses playtime debt?

`pvptoggle.bypass` (default op). It exempts from playtime debt only; forced zones still
enforce PvP. It is also checked before adding/decrementing debt and before sending debt
reminders.

## Do I need to restart the server after config edits?

Usually no: run `/pvpadmin reload`. The command reads/migrates config and zones files off
the main thread and reports started/success/failure messages when done. If the file is
malformed YAML, migration/loading logs a warning and leaves the active config and file
untouched; fix the YAML and reload/restart.

## What happens to my old config.yml?

On startup or `/pvpadmin reload`, older configs are backed up to
`plugins/SSoggyPvP-Manager/backups/config.yml.<timestamp>.bak` and migrated to
`config-version: 2` with log lines prefixed `[ConfigMigration]`. Comments and unknown
keys are preserved. See [Upgrade Notes](upgrade) for mapped and non-migrated keys.

## Where is the full config reference?

The configuration page is generated directly from the shipped `config.yml`
(`tools/generate-config-docs.sh`), and CI verifies it does not drift. See
[Configuration](configuration).

## How are player names protected in messages?

Dynamic values such as player names and world names are substituted in a single pass
and have color-code prefixes stripped, so a name cannot inject formatting or nested
placeholders. See [Configuration](configuration#messages-and-escaping).

## Was AI used to build this plugin?

Yes, and it is disclosed on purpose. Earlier 2.3.0 feature stacks were generated with
Mistral Vibe; later config migration, tests, documentation and hardening were done with
an AI coding-agent assistant. The maintainer reviews changes and CI runs `mvn verify`;
see the repository commit history and `README.md` AI-use disclosure.

## What are the known limitations?

See [Known Limitations](known-limitations) and the [Edge-Case Matrix](edge-cases).
Common ones: environmental lava/fire ticks are not attributed to a player; zone boss
bars clear on next move if an admin deletes a zone while someone stands still inside;
startup/shutdown perform synchronous YAML I/O while `/pvpadmin reload` and routine runtime saves are async;
no Fabric/Forge version.

## How can I run the tests or a manual server test?

```bash
mvn verify
```

For real-server checks, use the disposable Paper Docker harness documented in
`tools/test-server/README.md` (requires Docker; not run in CI).
