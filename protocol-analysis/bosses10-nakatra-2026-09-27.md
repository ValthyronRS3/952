# Nakatra, Devourer Eternal - bosses10 report (module 148, key `nakatra`, branch q/nakatra)

## 1. Summary
Nakatra is built natively on the 950 boss framework as the Sanctum of Rebirth's final boss. The instance runs from the
platform before her arena; the wiki says "Returning to the dungeon continues from the platform before Nakatra's arena".
It covers all four phases with the rotation table, every special attack, the adds, the Shadowsands and Barrage, the
Sanctum Shockwave, Devourer's Corruption, phase 4 Soul Split, normal-mode Divine Protection with Icthlarin's rescue,
hard mode, the per-player treasure chest (relic, commons, uniques, tertiaries, pet), kill count, the hard-mode unlock and
the completion messages.
Gates: `q_compile_full` OK; JUnit gate OK (3,015 = baseline 3,002 + 13 new); `Native950BNakatraAcceptance` PASS (110
checks); the BossSeam, BossData, BossRoster, BossRewards and BossWorld acceptances PASS; `q_check_eol` 0. The negative
control fails on master: the acceptance's classes run against master `out/base` throw `NoClassDefFoundError:
Native950BNakatra` at "module 148 loaded".

Sources: the dossier `status/nakatra-dossier.md` with every page and revid. The main ones are Nakatra, Devourer Eternal
37176423; Sanctum of Rebirth/Strategies 37180951; the Hard Mode page 37176137; Transcript:Nakatra 37033700; and
Transcript:Sanctum of Rebirth 36478182.

## 2. Identity and data
| role | id |
|---|---|
| Nakatra normal / hard | 31103 (size 3) / 31111 (size 1 in the cache; stats = infobox HM version) |
| Nefthys normal / hard | 31104 / 31112 (HM armour: cache 3100, wiki 2178 kept and acknowledged) |
| scarab healer, volatile akh | 31096, 31097 |
| Avatar of Amascut, feline akh, gorilla akh, soul storm, soul fragment, Mekhat | 31105, 31106, 31107, 31108, 31109, 31136 |
| Beasts struct / log / pet | 50090 / 13651 / Neffie NPC 31134 (struct 50086), tooth 57168, log item 57167 |
| locs | Gap 130678 @5663,1351,1 (Cross); Stream 130675 @5663,1322,1 (Escape); chest 130664; portal 130677; floor glyphs 130697-130701 (varbits 55758-55762); display glyphs 130702-130705 (varbits 55763-55766); entrance 130744 @1007,9632,0 |
| map | arena x5650-5676 y1356-1382 plane 1 (region 22549); Shadowsands bowl x5653-5685 y1488-1511 plane 0 (region 22551); template = chunks (704,164) 8x12 plane 1 + (706,186) 6x4 plane 0 |

Data files are in `resources/native950/bosses/nakatra/`:
- `identity.properties`
- `profiles.tsv`: 8 forms
- `attacks.tsv`: 14 attacks and 59 constants, each with page, section, revid and a quote
- `loot.tsv`: the drop tables from the wiki and Template:Sanctum of Rebirth common drops rev 36960822
- `pets.properties`: 1/400, hard mode 1/240, threshold 80
- `pins.properties`: 79 SHA-256 pins
- `presentation.tsv`: 6 LOC rows
- `LIMITATIONS.md`

## 3. Mechanic -> test table
| wiki mechanic | implementation | proof |
|---|---|---|
| Access: platform, Gap "Cross", Stream "Escape", portal out | module objects | acceptance: encrypted Enter + dialogue, Cross, portal |
| LP scaling 800k per player, HM x1.5 | `start()` | acceptance: solo 800k, duo 1.6M, HM 1.2M |
| Autos every 5 ticks (HM 4), style switch after specials | rotation engine | acceptance: opening AUTO, AUTO, SOULFIRE; HM auto 4; JUnit shape |
| P1 / P2 / P3 / P4 rotation tables | `P1..P4` step arrays | JUnit `rotationShapeMatchesTheWikiTable`; acceptance history |
| Soulfire Waves (two variants, 3 ticks, HM both 3 ticks apart) | `soulfire`, geometry lanes | acceptance: lane hit on tick 3, middle lane safe; JUnit lanes |
| Sanctum Hieroglyphs (4 ticks, HM 3; dodge resets Dive, Surge, Escape and Bladed Dive; hit = defensive reset 10) | `hieroglyphs`, `strike` | acceptance: dodge message, damage, defensive lock; JUnit |
| Obliterate (7 ticks, 14,400; HM 3 hits) | `obliterate` | acceptance: nothing on ticks 1-6, 12,840 LP on tick 7 |
| Phase thresholds 80 % / 40 % with a nullified overflow | `incoming` clamp and immune window | acceptance: 640k clamp and immunity; 320k clamp |
| Summon Scarabs (immune until stunned; healer walks 15 ticks, charges 40, heals 2x its remaining LP; volatile 2+50 ticks, explosion) | `Native950BNakatraAdds` | acceptance: immunity, stun message, walk, explosion at tick 52, heal |
| Summon Nefthys (2 per player, 60k, howl 24 ticks = +25 stacks, adjacency disrupts, distance reduction, prayer disable), Heal Nefthys | Adds NEFTHYS, `healNefthys` | acceptance: 2 x 60k, +50 from two howls, Nakatra immune |
| Soulfire Crosswave | geometry | JUnit |
| Shadowsands Devour (drag, +2 stacks, per-player storm, 2 felines, 3 fragments, return, 50-tick avatar instakill) | `drag`, `release`, `recover`, `leaveSands` | acceptance: solo and duo flows, owner-only storms, timeout at 50 ticks |
| Barrage (glyph puzzle; 8 ticks; missing glyph protects; greatly reduced damage while charging; stun 19, HM 9; HM +50) | `barrage`, lair-state varbits | acceptance: protection message and no damage, 19-tick stun with no attacks; JUnit puzzle |
| Sanctum Shockwave (5 rings, 2 bursts, +2 stacks x9, autos at 4 ticks, then Obliterate) | `shockwave` | acceptance: follows the stun, +18 stacks; JUnit rings |
| Devourer's Corruption (+1 %/stack, cap 1000, HM 200 start) | `scaled()` factor | acceptance: HM starts at 200 |
| Soul Split in phase 4 | onLand heal | JUnit heal bands |
| Divine Protection, Recently Resurrected, Resurrection Sickness, 4th death / avatar -> "Icthlarin brings you to safety." | `Native950BNakatraDeath` + MeleeCombat hook, `safeDeath` | acceptance: revive and -1 stack, immunity, x0.25 damage, avatar death keeps items and lands outside |
| Rewards: per-player chest, KC, unlock, messages, pet | `Native950BNakatraRewards`, `completed()` | acceptance: KC +1 (both duo players), messages, container, chest claim; JUnit rates (W, 200k seeded rolls) |
| Hard mode (unlock after a normal clear) | `start(p, true)` | acceptance |

## 4. APPROXIMATED and LIMIT rows
The full list is in `resources/native950/bosses/nakatra/LIMITATIONS.md`.

APPROXIMATED:
- Damage ranges not published exactly: soulfire, hieroglyph, shockwave, Obliterate minimum, volatile, Barrage.
- The quad life-points cell (3.2M is used because the wiki cell contradicts itself).
- Threshold immunity length, the "Be obliterated!" timing and the phase 3 spacing.
- Nefthys: the prayer-disable chance and the distance model.
- Barrage damage reduction and the hieroglyph safe-square count.
- Special recovery, auto flight time, and all spawn, chest and portal tiles.
- Lane, crosswave and ring widths; the hard-mode shockwave speed.
- The group-size moment, per-player loot, and the NPC Soul Split rate.

LIMIT:
- No 950 evidence for Nakatra's animations, projectiles or spotanims, so there are no attack visuals, floor telegraphs or
  gold tint. Players see chat lines, messages and the cache glyph multilocs.
- The wall glyph lighting is not driven.
- Adrenaline, howl and charge bars are not shown.
- No buff icons or pop-ups, and no Soul Split head icon.
- Typeless hitsplats are counted refusals on the wire (enumerated "hits" in the acceptance).
- Soulfire does not remove Barricade. Barricade does not block Soulfire or Barrage (explicit interactions).
- Not built: tier-4 luck rates, the Devourer aura at 100 hard-mode kills, achievements and Mekhat's dialogue.

## 5. Shared-file insertions
- `Native950BossModuleTable.java`: row `{148,"nakatra","Native950BNakatra",128}` (marked BOSSES10 nakatra).
- `Native950MeleeCombat.java` `playerDied`: one line after the life-signs revive,
  `if(Native950BNakatraDeath.revive(player)){Native950BossCombat.playerRevived(player);return;} // BOSSES10 nakatra: ...`.
  It is active only for members of a Nakatra fight.
- The kezalam agent adds a similar Divine Protection line for its own fights. The two can coexist, or be folded onto
  `Native950BKezalamSanctum` at merge.
- Glyph varbits go through the existing `Native950BossLairState.register/set`; `Native950BossPresentation.var` rejects
  unbound 947 varbits, so it is not used.

## 6. Sanctum hub (kezalam)
This follows `status/sanctum-hub-contract.md`; the split is recorded in `status/nakatra.md`.
- While no "kezalam" module is registered, nakatra claims 130744 "Enter" as interim access (normal, hard, rejoin).
- Once kezalam is loaded, nakatra does not claim 130744. Kezalam forwards `useObject(p, 130744, 1)` and nakatra starts
  the mode from kezalam's run word (slot 0: mode = v & 15, stage 2).
- This forwarded path is not exercised in this branch (the kezalam module is absent here). It must be checked after the
  merge.

## 7. What still differs from the wiki
- Timings between specials, attack visuals and floor telegraphs; see section 4.
- The hieroglyph safe pattern is random rather than read from the wall glyph shapes.
- Soulfire waves hit the whole lane at once rather than sweeping.
- Barrage hits land together.
- Gorillas hit once every 4 ticks rather than in bursts.
- Group loot is per player.

## 8. How to reach it in game
- **Now (merged without kezalam):** click "The Sanctum of Rebirth" (1007,9632, beside the Um gondola landing), choose
  "Nakatra, Devourer Eternal (normal mode)", walk to the Gap, then Cross. `;;nxt boss nakatra tp` goes to the outside
  tile (1010,9630). Hard mode appears after one normal kill.
- **After the kezalam merge:** through the Sanctum run ("Continue to Nakatra's arena").

## 9. Needs a LIVE check
- The glyph multilocs show the right hieroglyphs per player (varbits 55758-55766 via LairState).
- Instanced map rendering of both copies: the plane 1 arena and the plane 0 Shadowsands. The view distance to the
  avatar and display glyphs from the arrival tile.
- Size-1 hard-mode Nakatra/Nefthys models look right. `closeProtectionPrayers` updates the client prayer bar.
- The scarab healer's paced walk looks smooth.
- The chest dialogue (Take / Bank) and the portal "Enter" as option 2.
- The kezalam hub forwarding after the merge.
