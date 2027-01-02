![SSoggyPvP](https://raw.githubusercontent.com/SSoggyTacoMan/SSoggyPvP-Manager/main/assets/banner.png)

Gives every player their own PvP toggle. You can also set up PvP zones and safe zones, and make players spend some of their playtime with PvP on.

## PvP toggle

`/pvp on` and `/pvp off`. You can only hurt someone if you both have PvP on. Arrows, pets, TNT, end crystals, and harmful splash and lingering potions count too.

## Zones

Click two corners with a wand and give the zone a name. PvP is always on in a PvP zone and always off in a safe zone. You can also do this for whole worlds, such as the End.

## Playtime debt

Every hour played adds 20 minutes during which PvP stays on. You can change the numbers, set a maximum, skip new players or some worlds, pause it for AFK players, or let players work it off by fighting. To turn it off, set `playtime.enabled: false`.

## Combat

After a hit, PvP stays on for both players for 10 seconds, even in a safe zone. You can block commands like `/spawn` during combat and kill players who log out. Respawn protection lasts up to 5 seconds by default after a player kill, and attacking someone ends it early.

## Everything else

- `/pvpadmin event pvp 30m` turns PvP on for everyone, `/pvpadmin event truce` turns it off
- `/pvp stats` and `/pvp top` for kills, deaths and streaks
- A menu, sidebar, boss bars, titles, sounds and kill messages. You can turn each one off and edit the messages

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
