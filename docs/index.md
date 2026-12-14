---
layout: default
title: SSoggyPvP-Manager Documentation
description: PvP toggle plugin with forced zones and playtime-based PvP enforcement
---

SSoggyPvP-Manager gives players direct control over their PvP status while giving administrators tools to force PvP in specific regions and during configured playtime debt windows.

## Overview

- Player-controlled PvP toggling with `/pvp on`, `/pvp off`, `/pvp toggle`, `/pvp status`, `/pvp menu` and `/pvp board`
- Forced PvP zones for arenas, dungeons, events, or contested areas
- Playtime-based forced PvP cycles with configurable solo-accumulate/solo-forced behavior
- Boss bar, action bar, chat reminders, titles, GUI, scoreboard and sounds while forced PvP is active
- Kill feed and forced-PvP death announcements, plus a combat tag after player hits
- Versioned `config.yml` (`config-version: 2`) with automatic timestamped migration backups
- YAML-backed persistence for player data and zone definitions
- Fully configurable messages, sounds, wand, save interval, and debug logging

## Requirements

- Minecraft 1.20+
- Java 17+
- Bukkit, Spigot, Paper, or Purpur

## Documentation

- [Quick Start](quick-start)
- [Installation](installation)
- [Configuration](configuration)
- [Commands](commands)
- [Permissions](#permissions)
- [Zones](zones)
- [Playtime System](playtime-system)
- [Edge-Case Matrix](edge-cases)
- [Upgrade Notes](upgrade)
- [Known Limitations](known-limitations)
- [CI and Release Process](release-process)
- [Troubleshooting](troubleshooting)
- [FAQ](faq)

## Permissions

| Permission | Default | Purpose |
| --- | --- | --- |
| `pvptoggle.use` | true | Use `/pvp` commands |
| `pvptoggle.admin` | op | Use `/pvpadmin` commands |
| `pvptoggle.bypass` | op | Skip playtime debt forced PvP |

## Quick Start Summary

1. Drop the jar into `plugins/` and start the server.
2. Adjust `plugins/SSoggyPvP-Manager/config.yml` (see the generated [Configuration](configuration) reference).
3. Give admins access to `pvptoggle.admin`.
4. Create a zone with `/pvpadmin wand` and `/pvpadmin zone create <name>`.
5. Test forced PvP with `/pvp status` and `/pvpadmin player <name> setdebt 20m`.

## Key Features

### Player Control

Players can opt in or out of PvP when they are not currently forced into combat by a zone, active playtime debt or combat tag. Creative and spectator players are exempt from PvP-toggle combat handling.

### Zone Enforcement

Admins can define rectangular forced PvP regions with an in-game wand, particle preview, zone boss bar and enter/exit messages.

### Playtime Debt

The plugin can periodically force players into PvP after a configured amount of playtime. Debt persists across sessions; countdown while alone is controlled by `solo-forced` and playtime accumulation while alone by `solo-accumulate`. Offline time never advances playtime or drains debt.

## Support

- [Repository]({{ site.github.repository_url }})
- [Issue Tracker]({{ site.github.repository_url }}/issues)
- [Releases]({{ site.github.repository_url }}/releases)
