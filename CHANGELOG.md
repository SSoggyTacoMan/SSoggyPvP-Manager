# Changelog

All notable changes to SSoggyPvP-Manager are documented here.
The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project follows [Semantic Versioning](https://semver.org/).

## [Unreleased hardening]

### Added
- `config-version: 2` with line-preserving migration, timestamped backups and `[ConfigMigration]` logs; historical config fixtures covered by tests
- Pure clock-injected `PlaytimeDebtEngine` plus JUnit/Mockito/MockBukkit tests for debt, zones, persistence, permissions, edge cases and config sanitization
- Edge-case matrix (`docs/edge-cases.md`), upgrade notes, known limitations, generated config reference (CI-checked)
- Java 17/21 CI matrix, reproducible build timestamp, release SHA-256 attachment and draft Modrinth/Hangar listings
- Disposable Paper manual test harness in `tools/test-server/`

### Fixed
- Forced-PvP death announcement now fires for environmental/no-killer deaths without touching drops/keepInventory
- Creative/spectator participants ignored by combat listener; negative/NaN playtime settings sanitized
- Explicit permission checks and permission-gated tab completion; player/world names sanitized against message formatting/placeholder injection
- Wand selections and per-player runtime state cleared on quit; update checker task canceled on disable
- `/pvpadmin reload` migrates/reads config and zones off the main thread and applies parsed values on the main thread (invalid YAML rejected safely; concurrent reload rejected)

## [2.3.0] - 2026-12-12

### Fixed
- Test suite no longer fails to compile (`MessageUtilTest` ambiguous overload), CI builds are green again
- TNT and lingering potions now respect the PvP toggle (previously bypassed it)
- Zone enter/exit detection now also triggers on world changes (teleports to identical block coordinates were missed)
- Zone names are validated (1-32 chars of letters/digits/`-`/`_`), preventing YAML path corruption in `zones.yml`
- Console no longer gets a double message when running `/pvp` from console
- Removed the invalid `api:` key from `plugin.yml`
- Update checker now sends a `User-Agent` header
- `/pvpadmin reload` now applies a changed `save-interval` immediately

### Added
- `/pvp toggle` subcommand
- Boss bar countdown while forced PvP debt is active (`playtime.bossbar.*`)
- Boss bar shown while inside a forced PvP zone (`zone-bossbar.*`)
- Live particle preview of the wand selection while holding the wand (`zone-preview.*`)
- `/pvpadmin player <name> setpvp <on|off>` to set a player's toggle directly
- New-player grace period (`playtime.new-player-grace-minutes`) — cycles during grace add no debt
- `check-for-updates` toggle for the GitHub update checker
- CI workflow (build + tests on every push/PR) with README badges; config.yml got a quick-setup header
- Kill feed (`kill-feed.enabled`, `messages.kill-feed`) broadcasting PvP kills with coordinates, and a
  distinct `messages.forced-death` announcement when a forced-PvP player dies
- Combat tag (`combat-tag.seconds`): any player-vs-player attack tags both players and blocks
  `/pvp off` for the configured time (`messages.in-combat` with %time%); shown in `/pvp status`
- New in-game UI: `/pvp menu` clickable GUI (live toggle button, status, zone indicator, refreshes
  while open), `/pvp board` persistent scoreboard sidebar, and screen titles on zone-enter and
  debt start/end (`gui.*`, `scoreboard.*`, `titles.*`)
- Zone creation reports the zone size; zone list shows the zone count
- Configurable sounds for toggles, zone enter/exit, and debt start/end (`sounds.*`)
- Playtime debt customization: `debt-ratio-seconds-per-minute`, `max-debt-seconds`, `announce-debt`, `actionbar-countdown`, `chat-reminder-interval`
- All player-facing messages are now config-driven with `%time%` / `%x%` / `%y%` / `%z%` placeholders
- `/pvp status` shows a countdown to the next forced PvP cycle
- `setdebt` accepts durations like `300`, `20m`, `1h30m`
- Zone list shows the zone count, zone info shows the zone size, tab completion suggests debt durations
- Configurable wand display name (`zone-wand-name`)
- Issue templates and Dependabot config

### Removed
- Temporary `/pvpadmin simtime` test command (issue #17)
- Leftover `pr_description.md` / `PR_DESCRIPTION.md` duplicates from the repo root

### Changed
- Wand selection is cleared after a successful zone creation
- Docs (README, MODRINTH.md, docs site) updated and polished

## [2.2.0] - previous release

See the GitHub releases page for earlier history.
