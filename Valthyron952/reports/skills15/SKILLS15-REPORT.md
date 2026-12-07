# SKILLS15: 15 skills made authentic to the RS3 wiki (4-5 Oct 2026)

User request (4 Oct 2026, quoted in `temp/skills15/AGENT-BRIEF.md`): "audit skills against the RS3 wiki for authenticity and
implement all missing features and content. A lot of the skills have substantial content, but we need to keep refining it until
it is perfect. [...] Ensure all skills also use proper cache based UI, sound effects, and visual effects." Skills: Mining,
Smithing, Fishing, Cooking, Firemaking, Woodcutting, Farming, Herblore, Crafting, Fletching, Hunter, Divination, Runecrafting,
Agility, Thieving.

Outcome: one coordinator and 15 agents (one per skill, each in its own worktree) audited every skill against a fresh fetch of the
current RS3 wiki, fixed the wrong values and mechanics, built the missing content (Lava Flow Mine, Blast Furnace team play,
Artisans' Workshop ceremonial swords, Deep Sea Fishing hub, gnome cooking, brewing, Gnome Restaurant, incense sticks, All Fired Up
beacons, Fenmoor trees, Woodcutters' Grove elder, vine frames, Havenhythe patches, Granny Rowan's workbench, Ithell harps,
Crafting Guild Supplies, Fenmoor Totems, Puro-Puro, penguin hunting, Hefin systems, Werewolf Skullball, Pyramid Plunder, the
Thieves' Guild training floor, wicked hood, runic attuner, Abyss outer ring, Elriss's rewards, ...), replaced chat-menu
substitutes with the retail cache interfaces, bound the cache sequences (and their frame sounds), spot animations and loc
animations the skills were missing, and catalogued the areas' wiki music. The coordinator made legacy tile/loc effects reach
native clients, gave every production run the retail Make-X progress window (1251) with authentic first-product timing, and
wired King Roald III's beacon rewards. Everything is merged on branch `integration` (worktree
`temp/skills15/wt/integration`, HEAD **19a868b**: 16 merges + 131 non-merge commits over master 58a416f, which is the live tree
66d08c2 plus the coordinator's zone-effects route). The final frozen gate was launched at 08:52:52 (`out/final-gate.status`:
frozen 19a868b at 08:55:06); its numbers go in section 10.

## 1. Method

- Scratch repo `temp/skills15/repo` (master 66d08c2 = live Valthyron952 deployed 4 Oct 17:40, verified byte-identical). One
  worktree per skill (`wt/<skill>` on `b/<skill>`), coordinator `wt/skills` (`b/skills`), integration `wt/integration`.
  15 general-purpose agents (Opus, then resumed after the 2:30 am session cut and again after the 05:25 pause by 10 resume
  agents each followed by an independent verifier and one fix round; smithing had a separate fix agent).
- Brief rules (`AGENT-BRIEF.md`): the current RS3 wiki wins every contradiction (950 cache = current RS3; Old School values never
  used; removed content not built); XP is exactly 1x wiki XP; every id comes from the 950 cache and is verified BY NAME in
  `dumps/{items,npcs,objects}.txt`, cache params/structs/enums preferred over hand tables, every presentation id graded
  CACHE-PROVEN / INFERRED / UNBOUND (INFERRED ids wired but listed with a preview command; never an invented id); numbers the wiki
  does not publish are `// APPROX (wiki silent)` rows; what the engine/client cannot show is a LIMIT row, never faked; quest
  gates for non-native quests stay open but are coded as one predicate.
- Proof standard: acceptance programs drive real encrypted client input through a real session and real ticks
  (`Native950QuestTestFixture`), RNG pinned, and assert the decoded update masks / MAP_ANIM / LOC_ANIM / VARBIT / VORBIS_SOUND /
  IF_OPENSUB frames; every new acceptance was also run against master's classes (`out/base`) as a negative control and fails
  there by name; pure formulas got JUnit. An existing test was changed only where the behaviour it pinned was inauthentic
  (section 7). 25 new acceptance programs (22 by the agents + 3 by the coordinator) and 9 new JUnit classes (59 tests:
  mining 8, cooking 6, firemaking 4, farming 4, crafting 6, hunter 5, divination 9, agility 5, thieving 12).
- Ownership: `Native950<Skill>*` files and the skill's resources are the agent's; shared files only take minimal additive
  insertions marked `// SKILLS15 <skill>:` (section 6); `Native950PacketDispatcher`/`Packets`/`Protocol` were coordinator-only.
- Merges (`git log --merges master..HEAD`): 45b1777 farming, 016231b mining, 53e7952 firemaking, c9dab9e herblore, 516c0e5
  fishing (union: module table rows 200+202, region music), 95975b1 woodcutting (union: row 205, zone-effects SPOT 8439),
  3cd9eae cooking (row 203), d7c274f crafting (row 208, shops.json + shops-950.json store 2200, shop census constants),
  bbba611 fletching (Interactions count hook + crafting direct line before the log chooser), b54fd0d hunter (shops.json store
  2370, shopsfix pins, ShopBatch2 counts, NPC population census +13 fishing +2 hunter), 1af4f6e divination (region music,
  production UI catalog categories 5526/5527 + 12063), d713303 runecrafting (Interactions multiloc match), 4ea5a25 agility
  (spawns.json +9 rows after fletching's Mossteeth), ac520d6 thieving (row 214, region music, population census +1 Kelyn),
  0d50867 b/skills (Native950ProductionAction: fletching's knife-variant animation line kept beside the coordinator's 1251
  edits), b6a8aa6 smithing (region music Blast Furnace hook). Every conflict was in a shared table and resolved by union
  (keep both sides); test count constants were summed and the ThirdPass pins re-derived by running the test (section 4).
- Gate: `final-gate.sh` (frozen classes at 19a868b, full compile, the whole acceptance batch compared with
  `out/known-failing-acceptances.txt` (102 rows) by `tools/cmp_known.py`, JUnit vs the 3,777 / 6 baseline).

## 2. What changed, skill by skill

Full detail (before/after/evidence/test per row, APPROX and LIMIT lists, live checks) is in `agents/<skill>-report.md` next to
this file. "Acc." = acceptance program checks; "neg." = the negative control against master.

| Skill | Main changes | Proof | Save tags / module |
|---|---|---|---|
| Mining | Critical swing hitmark 243 and rockertunity hitmark 239 "x%1 damage!" (invented chat lines removed) with the Settings toggle struct 4124 (varbit 27189); rockertunity glow spot 7164/7165 on the rock (owner-only, re-sent every 2 ticks, cleared beyond 16 squares); swing sparks 7168/7169 (full stamina) and 7166/7167 (partial) now visible to native players; instant Prospect with the tooltip's five fields (level, hitpoints, hardness, XP multiplier); new rocks: Havensilver (1 / hp 40 / x0.66 -> 60295), Meteorite (85 / 125 / 600 / x0.94 -> 59757), Solid crystal (75 / 105 / 800 / x0.80 -> fragment 35442, +1 max fragment per crystal armour piece), Moulding Varrock/Lumbridge guards (88 / 140 / 1800 / x0.82 -> calcified fungus 52317; enriched 92 / 225 / 1900 / x0.84 -> 52319 for 150 ticks); sealed clue scrolls per rock page (soft cap 25) and Tagga's corehammer deathspore tips; Lava Flow Mine (module 200): crust 68 / x0.78 / hp 65,000 with XP x(150-flow)/100, 4 channels x 8 segments with one 50 % blockage moving every 400-700 ticks, 64 steam gauges 57033, Foreman Jaak 13395 (transcript, de-gilding), Liquid Gold Nymph (owner-only NPC 14, suit order, 2,500 XP or gilding, bar saved), boilers (Smithing 70-90, 150L-7500 XP, once an hour), Entrance 56990 / Exit 56989; music LFM "Go with the Flow" (964), Zolarea (1606), Tarddiad "Worlds Apart" (1277), Highweald Forest (1612), Croesus Front "The Graveyard" (1549); `;;nxt mining <site>` dev routes | Native950MiningSkills15Acceptance 83 (10 scenarios; neg. all 11 scenarios FAIL); JUnit Native950MiningSkills15Test 8; branch gate 18/20 (2 KNOWN); JUnit 3,785 / 6 | tag 320 (nymph bar); module 200 `sys:mining` |
| Smithing | Tri-Anvil 22725, Fremennik 113271, Kethsian 112739 (+ their forges) are ordinary stations; Barbarian anvil 113269 spears/hastae only; Dragonkin anvil 40200 (dragon platebody 14479 at 90 / 2,000 XP with blast fusion hammer 14478, pickaxe of earth and song, hatchet of ember and glade); 43 special roster rows the forge UI listed but refused (dart tips 819-824, blurite sword/limbs/bolts, obsidian armour 26124-26140, tuned bane 45321-45398, spears/hastae) and the instant anvil rows (godsword blade 11690, dragon sq 1187, dragonfire shield/ward/deflector/shroud, spirit shields, malevolent); blurite/obsidian smelting (23 smelting recipes); Blast Furnace team play (shared machinery, 1 XP per bar to other workers, pedal run-energy drain, dispenser varbit 3622 with the pouring form 9094 and Bar Stock interface 28, gauge interface 30, Foreman transcript + plan interface 29 + blast fusion hammer 1,000,000, stove grate 9085/9086/9087 by coke, constant coke burn, music "Have a Blast" 325); Artisans' Workshop: all 22 reward rows, Egil transcript + cannon exchange, Ceremonial swords D&D (Lige Tonweight 8936, interface 1074, designs 20559-20564, rating XP, outfit 1/100), Work on Your Artisan I/II (2875/2876); Orthen furnace core 50806 (Superheat Form free, Furnace Core buff 44878 +5 % for 5 min on Breakdown); Amulet of the expert 59233/59235 (+20 % burial progress, 250 charges); dart tip levels 1/10/20/30/40/50 pinned (wiki Dart tip table = cache param 2645; the quest's 20 is the gate) | Skills15Acceptance 147, BfAcceptance 27 (two real players), WorkshopAcceptance 35, CoreAcceptance 19; 93-program batch PASS=82 NOW-PASS=1 KNOWN=10 NEW-FAIL=0; JUnit 3,777 / 6; neg. 4/4 FAIL (83 javac errors against master) | tag 325 (sword orders, one-off bonuses, reward unlocks); module 201 unused |
| Fishing | Crayfish cage sequence 10009 (was the lobster pot's 619); "You catch a bass." / "some shrimps." lines; big bass 7989 / swordfish 7991 / shark 7993 at 1/1000 / 1/2500 / 1/5000; a held bonus tool (crystal rod 1.08, Tavia's 1.14, dragon harpoon 1.09, rod-o-matics) beats a belted plain tool; skillchompas 31595-31598 / 40995 (+10 % XP, throw 23793); Deep Sea Fishing boosts 39437/39438/39439 on the buff bar (tag 330) and Tavia's 1/500 proc; ghostly sole spot 30285 (66 / 130 XP, Necromancy! gate); every table spot moves within 2 squares every 320-520 ticks; Deep Sea Fishing hub (module 202): Goomah 25190 Travel at 68, rowboat 110591, bank boat 110860, minnow shoals 25219 (140 XP; Gut Make-X 300 -> 100 Cooking XP), magical spots 25215 (bait -> sea turtle / manta ray / great white, 50 catches), swarm 25220, jellyfish with electrified stacks (debuff 39440), sailfish 97 / 400 XP (swift 420), Fishing frenzy 94 / 120 XP with HUD 1938 in 1477:639, shared loot table, Misty 25192, Judd 25253, Gregg 25191 (ring, tag 331), random events (sea monster, jellyfish invasion, whale, whirlpool, treasure turtle, Arkaneo), music "Deep Sea Fishing" 1425; Fury shark extra minnow gives no XP | Native950FishingSkills15Acceptance 149; WireAcceptance 6 (PLAYER_INFO 10009/23793, hub NPC_INFO); neg. 6 FAIL on master; branch gate 23 PASS / 5 KNOWN; JUnit 3,777 / 6 | tags 330, 331; module 202 `sys:deep-sea-fishing` |
| Cooking | Karambwanji burns to Ashes 592 with the wiki line; "You deliberately burn the nicely cooked meat."; ruined chompy 2880 + 2.5 XP; "You can't cook that on a fire."; Fort kitchen tier 2 = chart low/high x103/100; Gnome cooking (crunchies / battas / gnomebowls via Make-X 9742/9741/9743, cocktails 9740, burnt variants, Drunk Dragon / Chocolate Saturday), Aluft Gianne snr. 850 and Blurberry 848 tutorials (tag 336), Gnome Restaurant (Gianne Jnr 16900, 39 customers, credits / token / tips, tag 337); Brewing (Keldagrim 7494 / Port Phasmatys 7495 vats on varbits 80/81, Make-X 10817, 3 x 640 min, outcomes 6/106/16 of 128, barrels 7431/7432, apple barrel 7403, Blandebir / Metarialus yeast; tag 335, module 203); drinking ales / kegs / cocktails with item-page heals and boosts; raw bacon stacking (Make-X 7552); cream cheeses, biscuits, cheesecakes 47383-47431; great maki / gunkan (Make-X 9964); primal feast courses 48682-48688; cooked pekin 38581/38584; ogre spit-roast 6895 (varbit 10469); heal rows; cooking urn teleport sequences 6794/6795/7126/7133/8629/36814; the 9 category-less outputs act at once instead of a chat quantity menu; stackable food eaten raw: magnetic minnow 42241 (100 LP) and biscuits 47385 (200 LP), sequence 18001/18002 | Native950CookingSkills15Acceptance 158; JUnit Native950CookingSkills15Test 6; gate cooking-reg3 34/38 (NOW-PASS 1, KNOWN 2, KNOWN-DIFF 2 = LevelUp truncated line + the ThirdPass counter, NEW-FAIL 0); JUnit 3,783 / 6; neg. fails at its first check | tags 335, 336, 337; module 203 `sys:cooking` |
| Firemaking | Incense sticks 47699-47716: Light (10 min per stick, cap 60, potency 1-4 rising every 10 min), Overload (6 sticks -> potency 4), limit 1 / 2 at 71 / 3 at 95 with an override prompt, the ">50 min" item box, 15 s reminder, buff bar structs 6938-6955 + potency varbits 43692-43709, persisted in tag 181 v2 (paused offline, kept on death); 18-herb effects API `Native950FiremakingIncense` with Tarromin (ashes banked), Torstol (XP x(1+0.005 potency)), Ranarr (prayer bonus), Lantadyme (+30 s per potency on potions >= 6 min), Marrentill / Irit (poison factor) wired; "You can't light a fire here."; fire Use with food + logs -> retail 1179 "Choose a tool" (cards 25637 Cook / 24291 Add to bonfire), "Add to bonfire" burns every usable log type; Pyro-matic sequence 30200; Prifddinas bonfires 110269-110272 save 10 % of logs; light sources Extinguish (12 pairs); Barbarian bow fires (21-99, sequence 6713, verbatim refusals); All Fired Up beacon network (14 multilocs 38448-38461 on varbits 13531-13544, per-beacon + network XP, sixth-beacon jingle 12223, tag 340, `claim()` API) | Native950FiremakingSkills15Acceptance 94; JUnit Native950FiremakingIncenseTest 4; gate 23/23 + 6/6; JUnit 3,781 / 6; neg. fails "Light consumes exactly one stick" | tag 181 v2 (incense), 340 (beacons); module 204 unused |
| Woodcutting | Transcript swing line, level gate and full-backpack chat + CS1211 pop-ups (the player now stops); Achey tree falls after one log; blessed hatchet power 100; wielded > backpack > belt on ties; Hawthorn's hatchet 63871 (+ augmented 63873) and sacred / volatile clay hatchets; +54 unrouted placed trees (Havenhythe oaks x48, achey, jungle, dead tree in snow, Grove children); Woodcutters' Grove per-tier trees (varbits 52991/52992/40098-40101); Fenmoor: Chima moss 62 / 86 XP (63892), Chimera tree 72 / 195, Fenn ivy 103 / 410; Blisterwood tree 61321 (76 / 265 XP, varbit 11039, 21 s repair, no nests); bloodwood trees (85 / 320, 25 % fell, 6 h regrowth, tag 347, logs crumble); overgrown idols (315 XP, buffs 40032-40036); branching crystal 98535 (80 / 160); Grove elder 125533 at tier 3 (125584 full / 125585 branchless, 425 XP, 5 min / 10 min, varp 10897); sealed clue scrolls per tree page (1/3,000); special teak / mahogany 2/100; wooden knot 1/6 (+25 XP) and army axe +3; splintering arrow tips 52284; bird's nest lines by destination, tier 3 Grove nests 54872-54889 (Imcando sequence, tag 345), enchanted nest 58241; Perfect Cuts (+5 % / +10 %); Lumberjack's Intuition (buff 29054, leaves spot 8439); sharpening stone 58257 (buff 29049, tag 346); eternal Identify pop-up | Native950WoodcuttingSkills15Acceptance 230 (stage 11 Grove elder 13); gate 24/24; JUnit 3,777 / 6; neg. fails in verifyCacheBindings ("Elder tree parent 125533 changed") | tags 345, 346, 347; module 205 `sys:woodcutting` |
| Farming | Raking rolls the Jagex pair 180/255 (3 successes, fails repeat); a weed falls to the floor when the backpack is full; willow Gather-Branches; patch Guide opens the skill guide on Farming (herb patches preset Herbs: varc 6483 = 21 / 6484, enum 5438); compost sequence 2283, sapling / plant pot 2272, plant pot 6 ticks only on a weeded patch; instant Check-health; nightshade without gloves = 20 poison; vine frames (5 planks + hammer, Construction 60 / 75 XP, morph 64 = 84372, sequence 3683; grapevines need it, Clear keeps it); Havenhythe patches 141112 (nightshade, varbit 62014) and 141143 (mushroom, varbit 62017); bogwart spore 64003 (69) and mourning lily seed 64002 (96); achievement-reward protections (Morytania legs, Underworld Grimoire, Desert amulet, Wilderness sword); seedlings as backpack actions (seed on pot, Water, Salvage seed 64/191); urn teleport sequences 30959-30963 / 36818; gardeners: every Pay names its patch, confirmation with "don't ask again", Talk to (advice, FT3 weeding service, shop), No weeds option (tag 350), tree removal 200 gp; FRAMEWORK: the save codec no longer zeroes Plant Power plots (section 5) | Native950FarmingSkills15Acceptance 59; JUnit Native950FarmingSkills15Test 4; batch 41/44 (3 KNOWN); JUnit 3,781 / 6; neg. 32 of 41 checks FAIL | tag 350 (gardener choices); module 206 unused |
| Herblore | Recipe table confirmed right (332 admitted cache rows = wiki; 599-row completeness table); Botanist's workbench 127675 (varbit 54486) Mix potions / Take vials (0-28); unfinished-overload finishing rows 55959-55967 (overload 1,000 XP, salve 500, supreme 600, supreme salve 700, elder 850, elder salve 750; batches 5/4/5 with the master cape) only at tier 3; Granny Rowan 26135/26136/26137 per tier with her transcript, introduction (tag 355), Prepare potions Make-X (root 5524, categories 5526/5527, noted inputs, 0 XP), Granny Rowan's Supplies store 3550 (12 rows, seven-day caps), Combine jellyfish; Decanting Options -> the retail 720 window; Morytania legs 4 / Desert amulet 4 / Envenomed / Underworld Grimoire four-dose sources in the order outfit -> regional -> botanist's amulet; Zahur Talk-to + herb cleaning 200 coins; Bob Barter Talk-to + empty-vial setting 41563; Dig Site mixed chemicals 2.5 XP; imp repellent chain (12 flowers, 5 XP); troll potion (31 / 77.5) | Native950HerbloreSkills15Acceptance 119; gate 38/41 (3 KNOWN); JUnit 3,777 / 6; neg. QTheDigSite + Skills11 FAIL, Skills15 does not compile (81 errors) | tag 355 (introduction); module 207 unused |
| Crafting | 1,651 wiki recipe rows joined BY ID to the 726 admitted rows (697 OK); gem cutting plays the sequence holding that gem (22774 sapphire ... 22782 onyx, 24309 hydrix, 35753 moonstone; 8 of 11 were wrong) and the crystal chisel variants 25121-25127 / 72 / 74 / 75 / 35754; faceting, bow grip sockets, pure essence fragments, draconic plate, snelms 1280, limestone 1309 / granite 11146 / sandstone 3102, light orb 25759 got sequences; urn rune-adding and urn teleport per-urn "(full)" sequences; robust glass machine player 8528 / 25120 + LOC_ANIM 8527 / 25041; blurite keystone needs true skill mastery (virtual 120 everywhere); milestone capes 10..90 enforced; Fremennik round shield at the stump 21305 (Woodcutting 54, 34 XP); broodoo shields (35, 100 XP); Darkmeyer Fix x4; Master Crafter 805 sells cape + hood 99,000 (92,000 with charos) and the master cape 120,000 (module 208); Crafting Guild Supplies store 2200 for the Almost Master Crafters 2732/2733; Ithell harmonium harps (75, 80 XP + harmonic dust per note every 5 ticks, success chart, tuning 75 Construction); 41 products with no Make-X list craft directly; chima bowstring at the spinning wheel; recipes 726 -> 735 | Native950CraftingSkills15Acceptance 84 (16 scenarios; neg. all 16 FAIL); JUnit Native950CraftingSkills15Test 6; gate 56/64 (7 KNOWN, 1 KNOWN-DIFF = ShopSafety's latent restock assertion proven on master, 0 NEW-FAIL); JUnit 3,783 / 6 | no tag; module 208 `sys:crafting` |
| Fletching | All 248 table rows re-verified; Black brutal 6.4 XP per 6; 12 Blisterwood rows (stake 100 XP per 10); black stone arrows 47501 (92 / 189 XP) unlocked by the Daemonheim purchase (tag 365); Havensilver bolt / +1 / +2; Fletcher's outfit 6 % and Amulet of Offerings 57527 +3 % on native XP; Amulet of Fletcher's Offerings 57532 (+10 %, sacrifice, Charge with moonstone / dust); Fenshell knife 63901 (7 % save, own sequences); beaver as a knife; cape perk extra headless arrows; transcript lines; 'Flight' / 'Charge' as native Make-X; a log's backpack Craft opens the retail 1179 "Choose a tool" first (Tinderbox card 590, Knife, "Add to bonfire" 24291 next to a fire); Fenmoor Totems (Mossteeth 25641, deposit pile 140887, hotspots 140872-140874, 310 / 430 / 705 XP, bundles, tag 366); sequences: unstrung crossbows 4436 / 4437 / 38016-38027 / 36387 (had none), stringing 18807 / 38028 / 38029 / 38031 / 38032 / 36454, acadia / eternal bows 38050-38052 / 36455, gem bolt tips per gem, pearl 4470, primal arrows 36441, crystal / fenshell knife variants, unstable proteans 35807 / 35806 | Native950FletchingSkills15Acceptance 103, FenmoorAcceptance 17, LogCardsAcceptance 18; gate 39/39 (ThirdPass NOW-PASS); JUnit 3,777 / 6; neg. Skills15 fails check 4, Fenmoor check 2, LogCards check 1 | tags 365, 366; module 209 unused |
| Hunter | Penguin Hunter area gate = one predicate (it was closed for ever behind a non-native quest); net trap sequences 5215 / 5212 and deadfall take 5208 (the old ones were the loc's and the kebbit's); a sprung trap shows its trigger loc for 2 ticks (box 19188 with snap sound 17069, penguin box 43474, net 19655.., magic box 19225, tortle 104014.., rockodile 109409); yellow salamander 26576 (86 / 450, net, released, 11 spawns on Anachronia); plover birds via rockodile 109405 deadfalls (73 / 578.5 XP, item 40302, 16 spawns); 38 penguins at the wiki pins; Jim 8676 (briefing, Kgp agent 14833 = 2 XP); iceberg boats 21176 / 21177; ice floes 43376-43389 (sequence 741); penguin Tracking 45 / 250 (varbits 13760-13798, chart 236/984, loot 74/26); Puro-Puro: crop circle 24991 Enter (Hunter 17, imp-box refusal), portal 25014 Exit / Quick-leave, magical wheat cascade (6 / 8 / 10 ticks, 4 / 2 / 0 Strength XP, three messages, sequence 6594), Elnock Inquisitor transcript, Quick-start kit (tag 370), Exchange interface 540, Elnock's Backup Supply store 2370, 30 maze implings respawning at random, 32 imp defenders 6074 (evasion chart 80/230, repellent 177/252); music "Impetuous" and "Ice Day for Penguins" | Native950HunterSkills15Acceptance 239; JUnit Native950HunterSkills15Test 5; gate hunter2 34 PASS (2 KNOWN, 1 KNOWN-DIFF truncated line, 1 plover flake fixed) and hunter3 7/7; JUnit 3,782 / 6; neg. probe MISSING x5 on master | tag 370; module 210 unused |
| Divination | Chronicle rate 1/25 (was 1/825); memory success curve + the published 2026 rebalance deltas (+5 pale..sparkling ... +0.5 incandescent); transcript lines (capture, escape, the 30-fragment boxes, elder split); uncaught chronicles vanish after 60 s; rift transcript (no memories / no chronicles + pop-ups, per-conversion lines, Empower confirmation with "don't ask again" (tag 375), Check power box, Progress lines, Cache 75/150/225 progress + "suddenly opens"); backpack Offer-1 / Offer-All confirmations; skillchompas 31595-31598 / 40995 (+3..22.5 % crit, +10 % / +5 % XP, sequence 23793 + spring spot 3037); memory-crushing / energy-gathering scrimshaws 38823-38832 (buff 28638); fading memory 31713 -> 31714 (200 charges, +20 % crit, +25 % conversion XP, elder chronicle 13613 at the Elder rift); memory dowser 57521 (harvest from 7 squares, auto-convert within 2 of a rift, +15 s springs); Divination fragments 41711 to the currency pouch (row 2087; 90-110 per 5 min, x2 / x3 / x4); spring time bar (hitbar 49, starts at 50 %); memory shard Open -> Make-X category 12063 (25 cards, 4 ticks); weave ticks per wiki row (boons 10) with sequence 21248 + spot 4249; memory strands varbit 34807 on every save; music "Hall of Memories" 1448, "Invaders Must Die II" 1150, "The Elder Halls" 1216; Willow rolls per 3-tick action | Native950DivinationSkills15Acceptance 68 (12 blocks); JUnit Native950DivinationSkills15Test 9; gate 37/39 (2 KNOWN); JUnit 3,786 / 6; neg. Chronicles + DndPass2 FAIL, Skills15 does not compile | tag 375; module 211 unused |
| Runecrafting | Per-altar crafting sounds (air 45001, mind 45005, water 45003, earth 44992, fire 45000, body 44999, cosmic 44997, chaos 44995, astral 45004, nature 45002, law 44998, death 44993, blood 44994, soul 44996; none doubles a frame sound); exact soul binding line; explorer's ring 2+ (10 % extra at the elemental altars), Morytania legs 2+ (blood), Ardougne cloak 2+ (~15 % at Ourania, no XP), Hero's Welcome +5 % predicate; exalted essence 63938 (65, x4 runes, x3 XP, one per 3 ticks, pouches / body hold it); runic attuner 57519 (varbits 55991-55993, buff 50212, +50 % XP, +50 % runes every 5, all altars every 7, teleport every 10, thread every 25, overload at 50; tag 380); wicked hood: interface 1153 (unlock varbits 15013-15026, mode 15029, charges 1153:125), tokens 34199, altar / guild teleports, Wicked debuff 52318 blocks Savvy (tag 381), transcript feed boxes; teleport tablets 13598-13611 Break; talisman Locate; binding rod XP follows Savvy; Abyss outer ring (multilocs 7142-7153, 12 layout varbits, 30-level obstacles 25 XP, Passage / Blockage, prayer to 0, attuner landing); Wizard Elriss 8032 Runecrafting Guild Rewards interface 779 (enums 379/380/10014/10015, prices 1680, tokens varp 6534) and the omni-talisman 13649 (13,605 XP; tag 382); rune ethereal body essence store 6 / 12 (Fill / Empty / Check, tag 383) | Native950RunecraftingSkills15Acceptance 247 (10 stages; neg. all 10 FAIL); gate 17/17; JUnit 3,777 / 6 | tags 380, 381, 382, 383; module 212 unused |
| Agility | 32 obstacles use their published success charts (Module:Skilling success chart formula; e.g. Barbarian log 180/260 = 0.812 at 35, Wilderness ridge 60/250, signpost -1780/496) and 13 desert-amulet variants; Wilderness gates = the ridge crossing with the pit fall; fall consequences (Wilderness pit, Barbarian spike pit 2549,9951, ledge ground 2534,3548, lap kept); stepping stones fail only on the third stone; 17 transcript lines; exact moves (FORCE_MOVEMENT) with the sequences 751 rope (+ LOC_ANIM 497), 2586 jump, 4853 wall, 16069 monkey bars, 3378 climb, six 741 hops; Werewolf trapdoor needs a worn ring of charos; Grand Tree / Ghosts Ahoy shortcut gates; Barbarian pipe 20210 needs the native Bar Crawl (279); no followers on Ape Atoll; Dojo Mojo rolled per lap with the course's lap time; collector's insignia on every Anachronia section; Burthorpe lap lines; grapple refusal lines; Hefin zip line lands on the tower top 2187,3415,2; Hefin systems (velocity HUD 1550 in 1477:639, window 94052/94053 and roof light creature 20276 shortcuts, light creature 20275 rewards, The Voice of the Elders 32617, course multiplier 32616, teleport refusal); Werewolf Skullball (course 23: NPCs 1659/1660/1662, objects 5146-5151, ten goals in arrow order, 1,200 / 1,000 / 0 XP); 31 new shortcut crossings (Yanille rocks 2298, Edgeville crevice 127852, Yanille dungeon ledge 2303/35969 and monkey bars 2321, Cairn Isle rocks 2231, Death Plateau rocks 35391); toadflax incense cancels a failed roll | Native950AgilitySkills15Acceptance 93, Native950AgilitySkullballAcceptance 62; JUnit Native950AgilitySkills15Test 5; gate 17/17 (Skills11P2 NOW-PASS); JUnit 3,782 / 6; neg. both FAIL at their first check | no new tag named; module 213 unused |
| Thieving | Villager (Wendlewick) own row (1 / 8 XP / 20 coins); Kelyn 19626 as an Ithell worker (85 / 247.3); Rogues' Castle x1 loot only; sealed medium-master clues 42007-42010 in pickpocket loot; Pyramid Plunder (module 214): doors 16543-16546 (varbits 5122-5125), guardian mummy 4476 transcript, eight rooms with per-player urns 95637-95651 (varbits 5096-5110), hidden urns, grand gold chest 95750, sarcophagus 95746, engraved sarcophagus 59795, tomb doors 95659-95662 (one correct per world), spear traps 95671/95672, HUD 713 in 1477:639 (varbits 5126-5128), 500-tick clock, wiki XP / damage tables, black ibis 1/800, sceptre 1/1000, sceptre of the gods 1/480; chest lock progress on the wire (VARBIT_LARGE) with the blue gauge 49; caught pickpocket = stun spot 80 + the target's attack sequence (or punch 422) and line; lock-outs (Rogues' Castle floor 200 ticks, the Arc 3 strikes / 5 min, Prifddinas 3 strikes per clan / 20 min with debuff structs 35818-35828, elf thieving reset token 42616 -> 720 window); Thieves' Guild training floor: trainer 11281 / volunteers 11282-11286 (chart 120/240, wiki XP formula 1.3 at 1 .. 66.0 at 99), hanky points (tag 390, cap 4 x (10 + floor(L/9)), Wednesday 00:00 UTC weeks, wiki XP table, varbit 9047 = currency pouch row 2254), coshing volunteers 11288-11292 / advanced trainer 11296 (Lure / Knock-out / Loot, x2.7 XP), wall safes 52306 (75 XP), practice chests 135674-135679 (60 / 240 XP), cell doors 135667-135672 (210 / 280), Mark 1 / Mark 2 dummies (8 XP); music "Tomb Raider" 402 and "Thieves' Guild I-IV" 749-752; 31 wiki-pinned targets placed (Menaphite Thug 1905 x10, Monkey knife fighter 13212 x12, Goebie scavenger 17501, archaeologists 17490/17491/17496/17497, professor 17505) | Native950ThievingSkills15Acceptance 231 (pp 45, chest 7, stun 8, lockout 38, guild 50, spawns 88); JUnit Native950ThievingSkills15Test 12; gate 15/17 (2 KNOWN); JUnit 3,789 / 6; neg. 91 missing-symbol errors against master | tag 390; module 214 `sys:thieving` |

## 3. Coordinator items

- **Zone-effects route** (master 58a416f, `Native950ZoneEffects` + `Native950PacketDispatcher`): the legacy `World.sendGraphics(null,
  gfx, tile)` / `World.sendObjectAnimation(...)` route was strict-dropped for native players, so every legacy skill effect (mining
  stamina sparkle 7168/7169, depletion 3037, crafting furnace / potter's wheel loc anims) was invisible. Admission = the identity
  table, a loc's own `objectAnimation`, or an evidence row in `resources/native950/zone-effects-950.tsv`; writes go through the
  verified MAP_ANIM / LOC_ANIM writers. `Native950ZoneEffectsRouteAcceptance` 22 checks PASS. Mining appended 6 SPOT rows
  (7164-7169) and woodcutting one (8439) to the tsv.
- **Retail Make-X progress window 1251 + authentic first-product timing** (b/skills 6b9cf41 + 0da5e54, merged 0d50867):
  `Native950ProductionAction` never opened the retail progress window and delivered the first product one tick after Make instead
  of after the recipe's tick count (fletching's finding, affects every production skill). `Native950ProductionProgress` drives
  product varp 1175, total / remaining varcs 2228 / 2229, ticks varc 5831, XP tenths varps 1176 / 1177; Cancel / Done / Close stop
  the run; 52 cache pins; the window opens on the run's first manager-driven tick (hand-driven test runs never leak it) with a
  self-healing shown state; the Herblore cadence check was pinned to the authentic first-batch tick.
  `Native950ProductionProgressAcceptance` 28 checks PASS; the 90-program production batch on b/skills: 87 PASS / 3 KNOWN / 0 new.
- **King Roald III beacon rewards** (6d4fece): firemaking's `Native950FiremakingBeacons.claim()` had no caller (NPC 648 is claimed by
  `Native950QShieldOfArrav`). `Native950FiremakingBeaconsRoald` adds "Ask about the beacons." to his Talk-to chooser with
  Transcript:King Roald "Beacon dialogue" line for line; the adapter is indexed on NPC 648 through `Adapter.npcIds` in
  `Native950QuestHooks.build` (+ `Native950QuestLegacyModules`). APPROX lines (transcript missing): the first-time flame gloves and
  inferno adze presentations, the "hands you" item lines and the no-space refusal. `Native950FiremakingBeaconsRoaldAcceptance`
  145 checks PASS; `Native950QShieldOfArravAcceptance` accepts the extra chooser entry.
- **Agility incense roll** (6d4fece): `Native950AgilitySkills15.incenseSaves` now calls
  `Native950FiremakingIncense.agilityFailureSaved(p)` directly (the reflective lookup the agent used before the merge is gone; the
  `incenseHook` test seam is kept).
- **Native950ProductionThirdPassAcceptance re-pinned** (19a868b) on the merged tree and NOW-PASS: ordinary 432 (= master's 383 + 16
  fletching + 33 cooking), herblore 319 (+9 workbench, +2 custom), crafting 735, smelting 23 (+2 blurite / obsidian), exercised 134
  (incl. the 26 gnome cooking Prepare rows, with the gnome tutorials completed in the fixture). The program was known-failing on
  master with its stale 369 pin.
- Gate label `coord` (5 programs on the integration classes): Agility Skills15 93 / Firemaking Skills15 94 PASS, Shield of Arrav
  + PiP = known ground-item first errors; label `coord2`: ProductionProgress / FletchingSkills15 / Herblore / Production /
  CookingSkills15 all PASS.

## 4. Framework changes (each proven by the named test)

| Skill | File | Change | Proof |
|---|---|---|---|
| fishing | `Native950NpcViewport` | one condition: a `Native950FishingTables.pinnedSpot` id is published like an identity-table id (karambwan 1176-1178, minnow 19298, Prifddinas 21778-21780, ghostly sole 30285 were spawned but never drawn) | Native950FishingSkills15Acceptance ghostly sole stage (karambwan 1176 `canInteract`, fails on master) |
| farming | `Native950SkillProgress.V5.farmingPlots` | flags mask `0x7FFFFF` -> `Native950Farming.FLAG_LIMIT` (bits 0-26): the old mask zeroed every Plant Power plot's tier, lives, stage and protection at save | Native950FarmingSkills15Acceptance "relog codec" (real save codec, master aborts "Invalid or duplicate saved farming patch"); JUnit `versionFiveFlagsKeepPlantPowerAndFrame` |
| thieving | `Native950ThievingChests` (own), `Native950ThievingPyramidPlunder` | chest lock steps and the Pyramid Plunder HUD varbits 5126-5128 written as VARBIT_LARGE frames directly (the legacy `forceSendVar` was a counted drop for unbound varps) + progress gauge 49 | Native950ThievingSkills15Acceptance `chest` 7 (wire varbit, gauge 16 % / 33 %), `pp` 45 |
| smithing | `Native950BlastFurnace` (own) | dispenser varbit 3622 and bar-stock varbits 3629-3632 as native VARBIT_LARGE frames (legacy `VarsManager.setVarBit` was id-map dependent, not on the native wire); world-shared stove loc 9085/9086/9087 spawned over the map object (LOC_ADD_CHANGE to every scene) | Native950SmithingSkills15BfAcceptance 27 (decoded VARBIT frames, `objectAdd` frames) |
| woodcutting | `Native950ElderTrees.publish` (own) | shared elders route through the fort's package-private `Native950ConstructionFort.varbit` because varp 10897 is outside the legacy binding table (`VarsManager.sendVarBit` printed "Dropped sendConfig(10897, ...)") | Native950WoodcuttingSkills15Acceptance stage 11 (VARP_SMALL frames carry forms 4 and 3) |
| cooking | `Native950Interactions` (1 marked line) + `Native950CookingFood.eatStackable` | stackable food can be eaten (Native950Food admitted only un-stackable rows held one per slot) | Native950CookingSkills15Acceptance eating (8 checks; master refuses the stack) |
| fletching | `Native950ProductionMenu` (8 additive insertions) | public `Card` type, `openChoices(title,list,extra)` overload, chooser-first (1179) when cards are present, `chooseTool` runs a card, `toolIcons()`; no behaviour change without cards | Native950FletchingLogCardsAcceptance 18 (neg. fails at check 1) |
| crafting | `Native950Production.Recipe.withAnimation(int)` | a recipe copy with another player sequence keeping every extra field (hand-item sequence remaps) | Native950CraftingSkills15Acceptance gem / urn / machine scenarios |
| mining | `Native950Hits`, `Native950BossHitDisplay` | hit kinds MINING_CRITICAL / MINING_ROCKERTUNITY -> hitmark types 243 / 239 per viewer | Native950MiningSkills15Acceptance "critical swing hitmark 243" |
| divination | `Native950Hitbars` | an NPC-only SpringBar (pinned hitbar 49) on a spring | Native950DivinationSkills15Acceptance block 2 (bar at 50 % on the wire) |
| runecrafting | `Native950BuffBar.DRIVEN` | rows 50212 (Runic attuner - Attunement, stacks = varbit 55992) and 52318 (Wicked, timed debuff) | Native950RunecraftingSkills15Acceptance `attuner`, `hood` |
| hunter | `Native950World.drainSpawnRegions` | `populate("hunterSkills15", ...)` -> `Native950HunterSkills15.populateRegion` (penguins, Jim, maze implings, imp defenders, salamanders) | Native950HunterSkills15Acceptance `penguins`, `puro`, `yellow` |
| agility | `Native950AgilityCourses.CourseAction` (own) | native exact moves (FORCE_MOVEMENT mask) with the obstacle sequence; rope LOC_ANIM 497 | Native950AgilitySkills15Acceptance presentation |
| coordinator | `Native950PacketDispatcher` + `Native950ZoneEffects`; `Native950ProductionAction` + `Native950ProductionProgress` | section 3 | Native950ZoneEffectsRouteAcceptance 22; Native950ProductionProgressAcceptance 28 |

## 5. Shared-file insertions (every line marked `// SKILLS15 <skill>:`; counts are the markers on the integration tree)

| Shared file | Who inserted what |
|---|---|
| `Native950Interactions` | cooking 3 (item-on-station `useOnStation`, item-on-item pair, stackable Eat before the generic Eat); crafting 2 (direct craft for products with no Make-X list, inventory + item-on-item); divination 7 (scrimshaw tick, inventory + worn options, rift Empower, backpack Offer, memory shard Open, `npcRoute` dowser reach); farming 1 (seedling Water / Salvage seed); firemaking 9 (fire Use chooser, 1179 dialogue / interface / cancel hooks, bow-on-log, beacon admission + dispatch + multiloc match, fallback label; its report lists 8); fletching 12 (Offerings count, Fenmoor tick / object / Mossteeth, beaver, Charge, bundle Open, Fenmoor multiloc, the log Craft cards branch); herblore 4 markers (count dialogue, the 9-line grimy-herb-on-Zahur walk block, `completeItemOnNpc` Zahur, item pair); runecrafting 4 (Buy X count, backpack items, worn items, Abyss multiloc forms); coordinator 1 |
| `Native950BossModuleTable` (rows 200-214, appended in merge order) | 200 mining `sys:mining`; 202 fishing `sys:deep-sea-fishing`; 205 woodcutting `sys:woodcutting`; 203 cooking `sys:cooking`; 208 crafting `sys:crafting`; 214 thieving `sys:thieving` (all budget 0); 201 / 204 / 206 / 207 / 209-213 unused |
| `Native950RegionMusicCatalog.lookup` | mining (LFM / Zolarea / Tarddiad / Highweald / Croesus Front); fishing (hub regions 8302 / 8303 / 8558 / 8559 -> "Deep Sea Fishing"); smithing (square 7757 -> "Have a Blast"); hunter ("Impetuous", "Ice Day for Penguins" 10814); divination ("Hall of Memories" 8846, "Invaders Must Die II" 23130, "The Elder Halls" 16994); thieving ("Tomb Raider" 7749 / 7750, "Thieves' Guild I-IV" 18524 / 19036 / 18522 / 19034) |
| `Native950FeatureState.decode` | herblore tag 355 validation; smithing tag 325 validation (cooking 335-337, fishing 330/331, firemaking 181 v2 / 340, woodcutting 345-347, farming 350, fletching 365/366, hunter 370, divination 375, runecrafting 380-383, thieving 390 use the existing APIs or decode their own corrupt state) |
| `Native950CurrencyPouch` | thieving `PUBLISHED_ELSEWHERE` += 2254 (hanky points, varbit 9047 published by the guild) |
| `Native950PrayerForms.freeDrain` | smithing: Superheat Form drains nothing with the Orthen furnace core worn |
| `Native950InventionSkillDevices` | smithing: Breakdown -> `Native950SmithingSkills15Core.breakdown` (Furnace Core buff) |
| `Native950AchievementSources` | smithing: sync also runs `Native950SmithingSkills15.achievements` (Work on Your Artisan I / II) |
| `Native950BuffBar.DRIVEN` | runecrafting rows 50212, 52318 |
| `Native950Hitbars` | divination SpringBar admission |
| `Native950InventionScreens` | runecrafting 6 (hood 1153 + rewards 779 close / handle / tick) |
| `Native950Runespan` | runecrafting attuner tick (buff entry + varbits follow the worn off-hand) |
| `Native950World.drainSpawnRegions` | hunter `populate("hunterSkills15", ...)` |
| `Native950SkillingPets` | agility `agilityLap(Player,int)` (Dojo Mojo per lap) |
| `Native950MagicTeleports` | agility: Hefin course teleport refusal |
| `Skills.java`, `Prayer.java`, `Poison.java`, `Native950PotionEffects` | firemaking incense: Torstol XP factor, Ranarr prayer bonus, Marrentill / Irit poison factor, Lantadyme duration (1 + 1 + 1 + 2 lines) |
| `Native950Production` | crafting `Recipe.withAnimation`; fletching 3 (Fletching XP through `Native950FletchingSkills15.completed`, 'flight' / charge options) |
| `Native950ProductionMenu` | fletching 8 additive insertions (13 marker lines) |
| `Native950ProductionAction` | fletching line 60 (animation through `Native950FletchingSkills15.animation`, crystal / fenshell knife variants); coordinator (1251 progress window, first-product timing) - union, both kept |
| `Native950Urns` | crafting per-urn "(full)" teleport sequence |
| `Native950Prifddinas` | crafting: harp objects delegate to `Native950CraftingHarp.use` |
| `Native950Hits`, `Native950BossHitDisplay`, `Native950DevelopmentCommands` | mining hitsplat kinds; `;;nxt mining <site>` |
| `Native950NpcViewport`, `Native950SkillProgress` | fishing / farming FRAMEWORK (section 4) |
| `content/.../InterfaceManager` | farming `getNative950SkillGuide()` getter |
| `Native950WitchsPotion` | cooking: the deliberate-burn line = the wiki's |
| `Native950ConstructionFortAmenities`, `Native950ConstructionFortBenefits` | herblore: amenity row 127675; NPC rows 26136 / 26137, `visible()` per tier |
| `Native950QTheDigSite`, `Native950Shops` | herblore: mixed chemicals XP; Granny Rowan's Trade waits for her introduction |
| `Native950DndGuthixianCache` | divination: transcript progress / opening lines, Progress -> `Native950DivinationSkills15.progress` |
| `Native950DgRewardsShop` | fletching: Black stone arrows reward = the recipe unlock |
| `Native950CrystalTrees`, `Native950WoodcuttingMasterwork` | woodcutting: one string each |
| `Native950ArcAcceptanceStages` | hunter: tortle-loop guard (the trap shows its trigger loc for 2 ticks) |
| `Native950QuestHooks`, `Native950QuestLegacyModules` | coordinator: King Roald adapter on NPC 648 |
| `data/items/shops.json` | herblore store 3550 Granny Rowan's Supplies (12 rows); crafting store 2200 Crafting Guild Supplies (Rommik's 11 rows; 2732 / 2733 removed from 2134); hunter store 2370 Elnock's Backup Supply (1 row) - appended in that order |
| `resources/native950/shops-950.json` | herblore route 26136 / 26137 -> 3550; crafting route 2732 / 2733 -> 2200 |
| `shopsfix-950.properties`, `shops3-950.properties`, `shop-weekly-restock-950.properties` | herblore +2 NPC pins, +12 restock rows; hunter pin 19.43.252; crafting pins 18.21.44 / 18.21.45 |
| `data/npcs/spawns.json` (JSON, no marker possible; rows verified present) | fletching Mossteeth 25641 at 3921,1432,0; agility +9 (Skullball Boss 1660 at 3549,9867, Trainers 1662 x6, light creatures 20275 at 2176,3399,1 and 20277 at 2180,3399,1) |
| `resources/native950/zone-effects-950.tsv` | mining SPOT 7164-7169 (6 rows); woodcutting SPOT 8439 |
| `resources/native950/production-ui-catalog-950.properties` | herblore `categories` += 5526, 5527 (+ enum pins); divination += 12063 (category + enum pin) |
| `resources/native950/ui-bindings-950.json` | farming 4 vars (`farming_patch_141112`, `farming_state_12780`, `farming_patch_141143`, `farming_state_13712`) |
| `resources/native950/invention-tools-950.properties` | woodcutting pins item.63871 / item.63873 / sequence.38233 (Invention's augmented-hatchet contract) |
| `crafting-wikipass-950.tsv`, `crafting-fourthpass-950.tsv` | crafting wiki tools (ring mould on ring of slaying; chisel / needle on 13 rows) |
| Test count constants | `Native950ProductionThirdPassAcceptance` ordinary 432 / herblore 319 / crafting 735 / smelting 23 / exercised 134 (coordinator re-derive); `Native950SkillNpcPopulationTest` +13 fishing +2 hunter +1 thieving; `Native950ShopBatch2DataTest` stores 200 (197 + 3550 + 2200 + 2370), rows +12 herblore +11 crafting +1 hunter, merchants 262, pins +2 herblore +2 crafting +1 hunter; `Native950EconomyDataTest` rows +12 +11; `Native950ShopSafetyAcceptance` bought == 240+2+3 (herblore + crafting deltas; the branches re-derived 242 and 243 alone - the final gate confirms the sum); `Native950MiningDataTest` 47 -> 52; `Native950FarmingStateTest` 100 -> 102; `Native950FletchingTest` 264 rows; `Native950HerbloreSkills11P2Test` 599 / 332; `Native950CraftingSummoningAcceptance` via `EXPECTED_RECIPES` 735; `Native950ConstructionSkills11P2Acceptance` placed NPCs 3 -> 5 (herblore) + kitchen tier 2 (cooking) |

## 6. Existing tests changed because their pinned expectation was inauthentic

| Skill | Test | Why |
|---|---|---|
| mining | Native950MiningFourthPassAcceptance, Native950MiningSandstoneAcceptance | asserted the pre-2019 Prospect lock; the wiki says Prospect is instant |
| mining | Native950MiningDataTest | row count 47 -> 52 (new rocks) |
| smithing | Native950SmithingAcceptance, ...ArmourAcceptance, ...Skills11Acceptance, ...Skills11P2Acceptance, Native950SmeltingAcceptance | roster / smelting counters (+43 rows, +2 bars); Skills11P2 tag-147 validation bit moved to 19 (bits 7-18 are reward unlocks) |
| smithing | Native950SmithingSkills11Acceptance | pinned an instant HOT dispenser; the cache form 9094 pours first (wiki "The molten metal pours into the bar dispenser"); the fixture now ticks the WorldTasksManager |
| fishing | Native950FishingCookingAcceptance, Native950FishingTablesTest | "trawler-only fish" now allows the two DSF magical-spot creatures (sea turtle, manta ray) |
| cooking | Native950ConstructionSkills11P2Acceptance | kitchen tier 2 = chart low/high x103/100, not a flat x0.97 |
| cooking | Native950AchievementSmallCookingAcceptance | spider carcass on skewer stick skewers directly (no production record / Make-X category for 6293; wiki "use the stick with the spider carcass") |
| cooking | Native950CookingFourthPassAcceptance | churn count 6 -> 10 |
| woodcutting | Native950WoodcuttingTablesTest, Native950WoodcuttingAcceptance, ...BoxTooltipAcceptance, ...TimedAcceptance, ...LevelXpAcceptance | blessed hatchet power 100; 11 elders incl. the Grove row; family / hatchet counts 30 / 25; non-box produce skipped; the new SKILLS15 RNG pinned |
| farming | Native950FarmingFourthPassAcceptance, Native950FarmingConstructionAcceptance | grapevines are planted on a built vine frame; nightshade is harvested with gloves |
| farming | Native950FarmingCompostingAcceptance | a full backpack no longer prevents clearing (the weed falls to the floor), so the paid ultracompost is spent |
| farming | Native950FarmingStateTest | crop count 100 -> 102 |
| herblore | Native950ProductionThirdPassAcceptance (herblore 308 -> 319), Native950ConstructionSkills11P2Acceptance (placed NPCs 3 -> 5), Native950QTheDigSiteAcceptance (mixing XP 2.5), Native950ShopSafetyAcceptance (Granny Rowan's merchants set up), Native950ShopBatch2DataTest, Native950EconomyDataTest | new content / counts |
| crafting | Native950PrifddinasAcceptance | pinned an instant, ungated harp tune; wiki: 75 Construction, 5 ticks, 50 XP per 10 % |
| crafting | Native950CraftingNecklaceAcceptance | pinned the chat "How many batches?" substitute; no cache Make-X list names the necklace, so it crafts directly |
| crafting | Native950CraftingSummoningAcceptance; ShopBatch2DataTest / EconomyDataTest / ShopSafetyAcceptance censuses | skips SKILLS15 rows; store 2200 + two merchants |
| fletching | Native950FletchingTest (264 rows), Native950FletchingFourthPassAcceptance (277 rows) | animations 22778 / 4436 / 18807 / 36442 instead of 886 / -1; gate 62/202 enforced; black stone granted |
| fletching | Native950FletchingNativeSelectionAcceptance, ...WoodShavingsAcceptance, Native950MasterworkBowChainAcceptance, Native950ProductionAcceptance | a log's Craft opens the 1179 "Choose a tool" on the click itself (wiki Fire#Lighting, Bonfire#Adding logs); each adds a `knife(f)` step |
| fletching | Native950ProductionThirdPassAcceptance | stale pins 369 / 725 / 107 re-derived to 399 / 726 / 108 on the branch, then by the coordinator to 432 / 735 / 134 on the merged tree |
| hunter | Native950HunterPenguinsAcceptance | the quest gate it pinned closed the area behind a non-native quest; now the one-predicate rule |
| hunter | Native950HunterTrapsAcceptance, Native950ArcAcceptanceStages, Native950HunterTablesTest | census 6 DEADFALL / 7 NET; the world tick shows the trigger loc first ("must go through the animation of entering the trap first"); released rows need no reward; anchored 11 |
| divination | Native950DndPass2Acceptance | Progress / rift-opening lines from Transcript:Energy rift |
| divination | Native950DivinationChroniclesAcceptance (87), ...OverflowAcceptance (17) | Empower asks "Empower the crater with chronicles?" first |
| divination | Native950DivinationChronicleOfferingAcceptance (54) | Offer-1 confirmation box then menu |
| divination | Native950DivinationFourthPassAcceptance, Native950RunecraftingDivinationAcceptance, Native950DivinationHeadwearAcceptance (51); Native950RunecraftingDivinationTest | a boon takes the wiki recipe's 10 ticks; FourthPass's probe player gets a dialogue sink; memory chance includes the 2026 deltas |
| runecrafting | Native950RunecraftingDivinationAcceptance.checkAbyssMage; Native950RunecraftingDivinationTest | the mage lands in the outer ring (the inner-ring landing was the approximation); pouch ESSENCE pin + exalted essence 63938 |
| agility | Native950AgilitySkills11Acceptance | equips the ring of charos 4202 before the Werewolf trapdoor ("has to wear a ring of charos") |
| agility | Native950AgilitySkills11P2Acceptance | Troll Stronghold rows refused before / crossed after the native quest 113 (now passing: it was on the known list) |
| agility | Native950AgilityAcceptance, Native950AgilityFourthPassAcceptance | complete Bar Crawl 279 before the entrance pipe |
| agility | Native950SkillcapePerksAcceptance, Native950SupportGlovesAcceptance | a failed Wilderness ropeswing lands in the pit; the insignia applies to every Anachronia segment bonus |
| agility | Native950AgilityCoursesTest | reads the skills15 shortcut TSV too |
| thieving | Native950SkillNpcPopulationTest | +1 (Kelyn 19626) |
| coordinator | Native950QShieldOfArravAcceptance; Native950HerbloreAcceptance (cadence pinned to the authentic first-batch tick); Native950ProductionThirdPassAcceptance | section 3 |

## 7. Not authentic yet (APPROX = wiki silent, LIMIT = engine/client cannot show it, MISSING = recorded as not done)

- **Mining.** APPROX: rockertunity area radius 16; solid crystal extra fragments uniform 1..(1+pieces); moulding guard enrich 1/10 /
  deplete 1/20 / depleted 50 ticks; copper/tin deathspore quantity 1; LFM channel geometry; LFM flow-change / gauge / boiler texts;
  boiler break rate 1 per 4,200 ticks; nymph spawn tile; crust XP = infobox 0.78 x flow scale. LIMIT: prospect tooltip surface (no
  cache interface carries it - one chat line); empty-stamina swing effect (7170-7172 unproven); possessed pickaxe + dwarven
  ancestor spirit (npc 842 / 14492 have no authored combat row); TzHaar hero buff (wiki: no effect); lava geyser / imcando
  fragments (Birthright of the Dwarves); nymph hum / chatheads; strange / golden rocks (Shattered Heart absent); Tai Bwo Wannai
  gem rock (not placed); essence veins 140915 / 140923 / 140931 (not placed); salty / Alaea crablets; scrimshaws, pontifex rings,
  totems, Starfury outfit (not native); Varrock armour task doubling; army axe lapis lazuli (no rate). INFERRED spots 7164-7169
  need a live look.
- **Smithing.** APPROX: the Blast Furnace gauge / cooling / pedal cycle / coke burn (1 per 5 ticks) / pouring 3 ticks / break
  chances / run-energy drain / unpublished chat lines; Artisans' Workshop pipe burst, mend, order chance, pattern shapes and
  cooldowns, sword XP formula, hit chance, Lige wait, Egil's missing lines; Orthen core worn-while-active rule; Dragonkin tool
  tick counts 2 / 6. LIMIT: gauge needle (interface 30 model 4 has no driver); "Metalwork" music (the catalogue is per 64x64
  square: Falador east); Necturion / Invictum / Aetherium display (wardrobe override not native); respect enhancer (no Motherlode
  Maw store); ceremonial sword tutorial (instanced); augmented tool inputs. MISSING: forge phoenix 27297; Masterwork Spear of
  Annihilation; Orthen furnace core recipe; pickaxe of life and death; Tagga's corehammer; Havensilver line; meteorite
  cannonball; dragonfire style switching; masterwork custom-fit / spiked / repair not re-verified.
- **Fishing.** APPROX: catch-line article rule; refusal lines; multiplier order; swift / calm x1.05; DSF extra catch no XP; spot
  timers and tiles; swarm weights; frenzy success 128..256/256; shared loot rates 1/1000 and 1/10000; fishing notes curve; event
  goals; Goomah / rowboat arrival tiles. LIMIT: message in a bottle UI (720 used); gutting / frenzy sequences (none bound; Fling =
  rod 622 INFERRED); fishing notes sound; event skybox / D&D icon / rotten-fish crates / whirlpool titles / treasure turtle
  table; DSF achievements; uncharted island maps; minor hub NPCs; Havenhythe / Croesus / Wendlewick / Tarddiad fish; Menaphos
  tier 8 boost; karambwan theft / Agility double catch (no rate). MISSING: Fish Flingers (evidence gathered: island region
  10295, interfaces 923 / 919 / 922 / 924), Fishing Trawler, Prifddinas Waterfall extras.
- **Cooking.** APPROX: the generic attempt / success / burn lines; Cook-o-Matic 25 stop levels (published minus 3); Fort kitchen
  x0.97 for chartless foods; pekin never stops burning; gnome tutorial gate opens when training begins; gnome / brewing /
  restaurant refusal and info lines; The Stuff boundaries uniform; brewing epoch-aligned; barrel fill 3 ticks; Mead / Wendlewick
  varbit pattern; apple mush 0 XP; biscuit dough pot; drink lines; Wizard's mind bomb (m) 370; Gnome Restaurant weights, tips,
  sous chef 1/8; spit-roast form 2 ticks / sequence 897; stackable eat lines + 1,800 ms delay. LIMIT: cooking sound (897 / 896 /
  883 carry no frame sounds; no evidenced id); no shaker / apple sequences (barrel fill 2285 INFERRED); Wendlewick brewery and
  Havenhythe foods (not in the map); Livid Farm wish; quest-only cooking (Kelda stout, RFD chain, rock cake, ...); Bake Pie
  (Magic); fire Use choice (Firemaking, done); open gates (Chef's Assistant, Aquarium, Big Chompy, RFD, Bringing Home the Bacon).
- **Firemaking.** APPROX: override prompt / reminder / refusal wording; Prifddinas save 10 %; "Add to bonfire" order; bow-fire and
  beacon refusal wording; earlier APPROX kept (bonfire XP interpolation, fire-spirit weights, protean bands, brawling charges).
  LIMIT: no sequence holds the burner or a stick (no incense animation / sound); cremation (item 48424 has no native source);
  beacon keepers, keeper chart, log chests, "no bonus while lit" refinement, lit beacons go out at logout; River Salve beacon
  38448 has no reachable tile; per-bow recoloured models (6713 for every bow); pyre ships, Dungeoneering bonfires, Book of Char,
  light orbs, Haunted Woods torches, dark-area effects; All Fired Up and Barbarian Training gates open. MISSING: incense consumers
  in other skills are API-only (guam, bloodweed, cadantine, toadflax (done by agility), wergali, avantoe, dwarf weed,
  harralander, snapdragon, spirit weed, kwuarm, fellstalk).
- **Woodcutting.** APPROX: creeping / Fenn ivy / chima moss / chimera chances and fell 32/256; achey respawn, hollow bark, nest
  1/256 (pre-existing); chimera log uniform; jungle respawn; clue / tip quantities; tier 3 nest reroll; Perfect Cut 5 %, leaves
  1/50 for 15 ticks; enchanted nest noted; bloodwood crumble 10 tiles, wall-clock regrowth; idol reset / buff timer; branching
  crystal fell / respawn. LIMIT: petrified root / bark / wood 140837-140865 (not placed); cape and rabbit foot nest bonus (unknown
  amount); oaken key / painting pieces (no rates); eternal regeneration bar; skillchompas (Hunter charge system); acadia / Manor
  Farm reputation; attuned nests, bird whistle, imbued feed, Lumberjack's courage; Heedi's Havenhythe eternal trees; jade roots,
  cursed magic tree, golden bamboo; log / nest / Intuition sounds UNBOUND; buff countdown cases unverified; sentinel helm chat
  menu. INFERRED spot 8439 needs a live look.
- **Farming.** APPROX: bogwart 136.5 / 72.9 XP and mourning lily 138.7 / 502.9 XP (interpolated), mourning lily 120/180 pair,
  bogwart 5 picks, zygomite 1/50; gardener price wording; nightshade / frame / salvage / sowing lines; reward items stand in for
  achievement sets; Bogolin Dichromacy open; disease 1/8..1/81 and watering (pre-existing); Inspect texts. LIMIT: no farming frame
  sounds / spot or loc effects evidenced; jade vine, vile blooms, harmony pillars, Kelda hops, blindweed, Garden of
  Tranquillity, Unferth's patch, Miscellania, brassica primer / Farming requests, scroll of life, sprinkler MK1, catalyst
  fragment; per-player growth offset; exact gardener compost / Inspect texts; patch-based sowing kept as an extra path.
- **Herblore.** APPROX: Morytania / desert areas = the achievement areas; grimoire 4 = owned; the regional four-dose message; refusal
  lines; Zahur unnoted only; Supplies daily addition = cap / 7; jellyfish thirds; GE tutorial counted done. LIMIT: Guard captain
  Sofia and Leaf not placed (introduction folded); Voice of Seren; clan representative decanting; neem oil (Polypore); "Help me
  out with the prices" interface; mixing 363 has no frame sounds (grinding 364 does); master cape perk only when worn.
- **Crafting.** APPROX: Crafting Guild Supplies has its own shelf (wiki: one pool with Rommik's - needs a shop-framework alias);
  spinning / potter's wheel 896, loom 883, oven / furnace 32626 (no hand-item sequences). LIMIT: 0-tick actions run at 1 tick;
  moonstone jewellery / Book of Death gates (systems not native); station loc animations (none in the cache); Lunar armour /
  Suqah leather; explicit Crafting SFX (none evidenced); Voice of Seren. INFERRED: lapis 22783, sandstone 3102, granite 2 kg,
  non-myre snelms, exquisite RC urn 36827, machine loc anims 8527 / 25041, harp 25021-25034. MISSING: POH heraldry rows,
  masterwork custom-fit, exalted essence processing, Stealing Creation clay, quest-instance items, Crafting contracts; 33 quest
  gates open.
- **Fletching.** APPROX: off-hand sickle 3 ticks; Havensilver ticks / +1 +2 values from the cache; Fenmoor progress model
  (1,000 points), 4-tick carve, bundle weights, Mossteeth's tile, wording; "Add to bonfire" fire search 5x5. LIMIT: the chooser
  also lists the log's pre-existing incense / wand pages (routing question); petrified wood (trees not placed); Fenmoor cutscene
  and achievements; Havensilver schematic (Liat) so 62/327 open; Stealing Creation. INFERRED: kebbit bolts 24944, wolf bone
  3102, Blisterwood 24942, Fenmoor 38120 / 38122 / 38124, eternal projects 36442. MISSING: amulet of the expert hook (post-merge
  one line in `Native950MasterworkBowProjects`); wergali auto-finish hook (one line in `Native950FletchingSkills15.completed`).
- **Hunter.** APPROX: trigger loc 2 ticks; salamander hides 1/10 and release line; salamander / plover / penguin tiles and wander
  3; boat landing tiles; maze 30 implings, weights, respawn 100 ticks; tracking look / lines / second Inspect; refusal lines;
  exchange geometry. LIMIT: Havenhythe content (birdhouses, jackalopes, volatile chinchompas, moths; plot 136849 placed nowhere);
  scarab catching (no Het's Oasis scene); farmer's affinity / wandering impling gates (crop circles not placed); shifting wheat
  sections; hidden minimap (packet no-op); Impetuous Impulses overlay (UNBOUND); defenders locking on; Elnock's Equipment Store
  592; Tuxedo-time; per-creature box triggers; Menaphos reputation / Insects of the Desert; polar kebbit. MISSING: trap smoking,
  Daffyd's enhancement, ruined boat free stock. INFERRED: 5215 / 5212 / 5208, 6601 + spot 1118, 6594, 741, the trigger locs.
- **Divination.** APPROX: success / crit base curves (only the 2026 deltas are published); chronicle lifetime 60 s; fading memory
  chronicle 1/100 and its lines; basic-set split line; 5 weave rows without Bucket ticks; dowser Chebyshev reach; spring bar
  scale. LIMIT: golden rocks (Statue of Rhiannon); Divination clue rate; chronicle offer lore order; Cache convert-all
  animation; Colossi Divination (Havenhythe); Daemonheim / Arc springs; familiars, Prism of Dowsing, Divine-o-matic (hooks
  provided, owners elsewhere). INFERRED: 23793 + 3037, hitbar 49 as a spring bar, 21248 + 4249.
- **Runecrafting.** APPROX: extra-rune curve "about 60 %" and cape anima-stone 10 % (pre-existing); Ardougne cloak 15 % per
  essence; attuner reroll weights and one energy per click; no "Consume X"; guild teleport roof tile; master robes stock; 13,605
  XP split; Locate text (910); teleport rise / land pair; Abyss landing rule, 2-tick crossing, obstacle animations; exalted
  refusal; Armadyl runes use the air sound; ethereal Fill warnings. LIMIT: modern per-altar crafting animation / overhead spot
  (UNBOUND, 791 / 186 kept); Time altar sound; Great Orb Project (needs 4+ players; shop + omni-talisman built); Ourania robe
  700-XP cap; abyssal monsters in the outer ring (2263-2265 no combat rows); Wilderness sword / Nexus relic arrivals; rune
  ethereal fragments and manufacture; Runespan HUD / yellow wizard / runesphere (old approximations); wicked hood dailies
  (removed content, deliberately absent). MISSING: amulet of the expert hook (`Native950RunecraftingEternal`).
- **Agility.** APPROX: non-charted courses keep the linear ramp; two LAND tiles; ridge damage; Dojo Mojo T; Hefin velocity +9,
  shortcut 1/8, reward 1/4, rarity weights, roof tile; Skullball roll-out and speed, local lines; Bar Crawl / Grand Tree / Ghosts
  Ahoy / follower / trapdoor refusal texts. LIMIT: Skullball kick sequence; Voice of Seren / Hefin emotes / title; Surefooted
  aura; Menaphos reputation / elite top; Bandos's Throne Room; silverhawk ultimate drain; shortcut "small damage" failures (no
  rates). MISSING: grapple hidey-holes; silverhawk skilling drain; Penguin course (id 22 reserved); Het's Oasis crocodiles;
  Anachronia per-obstacle drops; Wilderness lap loot; Dorgesh-Kaan insects; Gnome Ball (interface 139); 4 unplaced shortcut
  rows (Stile, GE tunnel, Goblin Mine hole, Prifddinas cliff). Ape Atoll no-fail 70 (course page) vs 75 (Agility page) - 70 kept.
- **Thieving.** APPROX: multiple-loot trigger 98/1000; Pyramid Plunder chances, tiles and wording; lock-out alert / strike decay /
  Arc real time; guild stun lengths, lure / unconscious windows, safe cadence, chest curves, failed pick XP, level 1-8 turn-in,
  wording, trainer tile; which archaeologist appearance stands where. LIMIT: the "sound hint" below 100 % (no id); lock-out
  presentation (retail removes Pickpocket via per-player NPC multilocs - the engine refuses variable-form NPC spawns, so the click
  is refused instead); coshing fall animation; Crystal Mask / Light Form (Magic); stall failures / guard aggression (nothing
  published); Heists (Vault of Hereditas, Asuran Arsenal: no line-of-sight guard AI); 12 target kinds without a usable pin
  (Cyclosis, cave goblins, rangers, Wizards' Tower mages, Rogue Enforcer / Captain, Menaphos guards, TzHaar-Hur, Vyres,
  Wendlewick villagers, H.A.M. guards); Desert Phoenix (no option); practice chest / door "untouched = form 1" (verify live; the
  same reading says `Native950ThievingChests.AVAILABLE_STEP` may need to be 1). MISSING: capers (miniquests, not native - guild
  ungated), Darren's dummy lesson, Voice of Seren +20 %, Ardougne +10 %, Locks and traps trainer 11294. Hanky messages are chat
  lines where the wiki shows text boxes. Wiki-internal contradiction: the Practice chest body text (26 / 160 / 215) vs its infobox
  and the Door page (15 / 35, 60 / 240, 210 / 280) - the infobox and charts were implemented.
- **Coordinator.** King Roald: the first-time flame gloves / inferno adze lines, the "hands you" lines and the no-space refusal are
  APPROX (transcript missing).

## 8. Open cross-skill / cross-system requests (consolidated; done items removed)

| Owner | Item (requester) |
|---|---|
| Magic (no owner this pass; the COMBAT9 pass is cancelled) | Bake Pie (Lunar) (cooking); Crystal Mask / Light Form (+15 % / +30 % pickpocket, resets the target counter) (thieving); Prism of Dowsing (+10 % crit within 4 tiles) - hook `Native950DivinationSkills15.prismCrit` provided (divination) |
| Summoning | Nightmare muspah (3 % crit, 5 % 4x energy, 32 memory storage), Light creature (10 % / 50 % instant convert), Waterfiend (5 % duplicate) - hooks `familiarCrit / familiarEnergyMultiplier / familiarConverts / familiarDuplicates` provided (divination); beaver as a knife is done (fletching) |
| Invention | Divine-o-matic vacuum 41083 harvesting / charges - hook `vacuumTakesEnergy` provided (divination). The Savvy binding-rod item XP was resolved in-file by runecrafting (`Native950Runecrafting.rodXp`) |
| Achievements owner | Ardougne task-set completion predicate (+10 % pickpocket) and "Count All Light Fingers" (thieving); DSF achievements Frenzied / My Precious! / Boosted Animal / Fancy Turtle-Back / Make A Wish / Ruler of the Sea (fishing); Fenmoor Mama-Rummer-Totummer / Hot Knot (fletching); Bogolin Dichromacy (farming); Mystical Moonstone (crafting); farming achievement sets stand in by reward item |
| Combat (COMBAT9 cancelled - stays open) | authored combat row for Possessed pickaxe 842 (and dwarven ancestor spirit 14492: level 56, 400 LP, max hits 0, attack / defence 40, speed 4, aggressive, Phantoms / Undead) for the LFM distraction (mining); abyssal leech / walker / guardian 2263-2265 rows for the outer ring (runecrafting); silverhawk ultimate-ability drain (agility) |
| Firemaking | Furnace Core buff on Pyromaniac (`Native950SmithingSkills15Core.grant`) + 5 % Firemaking XP while `active` (smithing; not done by firemaking); forge phoenix 27297 spawns with the fire-spirit family (smithing); incense consumers to be wired by their owners: guam / bloodweed / cadantine (woodcutting), wergali (fletching), avantoe (hunter), dwarf weed (every gathering skill + drops), cadantine (archaeology), harralander / snapdragon / spirit weed / kwuarm / fellstalk (support / combat) |
| Fletching / runecrafting / crafting | amulet of the expert 59233 / 59235 via `Native950SmithingSkills15Core.amulet / charges` (+20 % progress, one charge per action) for martial (`Native950MasterworkBowProjects`), ascended (`Native950RunecraftingEternal`) and adorned progress (smithing; all three recorded as not done because the class was on b/smithing only - now merged, each is a one-line hook) |
| Fletching | wergali incense auto-string / add feathers via `Native950FiremakingIncense.wergaliAutoFinish` in `Native950FletchingSkills15.completed` (post-merge one line) |
| Hunter | skillchompa consumable charge rules for Woodcutting (cobalt 1.01 .. crystal 1.05) (woodcutting); fishing and divination built their own skillchompa consumption |
| Drops owner | a native source for the Cremation ability item 48424 (ghost drops) (firemaking) |
| POH / Construction owner | heraldry Crafting rows: helmet pluming stand / shield easel / banner stand (crafting) |
| Shop framework | a shelf alias so Crafting Guild Supplies 2200 shares one stock pool with Rommik's 2134 (crafting) |
| Dungeoneering / the Arc | Daemonheim divination, Arc springs (divination); Dungeoneering bonfires (firemaking) |
| Quest owners | gates coded as one open predicate until native: Hearts of Sanguine, Stellar Born, The Light Within, King of the Dwarves (mining); While Guthix Sleeps, Tai Bwo Wannai Trio + Barbarian Smithing, The Tourist Trap (smithing); The Branches of Darkmeyer, The Lord of Vampyrium, River of Blood (fletching / woodcutting); Hunt for Red Raktuber, Cold War (hunter); A Fairy Tale III (farming); Eadgar's Ruse (herblore); Chef's Assistant, Big Chompy Bird Hunting, RFD (cooking); All Fired Up, Barbarian Training (firemaking); Heralds of Crimson (woodcutting); Creature of Fenkenstrain, Ghosts Ahoy, The Grand Tree (agility); The Fremennik Isles + 33 Crafting gates; Hero's Welcome (runecrafting) |
| Done during the pass | King Roald III beacon rewards (coordinator); cooking <- magnetic minnow 42241 (fishing); fletching <- Tinderbox / "Add to bonfire" cards (firemaking); crafting <- Chima bowstring (fletching); woodcutting <- Blisterwood (fletching; built at the wiki's 76 / 265, not the request's 62 / 76); cooking / farming <- urn teleport sequences (crafting); cooking <- bonfire +10 % confirmed (firemaking); agility <- `agilityFailureSaved` (firemaking) |

## 9. Gate

Final gate on frozen classes (integration 7395263, 5 Oct 2026 11:14-12:18, logs `temp/skills15/out/gate-final/`): **960 acceptance programs, 864 pass, 96 fail** - 86 with exactly the baseline's first error (`out/known-failing-acceptances.txt`, the BOSSAUTH gate's list), `Native950CombatDataAcceptance` and `Native950LevelUpAcceptance` with the same error (the list stored it truncated to 200 characters), `Native950InventionRoutingAcceptance` back at its known excavation error, `Native950ShopSafetyAcceptance` now failing later ("a month away leaves every shelf at base and saves nothing" - pre-existing: master fails there too once its own census check is bypassed, `out/gate-fix-shop-base4`; the two latent test faults before it were fixed), and two load-flaky programs (`Native950AchievementIceIcyAcceptance`, `Native950QDesertBranchesAcceptance`) that passed on reruns of the same classes (`out/gate-flaky1`, `out/gate-flaky2`). Newly passing against the baseline: AgilitySkills11P2, AncientEffigy, Nakatra, RakshaVisuals, Brooch, CookingFourthPass, Grace, Nex, Nexus, ProductionThirdPass, RunePouches. A first gate at 19a868b (`out/gate-final-1`, 863 pass) found four new failures and two known programs failing at a new point; the triage (`STATUS.md`, branches `b/fix-*`): the Plague City chocolatey-milk ownership regression fixed in `Native950CookingSkills15` (chocolatey milk left the DIRECT list; the quest module owns the pair), and five test-side fixes - `Native950DivinationSkills15Acceptance` and `Native950InventionRoutingAcceptance` wait the authentic weave ticks (recipe delay / the wiki's 10 ticks), `Native950PofRetailAcceptance` and `Native950BRiseOfTheSixAuthenticityAcceptance` were date-dependent (both failed on 5 Oct on the very 4 Oct classes they had passed on: the Farming-request rotation hands out a small boon today; the brothers walk before Guthan's throw), `Native950ShopSafetyAcceptance` installs its clock seam before the store opens and writes the version-3 shelf block. The next known list: `temp/skills15/out/known-failing-acceptances-20261005.txt` (96 rows).
JUnit (`junit-gate.sh` on the frozen classes, `out/gate-final-junit/junit.log`): 444 suites, **3,836 tests run, 6 failures** = exactly the baseline's six (`Native950CityPopulationsTest` x2, `modern947.Native950BindingsTest` x4); 59 tests added by the pass (3,777 -> 3,836).
**Sync:** 429 files from `temp/skills15/repo` master a46d112 (baseline 66d08c2 = the BOSSAUTH deploy, no live drift; 191 new files) copied into the live Valthyron952 tree and verified byte-identical (`tools/verify_live.py`: 429 paths, 0 problems). Rollback backup `backups/skills15-20261005` (ADDED-FILES.txt lists the 191 new files); saves backed up with the server stopped to `backups/skills15-20261005-playersaves` (the `players` tree + legacy playersaves).

**Deployed:** 5 Oct 2026 12:47 CDT: jar `502533E1C5994D2D4DD4D980FCFA2E0D8A01044C2B3CC6A37507EA527C759B43` (`Build-Valthyron952.ps1 -Tasks jar -Deploy`, 135 s) + lobby overrides (`Build-950Lobby.ps1`); server PID 8076 (JDK 25, all content flags), Vulkan client PID 21772 (`Start-950Test.ps1`). 950OpenSource was not refreshed.

## 10. Live checks for the user (dev commands; `;;nxt level <skill> 99` where a level is needed)

- **Mining.** `;;nxt mining` (Varrock east mine), mine copper: "Critical swing!" hitsplat on crits, green sparks at full stamina
  then white, the rockertunity rock glows pale yellow and shows "x5 damage!" (Settings > Skills & XP > Mining hitsplats hides
  them; previews `;;nxt mining fx 7164`..`7169`, `;;nxt mining hitsplat`). Prospect any rock: one instant line with Level
  requirement / Hitpoints / Hardness / XP Multiplier. `;;nxt mining lfm` (or `keldagrim` + the Entrance): Foreman Jaak names the
  channel, Check a steam gauge, mine crust at the 50 % segment, fill the blue bar -> Liquid Gold Nymph (boots first, 2,500 XP),
  music "Go with the Flow", boilers break at random (Repair with a hammer at Smithing 70-90). `;;nxt mining meteorite` (85),
  `crystal` (75, wear crystal armour), `havensilver` (1), `fungus` (88 / enriched 92).
- **Smithing.** `;;tele 1942 4966`, `;;item 451 5`, `;;item 952 6`, `;;item 1925`, `;;level 13 99`: Blast Furnace - the grate turns
  orange after 3 spadefuls, red after 12, cools on its own; the dispenser pours (form 9094) then shows hot bars; Take opens Bar
  Stock (28), Read the gauge (30), music "Have a Blast"; a second account gets 1 XP per bar. Foreman 2553: plan diagram (29), fee
  below 60 (`;;level 13 55`), hammer for 1,000,000 (`;;item 995 1000000`). `;;nxt artisans`: smith burial items until Lige
  Tonweight appears, Smith -> Ceremonial Sword interface 1074, Egil "Can you rate my sword?" / Rewards (22 rows). `;;nxt smithing`:
  dart tips at level 1 (`;;level 13 1`, `;;item 2349 1`), blurite `;;item 9381`, godsword blade `;;item 11710 3`; Dragonkin
  anvil 1750,5286,1 with `;;item 14478` + parts 14472-14478. `;;item 50806` worn: Superheat Form drains nothing; Breakdown ->
  Furnace Core buff 44878; `;;item 59233` on burial smithing (+20 % progress).
- **Fishing.** `;;nxt level 10 99`, `;;item 307 1`, `;;item 305 1`, `;;tele 2593 3410 0`: Goomah Travel -> the hub: minnow shoals
  (Catch), `;;item 42241 300` Gut (Make-X), `;;item 42238 1` Throw bait on a magical spot, jellyfish north, sailfish north-east,
  frenzy fish north-west (Fling + Fishing Frenzy HUD), swarm south-west; Misty "Encounter Info", Judd Combine Jellyfish
  (`;;item 42260 1`, `;;item 42262 1`); boost items `;;item 42283 1` / `42284` / `42285` / `42282` -> buff bar timers.
  `;;nxt fishing crayfish` with `;;item 13431 1`: the cage animation 10009 + its sound. `;;item 31595 50` at 31+: throw animation,
  +10 % XP. `;;tele 1134 1727 1` + rod + `;;item 313 50`: ghostly sole (needs Necromancy!). Any spot moves after ~4-8 minutes.
- **Cooking.** `;;tele 2449 3503 1`: Aluft Gianne snr. "Ok, I'll give it a go." -> crunchies kit; raw crunchies on a gnome cooker
  (2447,3510), half baked -> "Prepare" (Make-X), finish with equa leaves; Blurberry `;;tele 2480 3491 1`: shaker "Mix-cocktail"
  then "Pour"; then Gianne Jnr (2439,3502,1) for orders. `;;tele 2916 10193 1` (Keldagrim) or `;;tele 3680 9959 0` (Phasmatys):
  `;;item 1929 2`, `;;item 6008 2`, `;;item 5996 4`, `;;item 5767 1` (+ `;;item 8988 1` The Stuff), vat "Brew" (the valve only after
  3 x 640 minutes), `;;item 1919 8` on the barrel. `;;tele 2446 3057 0`, `;;item 2876 1` on the spit. `;;item 3150 5` on a range at
  low level -> ashes + the wiki line. `;;item 42241 5` / `;;item 47385 5` Eat: one leaves the stack, 100 / 200 LP, a second bite
  within 1.8 s refused. `;;item 20354 1` "Teleport urn" (sequence 6794).
- **Firemaking.** `;;item 47699 20`, Light: buff bar entry potency 1, 10:00; Light 5 more -> the 7th asks "Use the incense sticks
  anyway?"; `;;item 47715 6` Overload -> potency 4; at `;;nxt 70` a second herb asks to override; relog: timers resume.
  Overload tarromin, light logs: ashes go to the bank. `;;item 1511 2`, `;;item 1521 2`, `;;item 317 1`, light a fire, Use ->
  "Choose a tool" Cook / Add to bonfire (burns both log types). `;;item 39649` wield + light (`;;anim 30200`). `;;item 841` +
  `;;item 1511`, bow on logs (6713). `;;tele 3346 3510`, `;;item 1511 20`: Add-logs then Light a beacon (burns 12:42, dying at
  5:36); ask King Roald "Ask about the beacons." for the rewards. `;;tele 2197 3370`: Prifddinas bonfire saves a log now and then.
  `;;item 4539` -> Extinguish.
- **Woodcutting.** Chop a yew below 70: chat + red pop-up; fill the backpack: stop + pop-up. `;;tele 3488 1380` Havenhythe oak.
  `;;tele 3875 1427` chima moss (62), `;;tele 3880 1404` chimera tree (72), `;;tele 3930 1432` Fenn ivy (103). `;;tele 3376 3545`
  (Fort prebuilt = tier 3, level 90+): the elder east of the Grove chops for 425 XP, turns branchless after five minutes, regrows
  after ten. `;;tele 3636 3370` Blisterwood; `;;tele 3226 3611` bloodwood (walk away -> crumble line). `;;tele 2931 3029` idols
  -> buff on the bar. `;;tele 2330 3586` at 100+: falling leaves (8439, INFERRED), step under them. `;;item 58257` Sharpen axe;
  `;;item 21340` on a normal tree -> wooden knot; `;;item 63871` Hawthorn's hatchet.
- **Farming.** `;;tele 3052 3305`, `;;item 5341`: rake at a low level (misses show the rake animation without a weed); herb patch
  "Guide" -> the Skills page on Farming, Herbs filter; `;;item 6032` on an empty patch -> the bucket-pouring animation.
  `;;tele 3229 3315`, `;;item 960 5`, `;;item 2347`, Construction 60: planks on the raked hops patch -> vine frame, then
  `;;item 58882 4` + dibber. `;;tele 3086 3352`: cave nightshade with and without `;;item 1059` worn. `;;tele 3958 1380`
  (`;;item 64002`) and `;;tele 3874 1479` (`;;item 64003`). `;;item 5312`, `;;item 5354`, `;;item 5325`: acorn on the pot, seedling
  "Water", sapling "Salvage seed". Elstan: "Pay (North-West)", "Talk to"; Heskel with a checked oak: "Pay" (200 gp).
  `;;item 40810` "Teleport urn".
- **Herblore.** `;;tele 3296 3567` (prebuilt fort = tier 3): talk to Granny Rowan twice, then Prepare potions with
  `;;nxt level 15 120` and noted extremes (`;;item 26613 4` `26617 4` `26621 4` `26625 4` `26629 4` `55327 4` `270 4`) -> 4
  Overload (3) (unfinished), no XP; workbench Mix potions -> Overload (3) (1,000 XP each; with `;;item 31278` worn "Batch of
  overload (3)" 5 from 4); Take vials; Trade; Decant -> the Decanting Options window incl. Combine jellyfish. `;;item 24137` in
  Canifis (`;;tele 3497 3487`), `;;item 21628 20` + `;;item 21622 20`: ~20 % 4-dose. `;;item 55675` in the City of Um
  (`;;tele 1100 1760 1`), `;;item 93 20` + `;;item 753 20`: ~10 % four-dose necromancy potion. Zahur `;;tele 3423 2911`: "Please clean
  all my herbs." (200 each). Bob Barter `;;tele 3148 3497`: empty vials -> Throw the vial away, drink a 1-dose.
- **Crafting.** `;;tele 2935 3280`: Trade on an Almost Master Crafter -> "Crafting Guild Supplies" (11 rows); Master Crafter at 99:
  cape + hood 99,000 (92,000 with charos), at virtual 120 the master cape. `;;item 1623 5` + `;;item 1755`: each gem shows its own
  gem in hand (opal `;;item 1625` -> 22778); `;;item 32642` -> the crystal chisel variants. `;;item 20272` + `;;item 561`: add-rune
  6384; a full urn's teleport plays the "(full)" sequence. `;;item 3345` + chisel -> 1280; `;;item 3211` -> 1309; `;;item 6983`
  -> 11146. `;;item 6335` + `;;item 6289 2` + `;;item 4820 8` -> "Make-Shield" (2409). Oo'glog machine with `;;item 23194 28`:
  player 8528, machine 8527. `;;tele 2129 3335 1`: Play the harp at 75 (80 XP + dust per note every 5 ticks), Tune needs 75
  Construction. Blurite keystone 53872 refused below virtual 120 everywhere.
- **Fletching.** `;;nxt 110`, `;;item 9440 5` + `;;item 9420 5`: stock on limbs -> Make-X, sequence 4436, "You attach the stock ...".
  `;;item 1609 20` + chisel: opal bolt tips play 22778; `;;item 25478` + `;;item 9438`: 18807. `;;item 63901` wield + knife on logs:
  38225; `;;item 32635`: 25184. `;;item 36899`..`36895` + `;;item 57527` / `57532`: 6 %, +3 % / +10 % with sacrifice; Charge with
  `;;item 57546 5`. `;;item 21600 5` + knife: Blisterwood Make-X. `;;item 47496 15` + `;;item 47554 15`: locked until the
  Daemonheim purchase. `;;tele 3916 1428 0`: Mossteeth, `;;item 63888 20`, Deposit, carve, Complete, Collect. `;;item 1511 5`,
  left-click the logs: "Choose a tool" with Tinderbox first, Knife, and next to a fire "Add to bonfire" last; `;;item 50` +
  `;;item 1777`: String still opens the Make-X directly.
- **Hunter.** `;;nxt level 22 99`, `;;item 10010`, `;;item 11260 10`, `;;tele 2427 4444 0`: Enter the crop circle (refused with a
  magic box 10025), push through wheat (three messages, 6 / 8 / 10 ticks), net implings, watch a defender free a jar ("Be
  free!"), Elnock: Talk to / Quick-start / Trade (10 jars at 1 gp) / Exchange (540); music "Impetuous". `;;tele 2708 3732 0`: boat
  21176 Travel-Iceberg; Jim at 2670,4004 (briefing, Kgp agents 2 XP each), ice floes east of him, Old fishing rod / Boulder /
  box traps, Tracking from a Burrow to a Snowdrift with a noose wand; "Ice Day for Penguins". Lay any box trap / snare / net: the
  trigger loc (box snap 17069) before the Check morph. `;;tele 5495 2160 0`: rope + small net on a Young tree -> yellow
  salamander. `;;tele 3284 2676 0`: Rockodile Set trap with a knife and a log -> plover bird (578.5 XP).
- **Divination.** Harvest a flickering wisp (`;;tele 3005 3402`): "A chronicle escapes from the spring!" about every 25 harvests,
  capture line, the 30-fragment boxes; the blue bar (hitbar 49) starts at 50 %. `;;item 40995 10` wield: enriched far more often,
  one chompa per action, 23793 + spot 3037. `;;item 31713` Activate (200 charges), pocket, Convert -> +25 % XP, red escape line
  ~1/100; at `;;tele 4279 6319` with `;;item 31326` the escapee is an elder chronicle. `;;item 38823` / `;;item 38828` pocket +
  Activate: crush line ~15 % / double energy. `;;item 57521` off-hand: click a wisp 7 squares away (no walk), stand within 2 of
  the rift -> auto-convert. Rift 2571: Convert / Empower with nothing -> transcript lines + pop-ups, `;;item 29293 3` Empower ->
  "Empower the crater with chronicles?", Check power box, Progress lines, 75 / 150 / 225 and "The nearby Energy Rift suddenly
  opens." at 800; backpack Offer-1 / Offer-All confirmations. At 70+: the fragments announcement, then "You have earned N
  divination fragments..." every 5 minutes (pouch row). `;;item 39488 30` Open -> Make-X 12063 (boons 10 ticks). `;;tele 2207
  9102` "Hall of Memories".
- **Runecrafting.** `;;nxt level 99`, `;;item 7936 20`, `;;item 13561` worn, `;;tele 2841 4829 0` Craft: ~220 air runes + sound 45001;
  `;;item 24135` at the blood altar (`;;tele 2467 4888 1`); `;;item 15347` anywhere -> ~15 % more Ourania runes, same XP.
  `;;item 63938 3`: one every 3 ticks, 40 runes each at 99, x3 XP (refusal below 65). `;;item 57519` off-hand: buff 50212; craft at
  the attuned altar: +50 % XP, 5th +50 % runes, 7th all altars, 10th Teleport, 25th thread, 50th overload. `;;item 22332`,
  `;;item 34199 2` Consume all, Activate -> interface 1153, Teleport -> an altar's ruins, "Wicked" debuff 1 min, guild teleport
  -> 3102,3152,3; a fire talisman on the hood -> the "...DELICIOUS..." boxes. `;;item 13599` Break -> outside the air ruins;
  `;;item 1438` Locate. `;;tele 3106 3556 0`, Mage of Zamorak Teleport: outer ring, prayer 0, obstacles (30 + 25 XP).
  `;;tele 1694 5462 2`, `;;item 13650 1000`: Elriss Exchange -> 779 (Buy 1 / Buy X, tablets capped at 50); all 13 talismans ->
  omni-talisman + 13,605 XP. `;;item 32357`..`32361` worn, `;;item 7936 14`: body Fill "(12/12)", craft -> 140 runes in one go.
- **Agility.** `;;tele 2552 3561 0` at 35: the pipe refuses until Bar Crawl, then 10 XP; `;;tele 2551 3556 0`: Swing-on -> exact
  move with 751 + the rope's 497, fail = spike pit 2549,9951; ledge fail -> 2534,3548. `;;tele 2998 3915 0` at 52: the gate
  tries the ridge (messages, pit on failure); stepping stones: six 741 hops, failure only on the third. `;;tele 3549 9866 0`,
  `;;item 4202`, level 25: Skullball Boss -> the ball from a hole, Tap / Kick / Shoot through the goals in arrow order, hint
  arrow, Show-Goal, 1,200 XP under three minutes. `;;tele 2176 3402 1` at 77: Hefin HUD 1550, exact moves, zip line to the tower
  top beside the light creature, lap-end shortcut lines (1 in 8), Claim reward (1 in 4 laps), `;;item 32616` for 1.2x.
  `;;tele 2598 9495 0` (57) monkey bars 16069; `;;tele 2561 3107 0` (5); `;;tele 3151 9904 0` (51); `;;tele 2791 2979 0` (15);
  `;;tele 2833 3591 0`. `;;tele 2535 3545 0`: "You have completed one lap of the course."
- **Thieving.** `;;tele 3288 2802`: Search the anonymous door (21), guardian mummy, start -> HUD 713 timer / room, urns, chest,
  sarcophagus, tomb doors, spear traps (91 for the engraved sarcophagus); "Tomb Raider". `;;tele 4768 5792`: pickpocket a
  volunteer / trainer (hanky lines, "Spotted you."), Check-points, claim, the currency pouch row; Mark 2 at level <= 8; wall safes
  (`;;item 5560`); practice cells 4776-4780, 5785-5790 (a fresh door / chest must show "Open" / "Pick lock" - if it shows
  "Search", the fresh / looted forms 1 and 0 are swapped, see the report); `;;item 18644` then Lure / Knock-out / Loot x3;
  "Thieves' Guild IV". `;;tele 3338 2950` thugs, `;;tele 2751 2799` knife fighters, `;;tele 3380 3379` Dig Site. Rogues' Castle
  `;;tele 3284 3929` (one catch -> 2 min floor lock); Prifddinas workers (3 catches -> clan debuff 20 min, `;;item 42616`
  Activate); Waiko `;;tele 3808 1902`. Fail any pickpocket at level 1: spot 80, the target's attack animation and line.
- **Production (every skill).** Make any batch: the retail progress window 1251 shows product, counts and XP, the first item lands
  after the recipe's full tick count, Cancel / Done / Close stop the run.

## 11. Follow-ups (what a next pass should do first)

1. Read `Final gate on frozen classes (integration 7395263, 5 Oct 2026 11:14-12:18, logs `temp/skills15/out/gate-final/`): **960 acceptance programs, 864 pass, 96 fail** - 86 with exactly the baseline's first error (`out/known-failing-acceptances.txt`, the BOSSAUTH gate's list), `Native950CombatDataAcceptance` and `Native950LevelUpAcceptance` with the same error (the list stored it truncated to 200 characters), `Native950InventionRoutingAcceptance` back at its known excavation error, `Native950ShopSafetyAcceptance` now failing later ("a month away leaves every shelf at base and saves nothing" - pre-existing: master fails there too once its own census check is bypassed, `out/gate-fix-shop-base4`; the two latent test faults before it were fixed), and two load-flaky programs (`Native950AchievementIceIcyAcceptance`, `Native950QDesertBranchesAcceptance`) that passed on reruns of the same classes (`out/gate-flaky1`, `out/gate-flaky2`). Newly passing against the baseline: AgilitySkills11P2, AncientEffigy, Nakatra, RakshaVisuals, Brooch, CookingFourthPass, Grace, Nex, Nexus, ProductionThirdPass, RunePouches. A first gate at 19a868b (`out/gate-final-1`, 863 pass) found four new failures and two known programs failing at a new point; the triage (`STATUS.md`, branches `b/fix-*`): the Plague City chocolatey-milk ownership regression fixed in `Native950CookingSkills15` (chocolatey milk left the DIRECT list; the quest module owns the pair), and five test-side fixes - `Native950DivinationSkills15Acceptance` and `Native950InventionRoutingAcceptance` wait the authentic weave ticks (recipe delay / the wiki's 10 ticks), `Native950PofRetailAcceptance` and `Native950BRiseOfTheSixAuthenticityAcceptance` were date-dependent (both failed on 5 Oct on the very 4 Oct classes they had passed on: the Farming-request rotation hands out a small boon today; the brothers walk before Guthan's throw), `Native950ShopSafetyAcceptance` installs its clock seam before the store opens and writes the version-3 shelf block. The next known list: `temp/skills15/out/known-failing-acceptances-20261005.txt` (96 rows).`: triage any NEW-FAIL against the pre-change jar; confirm the summed shop censuses (ShopSafety 240+2+3,
   ShopBatch2 200 stores / 262 merchants) and the ThirdPass pins hold on the frozen tree.
2. Live-verify the INFERRED presentation ids each report flags for a look: mining spots 7164-7169, woodcutting leaves 8439,
   divination 23793 + 3037 / hitbar 49 / 21248 + 4249, hunter 5215 / 5212 / 5208 / 6601 + 1118 / 6594 / 741 and the trigger locs,
   agility exact-move pairings, crafting lapis / sandstone / granite / snelm / machine loc anims, fletching kebbit / wolf bone /
   Blisterwood / Fenmoor carving, firemaking 30200 / 6713 / the 1179 cards, thieving spot 80 / punch 422 and the practice chest
   / door fresh forms (and `Native950ThievingChests.AVAILABLE_STEP`).
3. Post-merge one-line hooks the agents could not make on their branches: amulet of the expert in `Native950MasterworkBowProjects`
   (fletching), `Native950RunecraftingEternal` (runecrafting) and crafting's adorned progress; wergali auto-finish in
   `Native950FletchingSkills15.completed`; the Furnace Core buff on Pyromaniac + 5 % Firemaking XP; the incense consumers (guam /
   bloodweed / cadantine in Woodcutting, avantoe in Hunter, dwarf weed in the gathering skills, cadantine in Archaeology).
4. The requests of section 8 without an owner (Magic: Bake Pie, Crystal Mask, Prism of Dowsing; Summoning passives; Invention
   Divine-o-matic; the combat rows for 842 / 14492 and 2263-2265; the achievements owner's task-set predicates).
5. Content the agents evidenced but did not build: Fish Flingers (fishing, evidence in its report section 5), Fishing Trawler,
   Great Orb Project, Gnome Ball, Heists, Elnock's Equipment Store 592, trap smoking, grapple hidey-holes, silverhawk drain,
   forge phoenix, Masterwork Spear of Annihilation, rune ethereal fragments, POH heraldry, Crafting contracts, jade roots /
   cursed magic / golden bamboo, strange rocks (Shattered Heart host), Runespan HUD / yellow wizard / runesphere rework.
6. Map-dependent content to revisit after a cache / map update: petrified trees (Fenmoor), Havenhythe hunter content (plot
   136849), Het's Oasis scarabs, Gielinor crop circles, Tai Bwo Wannai gem rock, essence veins, the River Salve beacon tile,
   Wendlewick brewery, Colossi Divination.
7. Framework: a shop-stock shelf alias (shared pools); variable-form NPC spawns (thieving lock-out presentation); a loc head-bar
   route (eternal tree regeneration); the 1-tick cadence floor for 0-tick products; the Make-X chooser's pre-existing incense /
   wand pages on logs (routing).
