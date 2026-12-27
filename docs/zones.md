---
layout: default
title: Zones
description: Create and manage PvP zones and safe zones
---

PvP is always on inside a **PvP zone** and always off inside a **safe zone**, whatever the player's own toggle says. Zones are boxes in one world. Where zones overlap, the smallest one counts, so you can put an arena inside a safe spawn.

## Create a zone

1. Run `/pvpadmin wand`.
2. Left click one corner block and right click the opposite one. A particle outline shows the selected box while you hold the wand.
3. Run `/pvpadmin zone create <name>` for a PvP zone, or `/pvpadmin zone create <name> safe` for a safe zone.

The two corners also set the zone's height. Add `full-height` at the end to cover everything from bedrock to the sky.

## Whole worlds

```yaml
pvp-worlds: [world_the_end]
safe-worlds: [lobby]
```

Zones are exceptions: a safe zone also works in a PvP world, and a PvP zone in a safe world. In the mod the worlds are called `overworld`, `the_nether` and `the_end`. Worlds from other mods include the mod's name, such as `somemod:moon`.

## Manage zones

```
/pvpadmin zone list
/pvpadmin zone info arena
/pvpadmin zone type arena safe
/pvpadmin zone delete arena
```

## Edit zones.yml

```yaml
zones:
  arena:
    name: arena
    type: pvp
    world: world
    x1: 100
    y1: -64
    z1: 100
    x2: 200
    y2: 320
    z2: 200
```

`type` is `pvp` or `safe`. Run `/pvpadmin reload` after editing. A zone that misses its world or a coordinate is skipped with a warning in the console. If the file cannot be read at all, the zones that were loaded stay active, and the plugin tries to keep a copy of the file next to it. The console tells you whether that worked.

## What players see

Entering a zone shows a message, a sound and a boss bar, and for PvP zones a title. Leaving shows a message and plays a sound. This also works after teleporting, respawning or logging in, and when a zone appears around a player. See `zone-bossbar`, `titles`, `sounds`, `zone-exit-cooldowns` and `messages` in the [configuration](configuration).

Fights don't end at the border: after a hit, PvP stays on for both players for `combat-tag.seconds`, also when one of them runs out of a PvP zone or into a safe zone.
