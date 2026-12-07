# Melee combat audit (Attack 0, Strength 2, Defence 1, Constitution 3) — fourth skill pass, revision 950

Audit stage only: no gameplay code was changed. Everything below was checked against the RuneScape Wiki (RS3), the paired read-only 950 cache (`<project>\cache`, name dumps under `dumps/`), the worktree source (`temp/skills4/wt/melee`, baseline `c1c2df5`) and the prior pass reports under `protocol-analysis/`. Engine damage/HP units are one tenth of displayed RS3 life points throughout ("engine HP"; the client shows `engine × 10`, see `protocol-analysis/basic-melee-950.md`).

Cache era evidence: `dumps/items.txt` / `dumps/npcs.txt` contain Vorkath (Dec 2024), Sanctum of Rebirth (Nakatra, Vermyx, Kezalam; July 2024), Roar of Awakening, Gloomfire bow, all Necromancy gear. The cache is therefore later than the 4 March 2024 combat patch (damage potential, 20–100 % auto-attack range) and earlier than the March 2026 "Combat Style Modernisation" that removed auto-attacks. Auto-attack rules of the 2024–2025 game are the target; the March-2026 basic-attack/global-cooldown rules and the 2026 logarithmic level bonus are NOT applicable and must not be implemented.

## 0. Sources

Wiki pages (fetched with `s4_wiki melee`, cached under `temp/skills4/wiki/melee/`):

| Page | Used for |
| --- | --- |
| `Experience` (§Combat experience) | 50 XP per 1,000 LP, Constitution 25 % of the kill total, 75 % split equally among the selected skills, awarded on kill by damage share |
| `Combat` (§Combat training) | Combat XP settings |
| `Attack`, `Strength`, `Defence`, `Constitution` (§Gaining experience / §Training) | XP only on kill; Constitution = experience × 0.33 truncated to a tenth; XP checkbox semantics; Constitution level starts at 10 |
| `Settings` (patch 18 July 2016) | Individual Attack/Strength/Defence toggles, cannot deselect all |
| `Hit chance` | `H = Aff × a / d`, `f(x) = x³/1250 + 4x + 40`, weapon bonus `2.5 f(t)`, equipment (hybrid) penalty 1.5×/0.8×, armour rating `d = armour + f(Def)`, damage potential (1 %–100 % scaling, miss below 1 %), affinity defaults 90/70/60/50, cap 100 % |
| `Affinity` | affinity definitions |
| `Combat Stats` (§Formulae) | Loadout damage = weapon + skill bonus + strength bonus; per-speed/hand coefficients 2.5/3.125/3.75, 1.25/1.5625/1.875, 3.75/4.6875/5.625; H (1/0.5/1.5) and S (1/1.2/1.5) multipliers; hybrid nerf `−(1.5A + 0.8B)` |
| `Equipment tier` (§Formulae) | weapon accuracy `⌊t³/500+10t+100⌋`, weapon damage 9.6/12.25/14.9 (mh), 4.8/6.125/7.45 (oh), 14.4/18.375/22.35 (2h), armour value per slot, armour life points 10t/15t/15t/5t/5t and `35(t−69)` shields (t ≥ 70), 2-tier penalty on med helms/chainbodies/sq shields |
| `Ability damage` | confirms the 2.5 × level scaling was the rule until 2 March 2026 (not used otherwise) |
| `Auto-attack` (oldid 36881722, 26 Nov 2025) | auto-attacks deal 20–100 % of the hand's Loadout damage; slower weapons get larger bonuses; both hands attack when dual wielding |
| `Auto-attack` (current) | 4 March 2024 patch: 0–100 % → 20–100 %; removed 2 March 2026 (post-dates this cache) |
| `Attack rate` (oldid 36444256, 20 Jun 2024) | 4 ticks claws/daggers/defenders/maces/scimitars/whips; 5 hastae/hatchets/longswords/rapiers/swords/Saradomin sword; 6 battleaxes/halberds/mauls/pickaxes/warhammers/spears/2h swords |
| `Legacy Mode` (oldid 36565122, 30 Oct 2024) | Legacy auto-attacks: max 230 % of weapon damage (2.1→2.3 patch), min 33 % of max in PvM (0 %→33 % patch); main/off-hand separated |
| `Attack range` | melee range 1 incl. diagonals; halberd-type range 2, hits over small obstacles |
| `Weapon/Melee weapons` (oldid 36925015, 28 Jan 2026) | weapon types, speeds, attack types, handedness, metal availability table (dagger/sword/scimitar/mace/longsword … per metal incl. the "<Metal> off hand <type>" naming) |
| `Off-hand weapons`, `Dual wielding` | off-hand semantics |
| `Rune off hand scimitar`, `Bronze off hand dagger`, `Rune defender` | off-hand infobox damage 240.0 / 24.0 / 120.0 = half the cache 641 figure (§3) |
| `Pickaxes`, `Hatchets` | pickaxes "not useful as weapons … same speed and damage as barehanded"; hatchets wieldable by Attack level with half damage |
| `Armour`, `Armour/Melee armour` | armour sets by level band |
| `Life points` | 100 LP per Constitution level |
| `Combat level` | `(1.3·max(A+S, 2M, 2R, 2N) + D + C + ⌊P/2⌋ + ⌊Summ/2⌋)/4` |
| `Template:Infobox Monster/doc`, `Module:Infobox Monster` | `experience` defaults to `⌊10·LP/20⌋/10` (`standard_hp_to_xp_mod = 20`), Constitution = `⌊xp·3.3⌋/10` |
| Monster pages: `Chicken`, `Goblin`, `Cow`, `Giant rat`, `Man`, `Hill giant`, `Giant spider`, `Minotaur`, `Hobgoblin`, `Skeleton`, `Rock crab`, `Moss giant`, `Ice warrior`, `Ice giant`, `Ghoul`, `Ankou`, `Cyclops`, `Fire giant`, `Hellhound`, `Abyssal demon`, `Greater demon`, `Lesser demon`, `TzHaar-Xil`, `Flesh Crawler`, `Troll chucker` | LP, XP, armour, defence, max hit, weakness (§3, §B16) |
| Item pages: `Rune scimitar`, `Bronze dagger`, `Bronze mace`, `Elder rune longsword`, `Elder rune 2h sword + 5`, `Bane 2h sword`, `Iron dagger + 1`, `Abyssal whip`, `Granite maul`, `Rune full helm`, `Bronze full helm`, `Black full helm`, `Rune armoured boots`, `Rune gauntlets`, `Rune kiteshield`, `Dragon kiteshield`, `Dragon platebody`, `Bandos chestplate`, `Torva platebody` | infobox bonuses cross-checked against cache parameters (all match, §3) |
| `Free-to-play melee training`, `Pay-to-play melee training` | suggested monsters per level band (§E) |

Cache probes (sources under `temp/skills4/out/melee-probe-src/`, outputs under `temp/skills4/out/melee-probe-out/`): `MeleeProbe.java` (every wearable melee-class item with combat params, weapon structs, sample NPC params; SHA-256 of raw definition bytes, item index 19 `id>>>8`/`id&255`, struct index 22 `id>>>5`/`id&31`), `NpcProbe.java`, `TierProbe.java`. Outputs: `melee-weapons.tsv` (2,959 rows), `melee-armour.tsv`, `weapon-structs.tsv` (17 structs with hashes), `sample-npcs.txt`, `tiers.tsv`. Commands: `s4_compile melee` (exit 0), `s4_probe melee <src> <Main> C:\...\melee-probe-out`. The base-id tables in §3 were derived from those TSVs joined with the `lent; base=<id>` annotations of `dumps/items.txt` (lent/cert template ids excluded).

## 1. Current implementation inventory (what exists today)

Files: `game/com/rs/game/player/client/Native950MeleeCombat.java` (434 lines), `Native950MeleeEquipment.java`, `Native950MeleeReach.java`, `Native950CombatStyles.java`, `Native950CombatExperience.java`, `Native950CombatAnimations.java`, `Native950EquipmentTypes.java`, `Native950EquipmentAnimations.java`, `Native950EquipmentActions.java`, `Native950NpcCombatCatalog.java`, `Native950NpcCombatProfile.java`, `Native950NpcCombatAnimations.java`; original formula/data classes `content/com/rs/game/player/combat/rs2/Rs2CombatFormula.java`, `ClassicBonuses.java`, `RS2BonusDatabase.java` (2009scape table `Valthyron952/data/rs2_combat/items_2009scape.json`), `ClassicItemBonusResolver.java`, `Rs2ValthyronCacheBonuses.java` (all rating divisors 10.0); `game/com/rs/game/player/CombatDefinitions.java` (`giveXp` lines 899–935, XP-split arrays), `Skills.java` (`addXp` with the account curve; `clientCombatLevel` = cache script 1432; Constitution starts at level 10 / 1,155 XP), `Player.getMaxHitpoints()` = `(Constitution level − reduction) × 10 + equipment.getEquipmentHpIncrease()`.

Loop (`Native950MeleeCombat`): single-target PvE, world-thread phases `beforeMovement`/`afterMovement`; constants LEASH 16, APPROACH_TIMEOUT 25, PLAYER_RESPAWN_TICKS 6, respawn tile 3217,3258,0; NPC admission through `Native950NpcCombatCatalog` (identity-safe id, 950 Attack option, authored `combatDefs.json`/`npcstats.json` row, MELEE style, cache param 14 speed / 29 accuracy / 2865 armour rounded ÷10, verified animations); refusal strings; no target stealing; auto-retaliate gate `CombatDefinitions.isAutoRetaliate()` (default true, not persisted); NPC death → `Native950Loot.createDeathDrops` for `getMostDamageReceivedSourcePlayer()`, Slayer/Dungeoneering hooks; player death → lock 6 ticks, recover at Lumbridge with items.

Player loadout — two paths:

| Path | Trigger | Accuracy bonus | Strength bonus | Defence bonus | Speed | Animations | Off-hand melee weapon |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Classic (`Native950MeleeCombat.loadout`) | weapon id ∈ {−1, 1277 Bronze sword, 1291 Bronze longsword, 1321 Bronze scimitar} (`Native950CombatAnimations.supportsWeapon`) | 2009scape classic table by item name (stab/slash/crush per weapon); kit aliases 1173 "Bronze square shield"→"Bronze sq shield", 1139 | classic `strBonus` | classic crush defence sum | 4 ticks (unarmed/sword/scimitar), 5 (longsword) hard-coded | 422/425 unarmed, 37378 sword, 37385 longsword+scimitar, block 18292, death 836 | refused ("Off-hand weapons are not supported by this melee style yet.") |
| Generic (`Native950CombatStyles.loadout`) | every other weapon with a 950 equipment type, weapon struct 686 and sequences | `4 + tier` where tier = item param 23, else the Attack requirement (1–120) | `4 + tier` | Σ classic `crushDef` by name when the 2009scape table has the name, else `ClassicItemBonusResolver.armourFromTier(slot,type,0,DefenceReq)`.crushDef; only items with a Defence requirement count | item param 14 clamped 2..10 (default 4) | struct 686 → 2914 attack, 2917 block (default 425) | ignored (no second hit, no bonus) |

Rolls (`afterMovement` lines 236–245): RS2 late-era formula — attack roll `effectiveLevel(Attack, prayer 0, stance +3) × (bonus + 64)` vs NPC defence roll `(authored Defence level + 9) × (round(param 2865/10) + 64)`, `hitChance` = RS2 piecewise curve (`Rs2CombatFormula.hitChance`); max hit `⌊0.5 + effectiveStrength × (strBonus + 64) / 640⌋` old-HP × 10 engine (`scaleDamageForValthyron`); uniform roll 0..max. Attack skill for accuracy, Strength for damage (Ranged/Magic/Necromancy profiles branch off through `Native950CombatStyles.Profile`). Reach: `Native950MeleeReach.canReach` — a shared unobstructed **cardinal** edge between footprints (no diagonal, no range-2); `playerReach` uses `rangedReach` only when `profile.range > 1`, which melee profiles never set (`style==MELEE ? 1 : …`).

XP (`Native950CombatExperience.awardMelee`/`award`, per damaging hit, damage capped to remaining HP): `CombatDefinitions.giveXp(target, damage/2.5, damage/7.5)` → Constitution `damage/7.5`, and `damage/2.5` divided equally among the selected `meleeCombatExperienceGain` flags (default all three true → each `damage/7.5`). `giveXp` picks the melee branch when the weapon has param 2825 or the slot is empty (`Combat.ALL_TYPE`); with no melee skill selected only the Constitution award is paid. `Skills.addXp` then applies the account rate — outside this skill's scope. The XP-split flags and auto-retaliate live in the transient `CombatDefinitions`; the native save (`Native950SkillProgress` versions 1–4, `Native950PlayerBinder`) does not persist them and there is no bound settings UI, so every login is "Attack+Strength+Defence, auto-retaliate on".

Requirements: `Native950EquipmentTypes.requirements` reads the six STAT/level pairs 749/750…759/760; `Native950EquipmentActions.equip` checks stored XP against each skill's curve (`missingRequirementsFromXp`) and enforces the two-hand/off-hand slot conflict symmetrically; `Native950CombatStyles.loadout` re-checks with `getLevelForXp` on every swing.

Pins: `Native950CombatAnimations.PINS` (sequences 422, 425, 836, 5387–5389, 6182–6184, 37378, 37385, 18292; items 1277, 1291, 1321; structs 14922–14924), `Native950MeleeEquipment` (items 1173, 1139), `npc-combat-animations-950.properties`. Verified by `Native950CachePreflight` lines 39–41.

Tests/acceptance: `tests/modern947/Native950MeleeCombatTest.java` (26 deterministic tests: cadence, misses, approach, ownership, death/respawn, leash, retaliation gate, reward capping, loot owner), `Native950CombatExperienceTest.java` (8 tests; the first three assert the current `damage/2.5`, `damage/7.5` ratios × rate), `Native950MeleeAcceptance` (real cache/collision fixture, chicken/goblin/man/cow/giant rat lifecycles, banker kit 1277/1173/1139), `Native950CombatStylesAcceptance` (69 checks; weapon profile rows {841,9174,1381,58486,55502,45445}, ammo/rune costs, thrown depletion). Dev commands: `;;nxt combat` (teleports beside an admitted creature via `trainingTile()`), `;;nxt status` (fighter counters), `;;nxt level <skill> <level>`.

Prior reports agreeing with this inventory: `protocol-analysis/basic-melee-950.md` (4 weapons, classic table, engine ×10), `combat-xp-950.md` (`/2.5`, `/7.5` per hit), `melee-equipment-kit-950.md` (1173/1139 aliases), `skills-secondpass-combat.md`, `skills-thirdpass-combat.md` ("conservative classic formula", thrown weapons), `generic-npc-combat-950.md` (NPC 29/2865 adapters, authored HP/levels).

## 2. Retail reference (wiki) — the target mechanics

Level bonus `f(x) = x³/1250 + 4x + 40` (Hit chance §Accuracy, §Armour rating). Weapon accuracy `⌊t³/500 + 10t + 100⌋ = ⌊2.5 f(t)⌋` (Equipment tier §Weapon accuracy).

**Accuracy** `a = ⌊f(Attack level incl. boosts)⌋ + weapon accuracy − hybrid penalty`, hybrid penalty = 1.5 × Σ armour of ranged-class pieces + 0.8 × Σ armour of magic/necromancy-class pieces in helm/torso/legs/feet/hands/off-hand (Hit chance §Equipment penalty; Combat Stats §Accuracy). Unarmed: weapon accuracy 0 (`f(99) = 1212` example).

**Armour rating (target NPC)** `d = ⌊NPC armour + f(NPC Defence level)⌋` (Hit chance §Armour rating; abyssal demon 1,608 + f(70) = 2,202).

**Affinity** (Hit chance §Monster affinity): 90 when the attack type equals the target's explicit weakness (stab/slash/crush), 70 when the target is weak to the melee class but not that specific type, 60 neutral, 50 when the target's class is strong against melee; some NPCs carry custom values.

**Hit chance** `H = Aff × a / d` (percent), capped at 100 %. PvM since 4 March 2024: "damage potential" — damage is scaled by `H` when 1 % ≤ H < 100 %, and every attack misses below 1 % (no roll-to-hit).

**Loadout damage per hand** (Combat Stats §Damage, Equipment tier §Weapon damage): `Weapon + SkillBonus + StrengthBonus`.
- Weapon: main-hand ⌊9.6t⌋ (fastest, 4 ticks), ⌊12.25t⌋ (fast, 5), ⌊14.9t⌋ (average, 6); off-hand ⌊4.8t⌋/⌊6.125t⌋/⌊7.45t⌋; two-hand ⌊14.4t⌋/⌊18.375t⌋/⌊22.35t⌋. The cache stores these numbers to a tenth (×10) in item param 641 for main-hand and two-hand weapons (bronze longsword 613 = 12.25 × 5 → 61.3, so the cache rounds rather than floors — the cache figure is the retail figure); off-hand weapons and defenders store the main-hand number and the client halves it (rune off hand scimitar 4800 → wiki 240.0; bronze off hand dagger 480 → 24.0; rune defender 2400 → 120.0).
- SkillBonus from Strength level L (incl. boosts): main-hand 2.5L / 3.125L / 3.75L (fastest/fast/average); off-hand 1.25L / 1.5625L / 1.875L; two-hand 3.75L / 4.6875L / 5.625L.
- StrengthBonus: Σ equipment strength bonus (armour/jewellery param 641/10, e.g. Bandos chestplate 26.2) × H (main 1, off-hand 0.5, two-hand 1.5) × S (fastest 1, fast 1.2, average 1.5).

**Auto-attack hit**: uniform 20 %–100 % of that hand's Loadout damage (Auto-attack, 4 March 2024), then the damage-potential scaling; each hand attacks on its own timer when dual wielding (off-hand damage separated). Legacy Combat Mode (no abilities — the closest retail analogue of this server): max = 230 % of Loadout damage, minimum 33 % of that max in PvM (Legacy Mode §Combat, patches 2.1→2.3 and 0 %→33 %).

**Speed**: weapon attack rate in ticks (4/5/6, Attack rate table) = item param 14. **Range**: melee 1 including diagonals; halberd-type 2 (Attack range) = item param 13.

**Combat XP** (Experience §Combat experience, Constitution §Training, Attack/Strength/Defence §Combat): awarded when the enemy dies, by the percentage of its life points the player removed; total "combat experience" = LP / 20 (50 per 1,000 LP; every sampled monster's `experience` equals LP/20: goblin (11) 1,750 → 87.5, goblin (2) 550 → 27.5, chicken 250 → 12.5, man 100 → 5, giant rat (7) 1,450 → 72.5, hill giant 4,500 → 225, cyclops (57) 4,100 → 205, abyssal demon 8,500 → 425, rock crab 8,400 → 420, fire giant 6,700 → 335, hellhound 3,300 → 165, greater demon 6,000 → 300, TzHaar-Xil 3,100 → 155). That amount is split equally among the selected skills (Attack, Strength, Defence in any non-empty combination); Constitution additionally receives `⌊experience × 3.3⌋ / 10` (≈ 25 % of the grand total — the Experience page's "25 %/75 %" wording and the Constitution page's "× 0.33" are the same rule). Combat level: `Skills.clientCombatLevel` (script 1432) already matches the wiki formula.

**Life points**: 100 × Constitution level (engine 10 × level; level starts at 10) plus armour LP bonus: tank armour head 10t, body 15t, legs 15t, hands 5t, feet 5t; shields 35(t − 69) for t ≥ 70; power armour none unless explicit (Torva 1,125/750) (Equipment tier §Armour life points bonus; infoboxes: bronze full helm 50, black full helm 250, rune boots/gauntlets 250, rune kiteshield 0, dragon platebody none).

## 3. Cache evidence (revision 950)

### 3.1 Item parameters (probe over ids 0–63740; 15,298 wearable definitions, 8,428 with a combat parameter)

| Param | Meaning | Evidence |
| --- | --- | --- |
| 2825 / 2826 / 2827 | melee / ranged / magic **weapon** class | `ItemDefinitions.isMeleeTypeWeapon` etc.; 2,959 wearable melee weapons in slots 3/5 |
| 2821 / 2822 / 2823 | melee / ranged / magic **armour** class (hybrid pieces carry none) | 1,931 / 955 / 945 wearable pieces; 4,597 class-less (jewellery, capes, hybrid) |
| 14 | attack speed in ticks (4/5/6); absent on 193 melee rows (pickaxes, cosmetics) — client default 4 | rune scimitar 4, bronze longsword 5, warhammer/2h 6, Saradomin sword 5 |
| 13 | attack range (2 on 99 halberd-type rows: bronze–dragon/crystal halberds, noxious scythe, Dragon Rider lance; Zaros godsword/Ek-ZekKil 1; Sunspear 0) | `Death guard` 13=6 for comparison |
| 3267 | melee weapon accuracy (wiki value) | bronze 150 (=f(5)), iron 202, steel 316, black/white 381, mithril 454, adamant 628, rune 850, dragon/obsidian/orikalkum 1132, necronium/whip/barrows/crystal 1486, bane/godswords 1694, elder rune/chaotic/terrasaur 1924, drygore/noxious/lance 2458, masterwork 3100, primal 3031; bronze hatchet 110; pickaxes 0 |
| 641 | damage ×10 (weapon damage for weapons; strength bonus for armour/jewellery) | rune scimitar 4800 (480.0), bronze longsword 613, rune 2h 11175 (22.35×50), bane 2h 16763 (tier 75), elder rune 2h 17880 (tier 80), Bandos chestplate 262 (26.2), fire cape 262, warrior ring 225, berserker helm 112; pickaxes 0 |
| 2870 | armour ×10 | rune full helm 1700 (170 = 0.2 f(50)), rune platebody 1955, platelegs 1870, kiteshield 1700, gauntlets/boots 425, bronze full helm 300 (tier 5), rune defender 850 (85), Bandos chestplate 2987, Torva platebody 3896, dragon platebody 2260 |
| 1326 | explicit life-point bonus (638 items; shields ≥ 70 and power armour) | necronium kiteshield 35, bane sq shield 210, primal kiteshield 1050, Torva platebody 1125, Torva helm 750, Torva gloves/boots 375; absent on tank armour (bronze/rune full helm) whose LP is the tier formula |
| 4596 | equipment tier on smithable metal armour (952 items) | bronze 5, iron+1 11, rune 50, necronium kiteshield 70, bane sq shield 75, elder rune +5 85; absent on weapons and legacy armour (black full helm, Bandos, dragon) |
| 23 | explicit tier on a few items (defenders 50 …) | rune defender 23 = 50; absent on ordinary metal weapons |
| 2946 | prayer bonus | bronze mace 1, steel mace 2, amulet of glory 2, fire cape 2 (Prayer's scope) |
| 2853 (item-level, 58 items) | attack-type override: 5 stab, 6 slash, 7 crush | Saradomin sword 7 (crush), TzHaar-Ket-Om 7 |
| 686 | weapon struct | 17 structs, table below |
| 749..760 | STAT/level requirement pairs (0 Attack, 1 Defence, 2 Strength, 5 Prayer, 14 Mining, 16 Agility, 18 Slayer) | 2,190 melee weapons Attack-only; 357 none (bronze hasta, bone dagger …); 116 Mining (pickaxes); 59 Strength (mauls, TzHaar-Ket-Om 60, Ek-ZekKil 95, primal maul 99); 37 Attack+Strength (granite maul/mace 55/55, Dharok/Torag 70/70); 19 Attack+Defence (defenders); 17 Attack+Prayer (white weapons 25/25); 24 Attack+Agility (crystal 70/50); 24 Attack+Dungeoneering; Slayer (leaf-bladed 50/55, abyssal vine whip 75/80) |
| 2866 / 2867 / 2868 | per-piece style bonus vs melee/ranged/magic (melee armour 60/50/70, leather 70/60/50, anti-dragon shield 60/60/60) | defensive affinity only (NPC retaliation, out of scope) |
| 4332 / 4333 / 4334 | special attack adrenaline cost ×10 / name / description | dragon scimitar 250 "Draconic Slash", whip 500, Saradomin sword 1000 — out of scope |
| 1324 / 3382 / 3383 / 7805 / 7807 | degradable flag / broken id / charges / upgrade level / next upgrade id | elder rune longsword 180,000 charges; smithed +1..+5 triplets |
| `lendTemplateId` (definition field) | lent copy of another item | 45405–45421 "Bronze …" (lent; base 1205/1277/1321/1291/1422/1337/1375/3095/1307), 45841 … (iron), 44846 … (adamant +0 copies of 45495 …), 45422–45431 (bronze armour), 13765/13777/13476/13474/13780/13473/13471/13764/13778 (rune weapons, lent copies of 45522 …). Lent rows carry option "Discard" instead of "drop" and must not be pinned as base weapons |

Weapon structs (index 22; SHA-256 in `weapon-structs.tsv`): 2914 attack sequence, 2917 block, 2853 attack type, 2954/2955 normal/combat BAS.

| Struct | Family (from item names) | 2914 | 2917 | 2853 | rows |
| --- | --- | --- | --- | --- | --- |
| 14921 | daggers (incl. Blade of Nymora, keris, bone dagger, crystal dagger) | 37374 | 18292 | 5 stab | 284 |
| 14922 | swords, rapiers, hastae, defenders, brackish blade, leaf-bladed sword, Toktz-xil-ak, khopesh | 37378 | 18292 | 5 stab | 366 |
| 14923 | longswords (+ Excalibur, chaotic/drygore/Vesta's longsword) | 37385 | 18292 | 6 slash | 472 |
| 14924 | scimitars | 37385 | 18292 | 6 slash | 87 |
| 14925 | maces, flails (Verac's), granite mace, TzHaar-Ket-Em, drygore mace | 37367 | 18292 | 7 crush | 286 |
| 14926 | warhammers (+ Statius's) | 37367 | 18292 | 7 crush | 178 |
| 14927 | hatchets | 37380 | 18292 | 6 slash | 70 |
| 14928 | pickaxes (no speed, 0 accuracy, 0 damage) | 37385 | 18292 | 7 crush | 149 |
| 14929 | battleaxes | 37380 | 18292 | 6 slash | 158 |
| 14930 | two-handed swords, godswords, Saradomin sword, Dharok's greataxe, Ek-ZekKil, Zaros godsword, masterwork 2h | 37372 | 18293 | 6 slash | 283 |
| 14931 | spears (incl. Guthan's, Zamorakian, Sunspear melee) | 37379 | 18298 | 5 stab | 199 |
| 14932 | halberds, noxious scythe, Dragon Rider lance | 37373 | 18294 | 6 slash | 82 |
| 14933 | mauls (granite, chaotic, Torag's hammer, TzHaar-Ket-Om, terrasaur, primal) | 37369 | 18294 | 7 crush | 185 |
| 14934 | claws (incl. dragon claw 14484/25555 with a "Wear" option, ripper claw) | 37381 | 18292 | 6 slash | 113 |
| 14935 | whips (abyssal, vine, lava, scourge) | 37371 | 18299 | 6 slash | 33 |
| 14937 / 14938 | melee-flagged staff-likes (2853 = 1, 8 rows) — refuse | 18321 / 18269 | | | 8 |
| −1 | six rows without a struct (refuse) | | | | 6 |

### 3.2 Ordinary metal weapon families — base ids (lent/cert copies excluded)

Rows come from `melee-weapons.tsv` filtered to `lendTemplateId = −1`, `certTemplateId = −1`, a Wield option and no `lent; base=` annotation in `dumps/items.txt`. Bronze, iron, black, white and dragon keep their classic ids (the 454xx "post-rework" bronze/iron ids are lent copies). Steel, mithril, adamant and rune weapons have new post-rework base ids; their old ids (1333 Rune scimitar, 1319 Rune 2h sword, …) are Convert-only and not equipment. Off-hands for bronze–dragon are named "<Metal> off hand <type>" / "Off-hand dragon <type>" (256xx–259xx, 257xx for dragon); steel–rune off-hands are the post-rework ids. "+N" columns list the smithed upgrade ids (same stats family, tier +N; e.g. iron +1 = tier 11, rune +3 = tier 53, elder rune +5 = tier 85 — stats read from the cache, not from the metal). Attack requirement in parentheses; every row: speed 4 daggers/swords/scimitars/maces/claws/defenders, 5 longswords/hastae/hatchets, 6 warhammers/battleaxes/2h/halberds/spears; accuracy per metal as in §3.1; damage 641 = 9.6t/12.25t/14.9t (×10) main, ×1.5 two-hand, off-hand stores the main-hand number.

| Metal (Att) | dagger mh/oh | sword mh/oh | scimitar mh/oh | longsword mh/oh | mace mh/oh | warhammer mh/oh | battleaxe mh/oh | claws mh/oh | 2h sword | halberd (range 2) | spear | hasta | defender (Att+Def) | hatchet |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Bronze (1; stats tier 5) | 1205 (also 33533) / 25692 | 1277 / 25710 | 1321 / 25743 | 1291 / 25725 | 1422 / 25674 | 1337 / 25779 | 1375 / 25761 | 3095 / 25933 | 1307 | 3190 | 1237 | 11367 (no req, dmg 123 = tier 1) | 8844 | 1351 (acc 110, dmg 300) |
| Iron (10; +1: 45842…) | 1203 / 25694 | 1279 / 25712 | 1323 / 25745 | 1293 / 25727 | 1420 / 25676 | 1335 / 25781 | 1363 / 25763 | 3096 / 25935 | 1309 | 3192 | 1239 | 11369 | 8845 | 1349 |
| Steel (20; +1: 46953…) | 45441 / 45442 | 45445 / 45446 | 45447 / 45448 | 45449 / 45450 | 45443 / 45444 | 45451 / 45452 | 45453 / 45454 | 45455 / 45456 | 45457 | 3194 | 1241 | 11371 | 8846 | 1353 |
| Black (25) | 1217 / 25698 | 1283 (speed 5) / 25716 | 1327 / 25749 | 1297 / 25731 | 1426 / 25680 | 1341 / 25785 | 1367 / 25767 | — | 1313 | 3196 | 4580 | — | 8847 | 1361 |
| White (25 Att, 25 Pray) | 6591 | 6605 (speed 5) | 6611 | 6607 | 6601 | 6613 | 6589 | — | 6609 | 6599 | — | — | — | — |
| Mithril (30; +1/+2: 46097…) | 45468 / 45469 | 45472 / 45473 | 45474 / 45475 | 45476 / 45477 | 45470 / 45471 | 45478 / 45479 | 45480 / 45481 | 45482 / 45483 | 45484 | 3198 | 1243 | 11373 | 8848 | 1355 |
| Adamant (40; +1/+2: 44847…) | 45495 / 45496 | 45499 / 45500 | 45501 / 45502 | 45503 / 45504 | 45497 / 45498 | 44926 / 44936 | 45507 / 45508 | 45509 / 45510 | 45511 | 3200 | 1245 | 11375 | 8849 | 1357 |
| Rune (50; +1..+3: 46669…) | 45522 / 45523 | 45526 / 45527 | 45528 / 45529 | 45530 / 45531 | 45524 / 45525 | 45532 / 45533 | 45534 / 45535 | 45536 / 45537 | 45538 | 3202 | 1247 | 11377 | 8850 | 1359 |
| Dragon (60) | 1215 / 25707 | — | 4587 / 25758 | 1305 / 25740 | 1434 / 25689 | 29534 / 29537 | 1377 / 25776 | 14484 / 25555 (claw) | 7158 | 3204 | 1249 | 31377 | 20072 | 6739 |
| Orikalkum (60; +1..+3) | — | — | — | — | — | 46539 / 46552 | — | — | — | — | — | — | — | 58073 |
| Necronium (70; +1..+4) | — | — | — | — | — | — | 46294 & 46296 / 46320 & 46322 | — | — | — | — | — | — | 58075 |
| Bane (80; stats tier 75; +1..+4) | — | — | — | 45076 & 45078 / 45102 & 45104 | — | — | — | — | 45128 & 45130 | — | — | — | — | 58077 |
| Elder rune (90; stats tier 80; +1..+5) | — | — | — | 45549 & 45551 / 45580 & 45582 | — | — | — | — | 45611 & 45613 | — | — | — | — | 58079 |
| Primal (99; stats tier 99) | 16837 / 27994 | rapier 16955 / 27663 | — | 16403 & 20833 / 27913 | — | 17039 & 58157 & 58159 / 27685 & 58188 & 58190 | 15773 / 27935 | — | 16909 & 57404 & 57406 | — | 17143 | — | — | 16381 & 58081; maul 16425 (Str 99) |

Full "+N" id lists (probe output, copy into the TSV): iron +1 dagger 45842 / oh 45846, sword 45858/45862, scimitar 45866/45870, longsword 45874/45878, mace 45850/45854, warhammer 45882/45886, battleaxe 45890/45894, claws 45898/45902, 2h 45906; steel +1 46953/46957, 46969/46973, 46977/46981, 46985/46989, 46961/46965, 46993/46997, 47001/47005, 47009/47013, 2h 47017; mithril +1/+2 46097,46100 / 46104,46107; 46125,46128 / 46132,46135; 46139,46142 / 46146,46149; 46153,46156 / 46160,46163; 46111,46114 / 46118,46121; 46167,46170 / 46174,46177; 46181,46184 / 46188,46191; 46195,46198 / 46202,46205; 2h 46209,46212; adamant +1/+2 44847,44850 / 44855,44858; 44879,44882 / 44887,44890; 44895,44898 / 44903,44906; 44911,44914 / 44919,44922; 44863,44866 / 44871,44874; 44929,44932 / 44939,44942; 44947,44950 / 44955,44958; 44963,44966 / 44971,44974; 2h 44979,44982; rune +1..+3 46669,46672,46675 / 46679,46682,46685; 46709,46712,46715 / 46719,46722,46725; 46729,46732,46735 / 46739,46742,46745; 46749,46752,46755 / 46759,46762,46765; 46689,46692,46695 / 46699,46702,46705; 46769,46772,46775 / 46779,46782,46785; 46789,46792,46795 / 46799,46802,46805; 46809,46812,46815 / 46819,46822,46825; 2h 46829,46832,46835; orikalkum warhammer 46542,46545,46548 / 46555,46558,46561; necronium battleaxe 46299,46301,46304,46306,46309,46311,46314,46316 / 46325,46327,46330,46332,46335,46337,46340,46342; bane longsword 45081,45083,45086,45088,45091,45093,45096,45098 / 45107,45109,45112,45114,45117,45119,45122,45124; bane 2h 45133,45135,45138,45140,45143,45145,45148,45150; elder rune longsword 45554,45556,45559,45561,45564,45566,45569,45571,45574,45576 / 45585,45587,45590,45592,45595,45597,45600,45602,45605,45607; elder rune 2h 45616,45618,45621,45623,45626,45628,45631,45633,45636,45638; primal warhammer 58162…58184 / 58193…58215; primal 2h 57409…57431. Degradable metals (necronium, bane, elder rune, primal) have two identically named base rows per weapon (charge-tracking twins with identical combat params); both are wieldable and both must be pinned.

Pickaxes (struct 14928: bronze 1265, iron 1267, steel 45467, mithril 45494, adamant 22407/45521, rune 45548, orikalkum 46578, necronium 46372, bane 45154, elder rune 45642, primal 16315/57391, dragon 15259) carry no speed, 0 accuracy and 0 damage — the wiki confirms they hit like bare hands; treat a wielded pickaxe as unarmed with its own animations.

Common non-metal ordinary weapons (all base rows; id, requirements, accuracy, damage ×10, speed, range, struct/type): Abyssal whip 4151 (Att 70, 1486, 6720, 4, 14935 slash); Abyssal vine whip 21371 (Att 75 + Slayer 80, 1694, 7200); Lava whip 34150 (85, 2178, 8160); Abyssal scourge 52931 (92, 2577, 8832); Granite maul 4153 (Att 55 + Str 55, 983, 12293, 6, 2h, 14933 crush); Granite mace 14679 (55/55, 983, 5280, 4); Toktz-xil-ak 6523 (60, 1132, 7350, 5, 14922 stab), Toktz-xil-ek 6525 (4, 5760, 14921), TzHaar-Ket-Em 6527 (14925 crush), TzHaar-Ket-Om 6528 (Str 60, 2h, 13410, 6); Dragon claw 14484 / Off-hand dragon claw 25555 (60, 1132, 5760, 4; option "Wear"); Barrows: Dharok's greataxe 4718 (70/70, 1486, 15645, 6, 2h, 14930), Guthan's warspear 4726 (70, 14931), Torag's hammer 4747 (70/70, 14933), Verac's flail 4755 (70, 14925 crush); godswords 11694 Armadyl, 11696 Bandos, 11698 Saradomin, 11700 Zamorak (75, 1694, 16763, 6, 2h); Saradomin sword 11730 (75, 1694, 13781, **speed 5**, 2h, item 2853 = 7 crush); Zamorakian spear 11716 (75, 2h, 14931); Leaf-bladed sword 13290 (Att 50 + Slayer 55, 850, 6125, 5); Bone dagger 8872 (no req, 257, 1440); Brackish blade 20671 (60, 1132, 7350, 5); Keris 10581 (50, 850, 4800); Excalibur 35 (30, 454, 3675, 5); Crystal dagger 32222 / Crystal halberd 32219 (Att 70 + Agility 50, 1486, 6720 / 15645, range 2); Chaotic rapier 18349 / longsword 18351 / maul 18353 (80, 1924, 9800 / 9800 / 17880); Gravite rapier 18365 / 2h 18369 (55, 983, 6738 / 12293); Drygore rapier 26579 / off-hand 26583 / longsword 26587 / mace 26595 (90, 2458, 11025 / 11025 / 11025 / 8640); Noxious scythe 31725 (90, 2458, 20115, 6, range 2); Dragon Rider lance 37070 (85, 2458, 17880, range 2); Blade of Nymora 37090 (85, 2458, 7680, 4); Khopesh of the Kharidian 40312 (82, 2023, 7872); Zaros godsword 37640 (92, 2577, 20562, range 1); Ek-ZekKil 52511 (Str 95, 2765, 21233); Masterwork 2h sword 57462 (99, 3100, 22350); Terrasaur maul 48007 (Str 80, 1924, 17880); Vesta's longsword 13899 / Statius's warhammer 13902 (78, 1829, 9555 / 11622); Sunspear (melee) 37263 (78, 2h, 14931); Off-hand ripper claw 36008 (85, 2178, 8160); Kalphite defender 36160 (90/90, 2458, 4320); hatchets bronze 1351 (acc 110, dmg 300) … rune 1359 (850, 3063), dragon 6739 (1132, 3675), orikalkum 58073, necronium 58075, bane 58077, elder rune 58079 — hatchets are wielded by Attack level and store roughly half the longsword damage, as the wiki states.

Off-hand melee rows in the cache (slot 5): 802, of which 591 named off-hands; two-handed rows (equipType 5, `hide1 = 5` in the probe): 780.

### 3.3 Melee armour — base ids (lent copies excluded)

`melee-armour.tsv` filtered like §3.2 (Wear option). Defence requirement per metal as shown; 2870 = armour ×10; 641 = strength bonus ×10 (power armour only); 1326 = explicit LP. Post-rework bronze/iron gauntlets exist twice (12985 & 45431, 12988 & 45945 …) with identical params.

| Metal (Def) | full helm | med helm | platebody | chainbody | platelegs | plateskirt | kiteshield | sq shield | gauntlets | armoured boots | 2870 (helm/body/legs/shield/hands) |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Bronze (1) | 1155 | 1139 | 1117 | 1103 | 1075 | 1087 | 1189 | 1173 (kit alias) | 12985, 45431 (no req) | 4119 | 300/345/330/300/75 |
| Iron (10; +1 45910…) | 1153 | 1137 | 1115 | 1101 | 1067 | 1081 | 1191 | — | 12988, 45945 | 4121 | 404/464/444/404/101 |
| Steel (20; +1 47021…) | 45458 | 45459 | 45462 | 45463 | 45460 | 45461 | 45465 | — | 12991, 47056 | 45466 | 632/726/695/632/158 |
| Black (25) | 1165 (helm 1151) | — | 1125 | 1107 | 1077 | 1089 | 1195 | — | 12994 | 4125 (boots) | 762/876/838/762/190 |
| White (25 Def, 25 Pray) | 6623 (helm 6621) | — | 6617 | 6615 | 6625 | 6627 | 6633 | — | 6629 | 6619 | 762/876/838/762/190 |
| Mithril (30; +1/+2 46216…) | 45485 | 45486 | 45489 | 45490 | 45487 | 45488 | 45492 | — | 12997, 46278 | 45493 | 908/1044/998/908/227 |
| Adamant (40; +1/+2 44987…) | 45512 | 45513 | 45516 | 45517 | 45514 | 45515 | 45519 | — | 13000, 45058 | 45520 | 1256/1444/1381/1256/314 |
| Rune (50; +1..+3 46839…) | 45539 | 45540 | 45543 | 45544 | 45541 | 45542 | 45546 | — | 13003, 46929 | 45547 | 1700/1955/1870/1700/425 |
| Dragon (60; power, 641 150/225/187/93) | 11335 (helm 1149) | — | 14479 | 3140 | 4087 | 4585 | — | — | 13006 | 11732 (boots) | 1966/2260/2162/–/491 |
| Orikalkum (60; +1..+3) | 46591 | — | 46617 | — | 46604 | — | 46630 | — | 46656 | 46643 | 2264/2603/2490/2264/566 |
| Necronium (70; +1..+4; twins) | 46383 & 46385 | — | 46435 & 46437 | — | 46409 & 46411 | — | 46461 & 46463 (LP 35) | — | 46513 & 46515 | 46487 & 46489 | 2972/3417/3269/2972/743 |
| Bane (80; +1..+4; twins) | 45165 & 45167 | — | 45217 & 45219 | — | 45191 & 45193 | — | — | 45243 & 45245 (LP 210) | 45295 & 45297 | 45269 & 45271 | 3388/3896/3726/3388/847 |
| Elder rune (90; +1..+5; twins) | 45655 & 45657 | — | 45717 & 45719 | — | 45686 & 45688 | — | — | — | 45810 & 45812 | 45779 & 45781 | 3848/4425/4232/–/962 |
| Primal (99) | 16711, 20824, 57265, 57267 | — | 17259, 20822, 57327, 57329 | 16733 | 16689, 20823, 57358, 57360 | 16667 | 17361, 57296, 57298 (LP 1050) | — | 16293, 20825, 57234, 57236 | 57203, 57205 (boots 16359, 20826) | 6062/6971/6668/6062/1515 |

Power/other pieces (base rows): Bandos chestplate 11724 (Def 70, 2987, str 262), tassets 11726 (2857, 218), helmet 25022 (2598, 175), boots 11728 / gloves 25025 (649, 109); Torva full helm 20135/20137 (Def 80 + Con 80, 3388, str 200, LP 750), platebody 20139/20141 (3896, 300, 1125), platelegs 20143/20145 (3726, 250, 1125), gloves 24977/24978/25060 and boots 24983/24984/25064 (847, 125, 375); Dharok's helm 4716 / platebody 4720 / platelegs 4722 (Def 70, 2972/3417/3269, no str); Fighter torso 10551 (Def 40 + Str 50, 1955, 187); Berserker helm 3751 (Def 45, 1256, 112); Rock-shell helm 6128 (50, 1464, 125); Granite body 10564 / helm 10589 / shield 3122 (Def 55 + Str 55, 2260/1966/1966); Malevolent cuirass 30008/30010 (90, 5009, 337); Superior tetsu body 26323 (85, 5009); Fremennik helm 3748 (30, 908); Fire cape 6570/10566 (cape, 255, str 262); Warrior ring 6735 (str 225).

### 3.4 NPC parameters (probe; authored rows from `Valthyron952/data/npcs/combatDefs.json` / `npcstats.json` remain the HP/level source)

| NPC | 14 speed | 26 style | 29 melee acc | 2865 armour | 641 (= wiki max melee hit ×10) | 2848 weakness | 2849–2852 | authored HP (engine) | wiki LP | authored Def | wiki Def | wiki armour |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Chicken 41/1017 | 3 | 1 melee | 10 | 110 | 150 (15) | 4 (fire) | 90/70/60/50 | 30 | 250 | 1 | 1 | 110 |
| Goblin 12353 (lvl 2) | 4 | 1 | 20 | 120 | 400 | 1 (air) | 90/70/60/50 | 50 | 550 | 8 | — (lvl-2 variant lists LP/XP only) | — |
| Cow 81 | 4 | 1 | 20 | 110 | 200 (20) | 3 (earth) | 90/70/60/50 | 150 | 1,000 | 3 | 1 | 110 |
| Giant rat 86 (lvl 7) | 4 | 1 | 50 | 150 | 1000 (100) | 3 | 90/70/60/50 | 53 | 1,450 | 10 | 5 | 150 |
| Hill giant 117 | 6 | 1 | 157 | 341 | 4500 (450) | 1 | 90/70/60/50 | 320 | 4,500 | 32 | 22 | 341 |
| Ice warrior 125 | 4 | 1 | 386 | 395 | — | 4 | 90/70/60/50 | 590 | 4,200 | 39 | 26 | 395 |
| Rock crab 1265 | 4 | 1 | 157 | 850 | — | 2 (water) | 90/70/60/50 | 255 | 8,400 | 51 | 50 | 850 |
| Abyssal demon 1615 | 4 | 1 | 1486 | 1608 | 6720 (672) | 6 (slash) | absent → defaults | 850 | 8,500 | 70 | 70 | 1608 |
| Skeleton 90 (lvl 15) | 4 | 1 | 213 | 213 | 440 (44) | 3 | absent | 55 | 550 | 38 | 11 | 213 |
| Wizard 13 / Dark wizard 172 | 4 | 3 magic | (3 = 234) | 234/381 | | 8 (arrows) | 90/70/60/50 | | | | | |
| Archer 27 | 6 | 2 ranged | (4 = 536) | 536 | | 6 (slash) | | | | | | |
| Lesser demon 82 | 4 | 3 magic | | 850 | | 9 (bolts) | absent | 500 | 5,000 | | 50 | 850 |

2848 enumerates the weakness type: 1 air, 2 water, 3 earth, 4 fire, 5 stab, 6 slash, 7 crush, 8 arrows, 9 bolts (abyssal demon 6 = slash matches the wiki; wizards 8 = arrows; lesser demon 9 = bolts). 2849–2852 are the four affinity slots (weakness / weak class / neutral / strong class) with the wiki defaults 90/70/60/50; abyssal demon omits them (defaults). 2865 equals the wiki `armour` on every sampled row and 641 equals the wiki `max_melee` ×10. Life points and Defence level are NOT in the cache; the authored `combatDefs.json`/`npcstats.json` rows stay the LP/level source (and differ from the wiki — §A17). The authored `npcstats.json` affinities (55/45/65) are older EoC values and unused by the native loop.

### 3.5 Dump cross-check (`dumps/items.txt`, `dumps/npcs.txt`)

Every id named in §3.2–3.4 was grepped in the dumps: names match (e.g. 45528 Rune scimitar, 45529 Rune off hand scimitar, 45538 Rune 2h sword, 3202 Rune halberd, 4151 Abyssal whip, 4153 Granite maul, 8850 Rune defender, 45611 Elder rune 2h sword, 16909 Primal 2h sword, 11724 Bandos chestplate, 20139 Torva platebody, 45539 Rune full helm, 46929 Rune gauntlets; NPCs 41/1017 Chicken, 12353 Goblin, 81 Cow, 86 Giant rat, 117 Hill giant, 1265 Rock crab, 125 Ice warrior, 1615 Abyssal demon, 112 Moss giant, 4381 Ankou, 110 Fire giant, 1218 Ghoul, 4404 Minotaur, 2685/6275 Hobgoblin, 90 Skeleton, 4291 Cyclops, 60/4400 Giant spider, 63 Deadly red spider, 111 Ice giant, 49 Hellhound, 2605 TzHaar-Xil, 14981 Troll chucker, 4389 Flesh Crawler, 82/83 Lesser/Greater demon). The dump's `lent; base=<id>` annotation is what exposed the lent copies listed in §3.1 (45405 → 1205, 45409 → 1277, 45413 → 1291, 45422 → 1155, 45841 → 1203, 44846 → 45495, 13765 → 45522, 45406 → 25692).

## A. Inaccuracies (current value vs wiki, with cache value where the cache stores it)

| # | Item / mechanic | Current value | Wiki value | Cache value | Wiki page | Severity |
| --- | --- | --- | --- | --- | --- | --- |
| A1 | Combat XP per damage (Attack/Strength/Defence pool) | `damage/2.5` engine HP = 0.4 XP per engine HP = 40 XP per 1,000 LP | 50 XP per 1,000 LP = 0.5 XP per engine HP (`LP/20` per kill) | not in cache (authored HP rows) | Experience §Combat experience; Module:Infobox Monster (`standard_hp_to_xp_mod = 20`) | high |
| A2 | Constitution XP | `damage/7.5` = 0.1333 per engine HP | `⌊experience × 3.3⌋/10` = 0.165 per engine HP (33 % of the skill XP; 25 % of the grand total) | — | Constitution §Training; Experience | high |
| A3 | XP timing | awarded per damaging hit | awarded when the enemy's HP reaches 0, proportional to the share of LP the player removed; nothing if the NPC resets | — | Experience; Attack/Strength/Defence §Combat | medium |
| A4 | Hit chance | RS2 roll: `attackRoll = (Attack+3+8)·(bonus+64)` vs `(Def+9)·(⌊2865/10⌋+64)`, piecewise RS2 curve | `H = Aff × (⌊f(Attack)⌋ + weapon accuracy − hybrid penalty) / (armour + ⌊f(Def)⌋)`, cap 100 %; PvM damage potential (scale damage by H, miss below 1 %) | weapon accuracy = item 3267; NPC armour = 2865; affinity 2848–2852 | Hit chance | high |
| A5 | Player accuracy stat | classic 2009scape stab/slash/crush bonus (4 ids) or `4 + tier` | `⌊f(Attack)⌋ + ⌊t³/500+10t+100⌋` (Attack 50 + rune scimitar = 340 + 850 = 1,190) | 3267 (bronze 150 … rune 850 … elder rune 1924 … masterwork 3100) | Hit chance §Accuracy; Equipment tier | high |
| A6 | Max hit / damage | `⌊0.5 + (Str+8)·(strBonus+64)/640⌋` old HP × 10 (rune scimitar, Str 50: 11 → 110 engine); uniform 0..max | Loadout damage = weapon 641/10 + speed/hand skill bonus (2.5L fastest main-hand …) + Σ strength bonuses × H × S; auto-attack 20–100 % of it (Legacy: 2.3× max, 33 % floor); rune scimitar Str 50 = 480 + 125 = 605 LP → 121–605 (Legacy 459–1,391) | 641 = 4800 (rune scimitar), 613 (bronze longsword), 11175 (rune 2h) | Combat Stats §Damage; Equipment tier; Auto-attack (old); Legacy Mode | high |
| A7 | Attack type & affinity | none (all melee identical) | stab/slash/crush per weapon; affinity 90/70/60/50 by NPC weakness/class | item 2853 override, struct 2853; NPC 2848, 2849–2852 | Hit chance §Affinity; Weapon/Melee weapons §Types | high (part of A4) |
| A8 | Weapon coverage | primary path = 4 ids; generic path approximates every other melee weapon with `4+tier` bonuses; 2h and off-hand semantics absent | every melee weapon type/tier with its own accuracy, damage, speed, range, attack type; off-hands hit for half; 2h scaled 1.5× | 2,959 wearable melee-weapon definitions, 780 two-handed, 802 off-hand | Weapon/Melee weapons; Equipment tier | high |
| A9 | Off-hand melee weapon | classic path: refused; generic path: ignored (no hit, no bonus) | dual wielding: off-hand performs its own auto-attack at 50 % damage (4.8t etc.), both hands attack; defenders count as off-hand weapons | off-hand 641 stores the main-hand figure (rune off hand scimitar 4800 → 240.0; rune defender 2400 → 120.0) | Auto-attack (old); Dual wielding; Off-hand weapons; Rune off hand scimitar; Rune defender | high |
| A10 | Melee reach | cardinal adjacency only; no range 2 | range 1 includes diagonal squares; halberd-type range 2 (hits over small obstacles) | item 13 = 2 on 99 halberd rows | Attack range | medium |
| A11 | Armour contribution (player defence) | Σ classic crushDef (2009scape names) else `armourFromTier(...)`.crushDef, only items with a Defence requirement | Σ item armour (2870/10) + ⌊f(Defence)⌋; every worn item counts (jewellery, capes, defenders) | 2870 on 8,428 items | Hit chance §Armour rating; Combat Stats §Armour | medium (NPC retaliation stays, but its target number is wrong) |
| A12 | Equipment strength bonus | none unless the 2009scape table has the name (only for the 4-id path) | armour/jewellery strength bonus added to damage (Bandos chestplate 26.2, fire cape 26.2, warrior ring 22.5, berserker helm 11.2, dragon platebody 22.5) | 641 on non-weapons (307 melee-class pieces + class-less jewellery) | Combat Stats §Damage; item infoboxes | medium |
| A13 | Armour life-point bonus | 0 (`equipment.getEquipmentHpIncrease()` is never set on the native path) | tank armour 10t/15t/15t/5t/5t, shields 35(t−69) t≥70, explicit values on power armour (rune full helm +500, bronze full helm +50, Torva platebody +1,125) | 1326 explicit on 638 items; tier 4596 on smithable armour | Equipment tier §Armour life points bonus; Life points | medium |
| A14 | Hybrid (wrong-class armour) accuracy penalty | none | −1.5 × ranged-class armour, −0.8 × magic/necromancy-class armour (helm, torso, legs, feet, hands, off-hand) | 2822 / 2823 flags + 2870 | Hit chance §Equipment penalty | low |
| A15 | Combat XP split settings | transient; defaults to Attack+Strength+Defence each login; no UI/command | per-skill toggles (any non-empty combination) in Settings → Combat XP; persist per player | — | Settings (18 July 2016); Attack/Strength/Defence §Combat | medium |
| A16 | Auto-retaliate setting | transient default true | player setting, persisted | — | Combat | low |
| A17 | NPC life points / Defence of guide monsters (NPC data, affects XP per kill and hit chance) | chicken 300, goblin(2) 500, cow 1,500, giant rat 530, hill giant 3,200 (Def 32), rock crab 2,550 (51), ice warrior 5,900 (39), skeleton 550 (38), abyssal demon 8,500 (70) (engine × 10) | 250, 550, 1,000, 1,450, 4,500 (Def 22), 8,400 (50), 4,200 (26), 550 (11), 8,500 (70) | not in cache (2865 armour and 641 max hit are) | monster infoboxes | medium (NPC-side data; XP per LP stays exact) |
| A18 | Player max LP | 10 × Constitution level engine (= 100 × level), level starts at 10 — correct | 100 × level | — | Life points; Constitution | none |
| A19 | Weapon speed | param 14 (generic) / 4-5 hardcoded (classic) — matches cache; rows without 14 default 4 | Saradomin sword 5 (cache 5 ✓), pickaxes hit like bare hands | 14 absent on pickaxes; 0 accuracy/damage | Attack rate; Pickaxes | low |
| A20 | Level requirements | six 749/760 pairs, stored XP at equip, `getLevelForXp` at swing — correct | base level, not boosted | 749..760 | Weapon/Melee weapons §Requirements | none |
| A21 | Unarmed | speed 4, crush, damage from RS2 formula with strBonus 0, sequences 422/425 | speed 4, damage = 2.5 × Strength (no weapon), accuracy = ⌊f(Attack)⌋ | — | Combat Stats | low (covered by A5/A6) |
| A22 | Tests | `Native950CombatExperienceTest` asserts the wrong ratios (`/2.5`, `/7.5`) | must assert `LP/20`, `×0.33` on kill | — | — | high (must be rewritten with A1–A3) |
| A23 | Weapon identity in existing docs/pins | `protocol-analysis`/draft tables cite 45405/45413/45422/45841/44846/13765 as "post-rework" base ids | (cache) those rows are lent copies (`lendTemplateId`, "Discard" option); base rows are 1205/1291/1155/1203/45495/45522 | `dumps/items.txt` `lent; base=` | — | medium (pin the base rows, refuse lent rows as combat weapons like the equipment layer already refuses lent/charged stacks) |

## B. Missing content (feasibility: data / code / system; priority: high = needed for a normal 1–99 progression)

| # | What | Feasibility | Priority | Notes |
| --- | --- | --- | --- | --- |
| B1 | Generic melee weapon recognizer: every wearable item with 2825 = 1 in slot 3/5 with a decodable struct 686 (2,953 rows; 6 struct-less and 8 staff-like rows refused; lent/cert rows refused) → family, hands (main / off / two-hand from equipType 5), speed 14 (default 4), range 13 (default 1), accuracy 3267, damage 641 (÷2 for slot 5 incl. defenders), attack type (item 2853 else struct 2853), attack/block sequences (struct 2914/2917), requirements 749..760 | code (new class on the existing `loadout` seam) | high | replaces `supportsWeapon` allowlist and the `4+tier` approximation; per-store memoised like `Native950CombatStyles.profile` |
| B2 | Bronze → elder rune (and primal) family table with cache pins: base ids, "+N" upgrade ids, off-hands, defenders, hastae, hatchets of §3.2 as `resources/native950/melee-weapons-950.tsv` | data | high | acceptance subset of B1; every id SHA-pinned (item index 19 shift 8); lent copies excluded |
| B3 | Common non-metal weapons (whips, granite, obsidian, dragon claws, barrows, godswords, Saradomin sword, Zamorakian spear, leaf-bladed, crystal, gravite, chaotic, drygore, noxious scythe, lance, khopesh, masterwork 2h, kalphite defender) rows in the same TSV | data | medium | all resolved by B1 automatically; TSV rows pin and document them |
| B4 | Two-handed semantics: single hit with the 2h damage (cache 641 already scaled), skill bonus 3.75L/4.6875L/5.625L, strength bonus × 1.5, blocks the off-hand slot (already enforced by `Native950EquipmentActions`) | code | high | |
| B5 | Dual wielding: off-hand melee weapon (slot 5, 2825 = 1, includes defenders) performs its own auto-attack on its own speed timer: damage 641/2 ÷ 10, skill bonus 1.25L/1.5625L/1.875L, strength bonus × 0.5, own accuracy 3267 and attack type; two hit splats | code | high | current refusal / silent ignore removed |
| B6 | Retail accuracy, armour rating, affinity and damage-potential hit chance (formulas of §2) as a pure class + JUnit | code | high | `Native950MeleeFormulas` |
| B7 | Retail Loadout damage and auto-attack roll (20–100 %), with a Legacy-mode option (2.3 × max, 33 % floor) selectable by a constant (default: Legacy, because the server has no abilities — document the choice; both are wiki numbers) | code | high | engine units = ⌊LP/10⌋ after rolling in LP |
| B8 | Equipment strength bonus (641/10 on armour, jewellery, capes, rings) and prayer bonus read-through (2946, exposed for the Prayer skill) | code | medium | generic param read over all 19 slots |
| B9 | Armour rating from all worn items (2870/10) + ⌊f(Defence)⌋ for the NPC→player roll target; hybrid penalty (B14) | code | medium | NPC retaliation formula itself stays RS2 ("stays as is"); only the defence number fed to it changes |
| B10 | Armour life-point bonus → `Equipment.setEquipmentHpIncrease` on native equip/unequip/login: explicit 1326; else tank pieces (641 = 0) with tier 4596 → slot formula; else tier inverted from 2870 per slot multiplier (head 0.2, body 0.23, legs 0.22, hands/feet 0.05, shield 0.2 of f(t)); shields only t ≥ 70; power armour 0 unless 1326 | code | medium | `Player.getMaxHitpoints()` already adds it |
| B11 | XP on kill by damage share: per-fighter ledger (engine damage per player) → at `npcDied` award `share = min(1, damage/profile.hp)` × `profile.hp/2` base XP to the selected skills (equal split) and `⌊(share×profile.hp/2)×3.3⌋/10` to Constitution; ledger cleared on respawn/leash/reset; misses and NPC retaliation award nothing | code | high | replaces per-hit `awardMelee` for melee; keep `award` for other styles untouched (other agents' branches) |
| B12 | Combat XP selection: per-skill toggles for Attack/Strength/Defence (cannot clear all) + auto-retaliate, exposed through `;;nxt combatxp attack|strength|defence|all|toggle <skill>` and `;;nxt retaliate on|off`, persisted (§D.5) | code | medium | retail UI is unbound (C2); dev command is the stand-in |
| B13 | Melee reach: diagonal adjacency for range 1; range 2 for halberd-type (13 = 2) with `clipedProjectile`; NPC-side reach unchanged | code | medium | new `Native950MeleeReach.canReachMelee(player, npc, range)` |
| B14 | Hybrid armour accuracy penalty (2822 ×1.5, 2823 ×0.8 of 2870/10 in helm/torso/legs/feet/hands/off-hand) | code | low | necromancy armour class flag has no cache evidence in this audit → treated as neutral, stated |
| B15 | Weapon tier derivation for reports/tooltips: `tierFromAccuracy(3267)` (exact inverse of ⌊t³/500+10t+100⌋ over 1..120) and `tierFromArmour(slot, 2870)`; used only for LP (B10) and diagnostics | code | low | never used for accuracy/damage (cache values are used directly) |
| B16 | NPC life-point / Defence override table for the training-guide monsters (`resources/native950/melee-training-npcs-950.tsv`: id, wiki LP, wiki Def, wiki armour, wiki XP) consumed by `Native950NpcCombatCatalog` before the authored `hitpoints`/`defenceLevel` | data | medium | NPC-side; optional; XP per LP is exact without it. Rows (engine HP = LP/10, Def): chicken 41/1017 25/1, goblin 12353–12357 55/— (wiki lvl-2 variant lists no Def; keep authored 8), cow 81 100/1, giant rat 86 145/5, man 1 10/—, hill giant 117 450/22, skeleton 90 55/11, minotaur 4404 175/8, hobgoblin 2685 200/10 (needs an authored `combatDefs` row — none today), giant spider 60 390/24 & 4400 315/19, moss giant 112 640/32, ice warrior 125 420/26, ice giant 111 745/37, rock crab 1265 840/50, ghoul 1218 650/40, ankou 4381 615/38, cyclops 4291 410/41, fire giant 110 670/62, hellhound 49 330/66, abyssal demon 1615 850/70, TzHaar-Xil 2605 310/62 |
| B17 | `;;nxt melee` training teleports (Lumbridge chickens/cows/goblins are in the loaded region 12850; other guide areas depend on the spawn scope) — reuse `trainingTile()`; add named spots only after a collision probe verifies tiles | code | low | do not invent tiles |
| B18 | Acceptance program `Native950MeleeFourthPassAcceptance` + extension of `Native950MeleeCombatTest` / rewrite of `Native950CombatExperienceTest` (see §D.7) | code | high | |
| B19 | Pin file `resources/native950/melee-fourthpass-950.properties`: every TSV item, the 17 weapon structs, the 14 attack + 5 block sequences, NPC definitions used by acceptance (41, 1017, 12353, 81, 117, 1615) | data | high | generated by a probe (item 19/8, struct 22/5, sequence 20/7, npc 18/7) |
| B20 | Melee armour table `resources/native950/melee-armour-950.tsv` (§3.3 base rows incl. twins and power pieces) with pins; used by B8/B9/B10 acceptance and by the Defence level-band check | data | medium | pure data; the runtime reads params generically |

## C. Out of reach (flagged, not to be built)

| # | What | Concrete blocker |
| --- | --- | --- |
| C1 | Abilities, adrenaline, special attacks (4332–4334 on dragon scimitar/whip/godswords…), EoC ability damage | action bar / ability book interface is not bound; adrenaline system absent |
| C2 | Retail Settings → Combat XP interface and Legacy combat tab | settings interface not in `ui-bindings-950.json` (only `IF_SETEVENTS` for backpack/bank); no component evidence → dev command stand-in (B12) |
| C3 | Degradation, charges, augmentation/Invention perks, item XP (1324/3383/5551 params) | charge/Invention subsystems; `Native950EquipmentActions` already refuses charged/attributed stacks — degradable weapons are wielded without degrading (stated approximation) |
| C4 | Prayers, potions, overloads, aura/relic accuracy & damage boosts | prayer book / potion effects belong to other skills; formulas take boosted levels so potions work once those skills provide them |
| C5 | Non-melee NPC targets from the guides: Troll chucker 14981 (ranged), Flesh Crawler 4389 (ranged), Lesser/Greater/Black demons (magic), Waterfiend, Vyrelord (invalid authored stats) | `Native950NpcCombatCatalog` admits MELEE-style rows only; NPC retaliation port is another workstream |
| C6 | NPC life points / Defence / XP modifiers from the cache | not stored in NPC definitions (641 is the max hit ×10, 2865 armour, 29 accuracy); only authored rows or B16 |
| C7 | PvP hit chance (binary roll, player affinity from 2866–2868) | Wilderness/PvP not part of the native loop |
| C8 | Halberd "hit over obstacles" beyond the projectile clip test; area-of-effect | needs retail object passability semantics; range 2 with `clipedProjectile` is the supported approximation |
| C9 | Equipment tier tooltips / Loadout interface display | UI not bound; numbers exist server-side only |
| C10 | March 2026 basic attacks / global cooldown / logarithmic level bonus | post-dates the 950 cache; must not be implemented |
| C11 | Slayer XP for kills, bonus XP, combat XP modifiers (brawling gloves, sacred clay, Hati paws) | Slayer skill owns Slayer XP; modifiers are non-ordinary content |
| C12 | Defender passive (1/15 parry, +20 % accuracy next hit, 3 % accuracy boost) | ability/buff system absent; defenders are treated as plain off-hand weapons (stated) |

## D. Prioritised implementation plan

### D.1 New pure formula class — `game/com/rs/game/player/client/Native950MeleeFormulas.java` (priority 1)
- `levelBonus(int level)` = `⌊level³/1250 + 4·level + 40⌋` (long arithmetic; level 1..∞).
- `accuracy(int attackLevel, int weaponAccuracy3267, int hybridPenalty)` = `levelBonus + 3267 − penalty`, min 0.
- `armourRating(int npcArmour2865, int npcDefenceLevel)` = `2865 + levelBonus(Def)`.
- `affinity(int weaknessType2848, int attackType2853, int aff2849, int aff2850, int aff2851, int aff2852)` → 2849 (default 90) when `2848 == attackType`; 2850 (70) when 2848 ∈ {5,6,7}; 2852 (50) when 2848 ∈ {8,9,10}; else 2851 (60) (absent 2848 → 60).
- `hitChance(aff, a, d)` = `min(1.0, aff × a / (100.0 × d))`; `damagePotential(H)` = 0 when H < 0.01 else H.
- `weaponDamage(int param641, Hand hand)` = 641/10.0 for main/two-hand, 641/20.0 for off-hand.
- `skillBonus(int strengthLevel, Hand hand, int speedTicks)` with the nine coefficients (2.5/3.125/3.75, 1.25/1.5625/1.875, 3.75/4.6875/5.625; speeds 4/5/6; other speeds map ≤4→fastest, 5→fast, ≥6→average).
- `strengthBonusScaled(double sum641over10, Hand hand, int speed)` = sum × H(1/0.5/1.5) × S(1/1.2/1.5).
- `loadoutDamage(...)` = weapon + skill + strength (LP, double).
- `autoAttackRange(double loadout, boolean legacy)` → `[0.20·L, L]` (EoC) or `[0.33·2.3·L, 2.3·L]` (Legacy); `rollEngineDamage(range, H, random)` = `⌊(min + r·(max−min)) × H / 10⌋` engine HP (0 when H < 0.01).
- `killExperience(int npcMaxEngineHp, int damageEngine)` → `share = min(1, damage/maxHp)`, `skillXp = share × maxHp / 2.0` (= LP/20), `constitutionXp = ⌊skillXp × 3.3⌋ / 10.0`, `split(skillXp, boolean[3])`.
- `lifePointBonus(slot, tank, tier, explicit1326)` and `tierFromAccuracy`, `tierFromArmour` (B10/B15).
- JUnit `tests/modern947/Native950MeleeFormulasTest.java` with the wiki worked examples: abyssal demon `d = 1608 + f(70) = 2202`; `f(99) + 2.5 f(75)` = 2,905 → `90 × 2905/2202 ≈ 118.7 %` capped; goblin 12353 vs rune scimitar (Attack 50) `a = 340 + 850 = 1190`, `d = 120 + 72 = 192`, Aff 60 → capped; chicken vs bronze dagger (Attack 1) `a = 44 + 150 = 194`, `d = 110 + 44 = 154`, `H = 75.6 %`; loadout rune scimitar Str 50 = 605.0, rune 2h Str 50 = 1117.5 + 187.5 = 1305.0, off-hand rune scimitar = 240 + 62.5 = 302.5, rune defender = 120 + 62.5 = 182.5; XP goblin 50 engine HP → 25.0 skill / 8.2 Constitution; abyssal demon 850 → 425.0 / 140.2 (`⌊425×3.3⌋/10 = 140.2`); split 25.0 over three = 8.333… each; `tierFromAccuracy(850) = 50`, `(1924) = 80`, `(1694) = 75`, `(3100) = 99`.

### D.2 Weapon and gear recognizers (priority 1)
- `Native950MeleeWeapons.java`: `Profile resolve(int itemId)` — requires `Native950EquipmentTypes.resolve(id) != null`, `2825 == 1`, slot 3 or 5, `lendTemplateId == −1`, `certTemplateId == −1`, struct 686 decodable (reuse the struct reader; make `Native950CombatStyles.struct` package-visible or copy), sequences 2914/2917 present, struct 2853 ∈ {5,6,7} (refuse 14937/14938); fields: `hand` (MAIN / OFF / TWO from slot and equipType 5), `speed` (14, default 4, clamp 3..10), `range` (13, default 1), `accuracy` (3267, 0 when absent), `damage641` (0 when absent — pickaxes), `attackType` (item 2853 else struct 2853), `attackAnimation`, `blockAnimation`, `struct`, `requirements`. Memoised per `Cache.STORE` like `Native950CombatStyles`.
- `Native950MeleeGear.java`: `Summary summarise(Player)` over all 19 slots: Σ armour 2870/10, Σ strength 641/10 of non-weapon slots, prayer 2946, hybrid penalty (2822 ×1.5, 2823 ×0.8 over slots 0,4,7,10,9,5), life-point bonus (B10), and the off-hand weapon profile if slot 5 carries 2825. Every worn item must have a valid `Native950EquipmentTypes.Type`; items without combat params contribute zero (cosmetics keep the existing `Native950CosmeticEquipment` neutral rule).
- Hook: `Native950MeleeCombat.loadout(Player)` → if the main-hand item (or empty hand) is melee, build a new `MeleeLoadout` (main profile, optional off-hand profile, gear summary, Attack/Strength boosted levels) instead of the classic/`4+tier` path; ranged/magic/necromancy keep `Native950CombatStyles.loadout`. Remove the 4-id `supportsWeapon` gate (keep the sequence pins for the bronze rows; the acceptance still uses 1277/1291/1321 and the kit 1173/1139, whose classic aliases become unnecessary — keep `Native950MeleeEquipment.verifyCache()` in the preflight so nothing else breaks).
- Unarmed: profile with damage 0, accuracy 0, speed 4, range 1, crush (7), sequences 422/425. A wielded pickaxe resolves to the same zero-damage profile with struct 14928's sequences (wiki: "same speed and damage as barehanded").

### D.3 Loop changes — `Native950MeleeCombat.afterMovement` (priority 1, minimal local edits)
- Replace the RS2 roll block for melee loadouts with: `a`, `d`, `Aff`, `H`, main-hand damage roll; `Rolls` gains `double unit()` (uniform 0..1) so tests stay deterministic (`FixedRolls` returns 0.5/1.0).
- Off-hand: second timer `nextOffhand` per player; when the off-hand profile exists and its timer elapsed, roll a second hit (own accuracy/type/speed) and commit through the same `damage(...)` (two hit splats). Two-hand and main-hand keep one hit.
- Reach: `playerReach` → `Native950MeleeReach.canReachMelee(player, npc, profile.range)`; NPC `access.reach` unchanged.
- Damage ledger: `Fighter.contributions : IdentityHashMap<Player,Integer>` incremented with the committed damage; `npcDied` → `rewards.kill(npc, contributions, profile.hp)` → `Native950CombatExperience.awardMeleeKill(player, npc, share)` for each contributor whose style was melee at hit time (store style per contributor); ledger cleared on respawn and on `returning` (NPC reset), not in `stop()`, so a player who walks away and comes back keeps credit until the NPC resets (retail: damage counts until the monster resets).
- NPC retaliation block, death/respawn, leash, approach, recovery: untouched.

### D.4 Experience — `Native950CombatExperience` (priority 1)
- Add `awardMeleeKill(Player, NPC, int maxEngineHp, int damageEngine)` computing B11 through `Native950MeleeFormulas.killExperience`, then `player.getSkills().addXp(skill, xp)` for each selected melee skill (equal split) and `addXp(HITPOINTS, constitutionXp)`; honour `isBlockPvPXP` semantics as `giveXp` does (NPC only here). Base XP passed to `addXp` must be the wiki amount; the account rate stays inside `Skills`.
- Keep `award(...)` for ranged/magic/necromancy exactly as is (other branches).
- Update `Native950CombatExperienceTest`: expected `share × hp/2 × rate` per skill and `⌊…×3.3⌋/10 × rate` Constitution; per-hit path must award nothing for melee.

### D.5 Persistence and settings (priority 2)
`Native950SkillProgress` v5 block appended at the END of `encode()`/`decode()` guarded by `version >= 5` (keep reading 1–4; today `decode` rejects `version > 4`, so the version guard on line 69 must become `> 5`): one `byte combatSettings` — bit0 Attack XP, bit1 Strength XP, bit2 Defence XP, bit3 auto-retaliate; decode validation: if bits0–2 are all clear → 7 (all), unknown bits ignored; `capture`/`restore` copy to/from `CombatDefinitions.getMeleeCombatExperienceGain()` and `setAutoRetaliate`. Dev commands `;;nxt combatxp …` / `;;nxt retaliate …` in `Native950DevelopmentCommands` (one `case` each next to `case "combat"`).

#### Persistence (planned bytes)
`[u8 combatSettings]` (1 byte) appended after the version-4 toolbelt block; absent in versions 1–4 (defaults 0b0111 | auto-retaliate = 0b1111).

### D.6 Data files and pins (priority 1)
- `resources/native950/melee-weapons-950.tsv` — columns `id name family hand speed range accuracy damage641 attackType struct requirements`; rows: the §3.2 base table (bronze–primal, both "+N" ids and off-hands, hastae, defenders, hatchets, pickaxes flagged `zero-damage`) and the §3.2 non-metal list; generated by a probe from the cache, never hand-typed; lent/cert rows excluded by construction.
- `resources/native950/melee-armour-950.tsv` — §3.3 rows: `id name slot tier4596 armour2870 strength641 life1326 class requirements`.
- `resources/native950/melee-fourthpass-950.properties` — `item.<id>=<sha256>` for every TSV row, `struct.<id>` for 14921–14935 (+14937/14938 as refused evidence), `sequence.<id>` for 37374, 37378, 37385, 37367, 37380, 37372, 37379, 37373, 37369, 37381, 37371, 422, 425 and blocks 18292, 18293, 18294, 18298, 18299, `npc.<id>` for 41, 1017, 12353, 81, 117, 1615; verified by `Native950MeleeWeapons.verifyCacheBindings()` called from `Native950CachePreflight` next to the existing melee checks (line 39–41).
- Optional `resources/native950/melee-training-npcs-950.tsv` (B16).

### D.7 Acceptance and tests (priority 1)
`game/com/rs/game/player/client/Native950MeleeFourthPassAcceptance.java` (Fixture pattern from `Native950MeleeAcceptance`, deterministic `Rolls`), checks:
1. Profile resolution for every TSV weapon: hand/speed/range/accuracy/damage/type/animation equal the TSV; the six struct-less rows, the staff-likes and non-melee items are refused; lent copies 45405/45413/13765 and old Convert-only ids (1333, 1319, 1163) are not combat weapons.
2. Level gates: rune scimitar 45528 refused at Attack 49 (equip and swing), accepted at 50 via `;;nxt level`-equivalent XP; granite maul 4153 needs Attack 55 + Strength 55; rune defender 8850 Attack 50 + Defence 50; white longsword 6607 Prayer 25; leaf-bladed sword 13290 Slayer 55.
3. Two-hand: rune 2h 45538 blocks the shield slot, one hit per 6 ticks, damage range from `loadoutDamage` (Str 50 → 1305.0 LP → engine 130 max, Legacy 300 max / 99 min); Saradomin sword 11730 swings every 5 ticks with crush.
4. Dual wield: rune scimitar + rune off hand scimitar 45529 → two hits per cycle, off-hand max engine 30 (302.5 LP) vs main 60; rune defender 8850 as off-hand hits for 182.5 LP.
5. Hit chance: chicken 41 vs bronze dagger 1205 at Attack 1 gives H = 0.756 and damage scaled; abyssal demon 1615 vs slash weapon uses affinity 90 (2848 = 6), vs stab 70; wizard-class (2848 = 8) gives 50.
6. Reach: diagonal attack lands; halberd 3202 hits at distance 2; NPC retaliation still requires its own reach.
7. XP: killing goblin 12353 (50 engine HP) awards exactly `25 × rate` split over the selected skills and `8.2 × rate` Constitution, once, at death; a second player who dealt 20 of 50 gets 40 %; leash reset awards nothing; per-hit awards are zero.
8. Gear: Bandos chestplate 11724 adds 26.2 strength; rune full helm 45539 adds +50 engine max HP, Torva platebody 20139 +112; armour rating sums 2870/10; leather boots (2822) apply the 1.5× penalty; pickaxe 1265 hits like unarmed.
9. Settings: `;;nxt combatxp strength` persists through a save/restore round trip (v5 byte) and directs 100 % of the skill XP to Strength; auto-retaliate off persists.
10. Existing programs still pass: `Native950MeleeAcceptance`, `Native950CombatStylesAcceptance`, `Native950MeleeCombatTest`, `Native950CombatExperienceTest` (updated), plus full `s4_compile melee`.

### D.8 Report (`reports/melee.md`) must state the local approximations explicitly: Legacy-vs-EoC roll choice, degradable weapons never degrade, defender passives absent, rows without param 14 default to speed 4, pickaxes hit as unarmed, necromancy armour treated as neutral in the hybrid penalty, halberd range 2 uses projectile clipping, NPC LP/Defence stay authored unless B16 is adopted, NPC retaliation keeps the RS2 roll with the new armour number, lent/cert item rows are refused as combat weapons.

## E. Level 1–99 progression check (wiki training guides vs admitted 950 creatures)

| Band (guide) | Wiki suggestion | 950 status |
| --- | --- | --- |
| 1–20 (F2P) / 1–40 (P2P) | Troll chucker (ranged), chicken, cow, goblin, Hill giant, Rock crab | chicken 41/1017, cow 81, goblins 12353–12357 admitted and spawned in region 12850; hill giant 117/4689–4693, rock crab 1265 admitted (spawn scope permitting); troll chucker 14981 refused (ranged, C5) |
| 20–40 | giant rat, minotaur, crawling hand, hobgoblin, corpse archer | giant rat 86/87/446, minotaur 4404/4406, crawling hand 1648–1653, hobgoblin 6275 admitted (2685 lacks an authored `combatDefs` row); corpse archer ranged |
| 40–50 | hill giant, flesh crawler, giant spider, moss giant, ghoul | hill giant, giant spider 60/4400 (wiki lvl 33/29 rows are melee), moss giant 112/1587/1588/4688, ghoul 1218 admitted; flesh crawler 4389 ranged |
| 50–70 | hill giant, moss giant, ankou, fire giant, TzHaar-Xil, hellhound | ankou 4381–4383, fire giant 110/1582–1586, TzHaar-Xil 2605–2609, hellhound 49/3586 admitted |
| 70–99 | ice giant/warrior, deadly red spider, abyssal demon, ravenous ghoul, corrupted scorpion, vyrelord, bosses | ice giant 111, ice warrior 125, deadly red spider 63, abyssal demon 1615 admitted; vyrelord refused (authored stats), ravenous ghoul/abyssal beast no authored row; bosses out of scope |

Weapons and armour for every band exist in the cache with correct requirements (bronze 1 → iron 10 → steel 20 → black/white 25 → mithril 30 → adamant 40 → rune 50 → dragon/orikalkum 60 → necronium/whip/barrows 70 → godswords 75 → bane/chaotic 80 → drygore/elder rune 90 → masterwork/primal 99; armour Defence bands identical, §3.3), so once B1–B7 land the ordinary 1–99 route is data-complete on the player side.
