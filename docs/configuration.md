---
layout: default
title: Configuration
description: The complete config.yml with every default
---

The file is `plugins/SSoggyPvP-Manager/config.yml`, or `config/ssoggypvp/config.yml` for the mod. Run `/pvpadmin reload` after changing it. `check-for-updates` is read only when the server starts.

- A setting that is missing from your file uses its default. When a new version adds settings, copy the ones you want from below.
- Texts use `&` color codes: `&a` green, `&c` red, `&e` yellow, `&7` gray, `&f` white, `&l` bold.
- Set a message, status line or sound to `""` to turn it off.
- Words between percent signs are filled in, for example `%time%`. The comments show which ones work where.
- An invalid number, color, style, particle or sound is reported in the console.

The settings under `playtime` are explained in [Playtime debt](playtime-system).

## Sidebar and other plugins

Minecraft shows a player one scoreboard at a time. If another plugin gives a player its own scoreboard, this sidebar stays away. While the sidebar is visible, teams from the main scoreboard (such as name colors made with `/team`) are not shown to that player. If you use those, set `scoreboard.enabled: false`. `scoreboard.default-on: false` only changes the choice new players start with.

## Default config.yml

```yaml
# SSoggyPvP-Manager
# Docs: https://ssoggytacoman.github.io/SSoggyPvP-Manager/configuration
#
# Apply changes with /pvpadmin reload. Settings missing from this file use their default.
# Texts support & color codes. Set a message to "" to turn it off.

# Look for a new version on GitHub when the server starts
check-for-updates: true

# PvP toggle for players who join for the first time
default-pvp-state: false
# Seconds a player must wait between two switches of their toggle (0 = off)
toggle-cooldown-seconds: 0
# After being killed by a player, this many seconds without PvP. Attacking someone ends it. (0 = off)
respawn-protection-seconds: 5

# Whole worlds where PvP is always on or always off, for example [world_the_end]. Zones are exceptions to this.
pvp-worlds: []
safe-worlds: []

# After a hit between players, PvP stays on for both of them for this many seconds (0 = off),
# even in a safe zone. Each hit starts the time again.
combat-tag:
  seconds: 10
  # Kill players who leave the server during combat. Kicks and lost connections count too.
  kill-on-logout: false
  # Commands players cannot use during combat, for example [spawn, home, tpa]. List aliases separately.
  blocked-commands: []

# Chat announcements for everyone
kill-feed:
  enabled: true         # a player killed another player
  forced-deaths: true   # a player died, by any cause, while PvP was forced on them
  streak-every: 5       # a player killed 5, 10, 15... players without being killed (0 = off)

# Forced PvP earned by playing. Every cycle of playtime adds "debt": time during which PvP stays on.
playtime:
  enabled: true
  # Worlds where playtime does not count and debt is paused, for example [lobby, creative]
  disabled-worlds: []

  # Playtime in one cycle
  minutes-per-cycle: 60
  # Debt added per cycle
  forced-seconds: 1200
  # Or set this to 0 or higher to add X seconds of debt per minute played instead (-1 = use forced-seconds)
  debt-ratio-seconds-per-minute: -1
  # Cycles never raise debt above this (0 = no limit)
  max-debt-seconds: 0
  # Cycles add no debt until a player has this much total playtime (0 = off)
  new-player-grace-minutes: 0

  # With fewer players online than this, the ones online count as alone
  min-players: 2
  # Does playtime count while alone?
  solo-accumulate: true
  # Does debt count down while alone?
  solo-forced: false
  # Does playtime count towards the next cycle while debt is running?
  accumulate-while-forced: true
  # Pause both playtime and debt when a player's camera has not moved for this long (0 = off)
  afk-minutes: 0

  # Work debt off by fighting: seconds removed per player kill, and per death to a player
  kill-reduces-debt-seconds: 0
  death-reduces-debt-seconds: 0

  # Message, sound and title when debt starts or grows
  announce-debt: true
  # Countdown above the hotbar
  actionbar-countdown: true
  # Chat reminder every X seconds while in debt (0 = off)
  chat-reminder-interval: 0
  # Countdown at the top of the screen
  bossbar:
    enabled: true
    color: RED     # PINK, BLUE, RED, GREEN, YELLOW, PURPLE, WHITE
    style: SOLID   # SOLID, SEGMENTED_6, SEGMENTED_10, SEGMENTED_12, SEGMENTED_20
    title: "&c&lForced PvP &7- &f%time% &7remaining"

# Player stats (/pvp stats, /pvp top)
stats:
  # Killing the same player again within this many minutes does not count, and does not reduce debt (0 = always counts)
  same-victim-minutes: 5
  header: "&6&lPvP stats of %player%"
  kills: "&7Kills: &f%kills%"
  deaths: "&7Deaths: &f%deaths%"
  ratio: "&7Kills per death: &f%ratio%"
  streak: "&7Streak: &f%streak% &7(best &f%best%&7)"
  top-header: "&6&lMost player kills"
  top-line: "&e%place%. &f%player% &7- &f%kills% &7kills, &f%deaths% &7deaths"

# Zone selection wand (/pvpadmin wand)
zone-wand-material: BLAZE_ROD
zone-wand-name: "&ePvP Zone Selector"

# Outline of the selected area while holding the wand
zone-preview:
  enabled: true
  particle: FLAME
  max-points-per-edge: 20   # 1-50

# Bar at the top of the screen inside a zone. %zone% is its name.
zone-bossbar:
  enabled: true
  color: RED
  safe-color: GREEN
  style: SOLID
  title: "&c&lPvP zone"
  safe-title: "&a&lSafe zone"

# Bar for everyone during /pvpadmin event
event-bossbar:
  enabled: true
  title: "&d&lPvP event &f%time%"
  truce-title: "&a&lTruce &f%time%"

# Seconds before the same player can get another "you left the zone" message (0 = always)
zone-exit-cooldowns:
  chat: 3
  actionbar: 0

# Sidebar with the player's PvP status. Players switch it with /pvp board.
scoreboard:
  enabled: true      # false = nobody can use it
  default-on: true   # shown to new players until they turn it off
  title: "&6&lSSoggyPvP"

# /pvp menu
gui:
  enabled: true
  title: "&6&lSSoggyPvP"
  toggle-on: "&a&lPvP: on"
  toggle-off: "&c&lPvP: off"
  click-to-toggle: "&7Click to switch"
  forced-on: "&cForced on by %reason%"
  forced-off: "&aForced off by %reason%"
  info-name: "&e&lYour status"
  stats-name: "&e&lYour stats"
  sidebar-name: "&e&lSidebar: %state%"
  pvp-zone-name: "&c&lPvP zone"
  safe-zone-name: "&a&lSafe zone"
  in-zone-lore: "&7You are inside &f%zone%"
  no-zone-name: "&7Not in a zone"
  close-name: "&c&lClose"

# Lines used by /pvp status, the menu and the sidebar. Set a line to "" to leave it out.
status:
  header: "&6&lPvP status"
  pvp: "&7PvP: %state%"
  forced: "&7Forced by: &c%reason%"
  toggle: "&7Your toggle: %state%"
  debt: "&7Time left: &f%time%"
  next-forced: "&7Next forced PvP: &f%time%"
  combat: "&7In combat: &c%time%"
  kills: "&7Kills: &f%kills% &7(streak &f%streak%&7)"
  playtime: "&7Playtime: &f%time%"
  "on": "&aon"
  "off": "&coff"
  for-time: "for %time%"
  until-stopped: "until it is stopped"
  reason-zone: "a PvP zone"
  reason-world: "this world"
  reason-playtime: "playtime debt"
  reason-event: "a PvP event"
  reason-combat: "combat"
  reason-safe-zone: "a safe zone"
  reason-safe-world: "this world"
  reason-truce: "a truce"
  reason-protected: "respawn protection"

# Big titles in the middle of the screen
titles:
  enabled: true
  fade-in: 10   # ticks, 20 = 1 second
  stay: 40
  fade-out: 10
  zone-enter:
    title: "&c&lPvP zone"
    subtitle: "&7You can't turn PvP off here"
  safe-zone-enter:
    title: ""
    subtitle: ""
  event-start:
    title: "&d&lPvP event"
    subtitle: "&7Everyone can be attacked"
  truce-start:
    title: "&a&lTruce"
    subtitle: "&7PvP is off for everyone"
  debt-start:
    title: "&c&lForced PvP"
    subtitle: "&f%time% &7remaining"
  debt-end:
    title: "&a&lForced PvP is over"
    subtitle: "&7You can turn PvP off again"

# Bukkit sound names or sound keys (ui.button.click, mypack:airhorn). "" = no sound.
sounds:
  enabled: true
  toggle-on: ENTITY_EXPERIENCE_ORB_PICKUP
  toggle-off: ENTITY_ITEM_PICKUP
  zone-enter: ENTITY_ENDER_DRAGON_GROWL
  zone-exit: ENTITY_PLAYER_LEVELUP
  safe-zone-enter: BLOCK_NOTE_BLOCK_CHIME
  safe-zone-exit: BLOCK_NOTE_BLOCK_BASS
  event: ENTITY_WITHER_SPAWN
  debt-start: BLOCK_ANVIL_LAND
  debt-end: ENTITY_PLAYER_LEVELUP
  gui-click: UI_BUTTON_CLICK

messages:
  # /pvp
  pvp-enabled: "&a&l⚔ PvP enabled. &7You can now fight other players."
  pvp-disabled: "&c&l⚔ PvP disabled. &7Other players can't hurt you."
  pvp-already-on: "&7Your PvP is already &aon&7."
  pvp-already-off: "&7Your PvP is already &coff&7."
  pvp-forced-on: "&cYour PvP is forced on by %reason%."
  pvp-forced-off: "&7Your PvP is forced off by %reason%."
  pvp-forced-playtime: "&cPvP is forced on for another &f%time%&c."
  in-combat: "&cYou are in combat. Wait &f%time% &cto turn PvP off."
  toggle-cooldown: "&cWait &f%time% &cbefore you switch again."
  board-on: "&aSidebar on."
  board-off: "&7Sidebar off."
  board-unavailable: "&cThe sidebar is disabled on this server."
  gui-disabled: "&cThe PvP menu is disabled on this server."
  list: "&7PvP is on for %count% player(s): &f%players%"
  list-empty: "&7Nobody has PvP on right now."
  top-empty: "&7Nobody has killed another player yet."
  unknown-player: "&c'&f%player%&c' has never joined this server."
  players-only: "&cOnly players can use this command."
  no-permission: "&cYou don't have permission to do that."
  # Blocked attacks
  pvp-blocked-attacker: "&cYour PvP is off. &7Use &a/pvp on &7to fight."
  pvp-blocked-victim: "&cThat player has PvP turned off."
  pvp-blocked-protected: "&cThat player is protected by %reason%."
  respawn-protected: "&aYou are protected for &f%time%&a. Attacking someone ends it."
  respawn-protection-ended: "&7You attacked someone, so your respawn protection is over."
  # Combat: %time%, and %player%
  combat-start: "&cYou are in combat. Your PvP stays on until it is over."
  combat-end: "&aYou are no longer in combat."
  combat-command: "&cYou can't use that command for another &f%time%&c, you are in combat."
  combat-logout: "&c⚔ &f%player% &7left during combat and died."
  # Zones: %x% %y% %z%
  wand-received: "&eLeft click one corner, right click the opposite one, then use &f/pvpadmin zone create <name>&e."
  wand-pos1: "&ePosition 1 &7set to &f%x%, %y%, %z%"
  wand-pos2: "&ePosition 2 &7set to &f%x%, %y%, %z%"
  zone-enter: "&c&l⚔ You entered a PvP zone."
  zone-enter-actionbar: "&c&lPvP zone"
  zone-exit: "&7You left the PvP zone."
  zone-exit-actionbar: "&7You left the PvP zone"
  safe-zone-enter: "&aYou entered a safe zone. Nobody can attack you here."
  safe-zone-enter-actionbar: "&a&lSafe zone"
  safe-zone-exit: "&7You left the safe zone."
  safe-zone-exit-actionbar: "&7You left the safe zone"
  # Playtime debt: %time%
  debt-join-reminder: "&cYou still have &f%time% &cof forced PvP."
  debt-started: "&c&l⚔ PvP is forced on for &f%time%&c."
  debt-extended: "&c&l⚔ Forced PvP was extended to &f%time%&c."
  debt-reminder: "&cForced PvP: &f%time% &cremaining."
  debt-reduced: "&aFighting reduced your forced PvP to &f%time%&a."
  debt-ended: "&aYour forced PvP is over."
  debt-ended-actionbar: "&aForced PvP is over"
  debt-actionbar: "&cForced PvP &7| &f%time%"
  debt-actionbar-paused: "&eForced PvP paused &7| &f%time%"
  # Announcements: %killer% %victim% %world% %x% %y% %z%, and %victim% %reason%
  kill-feed: "&c⚔ &f%killer% &7killed &f%victim% &7at &f%x%, %y%, %z% &7in &f%world%"
  forced-death: "&4☠ &f%victim% &7died while PvP was forced on by %reason%"
  streak: "&6⚔ &f%player% &7is on a streak of &6%streak% &7kills!"
  event-start: "&d⚔ PvP event! &7Everyone can be attacked &f%time%&7."
  event-end: "&dThe PvP event is over."
  truce-start: "&aTruce! &7PvP is off for everyone &f%time%&7."
  truce-end: "&aThe truce is over."
  # Admins only: %latest% %current%
  update-available: "&eSSoggyPvP-Manager &a%latest% &eis available. &7You are on %current%."

# Minutes between automatic saves
save-interval: 5

# Log every PvP check to the console
debug: false
```
