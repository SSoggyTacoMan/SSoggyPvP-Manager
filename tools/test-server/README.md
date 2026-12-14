# Manual test harness (Paper 1.20.4 via itzg/minecraft-server)

This harness uses only disposable test data. It mounts the built plugin JAR plus a
short-cycle test config into a fresh Paper server. No production server files or
player data are used.

## Prerequisites

- Docker Desktop (or another Docker Compose v2 runtime)
- Java 17+ and Maven (build the JAR locally)
- A Minecraft 1.20.x client (offline mode is enabled, so use any username)

## Start

```bash
# from the repository root
mvn -B verify
docker compose -f tools/test-server/docker-compose.yml up -d
docker compose -f tools/test-server/docker-compose.yml logs -f minecraft
```

Wait for `Done (...)! For help, type "help"` and `SSoggyPvP-Manager v2.3.0 enabled!`.
Connect to `localhost:25565`.

Useful admin/RCON helpers:

```bash
# run a console command
docker compose -f tools/test-server/docker-compose.yml exec -T minecraft rcon-cli "pvpadmin reload"

# stop and wipe the disposable world/data completely
docker compose -f tools/test-server/docker-compose.yml down
rm -rf tools/test-server/data
```

The test config uses `minutes-per-cycle: 1`, `forced-seconds: 20`,
`solo-accumulate: true`, `solo-forced: false`, `save-interval: 1`, and disables
update checks. Grant yourself op or use `pvpadmin` (the first player in offline mode
may need `op <name>` from the console/RCON).

## Rows from `docs/edge-cases.md` that need a real server

Run these with one or two game clients. Record pass/fail and any screenshots/notes.

### Row 6 — Zone delete/edit while someone is inside (visual boss bar)

1. As admin: `/pvpadmin wand`, select two corners around the test player's position, `/pvpadmin zone create arena`.
2. Confirm the player inside sees the zone boss bar, action bar and chat message.
3. As admin while the player stands still: `/pvpadmin zone delete arena`.
4. Expected: zone protection is gone immediately in commands/logic; the stale zone boss bar clears on the player's next block move (the plugin only evaluates enter/exit on movement/world change). Record whether that visual delay is acceptable and note if a future tick-based sweep is desired.
5. Recreate `arena` with a smaller radius and verify the player is no longer in the zone after moving.

### Row 7 — Death during forced PvP (respawn and keepInventory)

1. Give the player debt: `/pvpadmin player <name> setdebt 2m`; verify `/pvp status` shows forced PvP.
2. Set `/gamerule keepInventory true`, give the player a named item, then kill them with a fall/lava (`/kill` or environmental damage) with no killer.
3. Expected: the `forced-death` broadcast appears (reason `playtime debt` or `zone`), the kill feed does not invent a killer, and `keepInventory` keeps the item after respawn.
4. Repeat with `keepInventory false` and confirm normal drops/XP still apply (the plugin listener never mutates drops/keepInventory).
5. Repeat with a real player-vs-player kill while both PvP-enabled: kill feed appears, plus forced-death if victim was forced.

### Row 9 — Restart mid-debt

1. Give `<name>` debt (`setdebt 5m`), note remaining time in `/pvp status`.
2. Stop the server (`docker compose ... stop` or `down` without removing `data/`), start it again.
3. Rejoin as `<name>`; expected debt is preserved (no reset/decay offline) and the join reminder shows the remaining time. Also verify `plugins/SSoggyPvP-Manager/playerdata.yml` contains `pvp-debt-seconds`.

### Row 15 — Lava and fire behavior

1. Two players: A PvP off, B PvP on. Have A hit B with melee (cancelled), a trident/arrow (cancelled), TNT (cancelled) — plugin PvP toggle enforced.
2. Have A lure B into lava or light B with flint-and-steel/fire tick. Expected: pure environmental lava/fire ticks have no player damager and are left to vanilla, so the plugin's PvP toggle does not block them. If your server uses a plugin that attributes fire/lava to a player via `EntityDamageByEntityEvent`, verify that attacker is handled; record behavior.
3. Confirm `/pvp status` does not show a combat tag when damage had no player attacker.

### Row 18 — Sleep time-skip

1. Set night (`/time set midnight`), two players sleep or one sleeps in a bed, skip night.
2. Expected: total playtime in `/pvp status` advances only by elapsed real seconds, not by the skipped night; active debt does not jump/drain unexpectedly. Note the before/after `/pvp status` playtime and debt values.

## Quick regression script (automated console smoke)

Run `bash tools/test-server/smoke.sh <playername>` after the server is up; it uses RCON
to reload the config, apply debt, inspect status, and print the log lines to check.
Player-driven actions above still require a game client.
