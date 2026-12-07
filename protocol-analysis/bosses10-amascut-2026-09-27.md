# Amascut, the Devourer - bosses10 report (27 Sep 2026)

Branch `q/amascut` (worktree temp/bosses10/wt/amascut), module id 143, key `amascut`. Dossier: status/amascut-dossier.md.

## 1. Summary
Built a native 950 Amascut on the boss framework: Golden Palace entrance (private/join/rejoin), a three-part instance (arena,
four bau prisons, throne room), the full normal-mode fight (phases 1-5) and enrage mode (100/500/750/1,000/2,000/4,000 %, phases
1-7), all minions, the treasure chest with five loot piles, KC (normal and enrage/"hard" separately), pet, Divine Protection,
grave outside the palace. Numbers are data rows with wiki page, revision and quote (attacks.tsv 29 attacks + 52 constants,
enrage.tsv 35 per-enrage rows, loot.tsv 207 drop rows generated from the main page).

Gates: `q_compile_full amascut` OK; JUnit gate OK (3,011 tests = baseline 3,002 + 9 new); acceptances
Native950BAmascutAcceptance (155 checks), BossSeam, BossData, BossRoster, BossRewards, BossWorld all PASS; the Amascut
acceptance also passes with random units 0.3 and 0.8; on master it FAILS (class absent: negative control);
`q_check_eol amascut` = 0.

## 2. Identity and data
- Kill id 18879 (infobox id; 32060 is the quest copy, not a kill id). Forms: 18879, chain 19279, akhs 22679-22685, shadow 22687,
  devoured 22689/22690, engulfing shadow 22691, soul obelisk 32057, Tumeken 32059. Placed NPCs: defeated Amascut 17206
  (Talk to/Leave), echoes 19274-19277 (Liberate), fragment 19278, Tumeken 32056 (Reform), path 22688, light 22686, tears 23175.
- Beasts struct 52079 (kills varbit 58187), log 14225, instance struct 51838 (p3343=18879, p4829=52079, p3387=5).
- Objects: Golden Palace multiloc 133757 (varbit 58246, value 138 -> 133758), outside chest 133751 (varbit 58375 -> 133752),
  arena chest 133750, gateways 133707/133708, altars 133709-133728 (+133753-133756). Arena located by scanning every map
  square: altars in region 8989 (y1919), walled interior x2245-2297 y1922-1943; prisons x2368-2431; throne room 9248.
- 102 cache pins (npcs, objects, loot items, pet, varbits, structs); 15 LOC presentation rows (evidence c: wiki pages);
  pets.properties (Amaskitty 32217, struct 52077, token 59364, log item 59363, 1/500, 1/300, threshold 100).
- Profiles (profiles.tsv) from the infoboxes; cache params agree (accuracy/armour/speed). Explosive scarab affinities
  approximated (wiki N/A; zero means immunity in the framework).
- Shared-file insertion: one row in Native950BossModuleTable (`{143,"amascut","Native950BAmascut",64}`, marked
  `// BOSSES10 amascut:`). Budget 64 bytes (not 128): the field bound is 8,192 and ten bosses10 rows of 128 would exceed it.

## 3. Mechanic -> implementation -> proof
| wiki mechanic | implementation | proof |
|---|---|---|
| Entrance: Golden Palace "Private encounter", "Join", "Rejoin" (EotH treated done) | module + LairState varbit 58246=138, mode menu (normal / 6 enrages) | acc. 3-6, 11, 131-135 |
| Instance: up to 5 players, timer max 5, grave outside | spec maxPlayers 5, timerMaxPlayers 5, grave/exit 3158,2729 | acc. 6, 129-130 |
| Wakes on the first player within 10; intro lines | phase 0 -> begin(); INTRO lines | acc. 15-16 |
| P1 rotation (MMM, tri, swipes, MeMe, scarab, Me, swipes, M, crush, MM, swipes, triple, MeMeMe, tri, swipes, MM) | two counters (style/unit) | acc. 17 (exact wiki order) |
| Forced phase after 160 ticks, "ENOUGH!" | phaseTicks const | acc. 18 |
| Magic orb hits everyone; melee target + 3-tile splash + 10-tile ranged ricochet | auto() | run inside acc. 17 |
| Rapid swipes incl. "stays on the same style" prayer rule | swipes() | run inside acc. 17 |
| Tri-colour (Grovel/Weak/Pathetic orders, 2-tick gap; 500%+ wrong prayer stuns) | triColour() | exercised |
| Scarab summon: cracks, 2/3/4/5 per player, stand in 3x3 to prevent, stun to damage, explode; P1 clears, P3 keeps | scarabs(), volatile Add | run inside acc. 17 |
| Crushing soul split over the target's 3x3; 4,000% ignores Immortality | crushingSoul() | run inside acc. 17 |
| Triple attack (3 voicelines) | tripleAttack() | run inside acc. 17 |
| Stun drag ("You dare turn your back on me?") | stunDrag() when target > 15 squares | - (APPROX range) |
| P2/P4: immune channel, 200 s destruction (125 s at 1,000 %, 100 s at 2,000 %+) | Prisons.begin/destruction | acc. 19 |
| Gatekeeper gorilla blocks the gateway (message) | enter() | acc. 26-27 (and per prison) |
| Chainwarden makes chains immune; chains fall, blue bar regenerates | Add CHAIN | acc. 29-38 (per prison) |
| Cleanse removes a fallen chain (message); cleanse without one backfires 2,500 to the team | cleanse() | acc. 32-38 (per prison) |
| Three cleanses: echo "Free me...", altar Empower | setAltar | acc. 39 (per prison) |
| Liberate -> fragment follows 30 s, mobility locked; "A fragment ... following you" | liberate() | acc. 40 (per prison) |
| Exit, empower -> stagger "EURGH"/"Ugh..."; both bau -> next phase; collapsed prison damage; gateway collapsed | empower/stagger/recover | acc. 41-43, 63 |
| Crocodiles (2 + 2 on Crondis liberation, 3 at 4,000 %), Modesty reflect, melee/ranged, water drain | Add CROCODILE | water-drain message seen in the run |
| Apmeken's Burden (1.8 s, stacks, pass within 1 square, 8 stacks = full instakill, 12/30 ticks) | burden* | acc. 20-23 |
| P3 cap 1,200,000 exact, 1-tick immunity | incoming clamp | acc. 64-65 |
| P4 Carapace (message), explosive scarab kill -> flip -> Grab -> throw cracks carapace; into gateway | Add EXPLOSIVE, throwScarab | acc. 66-70 |
| P5 soul obelisks (half LP, heal, blast), felines 3x3, remaining scarabs flip | beginP5, obeliskTick | acc. 111-112 |
| Fragment charging (far one charger, centre two), "The power from the altar can't reach the fragment." | chargeFragments | acc. 115 |
| "Your light will be snuffed out": intercept or team damage + drain; Interceptor back-to-back = instakill | snuff/intercept | acc. 113, 116 |
| Lightstealers walk to fragments / Tumeken, sacrifice | salawa* | acc. 114 |
| Reform (>=1 / >=2 at 4,000 %, "The fragments aren't ready.", "A new dawn"), GET OUT OF MY WAY!, 4 assaults with called player, God of Destruction stacks | reform/assault/land | acc. 117-119 |
| After the fourth fragment 10,000 every two ticks; normal mode ends at 0 | p5Tick finalDamage | acc. 120-121 |
| Defeat: kneeling Amascut, chest, KC for every damaging player | died() | acc. 121-122 |
| Loot: 5 piles by team size, 4 commons + rare + 3 unique tables per pile, enrage tables | Rewards | acc. 123-125; JUnit piles/frequencies |
| Chest search/claim (backpack/bank), outside chest varbit | search/refreshChest | acc. 124, 126-128 |
| Divine Protection: one safe death in normal mode | safeDeath/respawnTile + pending consumption | acc. 12-14 |
| EM LP 5.5M at 100 % | derived profile | acc. 133-134 |
| EM P6: I WILL NOT BE DENIED, path of Tumeken, devoured akhs, tears, light, FALL TO THE SHADOW, shadows, black bar | Finale P6 | acc. 138-146 |
| EM P7: YOU ARE NOTHING, throne room, Inner Darkness 90 %, altar call, provoke in the right corner -> Light Within, Tumeken 12,500 | Finale P7 | acc. 147-153 |
| EM kill counts as hard-mode KC | battle.setHardMode | acc. 154 |
| EM additions: corruption stacks, lone soul, prison soulfire/shockwaves, arena waves with a fragment, P3 shockwaves, hieroglyphs 5/4/3, gorilla stun/run/fixate, 3rd crocodile, carapace regrowth, obelisks x2, interceptor stacks, P7 Apmeken/Scabaras/Crondis/Het buffs, wrong provoke, 200,000 to Tumeken | code paths | partly exercised (P7 correct provoke) |

## 4. APPROXIMATED and LIMIT rows
See resources/native950/bosses/amascut/LIMITATIONS.md (full list). APPROXIMATED: every row tagged APX-amascut-* in
attacks.tsv (26 attacks, 20 constants) and enrage.tsv (normal P5 caps, hieroglyph base delay), plus the placements (prison
room per bau, spawn points, obelisk/Tumeken/fragment tiles, platforms) and the explosive scarab affinities. LIMIT: no
animations/graphics/projectiles/sounds/bars (ids not proven), defensive-ability interactions beyond the native layer, buff
icons, Lone Soul/Corruption scope, Divine Protection as safe death instead of in-place resurrection, hieroglyph pause and
Amascut's Vision not built, titles/achievements/broadcasts/luck, framework KC message text ("Your ... kill count is: N"
instead of "You have killed N Amascut, the Devourer in normal mode.").

## 5. Tests
- tests/modern947/Native950BAmascutTest (9 JUnit): enrage columns; LP/cap tables vs the Strategies tables; attack table
  numbers; loot pile rule for 1-5 players; loot tables per mode + unique split; rare table frequency (seeded); unique chances at
  2,000 % (seeded); strike path; Modesty basic-ability rule.
- Native950BAmascutAcceptance (155 checks, real encrypted sessions, two players). Passes 3 consecutive times plus units 0.3/0.8.

## 6. What still differs from the wiki
Visual presentation (section 4), exact unpublished damages/timings, prison room assignment, the charging/strike geometry, the
phase-6 platforms, and the not-built pieces listed above. Crocodile Modesty classifies basic abilities by name.

## 7. How to reach it in game
Go to the Golden Palace doors in Menaphos (3153,2726; `;;nxt boss amascut tp` lands at 3158,2729). Right-click the doors:
"Private encounter" -> Normal mode / Enrage mode / Choose enrage. Team-mates use "Join private encounter" and type the host's
name; "Rejoin last private encounter" returns. Amascut wakes when someone steps within ten squares. Loot: search the chest in
the arena or the chest outside the palace (3162,2727). Leave: "Leave" on the kneeling Amascut, or teleport.

## 8. Needs a LIVE check
Door options appear after login (varbit 58246 multiloc); instance map renders (three copied pieces); Amascut and minion models
and idle animations; gateway/altar objects render and their options work; fragment follower movement; overhead voice lines;
the outside chest multiloc (varbit 58375); throne-room teleport; hit splats for typeless/instakill hits; NPC view distance
from the arrival (13 squares).
