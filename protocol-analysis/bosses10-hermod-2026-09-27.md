# Hermod, the Spirit of War - bosses10 report (module 145, key `hermod`, branch q/hermod)

## 1. Summary
Hermod is built as a native 950 instanced boss in Rasial's Citadel, from the current RS3 wiki:
- Access: Kharen's gondola (Um Kharen "Travel" -> citadel; citadel Kharen "Talk to" dialogue / "Travel" -> Um), the Chamber
  doorway 127142 ("Enter" -> free timed instance of the whole citadel square for up to 5 players; "Join instance" by owner name;
  "Rejoin last instance"), the instance-side "Exit" doorway 127143 with the transcript's two-step confirmation.
- Fight: the published rotation (4 basics, then smash / basic / smash / 3 basics / summon / 2 basics, repeating), Necromancy
  basic 1,750 max, Obliterate (2,250 max in the 3x3 around the target's former tile, dodgeable, turns protection/deflect prayers
  off), summon of two Armoured phantoms (6,400 LP, melee 1,102) with Hermod immune until both die, immunity to melee / ranged /
  magic / familiars, LP 200,000 per player present at spawn (cap 1,000,000), respawn per instance spawn speed (72/50/27 s).
- Rewards: each damaging member gets their own drop (common x/128 table, Hermodic plate 1/10, animated drumsticks with the 64-kill
  bad-luck guarantee while not owned, Hermod's helmet 1/500), Herman via Hermod's armour spike (1/2,000, threshold 400; Inspect
  unlocks the pet), kill count through Beasts struct 48463 (framework), no rare drop table.
- No hard mode or enrage exists on the wiki for Hermod; none built.
Gates: q_compile_full OK; JUnit gate OK 3,012 (baseline 3,002 + 10 new); Native950BHermodAcceptance PASS (60 checks) and FAILS on
master (14/15 scenarios by name); framework acceptances BossSeam/BossData/BossRoster/BossRewards/BossWorld PASS; q_check_eol 0.

## 2. Identity and data
| what | id / value | source |
|---|---|---|
| Hermod | NPC 30163, size 3, level 732, speed 5, acc 1,386, armour 1,486, weakness Necromancy (cache p2848=37) | infobox rev 37182384; cache params agree (p29/p3/p4 1386, p2865 1486, p14 5) |
| Armoured phantom (Hermod) | NPC 30164, 6,400 LP, level 76, melee max 1,102.5 (stored 1,102), acc 1,132, armour 850, poison-immune | infobox rev 37141374; cache p641=11025 |
| Kharen | NPC 30170 (Um 1080,1810,1; placed at the citadel 861,1732,1 by the module) | "Kharen" rev 37158973, Transcript:Kharen |
| Chamber doorway | 127142 @ 861,1745,1 (Enter / Join instance / Rejoin last instance); exit 127143 | "Chamber doorway" rev 37117582 |
| Citadel | region 3355 (x 832-895, y 1728-1791), world-map area 743 "rasial_fort"; instance copies chunks 104..111 x 216..223, planes 0-3 | cache |
| Instance struct | 47799 (max players 5) | cache |
| Beasts / log | struct 48463 (kills varbit 53283), log 7576 (Hermodic plate, animated drumsticks, Herman) | beasts-progress-950.properties |
| Items | Hermodic plate 55191, Hermod's armour spike 55673, Herman 55671, animated drumsticks 55216, Hermod's helmet 63099 | dumps + wiki infoboxes |
| Pet | Herman NPC 30522, pet struct 48451 (param 5051) | cache; "Herman" rev 37072201 |
| Quest gate | The Spirit of War = quest key 335 (not native -> satisfied) | Native950QuestCatalog |
Files: `R/bosses/hermod/{identity.properties, profiles.tsv, attacks.tsv, drops.tsv, drops.properties, pets.properties,
presentation.tsv, pins.properties (18 pins), LIMITATIONS.md}`; code `C/Native950BHermod.java`, `C/Native950BHermodEncounter.java`,
`C/Native950BHermodLoot.java`, `C/Native950BHermodAcceptance.java`, `T/Native950BHermodTest.java`.

Attacks (attacks.tsv, every row with page, section, revid, verbatim quote):
| attack | numbers | citation |
|---|---|---|
| Necromancy (basic) | 0-1,750, prayer 0.5, rolled vs 1,386, cooldown 5, lands +1 tick (APX-hermod-1) | infobox rev 37182384 |
| Obliterate | 0-2,250, 3x3 (radius 1) at the target's former tile, lands +3 ticks (APX-hermod-2), prayer 0, always hits the area, closes protection/deflect prayers | Strategies rev 37163991 |
| Phantom melee | 0-1,102, prayer 0.5, cooldown 5 | Armoured phantom (Hermod) rev 37141374 |
| constants | openingBasics 4, lifePointsPerPlayer 200,000, maximumLifePoints 1,000,000, phantomsPerSummon 2, obliterateRadius 1, respawn 120/83/45 ticks, drumsticksGuarantee 64, phantomSpawnOffset 2 (APX-hermod-3), obliterateLineTicks 1 (APX-hermod-4) | Strategies / Hermod / Instance / Transcript |

Drops (drops.tsv, rev 37182384): main = Spirit weed seed x7 12/128, Carambola seed x2 6/128, Necrite stone spirit x30 12/128,
Banite stone spirit x30 8/128, Elemental anima stone x100 12/128, Large bladed rune salvage x3 noted 10/128, Small bladed orikalkum
salvage x2 noted 8/128, Tiny bladed necronium salvage x1 noted 6/128, Crystal key x4 12/128, Pure essence x100 noted 10/128, Uncut
dragonstone x8 noted 12/128, Onyx dust x5 6/128, Spirit memento x2 noted 8/128, Robust memento x1 noted 6/128 (sums to 128);
uniques = Hermodic plate 1/10; drumsticks = 1/(65 - KC) while not owned; trophy = Hermod's helmet 1/500; pet via pets.properties.

## 3. Mechanic -> proof
| wiki mechanic | proof |
|---|---|
| Kharen gondola both ways (Transcript:Kharen) | acceptance "Kharen's gondola" (encrypted NPC options + dialogue replies) |
| Chamber doorway starts the encounter; instance for up to 5; no public version | acceptance "no public Hermod; Chamber doorway Enter..." |
| Hermod and Rasial share the doorway | acceptance "shared doorway" (stub Rasial module receives the forwarded choice) |
| 200,000 LP per player present at spawn, cap 1,000,000 | JUnit lifePointsScale...; acceptance (1 player 200k, 2 players 400k after respawn) |
| immune to melee/ranged/magic/familiars; necromancy only | JUnit hermodIsImmune...; acceptance "immune to melee, ranged, magic" |
| opening four basics, then the cycle | JUnit rotationMatchesTheStrategiesPage; acceptance "opening" |
| Obliterate: 3x3 at the former location, dodge by moving 2 tiles, disables protection prayers | acceptance "Obliterate dodged" and "Obliterate taken" |
| summon two phantoms; immune until both die | acceptance "summon"; JUnit phantom tiles |
| each member gets their own drop; KC for every damaging member | acceptance "kill" and the two-player scenario |
| drops table / plate / drumsticks bad luck / helmet | JUnit dropCatalogueMatchesTheWiki, drumsticksBadLuckMitigation |
| Herman (1/2,000, threshold 400; Inspect unlocks) | acceptance "Herman" |
| respawn after the spawn speed; none after expiry | JUnit respawnFollows...; acceptance "respawn after the standard spawn speed" |
| Exit doorway confirmation (Transcript) | acceptance "Exit doorway asks for confirmation..."; Rejoin in the same scenario |

## 4. APPROXIMATED and LIMIT rows
APPROXIMATED (flagged in attacks.tsv / profiles.tsv / presentation.tsv / LIMITATIONS.md):
- APX-hermod-1 basic lands +1 tick, reach 7 tiles.
- APX-hermod-2 Obliterate: impact +3 ticks, prayer factor 0, no accuracy roll, prayers closed without a lockout.
- APX-hermod-3 phantom spawn tiles (two tiles W/E of Hermod).
- APX-hermod-4 smash line timing and uniform variant choice.
- APX-hermod-5 Hermod spawn tile, arrival, exit/grave tiles.
- APX-hermod-6 rotation continues during the phantom phase; no second pair while one stands (wiki "~80 ticks" unreconcilable).
- APX-hermod-7 every damaging member is paid (no minimum share published).
- APX-hermod-8 animation roles (basic 20831, Obliterate 21654, summon 20943, death 21650) inferred inside Hermod's own skeleton set.
- APX-hermod-9 phantom death duration 2 ticks.
- Drumsticks counter uses total KC.
LIMIT: no "Immune" splat (blocked 0 instead); blood reaver exception absent; no basic-attack projectile, no smash smoke telegraph,
no summon graphic (spotanims 7833-7836 unproven); phantom attack/death sequences unidentified; 1591 settings UI unbound (default
Standard instance, no practice toggle); no luck tiers (plate 1/9 at tier 3); quest 335 not native (gate satisfied, no gate-table
row); achievements not tracked; story mode (quests) not built.

## 5. Tests and gates
- `T/Native950BHermodTest` 10/10 OK.
- JUnit gate (gate.sh junit, tree wt/hermod, classes out/hermod-full): OK (3012 tests), 321 suites.
- `Native950BHermodAcceptance`: PASS, 60 checks, 15 scenarios. Negative control on master (acceptance compiled alone against
  out/base, master resources): 14 of 15 scenarios FAIL by name (only "no boss hook failures" passes) - "module registered...",
  "Kharen's gondola...", "...Enter builds the private instance", "immune...", "opening...", "Obliterate dodged...", "Obliterate
  taken...", "summon...", "kill...", "respawn...", "a second player joins...", "Exit doorway...", "shared doorway...", "Herman...".
- Framework acceptances on the hermod tree: gate.sh accept (label hermod): Native950BHermodAcceptance PASS, Native950BossDataAcceptance PASS, Native950BossSeamAcceptance PASS,
  Native950BossRosterAcceptance PASS, Native950BossRewardsAcceptance PASS, Native950BossWorldAcceptance PASS (6/6).
- q_compile_full OK; q_check_eol 0 rewritten files.

## 6. Shared-file insertions
- `C/Native950BossModuleTable.java`: one row `{145,"hermod","Native950BHermod",128}, // BOSSES10 hermod: ...` after pest-queen
  (CRLF kept). No other shared file touched.
- Coordination note for the rasial agent: `temp/bosses10/status/um-chamber-doorway.md` - hermod owns 127142 options 1-3, 127143
  and Kharen 30170 "Travel"/citadel Kharen; "Enter" offers Hermod/Rasial when a module whose key contains "rasial" is registered
  and calls its `useObject(p, doorway, 1)` (the rasial module must not claim 127142 itself); "Rejoin last instance" is forwarded the
  same way when the player has no Hermod instance.
- Suggested follow-up for the coordinator (not done, shared file): add `335 The Spirit of War AUTO https://runescape.wiki/w/The_Spirit_of_War`
  to `R/bosses/quest-gates-950.tsv` (today unknown keys are satisfied with a one-time log line).

## 7. What still differs from the wiki
- The APPROXIMATED rows above (timings, tiles, prayer interaction details, animation roles).
- Visual telegraphs/graphics and the "Immune" splat (LIMIT).
- Instance settings (spawn speed, practice, protection) cannot be chosen until the 1591 UI is bound.
- Luck tiers, achievements, Beasts "teleport" (Home Teleport to Um lodestone) are framework-level.

## 8. How to reach it in game
- Home Teleport / walk to the City of Um lodestone, go north-west to Kharen (by the gondola at 1077,1806) and choose "Travel";
  or `;;nxt boss hermod tp` (devTile = outside the doorway, 864,1743,1). Walk north to the Chamber doorway and click "Enter".
- The War's Retreat / Max Guild boss portals use `portalDestination()` = the citadel gondola deck (864,1733,1) once they exist.

## 9. LIVE checks for the user
1. The four Hermod animations look right for their roles (basic 20831, smash 21654, summon 20943, death 21650); if not, swap roles in
   the encounter constants/profile (presentation.tsv already pins all four).
2. The instance renders the citadel correctly (all four planes copied) and the exit doorway 127143 shows "Exit" in place of "Enter".
3. Kharen appears at the citadel gondola deck and her dialogue/Travel return you to Um.
4. Obliterate timing feels fair (3 ticks to step two tiles away) and the protection prayer icon turns off when hit.
5. Phantoms walk to you and hit (no attack animation expected - LIMIT); Hermod's hits show blocked splats while they live.
6. Death inside the instance leaves the grave just outside the doorway; logout inside returns you outside the doorway.
7. Group: a friend joins with "Join instance" + your name; the next Hermod has 200,000 LP per member present.
