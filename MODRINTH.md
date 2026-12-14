# SSoggyPvP-Manager

**Version 2.3.0** | Minecraft 1.20+ | Bukkit/Spigot/Paper/Purpur | Java 17+

A powerful and flexible PvP management plugin for Minecraft servers. Give players control over their PvP status while enforcing PvP in zones and through a playtime debt system.

> **[Read the Full Documentation Wiki →](https://SSoggyTacoMan.github.io/SSoggyPvP-Manager/)** — installation, configuration reference, commands, and troubleshooting.

---

## Key Features

**Player Control**
- `/pvp on`, `/pvp off`, `/pvp toggle`, and `/pvp status`
- Clear status output, including a countdown to your next forced PvP cycle
- Protection from unwanted combat when PvP is off
- Kill feed with coordinates for real PvP kills, plus a distinct announcement when someone dies during forced PvP
- Combat tag: getting hit blocks `/pvp off` briefly, so you can't toggle off mid-fight
- In-game UI: `/pvp menu` clickable GUI, `/pvp board` live scoreboard sidebar, and screen titles on forced-PvP events

**Forced PvP Zones**
- Create rectangular forced PvP zones with an easy-to-use wand tool
- Configurable wand material and name, plus a live particle preview of your selection
- Enter/exit messages, action bars, sounds, and a boss bar while inside
- Perfect for arenas, dungeons, event areas, and contested regions

**Playtime Debt System**
- Every X minutes of playtime triggers a forced PvP period
- Configurable cycle length, debt per cycle, per-minute debt ratio, max debt cap, and a new-player grace period
- Debt countdown is configurable with `solo-forced` (default pauses while alone); playtime accumulation with `solo-accumulate`
- Logging out does not clear debt
- Boss bar + action bar countdown, optional chat reminders, and sounds while forced
- Bypass permission for staff/VIPs

---

## Requirements

- **Minecraft:** 1.20 or newer
- **Server:** Bukkit, Spigot, Paper, or Purpur
- **Java:** 17 or newer

**Highly Configurable**
- Every message customizable with `&` color codes and placeholders; dynamic names are sanitized against formatting/placeholder injection
- Configurable sounds for toggles, zone enter/exit, and debt start/end
- Boss bar color, style, and title
- Auto-save interval and debug mode
- Versioned `config.yml` (`config-version: 2`) with timestamped backups and logged legacy-key migration

## Quick Start

1. Drop the jar into your server's `plugins/` directory and start the server
2. Players use `/pvp on` / `/pvp off` / `/pvp toggle` / `/pvp status`
3. Admins run `/pvpadmin wand`, select two corners (watch the particle outline), then `/pvpadmin zone create <name>`
4. Tune everything in `plugins/SSoggyPvP-Manager/config.yml` and apply with `/pvpadmin reload`

---

## Commands

### Players
- `/pvp on` — enable PvP
- `/pvp off` — disable PvP (blocked while forced)
- `/pvp toggle` — flip your PvP state
- `/pvp status` — current state, debt, playtime, next forced cycle
- `/pvp menu` (alias `/pvp gui`) — clickable GUI with live toggle and status
- `/pvp board` — toggle the scoreboard sidebar

### Admins
- `/pvpadmin wand` — get the zone selection tool
- `/pvpadmin zone create <name>` — create a forced PvP zone
- `/pvpadmin zone delete <name>` — remove a zone
- `/pvpadmin zone list` — list all zones
- `/pvpadmin zone info <name>` — zone details including size
- `/pvpadmin player <name> info` — view player data
- `/pvpadmin player <name> reset` — reset player data
- `/pvpadmin player <name> setdebt <duration>` — set debt (`300`, `20m`, `1h30m`)
- `/pvpadmin player <name> setpvp <on|off>` — set a player's PvP toggle
- `/pvpadmin reload` — reload configuration

## Permissions

| Permission | Description | Default |
|------------|-------------|---------|
| `pvptoggle.use` | Use `/pvp` commands | everyone (`true`) |
| `pvptoggle.admin` | Use `/pvpadmin` commands | op |
| `pvptoggle.bypass` | Skip playtime debt (zones still apply) | op |

---

## Configuration Highlights

```yaml
playtime:
  minutes-per-cycle: 60               # playtime per forced PvP cycle
  forced-seconds: 1200                # debt per cycle
  debt-ratio-seconds-per-minute: -1   # or: debt = minutes-per-cycle * ratio
  max-debt-seconds: 0                 # 0 = no cap
  solo-accumulate: true
  solo-forced: false
  bossbar:
    enabled: true
    color: RED
    style: SOLID
```

All messages live under `messages:` and support `&` color codes with a `%time%` placeholder. Sounds live under `sounds:`.

## Data Storage

Player data and zones are stored in YAML files with automatic saving:

- Every 5 minutes (configurable via `save-interval`)
- On player logout
- On server shutdown (synchronously)
- Config backups before migration live in `plugins/SSoggyPvP-Manager/backups/`

---

## Upgrade and Known Limitations

- Config migration details: `docs/upgrade.md` (legacy keys mapped, backup written first, `pvp-force-timer` debt mode preserved with warning)
- Known limitations: `docs/known-limitations.md`
- Full generated config reference: `docs/configuration.md` / the documentation wiki

## AI-use disclosure

Earlier 2.3.0 feature stacks were generated with Mistral Vibe; later config migration,
tests, documentation and hardening changes were made with an AI coding-agent assistant.
The maintainer reviews changes and CI runs `mvn verify`; see commit history for details.

## Support

Bug reports, feature requests, and questions: open an issue on the [GitHub repository](https://github.com/SSoggyTacoMan/SSoggyPvP-Manager/issues).

## License

GPL-3.0
