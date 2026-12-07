
## Resumed checkpoint â€” 26 September 2026

- Promoted only the six coherent AoD classes from scratch into active game source. Fresh Changed compile passed325 Java sources into `out/aod-current`; no stale scratch Nex files were promoted.
- AoD native encrypted normal/duo full-kill, spectator exclusion, practice/death and elemental execution checkpoint passed57 checks. Added subsequent focused Praesul/icicle checks; see latest `out/aod-current/Native950AodAcceptance.log` for final count.
- Fixed a frozen reaver skipping its one-minute sacrifice deadline, explicit blood-sacrifice/mark defensive and Immortality bypass, and crystal-perimeter arena bounds. Chest-history advancement now follows delivered collection-log custody rather than a premature unverified state write.
- Praesul use current ability coefficients from fresh Wiki API snapshots. NPC-specific damage and post-March2026 applicability remain unpublished and are explicitly disclosed in the AoD resource `LIMITATIONS.md`; this is not a live-RS3-fidelity claim.
- Nex persistent Glacies freeze now lasts until Freedom or encounter/death/leave cleanup. `Native950NexAcceptance` passed68 checks, including an actual Glacies hit, persistence beyond ten ticks, and encrypted Freedom clearing it. Previous key/door/purchase/repair/five-phase proofs remain passing.

## Resumed checkpoint 2026-09-26: AoD, Nex and Solak

AoD coherent six-file promotion: current native acceptance63 PASS (`out/aod-current`); current Praesul ability loop added after fresh Wiki ability fetch, perimeter/mark/reaver timeout/defensive bypass and premature reward-state defects fixed. Nex native acceptance68 PASS with Glacies indefinite bind until Freedom/cleanup. Scratch legacy Nex files were not promoted.

Solak six-file rewrite promoted to active source, backed by13 current profiles, verified cache definitions and three pet rows. Real Merethiel/Perdita Lost Grove map-splice corrected. Added narrowly scoped atomic successor reward replacement and owned-ground claim helper; only Solak currently calls them. Narrow Food/Potions Withering guards preserve native consumption and boosts. Fresh `Build-Port-current.ps1 -Changed -Label solak-current` compiled350 Java sources and Native950SolakAcceptance75 checks passed. Test covers full solo progression, real NPC/item/action-bar interactions, separate mind realm, independent persistent claim, pet unlocks, full inventory bank/clue fallback, duo scaling/rootling conversion, native stun cancellation and conscience-loss practice wipe. The fresh Changed build includes all active co-agent source changes at that checkpoint.

Solak functionality is now reviewable; precise visual/numeric fidelity is not complete. `resources/native950/bosses/solak/LIMITATIONS.md` explicitly lists unpublished authored timings/coordinates/scaling and unresolved asset/HUD/EAB/luck/quest dependencies. No commits, primary integration, live server or real player changes.

### Telos rewards and trove checkpoint

`draft-telos-resume/Native950BTelosRewards.java` and `Native950BTelosRewardsAcceptance.java` compile with coordinator's three encounter drafts.39 isolated native reward/UI checks PASS (`out/telos-rewards`), with real1771/797 controls, persisted normal/luck chests, Continue/Claim, death retention, replay/stale refusal and Tess unlock. Awaiting coordinator's coherent full Telos promotion. Shared helpers now compose reward custody + BossState + Enrage into one feature commit, and Telos module budget512 supports its secondary chest. Full caveats are `resources/native950/bosses/telos/REWARD-LIMITATIONS.md`; common weights/scaling remain explicitly provisional, and native32-bit economy bounds preserve rather than overwrite prior state.

Fresh Solak build regression: AoD63, Nex68 and BossRewards266 PASS in `out/solak-current` after Solak75. The earlier AoD57/42 counts are superseded by63.

### Dominion Sunfreet checkpoint — Tower still unfinished

Four coherent classes promoted after62 native checks; current Wiki admission/combat/safe-death rules, actual ground/flight actors, original1164/1170 selectors and atomic hard4250factor/1TowerKC. Narrow native prayer/familiar/ultimate gates preserve existing quest restrictions. Full acceptance, unresolved rewards/modes/roster and numeric/presentation caveats are in resources/native950/bosses/dominion-tower/LIMITATIONS.md. All60cache scenario structs extracted for further work; current stats override stale cached summaryHP. This does not complete Dominion Tower.

DoubleNomad Special4 promoted after86 combined native checks, including native large-pillar SoulBlast cover, consecutive actual actor deaths,2930factor/oneTowerKC, quest reward isolation and originalUI/exit. Tower normal modes/60scenarios/other7specials/rewards remain unfinished. See draft-dominion-resume/SCENARIO-COVERAGE.md.

Scope correction26September: legacyTower actually has12 custom opponents;5 are authentic Tower opponents (Elvarg,EvilChicken,Bouncer,BlackKnightTitan,Barrelchest),7 GWD/Jad/KBD/CE copies already port in their proper arenas. Finish those5 plus native Endurance/Freestyle/rewards; preserve testedSunfreet/doubleNomad extras. The60cache-scenario inventory is NOT required new950content. Missingcache-only modes/scenarios remain unavailable. Confirmed by coordinator after broad npc/content/questcontroller source search.


## Dominion five-opponent lifecycle and rewards,26September2026

Promoted the coherent seven changed/new Tower files from draft-dominion-resume; nine active classes total. Current resources11profiles, native plain/small-pillar/large-pillar maps, original1173Endurance/1168Freestyle, no customGWD/JadTower copies. Special regression87PASS and normal/reward96PASS in out/dominion-normal. Fresh Changed compilation393 Java sources plus Special87/Normal96 native suites also PASS in out/dominion-normal-landed. The96checks include all five real actor kills,25actual Endurance floors,250/1m bounds, safe deathretainedFactor, originaldoor/stairs/bank/Check-DF paths, Freestyle noKC/Factor, atomic custody and partialclaims, quoted1:1XP exactonce, current75skill/Necromancy eligibility, and medallion effects/dailyteleports. See resources/native950/bosses/dominion-tower/LIMITATIONS.md for exact source revisions and provisional/unsupported values. Root approved retaining legacy numeric policies where Wiki/cache do not publish replacements; no customdonatorboost. Crossbow25floor unlock is tracked but itsclaim is unavailable pending Tower-only/charge binding, rather than exposing unrestricted freeT90. Random reward/physical XPbook/chest168 rendering/wornmedallion Rub/logoutautodelivery remain explicit fidelity gaps.
