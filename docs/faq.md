---
layout: default
title: FAQ
description: Short answers about SSoggyPvP-Manager
---

## Is there a Fabric, Forge or NeoForge version?

No. The plugin is built on the Bukkit API: its commands, events, menus, boss bars and scoreboards all come from there. Mod loaders don't have that API, so this would be a separate mod with little shared code, not a port. None is planned.

Hybrid servers that run Bukkit plugins next to mods (Mohist, Arclight and similar) might work, but nobody has tested them.

## Does it work on Folia?

No. Folia runs different parts of the world at the same time, and this plugin expects a single main thread.

## Do players need to install anything?

No.

## What counts as an attack?

Melee hits, arrows and other projectiles, pets, TNT, end crystals, and harmful splash and lingering potions. Helpful potions such as healing always work.

Bed and respawn anchor explosions, lava and fire placed by a player are not blocked, because the server doesn't say who caused the damage.

## Can players leave the server to avoid playtime debt?

No. Debt is saved and only counts down while they are online. Logging out does not end the combat tag early either.

## Does pvptoggle.bypass protect me from PvP?

No. It only means playtime debt never forces your PvP on. Zones still apply.

## Which data does the plugin send?

On startup it asks GitHub for the latest version number, unless `check-for-updates` is `false`. Error reports are sent only if you set the `SENTRY_DSN` environment variable to your own Sentry project.
