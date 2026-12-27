---
layout: default
title: Zones
description: Create and manage forced PvP zones
---

PvP is always on inside a zone, whatever the player's own toggle says. Zones are boxes in one world.

## Create a zone

1. Run `/pvpadmin wand`.
2. Left click one corner block and right click the opposite one. A particle outline shows the selected box while you hold the wand.
3. Run `/pvpadmin zone create <name>`.

The two corners also set the zone's height. To cover everything from bedrock to the sky, click one low and one high block, or edit `y1` and `y2` in `zones.yml` afterwards.

## Manage zones

```
/pvpadmin zone list
/pvpadmin zone info arena
/pvpadmin zone delete arena
```

## Edit zones.yml

```yaml
zones:
  arena:
    name: arena
    world: world
    x1: 100
    y1: -64
    z1: 100
    x2: 200
    y2: 320
    z2: 200
```

Run `/pvpadmin reload` after editing. A zone that misses its world or a coordinate is skipped with a warning in the console. If the file cannot be read at all, the zones that were loaded stay active, and the plugin tries to keep a copy of the file next to it. The console tells you whether that worked.

## What players see

Entering a zone shows a message, a title, a sound and a boss bar. Leaving shows a message and plays a sound. This also works after teleporting, respawning or logging in, and when a zone appears around a player. See `zone-bossbar`, `titles`, `sounds`, `zone-exit-cooldowns` and `messages` in the [configuration](configuration).

A player who leaves a zone with their own PvP turned off can no longer be hurt by players, even right after a hit, unless they have [playtime debt](playtime-system).
