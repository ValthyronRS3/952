# archaeology - BIG8 PASS 2 report ("Finish Archaeology")

Branch `q/archaeology` (worktree `temp/big8p2/wt/archaeology`, base master 8746a91), 19 commits, head c43ba43. RS3 wiki fetched 27-28 Sep 2026 (the wiki wins every contradiction); ids from the 950 cache; XP 1x.

## What pass 2 built (wiki citations)

### Retail interfaces (replacing pass-1 chooser menus)
| Interface | Where | Bound behaviour |
|---|---|---|
| 691 Relic powers (800x450, 1477:735) | monolith "Manage powers"; Archaeology cape "Relic powers" at a bank ([[Relic powers]]: "Wearing the Archaeology cape ... modify their relic powers at banks") | tabs/loadouts, slot select, 33-power list (enum 14090 -> DB table 94), Harness/Unharness, Activate loadout; vars 9312/11743, 57205, 57207+4L+s, 12086, research bits, varbit 48164 |
| 656 Collections (650x450, large panel 1477:730) | collectors' "Archaeology collection" | collector row (varp 9212, table 83), selected collection 9213, per-artefact varbits (script 14499), op2 Contribute, Contribute all, Claim, op10 Examine |
| 667 Dig sites map (576x360) | Guild dig-sites map "View", master hat "Teleport" | site list (enum 14057 -> table 86), Info / Fast travel, "You are here" (script 14794) |
| 693 Research Management (720x520) | research notes "Manage" | general list (enum 14093) and special list (enum 14094, 63 rows) - Select; duration 1/2/4/8/12/24 h (191); Research / Terminate / View Report (193); team management rows (tier enums 14496-14500) + Assign/Unassign (110); vars: discovered 9297/9298/11740, completed 9299/9300/11741, rank varbit 46468, team 46618-46622 (varp 9287 = 1), researcher unlock varbits 46852-46858, expedition 46617/46623/46624/46625/46626 + client timer slot 8 (varbit 16990 = end minute - 22,000,000), selection varps 9284-9286 |
| 685 Archaeology journal (800 wide, 1477:730) | journal "Read" (backpack and pocket) | display-only window (tabs switch client-side); opening republishes relic, research and mystery vars; journal "Information"/"Material storage information" open the material storage window |
| 664 Certificate of Qualification (632x352) | each qualification ceremony | rank text + the retail reward lines from the qualification achievement structs 12196-12199 (param 6414) |

**Var delivery fix:** `VarsManager.sendVar` goes through the 947 binding table, which dropped every Archaeology varp
("writer rejected varp ...: id is not bound"). All Archaeology windows now write VARP_LARGE straight to the channel
(`Native950ArchaeologyUi.varp/varbit`, per-channel sent cache; the boss log / Beasts pattern). Pass-1 publishing was
silently lost before this.

### Invention (via the Invention helpers, per the ownership rule)
Augmented mattocks (bronze-to-imcando + crystal/elder/imcando ... 5 pairs): charge drain, Honed, Hasty, Preservationist,
Furnace, Imp Souled, Fortune, Charitable, Refined, Scraps, and mattock item XP (28.8%) + Prosper via
`Native950InventionTools` ([[Augmented mattock]], perk pages).

### Relic powers
All pass-1 "not wired" effects now act in their host systems except Nexus Mod and luck beyond geodes: Font of Life,
Berserker's Fury, Death Ward, Fury of the Small, Conservation of Energy, Persistent Rage, Shadow's Grace, Blessing of Het,
Hungry Like the Wolf, Death Note, Abyssal Link, Spirit Weaver, Sticky Fingers, Divine Conversion, Bait and Switch, Always
Adze, Pharm Ecology, Unexpected Diplomacy, Deathless, Slayer Introspection ([[Relic powers]] and each power's page).
Relic sources ([[<power>]] "Obtaining"): combinations (Dharok's Memento, Tear of Inanna, Threads of Fate, Abyssal
Gatestone, Goblin Warpaints, Helm of Terror, Hands of Glory in ring order), hand-ins (Armadyl, Reldo, Fairy Queen,
Koschei/Kharshai, Dagon the Gatekeeper), Seed of the Charyou Tree with flame gloves + 79 Firemaking.

### Research ([[Research]], [[Qualifications]])
72 research rows (9 general + 63 special, DB table 90), study scenery (multilocs, "Study"), strange writings with the
master outfit, 21 researchers (table 91) with speed/cost/perks, recruiting by artefact, team size 2/3/4/5 by
qualification, returns with Resourceful / Extra Resourceful / Third Age Expert / Elissa / Treasure Hoarder / Meticulous,
Terminate. Reiniger's qualification supplies ("a material manual, a hi-spec monocle, and a tarpaulin sheet" for
Intern; N of each + N teas for Assistant..Guildmaster). Qualification titles "the Archaeology Assistant/Associate/
Professor/Guildmaster" (title structs 29565-29568, owned from each rank).

### Mysteries ([[Mysteries]], each mystery's page) - 27 of 52 solvable
- Data: DB table 92 (52 rows) joined to client script 14584's completion checks (`resources/native950/archaeology/
  mysteries-950.tsv`); finds (`lore-950.tsv`): 103 lore pages from the wiki drop tables (Bucket dropsline) + 10
  Daemonheim memory objects.
- Lore pages drop once each ("Each page will be received only once") from their hotspots; journal varps
  9205/9206/9207/9564/11732 (script 13039); memory objects -> varp 11733 when handed to Skaldrun (script 18966).
- Solvable: the 20 lore mysteries (Queen of the Icyene, The Dour of Bable, Fall and Rise, The Epic of Hebe, The Cult
  of Orcus, Shadow Fall, Decimation, Atonement, The Spy Who Loved Metal, A Study in Aether, The First Commander, Heart of
  the Forge, Forge War!, Crypt o' Zoology, Death Watch, Free Your Mind, I Am Become Death, Night Theatre, Shadows of the
  Colossi, Cult Classic) at the site manager's "Mysteries"; Eyes in Their Stars (its four pages - 14584 counts it
  solved); A New Home / A New Form (Skaldrun); Secrets of the Monolith (Mysterious Monolith: Existence); Writings on the
  Walls (study, research, study again); **Breaking the Seal** (Dr Nabanik -> damaged seal, fort debris level-12
  excavation in four stages, restored seal opens the fort entrance; varbit 47184 drives the 950 map's multiloc 116920)
  and **Fallen Angels** (icyene remains, Vanescula, rebury the empty grave 116491 with a restored 'frying pan'; varbit
  47035). Wiki XP per mystery; Mystery Solver I-VIII milestones; the qualification Mystery Solver line (1/10/15/20) is
  enforced again.
- Site managers the 950 map omits are placed: Vanescula Drakan (26939, her wiki tile 3696,3209), Jimmy (22441),
  Skaldrun (4661) and Utu (22529) beside their dig site landings (authored rows via `Native950AuthoredSources`).

### Other
Dig site map + master hat Teleport / Quick teleport / Configure; cape "Relic powers" within 8 squares of a bank;
auto-screener v1.080 (Activate/Deactivate/Check, 3.33 charge per soil, hotspot-only materials, and cache soil into the
cache's material - [[Auto-screener v1.080]]); Invention blueprint discovered from the Guild; cup of soil tea (+2,
brewing); Archaeology levels boostable for hotspots/caches/restoration/screening.

## Still missing (and why)
- **25 puzzle mysteries** (Prison Break, Time Served, The Forgotten Prisoner, The Vault of Shadows, Hallowed Be...,
  The Everlight, Embrace the Chaos, Contract Claws, Dagon Bye, Leap of Faith, Wing Out, Howl's Floating Workshop, Out of
  the Crucible, Into the Forge, You Have Chosen..., Teleport Node On, Know Thy Measure, Fragmented Memories, Mysterious
  City, Empty Children, Secrets of the Inquisition, A New Age, Path of the Initiate, Inside You There Are Two Wolves, The
  Final Revolution): each is a mini-quest with scenery states, NPC dialogue and cutscenes; their completion varbits are
  mapped and carried (Progress ext 2 steps) so a later port only advances them. Mysterious City's +150 monolith energy
  stays granted at level 120 (pass-1 deviation).
- **Fixate**: cast from the ability book on a hotspot; the native ability book has no target-casting surface
  (`Native950MagicTargetSpells`: "that interface is not bound"). State fields exist.
- **Signs of the porter**: no native porter system exists (Divination); nothing to route materials through.
- **POH replica art**, **pickpocketing archaeology professors** (Thieving table), **Dragonkin remains / Orthen rubble
  / event hotspots**: other features' tables; not touched.
- Relic: Nexus Mod (native Abyss already lands centrally), luck powers beyond geodes (no native luck system),
  Heightened Senses basic-attack path still capped at 100%, Deathless has no winterface text, unharness confirmation
  popup (691:73/75) not shown.
- Research window: dig-site-manager researchers and Tali show locked in 693 (their unlock is an achievement check,
  script 13280, the port cannot answer); server-side they stay ungated. Terminate refunds nothing (wiki silent).

## Approximations (stated in code)
Lore page / memory object / icyene remains rates 1/50 (Uncommon) and 1/200 (Rare) per successful excavation (wiki
gives only "Uncommon"/"Rare"); fort debris 15 successes per stage; research returns MATERIALS_PER_HOUR=5,
ARTEFACT_PERCENT_PER_HOUR=2; Jimmy/Skaldrun/Utu stand beside their dig-site landing (wiki tiles are world-map display
coordinates of instanced areas); lore-mystery managers solve through their "Mysteries" option (retail: Talk-to).

## Save tags
Range 80-84 only. Tag 80 Progress: ext 1 (research discovered/done, researchers, team, Fixate fields, flags) and ext 2
(lore bits, mysteries solved, memory found/given, 64 puzzle steps, mystery flags) - both appended, marker-guarded;
tag 84 Field ext 1 (research index/team/base minutes). Old saves load (acceptance: a save without ext 2 keeps ext 1
and starts mysteries empty). Boss row 156 unused.

## Shared insertions (all marked `// BIG8P2 archaeology:`)
Native950Interactions (7: button router, CLOSE_MODAL, dialogue cancel, afterMovement tick, worn options, item-on-item,
item-on-NPC), Player (1, Font of Life), Native950AuthoredSources (1, placed managers), Native950CustomizationsUi (2,
titles), Native950CombatPrayer (3 lines, damage wrapper), Native950Abilities (3), Native950AbilityExpansion (1),
Native950Powerbursts (1), Native950MeleeCombat (1), Native950Food (1), Native950Potions (1), Native950Loot (1),
Native950MiningBoosts (1), Native950MagicTeleports (3), Native950ProductionAction (2), Native950Thieving (3),
Native950Divination (1), Native950Fishing (1), Native950Farming (1), Native950BSysHeartOfGielinor (1),
Native950Slayer (2), Native950SlayerDialogue (1), Native950Dungeoneering (1), Woodcutting (3). No reformatting; EOL kept.

## Tests
- `Native950ArchaeologyPass2Acceptance` (new): PASS 704 checks, 72 encrypted client inputs, RNG pinned (950_2828);
  sections mattock, relics, effects, collections, research, travel, devices, mysteries, researchui, journal, puzzles.
  FAILS on master (class absent: "Could not find or load main class").
- `Native950ArchaeologyWikiPassAcceptance` PASS 424 (updated for the enforced Mystery Solver line).
- Related acceptance gate (44 programs, label archaeology-final): 41 PASS; 3 FAIL = DgRewards, WorldNpcTables,
  DialogueRoutes, all on the known-failing list and failing identically on master (checked: gate archaeology-mastercheck).
- JUnit gate: OK 3,132 tests (baseline 3,132).
- `q_check_eol archaeology`: 0.

## LIVE checks needed
1. 691/656/667/693/685/664 mounting and sizes (693 720x520 and 685 800-wide in their hosts), IF_SETEVENTS masks,
   dynamic-row clicks (693:71/77/191/168-171/183 slots) arriving as IF_BUTTON with the child index.
2. VARP_LARGE var delivery (Archaeology windows no longer rely on the 947 binding table).
3. Research window: expedition ETA from timer slot 8 (varbit 16990), Research/Terminate/View Report label switching.
4. Multiloc scenery following the mystery varbits: fort debris stages / sealed / open entrance (47184), the empty grave
   (47035), study objects, strange writings (46701).
5. Journal 685: mystery notes reading the lore varps; overview/relic/research tabs.
6. Placed managers (Vanescula, Jimmy, Skaldrun, Utu) standing on sensible tiles; their "Mysteries" option (op 3 / op 4).
7. Master hat / cape / journal worn options; auto-screener options; certificate 664 texts.
