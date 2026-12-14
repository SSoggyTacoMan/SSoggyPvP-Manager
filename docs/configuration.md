---
layout: default
title: Configuration Reference
description: Complete config.yml reference generated from the shipped config
---

The main configuration file lives at `plugins/SSoggyPvP-Manager/config.yml`.
The current schema is `config-version: 2`.

## Auto-generated config reference

The table below is generated directly from `src/main/resources/config.yml` by
`tools/generate-config-docs.sh`. CI fails if this page or README drifts from the
shipped config.

<!-- BEGIN AUTO-GENERATED CONFIG REFERENCE -->
<!-- Generated from src/main/resources/config.yml by tools/generate-config-docs.sh; do not edit by hand. -->
| Key | Default | Description |
| --- | --- | --- |
| `config-version` | `2` | Config schema version. Incremented when legacy settings are auto-migrated. Do not edit manually unless you know what you are doing. |
| `check-for-updates` | `true` | Check for plugin updates on startup (GitHub releases) |
| `default-pvp-state` | `false` | Default PvP state for new players (true = PvP on by default) |
| `messages` | `{ }` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.pvp-enabled` | `"&a&l⚔ PvP enabled! &7You can now deal and receive player damage."` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.pvp-disabled` | `"&c&l⚔ PvP disabled. &7You are now protected from players."` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.pvp-blocked-attacker` | `"&c&l✘ &cYour PvP is off! &7Use &a/pvp on &7to fight."` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.pvp-blocked-victim` | `"&c&l✘ &cThat player has PvP disabled!"` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.pvp-forced-zone` | `"&4&l⚠ &cYou're in a &4forced PvP zone&c! You can't disable PvP here."` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.pvp-forced-playtime` | `"&4&l⚠ &cForced PvP active! &f%time% &cremaining."` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.pvp-already-on` | `"&7Your PvP is already &aenabled&7."` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.pvp-already-off` | `"&7Your PvP is already &cdisabled&7."` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.pvp-already-forced` | `"&7PvP is already &cforced on &7for you right now."` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.in-combat` | `"&c&l⚔ &cYou are in combat! You can't disable PvP for &f%time%&c."` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.no-permission` | `"&4&l✘ &cYou don't have permission to do that!"` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.reload-started` | `"&7Reloading configuration..."` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.reload-success` | `"&aConfiguration reloaded!"` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.reload-failed` | `"&cConfiguration reload failed; check console for details."` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.reload-busy` | `"&eA configuration reload is already in progress."` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.update-available` | `"&e&lSSoggyPvP &8» &7Update available: &av%latest% &7(you're on &cv%current%&7)"` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.wand-received` | `"&eYou received the zone selection wand!"` | Zone wand + zone enter/leave |
| `messages.wand-pos1` | `"&ePosition 1 &7set to &f(%x%, %y%, %z%)"` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.wand-pos2` | `"&ePosition 2 &7set to &f(%x%, %y%, %z%)"` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.zone-enter` | `"&c&l⚔ You entered a forced PvP zone!"` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.zone-enter-actionbar` | `"&c&l⚔ FORCED PvP ZONE ⚔"` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.zone-exit` | `"&a&l✓ You left the forced PvP zone."` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.zone-exit-actionbar` | `"&a&l✓ You left the forced PvP zone."` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.debt-join-reminder` | `"&c&l⚔ You have forced PvP time remaining: &f%time%"` | Playtime debt |
| `messages.debt-started` | `"&c&l⚔ Forced PvP activated! &7Duration: &f%time%"` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.debt-extended` | `"&c&l⚔ Forced PvP extended! &7Duration: &f%time%"` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.debt-ended` | `"&a&l⚔ Your forced PvP period has ended!"` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.debt-ended-actionbar` | `"&a✓ Forced PvP ended"` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.debt-actionbar` | `"&c⚔ Forced PvP &7\| &f%time% &7remaining"` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.debt-actionbar-paused` | `"&e⚔ Forced PvP &7(paused — solo) \| &f%time% &7remaining"` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.debt-reminder` | `"&c⚔ Forced PvP remaining: &f%time%"` | Messages (& color codes work) Placeholders: %time%  - formatted remaining/total time (e.g. "1h 20m 5s") %x% %y% %z% - block coordinates (wand position messages) |
| `messages.kill-feed` | `"&c⚔ &f%killer% &7slain &f%victim% &7at &f%world% %x%, %y%, %z%"` | Kill feed (placeholders: %killer% %victim% %world% %x% %y% %z%) |
| `messages.forced-death` | `"&4☠ &f%victim% &cdied in forced PvP &7(%reason%&7)"` | Announced when a forced-PvP player dies (placeholder: %victim% %reason%) |
| `kill-feed` | `{ }` | Broadcast a kill feed for real PvP kills (both players PvP-enabled) |
| `kill-feed.enabled` | `true` | Broadcast a kill feed for real PvP kills (both players PvP-enabled) |
| `combat-tag` | `{ }` | Combat tag: players hit by another player can't disable PvP for this long (0 = off) |
| `combat-tag.seconds` | `10` | Combat tag: players hit by another player can't disable PvP for this long (0 = off) |
| `gui` | `{ }` | In-game GUI menu (/pvp menu) with a live PvP toggle button and status |
| `gui.enabled` | `true` | In-game GUI menu (/pvp menu) with a live PvP toggle button and status |
| `gui.title` | `"&6&l⚔ SSoggyPvP"` | In-game GUI menu (/pvp menu) with a live PvP toggle button and status |
| `gui.toggle-on` | `"&a&lPvP: ON"` | In-game GUI menu (/pvp menu) with a live PvP toggle button and status |
| `gui.toggle-off` | `"&c&lPvP: OFF"` | In-game GUI menu (/pvp menu) with a live PvP toggle button and status |
| `gui.forced-lore` | `"&c&lFORCED: %reason%"` | In-game GUI menu (/pvp menu) with a live PvP toggle button and status |
| `gui.click-to-toggle` | `"&7Click to toggle PvP"` | In-game GUI menu (/pvp menu) with a live PvP toggle button and status |
| `gui.info-name` | `"&e&lYour Status"` | In-game GUI menu (/pvp menu) with a live PvP toggle button and status |
| `gui.close-name` | `"&c&lClose"` | In-game GUI menu (/pvp menu) with a live PvP toggle button and status |
| `gui.in-zone-name` | `"&e&lForced PvP Zone"` | In-game GUI menu (/pvp menu) with a live PvP toggle button and status |
| `gui.not-in-zone-name` | `"&7Not in a forced zone"` | In-game GUI menu (/pvp menu) with a live PvP toggle button and status |
| `titles` | `{ }` | Big center-screen titles on forced-PvP events |
| `titles.enabled` | `true` | Big center-screen titles on forced-PvP events |
| `titles.fade-in` | `10` | Big center-screen titles on forced-PvP events ticks |
| `titles.stay` | `40` | Big center-screen titles on forced-PvP events |
| `titles.fade-out` | `10` | Big center-screen titles on forced-PvP events |
| `titles.zone-enter` | `{ }` | Big center-screen titles on forced-PvP events |
| `titles.zone-enter.title` | `"&c&l⚔ FORCED PvP ZONE"` | Big center-screen titles on forced-PvP events |
| `titles.zone-enter.subtitle` | `"&7You can't disable PvP here"` | Big center-screen titles on forced-PvP events |
| `titles.debt-start` | `{ }` | Big center-screen titles on forced-PvP events |
| `titles.debt-start.title` | `"&c&l⚔ FORCED PvP ACTIVATED"` | Big center-screen titles on forced-PvP events |
| `titles.debt-start.subtitle` | `"&f%time% &7of forced PvP"` | Big center-screen titles on forced-PvP events |
| `titles.debt-end` | `{ }` | Big center-screen titles on forced-PvP events |
| `titles.debt-end.title` | `"&a&l✓ FORCED PvP ENDED"` | Big center-screen titles on forced-PvP events |
| `titles.debt-end.subtitle` | `"&7You can toggle PvP freely again"` | Big center-screen titles on forced-PvP events |
| `scoreboard` | `{ }` | Scoreboard sidebar showing live PvP status (/pvp board to toggle per player) |
| `scoreboard.enabled` | `true` | Scoreboard sidebar showing live PvP status (/pvp board to toggle per player) |
| `scoreboard.title` | `"&6&l⚔ SSoggyPvP"` | Scoreboard sidebar showing live PvP status (/pvp board to toggle per player) |
| `playtime` | `{ }` | Playtime settings |
| `playtime.minutes-per-cycle` | `60` | Minutes of playtime to trigger forced PvP |
| `playtime.forced-seconds` | `1200` | Seconds of forced PvP per cycle |
| `playtime.debt-ratio-seconds-per-minute` | `-1` | Alternative: seconds of forced PvP debt per minute of playtime (overrides forced-seconds). Set to -1 to disable and use forced-seconds instead. 20 = 20s debt per minute played. |
| `playtime.max-debt-seconds` | `0` | Maximum accumulated forced PvP debt in seconds (0 = unlimited) |
| `playtime.new-player-grace-minutes` | `0` | Grace period for new players: minutes of playtime before forced PvP debt can start (cycles during grace pass without debt). 0 = off |
| `playtime.solo-accumulate` | `true` | Whether playtime should accumulate when a player is online alone |
| `playtime.solo-forced` | `false` | Whether forced PvP debt should decrease when a player is online alone |
| `playtime.announce-debt` | `true` | Send a chat message when forced PvP starts or is extended |
| `playtime.actionbar-countdown` | `true` | Show a per-second action bar countdown while in debt |
| `playtime.chat-reminder-interval` | `0` | Also send a chat reminder every X seconds while in debt (0 = off) |
| `playtime.bossbar` | `{ }` | Boss bar countdown shown at the top of the screen while in debt |
| `playtime.bossbar.enabled` | `true` | Boss bar countdown shown at the top of the screen while in debt |
| `playtime.bossbar.color` | `RED` | Boss bar countdown shown at the top of the screen while in debt PINK, BLUE, RED, GREEN, YELLOW, PURPLE, WHITE |
| `playtime.bossbar.style` | `SOLID` | Boss bar countdown shown at the top of the screen while in debt SOLID, SEGMENTED_6, SEGMENTED_10, SEGMENTED_12, SEGMENTED_20 |
| `playtime.bossbar.title` | `"&c&l⚔ Forced PvP &7— &f%time% &7remaining"` | Boss bar countdown shown at the top of the screen while in debt |
| `zone-wand-material` | `BLAZE_ROD` | Zone wand material (any valid Bukkit Material name) |
| `zone-wand-name` | `"&ePvP Zone Selector"` | Display name of the zone wand (& color codes work) |
| `zone-bossbar` | `{ }` | Boss bar shown at the top of the screen while inside a forced PvP zone |
| `zone-bossbar.enabled` | `true` | Boss bar shown at the top of the screen while inside a forced PvP zone |
| `zone-bossbar.color` | `RED` | Boss bar shown at the top of the screen while inside a forced PvP zone PINK, BLUE, RED, GREEN, YELLOW, PURPLE, WHITE |
| `zone-bossbar.style` | `SOLID` | Boss bar shown at the top of the screen while inside a forced PvP zone SOLID, SEGMENTED_6, SEGMENTED_10, SEGMENTED_12, SEGMENTED_20 |
| `zone-bossbar.title` | `"&c&l⚔ FORCED PvP ZONE"` | Boss bar shown at the top of the screen while inside a forced PvP zone |
| `zone-preview` | `{ }` | Live particle preview of the wand selection while holding the wand (admins only) |
| `zone-preview.enabled` | `true` | Live particle preview of the wand selection while holding the wand (admins only) |
| `zone-preview.particle` | `FLAME` | Live particle preview of the wand selection while holding the wand (admins only) any valid Bukkit Particle name |
| `zone-preview.max-points-per-edge` | `20` | Live particle preview of the wand selection while holding the wand (admins only) 1-50, caps particles per cuboid edge |
| `zone-exit-cooldowns` | `{ }` | Zone exit message cooldowns (per player, in seconds) Controls how often players can receive "you left a forced PvP zone" messages. Set to 0 to send message every time (no cooldown). |
| `zone-exit-cooldowns.chat` | `3` | Cooldown for chat messages sent when leaving a forced PvP zone |
| `zone-exit-cooldowns.actionbar` | `0` | Cooldown for action bar messages sent when leaving a forced PvP zone |
| `sounds` | `{ }` | Sounds (any valid Bukkit Sound name, or empty to disable) |
| `sounds.enabled` | `true` | Sounds (any valid Bukkit Sound name, or empty to disable) |
| `sounds.toggle-on` | `ENTITY_EXPERIENCE_ORB_PICKUP` | Sounds (any valid Bukkit Sound name, or empty to disable) |
| `sounds.toggle-off` | `ENTITY_ITEM_PICKUP` | Sounds (any valid Bukkit Sound name, or empty to disable) |
| `sounds.zone-enter` | `ENTITY_ENDER_DRAGON_GROWL` | Sounds (any valid Bukkit Sound name, or empty to disable) |
| `sounds.zone-exit` | `ENTITY_PLAYER_LEVELUP` | Sounds (any valid Bukkit Sound name, or empty to disable) |
| `sounds.debt-start` | `BLOCK_ANVIL_LAND` | Sounds (any valid Bukkit Sound name, or empty to disable) |
| `sounds.debt-end` | `ENTITY_PLAYER_LEVELUP` | Sounds (any valid Bukkit Sound name, or empty to disable) |
| `sounds.gui-click` | `UI_BUTTON_CLICK` | Sounds (any valid Bukkit Sound name, or empty to disable) |
| `save-interval` | `5` | Auto-save interval (minutes) |
| `debug` | `false` | Print debug info to console (disable after testing) |
<!-- END AUTO-GENERATED CONFIG REFERENCE -->

## Config version and migration

On startup and `/pvpadmin reload`, an older `config.yml` is migrated in place:

1. A timestamped backup is written to `plugins/SSoggyPvP-Manager/backups/config.yml.<timestamp>.bak`.
2. Legacy keys are converted, logged and retired (kept as comments where present).
3. Existing comments and unknown/custom keys are preserved.
4. `config-version` is updated to `2`; later runs do nothing.

See [Upgrade Notes](upgrade) for the exact legacy-key mapping and the one legacy
mode (`pvp-force-timer` `ratio-mode: debt`) that cannot be converted automatically.

## Messages and escaping

All `messages.*`, `gui.*`, `titles.*` and boss-bar titles support standard `&` color
codes. Common placeholders:

- `%time%`: formatted duration such as `1h 20m 5s`
- `%x%`, `%y%`, `%z%`: block coordinates (wand position messages)
- `%latest%`, `%current%`: versions (update-available message)
- `%killer%`, `%victim%`, `%world%`, `%reason%`: kill-feed / forced-death messages
- `%reason%`: forced reason in GUI lore (`zone` or `playtime debt`)

Dynamic values inserted into messages (player names, world names) are replaced in a
single pass and have color-code prefixes stripped, so names cannot inject formatting
or nested placeholders.

## Reloading and safety

Apply edits with `/pvpadmin reload`. The reload command migrates/reads `config.yml`
and reads `zones.yml` on an async worker thread (including any timestamped migration
backup), then applies the parsed values and refreshes managers/listeners on the main
thread; concurrent reload requests receive the busy message. Startup and shutdown still
perform YAML I/O because config must be loaded before enable and data flushed on
disable. Routine runtime saves (auto-save, deferred quit save, zone create/delete) run
asynchronously off the main thread. See [Known Limitations](known-limitations).
