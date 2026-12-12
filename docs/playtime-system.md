---
layout: default
title: Playtime System
description: Understand how playtime debt forces PvP after configured playtime cycles
---

SSoggyPvP-Manager can force players into PvP after they accumulate a configured amount of playtime.

## Configuration

```yaml
playtime:
  minutes-per-cycle: 60
  hours-per-cycle: 1            # legacy fallback
  forced-seconds: 1200
  forced-minutes: 20           # legacy fallback
  debt-ratio-seconds-per-minute: -1   # -1 = off; otherwise debt per cycle = minutes-per-cycle * ratio
  max-debt-seconds: 0          # cap on accumulated debt (0 = unlimited)
  new-player-grace-minutes: 0  # playtime grace period before debt can start (0 = off)
  solo-accumulate: true
  solo-forced: false
  announce-debt: true          # chat message when debt starts/extends
  actionbar-countdown: true    # per-second action bar countdown
  chat-reminder-interval: 0   # chat reminder every X seconds while in debt (0 = off)
  bossbar:
    enabled: true
    color: RED
    style: SOLID
    title: "&c&l⚔ Forced PvP &7— &f%time% &7remaining"
```

With the default values:

- each 60 minutes of playtime creates a cycle
- each cycle adds 1200 seconds (20 minutes) of forced PvP debt

## How It Works

1. A player accumulates normal playtime while online. By default this happens even when alone; set `solo-accumulate: false` to require 2+ players online before playtime counts.
2. When their total playtime crosses a configured cycle threshold (`minutes-per-cycle` or `hours-per-cycle`), the plugin records a processed cycle.
3. The player gains forced PvP debt for that cycle. The debt per cycle comes from `forced-seconds` (or legacy `forced-minutes`), unless `debt-ratio-seconds-per-minute` is set, in which case debt = minutes-per-cycle × ratio.
4. While debt is active, PvP cannot be turned off.
5. Debt counts down according to the `solo-forced` configuration (by default, only when at least 2 players are online).
6. Logging out does not clear debt.
7. If `new-player-grace-minutes` is set, new players are protected: cycles that pass during the grace period add no debt.

## Player Experience

When debt is active:

- `/pvp off` is blocked
- the player sees the configured forced-playtime message
- a boss bar at the top of the screen counts down the remaining time (configurable via `playtime.bossbar`)
- an action bar shows the remaining time every second (disable with `actionbar-countdown: false`)
- optionally, a chat reminder is sent every `chat-reminder-interval` seconds
- `/pvp status` shows the remaining debt time

Config message example:

```yaml
messages:
  pvp-forced-playtime: "&4&lForced PvP active! &f%time% &cremaining."
  debt-started: "&c&l⚔ Forced PvP activated! &7Duration: &f%time%"
  debt-reminder: "&c⚔ Forced PvP remaining: &f%time%"
```

## Bypass Behavior

Players with `pvptoggle.bypass` are exempt from playtime-based forced PvP.

## Testing

Grant debt directly instead of waiting for a full cycle:

```bash
/pvpadmin player Steve setdebt 20m
```

Then verify the result with:

```bash
/pvp status
```

## Admin Inspection

To inspect an affected player:

```bash
/pvpadmin player Steve info
```

To set or clear debt manually:

```bash
/pvpadmin player Steve setdebt 1200
/pvpadmin player Steve setdebt 0
```
