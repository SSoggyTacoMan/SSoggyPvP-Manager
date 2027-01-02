![SSoggyPvP](assets/banner.png)

# SSoggyPvP-Manager

[![CI Tests](https://github.com/SSoggyTacoMan/SSoggyPvP-Manager/actions/workflows/ci.yml/badge.svg)](https://github.com/SSoggyTacoMan/SSoggyPvP-Manager/actions/workflows/ci.yml)

A Minecraft server plugin and mod that gives every player their own PvP toggle. Admins can set up PvP zones and safe zones, and make players spend some of their playtime with PvP on.

- `/pvp on` and `/pvp off`. You can only hurt someone if you both have PvP on. Arrows, pets, TNT, end crystals and harmful potions count too.
- PvP zones and safe zones, marked with a wand. Whole worlds also work.
- Playtime debt: for every hour played, PvP is forced on for 20 minutes. You can change the numbers or turn it off.
- Events that turn PvP on for everyone, and truces that turn it off.
- A combat tag, so nobody can switch PvP off or hide in a safe zone during a fight.
- Kills, deaths, streaks and a leaderboard.
- A menu, sidebar, boss bars and titles. You can turn each one off and edit the messages.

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

Players use `/pvp on`, `/pvp off` and `/pvp status`. Admins make zones with `/pvpadmin wand` and `/pvpadmin zone create <name>`. The rest, and the permissions, are in the [command list](https://ssoggytacoman.github.io/SSoggyPvP-Manager/commands).

Every setting is explained in [config.yml](core/src/main/resources/ssoggypvp/config.yml).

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
