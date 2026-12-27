---
layout: default
title: SSoggyPvP-Manager
description: Per-player PvP toggle, PvP and safe zones, and playtime debt for Paper, Purpur, Spigot, Fabric, Quilt, NeoForge and Forge
---

![SSoggyPvP](assets/img/banner.png)

Players choose whether they take part in PvP. You choose where and when they don't get a choice.

A player can be hurt by another player only when PvP is on for **both** of them. The first of these that applies decides:

1. They just respawned after being killed by a player: **off** for a few seconds, or until they attack someone.
2. They are in combat: **on**, wherever they go.
3. They are in a [safe zone](zones): **off**.
4. They are in one of the `safe-worlds`, and not in a PvP zone: **off**.
5. An admin called a [truce](commands#events-and-truces): **off**.
6. They are in a [PvP zone](zones) or one of the `pvp-worlds`: **on**.
7. An admin started a [PvP event](commands#events-and-truces): **on**.
8. They have [playtime debt](playtime-system): **on**.
9. Otherwise it is their own choice with `/pvp on` and `/pvp off`.

`/pvp status` tells a player which one it is.

## Start here

- [Installation](installation), including upgrading from PolarPvP-Manager
- [Commands and permissions](commands)
- [Zones](zones)
- [Playtime debt](playtime-system)
- [Configuration](configuration)
- [Placeholders and permissions plugins](integrations)
- [Troubleshooting](troubleshooting)
- [FAQ](faq)
