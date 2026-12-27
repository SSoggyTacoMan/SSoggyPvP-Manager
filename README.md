![SSoggyPvP](assets/banner.png)

# SSoggyPvP-Manager

[![CI Tests](https://github.com/SSoggyTacoMan/SSoggyPvP-Manager/actions/workflows/ci.yml/badge.svg)](https://github.com/SSoggyTacoMan/SSoggyPvP-Manager/actions/workflows/ci.yml)

A Minecraft server plugin and mod that lets every player decide whether they take part in PvP, and lets you decide where and when they don't get a choice.

- **PvP toggle.** `/pvp on` and `/pvp off`. A hit only counts when both players have PvP on. That includes arrows, pets, TNT, end crystals, and splash and lingering potions.
- **PvP zones and safe zones.** Mark two corners with a wand. PvP is always on in one kind and always off in the other. Whole worlds work too.
- **Playtime debt.** Optional: every hour played (or whatever you set) adds some time during which PvP stays on.
- **PvP events and truces.** Turn PvP on or off for everyone, for as long as you like.
- **Fair fights.** A combat tag stops players from switching PvP off, or slipping into a safe zone, in the middle of a fight. You can also block commands and punish logging out. After a respawn, players are protected for a few seconds.
- **Stats.** Kills, deaths, streaks, a kill feed and `/pvp top`.
- **In-game status.** A clickable menu, a sidebar, boss bars and titles. Each one can be turned off, and player messages can be edited.

[Documentation](https://ssoggytacoman.github.io/SSoggyPvP-Manager/) · [Changelog](CHANGELOG.md) · [Report a bug](https://github.com/SSoggyTacoMan/SSoggyPvP-Manager/issues)

## Supported servers

| Server software | Minecraft | Java | Which jar |
|-----------------|-----------|------|-----------|
| Paper, Purpur, Spigot | 1.20.1 - 1.20.4 | 17 or newer | `SSoggyPvP-Manager-Paper` |
| Paper, Purpur, Spigot | 1.20.5 - 1.21.11 | 21 or newer | `SSoggyPvP-Manager-Paper` |
| Paper, Purpur, Spigot | 26.1 - 26.4.1 | 25 or newer | `SSoggyPvP-Manager-Paper` |
| Fabric, Quilt, NeoForge, Forge | 26.1 - 26.4.1 | 25 or newer | `SSoggyPvP-Manager-Mod` |

Players install nothing. The Java version is what the Minecraft server itself needs.

The mod does the same as the plugin, except for PlaceholderAPI, which only exists for plugins. It needs no other mods, not even Fabric API. There is no mod for Minecraft 1.21.11 and older, and Folia is not supported.

## Install

1. Download the right jar from the [latest release](https://github.com/SSoggyTacoMan/SSoggyPvP-Manager/releases/latest).
2. Put it in `plugins/` (Paper, Purpur, Spigot) or `mods/` (Fabric, Quilt, NeoForge, Forge).
3. Restart the server.
4. Edit `config.yml` if you like, then run `/pvpadmin reload`. It is in `plugins/SSoggyPvP-Manager/` or `config/ssoggypvp/`.

**Playtime debt is on by default**: 20 minutes of forced PvP per hour played. Set `playtime.enabled: false` if you don't want it.

**Upgrading from PolarPvP-Manager (2.2.x and older)?** Delete the old jar. On its first start the plugin copies your config, zones and player data from `plugins/PolarPvP-Manager`.

## Commands

| Command | What it does |
|---------|--------------|
| `/pvp on`, `off`, `toggle` | Change your PvP |
| `/pvp status` | Your PvP, why it is forced, and what is left |
| `/pvp menu` | Open the menu |
| `/pvp board` | Show or hide the sidebar |
| `/pvp stats [player]`, `/pvp top` | Kills, deaths and streaks |
| `/pvp list` | Who has PvP on right now |
| `/pvpadmin wand` | Get the zone selection wand |
| `/pvpadmin zone create <name> [pvp\|safe] [full-height]` | Create a zone |
| `/pvpadmin zone delete`, `type`, `info`, `list` | Manage zones |
| `/pvpadmin event <pvp\|truce> [duration]`, `event stop` | PvP on or off for everyone |
| `/pvpadmin player <name> info`, `reset`, `setdebt`, `setpvp` | Look at or change a player's data |
| `/pvpadmin log` | The latest changes made by admins |
| `/pvpadmin reload` | Reload `config.yml` and `zones.yml` |

| Permission | Default | Allows |
|------------|---------|--------|
| `pvptoggle.use` | everyone | `/pvp` |
| `pvptoggle.admin` | op | `/pvpadmin` and the wand |
| `pvptoggle.bypass` | op | Never forced by playtime debt. Zones still apply |

Every setting is explained in [config.yml](core/src/main/resources/ssoggypvp/config.yml) and in the [configuration docs](https://ssoggytacoman.github.io/SSoggyPvP-Manager/configuration).

## Network use

- On startup it asks GitHub for the latest version number. Turn that off with `check-for-updates: false`.
- Error reporting to Sentry is off unless you set the `SENTRY_DSN` environment variable to your own Sentry project. It then sends exceptions that involve this plugin, without your server's hostname.

## Build it yourself

You need Java 25.

```bash
./gradlew build
```

The jars are in `bukkit/build/libs/` and `mod/build/libs/`. Ignore the ones ending in `-slim`. To try one on a real server, run `.github/scripts/boot-test.sh paper 26.4.1 <jar>` (it needs `jq`).

- `core` has everything the plugin does, and the tests.
- `bukkit` connects it to Paper, Purpur and Spigot.
- `mod` connects it to Fabric, Quilt, NeoForge and Forge.

To release, set the version in `gradle.properties`, add a section for it to `CHANGELOG.md`, and push a matching tag such as `v2.3.0`. The release workflow runs the tests, creates the GitHub release and attaches both jars. The text for the Modrinth page is in [MODRINTH.md](MODRINTH.md), and the images are in [assets](assets).

## License

[GPL-3.0](LICENSE)

Note about usage of AI:
i used ai for stuff like fixing bugs, getting feedback, coding the bukkit api stuff etc etc, stuff like that
