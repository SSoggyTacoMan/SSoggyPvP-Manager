![SSoggyPvP](assets/banner.png)

# SSoggyPvP-Manager

[![CI Tests](https://github.com/SSoggyTacoMan/SSoggyPvP-Manager/actions/workflows/ci.yml/badge.svg)](https://github.com/SSoggyTacoMan/SSoggyPvP-Manager/actions/workflows/ci.yml)

A Minecraft server plugin that lets every player decide whether they take part in PvP, and lets you decide where and when they don't get a choice.

- **PvP toggle.** `/pvp on` and `/pvp off`. A hit only counts when both players have PvP on. That includes arrows, pets, TNT, end crystals, and splash and lingering potions.
- **Forced PvP zones.** Mark two corners with a wand and PvP is always on inside.
- **Playtime debt.** Optional: every hour played (or whatever you set) adds some time during which PvP stays on.
- **Combat tag.** No switching PvP off in the middle of a fight.
- **In-game status.** A clickable menu, a sidebar, boss bars and titles. Each one can be turned off, and player messages can be edited.

[Documentation](https://ssoggytacoman.github.io/SSoggyPvP-Manager/) · [Changelog](CHANGELOG.md) · [Report a bug](https://github.com/SSoggyTacoMan/SSoggyPvP-Manager/issues)

## Supported servers

| Minecraft | Java | Server software |
|-----------|------|-----------------|
| 1.20.1 - 1.20.4 | 17 or newer | Paper, Purpur, Spigot |
| 1.20.5 - 1.21.11 | 21 or newer | Paper, Purpur, Spigot |
| 26.1 - 26.4.1 | 25 or newer | Paper, Purpur, Spigot |

One jar covers all of them. The Java version is what the Minecraft server itself needs.

**Fabric, Forge and NeoForge are not supported.** This is a Bukkit plugin: its commands, events, menus and scoreboards all come from the Bukkit API, which those loaders don't have. Supporting them would mean writing and maintaining a separate mod. Hybrid servers such as Mohist or Arclight are untested. Folia is not supported either.

## Install

1. Put the jar from the [latest release](https://github.com/SSoggyTacoMan/SSoggyPvP-Manager/releases/latest) in `plugins/`.
2. Restart the server.
3. Edit `plugins/SSoggyPvP-Manager/config.yml` if you like, then run `/pvpadmin reload`.

**Playtime debt is on by default**: 20 minutes of forced PvP per hour played. Set `playtime.enabled: false` if you only want the toggle and zones.

**Upgrading from PolarPvP-Manager (2.2.x and older)?** Delete the old jar. On its first start the plugin copies your config, zones and player data from `plugins/PolarPvP-Manager`.

## Commands

| Command | What it does |
|---------|--------------|
| `/pvp on`, `off`, `toggle` | Change your PvP |
| `/pvp status` | Your PvP, why it is forced, and what is left |
| `/pvp menu` | Open the menu |
| `/pvp board` | Show or hide the sidebar |
| `/pvpadmin wand` | Get the zone selection wand |
| `/pvpadmin zone create`, `delete`, `info <name>` | Manage zones |
| `/pvpadmin zone list` | List zones |
| `/pvpadmin player <name> info`, `reset` | Look at or reset a player's data |
| `/pvpadmin player <name> setdebt <duration>` | Set forced PvP time, for example `300`, `20m` or `1h30m` |
| `/pvpadmin player <name> setpvp <on\|off>` | Set a player's toggle |
| `/pvpadmin reload` | Reload `config.yml` and `zones.yml` |

| Permission | Default | Allows |
|------------|---------|--------|
| `pvptoggle.use` | everyone | `/pvp` |
| `pvptoggle.admin` | op | `/pvpadmin` and the wand |
| `pvptoggle.bypass` | op | Never forced by playtime debt. Zones still apply |

Every setting is explained in [config.yml](src/main/resources/config.yml) and in the [configuration docs](https://ssoggytacoman.github.io/SSoggyPvP-Manager/configuration).

## Network use

- On startup the plugin asks GitHub for the latest version number. Turn it off with `check-for-updates: false`.
- Error reporting to Sentry is off unless you set the `SENTRY_DSN` environment variable to your own Sentry project. It then sends exceptions that involve this plugin, without your server's hostname.

## Build it yourself

You need Java 17 or newer and Maven.

```bash
mvn clean verify
```

The plugin is `target/SSoggyPvP-Manager-<version>.jar`. To try it on a real server, run `.github/scripts/boot-test.sh 1.21.11 target/SSoggyPvP-Manager-<version>.jar`.

To release, set the version in `pom.xml`, add a section for it to `CHANGELOG.md`, and push a matching tag such as `v2.3.0`. The release workflow runs the tests, creates the GitHub release and attaches the jar. The text for the Modrinth page is in [MODRINTH.md](MODRINTH.md), and the images are in [assets](assets).

## License

[GPL-3.0](LICENSE)

Note about usage of AI:
i used ai for stuff like fixing bugs, getting feedback, coding the bukkit api stuff etc etc, stuff like that
