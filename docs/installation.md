---
layout: default
title: Installation
description: Install or upgrade SSoggyPvP-Manager
---

## Requirements

| Server software | Minecraft | Java | Which jar |
| --------------- | --------- | ---- | --------- |
| Paper, Purpur, Spigot | 1.20.1 - 1.20.4 | 17 or newer | `SSoggyPvP-Manager-Paper` |
| Paper, Purpur, Spigot | 1.20.5 - 1.21.11 | 21 or newer | `SSoggyPvP-Manager-Paper` |
| Paper, Purpur, Spigot | 26.1 - 26.4.1 | 25 or newer | `SSoggyPvP-Manager-Paper` |
| Fabric, Quilt, NeoForge, Forge | 26.1 - 26.4.1 | 25 or newer | `SSoggyPvP-Manager-Mod` |

Folia is not supported, and there is no mod for Minecraft 1.21.11 and older, see the [FAQ](faq). Players install nothing.

## Install

1. Download the right jar from [GitHub Releases]({{ site.github.repository_url }}/releases/latest).
2. Put it in `plugins/` (Paper, Purpur, Spigot) or `mods/` (Fabric, Quilt, NeoForge, Forge).
3. Restart the server.

| File | Plugin | Mod |
| ---- | ------ | --- |
| `config.yml`: settings and messages | `plugins/SSoggyPvP-Manager/` | `config/ssoggypvp/` |
| `playerdata.yml`: each player's toggle, playtime, debt and stats | `plugins/SSoggyPvP-Manager/` | `<world>/ssoggypvp/` |
| `zones.yml`: zones, created with your first zone | `plugins/SSoggyPvP-Manager/` | `<world>/ssoggypvp/` |
| `admin.log`: changes made by admins | `plugins/SSoggyPvP-Manager/` | `<world>/ssoggypvp/` |

`<world>` is the folder of your world, usually `world`.

## Decide about playtime debt

Playtime debt is **on by default**: every 60 minutes played adds 20 minutes of forced PvP. If you don't want that, set this and run `/pvpadmin reload`:

```yaml
playtime:
  enabled: false
```

## Create your first zone

1. Run `/pvpadmin wand`.
2. Left click a corner block, then right click the opposite one.
3. Run `/pvpadmin zone create arena` for a zone where PvP is always on, or `/pvpadmin zone create spawn safe` for one where it is always off.

## Upgrade from PolarPvP-Manager

Up to version 2.2 the plugin was called PolarPvP-Manager.

1. Stop the server.
2. Delete the PolarPvP-Manager jar and add the new one.
3. Start the server.

If `plugins/SSoggyPvP-Manager/` has no config, zones or player data yet, they are copied from `plugins/PolarPvP-Manager/`. The old folder is not changed. Permissions have the same names as before. Wands from the old version stop working, so get a new one with `/pvpadmin wand`.

New settings are not added to an existing `config.yml`. They use their default until you add them, see [Configuration](configuration).

## Build from source

```bash
git clone {{ site.github.repository_url }}.git
cd SSoggyPvP-Manager
./gradlew build
```

You need Java 25. The jars are in `bukkit/build/libs/` and `mod/build/libs/`. Ignore the ones ending in `-slim`.
