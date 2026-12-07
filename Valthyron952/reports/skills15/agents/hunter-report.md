# Hunter - SKILLS15 report (agent "hunter", 4-5 Oct 2026)

Branch `b/hunter` in `temp/skills15/wt/hunter` (base master 58a416f; 12 commits 2d1a8ed..95c9f6f, `git log master..b/hunter`).
Audit: `temp/skills15/status/hunter-audit.md` (map reality check, content/number table, Puro-Puro, trap mechanics, backlog check).
Status log: `temp/skills15/status/hunter.md`. Work files: `temp/skills15/status/hunter-work/` (gate list, gate summaries,
negative control). Wiki pages: shared cache `temp/skills15/wiki/` (fetched 4-5 Oct 2026: Hunter, Hunter training, Hunter/Experience
table, Puro-Puro, Impetuous Impulses, Magical wheat, Imp defender, Crop circle, Elnock Inquisitor + Transcript, Elnock's Backup
Supply, Penguin (Hunter), Penguin Hunter area, Jim + Transcript, Kgp agent (item), Boat (Iceberg), Yellow salamander, Plover bird,
Box trap, Birdhouses, Scarab catching, Jackalope (Hunter), Volatile chinchompa, Spirit moths ...). Cache evidence: 950 (2721)
definitions dumped by `tools/Native950HunterSkills15Defs.java`, whole-map loc placements by `tools/Native950HunterSkills15Locate.java`,
pins by `tools/Native950HunterSkills15Pins.java` (SHA-256 of the raw definition files), penguin track graph by
`tools/Native950HunterSkills15PenguinTrackProbe.java`, sequence frame groups by `tools/Native950HunterSkills15SeqBase.java`.

## 1. What changed (item -> before -> after -> evidence -> test)

| item | before | after | evidence (wiki page / section / quote; cache ids + grade) | test |
|---|---|---|---|---|
| Penguin Hunter area quest gate | `Native950HunterPenguins.unlocked` required Hunt for Red Raktuber stage 140, but quest 151 is not a native module (`Native950QuestRegistry.implemented(151)` false) -> penguins were never catchable live | one predicate `unlocked(p, Native950QuestRegistry.implemented(151))`: open while the quest is not native, completion enforced once it is (traps, proteans, tracking all use it) | Penguin Hunter area: "can only be accessed after the completion of the quest"; brief: non-native quest gates stay ungated, coded as one predicate | Skills15Acceptance `wrongValues`; PenguinsAcceptance identities/protean/ordinary checks rewritten to the predicate ("SKILLS15: ... one predicate") |
| Net trap player sequences | lay 5267 / take 5271 - the Young tree [Dismantle] and failed Net trap LOCS' own objectAnimation (frame groups 22660/22664 = loc family) played on the player | lay 5215, take 5212 (`hunter-traps-950.tsv`, all 7 NET rows) | 950 sequence defs; 5215 (15 frames, group 13904) and 5212 (group 13906) sit in the 2006 player Hunter family 13897-13906 with 5207 (snare check) and 5236 (teasing stick). INFERRED | Skills15Acceptance `wrongValues` (every NET row 5215/5212); TrapsAcceptance census; NegProbe row 2 |
| Deadfall take sequence | 5275 - the KEBBIT's sequence (910 `TrapAction.HunterNPC` lists 5275/5277 as the kebbit's; frame group 22722 shared with 5276/5277) | 5208 (910 `BOULDER_TRAP` "set emote, remove emote" = 5208, 5208) for all 4 DEADFALL rows | 910 reference + 950 frame groups. INFERRED | Skills15Acceptance `wrongValues` |
| Trap trigger transitions | a sprung trap jumped straight to its Check / failed morph (no "entering the trap" animation, no snap sound) | the option-less trigger loc is shown for 2 ticks, then the result morph: snare 19177/79/81/83/85 (seq 5173) and fail 19176 (5169); box 19188 (5175, frame sound 17069) / penguin box 43474 (11771, 17069); net catch 19655/19658/19666/19674/114086/43478 (5268), net fail 19657/19660/19668/19676/28561/114088/43480 (5270); magic box 19225 (5222, sound 1210); tortle 104014/16/18 (29102, sounds 415/15176); rockodile 109409 (30855). Natural springs only (the world tick); direct springs (tests, proteans) keep the immediate morph | Box trap "Laying traps": "It must go through the animation of entering the trap first."; 950 loc defs (each trigger is the option-less neighbour of its result morph carrying the trigger sequence). INFERRED; frame sounds CACHE-PROVEN (probe) | Skills15Acceptance `triggers` (loc id per tick); TrapsAcceptance world-tick check now expects the trigger loc first, then the morph two ticks later; ArcAcceptanceStages tortle loop guard |
| Yellow salamander | NPC 26576 never spawned, no creature row | `hunter-creatures-950.tsv` row 86 Hunter / 450 XP / NET; 11 salamanders beside the six Young tree 114091 anchors on Anachronia; released on catch ("You release the yellow salamander." APPROX wording); loot compacted hides 47935 (uncommon, APPROX 1/10), reinforced dinosaur pelt 47939 1/1000, dinosaur rib bone 47941 1/1000; no bait | Yellow salamander infobox "level 86 Hunter", Hunter info xp 450, trap Net trap, "Southern Hunter Area on Anachronia", "immediately released upon being caught ... no item or weapon version", "The traps can't be smoked or baited"; Loot table | Skills15Acceptance `yellow`; TablesTest / TrapsAcceptance census (7 NET rows, `released` rows need no guaranteed reward); NegProbe row 3 |
| Plover birds | absent | rockodile 109405 [Set trap] is a DEADFALL anchor (73 Hunter, knife + a log; only plover birds spring it and a plover bird springs only rockodiles); laid 109407, collapsed 109408, trigger 109409 -> Check 109411; creature row 24493 73 / 578.5 XP -> Plover bird item 40302; 16 birds at the wiki NPC-map pins south of Sophanem | Plover bird: "require level 73 Hunter to catch and reward 578.5 Hunter experience", "set up a trap using the nearby rockodiles and a log", Loot "Plover bird (item)" Always; 950 defs 109405-109412 (seqs 5193/5194/30855-30858). CACHE-PROVEN ids by name | Skills15Acceptance `plover`; TrapsAcceptance census (6 DEADFALL rows); TablesTest anchored 11 |
| Penguins in the world | no spawn rows anywhere | 38 penguins (8690/8691/8692 as pinned) at the wiki NPC-map pins, plane 1, wander 3 (APPROX) | Penguin (Hunter) NPC map (38 pins + Jim) | Skills15Acceptance `penguins`; Skills15Test `penguinPinsAndFloes` (38 pins) |
| Jim + Kgp agent hand-in | Jim 8676 not spawned | Jim at 2670,4004,1; Talk to = Transcript:Jim "Ask about hunting ground" (first-time briefing saved in tag 370, then the Kgp question); every Kgp agent 14833 handed in = 2 Hunter XP; Tickle "Hee hee hee" / "You tickle the polar bear." | Jim; Transcript:Jim; Kgp agent (item): "Players receive 2 Hunter experience per KGP penguin returned to the polar bear" | Skills15Acceptance `penguins` (XP = 2 per agent, briefing once) |
| Iceberg boats | 21176 / 21177 unrouted (area unreachable without `;;tele`) | Rellekka boat 21176 Travel-Iceberg -> 2660,3989,1; Iceberg boat 21177 Travel -> 2707,3731,0; Cold War gate = one open predicate (not native) | Boat (Iceberg): "Once the Cold War quest has been started, players can interact with the boats"; landing tiles APPROX (collision map) | Skills15Acceptance `penguins` |
| Ice floes | Stepping stone 43376-43389 [Jump] unrouted | 14 stones hopped in order, one a tick, sequence 741 (INFERRED: the HOPS shortcut sequence) | Penguin Hunter area: "jumping across the ice blocks east of Jim" | Skills15Acceptance `penguins` |
| Penguin tracking | absent | Tracking 45 Hunter / 250 XP with a noose wand (equipped or tool belt); plane-1 graph of 3 burrows 43244-43246, 28 snowdrifts 43247-43267 and 36 real track multilocs (varbits 13760-13798) in `hunter-penguin-tracking-950.tsv`; success chart low 236 high 984; loot 74/100 penguin 14832, 26/100 Kgp agent 14833; same quest predicate | Penguin (Hunter) Hunter info (Tracking 45, 250, noose wand); "Success chance - tracking"; Loot table | Skills15Acceptance `penguinTracking` (trail, catch at the chart, XP, loot split) |
| Puro-Puro entry | Zanaris crop circle 24991 [Enter] unrouted (legacy controller only) | Hunter 17; imp box / imp-in-a-box refused with the page's message; player seq 6601 + spot 1118 (INFERRED, 910 identity table), lands 2591,4318 three ticks later (APPROX) | Crop circle; Impetuous Impulses "Requirements"; Puro-Puro: "Something prevents you from entering. You think the portal is offended by your imp boxes. They're not popular on imp and impling planes." | Skills15Acceptance `puro`; NegProbe row 5 |
| Puro-Puro exit | Portal 25014 unrouted | [Exit] / [Quick-leave] (and Immenizz 6071 Quick-leave) back beside the Zanaris circle 2427,4444 | Impetuous Impulses: "leave at any time via the crop circle in the centre"; Crop circle | Skills15Acceptance `puro` |
| Magical wheat push-through | unrouted | cascade: efficient (Strength low 0 high 100) -> normal (low 10 high 256) -> hard work; 6 / 8 / 10 ticks; 4 / 2 / 0 Strength XP; the three exact messages; Hunter 17; sequence 6594 (INFERRED; frame sounds 34836/32242/35363/27152 CACHE-PROVEN) | Magical wheat "Mechanics" / "Success chance" / Mod Ash: "First roll for fast: 0% at level 1, 39% at level 99. If that fails, roll for medium: 4% at level 1, 100% at level 99. If that fails, go slow." | Skills15Test `wheatPushCascade`; Skills15Acceptance `puro` (ticks, XP, message per pinned roll) |
| Elnock Inquisitor | spawn only, no native options | Talk to = Transcript (first meeting + standard), Quick-start = butterfly net + 7 impling jars once (tag 370 flag), Trade / "Can I buy a few impling jars?" / Go To Shop = Elnock's Backup Supply (store 2370), Exchange = retail interface 540 | Elnock Inquisitor; Transcript:Elnock Inquisitor; Elnock's Backup Supply: "Impling jar stock=10 sell=1 buy=1"; Impetuous Impulses "Rewards" | Skills15Acceptance `puro` (dialogue lines, kit once, store 2370 opens with 10 jars at 1, exchange) |
| Elnock's Exchange (540) | absent | 3 baby + 2 young + 1 gourmet -> imp repellent 11262; 3 gourmet + 2 earth + 1 essence -> magic butterfly net 11259; 3 essence + 2 eclectic + 1 nature -> jar generator 11258 (one at a time); any jarred impling -> 3 impling jars; opened as a central screen with the row buttons enabled | Impetuous Impulses "Rewards"; interface 540 "Elnock's Exchange" component tooltips (ifacetext) CACHE-PROVEN; Jar generator "Only one jar generator can be owned at a time" | Skills15Test `exchangeRecipesMatchInterfaceTooltips`; Skills15Acceptance `puro` |
| Elnock's Backup Supply | no store | `data/items/shops.json` row 2370: Impling jar 11260 x10 at 1 coin, wikiSell 1 / wikiBuy 1, wikiPage, Hunter shop; pin 19.43.252 | Elnock's Backup Supply "Stock" `{{StoreLine|name=Impling jar|stock=10|sell=1|buy=1}}` | Skills15Acceptance `puro`; ShopBatch2DataTest / ShopRoundThreeTest (counts + pin) |
| Puro-Puro implings | nothing spawned in the maze | the Puro-Puro identities (6055-6064, spirit 7904, zombie 7905, kingly 7906, pirate 7846, divine 14933) - 30 at once, level-weighted (APPROX), a caught one replaced after 100 ticks on a random free maze tile (randomised respawn); catching/XP = `Native950HunterRareImplings` (net + jar) | Puro-Puro; each impling page's second (Puro-Puro) id; Puro-Puro update 2 Sep 2009 "Implings in Puro-Puro have had their respawn locations randomised" | Skills15Acceptance `puro` (pool, catch, random respawn) |
| Imp defenders | absent | 32 defenders 6074 at the wiki pins; an adjacent defender frees the lowest-level jarred impling: evasion Thieving low 80 high 230, with imp repellent a 50% pre-roll then low 177 high 252; "Be free!", empty jar drops two steps away, the impling respawns nearby unless eclectic+; immunity 200 ticks (100 after a repellent save) | Imp defender (chart + "Be free!"; 2 min / 1 min) | Skills15Test `impDefenderChart`; Skills15Acceptance `puro` (pinned rolls: freed / saved / repellent) |
| Region music | Puro-Puro and the Penguin Hunter area had no track | "Impetuous" for the maze's nine map squares (2496-2687, 4224-4415), "Ice Day for Penguins" for region 10814 | Puro-Puro ==Music==; Impetuous Impulses infobox music; Penguin Hunter area ==Music==; names in music-ui-950.tsv rows 474 / 665 (enum 1345) | Skills15Test `areaMusic`; Skills15Acceptance `music`; NegProbe row 4 |

## 2. Audited and found AUTHENTIC (no change)
The Hunter/Experience table rows for bird snaring (6), box trapping (13), deadfall (5), net (4), falconry (3), tracking (5),
penguin net/deadfall/box levels and XP, penguin loot 74/26, implings (12 + rare, Gielinor and Puro-Puro XP), magic box imps,
white rabbit, tortles, ornate tortle, jadinkos, charm sprites, Big Game Hunter (incl. the Hunter Mark Shop), butterflies,
trap caps 2/3/4/5 at 1/30/60/80 (+1 volcanic), two-free-slot collection, lay/caught/collapsed messages, Puro-Puro net+jar rule,
Hunter cape perk, imp-in-a-box UI 478, Yaktwee UI, urns, outfits, pet Ace (`Native950SkillingPets`), level-up jingles. The
shaking-box / Check morph loc animations are the locs' own objectAnimation (CACHE-PROVEN) and already played.

## 3. APPROX rows (wiki silent), all marked `// APPROX (wiki silent)` or `APPROX wording` in code
1. Trap trigger loc shown for 2 ticks before the result morph (`Native950HunterSkills15Traps.TRIGGER_TICKS`).
2. Yellow salamander "Uncommon" compacted hides = 1/10; release message "You release the yellow salamander.".
3. Yellow salamander placement: the wiki pins (3949-3975, 4074-4088) are in a map frame that does not match the 2721 scene, so the
   11 salamanders stand on free tiles around the six Young tree 114091 anchors (5486-5509, 2153-2167); wander 3.
4. Plover bird wander 3; penguin wander 3.
5. Iceberg boat landing tiles 2660,3989,1 and 2707,3731,0 (collision map); Puro-Puro arrival 2591,4318 three ticks after the click,
   exit 2427,4444.
6. Puro-Puro maze: 30 implings at once, kind weights falling with level (`WEIGHTS`), respawn 100 ticks on a random free tile.
7. Penguin tracking: which of the two drawn track looks retail uses (value 1 of the 4-form multilocs); the chat lines are the
   kebbit tracking lines with "penguin"; the catch is a second Inspect of the last snowdrift (no Attack option in 950);
   "The penguin slips out of your noose." wording.
8. Level refusals "You need a Hunter level of 17 to enter the crop circle." / "... to push through the wheat."; Quick-start full
   backpack "You do not have enough room in your backpack."; exchange refusals / "You exchange the required items for: ..." (910
   wording); Elnock's Backup Supply restocks at the store system's rate (wiki: "a day" is not stated as a clock).
9. Exchange screen geometry (central 220x290).

## 4. LIMIT rows (not built, with reason)
| item | reason |
|---|---|
| Havenhythe content (birdhouses 60706-60738 / plots 136849, jackalopes 32/202, volatile chinchompas 73/270, spirit and Tellervo moths, clockwork box traps) | the landmass is not in the 2721 map: plot 136849 is placed nowhere (whole-world loc scan) |
| Scarab catching (whirligigs 28727-28732, Chito/Frito, crocodiles, flower baskets) | no Het's Oasis scene in the map (no flower basket / crocodile / whirligig locs anywhere) |
| Farmer's affinity (-3 ticks for 30 min) and wandering impling Check-gates | the rotating Gielinor crop circles are not placed in the map |
| Magical wheat shifting sections (25023 seq 6598 / 25022 seq 6597) | the wiki's section layout is an image, not data |
| Puro-Puro hidden minimap | the minimap-flag packet is a no-op on 950 (notes/QUEST-PRESENTATION-950.md) |
| Impetuous Impulses overlay (impling list) | interface not identified (UNBOUND) |
| Imp defenders "locking on" to stationary players | they keep their wander |
| Elnock's Equipment Store (iface 592/527, varp 1421: net, repellent, up to 127 jars) | not built; "Could you store some equipment for me?" is not offered (optional leftover) |
| Tuxedo-time (Jim's clockwork-suit shrink) | not built; Talk to goes straight to the hunting-ground branch |
| Per-creature / per-side box trigger variants (19193-19204, 28568-28571, 91234-91249 ...) and deadfall triggers 19207-19214 | which creature/side each shows is unpublished; the generic box trigger 19188 is used and deadfalls morph directly |
| Plover bird Menaphos reputation (30) and Insects of the Desert secondaries | Menaphos reputation / activity systems are not native |
| Polar kebbit (Mieliki's portal + quota tickets) | not built (low impact) |
| Trap smoking (39 Hunter, lit torch; rabbits 57/379), Daffyd's impling enhancement, ruined boat 43371 free stock | not built this pass (optional leftovers, see section 7) |

## 5. Shared-file insertions (all marked `// SKILLS15 hunter:`)
| file | insertion |
|---|---|
| `Native950World.java` | one line in `drainSpawnRegions`: `populate("hunterSkills15", ...)` -> `Native950HunterSkills15.populateRegion` |
| `Native950RegionMusicCatalog.java` | one line before the region lookup: `Native950HunterSkills15.areaMusic(regionId)` |
| `data/items/shops.json` | row 2370 Elnock's Backup Supply appended at the end (wiki fields, 1 item) |
| `resources/native950/shopsfix-950.properties` | 2 lines appended: comment + pin `19.43.252` (impling jar 11260) |
| `Native950ArcAcceptanceStages.java` | tortle-loop guard: the caught tortle is only re-placed while it is in the world (the trap plays its trigger loc for 2 ticks) |
| `Native950HunterTrapsAcceptance.java` | census lines: 6 DEADFALL / 7 NET rows, `released` rows need no reward, the world-tick check expects the trigger loc first |
| `Native950HunterPenguinsAcceptance.java` | quest-gate checks rewritten to the one predicate |
| `tests/modern947/Native950ShopBatch2DataTest.java` | counts 198 stores / rows +1 / pins +1 (herblore also moves these lines: re-derive at merge) |
| `tests/modern947/Native950SkillNpcPopulationTest.java` | `+2` (yellow salamander 26576, plover bird 24493) in the admitted-type sum (fishing also edits this line: union) |
| `tests/modern947/Native950HunterTablesTest.java` | `released` rows, anchored 11 |
Hunter-owned files changed: Native950HunterTraps (trigger morphs, natural-spring flag, rockodile anchor rule, salamander loot /
release), Native950HunterPenguins (one predicate, rockodile level 73), Native950HunterSkills11 (router hooks -> Skills15),
Native950HunterMarkShop (interface/tick/closeModal chain), Native950HunterRareImplings (maze implings respawn randomly),
Native950HunterCreatures ("-" reward, second trap table), Native950HunterAssets (second pin file), hunter-creatures-950.tsv (+2 rows),
hunter-traps-950.tsv (in-place sequence values only). New: Native950HunterSkills15 (+PuroPuro, Penguins, PenguinTracking, Traps),
Native950HunterSkills15Acceptance, Native950HunterSkills15Test, hunter-skills15-950.properties (103 pins), hunter-skills15-traps-950.tsv
(rockodile row), hunter-penguin-tracking-950.tsv, 8 tools. Feature tag 370 (flags: Elnock met, spare kit claimed, Jim briefed);
tags 371-374 unused; module id 210 unused (no `sys:` module needed). No FRAMEWORK CHANGE. Not edited: Native950PacketDispatcher,
Native950Packets, Native950Protocol.

## 6. Tests
- NEW `Native950HunterSkills15Acceptance` (real encrypted object/NPC/item/button input through `Native950QuestTestFixture`, real
  ticks, every roll pinned, every id verified against the cache): scenarios wrongValues, music, triggers, yellow, plover, penguins,
  penguinTracking, puro - PASS, check count in section 8.
- NEW JUnit `Native950HunterSkills15Test` (5 tests: wheat cascade + exact texts, imp defender chart + immunity, exchange recipes vs
  the 540 tooltips, area music, penguin pins + floes).
- CHANGED: `Native950HunterPenguinsAcceptance` (the quest gate it pinned was inauthentic: a non-native quest closed the area; now
  the one-predicate rule), `Native950HunterTrapsAcceptance` (census 6/7 rows; the world tick now shows the trigger loc first - the
  wiki says the animal "must go through the animation of entering the trap first"), `Native950ArcAcceptanceStages` (tortle loop
  guard), `Native950HunterTablesTest` (released rows, anchored 11), `Native950ShopBatch2DataTest` / `Native950SkillNpcPopulationTest`
  (counts, see section 5).
- Gate finding (5 Oct, fixed): the plover stage asserted `!laid.armed()` after a NATURAL spring, but a failed live catch roll on the
  rockodile puts the boulder back (109408 "Rockodile" publishes no menu, the pre-existing deadfall rule) and leaves the stale `Laid`
  reporting armed - a 1-in-N flake (it passed in gate 1 and locally, failed once in gate 2). The stage now accepts both outcomes of a
  natural spring (trigger loc, or boulder restored + "This trap has been triggered by something.") and removes the 16 wandering plovers
  before laying the test trap so only its own bird can spring it. No engine behaviour changed.
- Negative control `tools/Native950HunterSkills15NegProbe` (master-only APIs): see section 8.

## 7. What still differs from the wiki
The LIMIT rows (section 4); the INFERRED presentation ids (player sequences 5215/5212/5208, teleport 6601 + spot 1118, push 6594,
hop 741, the trigger locs) need a live look; the APPROX rows (section 3). Optional leftovers not built: ruined boat 43371 free stock
(4 driftwood, 5 ropes, 5 small fishing nets, 5 box traps, 2 knives - `Native950FreeSamples` container route), Elnock's Equipment
Store 592, trap smoking, Daffyd's impling enhancement.

## 8. Gates
- `q_compile_full hunter`: OK at 7283c0a (05:26), at 8fd3537 (06:26, 3m27s, `status/hunter-work/compile-full.out`) and at the final
  HEAD 95c9f6f (`status/hunter-work/compile-full3.out`); all gates below ran on the frozen `out/hunter-full` of the commit named.
- `junit-gate.sh` (label hunter-junit2, tree 8fd3537): 3,782 run (baseline 3,777 + 5 Native950HunterSkills15Test), 6 failures = the
  baseline set (Native950CityPopulationsTest x2, Native950BindingsTest x4); log `out/gate-hunter-junit2/junit.log`. (The first run at
  7283c0a, label hunter-junit, had 9 failures: the 3 extra - ShopBatch2DataTest wiki fields, ShopRoundThreeTest pin, SkillNpcPopulationTest
  +2 - were caused by this branch and are fixed in 8fd3537.) 95c9f6f changes only an acceptance program (no test source), so the JUnit
  result stands.
- `gate.sh accept` (label hunter2, tree 8fd3537, 38 programs: `status/hunter-work/gate-list.txt`, summary `gate-hunter2.summary`,
  logs `out/gate-hunter2/`): 34 PASS; Native950HunterSkills11P2Acceptance ("Larupia hit is not its 384 LP maximum: 37") and
  Native950WeeklyShopAcceptance ("live midnight adds 1000 of 7000") KNOWN with the same first error; Native950ShopSafetyAcceptance
  KNOWN-DIFF only because the known list stores a truncated first line ("...specialist buyer" vs the full "...specialist buyers (each
  bought a listed item), the eight cape shops and (round 6) Ye Olde Tea Shoppe ... bought 241 skipped 17 soldTo 8") - re-run against
  master classes (out/base) + repo/resources + repo/data (`status/hunter-work/shopsafety-master.log`): byte-identical first error, so
  store 2370 (no routed merchant) does not move it; Native950HunterSkills15Acceptance FAILED once
  on the plover natural-spring flake described in section 6 (fixed in 95c9f6f; re-run twice locally: PASS 239 checks both times).
  Gate 1 (label hunter, tree 7283c0a, same 38 programs): 35 PASS + the same 3 known (Skills15 239 checks PASS).
  PASS in both gates: Skills15, Traps, Penguins, Skills11, Implings, Proteans, Cape, ThievingHunter, AchievementHunterDiary/Magic/
  Population, Arc, ArcPass2, BigGameArenas/Buffs/State/Ui, ImpBoxUi, MarkShop, Support, Yaktwee, DgHunter, Shop, Economy,
  EconomyRegression, AchievementShops, ShopFacing, NpcSkills, Skilling, SkillGuide, Production, SkillingPet, ZoneEffectsRoute, Dnd, DndPass2.
- `gate.sh accept` (label hunter3, tree 95c9f6f, frozen out/hunter-full of the final HEAD; `status/hunter-work/gate-list3.txt`,
  summary `gate-hunter3.summary`, logs `out/gate-hunter3/`): 7 PASS / 0 FAIL - Native950HunterSkills15Acceptance (239 checks),
  Native950HunterTrapsAcceptance, Native950HunterPenguinsAcceptance, Native950ArcAcceptance, Native950SkillingAcceptance,
  Native950SkillGuideAcceptance, Native950ProductionAcceptance; cmp_known: PASS=7, no KNOWN/NEW-FAIL. Every other program of the
  38-list is unchanged between 8fd3537 and 95c9f6f (the only edit is inside Native950HunterSkills15Acceptance.java).
- Negative control (`status/hunter-work/negative-control.txt`): `tools/Native950HunterSkills15NegProbe` compiled against out/base (master
  58a416f) and run with master classes + repo/resources + repo/data = MISSING x5 (penguin area open, net trap 5215, yellow salamander
  row, Impetuous music, crop circle Enter); the same probe via `q_probe` on b/hunter = OK x5.
- `q_check_eol hunter`: 0 rewritten files (the two mixed-EOL tables now carry only in-place value edits; the pass's additions moved to
  hunter-skills15-950.properties / hunter-skills15-traps-950.tsv in 8fd3537).

## 9. Live checks for the user
- `;;nxt level 22 99` (Hunter), `;;nxt level 1 99` (Strength) as needed; `;;item 10010` (butterfly net), `;;item 11260 10` (jars).
- Puro-Puro: `;;tele 2427 4444 0` -> Enter the "Centre of crop circle" (refused with a magic box 10025 in the backpack); in the maze
  push through Magical wheat (three message variants, 6/8/10 ticks, Strength XP); net the implings; watch an Imp defender free a jar
  ("Be free!"); Elnock Inquisitor: Talk to, Quick-start (once), Trade (store: 10 impling jars at 1 gp), Exchange (interface 540);
  Portal: Exit / Quick-leave; Immenizz: Quick-leave. Music track "Impetuous".
- Penguin Hunter area: `;;tele 2708 3732 0` Rellekka boat 21176 Travel-Iceberg; on the iceberg (plane 1) Jim at 2670,4004: Talk to
  (briefing, then hand in Kgp agents for 2 XP each), Tickle; jump the ice floes east of Jim; traps: Old fishing rod [Set-trap] (net, 50),
  Boulder [Set-trap] (deadfall, 51), box trap (56); Tracking: Inspect a Burrow 43244-43246 and follow the tracks to a Snowdrift,
  Inspect twice with a noose wand (45). Music "Ice Day for Penguins". Boat 21177 Travel back.
- Trap triggers: lay a box trap / bird snare / net trap anywhere and watch the trigger loc (box snap sound 17069) before the
  shaking box / Check morph.
- Yellow salamander: `;;tele 5495 2160 0` (Anachronia young trees 114091): Set-trap with rope + small fishing net; the catch releases
  the salamander and may drop compacted hides / a reinforced dinosaur pelt / a dinosaur rib bone.
- Plover birds: `;;tele 3284 2676 0` (south of Sophanem): Rockodile [Set trap] with a knife and a log; Check for a plover bird (578.5 XP).
