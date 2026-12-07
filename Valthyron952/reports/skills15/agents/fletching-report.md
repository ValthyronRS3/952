# SKILLS15 Fletching report (b/fletching, 4-5 Oct 2026)

Branch `b/fletching` in `temp/skills15/wt/fletching` (base master 58a416f). Audit: `status/fletching-audit.md`.
Sources: fresh RS3 wiki (Fletching, Transcript:Fletching, Transcript:Crystal knife, Transcript:Amulet of Fletcher's
Offerings, Transcript:Fenmoor Totems and every item page cited below) and the Bucket `recipe` table (724 Fletching rows,
`temp/skills15/wiki/fletching/recipes-fletching-20261004.json`); the 950 cache (2721) through probes in the session
scratchpad (`fl/`: FletchDump, SeqScan, SkillFx, FletchUiCoverage, FletchObjCoverage, MapFind, Near).

## What the audit found first
- All 248 existing table rows match the wiki on level, ticks, batch and materials; one XP value was wrong (Black brutal).
- **Dialogue substitutes:** every Fletching item-on-item pair (421), backpack option (166) and station option (portable
  fletcher Fletch/Ammo/String, workbench Use/Fletch/Ammo/String, 12 inventories each) was driven through real encrypted
  input: all open the native 1370/1371 Make-X window. The only chat menu left is the portable fletcher's Configure, which is
  a left-click option chooser, not a production choice. Missing routes were the dinarrow chain's own backpack options
  ('Flight' / 'Charge': "has not been ported yet") - now native Make-X.
- Many sequences were wrong for the item held (unstrung crossbows had none at all) - section "Sequences".

## Changes (item -> before -> after -> evidence -> test)
| item | before | after | evidence (wiki page: quote / cache) | test |
|---|---|---|---|---|
| Black brutal XP | 38.4 | 6.4 per 6 arrows | Black brutal: "skill1exp = 6.4", output 6; Fletching arrows table "1.1" per arrow | S15 #42 |
| Blisterwood staff/polearm/stake/off-hand stake, wand/orb/sickle/off-hand sickle/stock/stake-thrower (u)/stake-thrower, shaft | absent | 12 rows; stake 100 XP per 10; shaft needs a knife | Blisterwood staff/stake/shaft pages ("tool = Knife", "skill1exp = 100", output 10); records 21580-37259 | S15 #content, FourthPass every-row |
| Blisterwood gates 62/45, 62/135, 62/142 | n/a | one predicate each; open while The Branches of Darkmeyer (184) / The Lord of Vampyrium (216) / River of Blood (220) are not native | brief quest-gate rule; Native950QuestRegistry | FletchingTest |
| Black stone arrows | absent | row 47501 (92, 189 XP, 2 ticks); locked until bought | Black stone arrows: "must first be purchased for 350,000 Dungeoneering tokens from the Daemonheim Rewards shop" | S15 (locked, buy 350,000, second buy refused, make, tag 365 round trip) |
| Daemonheim Rewards "Black stone arrows" | sold a stack of arrows | sells the recipe unlock (feature tag 365 bit 0) | same | S15 |
| Havensilver bolt / +1 / +2 | absent | 3 rows; bolt 2.5 XP per 10 | Havensilver bolt: "xp = 2.5", "requires finding the havensilver schematic for Liat" | S15 |
| Fletcher's outfit | no effect on ordinary Fletching (native addXp skips the legacy hook) | +1%/piece, +1% set = 6% on every Fletching XP path | Fletcher's outfit: "Each piece ... 1% ... total experience boost of 6%" | S15 #45 |
| Amulet of Offerings 57527 | none | +3% Fletching XP, stacks with the outfit | Amulet of Offerings: "providing a 3% bonus to any Crafting and Fletching experience gained, which stacks with ..." | S15 #48 |
| Amulet of Fletcher's Offerings 57532 | none | +10% base XP, result sacrificed, 1 charge/action, transcript lines; Charge with moonstone (fill to 1,000) / moonstone dust (10 each, "How many would you like to add?", overcharge warning) | Amulet of Fletcher's Offerings + its transcript | S15 #51-52, charging stage |
| Fenshell knife 63901 | not a knife | knife alias; wielded 7% save with "Your Fenshell Knife saves you some resources."; own carving sequences; 1 tick faster at Fenmoor totems | Fenshell knife page | S15 #37-38, Fenmoor #17 |
| Beaver familiar | nothing | logs used on your beaver open the knife-on-logs Make-X | Fletching: "The beaver acts as a knife ... you use your log on your beaver" | S15 beaver |
| Fletching cape perk | excluded headless arrows | extra bundle of headless arrows too | Fletching cape 17 July 2023: "craft extra ranged ammunition and headless arrows" | S15 cape check |
| Transcript lines | missing | "You add a string to the bow.", "You attach the stock to the limbs and create an unstrung crossbow.", "You carefully cut the wood into: [Item]." / "... into [number] arrow shafts.", crystal knife effect lines (cyan), "Your crystal knife has degraded and is untradeable in this state.", "... fully degraded and reverts to crystal seed." | Transcript:Fletching, Transcript:Crystal knife | S15 transcript stage |
| 'Flight' (Tempered fungal shaft, Dinosaur 'propellant'), 'Charge' (Dinarrow, resonant anima) | "not ported yet" | native Make-X on Headless dinarrow / Elder God arrows category 10648 | cache inventory options; Headless dinarrow "They can also be 'flighted'" | S15 options stage |
| Log backpack Craft -> "Choose a tool" (REQUEST from firemaking) | Craft on logs opened the Make-X directly; a tinderbox holder could only Light from the second option; no bonfire card | Craft opens the retail 1179 "Choose a tool" first: Tinderbox card (first), the production pages (Knife; incense/needle groups where the log has them), and next to a lit fire the "Add to bonfire" card last; Tinderbox runs the backpack Light route, Add to bonfire runs `Native950Bonfire.start` for the clicked log on the reachable fire; the Make-X tool button (1371:14) re-opens the same chooser; cards only for Firemaking-supported logs | Fire#Lighting: "Another way is to select "Craft" option on the logs in the backpack and select "Tinderbox" in the dialogue box."; Bonfire#Adding logs: "Left-click on the log to open the "Choose a Tool" interface while standing near a fire and then select "Add to bonfire"."; File:Bonfire logs craft menu.png (cards Tinderbox, Knife, Add to bonfire). Cache: 590 "Tinderbox" param 2993 = 17 (Firemaking tool category, like 946 Knife = 19) CACHE-PROVEN; 24291 "Add to bonfire" dummy tool item, param 2993 = 17, INFERRED (twin 31442 same param; 24291 is the card the fire's "Use" chooser binds on b/firemaking) | Native950FletchingLogCardsAcceptance 18; NativeSelection/WoodShavings/MasterworkBowChain/Production acceptances updated |
| Fenmoor Totems (Fletching side) | absent | Mossteeth 25641 (spawn row, transcript conversation + promise, Collect rewards), totem deposit pile 140887 (Deposit/Check, 100 cap), three hotspot multilocs 140872-140874 (forms via varbits 61959/61962/61965), carving 310/430/705 XP per root/bark/log, lowest tier first, backpack before pile, first-totem head start, bundles kept by Mossteeth (max 10), bundle tables (1 / 2 / 3-5 rolls) | Fenmoor Totems, Toad/Mollusc/Elemental totem, Totem deposit pile, bundle pages, Transcript:Fenmoor Totems | Native950FletchingFenmoorAcceptance 17 |

## Sequences (frame sounds travel with them; all index-14 archives exist)
| recipes | before | after | grade / proof |
|---|---|---|---|
| stock + limbs (12 unstrung crossbows, eldritch, primal) | -1 | 4436, 4437, 38016-38026, 38027, 36387 | CACHE-PROVEN: each sequence holds that stock + those limbs (no frame sound in cache) |
| dragon/orikalkum/necronium/bane/elder/primal stringing (+2h/off-hand) | 6677 (rune cb held) | 18807, 38028, 38029, 38031, 38032, 36454 | CACHE-PROVEN (held unstrung crossbow); sounds 32952/34859/30183/26528 |
| acadia shortbow/longbow, eternal magic shortbow/longbow stringing | maple/elder | 38050, 38051, 36455, 38052 | CACHE-PROVEN (held unstrung bow); 38050/38051 carry sounds 523/524 (cache) |
| eternal magic stock/shortbow(u)/longbow(u)/shaft/box/staff/wand/orb, unfinished projects | 24939 (magic logs) | 36442 | CACHE-PROVEN (knife + eternal magic logs); projects INFERRED |
| gem bolt tips | 886 (diamond held) | 22778 opal, 22779 jade, 22780 topaz, 22774 sapphire, 22775 emerald, 22776 ruby, 22777 diamond, 22781 dragonstone, 22782 onyx, 24309 hydrix | CACHE-PROVEN; same family Crafting gem cutting uses; sound 3596 |
| pearl bolt tips (both records) | 886 | 4470 | CACHE-PROVEN (chisel + oyster pearl) |
| primal arrows | 19516 | 36441 | CACHE-PROVEN (eternal magic headless shaft held) |
| crystal knife / Fenshell knife in use | ordinary knife | crystal 25184/25185/36443/25188/25187, fenshell 38225/38228/38229/38226/38227 | CACHE-PROVEN (that knife held, same frames and sounds 17197/57730) |
| unstable protean logs | stable 26269/26267 | 35807/35806 | CACHE-PROVEN (unstable logs held) |
| kebbit bolts | 886 | 24944 | INFERRED: holds knife + kebbit spike; the wiki tool is a chisel |
| wolf bone arrowheads | 886 | 3102 (chisel held) | INFERRED: no sequence holds wolf bones |
| Blisterwood carving | n/a | 24942 (knife alone) | INFERRED: no sequence holds blisterwood logs |
| Fenmoor carving | n/a | 38120 / crystal 38122 / fenshell 38124 (49 frames, sounds 57742/57730) | INFERRED: added with the Fenshell knife variants |
Preview: `;;anim <id>` (or the live action) for every INFERRED row.

Visual effects: Fletching has no tile/loc effects; protean hybrid spot 5460 (model 103397) rides the player mask.

## APPROX / LIMIT
- APPROX (wiki silent): Off-hand blisterwood sickle ticks (3, as the main hand); Havensilver ticks (1, as bolt feathering);
  Havensilver +1/+2 level/XP from the cache records; Fenmoor progress model (1,000 points, frame 280, carved 775; points per
  material reproduce every published count range), 4-tick carve, small/standard bundle weights (grand bundle fractions),
  Mossteeth's tile (east of the pile), Deposit/Check/level/complete/bundle chat wording.
- APPROX (wiki silent): the fire search for the "Add to bonfire" card scans the 5x5 tiles around the player ("while standing near a fire") and
  keeps the fire's own reach rule (`Native950FiremakingCatalog.withinReach`); the retail distance is not published.
- LIMIT: the retail log chooser shows only Tinderbox / Knife / Add to bonfire; ours also lists the incense-stick and Crafting wand
  production pages a log already carried before this pass (pre-existing union of the log's Craft rows, pinned by
  Native950FletchingNativeSelectionAcceptance) - removing them is a cooking/firemaking/crafting routing question, not Fletching's.
- LIMIT: Make-X progress window 1251 + first-product timing (coordinator-owned, accepted); petrified trees, swamp braziers, Dry
  Heat, petrified knot (Woodcutting/Firemaking; trees not placed in the 2721 map) - petrified wood cannot be gathered yet;
  Fenmoor first-talk camera cutscene and Mama-Rummer-Totummer/Hot Knot achievements (not in the native achievement data);
  Havensilver schematic from Liat (Havenhythe content not native) so 62/327 stays open; Stealing Creation (clay knives,
  class arrows) - minigame not native; Chima bowstring is a spinning-wheel product (REQUEST to crafting).

## Shared-file insertions (all marked `// SKILLS15 fletching`)
- `Native950Interactions.java` (11 one-line insertions): Fletcher's Offerings count hook; Fenmoor tick; Fenmoor object accept +
  dispatch; Mossteeth accept + dispatch; beaver item-on-familiar; Fletcher's Offerings Charge (backpack, worn); totem bundle
  Open; Fenmoor multiloc match.
- `Native950Production.java` (3): Fletching XP through `Native950FletchingSkills15.completed`; `'flight'`/`charge` options.
- `Native950ProductionMenu.java` (8 marked `// SKILLS15 fletching` insertions, additive): public `Card` type + `cards` field +
  `slots()`/`slotIcons()`/public `toolIcons()`; `openChoices(title,list,extra)` overload (the old signature delegates); with any
  card present the single-category and grouped paths open the 1179 chooser first instead of the Make-X; `chooseTool` runs a
  card or activates a page; tool button / `activate` / `refresh` count cards; `close()` clears cards. No behaviour change
  when no cards are passed (every other caller).
- `Native950Interactions.java` (+1, now 12): the log Craft union branch passes `Native950FletchingLogCards.cards(player,item,
  this::observeInventory)` to `openChoices`.
- `Native950ProductionAcceptance.java` (shared test, 2 marked lines): the log click steps through the chooser's Knife card.
- `Native950ProductionThirdPassAcceptance.java` (shared test, 3 marked pins): ordinary 399 (master 383 + 16 Fletching rows), crafting 726 and
  exercised 108 (both already master's values; the pinned 725/107 were stale) - see "Gate results".
- `Native950ProductionAction.java` (1 changed line, line 46 - the coordinator's b/skills also edits this file for the 1251
  progress window; keep BOTH): before `if(recipe.animation>=0)player.setNextAnimation(new Animation(recipe.animation));`
  after `if(recipe.animation>=0)player.setNextAnimation(new Animation(Native950FletchingSkills15.animation(player,recipe))); // SKILLS15 fletching: crystal/fenshell knife variants (identity for every other recipe)`.
  Not related to 1251.
- `Native950DgRewardsShop.java` (appended to one existing line): Black stone arrows reward = unlock.
- `data/npcs/spawns.json` (1 row at the end): Mossteeth 25641 at 3921,1432,0.
- Fletching-owned: FletchingPerks, FletchingGates, FletchingKnife, FletchingProjects, FletchingProtean, FletchingDraconic,
  FletchingWoodShavings, fletching TSV/pin files; new: Native950FletchingSkills15, Native950FletchingOfferings,
  Native950FletchingFenmoor (+ acceptances), fletching-fenmoor-950.properties.

## Tests
- New `Native950FletchingSkills15Acceptance` (103 checks) and `Native950FletchingFenmoorAcceptance` (17 checks): PASS.
- New `Native950FletchingLogCardsAcceptance` (18 checks): PASS on the branch (log: out/gate-fletching3/). Negative control 5 Oct:
  compiled against `out/base` (master 58a416f) and run on master classes/resources -> fails at check 1 "Craft on logs opens the
  retail Choose a tool before any Make-X" (log: out/fletching-neg/Native950FletchingLogCardsAcceptance.log).
- Negative control (classes compiled against `out/base`, run on master resources): Skills15 fails at check 4 (no sequence
  4436 on stock + limbs), Fenmoor fails at check 2 (nothing answers the pile).
- Changed, because the pinned behaviour was inauthentic or the table grew: `Native950FletchingTest` (264 rows; animations
  22778/4436/18807/36442 instead of 886/-1; gate 62/202 enforced, 7 unenforced pairs) and
  `Native950FletchingFourthPassAcceptance` (277 rows, 266 exercised + quest-gated, 7 unenforced, black stone granted).
- Changed because the pinned flow was inauthentic (wiki Fire#Lighting / Bonfire#Adding logs: the log's Craft opens the
  "Choose a tool" on the click itself): `Native950FletchingNativeSelectionAcceptance` ("opens its genuine native wood grid
  directly" -> "through the chooser's Knife card"; group index offset for cards flagged first), `Native950FletchingWoodShavings
  Acceptance` (2 clicks), `Native950MasterworkBowChainAcceptance` (1), `Native950ProductionAcceptance` (1, shared). Each adds a
  `knife(f)` step that answers the real 1179 pause button of the Knife card; no check was weakened. Merge note: any acceptance on
  another branch that clicks backpack Craft on a burnable log needs the same step (none found on the 14 other b/* branches).
- JUnit: `Native950FletchingTest` unchanged this session.
- Gates: see "Gate results" below.

## Gate results (5 Oct 2026, HEAD after the log-cards commit)
- `q_compile_full fletching`: OK (out/fletching-full).
- Acceptance gate `out/gate-fletching3` (39 programs = the 38 of gate-fletching2 + Native950FletchingLogCardsAcceptance):
  39/39 = 38 PASS + Native950ProductionThirdPassAcceptance NOW-PASS after its stale pins were re-derived (cmp_known: PASS=38 NOW-PASS=1 KNOWN=0 KNOWN-DIFF=0 NEW-FAIL=0, out/gate-fletching3.summary); the LogCards program PASS 18 checks
- Earlier gate `out/gate-fletching2` (16c26c0, 38 programs): 37 PASS; FAIL only Native950ProductionThirdPassAcceptance, known failing
  on master ("Expected369 non-Herblore ordinary recipes, got 383" on master -> "got 399" here: the +16 Fletching rows of this
  branch) = KNOWN-DIFF caused by this branch.
- ThirdPass re-derivation (5 Oct, shared test `Native950ProductionThirdPassAcceptance`, 3 marked `// SKILLS15 fletching` pins):
  the program's pinned counts were stale on master already (it stops at the first). Proven by running this branch's test source
  against `out/base` (master 58a416f classes + resources, out/fletching-tp-master/run.log): master counts ordinary 383, crafting
  726 (pinned 725), exercised third-pass rows 108 (pinned 107) and PASSES with those three values. The branch adds exactly +16
  ordinary Fletching rows (399 = 383 + 12 Blisterwood + black stone arrows + 3 Havensilver; none of them matches the exercised
  filter "Mix tar"/"Cut bolt tips"/"Prepare") and no Crafting row, so the pins are now 399 / 726 / 108 and the program PASSES on
  the branch (NOW-PASS in cmp_known). Merge note: the 399 is a branch count - re-derive at merge (other branches add rows).
- JUnit gate `out/gate-fletching-junit2` (final tree): Tests run 3,777, Failures 6 = baseline exactly (City populations x2:
  theHybridTakeoverReplacesOnlyTheIdentitiesTheTablesName, theAuthoredCeilingHoldsTheWholeCorpus; Bindings x4:
  m3SlotsInterfacesAndVarsAreBoundExactlyAsTheEvidenceStates, resolverPassesKnownIdsAndCountsEveryAbsentOne,
  unverifiedPacketMarksTheOpUnavailableInsteadOfInventingAnOpcode, tableLoadsFromTheClasspathAndEveryLookupResolves). The
  branch changes `Native950FletchingTest` expectations only, so the run count equals the baseline.
- `q_check_eol fletching`: 0 rewritten files.

## Still different from the wiki
- 1251 progress window (coordinator), petrified wood gathering (woodcutting/firemaking, trees not placed), Stealing
  Creation, Liat schematic, Chima bowstring spinning (crafting), Fenmoor achievements.
- Not done (optional REQUEST from smithing): amulet of the expert (59233 new = 250 charges, 59235 used; wiki: "the amulet will
  consume one charge per action and grant 20% extra progress (rounded down)" for "Martial equipment (Fletching)"). Masterwork
  bow finishing exists here (`Native950MasterworkBowProjects` rows with points/ticks), but `Native950SmithingSkills15Core.amulet/
  charges` lives on b/smithing only; after the merge the hook is one line in `Native950MasterworkBowProjects` where a project
  advances by `r.points` per action: add `Native950SmithingSkills15Core.charges(p)`-backed +20% progress (floor) and consume one
  charge. Recorded as not done rather than copying the class.
- Not done (firemaking announcement): wergali incense "auto-string bow / add feathers (0.5%/potency)" via
  `Native950FiremakingIncense.wergaliAutoFinish(Player)` - the class is on b/firemaking only; after the merge the hook is one line
  in `Native950FletchingSkills15.completed` (roll once per strung bow / feathered batch, add the finished product without a
  second action). The wiki Fletching page does not describe the effect beyond the incense table.

## Live check (dev commands)
- `;;nxt 110` then `;;item 9440 5` + `;;item 9420 5`: use stock on limbs -> Make-X, sequence 4436, "You attach the stock ...".
- `;;item 1609 20` + chisel: opal bolt tips play 22778 (opal held). `;;item 25478` + `;;item 9438`: dragon crossbow 18807.
- `;;item 63901` wield, knife on logs: fenshell carving 38225; `;;item 32635`: crystal carving 25184.
- `;;item 36899`..`36895` + `;;item 57527` / `;;item 57532`: outfit 6%, +3% / +10% with sacrifice; Charge with `;;item 57546 5`.
- `;;item 21600 5` + knife: Blisterwood Make-X. `;;item 47496 15` + `;;item 47554 15`: locked until Daemonheim Rewards purchase.
- `;;item 53083 15` + `;;item 53073 15`: 'Flight'; `;;item 53038 15` + `;;item 51804`: 'Charge'.
- `;;tele 3916 1428 0` (Fenmoor): talk to Mossteeth, `;;item 63888 20`, Deposit, carve the toad totem, Complete, Collect.
- Summon a beaver (`;;item 12021`), use logs on it.
- Log chooser: `;;item 1511 5` then left-click (Craft) the logs: the "Choose a tool" window opens with Tinderbox first and Knife
  after it (plus the incense/wand pages); Tinderbox lights the log where you stand; stand next to the fire and click the logs
  again: "Add to bonfire" is the last card and burns that log on the fire; the Make-X's tool button re-opens the same cards.
  `;;item 50` + `;;item 1777`: String on the unstrung bow still opens the Make-X directly (no cards on non-logs).
