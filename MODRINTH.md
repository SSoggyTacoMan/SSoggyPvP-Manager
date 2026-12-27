![SSoggyPvP](https://raw.githubusercontent.com/SSoggyTacoMan/SSoggyPvP-Manager/main/assets/banner.png)

Players choose whether they take part in PvP. You choose where and when they don't get a choice.

## What it does

**PvP toggle.** `/pvp on` and `/pvp off`. A hit only counts when both players have PvP on, and that includes arrows, pets, TNT, end crystals, and splash and lingering potions.

**PvP zones and safe zones.** Click two corners with a wand, name the zone, done. PvP is always on in a PvP zone and always off in a safe zone. You can also set whole worlds, such as the End.

**Playtime debt.** Every hour played adds 20 minutes during which PvP stays on, so nobody can sit out forever. You can change the numbers, cap the debt, protect new players, skip worlds, pause it for AFK players, or let players work it off by fighting. Don't want it? Set `playtime.enabled: false`.

**PvP events and truces.** `/pvpadmin event pvp 30m` turns PvP on for everyone, `/pvpadmin event truce` turns it off.

**Fair fights.** After a hit, PvP stays on for both players for 10 seconds, even in a safe zone. If you want, commands like `/spawn` are blocked in combat and players who log out die. After being killed by a player, you are protected for a few seconds.

**Stats and status.** Kills, deaths and streaks with `/pvp stats` and `/pvp top`, a clickable menu, a sidebar, boss bars, titles, sounds and a kill feed. You can turn each display off and edit the player messages.

## Getting started

1. Put the jar in `plugins/` or `mods/` and restart.
2. Run `/pvpadmin wand`, left click one corner and right click the opposite one.
3. Run `/pvpadmin zone create arena`, or `/pvpadmin zone create spawn safe`.

Settings are in `plugins/SSoggyPvP-Manager/config.yml`, or `config/ssoggypvp/config.yml` for the mod. Apply changes with `/pvpadmin reload`.

**Upgrading from PolarPvP-Manager?** Delete the old jar. Your config, zones and player data are copied over on the first start.

## Compatibility

| Server software | Minecraft | Java | Which jar |
|-----------------|-----------|------|-----------|
| Paper, Purpur, Spigot | 1.20.1 - 1.20.4 | 17 or newer | `SSoggyPvP-Manager-Paper` |
| Paper, Purpur, Spigot | 1.20.5 - 1.21.11 | 21 or newer | `SSoggyPvP-Manager-Paper` |
| Paper, Purpur, Spigot | 26.1 - 26.4.1 | 25 or newer | `SSoggyPvP-Manager-Paper` |
| Fabric, Quilt, NeoForge, Forge | 26.1 - 26.4.1 | 25 or newer | `SSoggyPvP-Manager-Mod` |

Players install nothing. The mod needs no other mods. There is no mod for Minecraft 1.21.11 and older, and Folia is not supported.

Works with LuckPerms and, on Paper, Purpur and Spigot, with PlaceholderAPI.

## Permissions

| Permission | Default | Allows |
|------------|---------|--------|
| `pvptoggle.use` | everyone | `/pvp` |
| `pvptoggle.admin` | op | `/pvpadmin` and the wand |
| `pvptoggle.bypass` | op | Never forced by playtime debt. Zones still apply |

## Good to know

- Operators have `pvptoggle.bypass`, so test playtime debt with a normal account.
- Bed and respawn anchor explosions are not blocked, because the server doesn't say who caused them.
- It asks GitHub for the latest version on startup (`check-for-updates: false` turns that off). It sends nothing else unless you set up your own Sentry project.

[Documentation](https://ssoggytacoman.github.io/SSoggyPvP-Manager/) · [Source](https://github.com/SSoggyTacoMan/SSoggyPvP-Manager) · [Issues](https://github.com/SSoggyTacoMan/SSoggyPvP-Manager/issues)
