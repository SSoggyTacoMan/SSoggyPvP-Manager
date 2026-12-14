---
layout: default
title: Zone Management
description: Create and manage forced PvP regions with the zone selector wand
---

Forced PvP zones are rectangular regions where players cannot disable PvP, even if their manual toggle is off.

## Use Cases

- Arenas
- Dungeons
- Event areas
- High-value resource zones
- Spawn-adjacent combat rings

## How Zone Selection Works

Admins create zones with a configurable wand item.

Default wand material and name:

```yaml
zone-wand-material: BLAZE_ROD
zone-wand-name: "&ePvP Zone Selector"
```

The wand sets two corners:

- Left click: position 1
- Right click: position 2

Both corners must be in the same world. Zone names may contain 1-32 letters, digits, `-` and `_`.

## Creating a Zone

1. Run `/pvpadmin wand`.
2. Left click the first corner block.
3. Right click the opposite corner block.
4. Run `/pvpadmin zone create <name>`.

The selection is cleared after a successful create, so you can immediately select a new zone.

While holding the wand with both corners selected, you see a live particle outline of the selection:

```yaml
zone-preview:
  enabled: true
  particle: FLAME
  max-points-per-edge: 20
```

Example:

```bash
/pvpadmin wand
/pvpadmin zone create arena
```

## Inspecting and Removing Zones

```bash
/pvpadmin zone list
/pvpadmin zone info arena
/pvpadmin zone delete arena
```

## Zone Messages

The plugin supports forced-zone messaging through config keys such as:

```yaml
messages:
  pvp-forced-zone: "&4&lWarning: forced PvP zone."
  zone-enter: "&c&l⚔ You entered a forced PvP zone!"
  zone-exit: "&a&l✓ You left the forced PvP zone."
```

Enter/exit can also play configurable sounds:

```yaml
sounds:
  zone-enter: ENTITY_ENDER_DRAGON_GROWL
  zone-exit: ENTITY_PLAYER_LEVELUP
```

Exit notifications are rate-limited with:

```yaml
zone-exit-cooldowns:
  chat: 3
  actionbar: 0
```

While inside a zone, players also see a boss bar:

```yaml
zone-bossbar:
  enabled: true
  color: RED
  style: SOLID
  title: "&c&l⚔ FORCED PvP ZONE"
```

## Operational Notes

- Zone enforcement overrides player preference.
- Zone state is persisted in `zones.yml`.
- Zone creation fails if the selection is incomplete or spans different worlds.
- If a zone is deleted/recreated while a player stands still inside it, protection updates immediately for logic; the zone boss bar and exit message clear on the player's next block move (see [Known Limitations](known-limitations)).
