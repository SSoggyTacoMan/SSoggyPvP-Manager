---
layout: default
title: Installation
description: Install or upgrade SSoggyPvP-Manager
---

## Requirements

| Minecraft | Java |
| --------- | ---- |
| 1.20.1 - 1.20.4 | 17 or newer |
| 1.20.5 - 1.21.11 | 21 or newer |
| 26.1 - 26.4.1 | 25 or newer |

Use Paper, Purpur or Spigot. Fabric, Forge, NeoForge and Folia are not supported, see the [FAQ](faq).

## Install

1. Download the jar from [GitHub Releases]({{ site.github.repository_url }}/releases/latest).
2. Put it in `plugins/`.
3. Restart the server.

The plugin creates its files in `plugins/SSoggyPvP-Manager/`:

- `config.yml`: settings and messages
- `playerdata.yml`: each player's toggle, playtime and debt
- `zones.yml`: forced PvP zones, created with your first zone

## Decide about playtime debt

Playtime debt is **on by default**: every 60 minutes played adds 20 minutes of forced PvP. If you only want the toggle and zones, set this and run `/pvpadmin reload`:

```yaml
playtime:
  enabled: false
```

## Create your first zone

1. Run `/pvpadmin wand`.
2. Left click a corner block, then right click the opposite one.
3. Run `/pvpadmin zone create arena`.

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
mvn clean verify
```

The plugin is `target/SSoggyPvP-Manager-<version>.jar`.
