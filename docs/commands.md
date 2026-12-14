---
layout: default
title: Commands Reference
description: Complete list of player and admin commands for SSoggyPvP-Manager
---

All commands check their permission explicitly (including tab completion), and tab completion never exposes player/zone lists to non-admins.

## Player Commands

### `/pvp`

Shows your current PvP status when used without arguments.

**Permission:** `pvptoggle.use`

```bash
/pvp
```

### `/pvp on`

Enable your manual PvP toggle.

**Permission:** `pvptoggle.use`

```bash
/pvp on
```

### `/pvp off`

Disable your manual PvP toggle. Blocked while PvP is forced by a zone or playtime debt, and for `combat-tag.seconds` after you were hit by another player.

**Permission:** `pvptoggle.use`

```bash
/pvp off
```

### `/pvp toggle`

Flip your manual PvP toggle (on becomes off, off becomes on), unless PvP is currently forced.

**Permission:** `pvptoggle.use`

```bash
/pvp toggle
```

### `/pvp status`

Show whether your effective PvP state is enabled, whether you are forced, your playtime debt, and how long until the next forced PvP cycle.

**Permission:** `pvptoggle.use`

```bash
/pvp status
```

### `/pvp menu` (alias `/pvp gui`)

Open a clickable in-game menu with a live PvP toggle button, your status, and zone indicator. The menu refreshes itself while open. Disable with `gui.enabled: false`.

**Permission:** `pvptoggle.use`

```bash
/pvp menu
```

### `/pvp board`

Toggle the scoreboard sidebar, which shows your live PvP state, forced status, debt countdown, next forced cycle, and playtime. Your choice is remembered across sessions.

**Permission:** `pvptoggle.use`

```bash
/pvp board
```

## Admin Commands

All admin commands require `pvptoggle.admin`.

### `/pvpadmin wand`

Give yourself the zone selection wand.

```bash
/pvpadmin wand
```

### `/pvpadmin zone create <name>`

Create a forced PvP zone from your current wand selection.

Zone names may contain 1-32 letters, digits, `-` and `_`.

```bash
/pvpadmin zone create arena
```

### `/pvpadmin zone delete <name>`

Delete an existing zone.

```bash
/pvpadmin zone delete arena
```

### `/pvpadmin zone list`

List all configured zones.

```bash
/pvpadmin zone list
```

### `/pvpadmin zone info <name>`

Display a zone's world and corner coordinates.

```bash
/pvpadmin zone info arena
```

### `/pvpadmin player <name> info`

Show a player's PvP toggle, total playtime, processed cycles, and debt.

```bash
/pvpadmin player Steve info
```

### `/pvpadmin player <name> reset`

Reset stored data for a player.

```bash
/pvpadmin player Steve reset
```

### `/pvpadmin player <name> setdebt <duration>`

Set a player's forced PvP debt directly. Accepts plain seconds (`300`) or durations with `s`/`m`/`h`/`d` suffixes (`20m`, `1h30m`). Use `0` to clear debt.

```bash
/pvpadmin player Steve setdebt 1200
/pvpadmin player Steve setdebt 20m
/pvpadmin player Steve setdebt 1h30m
```

### `/pvpadmin player <name> setpvp <on|off>`

Set a player's manual PvP toggle directly.

```bash
/pvpadmin player Steve setpvp on
```

### `/pvpadmin reload`

Reload `config.yml` from disk.

```bash
/pvpadmin reload
```

## Permissions

| Permission | Description | Default |
| ---------- | ----------- | ------- |
| `pvptoggle.use` | Use `/pvp` commands | true |
| `pvptoggle.admin` | Use `/pvpadmin` commands | op |
| `pvptoggle.bypass` | Ignore playtime-based forced PvP debt (zones still apply) | op |
