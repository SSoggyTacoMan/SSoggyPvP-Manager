---
layout: default
title: Edge-Case Matrix
description: Behavior and test coverage for SSoggyPvP-Manager edge cases
---

This matrix lists the edge cases the plugin is expected to handle. Automated tests run in `mvn verify` (JUnit 5 + Mockito + MockBukkit 3.80.0). Rows marked `needs-real-server` have unit coverage for the plugin logic where possible, plus a check in the manual harness at `tools/test-server/README.md`.

| # | Scenario | Expected behavior | Automated coverage | Status |
| - | -------- | ----------------- | ------------------ | ------ |
| 1 | Logout while in debt | Debt is not reset; async save is requested and runtime-only state (boss bar, reminder time, combat tag) is cleared | `PlayerListenerTest.testQuitWhileInDebtDoesNotResetStoredDebt`, `PlaytimeDebtEngineTest.longOfflineGapAndSleepSkipDoNotChangeDebtOrPlaytimeWithoutTicks` | pass |
| 2 | Logout during forced PvP then rejoin | Stored debt survives save/load; joining player gets the `debt-join-reminder` with remaining time unless bypassed | `PlayerListenerTest.testOnPlayerJoin_HasDebt_NoBypass_PlayerOnline`, `PvPManagerTest.testSaveLoadRoundTripPreservesAllPlayerFields`, `PluginLifecycleMockBukkitTest.reloadAndDisableEnableKeepDebtPersisted` | pass |
| 3 | World change into a zone world at identical block coordinates | Entering the zone is detected even when only the world changed | `ZoneListenerTest.testMoveWorldChangeSameCoords_StillDetected` | pass |
| 4 | World change out of a zone world at identical block coordinates | Leaving the zone is detected and exit notification/boss bar cleanup runs | `ZoneListenerTest.testMoveWorldChangeOutOfZoneWorld_SameCoordsTriggersExit` | pass |
| 5 | Overlapping zones | Shared blocks are in a forced zone; `getZoneAt` returns the first matching zone deterministically | `PvPZonePurityTest.overlappingZonesBothContainSharedBlocks`, `ZoneManagerTest.testOverlappingZonesContainSharedBlockAndFirstZoneWinsLookup` | pass |
| 6 | Zone edit/delete while someone is inside | Containment and cache update immediately for delete/recreate; live boss bar and exit message update on the player's next block move | `ZoneManagerTest.testDeleteZoneWhileInsideRemovesProtectionAndCacheImmediately`, `ZoneManagerTest.testRecreatingZoneReplacesBoundsAndClearsCachedContainment` | needs-real-server (visual boss bar until next move) |
| 7 | Death during forced PvP (respawn, keepInventory) | Forced-death announcement fires even without a killer; listener never changes drops/XP/keepInventory; vanilla respawn/keepInventory rules apply | `DeathListenerTest.testForcedEnvironmentalDeathBroadcastsAndDoesNotMutateEvent`, `DeathListenerTest.testForcedDeathBroadcastsExtraAnnouncement` | needs-real-server (respawn/keepInventory is vanilla) |
| 8 | `/pvpadmin reload` mid-debt | Reloaded settings apply; in-memory debt and player data are preserved | `PlaytimeManagerTest.testConfigReloadMidDebtPreservesDebt`, `PluginLifecycleMockBukkitTest.reloadAndDisableEnableKeepDebtPersisted` | pass |
| 9 | Restart mid-debt | Data is saved on disable/shutdown and reloaded on enable/startup | `PvPManagerTest.testSaveLoadRoundTripPreservesAllPlayerFields`, `PluginLifecycleMockBukkitTest.reloadAndDisableEnableKeepDebtPersisted` | needs-real-server (actual process restart) |
| 10 | Two players, different PvP states: melee damage | Attack from PvP-off attacker or against PvP-off victim is cancelled without combat tag; allowed only when both effective PvP on | `CombatListenerTest.testAttackerPvPDisabled`, `testVictimPvPDisabled`, `testPvPAllowed`, `EventWiringMockBukkitTest` | pass |
| 11 | Projectiles and tridents | Shooter is resolved from arrow/trident/fishing hook and follows the same PvP toggle rules | `CombatListenerTest.testResolvePlayerAttacker`, `CombatGamemodeAndWeaponTest.tridentAndFishingHookAreResolvedAsPlayerProjectiles` | pass |
| 12 | TNT | Primed TNT attributed to its player source obeys that player's PvP toggle | `CombatListenerTest.testResolvePlayerAttacker_Tnt`, `testResolvePlayerAttacker_TntBlockedWhenAttackerPvPOff` | pass |
| 13 | Lingering potions | Area-effect cloud follows the thrower's PvP toggle | `CombatListenerTest.testResolvePlayerAttacker_LingeringPotion`, `CombatGamemodeAndWeaponTest.lingeringPotionAndPetRespectThrowerAndOwnerPvPState` | pass |
| 14 | Pets | Tamed pet attack follows owner's PvP toggle; untamed/non-player-owned entities are ignored | `CombatGamemodeAndWeaponTest.untamedPetOrNonPlayerOwnerIsIgnored`, `CombatListenerTest.testResolvePlayerAttacker` | pass |
| 15 | Lava and fire | Damage without a player damager (lava, fire tick, drowning, fall) is not attributed to a player and is left to vanilla; direct melee/fire-as-attack still goes through the PvP toggle | `CombatListenerTest.testNullAttacker`, `CombatListenerTest.testNotPlayerVictim`, `DeathListenerTest.testForcedEnvironmentalDeathBroadcastsAndDoesNotMutateEvent` | needs-real-server (actual ignition/attribution behavior) |
| 16 | Creative and spectator | Creative/spectator attacker or victim is ignored: no event cancel, no message, no combat tag; vanilla handles immunity | `CombatGamemodeAndWeaponTest.creativeVictimIsIgnoredAndNotCombatTagged`, `spectatorAttackerIsIgnored` | pass |
| 17 | Other gamemodes (adventure, survival) | Normal PvP-toggle rules apply in survival and adventure | `CombatGamemodeAndWeaponTest.survivalAndAdventureStillApplyNormalPvPRules` | pass |
| 18 | Sleep time-skip | Playtime/debt advance only on the plugin's 1-second ticks; skipping night does not grant extra playtime or drain debt | `PlaytimeDebtEngineTest.longOfflineGapAndSleepSkipDoNotChangeDebtOrPlaytimeWithoutTicks` | needs-real-server (in-game sleep event timing) |
| 19 | Long offline gaps | Offline wall-clock time grants no playtime and drains no debt; stored debt resumes on rejoin | `PlaytimeDebtEngineTest.longOfflineGapAndSleepSkipDoNotChangeDebtOrPlaytimeWithoutTicks`, `PvPManagerTest.testSaveLoadRoundTripPreservesAllPlayerFields` | pass |
| 20 | Disable/enable plugin | Scheduled tasks stop, data saves synchronously on disable, and debt persists through re-enable | `PluginLifecycleMockBukkitTest.reloadAndDisableEnableKeepDebtPersisted` | pass |
| 21 | NaN or negative config values | Invalid/negative values are clamped or replaced by safe documented fallbacks; plugin loads without exceptions | `PlaytimeManagerTest.testNegativeAndNaNConfigValuesUseSafeFallbacks`, `PlaytimeDebtEngineTest.debtSettingsNormalizeInvalidRanges` | pass |

## MockBukkit note

MockBukkit `3.80.0` (`MockBukkit-v1.20`, matching Minecraft/API 1.20.4) works for event-bus and plugin-lifecycle wiring tests. It requires the Paper API, so the build uses `io.papermc.paper:paper-api:1.20.4-R0.1-SNAPSHOT` (a superset of the Spigot/Bukkit API); the plugin itself calls only Bukkit/Spigot APIs, so the JAR remains compatible with Spigot, Paper and Purpur. See `EventWiringMockBukkitTest` and `PluginLifecycleMockBukkitTest`.
