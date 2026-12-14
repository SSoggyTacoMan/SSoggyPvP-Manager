# DRAFT — DO NOT PUBLISH — Modrinth listing

- **Project name:** SSoggyPvP-Manager
- **Version to publish:** 2.3.0 (edit if needed)
- **License:** GPL-3.0
- **Supported Minecraft versions:** 1.20+ (tested target API 1.20.4)
- **Loaders/platforms:** Paper, Spigot, Purpur, Bukkit-compatible
- **Required Java:** Java 17+
- **Repository:** https://github.com/SSoggyTacoMan/SSoggyPvP-Manager
- **Docs:** https://SSoggyTacoMan.github.io/SSoggyPvP-Manager/

## Summary

Player-controlled PvP toggling with forced-PvP zones and playtime-based forced PvP.

## Description (draft)

SSoggyPvP-Manager gives players control over their PvP state while letting server
owners enforce PvP in defined zones and through a configurable playtime debt system.

Features include:

- `/pvp on|off|toggle|status|menu|board`
- Forced-PvP zones created with a wand, particle preview and optional zone boss bar
- Playtime debt with solo-accumulate/solo-forced options, grace period, debt ratio,
  max debt cap, boss bar/action bar countdown, chat reminders and configurable sounds
- Kill feed for real PvP kills and distinct forced-PvP death announcements
- Combat tag that blocks `/pvp off` briefly after being hit by another player
- Configurable messages, titles, GUI menu, scoreboard sidebar and permissions
- Versioned `config.yml` with automatic timestamped backups and migration logging

[SCREENSHOT PLACEHOLDER: `/pvp menu` GUI with live PvP toggle and status — add before publishing]
[SCREENSHOT PLACEHOLDER: forced-PvP zone boss bar and particle wand outline — add before publishing]
[SCREENSHOT PLACEHOLDER: scoreboard sidebar and action-bar debt countdown — add before publishing]

## Requirements

- Minecraft 1.20+
- Java 17+
- Paper, Spigot, Purpur or another Bukkit-compatible server

## AI-use disclosure

Parts of this project were built, tested and documented with the help of AI coding
tools and AI-assisted code review. Earlier 2.3.0 feature stacks were generated with
Mistral Vibe; later hardening, config migration, tests and documentation were added
with AI coding-agent assistance. All changes are reviewed and verified by the
maintainer, and automated tests run in CI; see the repository history for details.

## Known limitations

See `docs/known-limitations.md` in the repository. In brief: environmental damage
without a player damager (lava/fire ticks, falls) is not attributed to a player;
creative and spectator players are ignored by PvP-toggle combat handling; startup,
reload and shutdown perform synchronous YAML I/O (runtime saves are asynchronous).

## Links

- Source and issue tracker: https://github.com/SSoggyTacoMan/SSoggyPvP-Manager
- Documentation: https://SSoggyTacoMan.github.io/SSoggyPvP-Manager/
