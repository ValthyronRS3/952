# SKILLS11 - Divination report (28 Sep 2026)

Branch `q/divination` (worktree `temp/skills11/wt/divination`), base 9158f99, head 67aa031, 6 commits. Save tags used: **155**
(Hall of Memories) and **156** (sign of the porter). No boss-framework module id used.

## Wiki correction to the brief (the wiki wins)
- **Divine locations are historical.** The RS3 wiki page "Divine location" has `{{Historical article}}`. Patch Notes: Dailyscape
  Overhaul (16 March 2026): "The ability to create new divine locations was removed." The Juna memory-storage bot's perk was
  changed at the same time ("now has an increased chance to spawn chronicle fragments instead of increasing your divine location
  craft limit"). Divine locations were therefore **not built**. The weave grid already has no divine-location rows, so nothing had to be removed.
  The locators' recipe (see "Locator" trivia) was fixed on 30 March 2026 so it no longer needs divine locations. The grid's
  locator rows already use raw resources.

## Implemented (each with wiki citation)
### 1. Hall of Memories: `Native950DivinationHall.java` (new)
Sources: wiki "Hall of Memories", "Memory jar", "Memory-storage bot", "Memory-storage bot (Aagi/Seren/Juna/Edicts/Cres)",
"Template:Memory storage bots", "Core memory fragment", "Knowledge fragment", "Memory bud", "Faded memories", "Recollection
butterfly", "Unstable rift (Hall of Memories)", "Jar depot", "The Archivist", and the Bucket map pins.
- **Access:** Memorial pool 111372 (2270,3551) "Enter" needs Divination 70 and puts you at 2207,9102. The Hall pool 111373
  (2205,9096) takes you back to 2272,3548. The memory strand (39486) "Teleport" option goes to the memorial at 2264,3554, the wiki pin.
- **First entry:** the player gets 1 empty jar (42898), 1 full jar (42900) and the Aagi bot (42902). If the backpack has no room,
  the Archivist hands them over on "Talk to".
- **Jar depot** 111374 "Take-from" gives empty jars. **Unstable rift** 111375 "Offer-memory" takes one full jar every 4 ticks
  (2.4 s) for **3,400 XP**.
- **Memories:** faded 12 XP, lustrous 16, brilliant 18, radiant 20, luminous 22, incandescent 24. The level gates are
  70/70/80/85/90/95 (boostable). Jar fill per splash is 1% (2% with the Edicts bot), 1.4, 1.8, 2.3, 2.9 and 3.8%.
  - A splash takes 3 ticks (1.8 s); faded memories take 5 ticks (3.0 s).
  - A failed splash gives half XP and no fill.
  - Harvesting needs an empty or partly filled jar. The partial jar (42899) "Check" shows its %.
  - When a jar fills, the overflow carries into the next empty jar.
  - Memories move to new hotspots (pillars, automatons, generators from the 2721 map) every 40 ticks. Faded memories stay by the bud.
- **Core memories** (NPCs 25551-25555: Aagi, Seren, Juna, Sword of Edicts, Cres) give 24 XP. Their fill rates are
  1.4/1.8/2.3/2.9/3.8%. "Inspect" records the memory for the Chamber of Secrets tracking.
- **Core memory fragments:** NPC 25563 is captured into item 42901. Each plinth (111376 x6, at the wiki pins) pays **1,000 XP**.
  Six filled plinths open the memory bud with a random core memory for 2:30 (250 ticks). Then the plinths clear and a 30-second
  cap runs before the next one.
- **Knowledge fragments** (25564): **5 x Divination level, capped at 495** (level 99).
- **Memory-storage bots:**
  - Named bots: 250 lustrous/brilliant/radiant/luminous/incandescent memories. The Archivist "Archive" pays **10k/20k/30k/40k/50k XP**
    and hands out the next bot only at its Divination level (80/85/90/95).
  - After the five named bots come generic bots: 50 of each non-faded tier, **10,000 XP** each. The hand-in count is persisted.
  - The Archivist's "Check-recovery" and the bot's "Check" both show progress.
- **Bot perks:** Edicts doubles the faded fill. Cres adds **+1 energy per conversion to energy** (hook in `Native950Divination`).
  Juna raises the chronicle chance. Aagi and Seren are stored as flags (`aagiPerk`, `serenPerk`) for when the Memorial/strands exist.
- **Recollection butterflies** (25565, at the two wiki pins) give a 60-second blessing of recollection (wiki message line). While
  blessed, splashes can drop a memory shard (39488) with the wiki message "You find a small fragment of a memory".

### 2. Signs of the porter I-VII: `Native950DivinationPorter.java` (new)
Source: wiki "Sign of the porter" (#Types of signs, #Mechanics) and "Module:Porter items/data" →
`resources/native950/divination-porter-items-950.tsv` (320 names in 7 categories).
- **Activation:** a worn sign (29275/29277/29279/29281/29283/29285/51490) becomes its "Active sign of the porter" id
  (29276 ... 51491) with **5/10/15/20/25/30/50 charges**. The charges are kept in tag 156.
- **Banking:** while a skilling action runs, every listed gathered item goes to the bank at one charge per item. Listed ores go to
  the **metal bank** and archaeology materials to the **material storage container**. At 0 charges the sign disappears.
- **Out of scope:** the "Other" category (ground pickups) and Grace of the elves are not ported.

### 3. Portents and signs: `Native950DivinationPortents.java` (new)
- **Portents of degradation I/II/III and the attuned versions:**
  - Heal 1050/1155/1200 (attuned 1400/1540/1610) LP at 80/88/93 Constitution.
  - They fire on the hit that crosses 50%, from the backpack, on the shared 12-second portent cooldown.
  - Hook: `Native950DefensiveEffects`, after restoration. The damage to the opponent (600/660/690, attuned 800/880/920) is **not done** (engine).
- **Sign of death / portent of death** (31322 pocket / 31324 backpack):
  - They revive and heal **15%** of base LP on the shared one-hour life-item cooldown (tag 16). They are chosen after the life items.
  - The "Sign/Portent of death is consumed" line is new.
  - The 15% target damage (cap 10,000 / 30,000) is **not done** (engine).

### Portent / sign / locator audit (wiki effect vs what runs in play)
| product | wiki effect | state after this pass |
|---|---|---|
| Portent of restoration I-X + attuned | heal LP at <50%, Con gate, 12 s cooldown | already implemented (`Native950Portents`), values match the wiki table |
| Portent of degradation I-III + attuned | heal + damage opponent | **heal added**; damage not done (engine) |
| Sign/portent of life | revive 25%, 1 h shared cooldown | already implemented (`Native950LifeSigns`) |
| Sign/portent of death | revive 15% + 15% target damage | **revive added**; target damage not done (engine) |
| Sign/portent of item protection | +1 kept item | already implemented (`Native950DeathProtection`) |
| Sign of respite I-III | gravestone time | already implemented (`Native950DeathProtection`) |
| Sign of the porter I-VII | bank gathered items | **added** (gathering boundary; ground pickups not) |
| Sign of runic protection | ingredient of the shielded pouch exterior | used by `Native950RunecraftingExpansive` |
| Locators (inferior..superior) | teleports to resource spots, 50 charges | **not done**: the wiki names the spot types but publishes no tiles |
| Mementos (broken..powerful) | Necromancy ritual focus | Necromancy-owned (not this skill) |
| Fading memory | TH/divine-egg pocket item | not done (not obtainable natively) |

## Shared-file insertions (all marked `// SKILLS11 divination`)
- `Native950Interactions.java`:
  - object claim (1 line), object dispatch (1), NPC claim (1), NPC dispatch (3 lines)
  - NPC contact route (1), backpack option (1), per-tick call (1)
- `Native950FeatureState.java`: validation lines for tags 155 and 156.
- `Native950Skilling.java`: porter seam in `giveItem` and `giveItems` (1 line each).
- `Native950DefensiveEffects.java`: degradation after restoration (1 line).
- `Native950LifeSigns.java`: death candidate, 15%/25% heal, message (3 lines).
- `Native950Divination.java` (this skill's own file):
  - Hall populate from `populateRegion`
  - Juna chronicle odds
  - Cres +1 energy
- No spawns.json, map json, or acceptance-counter edits.

## Tests (exact results)
- **New acceptance `Native950DivinationSkills11Acceptance`: PASS, 69 checks.** It uses encrypted client input (object, NPC and
  backpack options) with the Hall's rolls pinned. It covers:
  - the 70 gate, first-entry gift, 3,400/jar at the rift, the depot
  - 16 XP / 1.4% lustrous, a failed splash at half XP, the jar overflow carry, the no-jar refusal
  - the brilliant level 80 gate (18 XP / 1.8%), faded 12 XP / 1% (2% with Edicts)
  - the Aagi bot at 250 → 10,000 XP → Seren bot, Check-recovery text
  - knowledge fragment 495, core fragment capture, 6 x 1,000 XP plinths → bud, core 24 XP + fill, Inspect, bud close and cooldown
  - Cres/Juna perks, tag 155 across an in-memory save/relog, strand teleport, 40-tick rotation, pool exit
  - porter activation/charges/bank/metal bank/expiry, degradation heal + Constitution gate + cooldown, death-item candidates
  - It fails on master: the classes do not exist there.
- **New JUnit:** `Native950DivinationHallTest` (5) and `Native950DivinationPorterTest` (4).
- **JUnit gate** (full build `out/divination-full`): **OK 3196 tests** (baseline 3187 + 9 new; 346 suites).
- **Acceptances run via `gate.sh accept`:** 12 PASS.
  - DivinationSkills11, DivinationFourthPass, RunecraftingDivination, Skillingfix, DndPass2, Mining, MiningFourthPass
  - Woodcutting, FishingCooking, ShopSafety, UiDrops, InventionRouting
- 2 FAIL, both on the known-failing list with the **same assertion as the baseline**:
  - LifeSigns: "full feature record cannot consume item before durable cooldown insertion"
  - DeathLedger: "A full feature checkpoint was charged for a gravestone anyway"
- `q_check_eol divination`: 0 rewritten files.

## Approximations (APPROX, wiki silent)
- Splash success chance: 70% at the memory's level +3%/level (cap 100%); core memories +10%, floor 20%.
- Energy memories out at once: 2 per tier plus 1 faded. How many the jar depot gives: every free slot.
- Core memory fragment spawn: 1/60 per successful energy-memory splash (at most 3 alive). The wiki says they "behave similar to chronicle fragments".
- Knowledge overflow: first 10-60 min after start-up, then hourly. Waves of 3 every 20 ticks for 183 ticks (1:50); each fragment lives 20 ticks.
- Juna perk: +25% chronicle chance (odds 825 → 660). Recollection shard chance: 5% per successful splash.
- Life vs death item priority: life items first.
- Chat lines are local wording except "By being in close proximity..." and "You find a small fragment of a memory".

## Still missing vs the wiki (and why)
- **Memorial to Guthix** (engrams, charging with strands/energy, echo plinths, the 12 fountain buffs, prestige, Orla tutorial) and
  **memory strand gathering**: a full Distraction & Diversion whose buffs reach into many systems. It was not started this pass; the
  Aagi/Seren perks are stored ready for it.
- Hall extras:
  - clue scrolls, golden rocks, Divination fragments, Seren spirits and Willow pet drops in the Hall
  - the plinth and bud scenery swap (111377 / open bud forms are not bound, so the bud stays visually closed; the core memory NPC stands on it)
  - partial/full jars are not blocked from banking
  - Data Recovery / Archivist achievements and title
  - weaving memory shards into products (Memory shard #Products)
- Engine work: the degradation opponent damage and the sign/portent of death 15% target damage (a reflected hit inside `Native950MeleeCombat`).
- Locators: no teleport tiles published. Fading memory: not obtainable. Guthixian Cache: D&D-owned. Divination familiars: Summoning-owned.
- Porter: ground pickups ("Other"), Grace of the elves, noted inactive signs, and the alternate ids 39493-39495 / 51487.

## Live checks for the user (in-game, after the coordinator merges and deploys)
1. `;;level divination 70` (or `;;nxt`), `;;tele 2272 3548 0`, then click the memorial pool → Hall. Expect the jar/jar/Aagi gift.
2. Offer the full jar at the unstable rift (north): +3,400 XP. Take jars at the depot (east room), then harvest a lustrous memory:
   16 XP a splash and the jar % on "Check".
3. At 99, capture knowledge fragments when the overflow starts (hourly) and place core memory fragments on the six plinths.
4. `;;item 29275` and wear it, then chop logs: they go to the bank and the sign shows 5 → 0 charges, then disappears.
   `;;item 31313` at 80 Constitution: falling under 50% LP heals 1,050.
