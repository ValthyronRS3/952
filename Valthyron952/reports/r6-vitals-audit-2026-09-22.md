# Round 6 stream `vitals` - audit (22 September 2026)

Scope (from `temp/top50/prompts/r6/vitals.md` and survey `SYNTHESIS.md` section 6, stream 1): goals #7
(death mechanics) and #30 (Wilderness bounds only); live defects D1, D2, D6, D7; the wiki
kept-on-death table; the office Death 8867 with "Reclaim items"; the wiki death message; native
Wilderness bounds. Baseline `029136b`, worktree `temp/top50/wt/r6-vitals`, branch `r6/vitals`.

Evidence gathered for this audit (read-only):

- Code read at 029136b: `World.java:517-538`, `Entity.java:1844-1861`, `Player.java:5791-5803,
  5641-5703, 6016-6093`, `Native950MeleeCombat.java:277-300, 632-636, 797-831`, `Native950Death.java`,
  `Native950DeathLedger.java`, `Native950DeathsOffice.java`, `Native950DeathDialogue.java`,
  `Native950Gravestones.java:95-147`, `Native950DevelopmentCommands.java:59-100, 320-322, 487-502`,
  `Native950Abilities.java:75-92`, `Native950AbilityBook.java:185-189`, `Wilderness.java:85-95`.
- Cache probe `tools/vitals/VitalsCacheProbe.java` (run with `t5_probe`; output quoted below) and a
  one-off `FortScan` probe of the Fort Forinthry site.
- Wiki (cached under `temp/top50/wiki/r6-survey/` and `temp/top50/wiki/r6-vitals/`): Life points,
  Constitution, Combat, Adrenaline, Rapid Heal, Rapid Renewal, Fortitude, Regen bracelet,
  Constitution cape, Death (mechanic), Death's office, Spawning, Items Kept on Death, Wilderness,
  Wilderness wall, Fort Forinthry, Forinthry Dungeon, Deep Wilderness Dungeon, Edgeville Dungeon,
  Wilderness Agility Course; `kod_all.jsonl` (the `infobox_item` Bucket with `kept_on_death`).

## (a) Defects

| ID | Defect (as found at 029136b) | Where | Wiki |
|---|---|---|---|
| D1 | A native character never regenerates life points. The only player regeneration is the legacy world task, which skips `!player.isAcceptingAid()`; `acceptAid` defaults to false and nothing native sets it. When it does run it adds a flat 1 engine unit (10 LP) every 11 ticks (`schedule(..., 1, 10)` runs on every 11th tick), in combat as well | `World.java:523`, `Entity.java:1844`, `Player.java:1539` | Life points #Regeneration: "Natural life point regeneration is equal to 0.1% of the maximum life points every 6 seconds ... The life points in the calculation are rounded down on multiples of 1,000"; Constitution: "every six seconds when not in combat" |
| D1b | Accept Aid is a real legacy setting: nine Lunar spells (`HealOther`, `CureOther`, `EnergyTransfer`, `VengeanceOther`, the group spells, `Magic.java:350,382`) read it for their TARGET. It has nothing to do with the caster's own regeneration. Fix must be native-only and leave the toggle alone | `content/.../lunar/impl/*` | - |
| D2 | Respawn sets HP to `getMaxHitpoints()` read from the CURRENT (drainable) Constitution level and restores no stat except prayer. The legacy `Player.sendDeath` path has the same order bug: `Entity.reset` sets HP to max BEFORE `Skills.restoreSkills()` runs | `Native950MeleeCombat.java:292`, `Player.java:5650-5652` | Death (mechanic) #Death's office: respawn "with full life points and restored stats"; Constitution: "Life points are fully replenished upon respawning" |
| D2b | `;;nxt level` (and ~25 other `;;nxt` sub-commands) return before the only log line, so the live capture cannot say whether Constitution was rewritten | `Native950DevelopmentCommands.java:86-100,320` | - |
| D6 | Death's office opens whenever Death holds ANY row, including rows from an earlier death: 7 of the 8 live deaths opened it with nothing new at risk. The same rows test is repeated in `onRespawn` | `Native950Death.java:131-136`, `Native950DeathsOffice.java:335` | Death (mechanic) #Respawning: "If a player risked any wealth when they died they will respawn at Death's office"; "If the player died with no wealth risked, they will spawn at the last hub". Spawning: "If they die without carrying anything that might be lost on death ... they instantly respawn at the last 'hub' they visited ... If they are carrying items that must be paid for to save, they are sent to Death's office". Death's office: "Players also appear here when they die for the first time" |
| D7 | Respawn tile 3217,3258 (next to the Lumbridge bank); the wiki hub is 3221,3219 | `Native950Death.java:53` | Spawning table, Lumbridge: `{{Map|x=3221|y=3219|mtype=square|r=2.5}}` "This is the default spawn point" |
| K1 | The death policy knows only the 910 `ItemConstants.keptOnDeath` rule, so wiki "always kept" items are escrowed and count toward the three free stacks (bronze tools, tinderbox, runes, herbs, bronze 2h ...) | `Native950DeathLedger.java:177-193` | Items Kept on Death #Death behaviour: always kept outside the Wilderness / always kept (including the Wilderness) / safe-area items "always kept"; the Bucket field `kept_on_death` |
| O1 | The office spawns NPC 30288 (City of Um Death, `Talk to` only). The cache's office Death is 8867 with `Talk to, Get task, Rewards, Reclaim items, Death event`; the player's menu never shows "Reclaim items" | `Native950DeathsOffice.java:104,215` | Items Kept on Death: "reclaim their items by bringing up the Death Reclaim interface by right-clicking 'Reclaim items' on Death at Death's Office" |
| M1 | Death message is "You have been defeated. You will recover in Lumbridge." on the melee path and "Oh dear, you have died." on the legacy path | `Native950MeleeCombat.java:816`, `Player.java:6041` | Death (mechanic): "A message in the chat box informs the player: Oh dear, you are dead!" |
| W1 | Native callers use the legacy `Wilderness.isAtWild` boxes, which include a 16 x 246 strip east of Varrock (x 3264-3279, y 3279-3524) that is south of the wall and full of Varrock scenery (probe: 311 named objects - trees, chairs, doors, display cases), and three underground boxes whose contents on this map are not the Wilderness (probe below) | `Native950Gravestones.java:146`, `Native950DeathProtection.java:289`, `Native950Invention.java:109`, `Native950MeleeCombat.java:634-635` | Wilderness: "starting at level 1 at the Wilderness wall"; "The first two game squares of the Wilderness are 'safe' zones" |

### Cache evidence (VitalsCacheProbe, 950 cache)

```
8867   Death  size=3  options=[Talk to, Get task, Rewards, Reclaim items, Death event]  sha256=ece12eae...be07b0
30288  Death  size=3  options=[Talk to, null, null, null, null]                        sha256=e4b38f64...b5e3
3221,3219: floor free and melee footprint clear (5x5 around it clear except 3220/3223 x 3217/3220, four small blockers)
Wilderness wall 65076-65087 (Cross, 3x2): 57 placements, anchors y 3521 (two at 3522/3524/3526 at the east end), x 2947..3282
legacy box A 3011-3132 x 10052-10175: Crate 13, Barrel 12, Barricade 4, Table 3, Map board, Solid black door - not the Forinthry Dungeon
legacy box B 2756-2875 x 5512-5627: "Non-combat zone" 120 - a safe zone, not the Wilderness
legacy box C 3012-3059 x 10303-10351: Door 6, Barricade 2, Collapsed Tunnel, Steps - unidentified
legacy strip 3264-3279 x 3279-3524: Tree 39, Chair 21, Rocks 20, Door 16 ... (Varrock east) - not the Wilderness
Fort Forinthry site: only "Fort Forinthry blueprints" 125059 at 3287,3555 - no fort walls on this cache
Items: 1265 Bronze pickaxe, 590 Tinderbox, 1307 Bronze 2h sword, 203/201 Grimy tarromin/marrentill,
       1127/1079/1163/1185/1201/1303 legacy rune ids (cache value 1), 11133 Regen bracelet, 9768/9769 Constitution cape (t)
```

### Kept-on-death table

`kod_all.jsonl`: 33,861 Bucket rows, 34,391 id entries (34,294 unique; 2 in-table conflicts, both on
unverified ids). Name verification against `dumps/items.txt` (the 950 cache dump): 23,424 id entries
match the wiki name exactly; a further 6,730 match a wiki versioned or disambiguated name
(`Games necklace#(3)` -> `Games necklace (3)`, `Holy grail (item)` -> `Holy grail`); 4,216 mismatch
and 21 are absent from the cache. Verified unique ids: 30,122 (reclaimable 14,565, always 9,348,
alwaysinclwild 2,578, never 1,749, safe 1,209, dropped 142, no value 531). The survey's figure of
27,964 used an unstated rule; this stream's rule is stated in the report and the derivation script is
committed. The ids that matter first: Bronze pickaxe 1265, Tinderbox 590, Bronze 2h sword 1307,
Grimy tarromin 203 and Grimy marrentill 201 are all `always`. The legacy rune ids 1127 etc. are not
in the table (the wiki's Rune platebody is 45543), so they keep today's policy (reclaimable).

## (b) Missing content the framework supports

- The wiki regeneration table (Life points #Regeneration): Rapid Heal (5 ticks) and Rapid Renewal
  (2 ticks) are native prayers read through the 910 `Prayer` numbers (`Native950PrayerSlots`: normal
  8 and 18); resting (1% max LP, rounded up, every 10 ticks, separate clock) has an engine state
  (`Player.isResting`) although native Rest is refused by the router today; Fortitude (curse 31)
  "doubles base regeneration, and allows regeneration in combat". These are readable without UI.
- Regen bracelet 11133 (+0.2% base) and the Constitution cape perk (+0.1%, in combat) need item pins
  and a worn-item read; lower priority.
- Out-of-combat definition: Combat: "Combat lasts until 10.2 seconds have passed since one participant
  is killed or fled, and no further combat actions are performed". The engine already keeps exactly
  this clock for adrenaline (`Native950AbilityBook.STANCE_TICKS` = 17 ticks, `Native950Abilities`
  `lastCombat`, marked by engagement, hits dealt or taken, and ability activations).

## (c) Out of reach, and why

- Death's Hourglass (96780 at 3101,3311) entry and the respawn-choice interface: the interface is
  unbound on this revision and the exits 96782/96783 lie outside the copied office chunks; not in this
  stream's prompt. The "Speak to Death in the City of Um" messages stay true (the Um Death still
  reclaims) and are left as they are.
- "never" (lost outright) and "dropped" (dropped on the ground) kept-on-death behaviour: implementing
  them destroys or drops items; the ledger's standing rule is that it never destroys an item. Left on
  today's policy and listed as deferred.
- Wilderness dungeons and Fort Forinthry: the legacy dungeon boxes are not the Wilderness on this map
  (probe), and the 950 coordinates of the Forinthry Dungeon, Deep Wilderness Dungeon and the northern
  Edgeville Dungeon are not established; the fort has no walls on this cache to bound it.
- Resting cannot be reached natively (router refuses Rest at `Native950ActionRouter.java:469`); the
  regeneration reads the state so it works the day Rest is routed.
- Save state: none is needed. The fractional LP accumulator is session state; tag 25 stays unused.

## Implementation order

1. D1 regeneration (native owner on the session tick, wiki rate, fractional accumulator, combat stance).
2. D2 respawn restore + logging; `;;nxt` dispatch log.
3. D7 respawn tile; D6 office owed only for this death's escrow or the first-death tutorial.
4. Kept-on-death import (always / alwaysinclwild / safe never escrowed, not counted in the three).
5. Office Death 8867, option 4 "Reclaim items", re-pinned `death-950.properties`.
6. "Oh dear, you are dead!".
7. Native Wilderness bounds and the five callers.
8. Regressions that fail on 029136b, JUnit for the arithmetic, report with LIVE TEST STEPS.
