# Changelog

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project follows [Semantic Versioning](https://semver.org/).

## [2.3.0] - 2026-12-27

The plugin is now called SSoggyPvP-Manager (it was PolarPvP-Manager). Delete the old jar when you
upgrade. Your config, zones and player data are copied from `plugins/PolarPvP-Manager` on the first start.

### Added
- Works on Minecraft 1.20.1 up to 26.4.1 with one jar
- `/pvp toggle`, `/pvp menu` (clickable menu) and `/pvp board` (sidebar)
- Combat tag: after a hit between players, neither can use `/pvp off` for `combat-tag.seconds`. Logging out does not clear it
- Kill feed, and an announcement when someone dies while PvP is forced on them (`kill-feed`)
- Boss bars for zones and playtime debt, screen titles, sounds, and an outline of the wand selection
- Playtime debt options (#9): turn it off, disabled worlds, debt per minute played, maximum debt, grace
  period for new players, how many players count as "alone", solo rules, AFK pause, no progress while in debt,
  and less debt for kills and deaths
- `/pvpadmin player <name> setpvp <on|off>`, and durations such as `20m` or `1h30m` for `setdebt`
- `/pvp status` shows when the next forced PvP starts
- Messages to players, except command usage, are in `config.yml`. Set one to `""` to turn it off
- Optional error reporting to your own Sentry project (`SENTRY_DSN`), off by default

### Fixed
- TNT, end crystals, lingering clouds, poison and other harmful potions, and burning arrows got around the PvP toggle
- Entering or leaving a zone went unnoticed after a teleport, respawn or login, and when a zone was created, deleted or
  reloaded around a player
- Changing the cycle length gave players debt for all their past playtime at once, or stopped forced PvP for a long time
- An unreadable `playerdata.yml` or `zones.yml` was overwritten with empty data. A copy is now kept
- A crash or a slow automatic save could leave a damaged or outdated file
- Automatic saves overwrote changes made to `zones.yml` by hand
- A zone with missing coordinates in `zones.yml` was placed at 0, 0, 0. It is now skipped with a warning
- `save-interval: 0` saved every tick
- `/pvpadmin reload` did not pick up a new `save-interval`
- Zone names could break `zones.yml`. They are now limited to 32 letters, digits, `-` and `_`
- `messages.no-permission` was never shown
- The update check did not understand tags such as `v.2.2.0`
- Wand selections stayed in memory after a player left

### Changed
- The wand is recognised by a hidden tag instead of its name. Get a new one with `/pvpadmin wand`
- `minutes-per-cycle` and `forced-seconds` replace `hours-per-cycle` and `forced-minutes`. The old settings still work
- A blocked attacker is told why at most once per second

### Removed
- The `/pvpadmin simtime` test command (#17)

## [2.2.0] - 2026-03-13

- Releases are built automatically and include the plugin jar

Older versions are on the [releases page](https://github.com/SSoggyTacoMan/SSoggyPvP-Manager/releases).
