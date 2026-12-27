---
layout: default
title: Playtime debt
description: How playing adds forced PvP time, and how to tune it
---

Playtime debt keeps players from sitting out PvP forever. With the default settings, every 60 minutes played adds 20 minutes during which their PvP stays on. Turn the whole system off with `playtime.enabled: false`.

## How it works

1. Playtime counts towards the current **cycle** (`minutes-per-cycle`).
2. A finished cycle adds **debt** (`forced-seconds`).
3. While a player has debt, PvP is on and `/pvp off` is refused.
4. Debt counts down while the player is online with at least one other player. Logging out pauses it.

Players with `pvptoggle.bypass` (operators by default) finish cycles but never get debt.

## Settings

| Setting under `playtime` | Default | What it does |
| ------------------------ | ------- | ------------ |
| `enabled` | `true` | Turns the system on or off. Existing debt is kept but forces nobody while off |
| `disabled-worlds` | `[]` | Worlds where playtime does not count, and debt is paused and does not force PvP |
| `minutes-per-cycle` | `60` | Playtime in one cycle |
| `forced-seconds` | `1200` | Debt added per cycle |
| `debt-ratio-seconds-per-minute` | `-1` | At `0` or higher, each cycle adds this many seconds per minute in the cycle instead of `forced-seconds` |
| `max-debt-seconds` | `0` | Cycles never raise debt above this. `0` is no limit. Debt set by an admin may be higher |
| `new-player-grace-minutes` | `0` | Cycles add no debt until a player has this much total playtime |
| `min-players` | `2` | With fewer players online, the ones online count as alone |
| `solo-accumulate` | `true` | Playtime counts while alone |
| `solo-forced` | `false` | Debt counts down while alone |
| `accumulate-while-forced` | `true` | Playtime counts towards the next cycle while a player has debt |
| `afk-minutes` | `0` | Playtime and debt both pause when a player's camera has not moved for this long. `0` is off |
| `kill-reduces-debt-seconds` | `0` | Debt removed for killing a player |
| `death-reduces-debt-seconds` | `0` | Debt removed for being killed by a player |
| `announce-debt` | `true` | Message, title and sound when debt starts or grows |
| `actionbar-countdown` | `true` | Countdown above the hotbar |
| `chat-reminder-interval` | `0` | Chat reminder every this many seconds. `0` is off |
| `bossbar` | on | Countdown at the top of the screen: `enabled`, `color`, `style`, `title` |

Changing `minutes-per-cycle` keeps each player's progress in the current cycle. Past playtime is never counted again.

Configs from version 2.2 and older use `hours-per-cycle` and `forced-minutes`. They still work as long as the newer settings are not in the file.

## Examples

**One minute of PvP for every ten minutes played, at most half an hour saved up:**

```yaml
playtime:
  debt-ratio-seconds-per-minute: 6
  max-debt-seconds: 1800
```

**Go easy on new players and reward fighting:**

```yaml
playtime:
  new-player-grace-minutes: 300
  kill-reduces-debt-seconds: 300
  death-reduces-debt-seconds: 120
```

**Only count active play on a busy survival world:**

```yaml
playtime:
  disabled-worlds: [lobby, creative]
  min-players: 5
  solo-accumulate: false
  afk-minutes: 5
```

## Try it out

You don't have to wait an hour. Join with an account that is not an operator, have a second player online, and run this in the server console:

```
pvpadmin player Steve setdebt 30s
```
