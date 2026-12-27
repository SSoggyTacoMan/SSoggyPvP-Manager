![SSoggyPvP](https://raw.githubusercontent.com/SSoggyTacoMan/SSoggyPvP-Manager/main/assets/banner.png)

Players choose whether they take part in PvP. You choose where and when they don't get a choice.

## What it does

**PvP toggle.** `/pvp on` and `/pvp off`. A hit only counts when both players have PvP on, and that includes arrows, pets, TNT, end crystals, and splash and lingering potions. After a hit, neither player can switch PvP off for 10 seconds.

**Forced PvP zones.** Click two corners with a wand, name the zone, done. PvP is always on inside. Good for arenas, warzones and the End.

**Playtime debt.** Every hour played adds 20 minutes during which PvP stays on, so nobody can sit out forever. You can change the numbers, cap the debt, protect new players, skip worlds, pause it for AFK players, or let players work it off by fighting. Don't want it? Set `playtime.enabled: false`.

**In-game status.** `/pvp menu` opens a clickable menu and `/pvp board` shows a sidebar. Boss bars, titles, sounds and a kill feed keep players informed. You can turn each one off and edit the player messages.

## Getting started

1. Put the jar in `plugins/` and restart.
2. Run `/pvpadmin wand`, left click one corner and right click the opposite one.
3. Run `/pvpadmin zone create arena`.

Settings are in `plugins/SSoggyPvP-Manager/config.yml`. Apply changes with `/pvpadmin reload`.

**Upgrading from PolarPvP-Manager?** Delete the old jar. Your config, zones and player data are copied over on the first start.

## Compatibility

| Minecraft | Java |
|-----------|------|
| 1.20.1 - 1.20.4 | 17+ |
| 1.20.5 - 1.21.11 | 21+ |
| 26.1 - 26.4.1 | 25+ |

Works on Paper, Purpur and Spigot. It is a server plugin, so players install nothing.

It does **not** run on Fabric, Forge, NeoForge or Folia, and there is no port planned.

## Permissions

| Permission | Default | Allows |
|------------|---------|--------|
| `pvptoggle.use` | everyone | `/pvp` |
| `pvptoggle.admin` | op | `/pvpadmin` and the wand |
| `pvptoggle.bypass` | op | Never forced by playtime debt. Zones still apply |

## Good to know

- Operators have `pvptoggle.bypass`, so test playtime debt with a normal account.
- Bed and respawn anchor explosions are not blocked, because the server doesn't say who caused them.
- The plugin asks GitHub for the latest version on startup (`check-for-updates: false` turns that off). It sends nothing else unless you set up your own Sentry project.

[Documentation](https://ssoggytacoman.github.io/SSoggyPvP-Manager/) · [Source](https://github.com/SSoggyTacoMan/SSoggyPvP-Manager) · [Issues](https://github.com/SSoggyTacoMan/SSoggyPvP-Manager/issues)
