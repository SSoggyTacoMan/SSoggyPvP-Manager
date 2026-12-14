---
layout: default
title: Known Limitations
description: Documented limitations and deliberate behavior of SSoggyPvP-Manager
---

These limitations are deliberate or known constraints in 2.3.0. Rows that need live
verification are listed in the manual harness (`tools/test-server/README.md`).

## Combat attribution

- **Environmental damage is not attributed to a player.** Lava, fire ticks, drowning,
  falls and similar damage have no player damager in `EntityDamageByEntityEvent`, so the
  PvP toggle does not block them; vanilla handles them. If another plugin attributes
  fire/lava/TNT to a player through `EntityDamageByEntityEvent`, that attacker resolves
  through the normal toggle rules.
- **Creative and spectator are exempt.** Creative/spectator attackers or victims are
  ignored by `CombatListener`: no event cancellation, messages or combat tag. Vanilla
  protections (creative immunity, spectator non-interaction) still apply.
- **Non-player attackers** (mobs without a player owner, environmental sources) are
  ignored by the PvP toggle.
- **Pet attribution** requires a tamed `Tameable` whose owner is a player. Projectile
  attribution covers any `Projectile` with a player shooter, including arrows, tridents
  and fishing hooks.

## Zones

- Detect, entry and exit notifications are evaluated on block-boundary movement or a
  world change. If an admin deletes/recreates a zone while a player stands still
  inside it, protection changes immediately for commands/logic, but the zone boss bar
  and exit message clear on that player's next block move. Manual row 6 covers this.
- Zones are axis-aligned rectangular cuboids; there is no polygon or cylindrical zone.
- Zone names are limited to 1-32 characters of letters, digits, `-` and `_`.

## Persistence and performance

- **Startup and shutdown perform synchronous YAML I/O.** Startup must load config/data
  before enabling; shutdown must flush data before the server stops. `/pvpadmin reload`
  performs its file reading/migration (`config.yml` backup + parse, `zones.yml` read)
  and backup writes asynchronously off the main thread, then swaps the parsed config
  and refreshes managers/listeners on the main thread. A second reload request while one
  is in flight is rejected with a busy message. Routine runtime saves (auto-save,
  deferred quit save, zone create/delete) also run asynchronously off the main thread.
- `playerdata.yml` with corrupt YAML is logged and left untouched (no crash, no
  overwrite); the plugin starts with no loaded player data until the file is fixed.
- A quit save is batched/deferred by 3 seconds; a hard server crash inside that window
  can lose the last quit's save (normal shutdown saves synchronously in `onDisable`).
- Offline time never adds playtime or drains debt; debt resumes on rejoin.
- Sleep/time skips do not grant extra playtime or drain debt because debt logic advances
  only on the plugin's one-second scheduler ticks.

## Config migration

- `pvp-force-timer` `ratio-mode: debt` (old PvP-off-time tracking) is preserved but not
  auto-converted; see [Upgrade Notes](upgrade).
- Unsupported legacy exemptions (`manual-pvp`, `forced-zones`) and
  `minimum-forced-duration` are logged and left in the file.
- Invalid/negative/NaN config numbers fall back to safe defaults or are clamped; check
  the server log for warnings after editing config.

## Platform and build

- Targets the 1.20.4 API (Minecraft 1.20+); there is no Fabric/Forge build.
- The build compiles against Paper API 1.20.4 (a superset of Bukkit/Spigot API) because
  MockBukkit 3.80.0 requires it; plugin code uses only Bukkit/Spigot APIs. Spigot/Purpur
  runtime behavior should be rechecked on a real server via the manual harness.
- No Folia/region-threaded scheduler support is implemented; tasks use the Bukkit scheduler.
- No in-game zone editing command exists; zones are created/deleted/recreated with the wand.
- `/pvpadmin reload` reloads config and zones; player data stays in memory and is not
  cleared by reload.
