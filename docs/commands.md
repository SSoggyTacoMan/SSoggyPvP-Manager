---
layout: default
title: Commands and permissions
description: Every command and permission in SSoggyPvP-Manager
---

## Player commands

| Command | What it does |
| ------- | ------------ |
| `/pvp` or `/pvp status` | Shows your PvP, why it is forced, how long that lasts, and your playtime |
| `/pvp on` | Turns your PvP on |
| `/pvp off` | Turns your PvP off. Not possible in a forced zone, with playtime debt, or shortly after a hit between players |
| `/pvp toggle` | Switches between on and off |
| `/pvp menu` | Opens the menu. `/pvp gui` does the same |
| `/pvp board` | Shows or hides the sidebar. Your choice is remembered |

## Admin commands

| Command | What it does |
| ------- | ------------ |
| `/pvpadmin wand` | Gives you the zone selection wand |
| `/pvpadmin zone create <name>` | Creates a zone from your selection. Names can have 1-32 letters, digits, `-` and `_` |
| `/pvpadmin zone delete <name>` | Deletes a zone |
| `/pvpadmin zone list` | Lists all zones |
| `/pvpadmin zone info <name>` | Shows a zone's world, corners and size |
| `/pvpadmin player <name> info` | Shows a player's toggle, debt, playtime and finished cycles |
| `/pvpadmin player <name> reset` | Resets all of that |
| `/pvpadmin player <name> setdebt <duration>` | Sets their forced PvP time: `300` (seconds), `20m`, `1h30m`. `0` clears it |
| `/pvpadmin player <name> setpvp <on\|off>` | Sets their toggle |
| `/pvpadmin reload` | Reloads `config.yml` and `zones.yml` |

The `player` commands also work for offline players who have joined before. Everything except `wand` and `zone create` works from the console.

## Permissions

| Permission | Default | Allows |
| ---------- | ------- | ------ |
| `pvptoggle.use` | everyone | `/pvp` |
| `pvptoggle.admin` | op | `/pvpadmin` and using the wand |
| `pvptoggle.bypass` | op | Playtime debt never forces PvP. Zones still do |
