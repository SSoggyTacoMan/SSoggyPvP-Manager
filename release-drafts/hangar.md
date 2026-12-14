# DRAFT — DO NOT PUBLISH — Hangar listing

- **Project name:** SSoggyPvP-Manager
- **Version to publish:** 2.3.0 (edit if needed)
- **License:** GPL-3.0
- **Platform:** Paper (also works on Spigot/Purpur/Bukkit-compatible servers)
- **Minecraft versions:** 1.20+
- **Java:** 17+
- **Repository:** https://github.com/SSoggyTacoMan/SSoggyPvP-Manager

## Short description

PvP toggle with forced zones, playtime debt, kill feed, combat tag and in-game UI.

## Long description (draft)

SSoggyPvP-Manager lets players opt in or out of PvP while giving admins tools to
enforce PvP in arenas and through playtime-based debt.

- Player commands: `/pvp on`, `/pvp off`, `/pvp toggle`, `/pvp status`,
  `/pvp menu`, `/pvp board`
- Admin commands: `/pvpadmin wand`, `/pvpadmin zone create|delete|list|info`,
  `/pvpadmin player <name> info|reset|setdebt|setpvp`, `/pvpadmin reload`
- Permissions: `pvptoggle.use` (default true), `pvptoggle.admin` (default op),
  `pvptoggle.bypass` (default op)
- Fully configurable `config.yml` with `config-version: 2`; old configs are backed up
  to `plugins/SSoggyPvP-Manager/backups/` and migrated with log output

[SCREENSHOT PLACEHOLDER: PvP menu GUI — add before publishing]
[SCREENSHOT PLACEHOLDER: forced zone selection preview — add before publishing]
[SCREENSHOT PLACEHOLDER: scoreboard/action bar forced-PvP countdown — add before publishing]

## AI-use disclosure

This plugin was developed with AI coding tools and AI-assisted review (earlier
feature stacks used Mistral Vibe; later testing, migration and documentation changes
used an AI coding agent). The maintainer reviews changes and CI runs the test suite;
be aware of this when evaluating or maintaining the project.

## Links

- Source: https://github.com/SSoggyTacoMan/SSoggyPvP-Manager
- Docs: https://SSoggyTacoMan.github.io/SSoggyPvP-Manager/
