# Raksha, the Shadow Colossus - report (bosses10, module 149, branch q/raksha)

## 1. Summary
Raksha is ported natively as a solo AND duo instanced boss in the Orthen Oubliette, reached through the Anachronia
Swamp Fortress door and the Security gate, per the current RS3 wiki (Raksha revid 37182356, /Strategies 37179725,
Transcript 35819855). All four phases, every attack and mechanic on the Strategies page, the phase-4 gate/grate,
shadow detonation with its dome, shattered shadow anima and Inner Power, drops (main, 1/50 unique table, tertiary head),
the Raklette pet (Broken shackle, 1/1,000, threshold 200), Beasts kill count (struct 45051) plus per-mode (solo/duo) kill
counts are built. The wiki has NO hard mode (solo and duo are the two modes; "Kills in each mode are tracked
separately").

**Brief correction:** the brief said Raksha is reached through the Shadow Reef (module 134). The wiki says otherwise
(Raksha "Location", Security gate, Orthen Oubliette pages): the Shadow Reef is Elite Dungeon 3 and unrelated. Module 134
is NOT touched.

Also not on the wiki's current drop table: Greater Barge/Flurry codices (the brief mentioned them); the current uniques
are Fleeting boots, Shadow spike, Greater Ricochet, Greater Chain and Divert ability codices.

Gates: `q_compile_full raksha` OK; JUnit gate OK (3,013 tests = baseline 3,002 + 11 new); acceptances
Native950BRakshaAcceptance (64 checks), BossSeam, BossData, BossRoster, BossRewards, BossWorld all PASS; Raksha
acceptance passed 4 consecutive runs; negative control on master fails before its first scenario
(`NoClassDefFoundError: Native950BRaksha`); `q_check_eol raksha` = 0 rewritten files.

## 2. Identity and data (R/bosses/raksha)
| role | id | notes |
|---|---|---|
| Raksha (fight, kill id) | 27352 | 800,000 LP solo / 1,600,000 duo; acc 3862/3862/4756; armour 2178; aff 55/55/65/55; speed 5 (cache p14=2 recorded as disagreement) |
| shackled / subdued | 27351 / 27353 | dormant start form (transform to 27352) / placed after the kill |
| shadow anima pool | 27354 | 1,000 LP, lvl 50, attackable |
| shadow manifestation | 27355 | 10,000 LP, lvl 160, melee 768, acc 2178 |
| shadow energy orb | 27356 | "Expel" |
| Raklette pet | 27360 (struct 45049), token 51102, log item 51101 | |
| surface door | 118552 @5630,2127,0 (multiloc varbit 48704: 118553 Unlock / 118554 Enter) | |
| stairway | 118555 @5702,2847,1 | |
| Security gate | 118556 @5759,2844,1 (Enter / Join instance / Rejoin last instance); instance 118557 (Exit / Quick-exit) | |
| gate blocker | 118560 @5759,2845,1 (hidden while the gate is open) | |
| records | Beasts struct 45051, log 3819 | |
Files: identity.properties, profiles.tsv (5 forms), attacks.tsv (15 attacks + 55 cited constants), drops.tsv +
drops.properties, pets.properties, pins.properties (74 cache pins), presentation.tsv (2 TRANSFORM, 2 LOC, 28 SEQ
allow-list rows), fx.properties (presentation roles, all unbound), LIMITATIONS.md.

Instance: whole copy of chunks x 715..724, y 352..359, plane 1 (antechamber + oubliette), arrival 5762,2847,1, exit and
grave 5757,2847,1 ("Outside the security gate"), free, 1 hour, solo spec maxPlayers 1, duo spec maxPlayers 2.

## 3. Mechanics -> implementation -> proof
| wiki mechanic | implementation | proof |
|---|---|---|
| access: door, stairs, gate, Join/Rejoin | Native950BRaksha acceptsObject/useObject, entrance row for 118556 | acceptance 3-12, 45, 55-56 |
| break free on approach | shackled 27351 -> 27352 within 10 tiles; roused lines | acceptance 13-14 |
| auto-attacks: never the same style twice in melee, ranged/magic at range, both players in duo | `auto()` | acceptance 16; JUnit W (out-of-melee pool even) |
| tail sweep / trampling charge 5,000 soft typeless, 3 s stun+bind, prayers disabled | `tailSweep`, `charge` (straight path) | acceptance 17-18 |
| pools: 3 (6 duo) per sweep/charge, 8 at P2/P3 transitions, 1,000 LP | `drip`, `spawnPool` (4 crane clusters) | acceptance 19-20, 24, duo 58 |
| siphon: P1-2 at energy waves (5,000 each), P3 before each special (2,500 each), +5 % anima | `siphon` | acceptance 21, 32 |
| shadow infused power (+100 % at 100 %) / hide (-25 % at 100 %) | `powerAt`, `hideAt` | JUnit, acceptance 22 |
| energy waves: 5 x 3,000 magic, 90 % damage reduction | `energyWaves`, `incoming` | acceptance 21-22 |
| phase floors 600k/400k/200k (duo x2) | `incoming` clamp + `advance` | acceptance 23, 30, 33; JUnit |
| colossal stomp: 4 rocks per player, 5x5 | `stomp` | acceptance 25 (message) |
| mind flay: 2-5 orbs, 600/tick, 3,000 each at 8 s, Expel option | `mindFlay`, `expel`, module handlesNpc/visible | acceptance 26-28 (encrypted Expel clicks) |
| shadow bomb / bombardment 3 + anima/25 (max 7), 6 s stun+bind, 5x5 cloud 800 +400/tick to 2,000 for ~30 s | `singleBombs`, `bombard`, `bomb`, `tickClouds` | acceptance 29; JUnit (counts, cloud damage) |
| shadow manifestation per player (drain 3 / overload, frenzy armour break) | `Manifestation`, `manifest` | acceptance 31 |
| P4: manifestations die, Keeper opens gate, Raksha trapped on the grate, heals to 400k, blocked 5x5, gate closes | `beginPhaseFour`, `tickPhaseFourEntry`, gate hide/restore | acceptance 33-36 |
| shadow detonation: dome 10,000 + per-% health, fragments 15/30, collected within 3 tiles, Inner Power +10 %/stack 30 s | `detonation`, `shieldHit`, `spill`, `collectFragments` | acceptance 37-42 |
| hide behind a post, else instant death | line of sight through the projectile-clipping posts | acceptance 43-45 |
| player death / nobody left -> reset to shackles | `playerGone`, `resetFight` | acceptance 46-47 |
| kill: KC, solo-mode KC, reward in front of the projector per player, subdued, back to confinement | `died`, `rewards` | acceptance 50-56 |
| duo: join by name, 1.6M LP, 6 pools, dome 20,000 | duo spec | acceptance 57-61 |
| free-running rotations through phases 1-3 with no hook failures | ROTATIONS | acceptance 62-63; JUnit rotations |
| drops: main 100/100, uniques 1/50 (boots 5/13), head 1/500, light animica with dark | drops.tsv, `rewards` | JUnit dropTableRates; acceptance 52 |

## 4. APPROXIMATED and LIMIT rows
See `resources/native950/bosses/raksha/LIMITATIONS.md` (APX-raksha-1..19 excluding 9, plus the code-level rules).
Main APPROXIMATED: attack delays; "around" damages taken as fixed values (5,000 / 6,000 / 3,000 / 1,500); rockfall
3,000 (unpublished); bombardment/wave/rock spacing 2 ticks; frenzy after 4 attacks; overload -25 ticks; armour break
50 ticks; dome 500 per % (wiki "400 or 500"); detonation charge 30 ticks; wake 10 tiles; phase-4 lure 20 ticks;
confinement 10 ticks; pool spots; reward tile 5746,2837; energy-wave centre 5778,2845; solo/duo dialogue.
Main LIMIT: no Raksha animations/projectiles/graphics (roles of 950 sequences 33700-33720 and spot animations 7390-7413
unproven; `fx.properties` binds them after a live check); invisible clouds/markers/rock warnings; charge and walk to the
centre are instant repositions; standard hitbar instead of the dome HUD; no buff icons; Inner Power auto-activates (no
extra action button); Freedom/Anticipation interplay only via framework defaults; tier-4 luck not modelled; Keeper as
game messages; quest 467 not native (satisfied; varbit 48704 set to the "Enter" child on login).

## 5. Shared-file insertions
- `Native950BossModuleTable.java`: one row `{149,"raksha","Native950BRaksha",128}` (marked `// BOSSES10 raksha:`), CRLF kept.
No other shared file touched (quest gate 467 is not in `quest-gates-950.tsv`: `Native950BossQuestGates` treats unknown
keys as satisfied and logs one stderr line - add a row there when the quest lands).

## 6. Tests
- JUnit `Native950BRakshaTest` (11): attack numbers, speed, prayer fractions, cloud growth, bombard/orb counts, power/hide,
  phase floors, dome health, rotations vs wiki tables, out-of-melee pool frequency (seeded), drop rates.
- Acceptance `Native950BRakshaAcceptance` (64 checks) as in section 3; real encrypted door/stairs/gate/Attack/Expel/
  Quick-exit/Join clicks and text input; manual ticks; scripted RNG.
- Framework acceptances BossSeam, BossData, BossRoster, BossRewards, BossWorld: PASS on the branch build.
- JUnit gate: OK (3,013).

## 7. What still differs from the wiki
Visual presentation (section 4 LIMIT); exact timings/"around" damages (APPROXIMATED); Inner Power activation; the
instance interface; the open-gate model; the Keeper as chat; mind-flay orbs never spawn on the player's own tile (the
engine's reach rule would make them unclickable while held) and the hold ends when no touching orb is left;
defensive-ability interplay; Raksha's smaller movable hitbox; achievements not built.

## 8. How to reach the boss in game
Walk to the Anachronia Swamp Fortress door at 5630,2127 (south-west ruins near Laniakea) -> "Enter" -> follow the corridor
around into the antechamber -> Security gate "Enter" -> choose solo or duo. Shortcut: `;;nxt boss raksha tp` (lands at
5757,2847,1 just outside the gate). Partner: gate "Join instance" and type the owner's name. Walk east toward the
shackled Raksha to start.

## 9. LIVE checks needed
1. The surface door shows "Enter" (varbit 48704 = 41) and the gate options/dialogue appear.
2. Raksha renders shackled, becomes visible when approaching (15-tile view distance), transforms and is attackable.
3. Identify the sequence roles (33700, 33702-33720) and spot animations (7390-7413) and fill `fx.properties`.
4. Pools, mind-flay orbs (per-player visibility, Expel clicks while held) and the manifestation render correctly.
5. Phase 4: the gate opening lets players walk through; Raksha on the grate blocks tiles; posts hide from the
   detonation; fragments appear as ground items and are absorbed within 3 tiles.
6. Reward items appear in front of the antechamber projector for each player; KC message; pet token Inspect unlocks
   Raklette.
