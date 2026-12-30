---
layout: default
title: Troubleshooting
description: Fix common problems with SSoggyPvP-Manager
---

## The plugin does not load

- Check that you have the [right jar for your server, and the Java version it needs](installation).
- Look for the first error that mentions SSoggyPvP-Manager in `logs/latest.log`.
- If the console says PolarPvP-Manager is still installed, delete that jar. Both plugins use the same commands.

## A player cannot turn PvP off

Ask them to run `/pvp status`. It shows what forces PvP: a zone, a world, an event, playtime debt, or a fight that just happened.

## Players cannot hurt each other

Both need PvP on, and neither may be in a safe zone, a safe world or a truce. If that is the case, check whether another plugin (such as WorldGuard), `pvp=false` in `server.properties` or a team without friendly fire blocks it.

## Playtime debt does nothing for me

Operators have `pvptoggle.bypass`. Test with a normal account, or take the permission away from yourself with your permissions plugin.

## Debt does not count down

Debt counts down only while at least `playtime.min-players` (2) players are online. Set `playtime.solo-forced: true` to change that. It also pauses in `disabled-worlds` and safe zones, during a truce and, with `afk-minutes`, for AFK players.

## A zone cannot be created

- Select both corners first, in the same world.
- Use only letters, digits, `-` and `_` in the name.
- Check `/pvpadmin zone list` for a zone with the same name.

## The wand does nothing

Wands from version 2.2 and older no longer work. Get a new one with `/pvpadmin wand`. You also need `pvptoggle.admin`.

## The sidebar does not show, or name colors disappeared

See [Sidebar and other plugins](configuration#sidebar-and-other-plugins).

## There is a file ending in .broken

`playerdata.yml` or `zones.yml` could not be read, usually because of a typo. The plugin keeps a copy and refuses to overwrite `playerdata.yml` until you fix it. Stop the server, fix the copy, rename it back and start the server.

## Still stuck?

Set `debug: true`, run `/pvpadmin reload`, and make it happen again. Then [open an issue]({{ site.github.repository_url }}/issues) with the log. Turn debug off afterwards, because it writes a line for every check.
