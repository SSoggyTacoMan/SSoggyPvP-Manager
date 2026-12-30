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
| `/pvp off` | Turns your PvP off. Not possible while something else forces it on, see `/pvp status` |
| `/pvp toggle` | Switches between on and off |
| `/pvp menu` | Opens the menu. `/pvp gui` does the same |
| `/pvp board` | Shows or hides the sidebar. Your choice is remembered |
| `/pvp stats [player]` | Shows kills, deaths and streaks |
| `/pvp top` | Shows the ten players with the most kills |
| `/pvp list` | Shows who has PvP on right now |

Kills count when a player kills another player. Killing the same player again within 5 minutes does not count (`stats.same-victim-minutes`).

## Admin commands

| Command | What it does |
| ------- | ------------ |
| `/pvpadmin wand` | Gives you the zone selection wand |
| `/pvpadmin zone create <name> [pvp\|safe] [full-height]` | Creates a zone from your selection, a PvP zone unless you add `safe`. Names can have 1-32 letters, digits, `-` and `_` |
| `/pvpadmin zone type <name> <pvp\|safe>` | Changes what a zone does |
| `/pvpadmin zone delete <name>` | Deletes a zone |
| `/pvpadmin zone list` | Lists all zones |
| `/pvpadmin zone info <name>` | Shows a zone's type, world, corners and size |
| `/pvpadmin player <name> info` | Shows a player's toggle, debt, playtime, finished cycles, kills and deaths |
| `/pvpadmin player <name> reset` | Resets all of that |
| `/pvpadmin player <name> setdebt <duration>` | Sets their forced PvP time: `300` (seconds), `20m`, `1h30m`. `0` clears it |
| `/pvpadmin player <name> setpvp <on\|off>` | Sets their toggle |
| `/pvpadmin event <pvp\|truce> [duration]` | Turns PvP on or off for everyone, until you stop it when you give no duration |
| `/pvpadmin event stop` | Ends the event or truce |
| `/pvpadmin log [lines]` | Shows the latest changes made with these commands, and who made them (1-100, default 10) |
| `/pvpadmin reload` | Reloads `config.yml` and `zones.yml` |

The `player` commands also work for offline players who have joined before. Everything except `wand` and `zone create` works from the console.

## Events and truces

`/pvpadmin event pvp 30m` turns PvP on for everyone for half an hour, except in safe zones and safe worlds. `/pvpadmin event truce 1h` turns it off for everyone, even in PvP zones. Only one of them runs at a time. A boss bar shows how long it lasts (`event-bossbar`). An event ends when the server stops.

## Permissions

| Permission | Default | Allows |
| ---------- | ------- | ------ |
| `pvptoggle.use` | everyone | `/pvp` |
| `pvptoggle.admin` | op | `/pvpadmin` and using the wand |
| `pvptoggle.bypass` | op | Playtime debt never forces PvP. Zones still do |
