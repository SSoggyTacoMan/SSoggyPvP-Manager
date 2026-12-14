# SSoggyPvP-Manager

[![CI Tests](https://github.com/SSoggyTacoMan/SSoggyPvP-Manager/actions/workflows/ci.yml/badge.svg)](https://github.com/SSoggyTacoMan/SSoggyPvP-Manager/actions/workflows/ci.yml)
[![Build Plugin Release](https://github.com/SSoggyTacoMan/SSoggyPvP-Manager/actions/workflows/build-plugin-release.yml/badge.svg)](https://github.com/SSoggyTacoMan/SSoggyPvP-Manager/actions/workflows/build-plugin-release.yml)

**Version 2.3.0** | Minecraft 1.20+ | Bukkit/Spigot/Paper/Purpur | [GitHub](https://github.com/SSoggyTacoMan/SSoggyPvP-Manager) | [Documentation](https://SSoggyTacoMan.github.io/SSoggyPvP-Manager/)

A comprehensive Minecraft PvP management plugin that provides players with control over their PvP status while giving administrators powerful tools to enforce PvP in specific zones and through playtime-based mechanics.

## Features

- Player-controlled PvP toggling (`/pvp on|off|toggle|status`); melee, projectiles, tridents, fishing hooks, pets, TNT, and lingering potions are covered
- Administrator-defined forced PvP zones with a selection wand, particle preview and zone boss bar
- Playtime-based forced PvP system with configurable cycles, debt ratio, caps, grace period, `solo-accumulate`, and `solo-forced`
- Boss bar while inside a forced zone, plus boss bar, action bar, chat reminders, and sounds while forced PvP debt is active
- Kill feed: real PvP kills are broadcast with coordinates, and deaths during forced PvP get a distinct announcement (including environmental deaths with no killer)
- Combat tag: getting hit by a player blocks `/pvp off` for a few seconds, so you can't become immune mid-fight
- In-game UI: `/pvp menu` opens a clickable PvP menu, `/pvp board` toggles a live scoreboard sidebar, and forced-PvP events fire screen titles
- `/pvp status` shows your next forced PvP cycle countdown
- Versioned `config.yml` (`config-version: 2`) with automatic timestamped backup and logged legacy-key migration
- Compatible with Bukkit, Spigot, Paper, and Purpur
- Fully customizable messages, sounds, and wand with color code support; dynamic player/world names are escaped against formatting/placeholder injection
- Persistent YAML data storage with asynchronous routine saves and automatic save intervals

## Requirements

- Minecraft Server 1.20+
- Java 17 or higher
- Bukkit/Spigot/Paper/Purpur

## Installation

1. Download the latest release JAR file
2. Place the JAR file in your server's `plugins/` directory
3. Start or restart your server
4. Configure the plugin by editing `plugins/SSoggyPvP-Manager/config.yml`
5. Use `/pvpadmin reload` to apply configuration changes without restarting

Upgrading from an older config? See [Upgrade Notes](docs/upgrade.md) — a timestamped
backup is created in `plugins/SSoggyPvP-Manager/backups/` before `config-version: 2`
migration. See [Known Limitations](docs/known-limitations.md) for documented caveats.

## Commands

### Player Commands

| Command | Description | Permission |
|---------|-------------|------------|
| `/pvp on` | Enable your PvP status | `pvptoggle.use` |
| `/pvp off` | Disable your PvP status | `pvptoggle.use` |
| `/pvp toggle` | Flip your PvP status | `pvptoggle.use` |
| `/pvp status` | Check your current PvP status | `pvptoggle.use` |
| `/pvp menu` (alias `/pvp gui`) | Open the clickable PvP menu (GUI) | `pvptoggle.use` |
| `/pvp board` | Toggle the scoreboard sidebar | `pvptoggle.use` |

### Admin Commands

| Command | Description | Permission |
|---------|-------------|------------|
| `/pvpadmin wand` | Get the zone selection wand | `pvptoggle.admin` |
| `/pvpadmin zone create <name>` | Create a forced PvP zone | `pvptoggle.admin` |
| `/pvpadmin zone delete <name>` | Remove a forced PvP zone | `pvptoggle.admin` |
| `/pvpadmin zone list` | List all zones | `pvptoggle.admin` |
| `/pvpadmin zone info <name>` | Display zone details | `pvptoggle.admin` |
| `/pvpadmin player <name> info` | View player PvP information | `pvptoggle.admin` |
| `/pvpadmin player <name> reset` | Reset player's PvP data | `pvptoggle.admin` |
| `/pvpadmin player <name> setdebt <duration>` | Set player's forced PvP debt (`300`, `20m`, `1h30m`) | `pvptoggle.admin` |
| `/pvpadmin player <name> setpvp <on|off>` | Set player's PvP toggle directly | `pvptoggle.admin` |
| `/pvpadmin reload` | Reload and migrate configuration | `pvptoggle.admin` |

Commands check their permission explicitly (including tab completion; non-admins
cannot list players or zones through completion).

## Permissions

| Permission | Description | Default |
|------------|-------------|---------|
| `pvptoggle.use` | Allows using /pvp commands | `true` (all players) |
| `pvptoggle.admin` | Allows using /pvpadmin commands | `op` |
| `pvptoggle.bypass` | Bypass forced PvP from playtime debt | `op` |

## Zone Management

Forced PvP zones are areas where players cannot disable PvP, regardless of their personal setting.

### Creating Zones

1. Use `/pvpadmin wand` to obtain the zone selection wand (default: Blaze Rod)
2. Left-click one corner block of your desired zone
3. Right-click the opposite corner block
4. Both blocks must be in the same world
5. Run `/pvpadmin zone create <name>` to create the zone (names: 1-32 letters, digits, `-`, `_`)

### Managing Zones

- List all zones: `/pvpadmin zone list`
- View zone details: `/pvpadmin zone info <name>`
- Delete a zone: `/pvpadmin zone delete <name>`

## Playtime Debt System

The playtime debt system automatically enforces periods of mandatory PvP based on player activity.

- Players accumulate playtime as they play on the server (by default, even when online alone; set `solo-accumulate: false` to require 2+ players)
- After `minutes-per-cycle` minutes (default 60), players enter a forced PvP period
- During forced PvP, players cannot disable PvP, and they see a boss bar + action bar countdown (plus optional chat reminders and sounds)
- Forced PvP lasts for `forced-seconds` (default 1200 seconds per cycle), or uses `debt-ratio-seconds-per-minute` when set
- By default, debt only counts down when 2 or more players are online; set `solo-forced: true` to also count down while alone
- Logging out does not reduce or reset debt; offline time does not drain debt
- `/pvp status` shows how long until your next forced PvP cycle

## Configuration

The plugin configuration is located at `plugins/SSoggyPvP-Manager/config.yml`.
The full, generated key reference is below (the same block is generated into the docs
site by `tools/generate-config-docs.sh` and checked by CI).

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

### Message Customization

All messages are configurable in `config.yml`. Use `&` color codes for formatting:

- `&a` - Green
- `&c` - Red
- `&7` - Gray
- `&l` - Bold
- And more (standard Minecraft color codes)

Placeholders: `%time%` (formatted duration, e.g. `1h 20m 5s`), `%x%`/`%y%`/`%z%` (wand coordinates), `%killer%`/`%victim%`/`%world%`/`%reason%` (kill feed and forced deaths), `%latest%`/`%current%` (update message versions). Dynamic names/world values are sanitized so color codes and nested placeholders cannot be injected.

## Data Storage

The plugin stores data in YAML files in `plugins/SSoggyPvP-Manager/`:

- `playerdata.yml` - Player PvP states, playtime, and debt information
- `zones.yml` - Zone definitions and boundaries
- `backups/` - Timestamped config backups created before migration

Data is saved:
- Every `save-interval` minutes (default 5, asynchronous)
- When a player quits (deferred asynchronous batch save)
- Synchronously when the server shuts down/disables the plugin

## Building, Testing and CI

Requirements:
- Maven 3.6 or higher
- Java 17 or higher

```bash
mvn verify
```

This compiles, runs all tests (JUnit 5, Mockito and MockBukkit event wiring) and builds
`target/SSoggyPvP-Manager-2.3.0.jar`. CI runs `mvn verify` on Java 17 and 21 for every
PR; tag releases attach a SHA-256 checksum and use reproducible build settings. See
[CI and Release Process](docs/release-process.md) and the disposable manual Paper
harness in [tools/test-server/README.md](tools/test-server/README.md).

## Documentation

- [Commands](docs/commands.md)
- [Configuration](docs/configuration.md)
- [Playtime System](docs/playtime-system.md)
- [Zones](docs/zones.md)
- [Edge-Case Matrix](docs/edge-cases.md)
- [Upgrade Notes](docs/upgrade.md)
- [Known Limitations](docs/known-limitations.md)
- [CI and Release Process](docs/release-process.md)
- [Troubleshooting](docs/troubleshooting.md)
- [FAQ](docs/faq.md)

## Troubleshooting

### PvP toggle not working

- Verify the player has the `pvptoggle.use` permission
- Check if the player is in a forced PvP zone
- Check if the player has active playtime debt
- Review configuration settings

### Debug Mode

Enable debug logging to troubleshoot issues:

1. Set `debug: true` in `config.yml`
2. Reload the plugin with `/pvpadmin reload`
3. Check console logs for detailed information

### Common Issues

- **Plugin not loading**: Ensure you are running Java 17 or higher
- **Commands not working**: Check permissions are properly configured
- **Zones not saving**: Verify file permissions on the plugin data directory
- **Old config was changed**: Check `plugins/SSoggyPvP-Manager/backups/` and server log lines prefixed `[ConfigMigration]`

## Support

For bug reports, feature requests, or support, please open an issue on the GitHub repository.

## AI-use disclosure

Parts of this project were built, tested and documented with the help of AI coding
tools and AI-assisted code review. Earlier 2.3.0 feature stacks were generated with
Mistral Vibe; later config migration, tests, documentation and hardening changes were
made with an AI coding-agent assistant. All changes are reviewed and verified by the
maintainer, and CI runs the automated test suite; see the commit history for details.

## License

This plugin is licensed under GPL-3.0. See the LICENSE file for details.
