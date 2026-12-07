<!-- skills11p2 divination report, 29 Sep 2026 -->
# SKILLS11 PASS 2 - Divination (29 Sep 2026)

Branch q2/divination, head d488874, in temp/skills11p2. The baseline is f15ca7d, which equals the live Valthyron952 tree including
pass 1. The branch was merged into temp/skills11p2/repo master and synced to Valthyron952. It was not deployed.
Pass overview: protocol-analysis/skills11p2-pass-2026-09-29.md.

## Coordinator review and merge notes
- Verdict: ACCEPTED. I checked these against the wiki (Memorial to Guthix, Engram), and all match:
  - An engram hand-in gives up to 68,769.1 Divination XP at 99.
  - The prestige strand costs.
  - Orla's 1,000-strand rewards.
- Merge: clean. The two portent hooks in MeleeCombat (one after Vengeance, one on the death line) sit alongside magic's
  damage-taken line and slayer's finishing-blow line. The pending portent attribute is consumed once, so it cannot fire twice.
- Merged gate: JUnit OK 3,338 tests in 367 suites (baseline 3,260 / 355); acceptance 305/349 - the 44 failures are all on the baseline known-failing list with identical first errors, Native950CursePrayerAcceptance now passes (off the list), and all 22 Native950<Skill>Skills11/Skills11P2 acceptances pass (master 6a75cd4).

---

# SKILLS11 PASS 2 - Divination report (29 Sep 2026)

Branch `q2/divination` (worktree `temp/skills11p2/wt/divination`), base f15ca7d, head **d488874**, 10 commits.
**Save tag used: 157** (Memorial to Guthix, versioned, validated in `Native950FeatureState.decode`). Tags 155/156 unchanged.
No module id used. All wiki pages were re-fetched 29 Sep 2026 into `temp/skills11p2/wiki`.

## P1 - pass-1 value sweep (no bugs found)
I re-fetched these pages and compared them with pass 1: Hall of Memories, Memory jar, Lustrous/Incandescent/Faded memories,
Knowledge fragment, Core memory fragment, Memory-storage bot (Aagi/Seren), Sign of the porter, Portent of degradation I,
Sign of death and Portent of death. Every value matches the current wiki:
- memory XP 12/16/18/20/22/24 and gates 70/70/80/85/90/95
- 3,400 XP per jar; knowledge fragments 5 x level (max 495); 1,000 XP per core fragment on a plinth
- memory-storage bots 10k/20k/30k/40k/50k; porter charges 5/10/15/20/25/30/50
- degradation heals 1,050/1,155/1,200 and damage 600/660/690 (attuned 1,400/1,540/1,610 and 800/880/920)
- revive heal 15%

Memory jar: "jars that have been filled to any extent may not be banked". This already works: cache param 59 = 1 on 42899,
42900 and 42901, and `Native950Banking.bankable` honours it. It is now asserted in the acceptance.

## Implemented (with wiki citations)
### 1. Memorial to Guthix - `Native950DivinationMemorial.java` (new, tag 157)
Pages: Memorial to Guthix, Engram, Template:Engram benefits and charging, Template:Engram cost line, Memory strand, Orla
Fairweather, Fountain of energy, Echo plinth, "Naragi engram", Naragi (echo), Guthixian butterfly, Memory-storage bot
(Aagi/Seren).
- **Site.** These NPCs are placed natively when region 35,55 loads (they had no spawns):
  - Orla Fairweather (npc 23784, "Talk to" / "Give memory strands") at the wiki pin 2289,3554
  - the 12 echo plinths (npc 23937 "Check") at the 12 Echo plinth pins
- **Fountain of energy.** Map multiloc 106252 at 2268,3553 on varbit 34752. Values 0-4 give child 106254 "Investigate";
  value 5 gives 106253 "Direct / Prestige / Unlock-Selection". The varbit is sent per player.
- **Engram map objects.** The 12 multilocs 106297..106330 on varbits 34740..34751, whose child 1 is "Collect". A 2721-map
  probe (`tools/DivinationMemorialProbe.java`) found every one at its wiki pin (Naragun plane 2, Chasm of Tears plane 2,
  Zanaris, Fist of Guthix). Varbit 1 is sent while the engram can be collected.
- **Multiloc clicks.** A marked `matches` hook in `Native950Interactions.findObject` resolves clicks on the drawn form to the map parent.
- **Tutorial** (#Tutorial):
  1. Orla gives 80 strands and the Naragi engram (39462).
  2. Charge it with 500 pale energy and 80 strands, then hand it in.
  3. Check an empty echo plinth (the echo is placed), then check the echo.
  4. Return to Orla, investigate the butterfly statue (the fountain varbit goes to 5), and Direct a buff (Harmony of Naragun).
  5. Return to Orla. The tutorial is done and engrams become collectable.
- **Engrams.** Collect once per prestige. Naragi is collectable in Naragun only after a prestige. A destroyed engram can be
  reclaimed, and the butterfly spawns only on the first pickup in each prestige.
  - Items: 39462..39473; charged: 39474..39485.
  - "Check" shows the cost and offers to charge.
  - "Teleport" (option 3) goes to the memorial, or to the fountain after prestige 1.
- **Charging** (#Charging, cost template): every row's energy and strands at x1, x1.4 the second time and x1.8 after that.
  - Totals: 2,280 / 3,192 / 4,104 strands and 4,350 / 6,090 / 7,830 energy.
  - Strands are taken from the currency-pouch balance first, then from backpack strands.
- **Hand-in** to Orla: **68,769.1 XP at 99** per engram. The first hand-in of each engram unlocks its buff and unlocks the
  selection ("only adding an echo for the first time will unlock the selection").
- **Buffs / fountain** (#Buffs, #Prestige table):
  - Direct: a paged chat menu of the unlocked buffs.
  - Slots: 1 after the first echo, 2/3/4 at prestige 1/2/3+, +1 with the **Aagi bot perk**, never more than 5.
  - A selection locks until the weekly reset (Wednesday 00:00 UTC); Unlock-Selection costs **1,000 strands**.
- **Prestige** (fountain option 3) needs all 12 echoes:
  - **40,512 XP at 99**, a Guthixian butterfly, and the prestige counter goes up (max 250).
  - The echoes, plinths and collected flags clear; the buffs stay unlocked and active.
- **Memory strands** (Memory strand #Gathering). They come with Divination XP (hook in `Native950DivinationBoosts.experience`).
  - Rate: once per minute at 20%, 17-31 strands; the upper limit is +4 per prestige except the fourth, so 47 at 5+.
  - **Seren bot perk**: +5 on both limits, in the Hall of Memories only (the Seren bot page: "whilst in the Hall of Memories").
  - Strands are kept as the currency-pouch balance (cap 10,000, with the wiki's two messages); "Add to Currency Pouch" moves backpack strands.
  - Orla's rewards: 1,000 on completion (before prestiging), and 1,000 each at 99, at virtual 120 and at 200M after one prestige.
  - "Give memory strands" (prestige 1+): 1,000 strands = a medium XP lamp (17,744.2 at 99).
- **Guthixian butterflies** (npc 23917): XP in the lowest-experience skill, 6/16/22 x level, half for Invention. The all-99
  rule applies, and Orla toggles the XP off. Owner-only; they last 60 s.

### 2. Buffs wired into native systems
Consumers are in `Native950Divination`, `Native950DivinationBuffs` (new) and marked one-line hooks.

| buff | wiki effect | state |
|---|---|---|
| Harmony of Naragun | butterflies instead of chronicles (one at a time, else a chronicle) | **done** (harvest chronicle roll) |
| Time-worn Memories | Daemonheim conversion XP x4 | not done: Daemonheim divination is not native |
| Decree of Mortality | memory shards from Hunter traps | **done** (hook `Native950HunterTraps` catch, APPROX 5%) |
| Guardian of Life | memory shards from planting seeds | **done** (hook `Native950Farming.plant`, APPROX 5%) |
| Ethereal Connection | longer springs; "does not stack with the Divination cape's perk. The cape's perk takes precedence" | **done**: +30 s once per spring from either source; the cape is recorded first (`springExtendedBy`) |
| Shared Knowledge | divine locations 125% XP | inert: divine locations were removed (Dailyscape Overhaul, 16 Mar 2026) |
| Abyssal Transit | chronicles count twice when empowering | **done** (`empower`) |
| Wisp Herder | small chance of an additional wisp when converting | **done**, APPROX 1/50 per conversion, the colony's ordinary wisp |
| Sempiternal Souvenirs | memory shards from pickpocketing | **done** (hook `Native950Thieving`, APPROX 5%) |
| Fairy Fire | divine fire spirits (npc 23912) instead of fire spirits | **done**: the wiki reward table (Common 20 / Uncommon 8 weights, as `Native950FireSpirit` does), Brooch/firelighter multipliers, auto-collect with firelighters or spirit attraction, bank->backpack->floor; 50% of the log's FM XP as Divination XP for the next 1-3 logs |
| Argento's Kindness | divine eggs (39489) instead of bird's nests | **done**: 30 s ground item; Search / Search all use the wiki 128-weight table; **430 XP at 99** |
| Stored Power | bottles the Guthixian Cache benefit | not done: the Cache is D&D-owned (read-only for this agent) |

### 3. Portents: damage back to the attacker (P2)
I used the Vengeance precedent in `Native950MeleeCombat.scriptedNpcHit`: `reflectDefensive`, the reflected-hit splat.
- **Portents of degradation** now also deal **600/660/690 (attuned 800/880/920) LP** to the attacker (Portent of degradation I).
- **Sign / portent of death**, after the revive: **15% of the target's base LP**, capped at **10,000 / 30,000** (Sign of death,
  Portent of death). The target's base LP comes from its combat profile (`profile.hp * 10`).

### 4. Hall of Memories and porter extras
- **Plinths:** a plinth shows its "Active" form **111377** while it holds a core fragment, and the inactive form comes back
  when the bud closes (Plinth (Hall of Memories) id1/id2). World-shared, as the wiki describes. The bud forms have no
  published ids; the core-memory NPC still stands on the bud.
- **Sign of the porter "Other" items** are banked **on ground pickup**, one charge each (#Mechanics: "when they are picked up
  off the ground"). Hook: `Native950GroundPickup.take`.
- **"Check items"** on a sign lists the category counts.
- **Alternate ids 39493-39495 / 51487:** these are cache dummies with no Wear option, so there is nothing to wire.

### 5. Divination cape seller
Orla Fairweather in Draynor (npc 18196) sells the cape and hood for 99,000 (trimmed with more than one 99) and the master
cape (31284) for 120,000 at 104,273,167 XP (wiki Orla Fairweather). The Memorial Orla does not sell capes, as on the wiki.
The Divination cape perk (+30 s springs) already existed.

## Shared-file insertions (all marked `// SKILLS11P2 divination`)
- `Native950Interactions.findObject`: 1 line (multiloc match).
- `Native950FeatureState`: tag 157 validation, 1 line.
- `Native950MeleeCombat.scriptedNpcHit`: 1 inserted line (degradation). The existing
  `if(player.isDead()){playerDied(player);...}` line got the reflect call appended (death items).
- `Native950LifeSigns.revive`: 1 line (arms the death-item damage).
- `Native950FireSpirit.spawn`: 1 line (Fairy Fire).
- `Native950Bonfire.addedLog`: 1 line (divine spirit Divination XP).
- `Native950WoodcuttingItems.rollNest`: 1 line (divine egg).
- `Native950HunterTraps`: 1 line; `Native950Farming.plant`: 1 line; `Native950Thieving` pickpocket: 1 line (shards).
- `Native950GroundPickup.take`: 1 line (porter "Other").
- All NPC, object and item routing goes through the existing pass-1 `Native950DivinationHall` claims, which delegate to the
  new classes. There are no new router lines.
- No spawns.json, map json or acceptance-counter edits.

## Tests
- **New acceptance `Native950DivinationSkills11P2Acceptance`: PASS, 122 checks.** It uses encrypted client input: Orla talk
  and options, engram item Check/Teleport, fountain options 1/3/4 on the multiloc forms, engram "Collect" at the Sheep engram
  map pin, plinth checks, butterfly and divine fire spirit NPC clicks, divine egg Search, and ground pickup. It also runs a
  native combat owner and a registered King Black Dragon for the reflect checks.
  - It fails on master: the Memorial class, Orla, the plinths and the routes do not exist there.
- **New JUnit `Native950DivinationMemorialTest`: 6 tests OK.** It covers the engram table, costs and totals, slots, strand
  limits, XP numbers, the weekly reset, the tag-157 codec and the divine egg table.
- **JUnit gate** (full build at d488874): **OK 3266 tests, 356 suites**. That is the baseline 3260 plus 6 new tests and 1 new
  suite. No new failures.
  - An intermediate run had 10 failures in `Native950GroundPickupTest` / `Native950InventoryDropTest`: my pickup seam read an
    item definition without a cache. This was fixed in d488874 before the final run.
- **Acceptances via `gate.sh accept`** (final build d488874): **20 PASS, 2 FAIL of 22.**
  - PASS: DivinationSkills11P2, DivinationSkills11, DivinationFourthPass, RunecraftingDivination, Skillingfix, Firemaking,
    Woodcutting, HunterTraps, HunterSkills11, ThievingFourthPass, ThievingHunter, FarmingFourthPass, FarmingWikiPass,
    FarmingExtras, KingBlackDragon, BossKingBlackDragon, Melee, MeleeExpansion, MagicSkills11, AreaLoot.
  - FAIL: LifeSigns ("full feature record cannot consume item before durable cooldown insertion") and DeathLedger ("A full
    feature checkpoint was charged for a gravestone anyway"). Both are on the known-failing list with the **same first error**
    as the baseline.
- `q_check_eol divination`: 0 rewritten files.

## Approximations (APPROX, wiki silent)
- **Engram and prestige XP below 99:** the wiki gives only the 99 values (68,769.1 / 40,512) and says the XP scales. I scale
  them by the standard XP-lamp curve, capped at 99. The divine egg (430 at 99) is scaled the same way.
- **Shards:** 5% memory-shard chance per trap check, seed planted or pickpocket.
- **Wisp Herder:** 1/50 per conversion; the extra wisp idles 2 minutes.
- **Divine fire spirit weights:** the table gives rarity words only, so Common 20 / Uncommon 8 (as fire spirits); 60 s life.
- **Butterfly life:** 60 s ("only last a short time").
- **Retail interfaces not bound, so chat menus are used:**
  - the fountain "Direct" selection interface
  - the echo plinth collection table
  - Orla's strand amount prompt: all whole 1,000 batches are given
- **Echo plinths:**
  - They are world NPCs; the per-player echo model on the plinth is not drawn, only messaged.
  - The echo's memory text is local wording, not the transcript.
- **Seren +5 strands:** applied only inside the Hall (the Seren bot page). The Memory strand page states it generally; the
  bot page is the more specific one.
- **Reflected damage:**
  - No reflect-immunity model exists.
  - The reflected hit uses the reflected splat, not the weapon's damage type.

## Still missing vs the wiki (and why)
- **Time-worn Memories:** Daemonheim divination is not native. **Stored Power:** Guthixian Cache is D&D-owned.
  **Shared Knowledge:** divine locations are historical.
- **Echo wings overrides** (glowing / lustrous / incandescent after prestige 1-3): the cosmetic override system is not wired.
  **Achievements** (Memories of Guthix, Memorialised More Than Once): not built.
- **Echo recolouring:** not built.
- **Strand-pouch varp:** the strands are not published to the currency pouch window (interface 1790). The balance is
  server-side only; the varp was not derived.
- **The Naragun gate:** the Naragi engram needs "partial completion of The World Wakes". Not a native quest, so it stays ungated.
  **Fairy engram / Lost City:** Zanaris access is decided by the existing Zanaris routes.
- **Memory strands from non-Divination-class sources:** Arc springs, protean memories, enchantments, POF perk.
- **Hall of Memories:**
  - The open-bud scenery (no ids published).
  - Hall drops: clues, golden rocks, fragments, Seren spirits, pet.
  - Data Recovery achievements and title.
- **Memory shard products** (weaving with shards): not added to the weave grid this pass.
- **Grace of the elves as a porter:** its necklace system (500/2,000 charges, Seren spirits, prayer drain) is not native to this skill.
- **Locators:** the wiki still publishes only spot types, no teleport tiles, so they stay documented.
- **Arc rift:** the wiki lists Arc springs (positive/negative/ancestral), not a rift. These belong to the Arc (`Native950ArcGathering`).

## Live checks for the user (after merge and deploy)
1. **Tutorial:** `;;tele 2288 3554 0` and talk to Orla: you get 80 strands and the Naragi engram. `;;item 29313 500`, then
   "Check" the engram and charge it. Talk to Orla again: +68,769.1 XP at 99. Then:
   - check a plinth twice
   - talk to Orla
   - Investigate the statue west of the pool; it becomes the fountain
   - Direct: Harmony of Naragun
   - talk to Orla once more
2. **Engrams:** `;;tele 3203 3292 0` (Fred's house). The Sheep engram now shows "Collect" and a Guthixian butterfly appears.
3. **Prestige:** with all 12 echoes added, right-click the fountain and choose Prestige: +40,512 XP at 99.
4. **Wisps:** harvest any wisp colony for a few minutes. Strand messages come roughly every 5 minutes (20% a minute).
5. **Cape seller:** Orla in Draynor (3133,3231) sells the Divination cape at 99.
6. **Degradation damage:** `;;item 31313` at 80 Constitution, then fight a monster under 50% LP. It heals 1,050 and the
   monster takes 60 (600 LP).
