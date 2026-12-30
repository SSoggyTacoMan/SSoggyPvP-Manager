---
layout: default
title: Placeholders and permissions plugins
description: Use SSoggyPvP-Manager with PlaceholderAPI and LuckPerms
---

## PlaceholderAPI

On Paper, Purpur and Spigot, install [PlaceholderAPI](https://modrinth.com/plugin/placeholderapi) and these work in tab lists, chat formats, holograms and scoreboards. No expansion download is needed.

| Placeholder | Example |
| ----------- | ------- |
| `%ssoggypvp_pvp%` | `on` or `off`, colored as in `status.on` and `status.off` |
| `%ssoggypvp_forced%` | `true` when something other than the player's toggle decides, else `false` |
| `%ssoggypvp_reason%` | `a PvP zone`, or nothing when it is their own toggle |
| `%ssoggypvp_zone%` | `arena`, or nothing outside zones |
| `%ssoggypvp_debt%` | Playtime debt left |
| `%ssoggypvp_next_forced%` | Playtime until the next forced PvP, or empty when none applies |
| `%ssoggypvp_combat%` | Time left in combat |
| `%ssoggypvp_kills%`, `%ssoggypvp_deaths%` | `12` |
| `%ssoggypvp_streak%`, `%ssoggypvp_best_streak%` | `3` |
| `%ssoggypvp_playtime%` | Total playtime |

## Permissions

The [permissions](commands#permissions) work with any permissions plugin. The mod asks NeoForge's and Forge's own permission system, and on Fabric and Quilt the Fabric Permissions API that LuckPerms brings along. Without a permissions mod, `/pvp` is for everyone and the rest is for operators.
