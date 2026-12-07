<!-- skills11p2 necromancy report, 29 Sep 2026 -->
# SKILLS11 PASS 2 - Necromancy (29 Sep 2026)

Branch q2/necromancy, head c5e01fd, in temp/skills11p2. The baseline is f15ca7d, which equals the live Valthyron952 tree including
pass 1. The branch was merged into temp/skills11p2/repo master and synced to Valthyron952. It was not deployed.
Pass overview: protocol-analysis/skills11p2-pass-2026-09-29.md.

## Coordinator review and merge notes
- Verdict: ACCEPTED. I checked the cape seller against the wiki (The Spirit of Accomplishment), and it matches: the Necromancy
  cape costs 99,000, or 92,000 with a ring of charos (a).
- Module 166 sys:necromancy is the only new module row this pass (budget 0).
- Merge: clean.
- Merged gate: JUnit OK 3,338 tests in 367 suites (baseline 3,260 / 355); acceptance 305/349 - the 44 failures are all on the baseline known-failing list with identical first errors, Native950CursePrayerAcceptance now passes (off the list), and all 22 Native950<Skill>Skills11/Skills11P2 acceptances pass (master 6a75cd4).

---

# Necromancy - SKILLS11 pass 2 report (29 Sep 2026)

Branch `q2/necromancy` (worktree `temp/skills11p2/wt/necromancy`), base f15ca7d. Wiki pages were re-fetched on 29 Sep 2026
into the shared cache (`temp/skills11p2/wiki`) before any value was implemented or asserted. The current RS3 wiki is the
reference for every value; pages are cited inline and in the code comments.

## Implemented

### 1. Necromancy cape sellers (P1) - `Native950NecromancyCape`, `Native950BSysNecromancy` (module 166)
Wiki: *The Spirit of Accomplishment*, *The Spirit of Mastery*, *Necromancy cape*, *Necromancy master cape*.
- The Spirit of Accomplishment (NPC 30310) at the wiki pin 1078,1723 plane 1 and The Spirit of Mastery (30312) at 1077,1715
  plane 1, both on the City of Um dock (tiles clear on the 950 collision map, `tools/necromancy/NecromancyP2Probe.java`).
  The cache confirms the wiki's "appears when the player reaches level 99/120": both NPCs sit behind player varbits
  (30309 -> 30310 on varbit 53606, 30311 -> 30312 on varbit 53607). They are drawn **per viewer** through the module's
  `visible` hook: 30310 at base Necromancy 99 (a boost does not show it - wiki trivia), 30312 at 120 (104,273,167 xp, the
  master cape's own cache wear requirement).
- Placed by the module's `populateRegion` (+ `isAuthoredRow`), so the shared City of Um row counters
  (`necromancy-spawns-950.tsv` = 19, checked by `Native950NecromancyAcceptance` and `Native950ModernAreaAcceptance`) are unchanged.
- Trade: cape + hood for 99,000 coins, **92,000 with a ring of charos (a) 6465 or (a)(i) 15016** worn; the trimmed cape 55204
  when the player has another 99 (the wiki stock lists both lines); master cape 55208 for 120,000. Ids: cape 55203, (t) 55204,
  hooded 55205/55206, hood 55207, master 55208 (retro looks are not separate items - *Necromancy cape*).

### 2. Cape perk (P1) - `Native950NecromancyCape`
Wiki: *Template:Skill cape perks* (Necromancy): "provides the effect of an alteration glyph during rituals. The glyph can be
changed at will, but boosts cannot be used to select a glyph above the player's base level. The glyph cannot be changed during
a ritual."; *Rituals#Beneficial ritual items* ("no additional benefit for Necromancy master cape").
- Every glyph cape (55203-55206, 55208 - the cache gives each the "Alteration glyph" option, param 529 worn / backpack op)
  attunes to one of the 12 alteration glyphs (Multiply/Speed/Protection/Attraction I-III) at base level; the attuned glyph
  adds exactly the glyph's effect to `Native950Rituals.effect` (output, duration, disturbance, attraction), multiplied by the
  alteration necklace like the drawn glyphs; refused mid-ritual (also while paused). Saved in tag 141 (progress v2).
- Acceptance: cape Multiply II == a drawn Multiply II (attraction +40, output +40 %: 100 lesser necroplasm -> 140, ecto 3 -> 4).

### 3. Master cape perk (P1)
Wiki: *Template:Skill cape perks* (Necromancy master): "gives a 10% chance not to drain runes when using Lesser or Greater
Bone Shield." Hooked in `Native950NecromancyAbilityExpansion.spendCost` (initial cast) and `spendCostForShield` (the
per-defensive-ability drain). Roll seam `Native950NecromancyCape.rolls`.

### 4. Crafted-once completeness (P1) - `Native950NecromancyCrafted`
- Augmented copies (charged and uncharged) are judged as their original: cache param 5525 (Invention augmentor original,
  5524 kind 1..3) - e.g. Augmented Death guard 55528/55530 -> 55524, Augmented Deathwarden robe top 55406 -> 55398.
- Every equip path: the main equip boundary (pass 1), **bank presets** (`Native950BankPresets.equipmentRequirements`) and
  **equip from the bank** (`Native950BankExtras.equipFromBank`); the bank backpack "Wear" already used the main boundary.

### 5. Pass-1 bug sweep (P1)
Re-checked against freshly fetched pages - all match: the six disturbance Um multipliers (0.2856/0.2856/0.5714/0.857/
1.1428/1.4284) and lifetimes (25/15/25/28/8 per stage/33); Lesser/Powerful lost things and Ensoul spectral lens rows
(level/tier/xp/ticks/glyphs); deathshead moth XP 6n/16n/22n (cap 2,640, 136,410 total); focus storage valid items (50);
ritual chest 24 slots; glyph durabilities 6/12/18 and 3/6/9; soul storm needs tier 2+ with >= 301 %.
**Fixed:** *Glyphs*: "Glyphs are boostable" (and *Zorgoth's ring*: Speed III 102 "can be achieved at lower levels using
extreme necromancy or other boosts") - pass 1 checked the base level when drawing and repairing glyphs/light sources; both
now use the current (boostable) level. Site tiers stay unboostable (*Rituals*: "These levels cannot be boosted") - asserted.
**Fixed:** the glyph TSV comment said Ungael durability is "one higher per tier"; the wiki is +20 % rounded down.

### 6. Lupe's free supplies (P2) - `Native950NecromancyLupe`
Wiki: *Lupe* #Underworld achievement rewards, *Template:Underworld Grimoire*, *Soul Supplies*. Weekly (Wednesday 00:00 UTC):
G1 60 noted bones; G2 + 20 noted baby dragon bones, 20 regular ritual candles 55635, 20 regular ghostly ink 55595; G3 + 20
noted dragon bones, 12 greater candles 55636, 12 greater ink 55596; G4 + 8 powerful ink 55597, and with G4 bones go to the
focus storage and candles/ink to the bank while there is space. Soul Supplies gains the bucket of slime (100 coins) at G3.
Wiki disagreement: *Rituals#Beneficial ritual items* still lists the pre-Dailyscape DAILY amounts (15 bones ...); the Lupe
page and the grimoire template (post 16 March 2026) give the weekly amounts - used.

### 7. Raising Rituals items (P2) - `Native950NecromancyRitualExtras`
Wiki: *Token of the lost* (consumed at ritual start from the backpack; no glyph/light degrades), *Imp soul in a box*
("Negotiate" an alteration glyph; one is consumed at ritual start and applies to that ritual only), *Unfinished business*
(Open -> Read: 4-8 rituals with a random preferred type; each ritual adds its Um XP, preferred x2; Finished business
"Gaze into" pays it).

### 8. Underworld Grimoire extras (P2) - `Native950NecromancyGrimoire`
Wiki: *Template:Underworld Grimoire*. Teleports on the cache's worn options 528-531 and backpack Operate: Um smithy (G1 10 a
day, G2+ unlimited), Um / Ungael ritual sites (G2 10 a day shared, G3+ unlimited), Lupe (G4 once a day). Worn grimoire bone
collection to the focus storage (G1 bones/big bones; G2 baby dragon/wyvern; G3 dragon, dagannoth, airut, ourg (GG 14793),
hardened dragon, dragonkin; G4 dinosaur, frost dragon, reinforced dragon), before the bonecrusher, toggleable (Operate menu).

### 9. Ungael ritual site (P2) - `Native950NecromancyUngael`, tag 142
Wiki: *Ungael ritual site*, *Rituals*, *Glyphs*, *Zorgoth's ring*, disturbance pages' Ungael multipliers.
- Map/cache evidence (`tools/necromancy/NecromancyUngaelProbe.java`): region 23140 plane 2 - pedestal multiloc 129899 at
  5787,6448 (Pedestal transforms read from the cache), platform multiloc 129032 at 5794,6448 (129033 Start / 129034 Continue,
  Quit), ritual chest 127317 and focus storage 127318 at 5795/5797,6458 (already shared with Um, as the wiki says).
- Each site keeps its own glyphs/lights/focus (tag 142 stores the other site's layout); durability +20 % rounded down
  (7/14/21, 3/7/10, candles 18 -> 21); ritual and disturbance XP x0.8 (the pages' Ungael values, grimoire bonus on the Um base);
  disturbances last 15 % longer; communion foci refused; full site regardless of level; no deathshead moths; Zorgoth's ring
  56770 -> Zorgoth's soul ring 56771 with the wiki message. Requiem for a Dragon gate coded (open - quest not native).
- Pass-1 fix needed for it: ritual completion paid `max(ritual.xp, captured total)`, which would restore the Um value; it now
  pays the captured total.

### 10. Kili's tier-task gate (P2) - `Native950NecromancyKili`
Wiki: *Kili* #Kili's tasks. Soul-forge upgrades check: tier 20 Kili Row; 70-90 The Spirit of War; 30+ the tier task of the
line (Death Skull unlocked by either robe line). Tier = cache param 750. The task system is not native, so the predicate is
coded and OPEN (`TASKS_NATIVE=false`; the quests are not native); acceptance proves it gates when switched on.

### 11. P3 done
- Pumpkin masks (*Pumpkin mask*: tier 1-2 light source spots do not degrade; *Ensouled pumpkin mask*: none degrade;
  not for ironmen).
- Modified ritualist's mask "Spawn moth" (*Modified ritualist's mask*: once a day, not in instances, beyond the 120/level
  limits, XP cap 2,640 - *Deathshead moth*). The removed "Receive items" option is not built.

## Values / ids used
NPCs 30310, 30312 (+ wrappers 30309/30311 asserted). Items: 55203-55208, 6465, 15016, 55528/55530/55406, 57059, 57064-57067,
55635/55636, 55595-55597, 527/535/537, 4286, 55675-55678, 56770/56771, 55972/55973, 57696; bones listed in section 8.
Objects: 129899, 129032-129034 (+ transforms). New SHA pins appended to `necromancy-fourthpass-950.properties` (marked block).

## Retail interfaces
Not bound. Evidence found: interface 1225 is the ritual soul-attraction meter (text "Soul attraction: 0%", scripts 17763/
17764 read one varbit whose id this pickle's decoder does not resolve cleanly) - not bound without a certain varbit. No
component texts name the ritual chest / focus storage / talent screens (titles are script-set); all stay chat menus.

## Shared-file insertions (all marked `// SKILLS11P2 necromancy:`)
- `Native950BossModuleTable.java`: +1 row `{166,"sys:necromancy","Native950BSysNecromancy",0}` (budget 0).
- `Native950Interactions.java` (equipment): +1 line - worn Necromancy cape / grimoire / modified mask options.
- `Native950BankPresets.java`: +1 line (crafted-once on preset load). `Native950BankExtras.java`: +2 lines (equip from bank).
- `Native950Loot.java`: +1 line before the drop cleaners (grimoire bones to the focus storage).
- `Native950FeatureState.java`: +1 line (tag 142 validation, dropped alone when corrupt).
- Necromancy-owned: `Native950Rituals` (cape/imp effects, token, pumpkin masks, boostable glyph level, Ungael durability/XP/
  tier/communion, completion total), `Native950Necromancy` (Ungael routing, site switch, Lupe collect, slime stock, Kili gate),
  `Native950NecromancyDisturbances` (Ungael tiles/lifetime/XP), `Native950NecromancyStorage` (progress v2, storeDirect),
  `Native950NecromancyCrafted`, `Native950NecromancyMoth` (spawn at a tile), `Native950NecromancyAbilityExpansion` (2 lines),
  `necromancy-glyphs-950.tsv` (comment), `necromancy-fourthpass-950.properties` (pins).
- No shared counters changed (ritual count 53, City of Um spawns 19 unchanged).

## Save tags
- 141 (pass 1) extended: progress version 2 = v1 + cape glyph, Lupe week, imp glyph, unfinished business (target/done/
  preferred/xp), grimoire flags/teleport day/counters/Lupe teleport day, mask moth day. Version 1 still decodes (JUnit).
- 142 NEW: Ungael block (site, Zorgoth counter, other site's layout), validated in `Native950FeatureState.decode`.
- 143-144 unused. Module 166 used (budget 0; module table total unchanged).

## Tests (exact results)
- `q_compile_full necromancy`: OK.
- JUnit gate (full build): **OK (3268 tests), 356 suites** (baseline 3260/355 + 8 new in
  `tests/modern947/Native950NecromancySkills11P2Test.java`).
- Acceptance gate (16 run): **Native950NecromancySkills11P2Acceptance PASS (297+6 checks)**, Native950NecromancySkills11Acceptance
  PASS (201 = baseline), Native950NecromancyAcceptance PASS (166), Native950NecromancyAbilityAcceptance PASS (155),
  Native950UmCaveAcceptance, Native950EquipmentAcceptance, Native950BankPresetsAcceptance, Native950BankTabsAcceptance,
  Native950DropCleanersAcceptance, Native950DropsAcceptance, Native950ModernAreaAcceptance, Native950QuestSeamAcceptance,
  Native950SkillcapePerksAcceptance, Native950BossWorldAcceptance, Native950CosmeticEquipmentAcceptance PASS;
  Native950WorldAcceptance FAIL = known-failing list, identical first error ("Original source rows changed for NPC 20112").
- The new acceptance fails on master f15ca7d (none of the classes/hooks exist; the boosted-glyph and Ungael checks would
  also fail against pass-1 code).
- `q_check_eol`: 1 flagged file, `Native950Rituals.java` "mixed(3/820) -> mixed(3/847)" - the checker flags any line-count
  change in a mixed file (same note as pass 1); all edits went through the EOL-preserving pedit.

## Still missing vs the wiki (and why)
- Ensoul moonstone ritual: needs the Ramarno pickaxe of earth and song / hatchet of ember and glade upgrade chain (and the
  Former Master Crafter after Kili Row) - none of it is native (Mining/Woodcutting tools); not built.
- Kili's upgrade tasks themselves (task list, soul urns, pies, soul counts): not native; the gate is coded open.
- Retail ritual/chest/focus storage/talent interfaces (see above); the soul attraction overlay 1225.
- Imp soul "cannot be modified until the ritual is completed" is enforced only for the bound glyph; renegotiating mid-ritual
  changes the next ritual's glyph (the wiki wording allows this).
- Grimoire extras outside Necromancy: ashes to the bank, potion 4-dose chance, impure essence extra runes, mushroom patch,
  Death reclaim (other skills' systems).
- Spectral lens slayer-helmet restriction (Slayer's helmet state), Deathwarden nexus, ritual/soul-forge animations.
- Austin's Place ritualist's mask add-on purchase (70 moths).

## Approximations (APPROX - wiki silent)
- Grimoire "unlocked" (for Lupe) = owned (worn, carried or banked); no Underworld achievements are native.
- Bone-collection toggle lives in the grimoire's Operate menu; grimoire/Lupe landing tiles next to each destination.
- Imp glyph choices limited to the base level (like the cape).
- Unfinished business: one request tracked per player.
- Zorgoth's ring: the n-th ritual upgrades with chance n/100 (the wiki gives only "increasing chance ... guarantee at 100").
- Ungael disturbance spot tiles = the Um layout rotated onto the Ungael pedestal (Um spot tiles are APPROX already).
- Spirit wander radius 0 (they stand on their pins).

## Live checks for the user (after merge + deploy)
1. `;;nxt` to the City of Um dock (1078,1723,1) with 99 Necromancy: The Spirit of Accomplishment is there (not at 98);
   Trade -> cape and hood for 99,000 (92,000 wearing a ring of charos (a)). At 120: The Spirit of Mastery beside it.
2. Wear the cape -> "Alteration glyph" -> pick Multiply II; run lesser necroplasm: 140 lesser necroplasm in the ritual chest.
   Try to change it mid-ritual: refused.
3. Wield an augmented tier 70 death guard you have not crafted, or load a preset with an uncrafted tier 20 guard: refused.
4. Carry Underworld Grimoire 2+ and "Collect free supplies" from Lupe; again the same week: refused. Wear it: Um Ritual Site /
   Ungael Ritual Site teleports.
5. Grimoire "Ungael Ritual Site", draw glyphs on the Ungael pedestal: durabilities 7/14/21; a ritual pays 80 %.
