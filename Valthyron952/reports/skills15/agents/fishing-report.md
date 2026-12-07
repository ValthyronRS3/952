# SKILLS15 Fishing report (agent "fishing", branch b/fishing, 4-5 Oct 2026)

Branch commits on top of master 58a416f: 0bae9c5 (core + Deep Sea Fishing hub), 48eb17b (hub random events, wire
acceptance), 32e9c72 (ordinary spot movement), 3f71942 (population test count), 625cfa7 (Fury at minnows), 8e35ef9 (EOL). Audit: status/fishing-audit.md.

Evidence: RS3 wiki pages fetched 4 Oct 2026 into temp/skills15/wiki (list in the audit) plus the Bucket `coordinates` pins;
cache probes in tools/skills15-fishing/ (DsfMapProbe, DsfClipProbe, FishSeqScan, SeqInfo, ItemParams, VarbitInfo,
FishingPins15, dsf_buff_evidence.py, FishingNegativeControl). Every new id is SHA-256 pinned in
resources/native950/fishing-fourthpass-950.properties (49 pins, each preceded by its cache name) and verified by name.

## 1. Changes (item -> before -> after -> evidence -> test)

| item | before | after | evidence (wiki page/section "quote"; cache ids + grade) | test |
|---|---|---|---|---|
| Crayfish cage sequence | 619 (holds the lobster pot 301) | **10009** | cache: seq 10009 left-hand item = crayfish cage 13431 (FishSeqScan) - CACHE-PROVEN; frame sound 10090 (+13 alternates) archives present | Skills15 core; Wire (PLAYER_INFO 10009, never 619); negative control (master 619) |
| Catch chat | "You catch shrimps." style via item type | "You catch a bass." / "You catch some shrimps." | Big bass: 'instead of the usual "You catch a bass."'; Spam filter: "You catch a tuna." | Skills15 core ("You catch a crayfish.", "You catch a ghostly sole.") |
| Big fish | none | big bass 7989 / swordfish 7991 / shark 7993 replace the catch, same XP, "You catch an enormous shark!" | Big shark/bass/swordfish: Mod Ash "Bass = 1/1000. Swordfish = 1/2500. Shark = 1/5000."; ids from item pages, pinned | Skills15 core (real harpoon catch with pinned roll, 110 XP) |
| Bonus tools with a belted rod | a plain tool on the tool belt always won: crystal rod 1.08, Tavia's 1.14, dragon harpoon 1.09, rod-o-matics never applied to anyone with a belted tool | a held tool with a bonus is used first | Tavia's fishing rod: "Wielding the rod increases the success rate by 14%"; Fishing#Buffs tool table | Skills15 core (crystal rod/Tavia's resolve and sequences) |
| Skillchompas | none natively | wielded or backpack chompa (31595-31598, 40995; levels 31/41/51/61/71 = param 771), spent every attempt, +10% base XP, 5% of a catch on a miss, highchance x1.01-1.05, throw sequence 23793 | Skillchompa "Mechanics"; Cobalt skillchompa "grant a 1% increased chance"; Crystal skillchompa "5% increased chance"; Fishing#Buffs skillchompa rows; 23793 INFERRED (910 choice, frame sound 39725) | Skills15 core; Wire (PLAYER_INFO 23793) |
| Deep Sea Fishing boosts | none | catch rate x1.1 (struct 39437), additional catch 10% (39438), XP +5% (39439) with buff-bar entries and countdowns; feature tag 330 | Infobox Buff ids 39437/39438/39439; Fishing#Buffs "Deep Sea Fishing hub catch chance boost ... 1.1"; cache: CS4252 and CS11073 share a varc case per struct (dsf_buff_evidence.py) - CACHE-PROVEN | Skills15 boosts (CS10624/CS4252 frames, stacking, expiry, tag round trip, real extra catch) |
| Tavia's rod proc | none | 1/500 per catch: all three boosts 10 min + one random boost 2 min to nearby players, exact chat lines | Tavia's fishing rod: "1/500 on successful catch" (Mod Ryan); the two RSFont lines | Skills15 boosts |
| Ghostly sole | absent ("City of Um has no reachable area") | spot 30285 at 1134,1726,1 (Bait, rod + bait, 66, 130 XP, 48/90), gated on Necromancy! (native quest 332, `Native950QNecromancy.unlocked`) | Ghostly sole spot (Fishing info + location table x:1134,y:1726, requirements Necromancy!); module row "ghostly sole" 66/130/48/90 | Skills15 ghostly sole (refused before the quest, caught after, 130 XP) |
| Ordinary spot movement | spots never moved | every table spot steps to a fishable square within 2 of its spawn every 320-520 ticks; the player fishing it stops | Fishing spot: "move to a nearby game square ... on average every 4 minutes and 12 seconds" | Skills15 movement |
| Pinned spots not drawn (FRAMEWORK CHANGE) | karambwan 1176-1178, minnow 19298, Prifddinas 21778-21780 were spawned but the viewport dropped them (910 table: RENAMED/REPURPOSED) | the viewport publishes a pinned fishing spot | the fourth pass already proved identity by SHA-256 + live menu text; spawnRegion accepted them, the viewport did not | Skills15 ghostly sole stage (1176 canInteract) |
| Deep Sea Fishing hub | NPCs absent (map present) | module 202 `sys:deep-sea-fishing` - see section 2 | Deep Sea Fishing / Deep Sea Fishing hub; map locs 110591/110860/110857/110808 | Skills15 hub + events; Wire (hub NPC_INFO) |
| Fury shark at minnows | extra catch paid the catch's XP | one extra minnow, no XP | Magnetic minnow: "Fury shark outfit's 10% extra fish chance works to catch 1 extra minnow, but does not increase experience" | Skills15 hub |
| Hub music | none (region unnamed in the 910 list) | "Deep Sea Fishing" (track 1425) in regions 8302/8303/8558/8559 | Deep Sea Fishing (music track): id 1425, "This track unlocks at the Fishing Hub." | Skills15 hub (catalog lookup) |

## 2. Deep Sea Fishing hub (module 202)

Spawned from the wiki's mapID 704 pins with the offset (1984, 6976) (the rowboat pin 152,129 is cache loc 110591 at 2136,7105).

| feature | implementation | wiki |
|---|---|---|
| Goomah 25190 at 2593,3410 | Talk to (Transcript:Goomah, three options) and Travel; Fishing 68 (boostable) | "accessed by talking to Goomah in the Fishing Guild ... level 68 Fishing" |
| Rowboat 110591 | Leave -> beside Goomah; Deposit all fish | "The rowboat also serves as an exit" |
| Bank boat 110860, magical nets 110857 | Deposit all fish (raw fish only, not minnows or boosts), Deposit (deposit box 11), Deposit all; Bank/Collect/Preset stay with the shared bank router | Patch Notes 9 Mar 2020 |
| Minnow shoals 25219 (2) | rod, no bait, 1-3 stackable minnows, 140 XP per catch; move | Minnow shoal, Magnetic minnow |
| Gut (minnow 42241) | native Make-X from the cache records of 42238/42239/42240 (300 minnows, 100 Cooking XP) | Magnetic minnow "300 minnows ... granting 100 Cooking experience" |
| Magical fishing spots 25215 (8, 4 groups) | Throw bait (79/81/80 by bait) turns both spots of the group into sea turtle/manta ray/great white shark, 50 catches, Scare away | Magical fishing spot |
| Swarm 25220 (4 tiles) | big net; level-weighted table above and below the level; 1/150 "A fish snags against the net." | Swarm |
| Jellyfish (10 spots) | green/blue, randomly electrified; electrified catch +1 stack, regular -2; at 10 stacks or during the timer the catch is prevented, stun/bind 17 ticks, 2.5 min timer; stacks cleared on leaving; debuff struct 39440 with stacks on varbit 39880 (CS11077) | Deep Sea Fishing electrified stacks |
| Sailfish | 2 regular (97, 400 XP), 1 swift (420 XP, x1.05, shorter), rare calm | Sailfish (fishing spot), Swift/Calm sailfish |
| Fishing frenzy (8 spots + frenzy/calm fish) | Fling (94, rod), 120 XP, streak +1% per 10 up to 20%, halved after 6 s idle once, lost on leaving; spot moves after 1-3 flings; HUD 1938 in the HUD Overlays slot 1477:639 (enum 7716 key 1005, struct 21302), CS14050 varbits 39864/42922/42923 | Fish (Fishing frenzy), Frenzy fish, Calm fish |
| Shared loot table | fishing notes, message in a bottle, barrel of bait, broken fishing rod, tangled fishbowl, Gregg's ring; "While fishing you find something unexpected." | Template:Deep Sea Fishing shared loot table |
| Boost items | Interact: 3 minutes, durations stack; bottle: one of three for 6 minutes (720 chooser) | item pages |
| Fishing notes | XP by level, 9,703 at 99 | Fishing notes |
| Misty 25192 | Talk to / Encounter Info (Transcript:Misty), overhead event lines | Transcript:Misty |
| Jellyfish Mender Judd 25253 | Talk to / Combine Jellyfish (thirds -> whole), transcript lines | Transcript:Jellyfish Mender Judd |
| Gregg 'Groggy' Herring 25191 + ladder 110808 Bang | transcript; returning the ring (feature tag 331) | Transcript:Gregg 'Groggy' Herring |
| Random events | scheduler 45-135 min (none at boot), weights 10/10/10/5/1/1 (merchant disabled), sea monster (raw fish feed), jellyfish invasion (Clear small jellyfish), whale (Aid: fish minnows), whirlpool (Cast for fish, Make-wish coins, >10M random boost), treasure turtle (clue reward once), Arkaneo (all three boosts 15/5 min, from everywhere); rewards 30/10 min | Deep Sea Fishing#Random events |

## 3. APPROX rows (wiki silent; documented in code as `APPROX`)

- Catch chat article/plural rule ("some" for plural/mass nouns, "an" before vowels).
- Ghostly sole quest refusal line; hub travel refusal; deposit messages; magical spot bait/level lines; the electrified stun line; event refusal lines.
- Order of highchance multipliers (tool, outfit, juju, familiar, skillchompa, DSF, spot) - "we haven't had confirmation of order".
- Swift/calm sailfish "5% higher catch rate" applied as x1.05 highchance.
- DSF additional catch gives no XP (like the cape's extra catch) and does not count towards a magical spot's 50.
- Spot timers: ordinary 320-520 ticks within 2 squares; DSF swift 100-200; calm 1/20 of moves, 600 ticks; jellyfish change 200-400 with 1/4 electrified; frenzy/calm fish 1/40 per fling, 100 ticks.
- Spot tiles: nearest fishable water within 8 of each wiki pin; frenzy spots in a north-west box (no pins).
- Swarm weights exp(-|level-fish|/4) and x3.3 chance (reproduces the level-99 sample's order).
- Frenzy success 128/256 at 1 to 256/256 at 99 ("up to a maximum of 100% success at level 99").
- Shared loot rates: 1/1000 each for the five "Rare" items, 1/10000 for the "Very rare" ring.
- Fishing notes XP curve: 9,703 at 99 scaled by the native XP-lamp base curve.
- Event goals: 15 + 10 per extra player (feeds/aids), 10 + 5 jellyfish; creature tile against the west deck; Misty "[time]" as "N minutes".
- Goomah travel arrival (beside the rowboat, the skill portal's tile) and the rowboat's return tile (beside Goomah).

## 4. LIMIT rows

- Message in a bottle: its own choice interface could not be identified in the cache; the native 720 window is used.
- Gutting and frenzy sequences: no cache-bound sequence identified; gut plays none, Fling uses the rod sequence 622 (INFERRED).
- Fishing notes redeem sound (Patch Notes 18 Nov 2019) has no identified id.
- Event skybox (night) and the D&D map icon; the rotten-fish-crate sea monster variant (barrels 110841/110842 are not placed by the map); whirlpool titles (Well of Goodwill titles not native); treasure turtle uses the native easy clue table only.
- DSF achievements (Frenzied, My Precious!, Boosted Animal, Fancy Turtle-Back, Make A Wish, Ruler of the Sea) - not in the native achievement catalogue.
- Uncharted island maps (Deep Sea Fishing) - no uncharted isle content for them.
- Minor hub NPC distractions (seagull, pelican, Minnowman, seasinger, Captain Deathbeard, falling fishers) - not built.
- Barehanded hogfish (Havenhythe), claret crab, giant crayfish, fungal algae (Croesus), Wendlewick fish farm, Tarddiad floating crystals - areas/quests not native.
- Menaphos tier 8 reputation catch boost - reputation not native.
- Karambwan theft and the Agility double catch - the wiki publishes no rate.

## 5. Not built (and why)

- **Fish Flingers** (D&D on Isla Anglerine): a whole timed multiplayer minigame (10-minute competitions every 20 minutes,
  tackle-combination search with 33/16/0% rating per part, depletion, big-fish assists, the 48-point score, tokens, medals,
  reward shop). Evidence gathered for the follow-up: the island IS in the 2721 map (region 10295: portal 3826 at 2588,3528,
  noticeboard 72695, 27 "Fish-near" barrels 3831); fishermen 15567 (Fishing Guild 2618,3385 and the hub 2126,7105) and 15568
  (island); control panel 923 (bait buttons 13-27 odd, hooks 1-11 odd, weights 39-41, Cast 73, Clear line 75; scripts
  253/263/265/266 draw the selections), status panel 919 (Heaviest/Total fish/Total weight/Total assists, timer, Catch
  History, Ratings; scripts 253/254/256/272/274), results 922 (medals, TOP FIVE, YOUR SCORE), tackle box 924; the wiki's score
  table, token rules and per-level maximum XP table (Fish Flingers#Scoring/#Rewards).
- **Fishing Trawler**, **Prifddinas Waterfall** extras (geyser, large urchin, hermit crab, shop) - not started.

## 6. Shared-file insertions (marker `// SKILLS15 fishing:`)

| file | insertion |
|---|---|
| game/.../Native950BossModuleTable.java | one row `{202,"sys:deep-sea-fishing","Native950BSysDeepSeaFishing",0}` (my reserved module id) |
| game/.../Native950RegionMusicCatalog.java | one line: hub regions resolve "Deep Sea Fishing" |
| game/.../Native950NpcViewport.java | **FRAMEWORK CHANGE**: one condition - a `Native950FishingTables.pinnedSpot` id is published like an identity-table id (proof: Native950FishingSkills15Acceptance ghostly sole stage, karambwan 1176 `canInteract`, which fails on master) |
| tests/modern947/Native950SkillNpcPopulationTest.java | count +13 (ghostly sole + 12 hub spot ids), comment says why |

Own files changed: Native950Fishing, Native950FishingTables, Native950FishingBoosts (one-line overload, EOL kept),
Native950FishingCookingAcceptance and Native950FishingTablesTest (the "trawler-only fish" assertion now allows the two DSF
magical-spot creatures - the behaviour it pinned is now inauthentic: the wiki's Deep Sea Fishing gives sea turtles and manta
rays), resources fishing-fish/spots/spawns TSVs and the pin file. New: Native950FishingSkills15, Native950FishingDeepSea,
Native950FishingDeepSeaPeople, Native950FishingDeepSeaEvents, Native950FishingSpotMovement, Native950BSysDeepSeaFishing,
Native950FishingSkills15Acceptance, Native950FishingSkills15WireAcceptance. Save tags: 330 (DSF boosts), 331 (Gregg's ring).

## 7. Tests and results

- `q_compile_full fishing` OK.
- JUnit gate (`junit-gate.sh`): 3,777 run, 6 failures = the baseline (City populations x2, Bindings x4).
- Native950FishingSkills15Acceptance: PASS 149 checks (real encrypted input, real ticks; RNG pinned where needed).
- Native950FishingSkills15WireAcceptance: PASS 6 checks (world-admitted session: PLAYER_INFO 10009 and 23793, hub NPC_INFO).
- Negative control `tools/skills15-fishing/FishingNegativeControl.java`: on out/base + master resources 6 FAIL (crayfish 619,
  no minnow shoal/ghostly sole/sailfish rows, no hub music, no module); on the branch ALL PASS.
- Acceptance gate (out/gate-fishing): see section 9.

## 8. Live checks for the user

- `;;nxt level 10 99`, `;;item 307 1`, `;;item 305 1`, `;;tele 2593 3410 0` -> Goomah (Talk to / Travel) -> the hub.
- In the hub: minnow shoals south-east (Catch), `;;item 42241 300` then Gut (Make-X), `;;item 42238 1` -> Throw bait on a magical
  spot, jellyfish north, sailfish north-east, frenzy fish north-west (Fling, watch the Fishing Frenzy HUD and streak), swarm
  south-west with the big net, Misty (Encounter Info), Judd (Combine Jellyfish with `;;item 42260 1` + `;;item 42262 1`).
- Boost items: `;;item 42283 1` / `42284` / `42285` / `42282` (Interact) - buff bar icons with timers.
- Crayfish: `;;nxt fishing crayfish` with `;;item 13431 1` - the cage animation (10009) and its sound.
- Skillchompa: `;;item 31595 50` then fish anything at level 31+ - the throw animation and +10% XP.
- Ghostly sole: `;;tele 1134 1727 1`, rod + `;;item 313 50` (requires Necromancy! complete or a Necromancy veteran).
- Spot movement: stand at any spot for ~4-8 minutes; the spot steps one or two squares and fishing stops.
- Tavia's rod `;;item 42276 1` (wield) - very rare proc message.

## 9. Acceptance gate

`gate.sh accept --tree wt/fishing --classes out/fishing-full --label fishing` (28 programs, frozen classes):
23 PASS - both new acceptances, all seven older Fishing acceptances (Cooking, Outfit 5135 checks, Gloves, SharkNecklace,
Effigy, Dwarven, Release 114), Production, Skilling, SkillGuide, MusicUi, Achievements, NpcSkills, SkillPortal,
AchievementFishing, AchievementOtto, DialogueServices, GameSettings, GatheringGloves, DgFishingRemaster, Arc.
5 FAIL, each on the known list with the SAME first error as master: CityPopulation ("needs a fresh isolated JVM"),
World ("Spawn whitelist differs ... 5115"), Skillingfix ("dragon manure ..."), AchievementProvisions ("Actual source
increments shared total 2"), BossSeam ("H31: the lodestone gate ..." after 90 checks - rerun on master out/base:
identical, out/gate-fishing-master). After the Fury commit: rebuilt out/fishing-full and re-gated (out/gate-fishing2):
Skills15 149 PASS, Wire PASS, Outfit PASS, Cooking PASS. `q_check_eol fishing`: 0 rewritten files.
