---
layout: default
title: Playtime System
description: Understand how playtime debt forces PvP after configured playtime cycles
---

SSoggyPvP-Manager can force players into PvP after they accumulate a configured amount of playtime.

## Configuration

Current schema keys (see [Configuration](configuration) for the generated full reference):

```yaml
config-version: 2
playtime:
  minutes-per-cycle: 60
  forced-seconds: 1200
  debt-ratio-seconds-per-minute: -1   # -1 = off; otherwise debt per cycle = minutes-per-cycle * ratio
  max-debt-seconds: 0                 # cap on accumulated debt (0 = unlimited)
  new-player-grace-minutes: 0         # playtime grace period before debt can start (0 = off)
  solo-accumulate: true
  solo-forced: false
  announce-debt: true                 # chat message when debt starts/extends
  actionbar-countdown: true           # per-second action bar countdown
  chat-reminder-interval: 0           # chat reminder every X seconds while in debt (0 = off)
  bossbar:
    enabled: true
    color: RED
    style: SOLID
    title: "&c&l⚔ Forced PvP &7— &f%time% &7remaining"
```

Legacy keys (`hours-per-cycle`, `forced-minutes`) are migrated automatically to
`config-version: 2`; see [Upgrade Notes](upgrade). With defaults, each 60 minutes of
playtime adds 1200 seconds (20 minutes) of forced PvP debt.

## How It Works

The core logic is a pure, clock-injected engine (`PlaytimeDebtEngine`) advanced once
per second by a scheduler tick:

1. A player accumulates playtime while online. By default this happens even when alone (`solo-accumulate: true`); set `solo-accumulate: false` to require 2+ players online.
2. When total playtime crosses a cycle threshold (`minutes-per-cycle`), the plugin records processed cycle(s) and adds debt for each new cycle.
3. Debt per cycle comes from `forced-seconds`, unless `debt-ratio-seconds-per-minute >= 0` in which case debt = minutes-per-cycle × ratio (equivalent to cycle seconds / 60 × ratio). Values that would overflow are clamped safely.
4. New-player grace (`new-player-grace-minutes`): cycles crossed before the grace playtime threshold add no debt (cycles are consumed without debt).
5. Players with `pvptoggle.bypass` never gain debt and their existing debt is not decremented; cycles are still marked processed.
6. While debt is active, PvP cannot be turned off. Debt decrements each tick only when `solo-forced: true` or 2+ players are online; otherwise countdown pauses (action bar shows the paused message).
7. Logging out does not clear debt; offline wall-clock time does not drain it. A join reminder shows remaining debt.
8. Negative/NaN config values are replaced with safe fallbacks/clamps (logged warnings) and never crash the tick loop.

## Player Experience

When debt is active:

- `/pvp off` is blocked
- the player sees the configured forced-playtime message
- a boss bar at the top of the screen counts down the remaining time (`playtime.bossbar`)
- an action bar shows remaining time every second (`actionbar-countdown: false` disables)
- optional chat reminder every `chat-reminder-interval` seconds
- `/pvp status` shows remaining debt

Config message example:

```yaml
messages:
  pvp-forced-playtime: "&4&lForced PvP active! &f%time% &cremaining."
  debt-started: "&c&l⚔ Forced PvP activated! &7Duration: &f%time%"
  debt-reminder: "&c⚔ Forced PvP remaining: &f%time%"
```

## Bypass Behavior

Players with `pvptoggle.bypass` are exempt from playtime-based forced PvP. Zone enforcement still applies inside forced zones.

## Testing

Grant debt directly instead of waiting for a full cycle:

```bash
/pvpadmin player Steve setdebt 20m
```

Then verify with `/pvp status`. Clear debt with `setdebt 0`. Automated coverage lives in `PlaytimeDebtEngineTest` and `PlaytimeManagerTest`; see the [Edge-Case Matrix](edge-cases).

## Admin Inspection

```bash
/pvpadmin player Steve info
/pvpadmin player Steve setdebt 1200
/pvpadmin player Steve setdebt 0
```
