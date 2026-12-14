---
layout: default
title: Configuration Reference
description: Configure default PvP state, messages, zone tools, and playtime debt
---

The main configuration file lives at `plugins/SSoggyPvP-Manager/config.yml`.

## Overview

The config controls:

- Default PvP behavior for new players
- Player-facing messages (with `%time%`, `%x%`, `%y%`, `%z%` placeholders)
- Playtime debt timing, caps, announcements, boss bar, and sounds
- Zone wand material and name
- Zone exit message cooldowns
- Save interval and debug logging

## Core Settings

```yaml
check-for-updates: true
default-pvp-state: false

playtime:
  minutes-per-cycle: 60
  hours-per-cycle: 1
  forced-seconds: 1200
  forced-minutes: 20
  debt-ratio-seconds-per-minute: -1
  max-debt-seconds: 0
  new-player-grace-minutes: 0
  solo-accumulate: true
  solo-forced: false
  announce-debt: true
  actionbar-countdown: true
  chat-reminder-interval: 0
  bossbar:
    enabled: true
    color: RED
    style: SOLID
    title: "&c&l⚔ Forced PvP &7— &f%time% &7remaining"

zone-wand-material: BLAZE_ROD
zone-wand-name: "&ePvP Zone Selector"

zone-bossbar:
  enabled: true
  color: RED
  style: SOLID
  title: "&c&l⚔ FORCED PvP ZONE"

zone-preview:
  enabled: true
  particle: FLAME
  max-points-per-edge: 20

zone-exit-cooldowns:
  chat: 3
  actionbar: 0

sounds:
  enabled: true
  toggle-on: ENTITY_EXPERIENCE_ORB_PICKUP
  toggle-off: ENTITY_ITEM_PICKUP
  zone-enter: ENTITY_ENDER_DRAGON_GROWL
  zone-exit: ENTITY_PLAYER_LEVELUP
  debt-start: BLOCK_ANVIL_LAND
  debt-end: ENTITY_PLAYER_LEVELUP

save-interval: 5
debug: false
```

## Default PvP State

```yaml
default-pvp-state: false
```

Controls whether new players begin with PvP enabled or disabled.

- `true`: new players start with PvP on
- `false`: new players start with PvP off

## Messages

All player-facing strings live under `messages:` and support standard Bukkit color codes.

Placeholders:

- `%time%`: formatted time such as `1h 20m 5s` (debt and forced-playtime messages)
- `%x%`, `%y%`, `%z%`: block coordinates (wand position messages)
- `%latest%`, `%current%`: versions (update-available message)

Example keys:

```yaml
messages:
  pvp-enabled: "&a&lPvP enabled!"
  pvp-disabled: "&c&lPvP disabled."
  pvp-forced-zone: "&4&lForced PvP zone!"
  pvp-forced-playtime: "&4&lForced PvP active! &f%time% &cremaining."
  zone-enter: "&c&l⚔ You entered a forced PvP zone!"
  zone-exit: "&a&l✓ You left the forced PvP zone."
  debt-started: "&c&l⚔ Forced PvP activated! &7Duration: &f%time%"
  debt-reminder: "&c⚔ Forced PvP remaining: &f%time%"
  debt-ended: "&a&l⚔ Your forced PvP period has ended!"
```

Useful format codes:

- `&a` green
- `&c` red
- `&e` yellow
- `&7` gray
- `&l` bold

## Playtime Settings

```yaml
playtime:
  minutes-per-cycle: 60
  hours-per-cycle: 1
  forced-seconds: 1200
  forced-minutes: 20
  debt-ratio-seconds-per-minute: -1
  max-debt-seconds: 0
  solo-accumulate: true
  solo-forced: false
  announce-debt: true
  actionbar-countdown: true
  chat-reminder-interval: 0
  bossbar:
    enabled: true
    color: RED
    style: SOLID
    title: "&c&l⚔ Forced PvP &7— &f%time% &7remaining"
```

- `minutes-per-cycle`: how many minutes of accumulated playtime triggers a forced PvP cycle (overrides `hours-per-cycle`)
- `hours-per-cycle`: legacy support; how many hours of playtime triggers a forced PvP cycle
- `forced-seconds`: how many seconds forced PvP lasts for each processed cycle (overrides `forced-minutes`)
- `forced-minutes`: legacy support; how many minutes forced PvP lasts for each processed cycle
- `debt-ratio-seconds-per-minute`: if >= 0, debt per cycle = `minutes-per-cycle` × ratio (overrides `forced-seconds`/`forced-minutes`); -1 disables
- `max-debt-seconds`: cap on total accumulated debt; 0 = unlimited
- `new-player-grace-minutes`: minutes of playtime before forced PvP debt can start (cycles during grace pass without debt); 0 = off
- `check-for-updates`: check GitHub releases for a newer version on startup
- `solo-accumulate`: whether playtime accumulates when a player is online alone
- `solo-forced`: whether forced PvP debt counts down when a player is online alone
- `announce-debt`: send a chat message when debt starts or is extended
- `actionbar-countdown`: show a per-second action bar countdown while in debt
- `chat-reminder-interval`: seconds between chat reminders while in debt; 0 = off
- `bossbar.enabled/color/style/title`: boss bar countdown shown while in debt

See [Playtime System](playtime-system) for behavior details.

## Zone Tooling

```yaml
zone-wand-material: BLAZE_ROD
zone-wand-name: "&ePvP Zone Selector"
```

Any valid Bukkit material can be used as the zone selector wand, and its display name is configurable. Zone names may contain 1-32 letters, digits, `-` and `_`.

## Zone Boss Bar

```yaml
zone-bossbar:
  enabled: true
  color: RED
  style: SOLID
  title: "&c&l⚔ FORCED PvP ZONE"
```

While a player is inside a forced PvP zone, a boss bar is shown at the top of their screen. Set `enabled: false` to disable it.

## Zone Preview Particles

```yaml
zone-preview:
  enabled: true
  particle: FLAME
  max-points-per-edge: 20
```

Admins holding the wand see a live particle outline of their current two-corner selection. `particle` accepts any Bukkit particle name; `max-points-per-edge` (1-50) caps the particle count per cuboid edge.

## Combat Tag

```yaml
combat-tag:
  seconds: 10

messages:
  in-combat: "&c&l⚔ &cYou are in combat! You can't disable PvP for &f%time%&c."
```

Any player-vs-player attack tags both players: `/pvp off` is blocked while the tag lasts (`%time%` shows the remaining time). Set `seconds: 0` to disable. `/pvp status` shows your combat state.

## GUI Menu

```yaml
gui:
  enabled: true
  title: "&6&l⚔ SSoggyPvP"
  toggle-on: "&a&lPvP: ON"
  toggle-off: "&c&lPvP: OFF"
  forced-lore: "&c&lFORCED: %reason%"
  click-to-toggle: "&7Click to toggle PvP"
  info-name: "&e&lYour Status"
  close-name: "&c&lClose"
  in-zone-name: "&e&lForced PvP Zone"
  not-in-zone-name: "&7Not in a forced zone"
```

`/pvp menu` opens a clickable menu with a PvP toggle button (respects forced zones, debt, and the combat tag), a live status page, a zone indicator, and a close button. It refreshes every half second while open.

## Screen Titles

```yaml
titles:
  enabled: true
  fade-in: 10
  stay: 40
  fade-out: 10
  zone-enter:
    title: "&c&l⚔ FORCED PvP ZONE"
    subtitle: "&7You can't disable PvP here"
  debt-start:
    title: "&c&l⚔ FORCED PvP ACTIVATED"
    subtitle: "&f%time% &7of forced PvP"
  debt-end:
    title: "&a&l✓ FORCED PvP ENDED"
    subtitle: "&7You can toggle PvP freely again"
```

Big center-screen titles fire when entering a forced zone and when playtime debt starts or ends.

## Scoreboard Sidebar

```yaml
scoreboard:
  enabled: true
  title: "&6&l⚔ SSoggyPvP"
```

A live sidebar with PvP state, forced status, debt, next forced cycle, combat tag, and playtime. Players toggle it with `/pvp board`; the choice is stored per player.

## Kill Feed

```yaml
kill-feed:
  enabled: true

messages:
  kill-feed: "&c⚔ &f%killer% &7slain &f%victim% &7at &f%world% %x%, %y%, %z%"
  forced-death: "&4☠ &f%victim% &cdied in forced PvP &7(%reason%&7)"
```

Real PvP kills (both players PvP-enabled, killer present) are broadcast with coordinates. Deaths during forced PvP (zone or playtime debt) get a second, distinct announcement. Placeholders: `%killer%`, `%victim%`, `%world%`, `%x%`, `%y%`, `%z%`, `%reason%`.

## Sounds

```yaml
sounds:
  enabled: true
  toggle-on: ENTITY_EXPERIENCE_ORB_PICKUP
  toggle-off: ENTITY_ITEM_PICKUP
  zone-enter: ENTITY_ENDER_DRAGON_GROWL
  zone-exit: ENTITY_PLAYER_LEVELUP
  debt-start: BLOCK_ANVIL_LAND
  debt-end: ENTITY_PLAYER_LEVELUP
```

Any valid Bukkit `Sound` name can be used per key, or leave a key empty to disable that sound. Set `sounds.enabled: false` to mute everything.

## Zone Exit Cooldowns

```yaml
zone-exit-cooldowns:
  chat: 3
  actionbar: 0
```

These values control how often players can receive leave-zone notifications.

- `chat`: cooldown in seconds for chat messages
- `actionbar`: cooldown in seconds for action bar messages
- `0`: no cooldown

## Persistence and Debugging

```yaml
save-interval: 5
debug: false
```

- `save-interval`: automatic save cadence in minutes
- `debug`: enables extra console logging for troubleshooting

## Applying Changes

Most config changes can be applied with:

```bash
/pvpadmin reload
```
