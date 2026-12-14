---
layout: default
title: Quick Start Guide
description: Get SSoggyPvP-Manager running with the minimum required setup
---

This is the shortest path to a working SSoggyPvP-Manager installation.

## Before You Start

- Minecraft 1.20+ server
- Java 17+
- Bukkit, Spigot, Paper, or Purpur

## Setup Steps

### Step 1: Install the Plugin

Place the built jar in your server's `plugins/` directory and start the server once.

### Step 2: Generate the Config

After first startup, the plugin creates:

- `plugins/SSoggyPvP-Manager/config.yml` (with `config-version: 2`)
- `plugins/SSoggyPvP-Manager/playerdata.yml`
- `plugins/SSoggyPvP-Manager/zones.yml`

If an older config exists, it is backed up to
`plugins/SSoggyPvP-Manager/backups/` and migrated automatically; see
[Upgrade Notes](upgrade).

### Step 3: Review Core Settings

Start with these values in `config.yml`:

```yaml
config-version: 2
default-pvp-state: false

playtime:
  minutes-per-cycle: 60
  forced-seconds: 1200
  solo-accumulate: true
  solo-forced: false

zone-wand-material: BLAZE_ROD
save-interval: 5
debug: false
```

Full key reference (generated from `config.yml`): [Configuration](configuration).

### Step 4: Test Player Commands

Join the server and run:

```bash
/pvp status
/pvp on
/pvp off
/pvp menu
/pvp board
```

### Step 5: Create a Forced PvP Zone

1. Run `/pvpadmin wand`
2. Left-click the first corner block
3. Right-click the opposite corner block
4. Run `/pvpadmin zone create arena`
5. Confirm the zone with `/pvpadmin zone list`

### Step 6: Test Playtime Debt

Grant yourself debt directly without waiting for a cycle:

```bash
/pvpadmin player YourName setdebt 20m
```

Run `/pvp status` to confirm forced PvP is active. Clear it with `setdebt 0`.

## Next Steps

- Read [Configuration](configuration) for the generated reference.
- Read [Zones](zones) for zone details.
- Read [Playtime System](playtime-system) for debt behavior.
- Read [Known Limitations](known-limitations) before deploying.
