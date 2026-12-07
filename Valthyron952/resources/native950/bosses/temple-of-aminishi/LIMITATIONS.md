# Aminishi source decisions and outstanding work

Current RS3 Wiki revisions fetched 2026-09-26; raw API snapshots in the port evidence directory. All numeric profiles are current Wiki first.

- Crystals are passive profiles: all attack accuracies and speed are 0; the internal non-attacking scheduler uses 1 tick. Wiki armour110 remains authoritative. Solo LP150000, scaled to100000+50000*participants (halved in Story). Cache combat params disagree and are listed in profiles.tsv.
- Thrashing water unpublished attack/defence levels inert1; explicit Wiki accuracy2458/armour850 own actual hit chance.
- Goku Wiki magic primary has acc_magic0 and acc_ranged2343. Use cache magic2343 as an explicit provisional correction (Wiki typo), not a zero-accuracy combatant.
- 25584 appearance variant inherits 25583 Wiki profile; 950 identity and placement confirmed, independent variant stats unpublished.
- 25597 appearance variant inherits 25596 Wiki profile; 950 identity and placement confirmed, independent variant stats unpublished.
- 25611 appearance variant inherits 25610 Wiki profile; 950 identity and placement confirmed, independent variant stats unpublished.
- 25613 appearance variant inherits 25612 Wiki profile; 950 identity and placement confirmed, independent variant stats unpublished.
- 25590 appearance variant inherits 25589 Wiki profile; 950 identity and placement confirmed, independent variant stats unpublished.
- 25594 appearance variant inherits 25593 Wiki profile; 950 identity and placement confirmed, independent variant stats unpublished.
- 25595 appearance variant inherits 25593 Wiki profile; 950 identity and placement confirmed, independent variant stats unpublished.
- Animation presentation for updated animaya humanoids remains unverified; no old incompatible sequence is sent. Profiles retain attackAnim=-1 until semantic 950 bindings are established.
- Room mob/miniboss ability rotation timings not published; reviewed910 ordering may be used with explicit APX labels.
- A playable module is now registered. Native acceptance passes 166 checks; this does not establish full RS3 fidelity. Remaining gaps below prevent a completion claim.

Placement correction: room actor101, Cloaked zealot25613, moves from legacy4513,9113,1 to verified clear950floor4514,9113,1 because current barrier111700 clips the old tile. Sea crocodiles retain authored aquatic footprints even where the land collision is blocked.


## Resume validation � 2026-09-26

Promoted eight native Aminishi classes after 166 native checks and 11 JUnit tests. Current source includes normal/Story entry, five sections and upper visual layer, all 277 room placements, four random minibosses (five under spotlight), all three encounters, linked gates, checkpoint travel, independent boss records, group-size reward snapshots, loot chest custody, shared native tokens, and saved run reconstruction.

Menaphite guard captain25626 was moved from legacy4664,9103,1 to verified clear4663,9103,1. Arhat paragon25630 retains an explicitly aquatic blocked-home allowance, like the ordinary Arhats. All13 miniboss footprints passed native placement. The bridge-lowered Seiryu collar uses runtime source plane1,y8985; source plane2 is only its upper visual copy. Both native shackle objects support timed8-tick travel in either direction. Wake cancels an unfinished climb so its callback cannot leave a player on the inaccessible collar.

## Still incomplete / provisional

- Room and miniboss EoC rotations are incomplete. Current scripts implement basic profile attacks, healer support, zealot summons, and a provisional Sakadagami Combust/auto/Impact ordering. Other published abilities still need their own scripts. Generic humanoid attack animations remain omitted where the 950 animaya binding is unverified.
- Guardian flame telegraph10ticks, splash/spout cadence and cone geometry, Masuta clone/Pulverise/tsunami cadence and some magnitudes, and Seiryu hand/tendril cadence and cone dimensions are reviewed910 approximations. They are not claimed as published Wiki timings. Actual gameplay/visual comparison remains outstanding.
- Guardian health HUD bar, Masuta ground/clone animations and spinning render, Seiryu shackle jump animation and damage batching are absent. Damage during a climb currently lands normally, instead of accumulating into one landing tick. Damage dealt by a climbing player to Seiryu or a crystal is ignored, as Wiki requires.
- Seiryu currently spawns two waves of six enigmas. Wiki documents more enigmas when multiple players remain on the main platform, but does not publish the exact scaling. That extra-player branch is not implemented. The provisional breath safe-strip boundary and full abandoned-fight crystal reset need further gameplay evidence.
- Owner logout while a guest continues updates the detached owner Player object and current members. It does not force an offline character-store rewrite. Guest state is persisted normally; the offline owner may resume older progress after a process restart.
- Dungeoneering XP per damage remains unpublished in the current Wiki. No invented XP rate is awarded. Spotlight currently adds a fifth miniboss; +25% Dungeoneering XP is not yet integrated. The20% death reclaim discount is integrated as a saved death-row flag, including across spotlight rotation (native acceptance and68 death regressions passed).
- Quest247 Curse of the Black Stone is an AUTO access gate while its quest module is unavailable. AUTO admits the upgrade purchase under the established project policy, but does not grant its10% damage reduction. Actual saved quest completion is required for that reduction. Admission quest224 Impressing the Locals uses the same established AUTO policy.
- The shared750000-token chest upgrade, native Marmaros Talk-to purchase, bank and last-preset paths exist. Bank/no-healing and last-preset loading passed encrypted chest actions. External chest teleport network and final trilogy reward are not implemented.
- Primary current-Wiki loot, charms, base RDT, trophies and ED pet thresholds exist. Spirit gems, effigies, Mimic conditions, Dungeoneering master cape and luck effects are incomplete. High-killcount book/treat weighting needs further review. Duplicate already-unlocked pet token crumbling is not implemented.
- Actual unsafe Story death, recovery, escrow and persistent spotlight reclaim pricing passed native acceptance. The actual outside grave, Death office portal and encrypted Continue after recovery also passed. Logout with guests, gate restoration on final instance release, and Masuta revive callback still require dedicated native acceptance.
- The chest overview and chest upgrade Wiki pages differ about default auto-collect double chance. Current implementation follows the upgrade/Elite Dungeons overview:20% with auto-collect off; upgraded20% boss/5% other with it on; no default auto-collect double chance.

The full requested all-boss port remains unfinished, including ED2 and ED3. These gaps must not be replaced with a claim that resources or passing smoke tests equal authentic completion.

Story remains follow the specific current boss/miniboss drop tables: Guardian and Masuta, plus Oyu25631/Menaphite guard captain25626/Yukimura25629, still drop bones. This is a deliberate resolution of the generic Elite Dungeons overview wording that says only lore books. Normal room mobs still drop nothing in Story. Guardian remains/overflow are placed on verified clear4743,9148,1 instead of its blocked pool centre4743,9139,1.

Latest bounded follow-up: out/ed2-foundation/Native950BossAminishiAcceptance.log, 166 native checks; shared Changed compile passed 364 Java files before ED2 drafts. No claim of full fidelity.
