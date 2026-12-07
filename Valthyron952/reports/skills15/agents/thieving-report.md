# SKILLS15 Thieving report (agent "thieving", branch b/thieving, 4-5 Oct 2026)

Branch commits on top of master 58a416f: 5dccae7 (read-only cache probe), af41489 (Pyramid Plunder + table fixes), 1fa6702
(chest varbits on the wire + progress gauge), 1647648 (caught-pickpocket presentation), 6089df4 (lock-outs), 864f05f (Thieves'
Guild training floor, regional music, JUnit), f99fa6e (shared population count +1), 06a5576 (wiki-pinned target spawns).
Audit: `status/thieving-audit.md`. Work logs: `status/thieving.md`, `status/thieving-work/`.

Evidence: RS3 wiki pages fetched 4-5 Oct 2026 into `temp/skills15/wiki` (Thieving, Thieving training, Pyramid Plunder + 25
pages, Thieves' Guild, Thieves' Guild/Training, Hanky points, Pickpocketing trainer/volunteer, Advanced pickpocketing trainer,
Coshing volunteer + the four transcripts, Practice chest, Door (Thieves' Guild, practice), Wall safe (Thieves' Guild), Mark 1,
Mark 2, Rubber blackjack, Blackjacks, Elf thieving reset token, Villager (Wendlewick), Lady Ithell, Tomb Raider, Thieves' Guild
I/II/IV, ...). Cache evidence from `tools/ThievingSkills15Probe950.java` (obj/npc/item/varbit/seq/spot/struct/scan/clip/free)
and `tools/ThievingMusicProbe950.java`; every id below was checked by name in `dumps/{npcs,objects,items}.txt`.

Tag 390 (`Native950ThievingSkills15State`, v1: flags, 8 clan rows, 4 floors, 2 islands, hanky held/redeemed/week); module 214
`sys:thieving` (`Native950BSysThieving`, row appended to `Native950BossModuleTable`).

## 1. Changes (item -> before -> after -> evidence -> test)

| item | before | after | evidence (wiki page/section "quote"; cache ids + grade) | test |
|---|---|---|---|---|
| Villager (Wendlewick) 32590-32595 | bound to the Pollnivneach VILLAGER row (0 XP, flat 20 LP, 5 coins, x1) | own row: level 1, 8.0 XP, 20 coins, stun "10 + 3% of base LP", multiloot | Villager (Wendlewick) #Thieving info "level 1, 8 XP", loot "Coins 20"; NPC names in dumps | FourthPass tables; Skills15 negative (master row) |
| Kelyn 19626 (Lady Ithell's elf) | unbound | ITHELL_WORKER row (85, 247.3 XP, "50 + 3%") | Lady Ithell #Pickpocketing; multiloc 2367 -> 19626 "Pickpocket" (CACHE-PROVEN) | FourthPass tables; population count +1 (Native950SkillNpcPopulationTest) |
| Rogue (Rogues' Castle) multiple loot | maxTier 4 | x1 only | Thieving #Pickpocketing multiple loot: "Additional loot cannot be obtained when pickpocketing in Prifddinas, the Arc, or the Rogue's Castle" | FourthPass tables |
| Sealed clue scrolls in pickpocket loot | rows drawn as nothing | sealed medium/hard/elite/master clues 42007-42010 (+ hydrix dust pairs, trader hard clue, trinket pairs, lamp stall Small XP lamp) | per-NPC drop tables (Thieving page DPL); item names in dumps (CACHE-PROVEN) | FourthPass loot reach |
| **Pyramid Plunder** | legacy object 16543 "Disabled for the time being" | module 214: anonymous doors 16543-16546 (varbits 5122-5125) -> lobby 1935-1950,4491-4506; guardian mummy 4476 placed at 1942,4495 with the transcript conversation, quick start gate (red line), Start minigame; eight rooms (1923-1980,4419-4478) with per-player multilocs: urns 95637-95651 (varbits 5096-5110: closed/opened/snake/subdued), hidden urns 12576/95627 (5130/5131) with the sceptre of the gods, grand gold chest 95750 (5114), sarcophagus 95746 (5113), engraved sarcophagus 59795 (5133), tomb doors 95659-95662 (5117-5120, one correct door per world re-rolled per round), exit doors 95657, spear traps 95671/95672 (movement trigger + Pass chart 160/250); HUD 713 in 1477:639 driven by varbits 5126/5127/5128; 500-tick clock; XP tables, damage 1,1,1,1,1.5,1.5,2,3% (urns >= 50), black ibis 1/800 (+1/100 per room, x2 sceptre), Pharaoh's sceptre 1/1000, sceptre of the gods 1/480 (75 RC), mummies/scarab swarms aggressive to the opener, recharge dialogue | Pyramid Plunder #Rooms/#Experience/#Damage, Urn, Grand gold chest, Sarcophagus, Engraved sarcophagus, Spear trap, Tomb door, Transcript:Guardian mummy; all ids CACHE-PROVEN by name/option/varbit (probe scan region 7749/7750); loc animations 26031/26033/26093/26103 are the locs' own objectAnimation (client plays them on the form change) | Skills15 `pp` 45 checks (real encrypted clicks, HUD IF_OPENSUB, VARBIT_LARGE values on the wire) |
| Chest lock progress | chat "(3/6)"; the chest varbits never reached the client (unbound varp = counted drop) | VARBIT_LARGE per step + blue progress gauge (hitbar 49) | Thieving #Thievable chests: "multiple lock picking steps, indicated by a progress bar"; gauge 49 INFERRED (the Mining/Archaeology progress gauge) | Skills15 `chest` 7 (wire varbit, gauge 16%/33%, removal) |
| Caught pickpocket presentation | stun sequence 424 only | + stun spot animation 80 (model 3070, seq 706) on PLAYER_INFO; target faces, plays its cache attack sequence (else punch 422, frame sound 4282) and says a line on NPC_INFO | Thieving #Pickpocketing video "stunned by an Al Kharid warrior"; Stun #Thieving; 80 INFERRED (identity table), 422 INFERRED | Skills15 `stun` 8 (decoded PLAYER_INFO/NPC_INFO) |
| **Lock-outs** | none | Rogues' Castle: one catch locks that floor 200 logged-in ticks + "The rogues on the ... floor have forgotten about your actions."; the Arc: 3 strikes (lines), 30 s per-islander alert lifted by a second catch, 5 min per island; Prifddinas: 3 strikes per clan (clan lines), 20 min real time, per-clan cooldown debuffs structs 35818-35825 / 35827 / 35828 on the debuff bar, "Clan X has forgotten about your pickpocketing."; elf thieving reset token 42616 Activate -> 720 window listing the 8 clans, consumed | Thieving #Lock-out period ("two minutes of logged-in time", "5 minutes", "20 minutes"), Elven clan worker, Waiko islander, Cyclops (Cyclosis), Elf thieving reset token; structs 35818-35828 (param 2794 text, 8109 debuff, 8112 timer; CS4252/11073) CACHE-PROVEN | Skills15 `lockout` 38 |
| **Thieves' Guild: pickpocketing trainer 11281 / volunteers 11282-11286** | not present (only Robin/Derek/safecracking trainer) | placed on the wiki pins (trainer from the map-183 pin +128); Pickpocket: chart 120/240 with equipment boosts, XP = 0.1 x floor(level/50 x (2000 - floor((level-8)*1000/91))/3) (1.3 @1, 51.3 @50, 66.0 @99), blue hanky (1 point) "You retrieve a blue handkerchief and hand it back to the trainer/staff member." / "You gain a hanky point." / red cap line; caught: "Spotted you." / "No, no, not like that.", "You fail to pick the staff member's/trainer's pocket.", "You've been stunned.", 1 LP, stun 80/424; auto-repeat every 3 ticks | Pickpocketing volunteer/trainer (#Pickpocketing formula, chart, "1 life points"); Transcript:Pickpocketing trainer/volunteer; Thieves' Guild/Training XP table; NPC options "Talk to, Pickpocket, Check-points" CACHE-PROVEN | Skills15 `guild` (51.3 XP at 50, hanky, cap at 60, caught lines); JUnit volunteerExperienceMatchesTheWikiTable |
| Hanky points | none | tag 390: held points capped at 4 x (10 + floor(L/9)), weekly turn-in limit (Wednesday 00:00 UTC weeks), XP from the wiki table (`thieving-guild-hanky-950.tsv`, proportional for partial turn-ins), Check-points dialogue + claim lines (volunteer/trainer and the advanced trainer's cockney variants), published to varbit 9047 = currency-pouch row 2254 "Thieving Guild - Hanky Points" | Hanky points (formula, "Wednesdays at 00:00 UTC", experience table, "checking their currency pouch"); Transcript #Check-points; DB table 66 row 2254 varbit 9047 (currency-pouch-950.tsv) CACHE-PROVEN | Skills15 `guild` (claim 60 pts @50 = 2,700 XP, week limit, next week 450 XP, varbit 9047 on the wire, `Native950CurrencyPouch.balance(p, 40)`); JUnit hanky cap/XP/week tests |
| Coshing volunteers 11288-11292 / advanced trainer 11296 | none | Lure (level 40 line, "I'll need a training cosh..." without a rubber blackjack 18644 / rubber chicken 4566, six random distraction lines + "Oh nooooo!"/"Wha?"), Knock-out (needs the lure: "I need to divert his attention first."; chart 80/240 without boosts; "Blarg!", "You smack the trainer over the head as politely as you can."; failure 1 LP + 4.8 s stun, "You'll 'ave to do be'er 'n that"), Loot while unconscious ("You empty the man's pocket and drape the red handkerchief over him.", 4 points, XP = volunteer formula x 2.7: 118.7 @40, 138.5 @50, 178.2 @99; up to 3 loots), "I'm teaching coshing here, not pickpocketing." on Lure+Loot, wake-up lines; the advanced trainer hands a rubber blackjack to a player wielding a wooden one | Coshing volunteer / Advanced pickpocketing trainer (#Pickpocketing formula, chart, "4.8 seconds", "up to 3 times"), their transcripts, Blackjacks (#Thieves' Guild lines), Rubber blackjack; options "Loot, Lure, Knock-out" CACHE-PROVEN | Skills15 `guild` (gates, lure dialogue 1191/1184, knock-out, 3 x 138.5 XP + 12 points, wake-up); JUnit coshingExperienceMatchesTheWikiTable |
| Wall safes 52306 x4 | unreachable (excluded from the Rogues' Den class) | Crack: chart 8/160 (16/192 with stethoscope 5560 / master 42618), 75 XP + 1 point; failure = rubber-spike stun, no damage | Wall safe (Thieves' Guild) (#Thieving info 75 XP, charts, "deals no damage because the floor trap consists of rubber spikes"), Training "temporarily stunned" | Skills15 `guild` (75 XP + hanky; fail: stun line, HP unchanged) |
| Practice chests 135674-135679 | none | per-player multiloc progress on varbits 60458-60463 (fresh 1, six picks -> 7 "Search", looted 0, respawn 45 s): level 15/35, 60/240 XP in six chunks, Search -> "There is a single blue/red handkerchief inside." + 1/4 points | Practice chest (#Thieving info 15/35, 60/240; "Chests respawn in 45 seconds"; "XP in chunks with each successful progression"); Training "There is a single red handkerchief inside."; transforms [52297, 52296 x6, 52297] CACHE-PROVEN | Skills15 `guild` (form 1 on entry, 7 after six picks, 60 XP, Search -> 0 + point, 1 after 75 ticks) |
| Practice cell doors 135667-135672 | none | per-player varbits 24572/30610/34041/45270/47734/55961 (fresh 1, seven picks -> 8 unlocked, Open walks in and re-locks to 1; from inside: free passage, no XP): level 15/35, 210/280 XP in seven chunks; charts 150/220 (lockpick 100/180, the documented bug kept), 100/190 | Door (Thieves' Guild, practice) (#Thieving info 15/35, 210/280; charts; "Doors now reset instantly"; "No experience is received if the players open the cell from the inside"); transforms [52303, 52302 x7, 52303] CACHE-PROVEN | Skills15 `guild` (form 8 after seven picks, 210 XP, walk in -> form 1, walk out without XP) |
| Mark 1 52316 / Mark 2 52317 dummies | none | Pickpocket: 8 XP, no stun/damage, charts 51/5049 (Mark 1, above 5 refused) / 121/1997 (Mark 2, above 8 refused), auto-repeat | Mark 1 / Mark 2 (#Thieving info 8 XP, charts, "above level 8 ... unable") | Skills15 `guild` (refused at 50, 8 XP at level 1) |
| Guild NPC conversations | none | Transcript dialogues: trainer (first time / subsequently, hankies submenu, pointers), volunteer line, coshing volunteer (gulp), advanced trainer (with/without a blackjack, finer points) | the four Transcript pages | Skills15 `guild` (menus/boxes reached) |
| Regional music | regions 7749/7750 (pyramid, lobby) and the four guild copies unnamed in the cache's region music | "Tomb Raider" (402) for 7749/7750; "Thieves' Guild I/II/III/IV" (749-752) for 18524/19036/18522/19034 | Tomb Raider "This track unlocks during Pyramid Plunder"; Thieves' Guild I "first chamber", II "after ... Buyers and Cellars", IV "after completing the fourth and final caper"; track names in enum 1345 (ThievingMusicProbe950) | Skills15 `guild` (catalog lookup), JUnit regionalMusicNames |
| Pinned pickpocket targets never placed | 20 target kinds without any spawn | Menaphite Thug 1905 x10 (Pollnivneach), Monkey knife fighter 13212 x12 (Ape Atoll, planes 0-2), Goebie scavenger 17501 (Mazcab), Trainee archaeologist 17490/17491 x3, Archaeologist 17496/17497 x3, Archaeology professor 17505 x2 - placed once per region by the module | each target page's NPC map pins; the pinned ids are the quest multilocs 1903 (The Feud -> 1905) and 13211 (Monkey Madness -> 13212), whose pickpocketable forms stand there because the quests are not native; tiles floor-free (probe `free=`) | Skills15 `spawns` 88 checks alone (two per region x 11 regions, two per placed NPC x 31, the totals, the thug's pin, a real pickpocket pays the row's XP) |

## 2. APPROX rows (wiki silent; each marked `APPROX` in code)

| where | approximation |
|---|---|
| Pickpocketing | multiple-loot trigger rate 98/1000 (unpublished, kept from the fourth pass) |
| Pyramid Plunder | urn search/check and tomb-door chances (the room's curve), chest scarab chance, urn artefact weights, charmed-urn bite chance, lockpick halves door failure, anonymous door failure curve below 41, lobby/arrival tiles, dead-end/refusal wording, bite poison, sarcophagus retry cadence (`Native950ThievingPyramidPlunder` javadoc) |
| Lock-outs | a Prifddinas worker's brief alert = the Arc's 30 s; strikes forgotten one lock-out length after the last catch; the Arc timer runs in real time; refusal wording where retail removes the option |
| Thieves' Guild | failed trainer/volunteer pickpocket and rubber-spike stun = the standard 5 ticks; lure window 15 ticks; unconscious window 8 ticks (4.8 s, the cosh stun length) for "up to 3" two-tick loots; wall-safe cadence 6/2 ticks (Rogues' Den); chest per-pick chance = the overworld chest curve with the lockpick bonus; failed pick pays total/40 (overworld rule); hanky level = unboosted level; levels 1-8 turn in at the level-9 rate (table starts at 9); dummy, safe, chest-open, door-unlock, empty-chest, "far too skilled" wording; trainer's tile; the volunteer "You gain a hanky point." box as a chat line; the rubber blackjack is handed over in the "I've had some experience" branch; blue-chest line mirrors the wiki's red one |
| Spawns | which of the two archaeologist appearances stands at which dig site |

## 3. LIMIT rows

| item | why |
|---|---|
| "a sound hint will be played" when the pickpocket chance drops below 100% | sound id not identifiable in cache or wiki; the message is sent |
| Lock-out presentation | retail removes Pickpocket and draws a red circle through per-player NPC multilocs (23145.., 20128.., 23463/23464); the engine refuses variable-form NPC spawns, so the option stays and the click is refused with the debuff's own text |
| Coshing visuals | no coshing / knocked-out NPC sequence is bound in the cache: the target says "Blarg!" but does not fall (the generic reach sequence 881 is INFERRED for the cosh, as Native950ThievingBlackjack) |
| Crystal Mask / Light Form | the spell is Magic-owned (REQUEST in status/thieving.md) |
| Stall failures / guard aggression | no consequence published |
| Heists (Vault of Hereditas 95-108, Asuran Arsenal 108+) | current content (wiki Heists, Nov 2025) present in the cache (84172/134557/134615, items 59915/59916, Ghost guard 1706) but instanced stealth encounters with guard vision cones and patrol AI; the 950 engine has no line-of-sight guard AI to build them faithfully - not built, recorded as a gap |
| Cyclops (Cyclosis), Cave goblin, Ranger, Wizards' Tower mages, Rogue Enforcer/Captain, Menaphos market guard, TzHaar-Hur trader, Vyre consumers, Villager (Wendlewick), H.A.M. guards | no usable wiki pin in the 950 world (Cyclosis pins not floor; Dorgesh-Kaan pins map-local; H.A.M. map 283 could not be confirmed as the hideout; the rest have no pins) - targets stay bound in the table but unplaced |
| Desert Phoenix | NPC 1911 has no thieving option in the 950 cache |
| Practice chest/door "untouched = form 1" | the client cannot be run headlessly; the model follows the transform layout (N picking forms = N picks); the same reading implies the overworld chests should start at form 1 instead of 0 (see section 5) |

## 4. Not built (and why)

- Heists (LIMIT above). Capers (From Tiny Acorns, Lost Her Marbles, A Guild of Our Own) are miniquests: not native, so the
  guild is ungated and fully expanded. Darren Lightfinger's dummy lesson (2,000 XP) is Buyers and Cellars content.
- Voice of Seren +20% for clan workers, Ardougne achievement +10%: need the task-set state of the achievements owner.
- Overworld thievable chests: the Feb 2026 practice-chest evidence (forms 1..6 picking, 7 open, 0 looted) suggests
  `Native950ThievingChests.AVAILABLE_STEP` should be 1 with a login publication of the varbits; left as deployed (its own
  javadoc already flags the live check) because no headless proof exists - live check below.
- Locks and traps trainer 11294 (Check-points only, a caper NPC) not placed.

## 5. What still differs from the wiki and why

- Lock-out NPC presentation (LIMIT), coshing fall animation (LIMIT), sound hint (LIMIT), heists (LIMIT).
- Chest/door progress forms are inferred from the transform layout (see section 3); verify live.
- Hanky messages are chat lines; the wiki shows a text box for "You gain a hanky point." and the claim result.
- Practice chests/doors - a wiki-internal contradiction: the "Practice chest" page's body text says the north chests "require
  level 26" and that the doors give "160 experience" / "215 experience", while its own infobox (level 15/35, xp 60/240) and
  the "Door (Thieves' Guild, practice)" page (xp 210/280, success charts req 15/35) agree with each other. The infobox and
  chart values are implemented; the body text is treated as stale.

## 6. Shared-file insertions (marker `// SKILLS15 thieving:`)

| file | insertion |
|---|---|
| `Native950BossModuleTable` | row `{214,"sys:thieving","Native950BSysThieving",0}` at the end of the table |
| `Native950CurrencyPouch` | `PUBLISHED_ELSEWHERE` += 2254 (hanky points: the guild publishes varbit 9047 itself) |
| `Native950RegionMusicCatalog.lookup` | one line after the BOSSAUTH boss-area line: `Native950ThievingSkills15Guild.areaMusic(regionId)` |
| `Native950Thieving` (own file) | lock-out refusal/caught hooks and the caught-presentation call in `Journey` |
| `Native950ThievingChests` (own file) | VARBIT_LARGE publication + progress gauge |
| `tests/modern947/Native950SkillNpcPopulationTest` | expected count +1 (Kelyn 19626) with a marked comment |
| `resources/native950/thieving-*-950.tsv` (own) | Wendlewick row, ITHELL_WORKER ids, Rogue tier, clue/trader/trinket/lamp loot rows |

New files: `Native950BSysThieving`, `Native950ThievingPyramidPlunder`, `Native950ThievingSkills15{State,LockOut,Guild,Spawns,Acceptance}`,
`resources/native950/thieving-guild-hanky-950.tsv`, `tests/modern947/Native950ThievingSkills15Test`, `tools/ThievingSkills15Probe950`,
`tools/ThievingMusicProbe950`.

## 7. Tests and results

- `Native950ThievingSkills15Acceptance` (real encrypted client input, pinned rolls, cache ids verified by the module): sections
  run alone (each count includes the one header check): pp 45, chest 7, stun 8, lockout 38, guild 50, spawns 88
  (`status/thieving-work/skills15-acceptance-sections.log`); `all` = **231 checks PASS** on 06a5576 (236 minus the five repeated
  header checks; the "180" of the first write-up was a hand sum that left out the helper assertions)
  (`status/thieving-work/skills15-acceptance-all.log` is the 144-check run before the spawns section; the final run is in
  the gate log below).
- Negative control: the acceptance compiled alone against master's `out/base` (58a416f) (`out/thieving-neg-compile.txt`,
  rerun in the fix round on the final 180-check acceptance): javac exit 1, 91 errors - every one a missing symbol
  (Native950ThievingSkills15Guild x31, Native950ThievingPyramidPlunder x22, Native950ThievingSkills15LockOut x7,
  Native950ThievingSkills15State x5, Native950ThievingSkills15Spawns x4, Native950BSysThieving x3, Native950Thieving.STUN_GRAPHIC /
  PUNCH x1 each); none of the Skills15 classes exists on master, so every new check fails to build there (the first run,
  before the spawns section, had 86 errors).
- Formula audit (fix round, every table row, scratch script): `volunteerXpTenths` equals all 99 rows of "Thieves' Guild/Training"
  #Pickpocketing "Experience per Pickpocket by level" (the page's HTML-comment "strictly: ..." reading would differ from the
  published table at 31 levels, e.g. 99 -> 65.9 instead of 66.0; the table wins), `coshXpTenths` equals all 60 rows of
  #Blackjacking (40-99), and `thieving-guild-hanky-950.tsv` equals all 91 rows of "Hanky points" #Experience table with the
  cap formula 4 x (10 + floor(level/9)) holding at every row.
- JUnit `Native950ThievingSkills15Test`: 12 tests (tag-390 codec round trip / foreign version / idempotent flag, volunteer
  and coshing XP vs the wiki tables, hanky cap/weekly XP/claim share, Wednesday week turnover, music names, guild geometry,
  Pyramid Plunder tables, lock-out constants). `Native950SkillNpcPopulationTest` count +1.
- Changed existing tests: only the population count constant (a new pickpocket target was bound).

## 8. Live checks for the user

- `;;tele 3288 2802` Sophanem: Search the anonymous door (21), talk to the guardian mummy, start; HUD 713 timer/room; urns,
  chest, sarcophagus, tomb doors, spear traps; `;;nxt level` to reach 91 for the engraved sarcophagus; music "Tomb Raider".
- `;;tele 4768 5792` Thieves' Guild: pickpocket a volunteer/trainer (hanky lines, "Spotted you."), right-click Check-points,
  claim; open the currency pouch (hanky points row); Mark 2 at level <= 8; wall safes north-east (`;;item 5560`);
  practice cells (4776-4780, 5785-5790): verify a fresh door/chest shows "Open"/"Pick lock" (if a fresh chest shows
  "Search", swap the fresh/looted forms 1 <-> 0 in `Native950ThievingSkills15Guild.value/set` - and the same model applies
  to `Native950ThievingChests.AVAILABLE_STEP`); `;;item 18644`, Lure then Knock-out then Loot x3 on a coshing volunteer;
  music "Thieves' Guild IV".
- `;;tele 3338 2950` Pollnivneach Menaphite Thugs, `;;tele 2751 2799` Ape Atoll knife fighters, `;;tele 3380 3379` Dig Site.
- Lock-outs: Rogues' Castle `;;tele 3284 3929` (one catch -> floor refused 2 min), Prifddinas workers (3 catches -> clan
  debuff icon 20 min; `;;item 42616` Activate), Waiko `;;tele 3808 1902` (3 strikes, 5 min debuff).
- Stun visuals: fail any pickpocket at level 1 (spot 80, the target's attack animation and line).

## 9. Gates (final tree 06a5576, classes out/thieving-full built from it; `q_compile_full thieving` OK)

- `gate.sh accept ... --label thieving-final` (17 programs; `out/gate-thieving-final.summary`, logs `out/gate-thieving-final/`):
  PASS 15 - Native950ThievingSkills15Acceptance (231 checks - the program's own count; the "180" of the first write-up was a
  hand sum that left out the helper assertions), ThievingFourthPass, ThievingHunter, ThievingGloves,
  ThievingInheritance, Safecracking, SafecrackingGuild, SafecrackingShop, AchievementThieving, Skilling, SkillGuide, Production,
  CurrencyPouch, MusicUi, QuestPresentation. KNOWN 2 with the same first error as `out/known-failing-acceptances.txt`:
  Native950BossSeamAcceptance ("seam thrower: standing") and Native950WorldNpcTablesAcceptance ("Row count for world-3-6
  changed: 120 (expected 122)"). `cmp_known.py`: PASS=15 NOW-PASS=0 KNOWN=2 KNOWN-DIFF=0 NEW-FAIL=0 MISSING=0.
  (The earlier run on 864f05f, `out/gate-thieving.summary`: 15 PASS / 1 KNOWN of 16.)
- `junit-gate.sh ... thieving-junit-final` (`out/gate-thieving-junit-final/junit.log`): 436 suites, **Tests run: 3789, Failures: 6**
  = the baseline 3,777 + 12 new tests; the six failures are the baseline's (Native950CityPopulationsTest x2,
  modern947.Native950BindingsTest x4). (The run on 864f05f had a 7th, Native950SkillNpcPopulationTest 481 != 482: the
  shared pickpocket-target count, fixed in f99fa6e with a marked +1.)
- Negative control: `out/thieving-neg-compile.txt` (section 7).
- `q_check_eol thieving`: 0 rewritten files (final tree).

## 10. Fix-round re-verification (5 Oct 2026, fresh session; HEAD unchanged at 06a5576, worktree clean, no code change needed)

The whole Done bar was re-established from scratch on the same HEAD (`status/thieving-work/verify-chain.log`):

- `q_check_eol thieving`: 0 rewritten files (20 branch files listed, every EOL style kept).
- `q_compile_full thieving`: OK (exit 0, `out/thieving-full-compile.log`, classes `out/thieving-full` rebuilt 08:01).
- Negative control rerun on the final acceptance: javac exit 1, 91 errors, all missing Skills15 symbols (section 7).
- `gate.sh accept ... --label thieving-verify` (17 programs, `out/gate-thieving-verify.summary`, logs `out/gate-thieving-verify/`):
  15 PASS, 2 FAIL; `cmp_known.py`: PASS=15 NOW-PASS=0 KNOWN=2 KNOWN-DIFF=0 NEW-FAIL=0 MISSING=0 total=17. The two KNOWN
  programs fail with the known list's first error: Native950BossSeamAcceptance "boss Thrower#test:boss-thrower.standing failed
  and was isolated: java.lang.IllegalStateException: seam thrower: standing" (line 28) and Native950WorldNpcTablesAcceptance
  "Row count for world-3-6 changed: 120 (expected 122)" (line 102). Native950ThievingSkills15Acceptance: 231 checks PASS.
- `junit-gate.sh ... thieving-junit-verify` (`out/gate-thieving-junit-verify/junit.log`): 436 suites, Tests run: 3789, Failures: 6 -
  Native950CityPopulationsTest (theHybridTakeoverReplacesOnlyTheIdentitiesTheTablesName, theAuthoredCeilingHoldsTheWholeCorpus)
  and modern947.Native950BindingsTest (m3SlotsInterfacesAndVarsAreBoundExactlyAsTheEvidenceStates, resolverPassesKnownIdsAndCountsEveryAbsentOne,
  unverifiedPacketMarksTheOpUnavailableInsteadOfInventingAnOpcode, tableLoadsFromTheClasspathAndEveryLookupResolves) = exactly the
  3,777 / 6 baseline's six, plus the 12 new Native950ThievingSkills15Test tests.
- Table audit against the wiki (section 7): all 99 volunteer rows, 60 coshing rows and 91 hanky rows match the code/TSV.
- Corrections to this report in the fix round: the acceptance check count (231, not 180; per-section counts below are the
  program's own when run alone, each including the one header check), the negative-control error count (91 on the final
  acceptance), and the Practice chest wiki contradiction (section 5).
