# TOP50 #5 Prayers - audit (2026-09-20, stream `prayers`)

Worktree `temp/top50/wt/prayers`, branch `top50/prayers`, baseline `e92f813`. This audit covers the
baseline AND the interrupted colleague's commit `817267c` ("quick-prayer routing (1430:18, 1458/1457
controls, 1890 editor), feature tag 17 presets, wiki curse effects in native combat, bindings and
pins"), which was found committed with no audit report, no tests and no implementation report. It
was compiled (`t5_compile prayers`, exit 0), run against the pre-existing acceptance
(`Native950PrayerBookAcceptance`: PASS, 30 checks, 933 frames) and JUnit (28 tests, 1 failure: the
deflect numbers it changed, see D1), and every cache claim in it was re-derived below.

Audit row #5: implemented "native book activation, drain, damage/accuracy/defence boosts and
protection/deflection are connected to combat"; remaining "quick-prayer presets, Soul Split /
stat-draining curses, newer rows, special encounters and complete displays".

## 1. Sources

- RS3 wiki wikitext under `temp/top50/wiki/prayers/` (78 pages: Prayer, Ancient Curses, Quick
  prayers, Soul Split, Turmoil/Anguish/Torment, Malevolence/Desolation/Affliction, every Sap and
  Leech page, Deflection curses, Deflect Melee, Protection prayers, Redemption, Retribution, Wrath,
  Berserker, Rapid Heal/Restore/Renewal, Protect Item, the Necromancy rows, Prayer icon).
- The paired 950 cache, read-only: `tools/prayer/QuickPrayerProbe.java` (modes `vars`, `rows`,
  `pins`), a component probe (`temp/top50/out/prayers-probe-src/PrayerControlProbe.java`) and the
  client's own CS2 scripts decoded with `tools/verify_950_ui_scripts.py` `decode()` under the saved
  947->950 opcode map (`protocol-analysis/ui-scripts-950-evidence.json`). Decoded listings:
  `temp/top50/out/prayers-scripts-{actionbar,presets,lists,editor,editor2}.log`; probe output
  `temp/top50/out/prayers-probe-{vars,rows,controls}.log`.
- `HANDOFF-950.md` prayer entries (live tests 2 and 5, "Prayer window and prayers", "5. Prayers"),
  `reports/prayer.md`, `reports/prayer-audit.md` (fourth pass, remains/altars only - it does not
  touch the book).

## 2. What the baseline already did (verified, kept)

| Area | Owner | State |
|---|---|---|
| Book rows by NAME (enum 6759: 28, enum 6760: 45) -> 910 engine numbers (22/38), 950-only rows refused | `Native950PrayerSlots` | verified; `verify()` re-reads all 73 names and every state varbit |
| Row clicks on 1457:16 / 1458:40 (op 1, mask 2), the 3/4 and 5/6 entry swap | `Native950PrayerBook` | verified live (HANDOFF live test 5) and by the acceptance |
| Active-row highlighting: varps 3272/3273/3275/5859 per script 12004/7083 | `Prayer.recalculatePrayer` (native branch) | verified |
| Drain: wiki formula, `prayerDrainRateMod` 1.0, six-second cap, sub-tick carry for native players | `Prayer.drainInterval`, `processPrayerDrain` | verified (JUnit `subTickIntervalsCarryTheirRemainderInsteadOfSlowingDrain`); the handoff's "drain still quantises to one point per tick" note is stale |
| Prayer points on the orb: varbit 16736 = points x 10 (script 5256, maximum 7081) | `Prayer.refreshPrayerPoints`, `Native950Session` | verified: bound and refreshed on login |
| Accuracy/defence levels and damage multipliers in native combat | `Native950CombatPrayer.level/damageMultiplier` | verified |
| Protection 50%, deflect return | `Native950CombatPrayer.incoming/reflected` | verified, numbers re-audited (D1) |
| Rapid Restore x2 stat restore, Berserker skip, Rapid Heal / Rapid Renewal regeneration | `World.addRestoreSkillsTask`, `Entity.restoreHitPoints` | present for every player; Berserker probability audited (D4) |
| Protect Item on native death | `Native950DeathLedger` line 148 | present |
| Leech/Turmoil constant self-boosts (+2 / +10 / +12) | `Prayer.refreshStaticPrayerBuffs` | present; the accumulating part was missing (B2) |

## 3. Cache evidence for the remaining work

### 3.1 Quick prayers - the action-bar button 1430:18

Component probe (`prayers-probe-controls.log`): `1430:18 ops=[Turn Quick Prayers On, Select Quick
Prayers] varpTransmit=[12219, 3274, 1769] onOp=[2300, ...] settings=0x6` (ops 1 and 2 enabled
statically).

Script 2300 (onOp, sha `2d747dca...`): returns unless op == 1; reads varps 7058 and 7059 (preset 0's
prayer bits); both zero -> sets varbit **5941** to 0 and repaints (2303); else compares preset 0's
book (script 6799 -> varbit 36842) with varbit **16789** (the player's book) and, when equal, plays a
sound (6739) and flips 5941 locally. Op 2 does nothing client-side: the server owns "Select Quick
Prayers".

Script 2299 (sha `d74a0bdd...`): op-1 text "Turn prayers off" / "Turn quick prayers on" from 5941
("curses" wording from 16789), op-2 text "Select quick prayers", then script 8051.

Script 8051 (sha `66064f5c...`): for i in 0..7, sets op (i + 3) to "Preset - <enum 8657[name slot]>"
when i < varbit **36829** (preset count) and preset i's book (6799) equals 16789. So ops 3..10 of
1430:18 select presets 0..7 directly - the same eight sub-options the 910 orb handler mapped. The
colleague's draft routed only ops 1 and 2 (defect D2).

Script 2303 (sha `5921d7bc...`) re-binds 1430:18's onOp to 8799 (a tooltip, 8800/8803) after each
repaint and then 6431/4601: script 4601 paints sprite 9193715 or 7810790 onto 1923:55 from 5941 -
the orb glow.

Varbit **5941** = varp 1769 bit 1 (probe `vars`). Varp 1769 is in 1430:18's varpTransmit list.

### 3.2 Quick prayers - the prayer lists' own controls

| Component | Definition (probe) | Client script | Server role |
|---|---|---|---|
| 1458:19 / 1457:51 | type 10, ops [Select], settings 2, text 1458:53 "Activate Quick Prayers" | 12107 names it "Turn off Active Prayers" when 12015 finds any active row (7083) | toggle quick prayers |
| 1458:27 / 1457:30 | ops ["", "Select quick-prayers"], settings 4 (op 2) | 11990 supplies the tooltip and the same 8799 hook | open the preset editor |
| 1458:33 / 1457:36 | ops [Filter], settings 2, onOp 11995 | 11995 flips varbit **45115** locally and rebuilds | mirror the flag |
| 1458:48 / 1457:44 | ops [Show Active-Only], settings 2, onOp 6495 | 6495 flips varbit **45116** locally and rebuilds | mirror the flag |

### 3.3 The preset editor, interface 1890 (102 components, all files pinned)

Texts: 1890:2 "Prayers", :3 "Curses", :15 "Create Preset", :51 "Create", :56/:100 "Preset Name:",
:57 "Prayer Type:", :65/:89 "Cancel", :69 "Edit Preset", :79 "Save", :91 "Last used", :94 "This
preset", :101 "Left Click:".

Static ops: 21 Close; 23 and 99 Select (name drop-down, script 10423 -> 10427 over enum 8657, 174
names); 48 Select (create); 76 Select (save); 53/54 Toggle (onOp 8566 0/1: prayer type; 8568 also
refuses curses client-side without members or The Temple at Senntisten); 62/86 Select (cancel, onOp
8495 -> 8571 panel switch); 81/90 Toggle (onOp 974 1/2 -> script 1023 highlights 1890:92/93/95/96).

Dynamic rows (script 8575 loops i = 0..9 calling 8572/8573/8574; 8497 shows 1890:40 "You don't
have any presets" when varbit 36829 is 0):
- 8572(i): child i of **1890:4** op 1 "View preset" (onOp 8496), **1890:5** label, **1890:6** op 1
  "Remove preset", **1890:7** op 1 "Edit preset" (onOp 395), name from 2222(i).
- 8573(i): child i of 1890:4 op 1 "Create preset" (onOp 8052) for the first i whose name slot is 0.
- 8574(i): child i of **1890:10** = draggable preset icons 31337..31346 ("You can drag these to
  your ability bar").
So the 910 handler's component numbers 4 (select), 6 (delete), 7 (edit), 10 (list) ARE the 950
rows, slot = preset index. (The draft marked them "not click-verified"; they are now
script-verified.)

The grid: script 12006 gives 1890:38 the book of the SELECTED preset (varbit **36830** -> 6799 ->
varbit 36842+i) where every other list reads 16789; 12233 creates the rows as catalogue-row children
(child index = enum row); 12004 gives 1890:38's rows op 1 "Toggle" (onOp 8499) where the prayer
lists get 7001. 8499/8565 draw the "selected" sprite 14710 when 6807(preset, 6808(struct)) is set
and the row's level (param 2807) is at most the Prayer level.

Preset storage the client reads: script 6805(i) returns varps **7058+2i, 7059+2i**; 6807(i, bit)
tests bit <= 31 in the low varp and bit - 32 in the high one; 6808(struct) = struct param **6670**.
Probe `rows` lists param 6670 for all 73 rows (a tiered prayer carries the same bit on its base and
tier structs); the draft's `NORMAL_PRESET_BITS`/`CURSE_PRESET_BITS` match it row for row and
`verifyCacheBindings()` re-reads them (Soul Link is bit 31: the low varp goes negative).

Preset names: script 2222(i) = varbit **36832+i** (varps 7054..7056, four eight-bit slots each),
valid 0..255; 6803 counts presets as the first i with name 0 and WRITES varbit 36829 client-side -
so a preset must never carry name slot 0 (the draft clamps to >= 1). Books: varbits **36842..36851**
(varp 7057, two bits each). Count/selection: varbits 36829 (varp 7053 bits 9..13), 36830 (bits
14..18). Overlay slot: enum 7716 key 1040 -> struct 38865 "Central Interface (Overlay)", attach
1477:730 (3505), wrapper 1477:728 (3503).

Row availability varps hooked by 12004's tail (script 7820): 6773 (codex varbits 34890..34892),
5840, 2393 (varbit 11319, Knight Waves = 8 in the 910 init), 1096 (varbit 2369 Rapid Renewal),
11087. Varps 5840 and 11087 are not decoded here; they are not written.

### 3.4 Curse and special-prayer effects (wiki)

| Prayer (engine no.) | Wiki effect | Engine before | Verdict |
|---|---|---|---|
| Sap Melee/Ranged/Magic Attack (1/2/4), Sap Defence (7) | -2 to -6 enemy levels, "increasing over time" | 910 `Prayer.checkPrayerEffects` (legacy hit callbacks only; never runs for native hits) | host in native combat (B2) |
| Sap Ranged/Magic/Melee Strength (3/5/8) | -3% to -9% enemy damage (PvM) | same | B2 |
| Leech Attack/Defence (14/15/17/19) | +2 to +5 own levels, -4 to -8 enemy | constant +2 only | B2 |
| Leech Strength (16/18/22) | +2% to +8% own, -6% to -12% enemy (PvM) | constant +2% only | B2 |
| Turmoil/Anguish/Torment (32/33/34) | +10 levels, +10% damage, +10 Defence; drains -6..-10 levels, -6..-10 Defence, -9%..-15% damage | constant boosts only | B2 |
| Malevolence/Desolation/Affliction (35/36/37) | +12 / +12% / +12; drains -6..-10, -8..-12 Defence, -9%..-15% | constant boosts; codex unlock required | B2 (activation still needs the codex, see 4c) |
| Soul Split (30) | heals 10% of damage up to 2,000, 5% of the next 2,000, 1.25% beyond; at most 25% of the target's current LP per hit | nothing for native hits | B2 |
| Redemption (15) | below 10% LP on a damaging hit: heal 25 x Prayer level, drain all points, 1 minute cooldown | nothing for native hits | B2 |
| Retribution (14) / Wrath (27) | on death: up to 15x / 25x Prayer level in a 3x3 / 5x5 area | nothing for native death | B2 |
| Deflect Melee/Ranged/Magic (11/12/13) | 50% reduction; "Deflection curses": ~60% deflect rate, 10% of the BLOCKED damage, none under ten LP. "Deflect Melee": 67%, 10% of the unblocked damage | 67%, damage/10 | D1: two wiki pages disagree |
| Berserker (9) | boosted stats last 15% longer | `World.addRestoreSkillsTask`: skips a decay step when `random(100) <= 15` (16 of 100 -> about 19% longer on average) | D4 |
| Rapid Restore (7), Rapid Heal (8), Rapid Renewal (18), Protect Item (9), Protect from Summoning (10), Chivalry/Piety/Rigour/Augury (17/19/20/21), Thick Skin..Mystic Will (0..6) | as wiki | hosted | keep |
| Smite (16) | drains the OPPONENT's prayer per damage | PvP only; no native PvP (#30 not implemented) | out of reach |
| Sap Adrenaline (6), Leech Adrenaline (24), Leech Run Energy (23) | drain enemy adrenaline / run energy | creatures have neither | out of reach |
| Light Form (20), Dark Form (21) | double Seren/ancient spell effect chance | those spell effects are not modelled natively | out of reach |
| Superheat Form (29), Chronicle Attraction (25) | skilling (Smithing/Firemaking, Divination) | other streams own those actions; nothing here | out of reach for this stream |
| Soul Link (26), Teamwork Protection (28) | multi-player sharing | no second native player in an encounter | out of reach |
| Fortitude (31) | +15% Defence, damage reduction, ability accuracy, LP per Constitution level, doubled regeneration | none modelled | out of reach (usePrayer already refuses 31 on the curse book) |
| Necromancy rows: Decay, Hand of Judgement, Protect from Necromancy, Sanctity, Eclipsed Soul, Divine Rage, Sap/Leech Necromancy Attack/Strength, Deflect Necromancy, Sorrow, Ruination | as wiki | no engine number (`Native950PrayerSlots` maps them to -1) | refused by name with a message (kept) |

### 3.5 Displays

- Active rows: state varps (done). Quick-prayer orb: varbit 5941 (3.1). Prayer points: varbit
  16736 (done).
- **Overhead prayer icons**: the 950 player-info block for head icons is the 947 candidate mask
  0x1000. `Native950PlayerMasks.headIcons()` and `Builder.headIcons()` throw
  `UnsupportedOperationException` by design, `DERIVED_BLOCKS` excludes it, and
  `protocol-analysis/player-masks-950-derived.md` line 11 records "the legacy raw head-icon API still
  throw[s]". `Native950Appearance.encode` writes "No optional appearance tail" and no icon field is
  derived there either. The 910 `GlobalPlayerUpdater.getIcons()` (sprite 440 + `Prayer.getPrayerHeadIcon()`)
  is the pre-950 encoding and is never used by the native dispatcher. There is no verified 950
  layout to send, so overhead icons for native players are OUT OF REACH in this pass; the per-prayer
  icon index (`Prayer.getPrayerHeadIcon`, 910 sprite-440 file ids) is kept for the day the mask is
  derived. No packet is guessed.

## 4. Findings

### (a) Defects

- **D1 Deflect numbers.** Baseline: 67% chance, 10% of the unreduced damage (the "Deflect Melee"
  page). Draft: 60%, 10% of the blocked half, nothing under ten life points (the "Deflection
  curses" mechanics page). The two wiki pages disagree; the mechanics page is the one that describes
  the mechanism (blocked damage, ten-LP floor) and is kept, both values are recorded, and the JUnit
  that pinned 67% is updated to the kept page. Baseline JUnit failure: 1/28
  (`deflectionThresholdIsSixtySevenPercentAndUsesUnreducedDamage`).
- **D2 Action-bar preset ops 3..10 not routed.** Script 8051 names presets 0..7 on ops 3..10 of
  1430:18; the draft handled ops 1 and 2 only.
- **D3 Left-click highlight script unbound.** `Prayer.refreshLeftClickOption` runs client script
  1023 (the 950 script that 974 calls from 1890:81/:90, sha `08eca668...`); it is not in the binding
  table's `scripts`, so the dispatcher drops it and the editor's "This preset / Last used" highlight
  never shows the saved choice on open.
- **D4 Berserker probability.** `random(100) <= 15` skips 16% of decay steps (about 19% longer on
  average), where the wiki says 15% longer.
- **D5 No tests, no reports** in the draft: quick prayers, the editor, persistence (tag 17), the
  curse effects, Soul Split, Redemption, Retribution/Wrath are all untested.
- D6 (minor) `Prayer.usePrayer` still emits the 910 script 10624 and `refreshCurrentPreset` the 910
  varbit writes for a native player; both are on bound ids or are counted drops, harmless.

### (b) Missing content the framework supports

- **B1 Quick prayers**: action-bar button (ops 1, 2, 3..10), list controls, editor (create / edit
  name / delete / select / type / left-click option / grid toggles / close / modal X), activation
  of all selected prayers through the existing `Prayer.switchQuickPrayers` with the native entry
  swap, drain of every activated prayer through the existing per-prayer timers, persistence in
  feature tag **17** (`Native950QuickPrayers.encode/decode`, at most 75 bytes, fail-closed).
- **B2 Curse effects in native combat**: the draft's `Native950CombatPrayer.outgoing` (saps,
  leeches, Turmoil family, Soul Split), `npcAccuracyLevel/npcDefenceLevel/npcDamage`,
  `redemption`, `deathDamage`, hooked from `Native950MeleeCombat` main-hand, off-hand, NPC-attack and
  player-death sites, and `Prayer.pruneNativeLeechBoosts/addNativeLeechBoost`. Stat-only: no 910
  animation, graphic or projectile ids are sent. Drain cadence: one step per damaging hit (the retail
  rate is "1 to 3 minutes of continuous combat" and is not published exactly) - stated approximation.
- **B3 Tests and reports** (D5).

### (c) Out of reach (documented, not built)

Overhead icons (3.5); Smite, adrenaline/run-energy leeches, Light/Dark Form, Superheat Form,
Chronicle Attraction, Soul Link, Teamwork Protection, Fortitude, the fourteen Necromancy rows
(3.4); PvP variants of every curse (#30). The name drop-down of the editor (1890:23/:99) is a
client-side drop-down whose pick the 910 engine read from 1477:822; no 950 packet evidence for that
pick exists, so a create/save without a verified pick uses name slot 1 ("Melee") and the draft's
1477:822 branch is kept only as a harmless listener (documented as unverified).

## 5. Plan (priority order)

1. Commit this audit. 2. D1 test update, D2, D3, D4. 3. Tests: `Native950PrayerBookAcceptance`
(quick prayers through `Native950Interactions` with decoded wire bytes, persistence round trip),
`Native950CursePrayerAcceptance` (new: real native combat with a cache creature - leech drains and
boosts, Soul Split heal, Turmoil, deflect return, Redemption, Retribution), JUnit
`Native950QuickPrayersTest` (tables, varp layouts, encode/decode bounds) and additions to
`Native950CombatPrayerTest` (Soul Split formula, Redemption, death damage, drains). 4. Regressions:
`Native950PrayerFourthPassAcceptance`, `Native950MeleeAcceptance`, `Native950LifeSignsAcceptance`,
the three prayer JUnit classes. 5. Report `reports/top50-prayers-2026-09-20.md`.
