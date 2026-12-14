---
layout: default
title: Upgrade Notes
description: Config migration, backups and upgrading from older SSoggyPvP-Manager versions
---

## Upgrading to config-version 2 (2.3.0+)

When the plugin starts (or `/pvpadmin reload` runs) with a `config.yml` that has no
`config-version` or an older value:

1. A byte-identical timestamped backup is written to
   `plugins/SSoggyPvP-Manager/backups/config.yml.<yyyyMMdd-HHmmss>.bak`.
2. The config is edited line-by-line so comments, blank lines and unknown custom keys
   are preserved.
3. `config-version: 2` is added and migration messages are logged with the
   `[ConfigMigration]` prefix (moved keys at INFO, unsupported modes at WARNING).
4. Later startups/reloads see `config-version: 2` and do nothing (idempotent).

### Legacy key mapping

| Legacy key/shape | Migrated to | Notes |
| ---------------- | ----------- | ----- |
| `playtime.hours-per-cycle` | `playtime.minutes-per-cycle = hours × 60` | Only when `minutes-per-cycle` is absent. If both exist, the new key/custom value wins and the legacy line is retired as a comment. |
| `playtime.forced-minutes` | `playtime.forced-seconds = minutes × 60` | Same precedence rule as above. |
| `pvp-force-timer` with `ratio-mode: hourly` | `playtime.debt-ratio-seconds-per-minute = hourly-forced-minutes` | X minutes forced per 60 minutes of playtime equals X seconds of debt per minute played. |
| `pvp-force-timer.max-debt` | `playtime.max-debt-seconds = max-debt × 60` | Existing new key is never overwritten. |
| `pvp-force-timer.exemptions.solo-server: true` | `playtime.solo-accumulate: false`, `playtime.solo-forced: false` | Matches old "no accumulation or countdown while solo" behavior when new keys are absent. |
| `pvp-force-timer.exemptions.solo-server: false` | `playtime.solo-accumulate: true`, `playtime.solo-forced: true` | When new keys are absent. |
| `pvp-force-timer` with `ratio-mode: debt` | **Not auto-converted** | It tracked PvP-off time, while the current system tracks total playtime. A WARNING is logged and the legacy section is preserved for manual tuning. |
| `pvp-force-timer` `minimum-forced-duration`, `exemptions.manual-pvp`, `exemptions.forced-zones` | **Not converted** | No exact equivalent in the playtime-cycle design; preserved and logged as warnings. |

### If migration cannot run

If the YAML is invalid, the plugin logs a warning and leaves the file untouched (no
backup or partial rewrite). Fix the YAML syntax and restart/reload.

### Rolling back

Stop the server, replace `plugins/SSoggyPvP-Manager/config.yml` with the backup from
`plugins/SSoggyPvP-Manager/backups/`, and install the older JAR. `playerdata.yml` and
`zones.yml` formats were not changed in 2.3.0.

## Upgrading from 2.2.x / earlier

- Review `/pvpadmin` commands and permissions (`pvptoggle.use`, `pvptoggle.admin`, `pvptoggle.bypass`).
- `/pvpadmin simtime` was removed; use `/pvpadmin player <name> setdebt <duration>` for testing.
- New 2.3.0 keys (`combat-tag`, `kill-feed`, `gui`, `titles`, `scoreboard`, `playtime.bossbar`) are filled in from the shipped default config; existing custom messages/values are kept.
