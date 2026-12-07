# SKILLS15: 15 SKILLS MADE AUTHENTIC TO THE RS3 WIKI (2026-10-05, deployed and running)

The user asked (4 Oct evening): audit Mining, Smithing, Fishing, Cooking, Firemaking, Woodcutting, Farming, Herblore, Crafting,
Fletching, Hunter, Divination, Runecrafting, Agility and Thieving against the RS3 wiki, implement all missing features and
content, and make every skill use proper cache-based UI, sound effects and visual effects. 15 agents (one per skill) + a
coordinator; resumed twice (2:30 am session cut, 05:25 usage pause) with verifier + fix rounds.
- **Report:** `reports/skills15/SKILLS15-REPORT.md` (per-skill table, coordinator items, framework changes, shared-file
  insertions, changed tests, not-authentic lists, consolidated requests, live checks, follow-ups); every agent's detailed
  report with evidence and a live-check list: `reports/skills15/agents/<skill>-report.md`. Coordinator log and handoff:
  `temp/skills15/STATUS.md`, `HANDOFF-SKILLS15.md`; the brief: `temp/skills15/AGENT-BRIEF.md`.
- **Skills:**
  - Mining: Lava Flow Mine (module 200: flow, gauges, Foreman Jaak, Liquid Gold Nymph, boilers); Critical swing / rockertunity
    hitsplats 243 / 239 + the rockertunity glow and stamina sparks; new rocks (Havensilver, Meteorite, Solid crystal, Moulding
    guards); instant Prospect; sealed clues; five area tracks.
  - Smithing: Blast Furnace team play (shared machinery, interfaces 28 / 29 / 30, stove grate forms, "Have a Blast"); Artisans'
    Workshop rewards + Egil + Ceremonial swords D&D (interface 1074) + Work on Your Artisan; 43 special products and the
    instant anvil rows; Tri-Anvil / Fremennik / Kethsian / Barbarian / Dragonkin anvils; Orthen furnace core; amulet of the expert.
  - Fishing: Deep Sea Fishing hub (module 202: Goomah, minnows, magical spots, swarm, jellyfish, sailfish, Fishing frenzy HUD
    1938, events, boosts, "Deep Sea Fishing"); crayfish cage 10009; big fish; skillchompas; held bonus tools; ghostly sole;
    spots move.
  - Cooking: gnome cooking + tutorials + Gnome Restaurant; brewing (module 203); cheesecakes, biscuits, sushi, primal feast,
    pekin, spit-roast, bacon stacking; drinks; stackable minnows / biscuits eaten raw; karambwanji -> ashes; Fort kitchen chart.
  - Firemaking: incense sticks (Light / Overload, potency, buff bar, 18-herb effects API); fire Use -> 1179 Cook / Add to
    bonfire; All Fired Up beacons + King Roald's rewards; Barbarian bow fires; Prifddinas bonfire saving; Extinguish; Pyro-matic.
  - Woodcutting: Fenmoor trees, Blisterwood, bloodwood, overgrown idols, branching crystal, Woodcutters' Grove per-tier trees +
    the elder (425 XP); Perfect Cuts, Lumberjack's Intuition, sharpening stone, tier 3 / enchanted nests; 54 unrouted trees;
    transcript pop-ups; sealed clues.
  - Farming: raking chance, vine frames, Havenhythe patches (bogwart, mourning lily), nightshade gloves, seedlings as backpack
    actions, gardeners' Pay / Talk to / No weeds, patch Guide -> skill guide, cache sequences; FRAMEWORK save-codec fix.
  - Herblore: Botanist's workbench + Granny Rowan (tiers, Prepare potions Make-X, finishing rows, Supplies 3550, jellyfish);
    Decanting Options 720; regional four-dose sources; Zahur cleaning; Bob Barter; Dig Site XP; imp repellent; troll potion.
  - Crafting: per-gem / per-urn / station sequences (8 of 11 gems were wrong); robust glass machine loc anims; keystone and
    milestone gates; round / broodoo shields, Darkmeyer Fix; Master Crafter cape sale (module 208); Crafting Guild Supplies
    2200; Ithell harps; direct craft for list-less products.
  - Fletching: unstrung crossbow / stringing / gem-tip / knife sequences; Blisterwood, black stone arrows, Havensilver; outfit
    and amulets on native XP; Fenshell knife; beaver; log Craft -> "Choose a tool" cards; Fenmoor Totems.
  - Hunter: Puro-Puro (crop circle, wheat, Elnock, Exchange 540, store 2370, defenders, maze implings); penguins (38 spawns,
    Jim, boats, floes, Tracking); yellow salamander; plover birds; trap trigger locs; fixed net / deadfall sequences; the
    penguin gate was closed for ever.
  - Divination: chronicle 1/25; transcript rift / offer / capture lines with confirmations; skillchompas, scrimshaws, fading
    memory, memory dowser, Divination fragments; spring bar; memory shards -> Make-X 12063; wiki weave ticks; three tracks.
  - Runecrafting: per-altar crafting sounds; diary bonuses; exalted essence; runic attuner; wicked hood interface 1153; Abyss
    outer ring; Elriss rewards 779 + omni-talisman; rune ethereal body storage; tablets / Locate.
  - Agility: published success charts + pit falls; exact moves with sequences; Werewolf Skullball; Hefin HUD 1550, shortcuts,
    rewards; 31 new shortcuts; Bar Crawl / charos / Grand Tree gates; Dojo Mojo per lap; toadflax incense.
  - Thieving: Pyramid Plunder (module 214, HUD 713); Thieves' Guild training floor + hanky points (pouch row 2254); lock-outs
    with debuff icons; chest progress gauge; stun visuals; 31 pinned targets placed; clue loot; "Tomb Raider" / guild tracks.
  - Coordinator: legacy tile / loc effects reach native clients; retail Make-X progress window 1251 + first product after the
    recipe's ticks (every production skill); King Roald beacon topic; ThirdPass pins re-derived (432 / 319 / 735 / 23 / 134).
- **Behaviour to know:**
  - Every production run shows the retail progress window 1251 and the first product lands after the recipe's full tick count
    (not one tick after Make).
  - A log's backpack Craft opens the "Choose a tool" chooser (Tinderbox first; "Add to bonfire" next to a fire); a fire's Use
    with food + logs opens the same chooser (Cook / Add to bonfire).
  - Incense sticks work (Light / Overload; buff bar with potency; persisted; Torstol / Ranarr / Lantadyme / Marrentill / Irit /
    Tarromin / toadflax wired); other herbs are API-only until their skills call them.
  - Chat-menu substitutes replaced by cache UIs: Decanting Options 720, Elnock's Exchange 540, Runecrafting Guild Rewards 779,
    wicked hood 1153, Bar Stock 28 / gauge 30 / plan 29, Ceremonial Sword 1074, memory shard Make-X 12063, Granny Rowan's
    Make-X, gnome / brewing / bacon / sushi Make-X lists, elf reset token 720, Fenmoor and hub windows; products the cache has no
    Make-X list for craft / cook once directly.
  - Non-native quest gates are open (one predicate each); native ones are enforced: Bar Crawl (Barbarian pipe), Troll
    Stronghold, Necromancy! (ghostly sole), Grand Tree is NOT native (open).
  - XP is 1x wiki everywhere (dart tips 1 / 10 / 20 / 30 / 40 / 50 per the wiki Dart tip table = cache 2645; Blisterwood 76 /
    265; elder 425; plover 578.5; penguin Kgp 2 XP).
  - Hunter traps show their trigger loc for 2 ticks before the result morph; penguins / Puro-Puro / salamanders / plovers are
    populated per region by the module.
  - Thieving lock-outs refuse the click with the debuff's text (retail hides the option - engine LIMIT).
- **Bugs fixed (broken, not just inauthentic):** the farming save codec zeroed every Plant Power plot at logout; pinned fishing
  spots (karambwan, minnow, Prifddinas) were spawned but never drawn; the Penguin Hunter area was closed for ever behind a
  non-native quest; legacy tile / loc skill effects never reached native clients; the Make-X progress window never opened and
  the first product was 1 tick after Make; thieving chest varbits never reached the client; Fletcher's outfit and skillchompas
  were ignored natively; hunter net / deadfall player sequences were the loc's / kebbit's; 8 of 11 gem cuts played the wrong
  gem, unstrung crossbows had no sequence; the Grove elder's varp 10897 was dropped by the legacy binding table; the Blast
  Furnace dispenser varbit used the legacy setVarBit (not on the native wire); a belted plain tool shadowed held bonus fishing
  tools; chronicles spawned at 1/825; `Native950Food` refused stackable food; Lava Flow Mine, Pyramid Plunder, the crop circle,
  Botanist's workbench, Tri-Anvil & co., the wicked hood's Activate and the incense sticks' Light did nothing.
- **Not authentic yet (LIMIT):** prospect tooltip surface; Blast Furnace gauge needle; "Metalwork" music; no sequence holds the
  incense burner, a cocktail shaker or cooking apples; cremation (no source for 48424); modern per-altar RC animations / spots
  (UNBOUND); Great Orb Project (4+ players); Heists (no line-of-sight guard AI); thieving lock-out option hiding
  (variable-form NPC spawns); coshing fall animation; Skullball kick sequence; Voice of Seren / auras / Menaphos reputation /
  achievement task sets not native; map-absent content (petrified trees, Havenhythe hunter plots, Het's Oasis scarabs, crop
  circles, essence veins, Tai Bwo Wannai gem rock, Wendlewick brewery, Colossi); Fish Flingers / Trawler / Gnome Ball not built;
  Magic (Bake Pie, Crystal Mask, Prism of Dowsing), Summoning passives, Invention Divine-o-matic and the combat rows for the
  possessed pickaxe 842 stay open (COMBAT9 cancelled). Full APPROX / LIMIT / MISSING lists per skill in the report, section 7.
- **Gate:** Final gate on frozen classes (integration 7395263, 5 Oct 2026 11:14-12:18, logs `temp/skills15/out/gate-final/`): **960 acceptance programs, 864 pass, 96 fail** - 86 with exactly the baseline's first error (`out/known-failing-acceptances.txt`, the BOSSAUTH gate's list), `Native950CombatDataAcceptance` and `Native950LevelUpAcceptance` with the same error (the list stored it truncated to 200 characters), `Native950InventionRoutingAcceptance` back at its known excavation error, `Native950ShopSafetyAcceptance` now failing later ("a month away leaves every shelf at base and saves nothing" - pre-existing: master fails there too once its own census check is bypassed, `out/gate-fix-shop-base4`; the two latent test faults before it were fixed), and two load-flaky programs (`Native950AchievementIceIcyAcceptance`, `Native950QDesertBranchesAcceptance`) that passed on reruns of the same classes (`out/gate-flaky1`, `out/gate-flaky2`). Newly passing against the baseline: AgilitySkills11P2, AncientEffigy, Nakatra, RakshaVisuals, Brooch, CookingFourthPass, Grace, Nex, Nexus, ProductionThirdPass, RunePouches. A first gate at 19a868b (`out/gate-final-1`, 863 pass) found four new failures and two known programs failing at a new point; the triage (`STATUS.md`, branches `b/fix-*`): the Plague City chocolatey-milk ownership regression fixed in `Native950CookingSkills15` (chocolatey milk left the DIRECT list; the quest module owns the pair), and five test-side fixes - `Native950DivinationSkills15Acceptance` and `Native950InventionRoutingAcceptance` wait the authentic weave ticks (recipe delay / the wiki's 10 ticks), `Native950PofRetailAcceptance` and `Native950BRiseOfTheSixAuthenticityAcceptance` were date-dependent (both failed on 5 Oct on the very 4 Oct classes they had passed on: the Farming-request rotation hands out a small boon today; the brothers walk before Guthan's throw), `Native950ShopSafetyAcceptance` installs its clock seam before the store opens and writes the version-3 shelf block. The next known list: `temp/skills15/out/known-failing-acceptances-20261005.txt` (96 rows).
- **Sync:** 429 files from `temp/skills15/repo` master a46d112 (baseline 66d08c2 = the BOSSAUTH deploy, no live drift; 191 new files), verified byte-identical (`tools/verify_live.py`: 429 paths, 0 problems). Rollback backup: `backups/skills15-20261005` (ADDED-FILES.txt lists the 191 new files). Saves (server stopped): `backups/skills15-20261005-playersaves` (the `players` tree + legacy playersaves).
- **Deployed:** 5 Oct 2026 12:47 CDT: jar `502533E1C5994D2D4DD4D980FCFA2E0D8A01044C2B3CC6A37507EA527C759B43` (`Build-Valthyron952.ps1 -Tasks jar -Deploy`, 135 s) + lobby overrides (`Build-950Lobby.ps1`); server PID 8076 (JDK 25, all content flags), Vulkan client PID 21772 (`Start-950Test.ps1`). 950OpenSource was not refreshed.

# BOSSAUTH: 36 MAJOR BOSS FIGHTS MADE AUTHENTIC (2026-10-04 evening, deployed and running)

The user asked for 12 Opus 5.5 max-effort agents, 3 bosses each, to make the major boss fights authentic per the RS3
wiki (mechanics, UI elements, special effects, audio, calculations).
- **Report:** `reports/bossauth/BOSSAUTH-REPORT.md` (per-boss summary, bugs fixed, shared changes, what is still not
  authentic and why, follow-ups); every agent's detailed report with evidence and a live-check list:
  `reports/bossauth/agents/<agent>-report.md`. Coordinator log: `temp/bossauth/STATUS.md`.
- **Bosses:** GWD1 generals (Graardor, Zilyana, K'ril; Kree'arra presentation), Nex, Nex: AoD, Heart generals (V&G,
  Helwyr, Twin Furies, Gregorovic), Telos, TzTok-Jad, Vorago, Raksha, Dagannoth Kings, Solak, Legiones, Mhekarnahz,
  Araxxor, Magister, Corp, Rasial, Hermod, Z&V, Nakatra, Kezalam, Rise of the Six, Kalphite King, Kerapac, Arch-Glacor,
  Zamorak, Amascut, QBD, the three elite dungeons.
- **Behaviour to know:**
  - Every number is a cited row of `resources/native950/bosses/<key>/attacks.tsv`; unpublished numbers are `APX-...`.
  - Instance timer 861 now shows in every timed boss instance (59:xx countdown, Collection log button); the 1591 spawn
    speed is honoured (72/50/27 s) for the GWD1 and Heart generals and Rasial.
  - Boss areas have their wiki music (new Region rows + per-boss hooks); many bosses are voiced (wiki File-page ids).
  - Many chat menus became the transcripts' menus, 720 windows or 1591 (Zamorak, Amascut, Z&V, Arch-Glacor setup panel
    865 + channellers, Rise of the Six well, QBD portal, Vorago's face dialogue).
- **Bugs fixed:** Nex/AoD poison threw; Nex/AoD projectiles refused; Nakatra drag wiped the fight ledger; Araxxor's
  spiders never moved; Kalphite King form flicker; Arch-Glacor wrong struct/chest/cores/charms/drops; Vorago strip
  edges and unarmed clone crash; Telos tendril edge crash; Solak gliding; Helwyr gas re-bind; GWD1/Heart spawn speed.
- **Not authentic yet (LIMIT):** NPC force movement, Extra Action Button (no cache interface names its slot),
  combat-target panel statuses, some voice-over, player tints/camera, generic engine lines. Follow-ups listed in the report.
- **Gate:** production classes frozen at d44eb6d. 935 acceptance programs: 839 pass; 95 fail with exactly the
  baseline's first error; Demon Slayer failed once and passed 3 reruns on the same classes (a test-kit race, see the
  report). Now passing: Nakatra, Raksha visuals, Nex (+ the flaky Ice Icy and Cooking fourth pass). JUnit 3,777 run,
  the baseline's 6 failures (3,726 + 51 new tests).
- **Sync:** 341 files from `temp/bossauth/repo` master 66d08c2 (baseline cc911e5, no live drift), verified
  byte-identical. Rollback backup: `backups/bossauth-20261004` (ADDED-FILES.txt lists the 113 new files). Saves (server
  stopped): `backups/bossauth-20261004-playersaves` (the `players` tree + legacy playersaves).
- **Deployed:** 17:40 CDT: jar `A79B27F71C13FD94BD2A63B8E5C1581D85C9872C6BF1B509E7DF3838F44A4E0B` + lobby; server
  PID 8696 (bootstrap ok=29 failed=0), Vulkan client PID 24272. 950OpenSource was not refreshed.

# DIALOGUE-UI: CHATBOX OPTION MENUS REPLACED BY THE RETAIL CACHE UIS (2026-10-04 morning, deployed and running)

The user asked: find the places that use dialogue options instead of the proper cache UI, and wire in the proper UI.
- **Report:** `reports/dialogue-ui/DIALOGUE-UI-REPORT.md` (evidence, behaviour, what was not converted and why).
  Survey and log: `temp/dialogue-ui/SURVEY.md`, `STATUS.md`.
- **Converted:**
  - 720 "Select an option": ring of duelling, slayer rings/cape, house mounted glory, and glory / games necklace /
    skills necklace / combat bracelet / ring of wealth teleports (these were refused as "not ported" before).
  - Travel maps: magic carpets 1928, gnome gliders 138, charter ships 95, canoes 52/53, spirit trees 1145 (fixed,
    grown, house).
  - Quest offers on the Quest Overview accept bar 1500 (every native quest); reward lamps on the lamp screen 1263.
  - Boss private encounters on the instance window 1591 (`Native950BossInstanceWindow`): the generic route plus
    Kerapac, Giant Mole, GWD1 and Heart generals, Raksha, Araxxor, Vorago, QBD, Nex, AoD, Solak.
- **Behaviour to know:**
  - 1591 remembers each player's last Max players / Min combat / Spawn speed / Protection (boss state
    `sys:boss-instances` slot 0); with nothing remembered, Min combat defaults to the owner's level (the client's own
    script 11053 does this).
  - Protection is enforced now (PIN asked on join, Friends only, Friends Chat only).
  - Hard mode greys out practice (client), so "hard mode practice" chat options are gone.
  - Min combat checks use the displayed combat level (varp 1000).
- **Not converted:** NPC Contact (client gating would lock contacts), Slayer rewards, Death's reclaim, gravestone,
  bonecrusher/seedicide, familiar menus, reward shops, D&D panels, Aster/Papa Mambo (no retail screen found), enrage/
  story boss choosers (Telos, Zamorak, Amascut, Arch-Glacor HM, Z&V).
- **Gate** (production classes frozen at ba88eac):
  - 903 acceptance programs: 794 pass; 98 fail with exactly the baseline's first error.
  - The 11 new failures are all resolved: 9 were tests still answering the old UIs (patched in 8be8a6b, 590e277,
    0faf0d4 and rerun green); 2 are load-flaky (Ice Icy also fails on the baseline; CookingFourthPass passes on rerun).
  - JUnit 3,726/6, the same six failures as the baseline. `Native950BossInstanceWindowAcceptance`: 67 checks.
- **Sync:** 104 files from `temp/dialogue-ui/repo` (cc911e5, baseline 772adc8), live files verified byte-identical.
  Rollback backup: `backups/dialogue-ui-20261004` (ADDED-FILES.txt lists the 15 new files). Saves (server stopped):
  `backups/dialogue-ui-20261004-playersaves` - the real saves are the `players` tree (`players/modern950`), not
  `Valthyron952/data/playersaves`.
- **Deployed 09:34 CDT:** jar `E89678017B70F8588FD289F43E81A974BD4F9DBF169357C569A8D82C3CB76524` + lobby; server PID 8020,
  Vulkan client PID 31348. 950OpenSource was not refreshed.

# QUESTS10: TEN NATIVE QUESTS (2026-10-03 night, deployed and running)

The ten quests from the 10-agent pass are finished, gated and deployed. The agents ran out of usage, and the work
was completed inline.
- **Quests:**
  - Necromancy! (key 332)
  - Witch's House (109)
  - The Blood Pact (170)
  - Gunnar's Ground (17)
  - Bar Crawl (miniquest, 279)
  - Waterfall Quest (50)
  - Murder Mystery (78)
  - Elemental Workshop I (37)
  - Sea Slug (94)
  - Biohazard (21)
- **Acceptance:** every quest's `Native950Q*Acceptance` passes, with 964 to 2,084 checks each.
- **Reports:** `reports/quests10/QUESTS10-REPORT.md` and one report per quest.
- **Behaviour to know:**
  - Necromancy! gates Sostratus's free kit and the ritual site for newcomers. **Veterans keep both:** any Necromancy
    XP before starting the quest, the kit already claimed, or a talent already learned.
  - Bar Crawl gates the Barbarian Outpost gate inward until the miniquest is complete. Walking out is always allowed.
- **Combat engine (`Native950MeleeCombat.approachRange`):** a ranged or magic Attack on an NPC whose contact sides
  cannot be walked to (for example across a chasm or water) now walks the player to the nearest reachable tile in
  range with a clear shot. Before, the attack was dropped silently.
- **Other shared edits** (all marked `QUESTS10`):
  - Quest hooks `reachesNpc`, `approachItem` and `afterTeleport`.
  - Three insertions in `Native950Interactions`.
  - The Fishing Platform's damp tinderbox in `Native950LightSources`.
  - Sostratus's kit in `Native950Rituals`.
- **Gate:**
  - 901 acceptance programs. After fixing two regressions found by the gate (Witch's House Nora scan null guard, and
    the quest achievement count 26 -> 36), 94 programs fail, each with the same first error on the baseline eda5193.
  - JUnit 3,726/6, the same six failures as the baseline.
- **Sync:** 115 files from `temp/quests10/repo` (d49240a, baseline eda5193). Rollback backup:
  `backups/quests10-20261003` (ADDED-FILES.txt). Player saves backed up to `backups/quests10-20261003-playersaves`.
- **Deployed 22:25 CDT:** jar `D29B8954E978A42285B5B78814E3B2463B84A878E54D8E6DC2C06E6F8424CDE2`. 950OpenSource was not refreshed.

# BOTS AT WORLD EVENTS (2026-10-03 evening, deployed and running)

Simulated players now crowd world events.
- **Which events:** crashed stars (every 90 minutes), evil trees (every 2 hours) and demon flash mobs (hourly, outside
  the Wilderness).
- **The call:** someone near you announces the event in chat ("s7 star varrock se").
- **The crowd:** suitable players arrive in waves, walking if they are in that town and otherwise teleporting with
  the standard D&D teleport.
  - Star miners wait out the cooling and their layer.
  - Tree crews nurture, chop roots and the tree, light kindling and take their rewards.
  - High levels fight the flash mob's minions, then the demon.
- **Afterwards:** they claim rewards (the star sprite, the fallen tree) and teleport home.
- **Code:** new `Native950LiveEvents`, plus `AtEvent` in `Native950LiveBrain`. Details are in `HANDOFF-BOTS-2026-10-03.md`
  (top entry).
- **Engine gap found:** Goblin Raid raiders have no native combat profile, so nobody can fight a raid. Bots skip raids
  until that is fixed.
- **Gate:** live acceptance 1,873 checks, with new event scenarios. Bot suites 94/158/939. Average tick 37 ms.
- **Deployed 15:17 CDT:** jar `7ABE6C1A565AAAAC06BCF2BA3EF9B8BDF85373ABF5D958DB81DD6B5C205D056B`.

# FORT FORINTHRY SHOWN FULLY REBUILT (2026-10-03 afternoon, deployed and running)

The user asked: until the fort's rebuild line exists, default every player's view of Fort Forinthry to fully built.
New JVM property `valthyron952.fort.prebuilt`. `Start-950Server.ps1 -FortPrebuilt` defaults to `$true`; pass
`-FortPrebuilt:$false` to turn it off. With it on, `Native950ConstructionFort.State.tier()` reports every
building at tier 3 and every wall, gate, the lodestone, the side gate and the eastern border wall as built.

- **What comes with the look:**
  - Amenities: workshop anvils, forges and workbenches; bank chests; the kitchen range.
  - Benefits: Town Hall rested experience and the Workshop's +15% hotspot experience.
  - NPCs: Copperpot and Aster (Town Hall) and Granny Rowan (Botanist's Workbench).
  - **Before this change, Copperpot was invisible to the user** even though the bots bank with him.
- **New scenery publishing (`publishScenery`):** fort scenery with its own varbit, found by
  `temp/fortprebuilt/FortMultilocs.java` (dump in `fort-multilocs.txt`).
  - Wall ladders (52529, once the New Foundations walls stand).
  - Rear gate leaves (52520: closed gates).
  - Guardhouse trophy stands (52823-52825: empty stands).
  - Unwelcome Guests wall spikes (52846-52851).
  - The Grove elder tree (52992 = 3 at Grove tier 3).
  - Writes that would stay at 0 are skipped, so an unbuilt fort's login packets are unchanged.
- **Saved state is untouched:** the default is never saved.
  - A player's own builds are saved as before; `finish()` now saves `max(stored, plan tier)`.
  - Finished building tiers can be rebuilt for experience. Wall, gate and misc blueprints are not offered, since
    they count as built.
- **Not changed:**
  - Collision: base multiloc definitions already carry the built fort's walls. About seven kitchen, chapel and grove
    furniture pieces are walkable, as before.
  - Quest-progress scenery (New Foundations, Murder on the Border, Dead and Buried, Ancient Awakening varbits) and the
    Princess and the Pauper kennel stay off. Setting quest varbits would also mark quests done in the client.
  - The ladders' Climb, the rear gate's Open and chopping the Grove elder tree are not wired up yet.
- **Gate:**
  - New `Native950FortPrebuiltAcceptance`: 105 checks, including that switching it off restores the player's own fort.
  - All 13 fort-related acceptances give identical results on the new code and on the previous jar.
    `ConstructionSkills11` check counts vary with RNG on both sides (1,677-1,679).
  - `Native950LiveBotsAcceptance` with the switch on: 1,868 checks, 37 ms/tick.
- **Deployed 14:11 CDT:** jar SHA256 `934CADBEC9AE0E25E8AEE6DDE3E35553AC84ED08D41FEC6FB69446800EEC52FF`, server
  PID 30960, client PID 16084. Saves backed up to `backups/fort-prebuilt-predeploy-20261003-141155`. Sources are in
  `implementation-backup/fort-prebuilt-2026-10-03/{before,after}`.
- **When the fort quests exist,** switch the launcher default off, or gate `prebuilt` on quest completion.
- **Follow-up, 14:26 CDT:** the bots' fort skilling hub moved from the courtyard to the Workshop bank chest, which is
  retail's portables spot (details in the HANDOFF-BOTS wave 2 entry). Deployed jar SHA256
  `2B5B331CB253F80792A5CE7EC1D1286255EB31FD8BA9CF13DED247F817387191`, server PID 34588, client PID 30076. Saves backed up to
  `backups/fortchest-predeploy-20261003-142909`.

# LIVING-WORLD BOTS WAVE 2: SIXTEEN TOWNS (2026-10-03 late afternoon, deployed and running)

The user asked to extend the living world to Yanille, East Ardougne, Seers' Village/Catherby, Prifddinas,
Taverley, Burthorpe, Canifis, Port Sarim/Rimmington, and skillers at Fort Forinthry. About 450 simulated players
now populate sixteen towns. Prifddinas is plane 1 and admits only Plague's End accounts. Fort Forinthry is a
portables hub: real portable ranges, crafters and fletchers are deployed and shared beside Copperpot. There is flax
picking, level-based fishing methods, and friends who now follow each other across town and between towns.
Details: `HANDOFF-BOTS-2026-10-03.md` (top entry) and `Valthyron952/notes/bots950.md`.

- **Changed:**
  - `Native950LiveBots`, `Native950LivePersona` (pool 2,000), `Native950LiveCity` (towns 6-15, planes, BANKER,
    PORTABLES, FLAX), `Native950LiveBrain` (Portables activity, flax, fishing methods, follower fixes),
    `Native950LiveChat` and `Native950LiveBotsAcceptance`.
  - `Native950Bots.MAX_BOTS` 400 -> 800. No other shared engine file changed.
- **Gate (frozen jar SHA256 `9251AF73EA2FA5D1EE556B54C9DAE3BCF0453BE3A2F749D4F45F82346F7DBDB2`):**
  - Bots 94, Lumbridge 158, City 939 and Live 1,862 checks. The Live run is 3,000 ticks with 36 ms average tick,
    20 portables deployed, flax picked, and 0 callback failures.
  - These four suites are every acceptance program that references the bot framework. The 198-program batch was
    not re-run, because no file it covers changed since wave 1.
- **Deployed 13:34 CDT:**
  - Saves backed up first to `backups/livebots-wave2-predeploy-20261003-133314`.
  - Server PID 10388 started 450 players in 11.4 s. Client PID 30936.
  - Sources are in `implementation-backup/livebots-2026-10-03/wave2-{before,after}`.
  - 950OpenSource was not refreshed (not requested).

# LIVING-WORLD BOTS (2026-10-03 afternoon, deployed and running)

The user asked to overhaul the six-city bot population so walking through the cities feels like the real game with
live players. About 220 simulated players now populate Lumbridge, Varrock (with the Grand Exchange), Falador,
Edgeville, Draynor Village and Al Kharid by default. They come and go, skill with real banking, fight, thieve, light
fires, open doors, stand at banks and the GE, travel by lodestone, play with friends, walk familiars, chat in their
own typing style, and answer a nearby human (greetings, directions, PMs, trade requests, gz, emotes).
Full details: `HANDOFF-BOTS-2026-10-03.md` (top entry) and `Valthyron952/notes/bots950.md`.

- **Classes:** `Native950LiveBots`, `Native950LivePersona`, `Native950LiveGear`, `Native950LiveCity`,
  `Native950LiveBrain` and `Native950LiveChat`.
  - Controls: `;;bots live status|who|stop|start`.
  - `Start-950Server.ps1 -LiveBots:$false` or `-LiveBotsScale 0.5`.
  - The older fixed-job Lumbridge and city workers are now off by default.
- **Engine-wide fix found on the way:**
  - Native woodcutting, mining and firemaking re-decompressed whole item groups from disk on every action tick.
  - Memoizing them cut tick time with the population from about 90 ms to 18 ms. Humans benefit too.
- **Gate:**
  - `Native950LiveBotsAcceptance` 937 checks over 3,000 ticks (0 failures, 17.9 ms per tick). Bots 94,
    Lumbridge 158, City 939.
  - Targeted 198-program batch on frozen classes: no regressions. The non-passing programs are known or fail
    identically on the pre-change jar.
  - The full 890-program batch was not run this pass.
- **Deployed 12:35 CDT:** engine `182F9060...A685` plus lobby; saves are in
  `backups/livebots-predeploy-20261003-124037`. Server PID 12384, Vulkan client PID 23220. 950OpenSource was not
  refreshed.

# LOOT WINDOW + NPC NAMEPLATE FIX (2026-10-02 evening)

The user reported two live bugs: the area loot window never showed, so nothing could be picked up, and the NPC
nameplate was not drawn over the head while attacking. Both were mounts at the wrong 1477 component.
Report: `protocol-analysis/loot-nameplate-fix-2026-10-02.md`. Backups: `backups/loot-nameplate-20261002/`.

- **Area loot** (`Native950AreaLoot`): the Loot slot is enum 7716 key 1028, struct 31389.
  - Its wrapper is param 3503 = 1477:704 and its host is param 3505 = 1477:706. CS8081 reads param 3505.
  - The 12:53 change had mounted 1622 at 1477:705 (param 3504); before that it used 1477:9.
  - Pins: `area-loot-window-950.properties` (20).
- **Nameplate** (`Native950TargetHud`): 1488 was mounted inside the 200x100 Combat Target slot (593/595).
  - With varbit 22332 = 0, CS7 projects the head and CS5 clamps 1490:13 to 1488's bounds, so the plate stayed
    inside that box.
  - 1488 now mounts on the full-window root layer 1477:811. The real 919 login used 1477:760, and 919 root 23
    aligns child-for-child with 950 root 28.
  - The slot stays hidden in this mode. Varbit 22332 = 1 (undocked) keeps the slot mount.
  - Pins: `target_hud_evidence.py` (180).

**Gate** (frozen classes, `temp/loot-nameplate/acceptance.py`):
- **Full batch:** 793 programs, 737 passed, 56 failed.
  - All 56 also fail on the pre-change jar with the identical first error: 28 on the known list and 28 off it.
  - None passes on the jar.
  - So the known list (`temp/npcspawns3/out/known-failing-acceptances.txt`) is short by these 28:
    `temp/loot-nameplate/jar-compare.out`.
- **Targeted:** AreaLoot, DropSocialSettings, TargetHud (42 checks), Abyssal, EkZekKil, StormShards,
  NecromancyAbility and BVorago pass.
- **JUnit:** 3,674 tests, 0 failures, 2 skipped.

**Deployed 16:02 CDT:** jar + lobby. Saves are in `backups/loot-nameplate-predeploy-20261002-160142`.
- Server PID 25108, Vulkan client PID 9336, cache preflight PASS.
- **950OpenSource refreshed 16:35 CDT** with `temp/release-update-2026-10-02b`:
  - 17 synced files; engine SHA-256 `a3a1de51...`.
  - Package JUnit 3,674/0 failures; 9/9 focused acceptances; Verify950Kt, preflight and JS5 (5,145) pass.
  - Manifest: 19,388 files, +3/~21/-0; personal-path scan clean.
  - Your `950OpenSource10022026.7z` in the package root is the morning snapshot. It is left untouched and is now stale.

**Live checks to do:**
- Attack an NPC: the plate should follow its head.
- Kill something that drops two or more items, then Take: the loot window should appear, and Loot all / a slot click
  should take items.


# NECROMANCY FEATURES + CURRENCY POUCH (2026-10-02, deployed and running)

Deployed 06:59 CDT: jar + lobby; server PID 34484, Vulkan client PID 18564, cache preflight PASS.
Saves backed up first: `backups/necro-currency-predeploy-20261002-065910`. 950OpenSource not refreshed.

**Necromancy, round 1** (`// NECROFEATURES`, report `protocol-analysis/necromancy-features-2026-10-02.md`):
- Occultist's ring: Infliction (`Native950NecromancyRings`).
- Zorgoth's soul ring: Soul Spring (same class).
- Slayer Spirit for Necromancy: the spectral lens and ensouled lens (worn), and an ensouled lens attached to slayer
  helmets (account flag) (`Native950SlayerHelmet`).
- Warpbane on ruinous weapons (`Native950Warpbane`).
- The Occultist's hex and blood necklace recipes.

**Necromancy, round 2:**
- Austin's Place, with the ghost impling jar (+25 Well of Souls souls), the ritualist's outfit and the mask add-on
  (`Native950NecromancyAustin`, module 166).
- The blood necklace passive for all blood necklaces (`Native950BloodNecklace`).

**Currency pouch** (`// CURRENCYPOUCH`, report `protocol-analysis/currency-pouch-2026-10-02.md`):
- `Native950CurrencyPouch` is built from DB table 66 (78 rows; resources `currency-pouch-950.tsv` plus 94 SHA pins).
- Feature tag 231 holds balances and the 8 favourites, with custody validation.
- Full window 1790: the cells are armed and handle Favourite, Clear and Examine.
- "Check Currency Pouch" is now client-local (popup 1473:12); "View All Currency" opens 1790.
- Convert / Add to currency pouch work.
- Tokkul shops spend backpack first, then the pouch; sale proceeds go to the pouch.
- Owner-backed rows (Dungeoneering tokens, Slayer, Runespan, strands, Brian points) are read only when the window opens,
  so other systems' state is never instantiated early.

**Gate:**
- JUnit: 3,671 tests, 0 failures.
- Full acceptance batch (793 programs, frozen classes, `temp/necro-features/acceptance.py`):
  - Every failure off the known list also fails on the pre-change jar with the same first error.
  - The 7 currency-pouch regressions (Divination save/relog x5, DgFloor, MagicSkills11) were fixed and rerun; 6 now pass.
  - MagicSkills11 Ice Barrage is flaky: it uses LiveRolls, and a 55-damage roll kills the goblin before the freeze.
    Dev passed 2 of 3 reruns.

**Live checks to do:**
- Talk to Austin in Um (needs 68 Necromancy and a ghost impling jar).
- Wear an Occultist's ring.
- Use Convert on Tokkul, then View All Currency to Favourite/Clear, and open the backpack popup.
- Buy at TzHaar-Mej-Roh with Tokkul held only in the pouch.

# BANK + ADMIN COMBINED VERIFICATION (2026-10-01, deployed and running)

After the admin agent finished, the normal project build passed `compileJava`, `compileTestJava`,
`writeRuntimeClasspath`, and `jar`. The bank and admin source changes are both in that build.
Built and deployed engine JARs match SHA-256 `0c254730e0b4d15d3954f28fc1e7f09ba803664f404e2e81f0ec5ea29361f2cb`.
The admin agent had already rebuilt the lobby overrides and started server PID 31748 at 05:37:19 CDT;
the process is running, cache preflight passed, and the local launch configuration returns HTTP 200/revision 950.
Combined verification: 218 focused JUnit tests and all nine acceptance suites pass (bank, GE, admin).
The 90-check bank UI review also passes against the deployed JDK 25 runtime classpath.
Repeat: `tools/Test-950Bank.ps1 -ProjectBuild -IncludeAdmin` (add `-SkipBuild` to reuse current compiled output).
Results: `logs/bank-qol-results.json`, `logs/bank-qol-*.log`, `logs/bank-admin-runtime-bank.log`.
Launch with `Start-950Test.cmd`; open the admin workbench with `;;admin`. Live graphical testing remains.

# BANK DRAG/TABS/QOL (2026-10-01, initial pass; deployment confirmed above)

RS3 Wiki and paired-cache script audit: corrected optimistic drag actors, swaps/inserts/tab drops,
clicked-slot deposits and occupied-cell exchanges; added bank-to-backpack/worn/familiar drags.
Fixed saved-tab reopening and automatic switching, reduced unchanged tab/preset refreshes,
preserved modified item identity and placeholders, and guarded stale/controller-mutated transfers.
No save-format migration. Full detail and remaining retail gaps: `protocol-analysis/bank-quality-2026-10-01.md`.
Repeatable check: `tools/Test-950Bank.ps1` (186 JUnit tests plus seven bank acceptances and GE backend); independent
cache drag audit: `tools/verify_950_bank_drag.py` (19 script pins). Logs: `logs/bank-qol-results.json`.
Verified JAR: `Valthyron952/build-bank-qol/libs/valthyron-952-1.0-UNTRACKED.jar`; runtime JAR and running server unchanged.
Production bank sources built successfully. A later rebuild hit the other agent's incomplete AdminActions
references; final tests passed against the retained JAR plus the corrected metadata-aware acceptance fixture.
The runner now isolates build output. Rebuild combined sources after admin work is ready before deployment.
Live client mouse feel still needs checking. Historical bank UI/mount Python scripts retain old
pre-remap root pins; they are not counted as passing.

# SKILLS11 PASS 2: SAME 11 SKILLS, SECOND WIKI PASS (2026-09-29, synced 08:32, NOT deployed)

This pass used the same setup as pass 1: one coordinator and 11 agents, one skill each. The skills were Magic, Summoning,
Slayer, Hunter, Agility, Construction, Necromancy, Smithing, Herblore, Divination and Prayer.
- Scratch repo `temp/skills11p2/repo`: baseline f15ca7d (= live tree = pass-1 master), merged master 6a75cd4.
- Synced into Valthyron952: 294 files (140 new, 154 modified), 0 drift, byte-verified. Originals are in
  `backups/skills11p2-20260929/`, with ADDED-FILES.txt and CHANGED-FILES.txt.
- The live `Build-Valthyron952.ps1 -Tasks compileJava,compileTestJava` build is OK.
- Gate on 6a75cd4:
  - JUnit OK 3,338 tests (was 3,260).
  - Acceptance 305/349. The 44 failures are all known, with the same first errors as the baseline.
  - `Native950CursePrayerAcceptance` now passes, so it is off the known-failing list.
  - All 22 `Native950<Skill>Skills11[P2]Acceptance` programs pass.
- Save tags: summoning 115, slayer 121-122, hunter 125-126, construction 138, necromancy 142 (tag 141 is now version 2),
  smithing 146-147, herblore 151, divination 157, prayer 160.
- New module: 166 sys:necromancy.
- Reports: `protocol-analysis/skills11p2-pass-2026-09-29.md` and `skills11p2-<skill>-2026-09-29.md`.

What each skill gained:
- Magic: HUD spell targeting (new client opcodes 112 = ground item and 102 = player, derived from the binary), and hexes that
  actually change stats (per-target modifier API). Also Dark Form 20%, Telekinetic Grab, the Lunar Other/Group spells,
  Tele-other, NPC Contact, patch spells, and the Magic cape spellbook switch.
- Summoning: 37 more familiar combat rows and 29 more combat scrolls. Scroll storage up to 500 plus autofire, and scrolls cast on
  objects.
- Slayer: Mandrith fixed. Finishing blows and Quicker killing blows. 153 of 156 families killable, masks, master cape task choice,
  ferocious ring, ring fusing.
- Hunter: implings on wiki loot tables. Teased creatures fight back. The arcane apoterrasaur Big Game Hunter arena, charm sprites
  and the Hunter cape perk.
- Agility: 154 id pins, XP conflicts decided, 72 of 76 shortcuts, the Dorgesh-Kaan course, serenity posts, musicians, clockwork
  and silverhawk.
- Construction: fort amenities route to the skill handlers, and the fort buildings give their benefits. Construction cape and
  master outfit.
- Necromancy: cape spirits and perks, crafted-once gaps closed, Lupe's weekly supplies, Grimoire teleports, the Ungael ritual
  site.
- Smithing: the masterwork chain (glorious bar, 23 project rows), Artisans' Workshop respect and rewards, Blast Furnace extras,
  armour spikes.
- Herblore: all 565 wiki recipes classified, master cape overload batches, weapon poison lifecycle, the Flash Powder Factory.
- Divination: the Memorial to Guthix end to end (engrams, buffs, prestige, strands), and portent damage.
- Prayer: the Fort chapel altar (multi-child altars) and burners, Light/Dark Form, attuned ectoplasmator, Hefin crystals, first
  age outfit.

Coordinator fixes:
- Guthix balance (3) finish reverted to 25 XP. The wiki page's text and the cache both say 25; only its infobox says 50.
- Union merges of the shared hooks.
- A per-line EOL repair across 12 files, left by pedit edits.
- The ProductionThirdPass smelting counter raised to 21.

Follow-ups:
- Deploy and a 950OpenSource refresh, when the user approves.
- Wire the summoning orb and scroll stat drains into the Magic dispatcher and modifier API.
- A Stronghold of Security entrance for the new Slayer families.
- The not-done lists in each report.

# SKILLS11 PASS: 11 SKILLS VS THE RS3 WIKI (2026-09-28, synced 23:07, NOT deployed)

One coordinator plus 11 parallel agents, one skill each: Magic, Summoning, Slayer, Hunter, Agility, Construction,
Necromancy, Smithing, Herblore, Divination and Prayer. These were the skills with the largest remaining wiki gaps; skills
that had a pass in the last three days were left out. Scratch repo `temp/skills11/repo` (baseline 9158f99, merged master
26a7454), synced into Valthyron952: 247 files (147 new, 100 modified; originals in `backups/skills11-20260928/`, list in
ADDED-FILES.txt/CHANGED-FILES.txt). Live `Build-Valthyron952.ps1 -Tasks compileJava` and `compileTestJava` OK.
Gate on 26a7454: JUnit OK 3,260 (was 3,187); acceptance 293/338, with the 45 known failures only (same first errors as
baseline); all 11 new `Native950<Skill>Skills11Acceptance` programs pass. Save tags: magic 110, slayer 120, construction
135-137, necromancy 140-141, smithing 145, herblore 150, divination 155-156; module id 165 (sys:fort-forinthry).
Reports: `protocol-analysis/skills11-pass-2026-09-28.md` (overview) and `skills11-<skill>-2026-09-28.md` (each has a
not-built list and a list of live checks).
- Magic: Ancient + Lunar spellbooks (altars, Spellbook Swap, Ancient combat effects, 29 teleports, Lunar skilling spells),
  time runes in spell costs. `;;nxt spellbook`.
- Summoning: 16 non-combat and 10 combat special moves, passives, 15 forager familiars, BoB restrictions, cape.
- Slayer: monster table refreshed from the wiki (785 rows), 92 combat rows, 82 placements, killable families 94 -> 147/156,
  Rewards Buy/Learn, helmet line, ring of slaying teleports.
- Hunter: tracking, pitfalls, magic boxes, rabbit snaring, 5 rare implings, charming moths, 9/10 jar return.
- Agility: Ape Atoll, Werewolf, Agility Pyramid, Brimhaven arena, 78 shortcut rows, agile set, Toggle Rest.
  `;;nxt apeatoll|werewolf|pyramid|brimhaven`.
- Construction: Fort Forinthry building (43 blueprints), Construction Contracts, plank box, portable sawmill, outfit.
- Necromancy: ritual disturbances, ritual chest/focus storage, crafted-once rule, talent gates, Um troll cave NPCs,
  deathshead moths.
- Smithing (partial): metal bank +4/+5 rows, persistent unfinished item, double bars, equipment, Blast Furnace.
  Artisans' Workshop and masterwork chain not built.
- Herblore: weapon poison as the Poisonous buff, barbarian mixes, NPC decanting, portable well, scroll of cleansing, juju.
- Divination: Hall of Memories, signs of the porter, portents of degradation/death. Divine locations are not built because
  the wiki lists them as removed (16 Mar 2026).
- Prayer: per-prayer tiers/drain audit, Rapid Restore, cleansing crystals, bone necklaces, Dragon Rider amulet, ectoplasmator.
- Merge fixes: the Um cave Enter is back on the existing ObjectTransitions link; DgCosts and World acceptances updated.
- Follow-ups: deploy (jar + restart) and a 950OpenSource refresh when the user approves; the fort chapel altar needs
  multi-child Prayer altar support; engine gaps (portent reflected damage, pitfall creatures fighting back) are listed in the reports.

# CACHE UPGRADE TO OPENRS2 #2721 + DG EXIT FIX (2026-09-28, LIVE 18:43)

Live cache is now OpenRS2 #2721 (build 950.1, 28 Sep 2026: 14 Sep cosmetics, 21 Sep "Deep Clean" UI pass, 28 Sep Havenhythe Part II +
quest Heralds of Crimson). Old cache kept at `cache-2691` (the current code REFUSES it - rollback = restore backups + swap back).
Client binaries unchanged (live manifest CRCs == data/clients/950). Old name dumps kept as `dumps-2691`; `dumps` = 2721.
- Engine: temp/cache2721 (repin 5 commits + DGMAP fix) synced, 386 files, backup `backups/cache2721-20260928/` (incl. old
  target-cache.json). Interface 1477 renumbered (+1 insert at 8 etc.), also 1500, 1181, 1422, 13 (bank PIN keyboard), 1776, fairy ring
  options, seq 24940 removed, map-areas regenerated. Gate on 2721: preflight PASS, JUnit OK 3186, acceptance 282/327 (45 known, 0 new).
- OpenNXT: 5 Kotlin overrides + tools/Verify950.kt remapped/re-pinned (temp/opennxt2721; backup `backups/opennxt-src-pre2721/`).
  Verify950Kt 21/21 PASS on 2721; lobby smoke + headless bootstrap probe PASS. TRAP: the 2721 re-pin agent missed OpenNXT - any
  future cache change must re-pin OpenNXT/src too (Native950InterfaceBootstrap/Ribbon/CacheContent/LobbyPlayer + tools/Verify950.kt).
- DG exit fix: silent relocations (instance evacuate setLocation) now published as PLAYER_INFO teleports (Native950EntityFrames).
- Reports: temp/cache2721/{DIFF-REPORT,REPIN-REPORT}.md, temp/dgmap/REPORT.md. Havenhythe Part II content is in the cache but NOT
  implemented server-side. LIVE checks: bank grid (client builds 1920 slots), lobby 906:171 graphic, Escape now 1477:9.
- 950OpenSource REFRESHED 28 Sep ~20:30 and re-paired to cache 2721 (CACHE.json openrs2Id 2721, 255/12.dat sha f7f5e70c...); release zip Desktop\950OpenSource-2026-09-28.zip; tooling temp/release-update-2026-09-28.

# BOSSES10 + BIG8 PASS 2 + BOSS AV + POH (2026-09-27/28, synced + DEPLOYED 28 Sep 12:38)

One sync from `temp/big8p2/repo` 938dd75..291fc34 into Valthyron952: 566 files (356 new, 210 modified; originals in
`backups/bosses10-big8p2-20260928/`, list in CHANGED-FILES.txt). Deployed (jar + lobby), server/client restarted.
Gate on 291fc34: JUnit OK 3,184; acceptance 280/326 on 8b24bb5 with 45 known + 1 flake fixed; boss suites 27/29 on
291fc34 (Vorago = known "native component pickup"; Heart = load-only flake, 4/4 reruns PASS). Audit xlsx updated 28 Sep.
Reports: `protocol-analysis/bosses10-*-2026-09-27.md`, `big8p2-*-2026-09-28.md`, `boss-av-foundation-2026-09-28.md`.
- 10 modern bosses (Amascut, Mhekarnahz, Hermod, Kerapac, Kezalam, Nakatra, Raksha, Rasial, Zemouregal & Vorkath,
  Zamorak; module ids 143-152) + visuals pass (ids graded CACHE-PROVEN/INFERRED; `;;nxt boss <key>fx` previews) +
  Um/Sanctum pair integration. `;;god` dev command (no LP loss/death, outgoing damage unchanged, session-only).
- Big8 pass 2: retail screens for ports (tutorial, Make-X, Black Market/Trader, Ships, Meg), Arc (shops in chimes,
  reward shop, castaways, Goshima), POF (Animal Info, Farming Guild/requests, mystical trees, storm barn), Invention
  (gizmo/materials/perks screens, Guild machines, devices), Archaeology (relic effects, 27/52 mysteries, collections,
  research team), Dungeoneering (party screens, spellbook, gatestones, 17 puzzle types), D&Ds (tracker, Goebie, Wisps,
  Herby Werby, Effigy, Jadinko, Guthixian Cache), bank (PIN, deposit box, presets, bank healing).
- Boss AV: Telos/Araxxor/Vorago/GWD2 visuals re-wired (same-tick overwrites, teleport-tick mask loss, projectile landing
  ticks, wrong ids); NEW shared retail boss HUD (1181 + per-boss HUDs), BUFF/BAR/SOUND kinds, var fix. Framework fix:
  identity-keyed boss graphic marks (GC-timing refusals).
- POH: stairs, larders, wall furniture, 9 portals, exit ops, build mode (Remove Furniture, room/doorway/staircase edit),
  floor styles, teleport furniture, lecterns, tea. Styles/roof/costume storage not bound.
- Follow-ups: teleport-tick mask loss is worked around per boss (framework fix pending); Clean Up op1 is treated as a
  withdrawal (bank); Heart acceptance flaky under load; 950OpenSource refreshed 28 Sep (see top entry); medium clues WIP.

# BIG8 PASS: 8 FEATURES BY PARALLEL AGENTS (2026-09-27, synced, not deployed)

Scratch repo `temp/big8/repo` (baseline a3f1bcb = live after quickwins; merged master e8f79a0), synced into Valthyron952
(250 files: 158 new, 92 modified; originals in `backups/big8-20260927/`, list in CHANGED-FILES.txt). Live
`Build-Valthyron952.ps1 -Tasks compileJava` OK. JUnit OK 3,002. Acceptance 242/287; all 45 failures fail identically on the
pre-merge baseline (CityPopulation differs only because D&D world events now spawn at startup; it already failed on baseline).
Reports: `protocol-analysis/big8-<feature>-2026-09-27.md` (each has an honest not-built list and live-check list). Plan/log: `temp/big8/STATUS.md`.
- Coordinator: Native950FeatureState envelope 64 -> 128 fields, 96 -> 192 KiB. Save tags: ports 60, arc 65, pof 70, invention 75-76, archaeology 80-84, dnd 90, bankui 100.
- Player-owned ports: cache-driven voyages/ship parts/crew, wiki voyage rules incl. offline returns, buildings, workshop gear, traders, events, interfaces 905/950/916/1276/1373/1379/944, portals (Port Sarim/Menaphos/Prifddinas).
- The Arc: travel (Quartermaster Gully, map 1776, teletabs, journal, Kai-Undri glider, tortle portals), 254 NPCs, chimes/taijitu, merchants, Rosie, Boni shop, fishing/tortle trapping/crablets/springs, contracts, Uncharted Isles, kami, berry planter.
- Player-owned farms: Manor Farm pens/animals/breeding/traits/troughs/selling/market/tutorial, drops, disease, farmhands, beehives, manure; Ranch Out of Time. Menus in place of the retail screens.
- Invention: gizmo perks from the 950 cache perk tables (wiki calculator), ancient gizmos, ~25 combat perk effects + gathering perks, 12,419-row disassembly table, augmented disassembly, siphons, ancient blueprints.
- Archaeology: collections, qualifications, guild shop, soil box, buffs/outfits, relics (Inspire/Endurance/Pouch Protector effects), research, time sprites, tetracompass, Moonrise dig site, dig-site travel, materials cart. Mysteries not built.
- Dungeoneering: procedural floor generator (Native950DgLayout) over the cache room catalogue, doors/keys/guardian/skill doors, parties with shared boss chamber, challenge rooms, resource rooms, 531 more monster versions, WINterface breakdown.
- D&Ds: core resets + Shooting Star, Evil Tree, Penguin Hide and Seek, God Statues, Big Chinchompa, Giant Oyster, Goblin Raids, Troll Invasion, Runesphere (+ existing Demon Flash Mobs). Not built list in report.
- Bank UI: tab child off-by-one fixed, Withdraw-Placeholder, Wear, worn view, BoB deposits, coin pouch, auto tab switch, reorder/reset, use-item-on-booth deposit, capacity 720 (wiki).
- Needs LIVE checks: port HUD/screens placement, bank tab drags, POF/Arc menus, generated Dungeoneering floors in the client.

# QUICKWINS PASS: 6 OF 8 AUDIT QUICK WINS (2026-09-27, not deployed)

Scratch repo `temp/quickwins/repo` (baseline 161601a), merged master synced into Valthyron952 (36 files; originals in
`backups/quickwins-20260927/`, list in CHANGED-FILES.txt). JUnit OK 2,958. Plan/log: `temp/quickwins/STATUS.md`.
- Slayer Learn unlocks + drop cleaners: bonecrusher/herbicide/seedicide effects (wiki table, tag 48), 500-pt belt unlocks, belt gear.
- Task management per wiki (no free/ticket skip exists in RS3): list slots = QP/50 (max 8), free unblock/unprefer, extend-repeat rule (tag 49).
- Powerbursts: native Drink, shared 2-min cooldown (debuff 920), all six effects.
- Gnome gliders: 8 stops, ungated (standing rule), pilots 17126/6563 placed.
- Area loot: loot window 1622 / inv 773, 15x15 grid, value order, Loot all.
- Bank tabs: 14 tabs (tag 50), drag to Add tab/tab/All items, swap, Delete tab, size/view varbits.
- NOT done: Travelling Merchant (wiki: removed 16 Mar 2026). Medium clues: WIP on branch q/mediumclues (045b244), compiles, untested, NOT synced.
- Needs live client checks: area-loot slot clicks, bank tab child numbering and drags, toolbelt gear button.
Pre-existing acceptance failures confirmed identical on master: Abilities, AbilityBar, FamiliarCombat, LifeSigns, OffensiveAbilities, CityPopulation, World.

# CRAFTING RS3-WIKI PASS (2026-09-26, not deployed)

Scratch repo `temp/crafting/repo` (baseline 7f0a1e1), synced into Valthyron952 (40 files; originals in `backups/crafting-20260926/`).
Live compileJava OK; JUnit OK 2,958; new Native950CraftingWikiPassAcceptance PASS (10,179 checks); Crafting rows 443 -> 725.
Fixes: record-own XP (stone cutting), extra fine sand 10%/kg, clay ring, Cooking/Farming urns filled 5x too slowly, legacy gem
rows bypassed the crush roll. Added: ~260 rows, urns for 8 more skills + exquisite urns, Tailoring, Crafting cape perks, guild doors,
glass machine, Clockmaker's bench, Jalarast, portable crafter, Immense Heat. Report: `protocol-analysis/crafting-wiki-pass-2026-09-26.md`.

# FARMING RS3-WIKI PASS (2026-09-26, not deployed)

Done in scratch repo `temp/farming/repo` (baseline 4d74789 = live tree, branch q/farming tip 54a6920), synced into
Valthyron952 (27 files: 4 new, 23 modified; originals in `backups/farming-20260926/`, list in CHANGED-FILES.txt). Live
`Build-Valthyron952.ps1 -Tasks compileJava` OK. JUnit OK 2,785 (= baseline); acceptance 195/219, every failure already
failing in the previous merged gate. New `Native950FarmingWikiPassAcceptance` PASS (605 checks); fourth-pass PASS (100 crops, 74 patches).
- Fixed: disease no longer kills (7 Nov 2022 rule), can strike on the last window; harvest lives roll per harvest (save
  flag bit 21, old saves keep their count) with crop/master outfit save; secateurs/amulet/ring additive (2025 update),
  ring +3 invisible levels; no harvest XP under the level; seedling XP 1.2; starbloom flower-harvester; willow branches.
- Added: 8 crops of the 120 update; 15 special patches (spirit trees with network travel, elder, money, crystal, evil
  turnip, Taverley potato, Wilderness limpwurt, Trollheim herbs, Herblore Habitat vines); weeds regrow; farmed trees
  chopped for logs, stumps dug for roots; growth potions, ultra-growth, patch bombs; noted/multi-item payments and the
  gardeners' Pay (incl. 200-coin tree removal); Native950FarmingBoosts (outfits, Falador shield, urns, juju, familiars,
  modified hat); Farming capes in the skillcape catalogue (56 capes / 59 pins) with the harvest-all and supercompost perks.
- Save: SkillProgress plot flag mask widened to 0x7FFFFF (bits 21-22), no layout change.
Reports: `protocol-analysis/farming-wiki-pass-2026-09-26.md` (+ `farming-wiki-audit-2026-09-26.md`).

# FIREMAKING + COOKING RS3-WIKI PASS (2026-09-26, not deployed)

Done in scratch repo `temp/fmcook/repo` (baseline d8e5964 = live tree; merged master 445159b), synced into Valthyron952
(42 files: 11 new, 31 modified; originals in `backups/fmcook-20260926/`, list in CHANGED-FILES.txt). Live
`Build-Valthyron952.ps1 -Tasks compileJava` OK. Gate on merged master: JUnit OK 2,785 (baseline 2,773); acceptance
194/218, every failure already failing at baseline (baseline 193/218; QDemonSlayer flaky). ProductionThirdPass counter
fixed (340 -> 364 recipes) but the program still stops at a pre-existing Construction nails assertion.
- Firemaking: fixes (cursed magic 75, blisterwood 303.5, acadia bonfire 180, incense cut 5 ticks, army axe carried);
  measured line 4 / bonfire 6 ticks (already right). Added Native950FiremakingBoosts (brawling glove charges on the item,
  crystal tinderbox, Brooch, firelighter Strike buff, reborn phoenix), full fire-spirit table with bank-first delivery
  and per-log clues, Firemaking cape family (skillcape catalogue 48 capes / 51 pins), buff-bar entries for the bonfire
  and firelighter buffs, portable brazier, protean logs, tinderbox Light on candles/torches/lanterns.
- Cooking: wiki over cache XP (beltfish 180 range/165 fire, sea turtle 211.3, oomlie wrap 36.5, bird meat 20, chilli
  con carne 0), published burn charts (chicken, nettle tea, chompy; shrimps/bread/stew from a Jagex-sourced wiki user
  sandbox - flagged), per-recipe prep ticks, Lumbridge Castle range gated on Cook's Assistant, stew/fishcake range-only.
  +30 cook rows (bacon, dinosaur meats, big fish, turkey...), +24 prep recipes (spit skewering, tea cups, god wines),
  Native950CookingBoosts (Sous chef outfit, modified toque, portable range, cooking urns with fill in item charges).
Reports: `protocol-analysis/{firemaking,cooking}-wiki-pass-2026-09-26.md` (+ `*-wiki-audit-2026-09-26.md`).

# THIEVING RS3-WIKI REVIEW (2026-09-26, not deployed)

Levels/XP/stuns/respawns for all targets, stalls and chests already matched the current wiki. Loot was the gap: all 26
chests, 7 stalls and 33 pickpocket targets now use their rendered wiki drop tables (new loot modes: independent
pre-roll `t:n/d`, bundled `+`; pins 498 items). Fixed: exoskeleton ids (31766-31769 are not wearable; now 31814-31821),
Ring of Vitur on safes/knock-outs. Added `Native950ThievingBoosts`: Magpie +3%, wiki stun-dodge chain (exoskeleton,
camouflage, featherfingered necklace with charges, shock absorber; dodges keep auto-pickpocketing), camouflage double
loot, black ibis XP, Thieving cape auto-noting (8 capes; catalogue now 40 capes / 43 pins). Report:
`protocol-analysis/thieving-wiki-pass-2026-09-26.md`; backup `backups/thieving-20260926/`. Verification: thieving
acceptance PASS (new wikiPass stage), skillcape acceptance PASS, JUnit green, 35 related acceptances with only baseline
failures (DeathLedger, FamiliarCombat, LifeSigns).

# DIVINATION RS3-WIKI REVIEW (2026-09-26, not deployed)

Harvest/conversion XP, energy bands, crit milestones, springs, chronicles and boons all match the current wiki. Added
`Native950DivinationBoosts`: the Memory Overflow buff (+10% crit, +1 energy, +5% conversion XP, 10 min, players near the
rift), Divination cape +30 s per spring (8 variants added to the skillcape catalogue, now 32 capes / 35 pins),
divination/elder outfit crit and chronicle procs plus elder 5x energy, Diviner's outfit XP. Report:
`protocol-analysis/divination-wiki-pass-2026-09-26.md`; backup `backups/divination-20260926/`. Verification: divination
acceptance PASS (new boosts stage), JUnit green, 18 related acceptances with only the baseline LifeSigns failure.

# HUNTER RS3-WIKI REVIEW (2026-09-26, not deployed)

Every native creature, butterfly and impling row matches the wiki's level/XP; trap-by-level table matches. Fixed: trap
allowance now shared across snares/boxes/nets. Added `Native950HunterBoosts`: Ring of Vitur +5%, trapper outfits +5% /
volcanic +7% with 10% double loot and +1 trap, Hunter's outfit 6% XP (trapper pieces count) and enhanced yaktwee
stick +2%, on traps, falconry, netting and barehanded catching. Full technique status (tracking, pitfall, rabbit
snaring, magic boxes etc. missing; Havenhythe content absent from this cache) in
`protocol-analysis/hunter-wiki-pass-2026-09-26.md`; backup `backups/hunter-20260926/`. Verification: trap acceptance
PASS (shared-limit + boosts stages), JUnit green, 21 related acceptances with only the baseline FamiliarCombat failure.

# FISHING RS3-WIKI PASS (2026-09-26, not deployed)

All 45 native catch rows match Module:Fishing chance calculator/data (lava eel keeps the item page's 60 XP); tool
multipliers and the cape perk were already present. Added `Native950FishingBoosts`: shark-family outfits x1.05 / fury
x1.07 (+10% extra fish, 50-60% bait save), granite crab/ibis/granite lobster multipliers and invisible levels, Ring of
Whispers +3 invisible levels, fishing outfit XP (5%, inherited by shark outfits). Report:
`protocol-analysis/fishing-wiki-pass-2026-09-26.md`; backup `backups/fishing-20260926/`. Verification: fishing
acceptance PASS (new boosts stage), JUnit green, 18 related acceptances with only the baseline FamiliarCombat failure.

# MINING RS3-WIKI PASS (2026-09-26, not deployed)

Re-verified the fourth-pass Mining against the current wiki (page unchanged since 13 Sep except a heading): core rock
stats, XP multipliers/formula, critical chance and bonus table, damage equation and rockertunity rules all match. Added
`Native950MiningBoosts` (golden mining suit XP, Varrock armour double-ore tiers, magic golem outfit and Tagga's
corehammer crits, Ring of Whispers +3 damage, +1 rockertunity from golem/Brooch of the Gods, glory/insignia geode chance,
luck rings' metamorphic geode chance). Report: `protocol-analysis/mining-wiki-pass-2026-09-26.md`; backup
`backups/mining-20260926/`. Verification: Mining acceptance PASS (new boosts stage with a real +6% swing), JUnit green,
24 related acceptance programs 24/24.

# FLETCHING RS3-WIKI PASS (2026-09-25 night, not deployed)

All 242 admitted Fletching recipes matched the wiki's structured recipe data (Bucket `recipe`); fixed 5 XP values via a
new optional XP column (ogre arrow shaft 6.4, mithril brutal 45.6, elder shaft 20, orikalkum crossbows 43), added 6
ungated records (enhanced grappling hook, Sana's fyrtorch, Pernix's quiver, fungal bowstring, Bow of the Last Guardian,
Enchantment of dispelling), enforced The Knight's Sword on blurite (gate 61/8, quest now native), added the crystal knife
(knife alias, 5% double shafts, 5% strung bows, 56 charges -> tool seed, charges in spare saved bits) and the Fletching
cape perk (0.75% extra ammunition bundle; 8 cape variants pinned). Report:
`protocol-analysis/fletching-wiki-pass-2026-09-25.md`; backup `backups/fletching-20260925/`.
Verification: Fletching acceptance PASS (248 rows + new wikiPass stage), JUnit green, full batch 203/218 with only the
15 baseline failures.

# XP RATE NOW 1x FOR NATIVE PLAY (2026-09-25 night, not deployed)

User decision: the server awards exact RS3 wiki XP. `Skills.applyExperienceRate` returns the raw award for native players
(removed the flat 3.5x non-combat / 7x combat multiplier and the Invention /5, which had left Invention at 0.7x wiki).
Game-mode rates were already 1. Legacy 910 path unchanged. Tests updated to 1x: JUnit CombatExperience/Firemaking;
acceptances Canoes, MeleeFourthPass, PrayerFourthPass, QJunglePotion, Ranged, RestlessGhost. JUnit 2,773 / 0 failures;
full acceptance batch 218 programs, only the known baseline failures. Existing saves keep the XP they already earned.

# WOODCUTTING RS3-WIKI PASS (2026-09-25 night, not deployed)

Audit of native Woodcutting against the current wiki; core formula, tree data, respawns, hatchet power (cache already has
the 13 Apr 2026 aura fold-in) and nest split already matched. Fixed: normal tree respawn 59-98 ticks, hollow bark XP
82.5+275, inferno adze burn gated on 92 Firemaking. Added (`Native950WoodcuttingBoosts`): sentinel/Ring of Whispers/
fyrtorch success multipliers + Beaver invisible levels (wiki Buffs formula), lumberjack outfit XP, Seer's headband and
fyrtorch extra logs, maple +10 XP, nest boosts (sentinel, Brooch of the Gods). Report:
`protocol-analysis/woodcutting-wiki-pass-2026-09-25.md`; backup `backups/woodcutting-20260925/`.
Verification: Native950WoodcuttingAcceptance PASS (new boosts stage with a real chop), JUnit 2,773 / 0 failures,
27 related acceptances with only the 2 baseline failures.

# BOSSES: KING BLACK DRAGON PORTED NATIVELY (2026-09-25 evening, not deployed)

The KBD (npc 50) now fights on the native 950 server in its public lair. New `Native950KingBlackDragon` (encounter
script, dragonfire tiers, freeze/shock/poison, artefacts 77834/1816/1817, Lava Maze boulder 101305, Wilderness +10%
bonus); `BOSSES KBD` hooks in `Native950MeleeCombat` (stationary, breath reach, scripted hit path `scriptedNpcHit`,
landing tick), `Native950Interactions` (2 lines), `Native950NpcCombatCatalog` (presentation fallback); native combat row +
pin for npc 50 (`npccombat-rows-950.tsv`, `npccombat-950.properties`); spawn moved to the cache home 2269,4697
(`data/npcs/spawns.json`). Backup: `backups/kbd-20260925/`. Details, sources and limits: `temp/bosses/reports/kbd.md`.

Verification: `Native950KingBlackDragonAcceptance` 61 checks PASS (real cache, real public lair, encrypted inputs incl. an
Edgeville artefact click). JUnit 2,769 tests / 292 suites, 0 failures. Full acceptance batch: 203/218 pass; the 15 failures
are all in the 22-name baseline (temp/bosses/out/baseline-failures.txt). Native950CombatDataAcceptance broke from the Tier 1
Slayer-row fix (26559 now Slayer 90); a separate session fixed its fixture.

Limits: single attacker at a time (engine is one target per NPC), no private instance (options 3-5 refuse honestly), NPC
view distance means the dragon appears after one step north of the arrival tile; approximated values listed in the report.
The boss framework on b/contracts and the other AI's uncommitted edits in temp/bosses/wt/contracts were NOT touched.

# TIER 1 WIRING/DATA PASS (2026-09-25, not deployed): ALL SAFE ITEMS IMPLEMENTED, 4 BLOCKED BY ABSENT SYSTEMS

Implemented in Valthyron952 (backup `backups\tier1-20260925`, 12 files): the Death's office Boss collection
log object 109558 now claims option 1 inside the owner's office and opens the native Beasts browser
(`Native950Navigation.openBossCollection`, `Native950DeathsOffice.acceptsCollectionLog`,
`Native950Interactions.skillOption`/`processSkillApproach`); `Native950DialogueClaims` History/Favourites
now route through `Native950GrandExchangeUi` instead of the stale "GE not available" refusals (the banker
Collect route was already wired at `Native950Interactions:2879`); 11 verified Slayer XP rows fixed
(8 Anachronia dinosaurs/vile blooms + 3 Rex Matriarchs, wiki-infobox values, `slayer-monsters-950.tsv`);
boss KC aliases added for Dagannoth Prime/Supreme (2881/2882), the other five Barrows brothers
(2025/2027-2030) and Legiones Secundus..Sextus (17150-17154) via `alias.<npc>=<structure>` keys and
`Native950BossRecords.npc()` with a verify-time target check; the 11749 crystal chime variant added to
the toolbelt; Slayer helmet and full slayer helmet hand-authored production recipes added with nine
independently recomputed SHA-256 item pins; Slayer VIP ticket two-choice offer added to
`Native950Slayer.ticketOffers`/`assign(Player,Assignment)` and `Native950SlayerDialogue` (backpack-only
consume; default/close spends nothing).

Explicitly NOT done, with reasons: restoration portents were already wired (`Native950DefensiveEffects:34`
calls `Native950Portents.afterHit` - no change needed). Boss pets/titles blocked: `Native950SkillingPets.verified`
requires "<name> pet" + Inspect, the boss pet catalog rows are follower=0 and keyed by struct, and no
boss->title struct mapping exists in the repo - no honest mapping to implement. Deep Sea high-level fish
blocked: the hub has no world coordinates, spot pins or animation ids, so catch rows alone would be
unreachable. Oresome ore-box 140/150 blocked: it is an achievement bonus and the achievement backend
(roadmap #17) does not exist; the project already rejected a level-gated fake. Slayer category remap
(137/138/181-183) deferred to the Tier 2 combat-row work: all those families are still refused as
"encounter script required"/"no native combat row", so remapping alone changes no assignment and risks
the Gemstone credit. Mandrith is already placed at his retail deep-Wilderness tile 3051,3953; the two
stale generated Edgeville rows were left to their generator.

Verification: `compileJava` OK; full JUnit 2,762 tests / 291 suites / 0 failures / 0 errors / 2 skipped
(exact baseline); acceptances passed against the paired cache: `Native950DeathsOfficeAcceptance` (25
checks), `Native950ToolbeltAcceptance` (60 checks), `Native950SlayerAcceptance` (wiki XP + credit path).
`Native950BeastsAcceptance` fails as one of the 22 known baseline failures (temp/bosses/out/baseline-failures.txt),
not a regression from the alias change. No server was started and nothing was deployed.

BOSSES PASS (PARKED 2026-09-25, safe state, C0 contracts 2/3 built on b/contracts): read HANDOFF-BOSSES-2026-09-24.md first.
Goal: port every boss in the old 910 source to native 950, RS3 wiki = gold standard. Survey done (temp/bosses/understand: 34 port /
8 defer / 49 exclude), foundation design drafted + reviewed (temp/bosses/design), 33/34 dossiers (temp/bosses/dossiers). Paused because
the first account hit 93% usage; resume with temp/bosses/workflows/design-dossiers-resume.js. Valthyron952 NOT changed; nothing deployed.

---

QUESTS100 FOUNDATION + WAVE 1 (2026-09-23 night): read HANDOFF-QUESTS100-W1-2026-09-23.md and LIVE-TEST-QUESTS-W1.md first.
Quest module foundation (self-contained Native950Q<Name> modules, isolated hooks, shared-NPC chooser, helpers, save capacity 512 rows /
31-bit flags via one-way layout 7) plus 12 wiki quests (Pirate's Treasure, Imp Catcher, Knight's Sword, Demon Slayer, Shield of Arrav,
Death Plateau, Priest in Peril, Dragon Slayer, Wolf Whistle, Let Them Eat Pie, Plague City, Jungle Potion), each adversarially verified.
Gradle 2,759 tests / 0 failures; acceptance zero new failures (22 pre-existing); preflight PASS incl. module verification.
Deployed jar F4377B11...; server PID 24644, client PID 27652. Backup: backups/quests100-w1-predeploy-20260923-224953.
Work state: temp/quests100 (scratch repo master cc816eb, STATUS.md). User paused further waves to play-test. 950OpenSource unchanged.

---

MODERN HOUSING CHECKPOINT (2026-09-23): read HANDOFF-HOUSING-2026-09-23.md and HOUSING-950.md first.
Implemented the July2026 rework from current Wiki/cache: tutorial, native build/catalogue/construction/storage,12 room shapes,608 furniture definitions, persistent layouts/custody/preferences, private visits and five-owner Homesteads, verified facility services, paid/free House Teleport across main/popout/actionbar.
Final combined Gradle:2678 tests,0 failures,0 errors,2 skipped,275 suites. Cache UI423 pins; UI175, Community34, Scene1450, Region object layers48 checks; other results in detailed handoff. Counts overlap.
Final runtime SHA256:B0802C7919E19DF8FB1B3E47E217F0FCF3B63C45C0BA33F8617A6DE419D33059. Engine and lobby overrides deployed; startup preflight PASS.
Live disposable h: native chair placement/Move, room placement/doorway lesson/tutorial rewards, restored room floors and Window, free House Teleport, immediate House/Portal choice both directions, rejected overlapping placement without walking. Early tutorial stages separately checked on z. Not a complete single-character or multiplayer manual walkthrough.
Server PID5248 running. Disposable h closed cleanly; Vulkan client PID20240 reopened for user login. Use logs/*.pid.json for actual process ownership.
Backups: backups/housing-before-20260923-063019, backups/housing-final-20260923-073311, backups/housing-tested-20260923-080632. Back up/restore complete players tree, including homesteads registry and economy ledgers, with server stopped.
x unchanged (SHA256 C6248F8E967FC0AE7B8F675DFB29A70BA150459F0999F3CD177EE7B22D969A51). 950OpenSource unchanged.
Known limits: grass tufts through floors, unverified cosmetic themes, specialist furniture services, some achievement-gated destinations, owner-only cauldron/burner changes, approximated burner duration/proximity, remaining upper-floor and multiplayer live QA.608 definitions does not mean608 fully implemented services.
Start normally at Alfred by Rimmington portal; ;;tele 2952 3228 is a diagnostic shortcut. Do not replace with legacy910 House mechanics.

---

COMBAT ABILITIES CHECKPOINT (2026-09-23): read HANDOFF-ABILITIES-2026-09-23.md and ABILITIES-950.md first.
All 80 paired-cache combat rows across Melee/Ranged/Magic/Necromancy are registered and implemented for PvM, including greater/recast variants, four conjures, talents and persistent unlocks.
Full JUnit: 2633 tests, 0 failures, 0 errors, 2 skipped. Cache acceptances: Melee2213, Ranged/Magic291, Necromancy155 checks; retained action-bar regression17794 checks.
Live disposable z/z check: World 1 loads and all four Powers books populate. x unchanged. Client closed cleanly before final restart.
Final runtime SHA256: 12E5C39AD4266D5C4021926C98E237F06DDF1DD4DBB0ACADE610189A1A9ED723. Current process identities are in logs/*.pid.json.
Predeployment complete players/settings/prior-runtime backup: backups/abilities-predeploy-20260923-061015. Original source/runtime: backups/ability-expansion-20260923-053256.
Read documented fidelity limits: no full PvP, all specialist perks/VFX or shield-requiring Defence abilities. Bone Shield's shared tier/payment API is ready for those consumers.
950OpenSource remains unchanged.

---

GRAND EXCHANGE COMPLETE CHECKPOINT (2026-09-23): read HANDOFF-GRAND-EXCHANGE-2026-09-23.md first.
User-approved save/escrow code is integrated and deployed. Auto-fill is enabled in server-settings.properties.
Final engine SHA256: 1318B7EB00088F2369FAC9EB5C002F95C2CE4CA10A6315B7FC62F05B7B90E169.
Server PID 9064; Vulkan client PID 22664 reopened for user login. Live buy/refund/sell/net-tax/collection/history/favourite and restart/detail-cancel checks passed.
All eight overview Abort routes are fixed and encrypted-input tested. Native multi-item tax-estimate rounding remains a documented display limitation; actual claims are exact.
Full activation suite: 2574 passed/2 skipped; final focused suite:40 passed; economic UI78 checks/176 inputs; cache688 pins; startup preflight PASS.
Original backup: backups/grand-exchange-activation-20260923-045643. Final complete save/prior-runtime snapshot: backups/grand-exchange-final-20260923-052123.
Main account x unchanged; only disposable z used. Back up all player/ledger files together with server stopped.

---

ROUND 8 - RIBBON UI PASS (2026-09-22): read HANDOFF-RIBBONS-2026-09-22.md and RIBBON-MENUS-950.md first.
Current-cache Customizations/Powers pop-outs, Beasts collections and selected-boss achievements/tracker,
Community chat pop-outs/Friends Chat/durable clans/session groups, RuneMetrics and saved Notes are integrated.
Real Vulkan-client checks include cosmetic catalog/preview, small ability windows, collections and tracker,
clan roster/chat, Notes add/edit/colour/relogin, group online/ready/1000-LP bar, Metrics Add/Hide and Calendar.
Combined build: 2,528 tests, 0 failures, 0 errors, 2 skipped (258 suites); paired-cache preflight PASS.
Deployed jar SHA256: 3FFB7DD415355730A96EA53B2B0DAC87B55478ABB65151569DF801919BCEDCC0.
Server PID 14104 remains running; test account z logged out; client PID 22708 reopened for user login.
Important: exact native display identities must match appearance; Notes colour host1477:788/wrapper787;
group member live HP uses separate packet140/-2 in addition to full roster210/-2; Calendar refreshes once
after native onLoad. Do not restore earlier 910 component guesses or capitalize protocol roster identities.
No retail Marketplace/poll/event/matchmaking backend was fabricated. Some achievement/content aliases,
Notes drag sorting and complete saved-layout editing remain outside the implemented surface; details in handoff.

---

ROUND 7a - LIVE-TEST FIXES (2026-09-22 evening): after the user's first round-6 session. Three streams
(reports Valthyron952/reports/r7-{reach,dialogfix,uifix}-2026-09-22.md), each adversarially verified:
NPCs are usable across one counter tile (Varrock West bankers 0/12 -> 10/12 reachable; 54 -> 19 unreachable
bankers world-wide), bank booth Bank/Collect/Load Last Preset, signposts, Hans's veteran capes; one-option
dialogue menus are never sent (client script 3882 has no one-row layout - it drew blank rows and the click
was refused) and Hans has his full wiki menu; the skybox/filter choice now sends ENVIRONMENT_OVERRIDE (sky
texture/skybox, colour remap) - never yet seen drawn by the real client - and, per the wiki, is re-applied at
login only with "apply saved data on login" (varbit 42885), which also prevents a login disconnect loop;
shop title varc and specialist-shop sell refusal. Logs now name every NPC/option click and every dialogue
input. Gates: acceptance 171/171, Gradle 2,468 / 0 failures; deployed jar bfeb5804...; server PID 9564.
Checklist: LIVE-TEST-R7A.md. Scratch master ee7ccdb.

---

ROUND 6 - AUTHENTICITY SURVEY AND ELEVEN STREAMS (2026-09-22): read HANDOFF-TOP50-ROUND6-2026-09-22.md first.
A whole-project survey against the RS3 wiki (SURVEY-AUTHENTICITY-2026-09-22.md, mean 4.4/10) explained the
user's live session (dying to a Lumbridge Man at 10-100 LP): no LP regeneration for native players (an
Accept-Aid gate), Man max hits of 100 LP (wiki 8), Legacy 230% swings beside abilities, and a 910 identity
gate refusing 112 of 239 Lumbridge attackables. Eleven streams fixed those and more: wiki regen/respawn/death
rules (incl. overflow and guide-price fees), the RS3 Basic Attack and hit-chance formulas, 105 wiki creature
rows, wiki drop tables for 1,242 creatures, current-section dialogue and the GE-clerk disconnect, shop free
samples and Convert-id remaps, ladders/stiles/fairy rings/spirit trees, Ernest the Chicken and Gertrude's
Cat, skillcape Boost and portents, skybox/filters. Gates: acceptance 168/168 (first fully green batch),
Gradle 2,442 tests / 0 failures; deployed jar 52304a7c...; escrow codec v4 (a round-5 jar cannot read it -
roll back profiles with the jar). Live test checklist: LIVE-TEST-R6.md. 950OpenSource refresh waits for the
user's live test.

---

ROUND 5 - SECOND LIVE PLAYTEST (2026-09-22): five more defects the user hit in the game. Gate: 236 suites /
2,339 tests / 0 failures / 2 pre-existing skips; acceptance 148 of 153, the five failures all byte-identical to
the pre-pass baseline. Capture kept at temp/top50/live-session-2026-09-22.log.

1. STUCK IN DEATH'S OFFICE (a character trap, so it came first). The office was built with its doors as
scenery and ONE dialogue option as the only exit, so closing the conversation any other way sealed the player
in. The capture shows them clicking the portal 92113 three times and getting "That object action is not
available yet". All three doorways are now real exits, an arrival message names the way out, and dying inside
ejects to Lumbridge.

2. NO ADRENALINE. Reopened properly rather than refused a fourth time: the CACHE carries no gain, but the RS3
wiki publishes the mechanic in prose, and the wiki is this project's source of truth for mechanics. An ordinary
swing IS the 2026 Basic Attack and pays 9% per cast (90 units, varp 679 meter, 3-tick cadence).

3. AUTO-RETALIATE was a ROUTING bug, not a binding one: the capture shows "Interface action 1430:59 option=1"
already reaching the server and falling through every handler, because the cache authors the option mask on
1430:59 itself. Now routed, and the server's value is published back on varp 462 (polarity derived: 0 is ON).

4. ACTION BAR DRAG - the previous three attempts are now PROVEN wrong by disassembly. The client's begin-drag
gate at 0x1401aa780 tests (mask & 0x1C0000) or bit 23, and NEVER reads bit 21; bit 21 is the DROP-TARGET test at
0x1401a4fe9 whose result the opcode-12 writer emits as the packet's target. Round 4 armed the wrong end of the
drag entirely. Rows now carry 0x800002. The verifier still rates the end-to-end fix about one in three, because
the completion half remains partly inferred - if it fails again, disassemble the drop, do not guess.

5. CREATURE ANIMATIONS: +38 ids / +288 placements (352->390 ids, 3,764->4,052 placements). Also closed a false
lead: NPC param 2918 is a weapon-drawn STANCE, not an attack sequence - it matches the declared family's attack
animation zero times across 389 definitions.

MERGE HAZARD WORTH REMEMBERING: r5/adrenaline and r5/abardrag each implemented the basic-attack gain in the same
method. They never textually conflicted, auto-merge kept BOTH (a swing paid 9% twice) and re-bound abardrag's
dangling "else" to the nextOffhand "if" above it. Two clean-looking additions combined into a wrong program;
only running the acceptances caught it.

---

ROUND 4 - THE FIVE DEFECTS THE USER HIT IN LIVE PLAY (2026-09-21): read HANDOFF-TOP50-ROUND4-2026-09-21.md.
Every one was in an area whose acceptance programs ALL PASSED. The user's session capture is committed as
temp/top50/live-session-2026-09-21.log and was worth more than the test suite. Gate: 232 suites / 2,311 tests /
0 failures / 2 pre-existing skips.

1. ACTION BAR - the drag could never BEGIN. The Powers ability rows are dynamic children (1449/1450/1456/1459/
1880 author 12 mask-free components each), so their whole event mask comes from the server's IF_SETEVENTS, and
the server sent mask 2 - option 1, no drag bit. Same shape as the prayer-row defect in live test 2. All five
surfaces now send 0x200002 (option 1 + bit 21); bit 21 is corroborated by this engine's own Bank.java and
Inventory.java, which arm draggable slots with exactly 1<<21.

2. DEATH - A DEADLOCK: every death was the first death, for ever. acknowledge() has one caller, Death's own
conversation, reachable only through Death's office, which opened only when the escrow held rows, which the
unacknowledged-warning gate itself prevented. The save was 11 days old so the 72-hour window was NOT the cause.
Fixed with one policy point every lethal path reaches, replacing the single call site inside the melee loop.

3. CREATURE ATTACK ANIMATIONS - the cache publishes them one indirection away. The ParamType table types NPC
param 2816 as a STRUCT and struct params 2914/2917 as ANIMATION, and those are the same attack/block sequences
this server ALREADY reads for player weapons. 432 attackable definitions carry the chain, 46 placed; 16
wiki-corroborated rows ship. The long-standing -1 was a sourcing gap, not an absence.

4. PROJECTILES - the six ids shipped in round 3 were nearly all UNPLACED. Of 135 placed ranged/magic ids over
1,366 placements, exactly ONE id with 7 placements had a projectile, underground. The user could not have met
one. The row schema now takes a caster's projectile from a named SPELL STRUCT with its impact graphic; nine new
ids ship, including the four elemental wizards northwest of Port Sarim.

5. DROPPED UI WRITES - every "Dropped" line in the capture is UI the player was meant to see. Interface 1448
bound from the cache's own authored name (enum 7716 key 1001 -> struct 21301, param reads "Management
Windows"); a round-1 claim corrected, there are FIVE window columns, not four.

METHOD NOTE: a passing acceptance was explicitly NOT accepted as proof this round. Each report states what the
client must send or draw, and ends with live steps written to distinguish fixed from broken in one attempt.
Two sets were rewritten by verifiers because the originals would have misled.

STILL UNKNOWN: Death's office is the first dynamic-region consumer and no instanced region has ever been seen
rendered by the real client.

---

ROUND 3 - THE LOGIN DEFECT, PROJECTILES AND DYNAMIC REGIONS (2026-09-21): read
HANDOFF-TOP50-ROUND3-2026-09-21.md first. Ten streams, 552 claims checked by adversarial verifiers, 63 refuted.
Gradle gate 229 suites / 2,283 tests / 0 failures / 2 pre-existing skips, green on the first attempt.

THE LIVE LOGIN DEFECT was bigger than round 2 reported and it was losing QUEST PROGRESS. On a restored profile
eleven packets left the channel unframed and unciphered - four VARBIT_SMALL and seven VARP_LARGE - all from
Native950QuestRegistry.publish inside the Native950Session constructor: Druidic Ritual, Sheep Shearer, Witch's
Potion, Restless Ghost, Goblin Diplomacy, Vampyre Slayer and the quest-points varp. A RETURNING PLAYER'S
JOURNAL READ "not started" WITH 0 QUEST POINTS while the server held the real stage. Fixed with a bounded
admission buffer installed ahead of the transport: construction-time writes are held, the login frames are
admitted, then the buffer flushes in order. Independently re-measured: 11 unframed at baseline, 0 on the fix,
and the fresh-profile burst is BYTE-IDENTICAL to the pre-fix dump (5,212 bytes, same SHA-256).

PROJECTILES NOW EMIT. Round 2 proved no NPC definition carries a projectile graphic id and refused to guess -
the right measurement of the wrong table. The id is RS3 parameter 2940, on 752 named items and 26 spell
structs and on ZERO NPC definitions. MAP_PROJANIM (opcode 114) has a writer; six creature ids fire three
projectiles, each number corroborated by three independent sources; the projectile is per-row data.

REBUILD_REGION IS DERIVED AND EMITTED (opcode 5, size -2, full field walk from the client binary). Dynamic
map regions work: collision copied from the source squares, one owner, entry/exit/logout/death/teleport/
shutdown with no leaked region, NPC or roster entry. DEATH'S OFFICE (#7) is now a real private instance,
replacing its chatbox stand-in. This also unblocks #19 and #47. Everything ships at rotation 0.

Also: the ability buff bar (284) and debuff bar (291) are bound so cooldowns and buffs display; channelled
abilities and Berserk work; two real overhead-icon defects fixed that only appear in a crowded world; dialogue
conditions compiled 271 -> 1,050+ of 2,563 with a money-pouch defect fixed; two-ended navigation crossings and
seven stranding one-way passages closed; per-item ground-spawn respawn rates from the wiki.

STILL NOT DONE: no live signed-in verification of anything, across all three rounds. An unclean shutdown can
strand a character inside an instance - fix before #19 or #47 build on it. Quest publishers still write to the
raw channel (safe behind the buffer, but unrouted). Auto-attack adrenaline refused a third time; not guessed.

---

ROUND 2 - WORLD NPC RESTORATION AND THE SHOP FACING BUG (2026-09-21): read
HANDOFF-TOP50-ROUND2-2026-09-21.md first. Two live reports from the user were diagnosed and fixed, and the
remaining tier 1-2 work landed (quests deliberately out of scope this round).

THE NPC REGRESSION was NOT caused by the previous pass - the spawn yield is byte-identical on the pre-pass
build. Eleven wiki-derived NPC overlay populations (a bulk loader for 34 areas plus Lumbridge, Varrock,
Falador, Ardougne, Al Kharid, Edgeville, Rellekka, Taverley, Yanille, Havenhythe) each had a working
populateRegion and NO production caller - only tool probes. Their full-takeover rule meanwhile suppressed the
legacy spawns.json rows in the same regions, so the towns were empty from both sides. Now wired through the
new Native950CityPopulations with a HYBRID takeover: a legacy row is refused only when an enabled wiki table
re-places that identity in that region, which restores 595 placements a whole-region rule deleted. Coverage:
13,565 overlay rows, 13,550 placeable, 684 regions, plus 43 new countryside tables (8,373 rows / 2,386 pinned
identities) for the world the town tables never reached. Lumbridge places all 79 of its rows and Varrock all
60, decoded out of the encrypted NPC_INFO frame. Cold table load 32.7 s -> 667 ms (the bulk loader re-read its
pin file once per row). Authored ceiling 2,048 -> 16,383 against a measured corpus of 13,550.

A LATENT SERVER-KILLER was fixed on the way: thirteen owners called addAuthoredNpc with no catch, all from the
region drain, and the world thread's catch(Throwable) CLOSES EVERY LIVE SESSION - one region entered past the
ceiling would have disconnected the whole server instead of skipping one NPC.

THE SHOP FACING BUG: setNextFaceEntity also writes lastFaceEntity, which Entity.processMovement re-aims every
tick for ever, and walking does not close the shop in this engine - so clearing on window close would not have
fixed it. New Native950FaceLock ends the lock on the first step off the tile, on teleport, when the target
leaves the world and at session close. Thirteen other native features held the same never-released lock.

Also in: overhead prayer icons (head-icon mask 0x800 derived from the client binary, 947's 0x1000 refuted) and
the thirteen Necromancy prayers; MAP_PROJANIM derived (opcode 114, 20 bytes) but deliberately left without a
writer because no creature's projectile graphic id is verifiable here; navigation 154 -> 328 passages (and a
real defect where every trapdoor was filtered out because "Trapdoor" contains "door"); ranged and magic
abilities via a style dimension on the ability contract; Stamina/Extreme cooking/Summoning renewal/Harvest/
Charming/Spirit attraction potions; death overflow storage, gravestone tiers, item-protection effects and a
bound grave timer HUD; 353 mute NPC names resolved into 106 new identity-keyed conversations.

Gate: 221 suites, 2,203 tests, 0 failures, 0 errors, 2 pre-existing skips. Save feature tags now 17 quick
prayers, 18 action bar, 19 potion timers, 20 death extras, 21 shop shelves.

WATCH THIS: a likely LIVE bug was found and deliberately not rushed - on a RESTORED profile something writes a
varbit straight to the channel while the session is still being constructed, before the transport is in the
pipeline, so it leaves unframed and unciphered. A new profile never hits it; a returning player's restored
varbits do. Native950NpcSmoke reproduces it. The fix must buffer those writes, not reorder the transport.

---

TIER 1 AND TIER 2 COMPLETE (2026-09-21): read HANDOFF-TOP50-TIER12-2026-09-21.md first. Every tier 1 goal
(#1-5) and tier 2 goal (#6-15) of ROADMAP-TOP50.txt now has its audited remaining work implemented, including
the four disconnected production routes and the two correctness risks ROADMAP-TOP50-AUDIT-2026-09-20.md
identified. Eleven parallel streams in git worktrees under temp/top50, each audited, implemented and then
adversarially verified (526 claims checked, 38 refuted and fixed), merged one at a time and run as a whole.

Highlights: world item spawns are wired into the region drain and the whole natural Cook's Assistant chain
including eggs is proven (#14/#15); the transcript dialogue fallback is wired in two production routes and the
catalogue grew to 1,150 NPCs / 10,227 rows / 445 branching conversations (#6); the suspected modern-monster
max-hit defect was reproduced on the wire (12,200 life points, one-shotting a 99-Constitution player) and fixed
to 1,220 with the unit declared per row source (#11); shops went from 24 merchants in 7 stores to 251 in 191,
with Tokkul and trading sticks (#3); all 104,285 interface components now decode (#2); quick prayers, presets
and the Ancient Curses affect combat (#5); gravestones with retrieval-time degradation and a real typed-item
loss policy (#7); a reusable ability contract with a routed action bar and nine melee abilities (#9);
aggression for native players plus 20 new ranged/magic rows (#10); strict quest saved states plus Goblin
Diplomacy and Vampyre Slayer end to end (#13); 154 validated navigation passages (#1); and 1,023 potion ids
audited value by value against the wiki with timers that survive death and relogin (#4).

Gate: 215 suites, 2,110 tests, 0 failures, 0 errors, 2 pre-existing skips (baseline was 2,011 tests). Official
acceptance batch 129 passed / 6 failed; all six failures were proven identical on the untouched pre-pass build
(logs under temp/top50/out/baseline-logs) and are flagged for a separate turn, not caused here. Deployed jar
SHA-256 137CB729C57842C75E2EC153CC9D56828E22ADFD06C807C7D45CFCE1DF42D501; built and installed match; lobby
rebuilt; server restarted (new PID in logs/server.pid.json, do not trust 17660). Save feature tags allocated:
17 quick-prayer presets, 18 action bar, 19 potion timers. NO live signed-in verification was done this turn.

---

LATEST AUDITED HANDOFF (2026-09-20): read HANDOFF-NEXT-AGENT-2026-09-20.md and ROADMAP-TOP50-AUDIT-2026-09-20.md first. They audit all50 original goals and identify disconnected production routes. No gameplay changes were made by the audit. The server is running; the previous client PID record is stale.

PREVIOUS IMPLEMENTATION RELEASE (2026-09-20, Restless Ghost/Punish/trade/material660 deployed): HANDOFF-TOP50-QUEST-MATERIALS-2026-09-20.md. It records the current tested build, live checks and remaining roadmap scope. The prior HANDOFF-TOP50-SHOPS-LIFE-2026-09-20.md is historical release evidence.

# Live test 7 (18 September 2026): could not log in at all - fixed (unrelated to the exit-menu work)

Reported right after the exit-menu deploy: "it does not login now." The server log named it
exactly: every attempt failed `java.io.IOException: Trailing bytes in saved section 6` from
`Native950SaveStore.decode`, for the one existing character. `Native950SaveStore` has no
per-section fallback, so that alone refused the WHOLE profile.

Root cause predates this session and is unrelated to the exit-menu fix: `Native950MusicPlayer` (a
track-unlock feature, persisted as the LAST block of the version-5 skill-progress section, per its
own now-stale JUnit test) was deleted outright at some point during the fourth skill pass, taking
its decode-side reader with it. `encode()` stopped writing that block; every save made while the
feature still existed - this character's included - still has its bytes sitting at the end of the
section, and nothing told `decode()` to skip them. Confirmed directly against the real save file
(66 leftover bytes; every field the CURRENT decode() still knows how to read consumes exactly
1426 of the section's 1492 bytes) and against `Native950SkillProgress.EMPTY` (round-trips at 0
bytes remaining, unaffected by the fix).

The class's own decode() already had this policy for a BROKEN tail - "a bad version-5 field never
fails the whole profile... only a structurally unreadable tail abandons the remaining fields, and
then the section is drained" - but only reached that drain when a field failed to decode. A
COMPLETE decode that still has bytes left over, because a field it never had to fail on was removed
outright, fell through that policy instead of being covered by it. Now the same drain runs (logged
once) when decode finishes clean with bytes still unread.

Verified against the player's real save file directly (bypassing the live server) before deploying:
load() succeeds, position 3292,3181,0 / money pouch 298 / 1 quest row all intact, 66 bytes discarded
and logged. Master `cf12da5` (`a5a3d0e`); JUnit unaffected by this change (1656 tests, the one
pre-existing `Native950BankUiTest` failure, unchanged); acceptance batch run pending confirmation; deployed and restarted.

---

# Live test 6 (18 September 2026): exit menu opened and closed at once - fixed

Reported: the top-right exit button opens the correct quick-options menu, then it disappears at
once. A live log pinned it exactly: right after "Exit menu queued open," the very next input the
server decoded was `WorldListFetchAction (no handler, counted)`, then immediately "Exit menu queued
close" - no click, nothing else in between.

The quick-options screen's embedded world switcher asks for the world list (client opcode 108) as
part of opening. `sendWorldList` was a no-op, so the client's own screen got no reply, errored out,
and closed itself - telling the server via `CloseModalAction` (client opcode 5, "the client already
closed its own attachments"), which `Native950Interactions.closeModal()` honours unconditionally for
every modal it owns, exit menu included, tearing the just-opened screen down for real.

`Native950Packets.worldList` now encodes the reply (opcode 129, 947 opcode 159, already commented
"live-verified in the lobby" - that proof is OpenNXT's `WorldList.kt`/`WorldListFetchReply.kt`,
which answers this exact client opcode correctly during login; that Kotlin path is not reachable
once `Valthyron952Handoff` gives a connection to the native Java world, so this reimplements the
same wire layout there). One world, one location, one entry - this server has never run more than
one - always sent as a fresh full body. `Native950Interactions` now routes `WorldListFetchAction`
to it instead of letting it fall through to the unhandled-action counter.

`Native950ExitUiAcceptance` gained a check that drives a real session end to end and decodes the
reply with a decoder transcribed independently from the OpenNXT Kotlin reference (not from this
encoder): 236 checks total (was ~200). Master `4b6cc2c` (`74dbc42`); 76/76 acceptances green;
engine deployed and restarted for testing.

**Two pre-existing, unrelated problems found while running the JUnit gate, neither touched by this
fix:** `tests/modern947/Native950ActionRouterTest.java`, `Native950MeleeCombatTest.java` and
`Native950MusicPlayerTest.java` no longer compile against the current `Native950ActionRouter`/
`Native950MeleeCombat`/`Native950SkillProgress` APIs (`legacyObjectOption`, `UNSUPPORTED_OBJECT_OPTION`
and `musicTracks()` are gone; those three production classes were refactored days ago by earlier
fourth-skill-pass commits and these three tests were never updated to match - they are untouched in
the scratch repo since the baseline commit). With those three set aside, one further test fails on
its own: `Native950BankUiTest.resettingUnsupportedModesPreservesSearchAndRealPreferences` expects
varbit list `[45139,45191,45911]` but gets `[45139,45190,45191,45911]`. Both are left exactly as
found - not fixed here - and the acceptance batch (which does not compile the JUnit tree) was
unaffected. Flagged for a separate pass.

---

# Live test 5 (17 September 2026): prayers light up; Lumbridge spawn research

Shop confirmed working live. Prayers: the log showed Powers -> Prayers clicks (1457:16) toggling
Thick Skin on the server with every state write refused as unbound, and prayer-window clicks
(1458:40) reaching no handler. Read from the client's scripts: 12004 hooks each row to varps 3272,
3273, 3275 and 5859; 7083 reads each prayer's active flag from its own varbit on them; 12233 makes a
click's slot the catalogue row. The engine's `VARBIT_SLOTS` matches except normal prayers 3..6
(Unstoppable Force is bit 14, Sharp Eye 12, Charge 15, Mystic Will 13). `Native950PrayerSlots`
now carries each row's state varbit (re-verified in `verify()`), `Prayer.recalculatePrayer` sends the
four varps for native players, the varps are declared in ui-bindings-950.json, and
`Native950Interactions.button` routes 1458. After two clicks the character had no prayer points
(clicks 3+ never recalculated); the Lumbridge church altar restores them.
Master `ece8acc` (`7373f12`); 1,689 JUnit / 76 acceptances (prayer 24 -> 30); restarted for testing.

Lumbridge spawns: research only, nothing applied - see `temp/skills4/npcpass/lumbridge-research/README.md`.
Feasible through the wiki's Bucket API (`coordinates`, `npc_id`, `removal_date`): 195 NPC tiles resolve
to live ids, but pin ids can be stale (identity must come from the infobox), event/quest-instance pins
need curating, and placement belongs on the authored channel `Native950ModernAreas` uses.

---

# Live test 4 (17 September 2026): shop prices, Sell 500/All, dead Sell-tab cell

Reported: the Sell tab listed a glassblowing pipe (value 16) at 4 coins while Info said, and the
shop paid, 8; each sale left a dead cell until a tab switch; Sell 500 and Sell All did nothing.
All three were answered from the client's own scripts, decoded with `tools/verify_950_ui_scripts.py`'s
decoder and the opcode map saved in `protocol-analysis/ui-scripts-950-evidence.json`.

- **Prices.** Script 6077 prints the Sell price: enum 1441's fixed price, else 30% of the value
  rounded down, min 1. Script 2720 prints the Buy price: enum 733's fixed price, else the value, x10
  when item param 7801 is positive. `Native950ShopPrices` reproduces both and `ShopViewer` uses it
  for coin shops (was value / half value). The wiki agrees (Bob's Brilliant Axes: iron hatchet 1,260
  to buy, 37 to sell; steel nails 52). Measured over the 1,633 shipped coin-shop rows: buy prices
  RISE for 31 (iron tools and armour x10, construction nails and packs), no sell price differs from
  the client, and 4 rows still differ on purpose (max cape and hood in both Accomplishment Stores).
- **Options.** 6089/6093 label grid options 2..7 as 1, 5, 10, 50, 500, All in both modes (the white
  candle's option 3 reads 4); there is no X. All six route; buys now log like sells.
- **Dead cell.** 6087 lays the grid out only on a tab switch; 6093 refreshes drawn cells and redraws
  only for an emptied cell with a sprite (the selected one). After every trade the adapter publishes
  the backpack, then runs 6083, the client's no-argument rebuild. Other viewers of the same shop
  are not rebuilt.

Master `8302224` (`3a2122f`); 1,689 JUnit / 76 acceptances (shop 30 -> 38 checks: six scripts pinned
by SHA-256, exact prices, trades through `Native950Interactions` with backpack-before-rebuild frame
order); engine `DA9D8ABD...`; restarted for testing. Prayer clicks still untested live.

---

# Live test 3 (17 September 2026): shop works; Sell tab fixed

Shop confirmed live: opens from right-click Trade and the dialogue, buying takes coins from the
pouch and gives the right amounts, the X closes it. Remaining defect: the Sell tab bought the stock
item in the same slot. The log named the cause - the tabs are 1265:32 (Sell) and 1265:41 (Buy) and
switch the one grid 1265:20; the 910 `shop_buying` flag was never cleared. `Native950ShopUi` now
routes both tabs, and in Sell mode a grid slot is a backpack slot sold through `ShopViewer.sell`
(6a17eca; proceeds go to the pouch). Sell amounts mirror buy (1/5/10/50) and every sale logs.
Master `1c9778e`; 1,689 JUnit / 76 acceptances; engine `DFBE4016...`; restarted for testing.
Prayer clicks were not exercised in that session (no 1457/1458 actions in its log).

---

# Live test 2 (17 September 2026): shop wrapper, prayer click events

Result of the first build: prayer window populated; Bob's shop still invisible; no prayer click
reached the server. Scratch master `40dc61c`, synced; 1,689 JUnit / 76 acceptances green; deployed
engine `FA7EFF38...`, server and client restarted for the next test.

**Shop - real root cause.** The live log showed the server sending the shop screen on the first
Trade, so the replay's wire was right and the screen was attached somewhere invisible. The native
login bootstrap hides every root slot wrapper it does not fill, including the central interface's
(key 1007, wrapper 1477:732), and the 910 path that mounts shops never unhid it. Native950Lodestones
mounts in the same slot with IF_OPENSUB 735 + IF_SETHIDE 732 false, and hides it again on close.
`InterfaceManager.sendInterfaceIn/removeInterfaceIn` now do the same for native players (017c985).
The money-pouch hydration was ruled out: `Native950Interactions.ensureLegacyFields` has built the
pouch for live sessions since the baseline. The earlier removal of the delivered 1266 pane stands.

**Prayers.** No interface action at all on a prayer click means no event mask covers the component
the rows live under. Row events now go to every component of 1457 and 1458; row clicks from the list
trio (15/16/17, 39/40/41) route; every click logs `Prayer list action iface:component option slot`.
The next log names the real component.

---

# Shop and prayer window: measured root causes, fixed, awaiting live test (16 September 2026)

Resumed from the other session (`25af7854`), which ran out of usage right after its six-track
root-cause workflow finished. That workflow's verifiers mostly FAILED to run (usage limit), so its
"nothing survived" result meant "nothing was verified", not "everything was refuted". Its useful
measurements were re-checked here before use. Scratch master `b5b988a` (branches
`fix/shop-prayer-window`: `2493522` shops, `cffeea3` prayers), synced. Gate: **1,689 JUnit tests,
0 failures**; acceptance batch below. Nothing deployed to 950OpenSource - that waits for a live pass.

## Shop

**The regression was 2084fa9's newly delivered pane, not the close hook.** Timeline from the other
transcript: 12:00 UTC the shop opened (buy/sell/X did not work); 12:27 b211587 added click routing,
the X hook and money-pouch hydration; 12:39 d5a7500 reverted the X hook; 12:44 the shop "still" did
not reopen. 19:55 2084fa9 corrected the inventory-slot mount 739 -> 740; 22:15 the shop "does not
work" and the log shows zero clicks inside it.

A headless replay (`ShopReopenProbe`, scratchpad) of Trade / X / Trade / Talk-to / Trade through the
real router under the production allow list decoded every interface packet. The server side is
sound - every reopen re-sends the screen. The only wire change 2084fa9 made to a Trade is
`IF_OPENSUB 1477:740 id=1266 walkable=false`: a NON-walkable modal delivered next to the shop's
walkable 1265 overlay. Before 2084fa9 the same mount named 739, the allow list refused it, and the
shop drew and took buy clicks. (The other session read "Trade #2 emitted two drops and nothing else"
as the screen not being re-sent; the drop log prints each id once, so that reading was an artifact.)

Fix: for native players `sendInventoryInterface`/`closeInventoryInterface` only register the pane
(`registerNativeOpen`/`unregisterNativeOpen`), `containsInventoryInter()` reads the same component,
and the 910 path is unchanged. The X: `Native950ShopUi.closeModal` closes on `CloseModalAction` unless
it lands within 1500 ms of the (re)open (the reverted unconditional hook closed new shops as they
opened); both branches log. Replayed: one IF_OPENSUB per open, early close ignored, X closes with
IF_CLOSESUB 1477:735, reopen after X or Talk-to is a clean open.

**Still open:** selling. The 950 shop sells from a tab inside 1265 (the other session's cache
reading; not click-verified), while `Native950ShopUi` routes 1265:20 as the stock grid and 1266:0 as
the inventory - which is no longer on screen. The live log will show what a sell click sends.
The header stays unnamed (varc policy).

## Prayer window and prayers

All measured from the paired cache:
- **1458 IS the prayer window** (component texts "Prayers", "999/999", "Quick Prayers", "Filter",
  "Activate Quick Prayers"), and **enum 7716 key 4 is the slot named "Prayers"** (struct 21291,
  wrapper 1477:134, attach 1477:136). The Kotlin login bootstrap (`Native950InterfaceBootstrap`)
  mounts only game view, minimap, backpack, equipment and chat and hides slot 4's wrapper - so the
  window was an empty frame. Now mounted from `Native950Interactions.bootstrap`, verified by slot
  name and the 1458 pin. The unlock used to run in the Interactions CONSTRUCTOR, before the transport
  was in the pipeline and before IF_OPENTOP.
- **Mask**: 2 -> the 910 engine's 12845058 for 1457:15 and 1458:39 (superset).
- **Rows != engine numbers.** Enum 6759 (28 rows) inserts Decay/Hand of Judgement (7, 8), Protect
  from Necromancy (16), Sanctity (25), codex prayers (26, 27); enum 6760 (45) inserts seven
  Necromancy curses. The 910 engine's numbers (22/38) were pinned from its own code (buffs, headicons,
  drain table, protect predicates). `Native950PrayerSlots` maps by NAME and re-reads all 73 names.
  Clicks translate (row 15 -> Protect from Melee 13, not Redemption 15) and compensate usePrayer's
  3/4, 5/6 swap; `Prayer.getPrayerMap` translates back so level checks read the right row. 950-only
  prayers and rows past the catalogue are refused. Every click logs row -> name -> engine number.

**Assumption to confirm live:** that a click reports the catalogue row (enum order). The enum is
level-sorted already; ties could be displayed differently. The per-click log settles it.

**Not done:** active prayers are not highlighted. Varps 3272/3275/5859 have no verified 950 meaning;
the struct params that look like per-prayer state varbits (2802) decode inconsistently. Quick
prayers/presets not routed. Drain still quantises to one point per 600 ms tick per prayer.

## Acceptances

Native950PrayerBookAcceptance 10 -> 21 checks; Native950ShopAcceptance 26 -> 27.

---

# Items 11, 12 and 7 implemented (15 September 2026)

Research for these is `protocol-analysis/systems-gap-research-2-950.md`. Gate after all three:
**1,689 JUnit tests, 0 failures; 76 acceptance programs, 0 failed** (up from 75; one new program).
Committed on scratch `master` and synced. **Two of the three briefs were wrong about the cause, and
both corrections are recorded rather than worked around.**

## 11. Combat data for modern monsters — corrected scope, data now complete

The brief names "five Anachronia dinosaur species... PURE MELEE with real published stats... inert
only because they have no row". The nine Anachronia dinosaurs (26430-26438) are **not combat NPCs**:
every one is `{{Infobox NPC}}` with `actions = Examine` and 90,000 life points - Big Game Hunter trap
targets. Giving them melee rows would invent content the wiki contradicts, so this does not.

What is attackable was **measured**: of the 362 distinct ids the modern-area table places, exactly
**three** report an Attack option in the 950 cache, and they are the three the brief lists under item
10. They already had an `INERT_SLAYER` entry in the acceptance:

| npc | id | level | life points | style | max hit | speed |
|---|---|---|---|---|---|---|
| Lampenflora | 26563 | 216 | 25,000 | magic | 1296 | 6 |
| Luminous snaggler | 26566 | 224 | 58,000 | magic | 2300 | 4 |
| Liverworts | 26567 | 228 | 60,000 | ranged | 1368 | 4 |

All RS3 wiki `Infobox Monster` fields. Life points are stored as one tenth, the convention
`Native950MeleeTrainingNpcs.engineHitpoints` states and the sibling Venomous dinosaur row follows.
Animations, graphics and projectile ids are `-1` rather than guessed - the wiki does not publish them
and `MAP_PROJANIM` is unverified anyway.

**They stay inert, and that is now the honest reason.** Adding a correct row moved their refusal from
"missing authored combat row" to the engine gate in `Native950NpcCombatCatalog`, which declines any
non-melee style. The acceptance asserts the new reason and says it is deliberately what fails when
item 10 lifts the gate. **There are no placed, attackable, melee modern-area creatures still missing
a row: item 11's data side is complete, and item 11 and item 10 are one item.**

## 12. Quest registry and requirement enforcement

**Registry.** Dispatch named implementation classes - the journal's `state()` switched on
`Native950CooksAssistant.QUEST_KEY` then three hard-coded legacy keys, and `syncKnownProgress`
repeated the same four-key test. `Native950QuestRegistry` now holds the table; a quest registers a
`Native950Quest` (key, status, start) and every caller asks the registry. Unimplemented quests fall
back to the 910 `QuestManager` where a canonical legacy quest exists - what the journal did by hand
for King's Ransom, Peril of Ice Mountain and Nomad's Requiem. `state()` is one line and gains no
branch per quest.

**Requirements.** The journal already read all three kinds out of the definition to DRAW them -
prerequisite quests (opcode 13), skill levels (14), quest points (15) - and coloured each green or
red. Nothing checked them. `Native950QuestRequirements` is that same evaluation lifted out, so there
is ONE answer: the journal renders from it and the start path refuses from it. Skill checks use
`getLevelForXp`, so a potion does not meet a requirement. Prerequisite state comes from the registry.
Quest points read varp 1297.

Cook's Assistant states no requirements, so the gate changes nothing for it today; it is on the start
path because that is where it belongs and the second quest must not have to remember it. The
acceptance asserts the definition still states none, so a cache change that adds one is caught.

The catalogue needs the paired cache and throws without it, while the JUnit suite is deliberately
cacheless - `definition()` resolves defensively, so a cacheless test keeps an open gate while every
path that has a cache enforces it. **Native950CooksAssistantAcceptance: 223 -> 241 assertions**,
including that a catalogue quest which DOES state skill requirements reports them unmet for a fresh
character and names them in its refusal, so enforcement is proven to evaluate rather than format.

## 7. Death — the cause was a null manager, not a stub

The brief called death "a stub: keeps every item and returns you to Lumbridge". The package is 1,664
lines and `Player.sendDeath` runs the real path, but the symptom was real:

**`LoginManager.init` builds `player.deathItemsManager` for a 910 login. A native 950 player never
runs LoginManager - it runs `hydrateForNative950`, which builds a dozen managers and not that one.**
The field was NULL for every native player, so `sendDeath` threw a `NullPointerException` at
`deathItemsManager.handleDeath()` - inside a `WorldTask`, where it was swallowed. The sequence
stopped after the animation and the "Oh dear, you have died." message, items untouched. Dying looked
like a stub because `handleDeath` was never reached.

`hydrateForNative950` now builds it. With it built, the numbers audit **correct** against the RS3
wiki (`Death (mechanic)`, "Reclaim costs"):

| wiki | code |
|---|---|
| "three most valuable items are free to retrieve" | `keepAmount = 3` |
| "increased to five by active effects (Protect Item..., Hoarding perk)" | `+1` Protect Item, `+1` Hoarding |
| skulled PvP death drops "all... carried items and worn equipment" | `keepAmount = 0` |

Kept items are chosen by the definition's own `getDeathValue`, dearest first. The two gates that make
a fresh character keep everything are also retail and are now asserted rather than mistaken for
missing code: `!heardDeathsWarning` and the **72-hour new-player free-death window**.

`Native950DeathAcceptance`: 8 checks over hydration, both gates, the three keep counts, dearest-first
selection, and that no probe account file survives (handleDeath asks the service provider to save, so
the probe cleans up and asserts the absence).

**Still wrong, and stated rather than quietly left:** degradation runs at DEATH time with a
percentage from the player's total death count (`getDegradePercentageInt`, `totalDeaths/10` clamped
1..10). The wiki model is per-ITEM and per-RETRIEVAL: **10% for level 90 equipment, 20% for lesser**
when taken from a gravestone, and **no degradation at all** when reclaimed from Death. Correcting it
means moving degradation from death time to retrieval time and splitting the two sources - a
structural change, and it needs Death's Office, which is an instance and therefore blocked by
`REBUILD_REGION`.

## Parked

`parked/prayer-access-mask` holds an untested one-constant change (prayer slot mask 2 -> the 910
value 12845058). Not merged, not deployed. The live log showed clicking a prayer produced no
interface action at all, which points at the mask rather than the adapter; the prayer pop-out window
is still unidentified (it is not 1458, and clicking in it produces no action either).

---

## Deployed package refreshed (950OpenSource)

Both passes are now in the deployed package on the Desktop, `950OpenSource`, rebuilt by its own
bundled toolchain. Backup first: `950OpenSource-backup-20260915-185114` (5,635 files, 1.04 GB;
excludes `cache` and the nested `.7z`, matching the previous backups).

28 engine/data/resource files copied (10 new, 18 rewritten) plus 12 research and probe documents
into `protocol-analysis/`. Measured IN the package: **1,689 tests / 0 failures / 165 suites**;
**76 acceptance programs, 0 failed**; `patches/classes` reproduced byte for byte (diffed against the
pre-rebuild copy); 20 protocol checks; 5,145 JS5 payload checks; preflight PASS. Engine jar
`c4b8bc749ff9a63bff33821ac13234150a6fc1f8dadb578a830aea63a71c8de3`; OpenNXT jar unchanged at
`42127c595d44781ed9056a81a3474758addf921e5cc8985d3e9b3d3415e82a49`. Manifest regenerated to 6,088
files; its delta against the previous manifest is exactly this update (26 added, 20 changed, 0
removed). `docs/UPDATE-2026-09-15b.md`, a new `VALIDATION.md` section and a new `PRIVACY-CHECK.md`
section were written.

**Two traps worth knowing before the next refresh.**

1. `excludedGeneratedDirectories` in the manifest are **root-level only**. Excluding those names at
   any depth silently drops 344 files under `Valthyron952/game/com/rs/game/player/client/` (the source
   package is literally named `client`), plus `data/playersaves/logs` and `OpenNXT/data/playersaves`.
   The check that catches it is diffing the new manifest's path set against the previous one: a
   correct refresh removes ZERO paths.
2. The package ships without a cache, so the acceptance batch, the last protocol check and the
   preflight cannot run in place. No junction is needed: `Verify950Kt` resolves `Path.of("cache")`
   against the working directory, so running the same java command from `950RevTest` supplies the
   paired cache, and the acceptance runner just takes the cache path as an argument.

Privacy scan after the refresh returns one text file, the standing `corePoolSize` false positive.
Three copied probe logs had the profile path in their first line and were rewritten to `<project>`;
so did `docs/protocol-verification.txt`, refreshed from this package's own run. A test-written
`Valthyron952/data/playersaves/logs/errors.txt` appeared during the rebuild and was removed.
**Flagged, not fixed:** `950OpenSource9152026.7z` (1 GB) sits inside the package folder and a byte
search finds the profile name inside it. It is excluded from the manifest but should be moved out
before sharing, like the earlier `950OpenSource.7z`.

---

# Five system gaps: all five implemented (15 September 2026, 09:05)

Research report: `protocol-analysis/systems-gap-research-950.md`. Probes under `tools/`:
`NavOptionScan950`, `NavIdCheck950`, `If1Scan950`, `If1DecodeTest950`, `If1AccessorVerify950`,
`If1Tail950`, `IfaceMap950`, `BindingPins950`, `ShopBindingProbe950`. Nothing is deployed and no
server or client was started. Final gate: **1,689 JUnit tests, 0 failures, 0 errors, 2 skipped;
75 acceptance programs, 0 failed** (up from 71; four new programs). Work is committed on scratch
`master` and synced into `Valthyron952`.

**Two premises in the original brief were wrong, and two claims in the FIRST version of this entry
were also wrong. All four corrections are recorded below rather than quietly fixed.**

## 1. IF1 decoder

`IComponentDefinitions.decode` already implemented both layouts (it branches on the format byte in
nine places). The defect was an over-strict guard in the accessor that threw
`IllegalStateException("if1")` for any component whose first byte was not `-1`, rejecting every IF1
component before the decoder saw it: 1,609 of 1,883 populated interfaces, 100,364 of 104,285
components, 85% of the index. Removing it makes `getInterface` return all 1,947 interfaces with no
throw. Also fixed in the same loop: one bad component no longer discards a whole interface, the
shared cache slot is published only after the interface is fully built (a mid-loop throw used to
leave a half-filled array cached and readable as complete), and zero-length files are skipped.

**CORRECTION.** This entry first reported "104,285/104,285 components decoded, decodeFailures()=0".
That counted only exceptions that ESCAPED the accessor. `decode()` wraps its body in
`catch (RuntimeException) {}` and swallowed the rest, so a partial decode looked identical to a
complete one. Measured properly: **93,485 decode fully, 10,800 (10.4%) stop part-way.** A second
claim, that the leftover bytes were a benign fixed trailing block, was also wrong: dumping them
(`tools/If1Tail950.java`) shows real record data including option strings ("Apply", "Get H/S/L"), and
the all-zero 44-byte case is that same structure with empty strings. Since the option block and the
cs2 hooks sit late in the record, a partial component loses exactly the introspection the decoder
exists for. Partial results are still returned (early fields are correct and callers use them) but
now set `decodeIncomplete` and bump `incompleteDecodes()`. **Remaining gap: the late cs2 hook block
on those 10,800 components.**

Related and worth knowing before chasing it: interfaces with ZERO partial decodes (1266, 1462) still
carry no option strings, so for modern interfaces empty `ops` is correct, not a defect - options are
assigned at runtime by the server, which is what `sendInterSetItemsOptionsScript` does.

## 2. IF1 never blocked USING an interface

Every interface the game already ships and drives is IF1: root 1477 (924 components), equipment 1462,
Make-X 1370/1371, forge 37. The server opens interfaces by packet; the client reads the cache. So the
fix did not "open" the prayer book or the shop - it made their component maps readable. Items 3 and 5
were never gated on it.

## 3. Generic object navigation

One fail-closed branch: anything `skillOption` did not claim, except bank option 2, was refused.
`Native950ObjectNavigation` claims doors, gates, staircases and ladders by option NAME (no per-object
table); mechanics stay the 910 `ObjectHandler.handleDoor` and `Player.useStairs`, both of which
already reach the 950 client. A door is told from a chest by its PLACEMENT (wall types 0 and 9).
Claimed last in `skillOption`, so every existing handler keeps priority.
`Native950ObjectNavigationAcceptance`: 11 checks against the real Lumbridge door 12348 at 3207,3217
(`handleDoor` refuses spawned objects, so a spawned stand-in proves nothing). **Not claimed:**
`Enter`/`Exit` (~2,059 objects, destinations not in the cache) and the 359 curated 910 landmark
destinations. Ectofuntus and City of Um need that curated set.

## 4. Potions

`Native950Potions` routes `"Drink"` beside `"Eat"`, delegating the transaction to `Pots.pot`. 394
potion ids admitted. `Native950PotionsAcceptance`: 11 checks. Two wiki corrections it exposed, both
**balance changes to existing characters**:
- The last dose destroyed the container; the wiki's `Vial` page says drinking all doses yields an
  empty vial. Only the potion case changed; flasks are untouched and unverified.
- Basic combat potions used the pre-RS3 `3 + 10%` (+8 at level 50 where retail gives +5). The wiki is
  explicit for all five; `ZAMORAK_BREW` in the same enum already used the correct 8% shape.
  `MAGIC_POTION` was a flat +8. Acceptance pins 50 -> 55.

## 5. Prayers

An adapter, not a binding - the shell already mounts `page.2.6 Prayers`. `Native950PrayerBook`
unlocks `1457:15` and routes clicks to `Prayer.delayUsePrayer`.
**Drain audited and corrected:** the formula already matched the wiki, and the per-prayer base table
was retail (0.4 for protection prayers), but `prayerDrainRateMod` defaulted to **1.50**, stretching
every prayer 50% longer than retail. Now 1.0; the admin lever is kept. **Balance change: prayers
drain a third faster than before.** Both drain sites also divided by `(100 - bonus)` unguarded - at
bonus 100 that is division by zero (Infinity -> `Integer.MAX_VALUE`, prayers never drain) and above
100 it goes negative (drains every tick). Both now use one `drainInterval()` that clamps the divisor
to 1. `Native950PrayerBookAcceptance`: 10 checks, pinning the wiki's worked example (400ms at bonus
0, 500ms at +20) and both clamp cases. Measured: the 910 unlock range 0..50 is a coarse outer bound;
`Prayer`'s `onPrayers` array holds **22** for the normal book.

## 6. Shops

**CORRECTION.** The first version of this entry claimed script 8420 was absent and that shops were
blocked behind the CS2 disassembler. Wrong: that probe addressed index 12 like an item definition
(`id>>>8`, `id&255`) instead of how scripts are stored (group = id, file 0). **8420 is present, 92
bytes.** Shops were never downstream of the disassembler.

Almost everything was already wired - `shops.json` loads at boot, NPC options 1-4 dispatch into the
910 `NPCHandler`, which calls `ShopsDataParser.openShop` at eight-plus sites. The chain died at
`sendInterface(1265)` because the dispatcher resolves through the ALLOW-LIST resolver and nothing
about the shop was declared, so every packet became a counted drop. Declared and SHA-256 pinned:
interfaces 1265/1266, script 8420, varps 299/301/304/305/306, container 139, and the missing central
interface slot (enum 7716 key 1007 -> struct 21304 -> attach `1477:735`, wrapper `1477:732`; the
derivation cross-checks against `Native950ForgeUi` slot 1047 -> 726/724 and `Native950Lodestones`
735/732). `ShopViewer`'s main stock used `ItemSetsKeyGenerator.generateKey()`, a key minted per boot
that can never resolve against the cache, so the grid would have been empty; both paths now use the
real container 139. `Native950ShopAcceptance`: 7 checks, every shop packet resolving.

Two things deliberately NOT done: interface 620 component 25 stays unbound (620 holds 2 components
in this cache, so 25 does not exist); and **client variables stay refused**.
`Native950ActionRouter.IdMapAdapter.varc()` returns -1 for every id without consulting the table, by
documented policy - no varc has a verified 910-to-950 correspondence. A `shop_title` declaration for
varcstr 2360 was added and then REMOVED, because a declaration the adapter ignores is misleading.
**Consequence: the shop opens and trades, but its header is unnamed.** Cosmetic, and recorded.

**Scope warning:** the 131 shipped shop definitions are private-server shops (TEST, PK Point Shop,
Trivia point Exchange, Combat Aura Shop). Only about 16 look retail. Routing them gives a working
shop SYSTEM with a non-retail CATALOGUE; wiki-aligned shops need retail definitions written.

## Still open

- **Rendering is unverified for prayers and shops.** Both are proven at packet and state level only.
  That the client draws them, and that real clicks arrive on the components these adapters expect,
  needs a live signed-in check. This is the one thing that cannot be done headlessly.
- The late cs2 hook block on the 10,800 partially-decoded IF1 components.
- The CS2 disassembler desync on script 6793 - still uninvestigated, but NOT a blocker for shops.
- `Enter`/`Exit` destinations and the 359 curated 910 landmark destinations for navigation.
- The remaining `Pots` formulas and durations beyond the combat potions.
- Shop buy/sell button routing and retail shop definitions.
- `Native950SkillingAcceptance` failed once under full-suite load and passed on re-run and twice in
  isolation: a wall-clock respawn-timer flake, not a regression.

---

# In flight: fourth skill pass, audit stage (13 September 2026, 19:13)

Nothing is deployed by this pass and `Valthyron952` is unchanged: `temp/skills4/sync-to-project.sh --dry-run` reports 0 copied, 0 deleted, scratch `master` still at baseline `c1c2df5`. The installed engine is still the 12 September ribbon/menu build **9422C0D9FEAFF3343F5092DBAACBA44C10CE43D42614005BB5A66F995703E497**. Server and client are NOT running (no `java`/`rs2client` processes); `logs/server.pid.json` and `logs/client.pid.json` are stale 12 September records and must not be treated as live.

Scope: make every skill's ordinary training content accurate and complete against the RS3 wiki using real 950 cache identities. 26 skill groups covering all 29 skills. The contract every agent follows is `temp/skills4/AGENT-BRIEF.md`; read it before touching this work. Structure: a scratch git repo `temp/skills4/repo` holding the Valthyron952 source subset, baseline commit `c1c2df5`, one worktree per skill at `temp/skills4/wt/<skill>` on branch `skill/<skill>`; helpers in `temp/skills4/tools.sh` (`s4_compile`, `s4_compile_files`, `s4_run`, `s4_test`, `s4_probe`, `s4_wiki`); pipeline audit -> implement (<=3 rounds) -> adversarial verify, defined in `temp/skills4/skills-fourth-pass.js`. Finishing sequence is `merge.sh <skill>` per branch then `sync-to-project.sh`. No agent may touch `Valthyron952`, `OpenNXT`, `players`, `cache`, `patches`, the top-level scripts or the cache, run gradle, or start the server or client.

Progress: **audit stage only; no skill has been implemented and no branch has been merged.** Audit reports committed for 15 skills: agility, cooking, crafting, firemaking, fishing, fletching, herblore, magic, melee, mining, necromancy, prayer, ranged, smithing, woodcutting. Outstanding audits for 11: archaeology, construction, divination, dungeoneering, farming, hunter, invention, runecrafting, slayer, summoning, thieving. The outstanding ones are not starting from zero: the interrupted attempt left substantial decoded probe output and cached wikitext under `temp/skills4/out/<skill>*` and `temp/skills4/wiki/<skill>/` (for example `invention-probe-all.log` 220 KB, `runecrafting-audit-probe.log` 183 KB, `summoning-probe-audit.txt` 140 KB, `hunter-audit-probe.log` 115 KB, `archaeology-hotspots-parsed.tsv`), and resumed agents are told to verify and reuse it rather than re-derive.

Baseline acceptance batch before any change: `logs/fourthpass-acceptance-batch.json` and `logs/fourthpass-Native950*.log`. Seven programs already fail on the unchanged baseline for one shared reason, the toolbelt milestone now supplies basic tools so "no tool in backpack" scenarios no longer fail: Native950CraftingRoutingAcceptance, Native950FishingCookingAcceptance, Native950MiningAcceptance, Native950ProductionAcceptance, Native950ProductionSecondPassAcceptance, Native950SkillingAcceptance, Native950SmithingAcceptance. The owning skill repairs the assertion (a tool-less scenario must also empty the toolbelt), not the gameplay.

Backup taken before the pass: `implementation-backup/skills-fourthpass` (`engine-before.jar`, `Valthyron952-source-before-20260913.tgz`, `players-modern950-before`).

Correction applied to the pass tooling: `merge.sh` and `sync-to-project.sh` checked out a branch named `main`, but the scratch repo's default branch is `master`, so both would have failed at merge time. Both now resolve `$MAIN` (prefer `main`, fall back to `master`); `merge.sh --status` and `sync-to-project.sh --dry-run` verified. Originals kept as `merge.sh.bak` and `sync-to-project.sh.bak`.

Still outstanding from the 12 September milestone and untouched by this pass: the Exit/logout path `1477:99` reaching owner `1433` has never been live-verified. Do not claim Exit is fixed until a `1433` button packet and a native full sign-out are observed.

---

# Current installed build: native ribbon/menu pass, live verification pending (12 September 2026, 14:42)

Engine SHA256 **9422C0D9FEAFF3343F5092DBAACBA44C10CE43D42614005BB5A66F995703E497**. Server26004/client12512 started; verify logs/server.pid.json and client.pid.json plus exact creation timestamps before stopping. Full-content profile and mandatory cache preflight passed. Manual user sign-in requested for final live checks. Read RIBBON-MENUS-950.md for scope and limits.

Implemented:12-icon ribbon; cache-based management navigation28pages/6menus; nativeHeroSummary/Loadout/Skills, quest catalog/overview/journal/sort/filter/bookmarks,58boss information entries and51activities with6filters/sessionfavourites. Core bootstrap now mirrors all actualIF_OPENTOP/OPENSUB/CLOSESUB mounts. Loadout uses existing systemic item/equipment actions and restores displacedHUD1462 with8471 refresh. Summary counts332 eligiblequests from actualserverstate, not native default flags; MoneyPouch and profile-button feedback corrected. Canonicalquestplay, cosmeticsapplication, socialservices, abilities, achievementsandotherbackends remain separate work.

Exit still requires live verification:1477:99 correctly reaches owner1433. Previous806 mount was visually present but static/dynamic clicks passed through to world; hiding808/809 did not fix it. Current candidate restores those siblings, explicitly shows805/806/1433:0, then runs13831(1) after8177. Diagnosticopen/close ownership logs added. Do not claimExitfixed until a1433button packet and nativefull signout are observed. Strong fallback is provenCentralhost735/wrapper732 (512x336), rather than unproven805child guesses. FullLogout202(0payload, smartopcode0x80ca) writer/flushclose/sessionfinalsave is implemented and tested; return-to-lobby remainshidden/unimplemented. Exitmenu must notcalllegacyrealFinish.

Validation:1277tests,0failures/errors,2skipped; actualcacheacceptances passedNavigation2222encryptedframes,Questsall362definitions,Exit44checks including disposablefinalcheckpoint/removal,Beasts246frames/58rows,Minigames1426frames/125categoryselections. Logs/ribbon-final-*.log. PreviousSkillGuide/Forge and21bridgechecks passed earlier inthismilestone; bridgeunchanged bylatestJavachanges.

Live BEFORE this latestdeploy:12ribbonicons visible;HeroSummary renders,Loadoutmodel/equipmenttransactionsworkandHUDrestores;Questoverview/requirements/journal andProgresssortwork;Community/Powers/RuneMetricssurfacesrender;Wardrobe remainsblank(noadapter). Newboss/minigameadapterandfinalSummarycountersnotyetlivechecked. Exitcandidateisstillpending asabove. Noaccountgrants/saveformat changes.

Backup immediatelybeforecurrentdeploy:implementation-backup/ribbon-navigation/before-menu-adapters-20260912-144236 (engine1A5237...,disconnectedprofilesandlogs). Clientclosednormallyandserverloggedplayerremovedbeforebackup. Olderbackups:before-resume-deploy-20260912-143010 andbefore-deploy-20260912-141354. Only950RevTestchanged. Continuefinaltesting,updatecurrenthash/resultsandreportremainingUIbackendlimits honestly.

---

# Latest: native Smithing/Smelting drag fix installed (12 September2026,13:49)

User confirmed the previous equipment/toolbelt/native production milestone basically works, then demonstrated that dragging Smithing cuts the screen down to512x334. Cache path8304 ->8387 ->8390 ->8391 resets small central slot1007, so the former temporary11145 enlargement was not durable.

Native950ForgeUi now uses actual large central1047 (enum7716 ->struct40393): wrapper1477:724, host1477:726. Native800x600 wrapper and filling host contain the fixed800x484 Forge screen. Existing2600/8421 discovers1047 and installs the correct native drag handlers. Removed every Forge11145/8389 override; retained1364, existing gameplay callbacks and guarded deferred initialization. No recurring resize/recenter workaround or client/cache mutation.

Built and installed engine SHA256 6509088276434cae3e504576c867a05775002d6b4b8babe65828b8fd076749b4. Source/build/runtime agree. Full tests1264passed/2skipped/zero failures;46 paired-cache drag checks;382 enforced Forge pins;1038 encrypted Forge acceptance frames covering all702Smithing/12Smelting paths and small Make-X isolation/stale-close/shortbow completion. Bridge19checks and mandatory preflight passed. Logs:forge-drag-build.log,forge-drag-acceptance.log,forge-drag-bridge.log,cache-preflight.log. See protocol-analysis/forge-drag-validation-950.json and forge-drag-950.md.

Previous client was closed; server confirmed character removal before stop. Backup of prior runtime/bridge/disconnected profiles/logs: <project>\implementation-backup\forge-window-drag\before-deploy-20260912-134757. New server25868 and Vulkan client10804 launched; fresh process records/creation times are authoritative. User signed in and confirmed: "dragging works now without breaking it". Read-only live capture also showed the complete Smelting screen. The updated server/client remain running. User dragged the pre-fix window, not automated input. Current cache dimensions/position policy supersede the earlier optional19986 centering proposal below.

---

# Current installed build: final live UI corrections deployed (12 September 2026,13:32)

User clarified the crashed application was ChatGPT, not the game. At the requested relaunch both950 processes were absent and their ports were free. No stale PID was terminated. Installed the final built engine A66001AE285D7A51197CFABD834EE1980286E3E758200CF897DAF1F5AD200E82, rebuilt the bridge, verified19checks and mandatory cache preflight, and launched full-content server14032/client22684. Current logs/process records and creation times are authoritative.

Now installed: native Make1370:30 pause mask1/DialogueClick101; accurate basic-tool descriptions and hidden whole Settings icon; generation-guarded deferred forge initialization and actual station8334. Current cache-backed tests passed: Toolbelt58checks, Make102ticks/597frames, Forge952frames/all702Smithing+12Smelting paths, ProductionThirdPass613ticks/1285frames, Invention407ticks/769frames. Full test/jar build previously passed before this deploy. Source and deployed JAR hashes match. See logs/toolbelt-relaunch-*.log.

Backup of previous runtime, bridge, exact disconnected profiles and logs:implementation-backup/toolbelt-production-ui/before-relaunch-20260912-133138. No account edits or grants. User will now test manually; no post-deployment authentication or rendered Make completion is claimed. The optional forge-centering CS19986 adjustment described below remains unapplied. Metal bank and special station/backend restrictions retain documented limits.

---

# Latest status: live UI corrections ready; user stopped Computer Use

User pressed physical Escape during the final pre-restart observation. Computer Use stopped; no further desktop input or process restart was performed. Server10376/client26852 remain on installed engine68399620347bb3f02dc3aa80604203515d4d45401e8ad404f93a027b3c5c2799; verify fresh process records before any stop. Character is beside actual Lumbridge anvil113258 at3228,3254, with one ordinary log still in backpack. No test items were granted or recipes completed.

Live confirmed: toolbelt footer4353 opens1944; tool descriptions and close work. Generic Fletching Make-X renders correctly, but Make/Space were inert. Root cause was overwritten pause mask:1370:30 must have mask1 and submit DialogueClick opcode101, not IF_BUTTON. Corrected source and115pins/real101 encrypted acceptance passed102ticks/597frames. Toolbelt follow-up corrects free-basic descriptions and hides Settings parent1944:12, not just hitbox17;58checks passed.

Actual furnace113261 and anvil113258 both open native37, product selection and Begin Project IF37:163 work (missing-material reply confirmed). First open/switch showed stale or blank grids/details; new source adds a generation/station/position/ownership-guarded next-tick redraw. It now sends actual station ID in varp8334 so current client requirement7164 can inspect objectparam7803.361pins/952encryptedframes passed in isolation. All3 Interactions forgeUi.open calls pass actual WorldObject. Recipe-specific special burial/barbarian/dragonkin station restrictions are not fully enforced by existing backend; this UI pass does not grant flags.

Final shared Build-Valthyron952.ps1 test/jar/writeRuntimeClasspath completed successfully after the stop; see logs/build-valthyron952.log. These latest live corrections have NOT been deployed. Additional read-only finding: to recenter the resized forge wrapper, CS19986(hash1477:732,0,0) reapplies centered x/y after the layout scripts; SHA12/19986/0 cb51e2c7cee34484b9aea0b1340bb259ba68192e36ea6d1c96058a9eb554560c. This centering adjustment is not yet applied.

Next: run current Make/Forge/Toolbelt and migrated production fixtures; safely disconnect/save and back up latest runtime+profiles; deploy new engine, rebuild bridge, preflight, restart; manual sign-in and real Make batch/forge initial layout recheck. Do not claim production completion from the preliminary IF-button-only tests. Existing original backup:implementation-backup/toolbelt-production-ui/before-deploy-20260912-125009. Prior final reports below refer to the installed preliminary build.

---

# Latest milestone: equipment movement, toolbelt and native production UI (12 September 2026)

Implemented, tested and installed in950RevTest. Read TOOLBELT-PRODUCTION-950.md for exact in-game checks and limits. Built/deployed engine SHA256:68399620347bb3f02dc3aa80604203515d4d45401e8ad404f93a027b3c5c2799. Server10376 and Vulkan client26852 started; current process records and creation times remain authoritative. Manual sign-in requested; rendered UI verification is pending.

Gear equip/removal no longer cancels walking/running routes or combat targeting. Native surface toolbelt1944 provides35 ordinary free basic tools, supported level-checked upgrades and safe removal, and supplies tools to gathering/production. Equipment1462:35 toolbelt footer uses packed wire slot4353 (actor2/child1), not ordinal2. New modal ownership explicitly retires belt before Hero/Skills; no generic close callback may close a newer owner.

Generic native Make-X1370/1371 uses current pinned product categories, cache aliases, material-aware callback mapping, quantity controls, and the armed root1477:896 category dropdown. Modern Smithing/Smelting uses separate interface37 and DBtable7 with material/product grids, cache upgrade chains, quantity and Begin Project. All702 smithing/12 smelting recipes have real native paths. Existing actions retain inventory/XP/requirements/station checks. Metal-bank storage remains unimplemented: use backpack materials. Unmapped/mixed recipe contexts retain semantic dialogue selection; special belt unlock consumers and tools lacking native action profiles remain unavailable.

Outer character schema4 unchanged; nested SKILL_PROGRESS writes4 and reads1/2/3/4. It appends bounded sorted tool IDs while preserving prior Invention research, Divination boons, familiars and every old section. Existing profiles seed only35 basic tools. A disposable-copy migration of the real x profile passed without changing its original bytes. User authorized persistent skill progress and separately requested the toolbelt. Rollback requires the previous engine and matching saved profiles together.

Final combined suite:1264passed,2skipped,1266discovered,zero failures/errors. Actual-cache acceptances:equipment227frames; toolbelt55checks including exact footer and modal handoff; Make-X102ticks/597frames; forge740frames and all702+12paths; bank80actions/62ticks/1448frames; melee449ticks/1531frames. Provider probes additionally passed production613ticks/1271frames and Invention407ticks/769frames. Mandatory expanded cache preflight and19bridge checks passed. These tests use disposable state and do not establish rendered layouts. Detailed record:protocol-analysis/toolbelt-production-validation-950.json.

Backup of the prior working engine, bridge, disconnected profiles and logs:implementation-backup/toolbelt-production-ui/before-deploy-20260912-125009. Source originals are underimplementation-backup/toolbelt-production-ui. Original910/947 and950OpenSource were not edited. Reports:protocol-analysis/toolbelt-950.md, native950-production-ui.md, native950-forge-ui.md, toolbelt-production-providers-950.md. Full-content startup policy remains unchanged.

---

# Latest milestone: third skill refinement pass (12 September 2026)

Implemented and deployed; main guide:SKILLS-THIRD-PASS-950.md. User confirmed the prior lobby cleanup looks great; it remains installed and its bootstrap regression passes.

New work:11 saved Divination boons/23 energy alternatives, mixed backpack/store Archaeology restoration and withdrawals,9 saved Invention junk-reduction research tiers,85 owned familiar lifecycles and saved remaining time, shared cancellation/reach/controller safeguards,33 generic production recipes,6 Crafting recipes,3 baked foods, interchangeable nails/workbench tiers, modern smelting XP/timing, ordinary thrown weapons with final-shot XP correctness. Familiar combat/scrolls/BoB and most passives, full Invention discovery/augmentation/perks, new Archaeology digsites and exact cake/pizza burn curves remain future work. Read the four detailed skills-thirdpass reports.

User explicitly approved persistent skill progress after automatic review requested it. Outer save schema4 is unchanged; nested SKILL_PROGRESS now writes version3 and reads1/2/3. It appends11 bytes (research byte,12 boon bits, familiar pouch/ticks). Bounds/cloning retained; existing excavation/material/plot identities unchanged. An old engine cannot read the new nested3 section: rollback must pair old engine and saved-profile backup. Normal checkpoint captures familiar state before entity removal; offline/restricted-area lifetimes pause.

Final verification:1,260passed/2skipped/1262discovered/zero failures or errors;10 cache-backed acceptance programs;19 bridge checks; actual lobby bootstrap; mandatory cache preflight; real-profile migration to a disposable copy preserving all existing sections and original bytes. Encrypted Invention/Weave/Summon/research407ticks/700frames, production613ticks/956frames; familiar367checks, combat69checks, bank80actions/1379frames and melee449ticks/1531frames. Exact logs in protocol-analysis/skills-thirdpass-validation.json. No authentication or rendered gameplay claim.

Engine SHA256:e78f5a172c93ba4b871ea6baf6b44c11b089ffc2213c9de98481969005cddda5 (built/deployed identical). ServerPID24172, Vulkan clientPID14368; current logs/process records authoritative. Full-content launch profile retained; no feature switches required. Backups:<project>\implementation-backup\skills-thirdpass\before-deploy-20260912-121821 (working engine/bridge, disconnected character and logs), plus project-relative original sources under implementation-backup/skills-thirdpass. Original910/947 and950OpenSource not edited.

---

# Latest change: lobby cleanup (12 September 2026)

Installed950-only lobby presentation fix in LobbyPlayer.kt; see protocol-analysis/lobby-cleanup-950.md. Removed old814 account summary from906:37 (the950 tab underlay), which caused the overlapping PLAYER NAME/currency/membership row. Populates native906:118/119 with account name/local status, hides store/promotion roots120/139, mounts world list910 at906:45, and selects World with3059(1). Lists only actual localWorld1 with live player count. Existing authentication/world-entry flow and947 branch unchanged; social/news pages remain outside scope.

Kotlin build,19 bridge checks, actual-cache seven-packet lobby bootstrap and mandatory cache preflight passed. Engine and client binaries unchanged. ServerPID12164 and Vulkan clientPID16152 started; process records authoritative. Client visually confirmed at sign-in screen. User post-login layout/Play Now check pending. Source and disconnected character/log backups are under implementation-backup/lobby-cleanup-950. Do not replace the skill-refinement engine for this UI-only rollback.

---
# Latest milestone: skill refinement pass (12 September 2026)

Implemented and deployed in950RevTest. Main guide: SKILLS-SECOND-PASS-950.md. Three detailed skill audits and the runtime manifest are under protocol-analysis/skills-secondpass-*.md/json. Original AstraNXT, Valthyron-PS and950OpenSource were not modified by this milestone.

Changes: native Invention pouch click/drop + anywhere/note disassembly, corrected drag bounds, Analyse, capped materials; Farming harvest-life/compost progression; Archaeology mattock precision/gauge; Mining level15 stamina scaling/capacity; repeat pickpocketing; collision-safe woodcutting and Agility cancellation; richer shared recipes and bounded Make-all; eight stringing recipes; normal altar offering/recharge; modern air-spell costs and ammo damage limits; Slayer points/cancel/XP rewards; custom three-wave solo Dungeoneering challenge. Existing XP multipliers and ordinary save schema are preserved. Full live-RuneScape feature parity is not claimed; read the audit limits.

Final tests: 1247 passed, 2 skipped, zero failures/errors. Invention actual-cache encrypted routing:271 ticks/445 frames, explicitly checks emitted VARP5987=128, noted1514 disassembly, stale item identity, forged claims, cancellation and locked obstacle preservation. Production integrated routing:317 ticks/490 frames. Agents additionally passed current-cache gathering, crafting/summoning, combat, Slayer and dungeon acceptances documented in their reports. All19 bridge vectors and full cache preflight passed.

Deployed engine SHA256:46ab8a0309cfb0d61ce217a3546cb59e2ce89fc8e48da8618b48fd9f8c4dda00. Server PID10736 created2026-09-12T16:36:07.1104040Z; confirm fresh metadata before any future stop. All-content launch profile retained. Source + previous saves/runtime/bridge backups: implementation-backup/skills-secondpass (before-deploy for saved runtime). No account was used by acceptance tools; existing player profiles were backed up without editing them.

Invention UI evidence: backpack1473:9 uses enum5134/type2 -> enum5136/row0 -> DBrow1012. Its visibility is varbit30224 (parent5987 bit7), which requires BOTH the varbit and parent varp in ui-bindings-950.json because VarsManager emits whole-varp writes. Native950InventionUi pins the icon root, row, varbit and relevant scripts. Script16557 mode0 selects child1 (background) for16563 operations; child2 is decorative. Native creation0x140269e4c stores packed index at component+0x1c and network sender emits it: row0/child1 => slot1, item-1. Accept ONLY1473:9/slot1 for pouch. Do not revert to guessed slot0 or icon slot2. Inventory drag parent depth3 reaches backpack root (item->1473:5->1473:2->1473:0), mask0x6d37fe. Java/Kotlin bootstrap and both packet-vector tests agree. Pouch drop is not the intra-grid3902 prediction swap; retain the exact original source claim. Drop opens an ordinary menu and quantity confirmation before consumption. Existing banker slot guard and duplicate-Search fixes are unchanged.

Computer Use was stopped by the user's physical Escape key during the pre-deployment inspection. No subsequent desktop input or authentication was performed. Only the server was restarted; client was not relaunched. Final visible pouch/drag check is pending: reconnect, meet base80 Crafting/Smithing/Divination, find the lightbulb below backpack, drag an ordinary item onto it, choose Disassemble then quantity. The headless checks prove emitted state and routed transactions, not pixels/gesture hit-testing. If the icon is absent first confirm the three BASE skill levels. The original public workbench also remains available.

---

# 950 revision port - current handoff

## September 12: all29 skills have first-pass training routes - CURRENT INSTALLED BUILD

User requested a basic working pass for every skill in950RevTest, reusing the original910 infrastructure and refining later. Added eight missing training baselines: Farming, Construction, Dungeoneering, Invention, Archaeology, Ranged, Magic and Necromancy. Original910 lacked Archaeology/Necromancy, so those are explicit new baselines. Full retail content and naturally obtainable supplies are not complete. The current coverage, normal locations, requirements and limits are in [SKILLS-FIRST-PASS-950.md](SKILLS-FIRST-PASS-950.md).

- Farming:36 crops/19 logical patch definitions; rake, compost, plant, original offline growth timings, inspect/harvest/clear. Scene tiles sharing a patch share one saved record. Corrected actual950 object opcodes207/208 for wide varbit/morph references. Bound19 crop varbits and five parent variables; publish initial zero states, preserve unrelated bits and send only changed packed parents. Healthy deterministic growth only; other patch families/disease remain later work.
- Construction:45 actual950 flatpacks from current cache materials/levels/productIDs and original HouseConstants XP. Normal Rimmington bench2941,3229; ordinary approach, tools, menus, quantities, atomic materials/output and cancellation. Full player-owned houses remain later work.
- Invention:10,844 identity-matched original disassembly rows, current component names/indices (Junk82, not old75), eight manufacturing recipes, level80 Crafting/Smithing/Divination gate, saved components. Public Falador bench2967,3407. Augmentation/perks/device effects and discoveries remain separate work.
- Archaeology:Centurion3363,3393 and Venator3368,3393; natural Restore/Store bench3355,3393; mattock49539, level1/5 excavation, three current-cache restorations, saved material storage and partial excavation counters. Actual region loading installs all three new starter objects once with clear footprints. Full digsites/relics/collections/mysteries remain later work.
- Dungeoneering:repeatable solo frozen chambers via ring15707, tutor9712 or original entrance; three guardians, exactly-once XP/tokens, saved tokens/completions, abort/death/logout/crash recovery. All16 room chunks resolve current map area115. Four concurrent reserved rooms; no procedural dungeon, parties or token shop. The original tutor tile is blocked and remains subject to the existing population policy; entrance/ring routes are verified.
- Ranged/Magic/Necromancy:shared original melee scheduler and reward path now supports cache-derived weapon profiles, current animations, range/line-of-sight, real arrow/bolt and rune costs, resource exhaustion and appropriate skill XP. Air Strike is the initial automatic magic spell; basic Death guard auto-attacks train Necromancy. Classic armour defence is preserved when switching styles; newer armour uses the original tier curve. Thrown/powered weapons, selectable spellbooks, rituals/conjures, projectiles, style-specific hit icons and fuller balance remain later work.

Save format is now schema4, adding one bounded SKILL_PROGRESS section to the existing atomic character file; nested section version2 includes Archaeology partial excavation counters. Older schema1/2/3 and nested version1 remain readable. Original schema3 real-profile read-only migration to a temporary schema4 file preserved every section, inventory/bank/equipment slot and all XP/levels; original bytes unchanged. Runtime rollback to the previous binary requires its matching saved-profile backup after a new save has been written. No items or levels were granted manually. Session cleanup runs even if final persistence fails.

Validation: **1222 unit tests passed,2 existing skips,1224 discovered,zero failures/errors;19 bridge checks**. Actual-cache Farming/Construction3958 checks/3002ticks; encrypted Farming325frames includes all19 crop variable slices; Invention/Archaeology434ticks/512frames and normal routing217ticks/337frames; all3 starter placements/idempotence; Dungeoneering normal routing85ticks/187frames with production deaths and exactly-once rewards; combat styles19 cache/profile/cost/XP checks. Existing melee449ticks/1531frames, bank80actions/1377frames and UI37actions/473frames passed. The world acceptance's stale162 gathering count was replaced by an independent37-species audit:179 outside-scope skill spawns, with full scoped327spawns/393rows and exact66refusals. Normal starter-region announcements, teardown/reload, movement, NPC frames, Cook dialogue and scheduler passed. Final production edits passed the whole suite; the subsequent rebuild changed only acceptance fixtures and documentation comments.

Engine SHA256 `142bf9a613595f3b693ec8b097bee9f77c95a416b5a1ddb3131fad92f7fff899` matches built/deployed jars. Kotlin bridge rebuilt after deployment. Mandatory startup preflight passed with48 variable and138 script bindings. ServerPID25220, Vulkan clientPID26688; all local ports bound and950.1 client cache handshake accepted. Process records/logs remain authoritative. New client rendering/gameplay needs manual playtesting; no login, authentication or pixel-level acceptance is claimed. All-content launch policy remains unchanged.

Backups: source at `implementation-backup/skills-firstpass`; previous working engine/bridge and exact pre-deployment profiles at `implementation-backup/skills-firstpass/before-deploy`. Original910/947 and950OpenSource were not edited. [Validation record](protocol-analysis/validation-skills-firstpass-950.json), [Farming/Construction](Valthyron952/Native950FarmingConstruction-README.md), [Invention/Archaeology](Native950InventionArchaeology.md), [Dungeoneering](Valthyron952/notes/Native950Dungeoneering.md).


## September12: full content on every launch - CURRENT LAUNCH POLICY

User requested removal of per-feature launch arguments. Both Start-950Test.ps1 and Start-950Server.ps1 now use one full Valthyron952 profile with no arguments: walking/ribbon/settings/regions/collision, all source NPC regions, local dev commands and world-map support. Backend, isolatedmodern950save path, quoted950data path and mandatory cache preflight/verification are unconditional. Old feature switches are accepted only for shortcut compatibility and cannot restrict gameplay or disable verification. Vulkan default/OpenGL hardware selection remains unchanged. Start-950Test.cmd passes no required feature arguments. Reusing an old restricted running server fails explicitly rather than silently serving partial content.

No engine/cache/player data change or rebuild. Current running server already has all content enabled, so no interruption is required. Previous launchers/handoff: implementation-backup/2026-09-12-full-launch-defaults. See LAUNCH-950.md. This supersedes the diagnostic Lumbridge restriction and feature switches described in earlier entries below.

## September12: full-world NPC population - CURRENT LAUNCH CONFIGURATION

User requested efficient activation of all910NPCspawns and explicitly accepts odd/blocked positions. Read-only multiset audit proves all9,091 original rows already exist in950; the sole additional row is development Turael. Original910 and947 files are byte-identical (SHA2565fc87bdc94a8d385e608cedda22228155b50261a1d26835dabc3adb1aa53d801). Current roster:9,092rows,467regions,2,395NPCIDs. No source data replacement or engine rebuild was necessary.

Removed normal launch's Lumbridge-only restriction: Valthyron defaults to all source regions (unless Minimal or explicit diagnostic LumbridgeNpcs). Added AllNpcs switch to both PowerShell launchers. Start-950Test.cmd now launches Valthyron/Collision/Vulkan/AllNpcs/DevTools. NPCs load as their map regions are visited; original blocked positions are accepted by the existing whole-region loader. Current-cache identity/decoder guards remain:7,707compatible rows;1,385rows excluded (missing/renamed/repurposed/unverifiable). This is the full existing source roster, not a claim of all retail-world spawns or all NPC interactions.

Validation: PowerShell syntax checks; actual-cache tools/SpawnPopulation950.java audit; four regions12850/12853/11829/11062 produced94/55/20/19NPCs,188total from233rows,46blocked placements retained,45identity refusals,zero decoding/spawn failures,duplicate region calls prevented. Log:logs/all-world-spawns-probe.log. Whole engine unchanged from skills build522add6a1cb8c2327818faf2de5d4aef3d69736888940ab80694f74d8d11d38e; prior1,185unitpasses remain applicable. Startup cache preflight passed.

Server PID28448/client PID19844; current flags -Valthyron -Collision -Vulkan -AllNpcs -DevTools. Prior launcher/handoff and latest normal-disconnect saves/logs backed up at implementation-backup/2026-09-12-world-spawns. Original947/910 remain read-only. Source edits for position cleanup belong in Valthyron952/data/npcs/spawns.json. Client restarted for user to explore; no live traversal claim.

## September 12: Smithing, Slayer, impling Hunter and Agility - CURRENT INSTALLED BUILD

User asked for as many more skills as possible in one pass. Implemented and installed in isolated950, reusing original910 action/data/XP/save infrastructure and actual950 cache semantics. [Playtest guide](SKILL-PORTS-950.md) lists commands, materials and clear limits.

- Smithing:702 current-cache anvil recipes across10 original metal families, including upgrades/ammo/tools/ore boxes; actual current product IDs and requirements, heat/progress gauges5/7. Object Smith and selected bars/upgrade inputs/hammer Use-on-anvil share guarded approach/menu/Make1/5/10/All. Current Bronze dagger1205 takes2bars; Rune platebody is45543. Materials commit only at completion; cancelled progress is discarded and ingredients preserved. Metal bank, rich anvil UI, reheating and persistent unfinished projects remain later work.
- Slayer:8 original masters, weighted assignments restricted to populated verified native combat families, requirements at assignment/attack/reward, damage-owner kill XP, remaining count, completion/streak/points. Six bounded keys in existing SETTINGS preserve progress through saves; no schema expansion. Master menus use actual spaced/hyphen labels. Added Turael8461 at3219,3258,0 near development banker. Special encounters, unlock-dependent families, shop/block/skip systems remain excluded. Master route uses shared published NPC/controller/stationary approach and native1186/1188 chatbox; no new portrait. `;;nxt slayer` moves beside him.
- Hunter:all12 original implings, net/jar/level/catch/miss/XP and100tick owner-managed respawn. Filled jars use actual inventory Loot3; original weighted loot, returned jar/Spirit charm and nonlethal break effect form one atomic exchange. Shared canExchangeSlot/exchangeSlot validates exact source object/ID/quantity across callbacks; Loot and butterfly Release now consume clicked slot, preserving duplicate-slot protection. No ordinary inventory/bank safety was relaxed. Traps, barehanded/Puro-Puro rules and full natural population remain later work.
- Agility:complete basic Barbarian30 and Wilderness52 courses with19 obstacle directions/variants, actual collision endpoints/plane changes and ordered bonuses. Existing Gnome course remains. `;;nxt barbarian` and `;;nxt wilderness` move outside entrances. Advanced/other courses and incidental reward hooks remain later work.

Final validation: **1185 passed, 2 existing skips, 1187 discovered, zero failures/errors; 19 launcher checks**. Packaged actual-cache probes all passed: Smithing702 atomic exchanges/2496ticks/3212encryptedframes/1694gauges; Slayer73ticks/38encryptedframes/2statupdates plus actual save restore and respawn deduplication; Hunter12captures/327loot paths plus exact duplicate-jar Loot/Release; expanded NPC movement636ticks/2631frames; encrypted production and all12Loot3 routes728ticks/1044frames including distant Anvil Smith and bars Use-on-anvil; Agility26clicks/702frames. Existing Bank80actions/1377frames, UI37actions/473frames and Melee449ticks/1531frames passed. Natural candidate population193rows across40regions ->180clear spawns/13blocked skips/28species; the three original Kingly positions remain blocked and skipped. Startup preflight138scripts/24variables plus new skills passed.

Engine SHA256 `522add6a1cb8c2327818faf2de5d4aef3d69736888940ab80694f74d8d11d38e`. Server PID29192, Vulkan client PID28256; PID records and executable/creation identities verified. Normal `-Valthyron -Collision -Vulkan -LumbridgeNpcs -DevTools` flags, ports8950/43650. Prior runtime/bridge/handoff and latest saves/logs backed up at `implementation-backup/2026-09-12-more-skills/before-deploy`; exact-slot source backup at `implementation-backup/2026-09-12-exact-slot-jars`. Build/deployed hashes match. Original947/910 projects and user items/levels were not manually edited.

**Live state:** existing x profile has restored at3217,3258,0 with bootstrapOk=true, no initial tick/scheduler failures and no withheld appearance. **User confirmed Turael Get task issued an assignment** after `;;nxt slayer` ("yes i got the assignment"). Smithing/Hunter/Agility manual rendering/gameplay tests and Slayer visual XP/relog checks remain pending. No Computer Use was performed. Do not claim complete skill parity or completed live rendering tests. [Validation](protocol-analysis/validation-more-skills-2026-09-12.json), [Smithing](protocol-analysis/smithing-port-950.md), [Slayer](protocol-analysis/slayer-950.md), [Hunter](protocol-analysis/impling-port-950.md), [Agility](protocol-analysis/agility-expansion-950.md).

## September 12: bank slot lifecycle repair - previous accepted build

User reported repeated "The item in that slot has changed" while banking. Read-only save/log comparison established that the received ID was the next authoritative row: slot6 source211 sent215; slot7 source215 sent24000; slot11 source20000 sent62789. All were quantity1, notesfalse, default1, savedX2. The prior duplicate-Search repair was incomplete: it retained one bank517 at1477:695, but actual cache10906 only considers the bank open at struct21308 param3503 =1477:693.

With sole695, cache6961 immediately compacts through14354/14358, mutating the retained clicked actor into the next row before the button sender reads it. Cache9316 also skips its bank redraw/refresh branch when10906 is false. This explains persistent refusals after reopen without server item reordering. A new bounded interpreter runs those actual cache instructions and reproduces all three reported pairs under695;693 retains exhausted48447 and enables refresh. The previous encrypted test incorrectly asserted695 rather than checking the cache's open predicate; do not restore that assumption.

Fixed: exactly one bank mount at693, consistent packet-free native InterfaceManager ownership/queries/remove, matching Java recipe and Kotlin3494-based selection. The duplicate Search fix remains one widget tree. Also bound varp8970 and publish-1 (no holes within occupied span) before8971 and fullcontainer95. Strict source/predicted actor checks remain; no arbitrary next-ID admission. Added detailed rejected-claim logs and exact reported-row/encrypted-publication regressions. No account edits; probes use disposable players, and latest saves/logs were backed up after normal disconnect.

Validation: **1149 passed, 2 existing skips, 1151 discovered, zero failures/errors; 19 launcher checks**. Packaged bank:80 encrypted actions/62 ticks/1377 frames; UI:37 actions/473 frames; equipment:136 frames. Both actual-cache bank audit tools pass;136 dedicated bank pins; startup138 scripts/24 variables. Engine and deployed hashes/process identities verified. No full catalog rerun was needed for this UI lifecycle correction; earlier bulk transfer/catalog results remain historical evidence.

Engine SHA256 `84970e322f673e889d6a4a2fa1fa5e52eeac7908c5fd1106ed7ea0eab49d3aac`. Server PID 18944, Vulkan client PID 15024; normal -Valthyron -Collision -Vulkan -LumbridgeNpcs -DevTools flags. Backup:`implementation-backup/2026-09-12-bank-slot-lifecycle/before-deploy`. [Deep slot audit](protocol-analysis/bank-slot-lifecycle-950.md), [actual-cache branch evidence](protocol-analysis/bank-mount-950-evidence.json), [validation](protocol-analysis/validation-bank-slot-lifecycle-2026-09-12.json).

**Live acceptance:** user answered "it seems to work properly now" to withdrawing several different single-item stacks (including a grimy herb), depositing them again, and checking Search normal typing. Fresh live log shows successful exhausted-row48447 claims and partial original-ID withdrawals plus Deposit inventory39. Current task used no Computer Use and made no manual account edits. Final log review counted 29 successful item transfers and 2 residual stale-claim refusals: claimed436/current24000 after an earlier row disappeared (changedThisTick=false), then cleared48447 on a shifted slot with changedThisTick=true. Retries succeeded. Do not claim every rapid-click case is solved or zero bank refusals; retain strict guards until a versioned bank-view/history design can disambiguate queued claims.

Remaining structural bank work: tabs/reorder, placeholders, atomic presets, direct bank-to-equipment/familiar/specialized storage, attributed item states, and capacity display700 versus enforced600. The detailed audit explains fixed backpack indices versus compact bank indices, Search original-index mapping, optimistic actor sentinels, same-tick guards, scoped X requests and sequential Deposit inventory behavior.

## September 12: bank controls and first Search fix - SUPERSEDED BY SLOT REPAIR

Restored quantity 1/5/10/All/X, Change-X, saved-X, Deposit-X, cache-driven note withdrawals, bulk equipment deposits, native Search routing, and persisted quantity/note preferences. Native Bank ownership queries now read the active bank instead of the empty legacy multi-bank list. Current-cache metadata drives transfers and requirements; no item-specific exceptions were added.

Live checks passed quantity 5, five-log note withdrawal/deposit, custom X=2, Escape input cancellation, and depositing/withdrawing/re-equipping yellow partyhat1040 and Masterwork staff58486. All test item totals were restored. The user then confirmed Search doubled letters. The cause was two bank517 mounts: legacy MainInterfaceComponents selected wrapper1477:693 (struct21308 param3494 nonzero), while the native recipe mounted again at host1477:695. Both copies ran the same shared-text key callback. InterfaceManager now maintains bank bookkeeping at the current-cache host and leaves all mounting/closing to the native recipe. A fresh client has cleared the old ghost. Also fixed the misleading error from CLOSE_MODAL followed by Close317; repeated notifications now remain silent.

Validation: **1149 passed, 2 existing skips (1151 discovered), zero failures/errors; 18 launcher checks**. Final packaged bank acceptance: 64 encrypted actions, 50 ticks, 1042 frames. It proves one bank mount/close at695, none at693, consistent ownership queries and item conservation. A negative check with the previous InterfaceManager reproduces exactly two mounts. General UI: 37 encrypted actions/473 frames. Earlier core build also passed 51,419 real bank round trips, 9,871 note withdrawal links, equipment136 frames and appearance54 bodies. Cache audit: 341 components/23 hooks/60 scripts; startup: 138 script bindings/23 variables; 126 dedicated bank pins.

Installed engine SHA256 `d30e0f03467f6e3ad32a8506c463dc6e76ed5f7764f92bb29d8367649dda976e`. Server PID 12624, Vulkan client PID 12440; normal -Valthyron -Collision -Vulkan -LumbridgeNpcs -DevTools flags. Hashes and process identities verified. Original pre-milestone backup: `implementation-backup/2026-09-12-bank-ui/before-deploy`; immediate pre-cleanup engine/bridge/latest saves/logs: `implementation-backup/2026-09-12-bank-ui/before-search-cleanup`. Original947/910 projects and account contents were not manually edited.

**Live acceptance complete:** after the restart, the user answered "it works now" to the combined Search single-letter typing and bank close/reopen check. The reported doubled-character symptom is resolved. Computer Use had been stopped by physical Escape, so the final retest was performed manually by the user. Short-window layout remains unchecked.

**Still unported:** tabs/reordering, placeholders, presets, direct bank-to-worn withdrawals, familiar/pouch/specialized storage, PIN workflow, per-item attributes. Capacity display says700 while actual storage enforces600. These require a bounded bank state/layout extension and atomic preset transactions. [Implementation](protocol-analysis/bank-ui-950.md), [cache audit](protocol-analysis/bank-ui-cache-950.md), [save-model audit](protocol-analysis/bank-persistence-feature-audit-950.md), [validation](protocol-analysis/validation-bank-ui-2026-09-12.json).

## September 12: generic cache equipment and banking - PREVIOUS ACCEPTED BUILD

The user requested systemic fixes, specifically Masterwork staff58486, rather than additional item-specific exceptions. Native Wear/Wield/Equip now resolves every candidate from the selected950 cache: slot, secondary conflicts, actual menu labels, model assets, normal/combat BAS and skill requirements. Native950EquipmentActions stages an atomic inventory/equipment exchange, supports stackable ammo and symmetric two-handed conflicts, checks unboosted XP including virtual120 requirements, and retains controller/stale/space/overflow/lock guards. Direct Remove and displaced gear respect cache2091. Current appearance uses the item's actual cache models/offsets/scale and validated BAS; no per-item whitelist or hash grants equipment capability. Masterwork staff requires Magic99, occupies3+5, and uses current combat-profile BAS2697/2689. Other equipment styles/effects and full modern combat bonuses remain separate ports.

Banking now dispatches into Native950Banking using the same original Player containers but current-cache identity, stackability, note-template links and bank restrictions. Removed the old910 custom item-ID admission rules; normal deposits unnote using cache links, normal withdrawals target the backpack. Existing bank actor prediction/Withdraw-X guards remain. CacheItems now resolves valid lent/bound/shard forms; no template family is blanket-denied. Saved equipment stacks and native u24 item bounds are consistent. Special per-instance charges/attributes/Invention state still refuse explicitly; disabled bank presets/extra tabs/BoB/note-withdraw/wear modes are not claimed ported.

Validation: **1124 passed,2 existing skips (1126 discovered), zero failures/errors;18 launcher checks**. Exhaustive cache audit:63,414 definitions, zero unresolved templates, **16,596 named wearable definitions validated**,59 internal/unnamed wearable rows excluded. Real Bank entrypoints: **51,419 bank round trips**,6,411 authored restrictions respected. Final packaged-jar acceptances: equipment136encryptedframes; live appearance54bodies; bank30actions/35ticks/479frames; melee449ticks/1531frames; rewards117frames; earlier partyhat regression136frames. Startup preflight passed94script bindings and17variables. Tests use ephemeral players; user saves/items/levels and947/910 references were not manually edited.

Current engine SHA256: `de3f96c1e7b1772fe74da6c29cf81cfb29f1e1c2fd494b759acb38c56daebcfd`. Server PID28976, Vulkan client PID12640, usual -Valthyron -Collision -Vulkan -LumbridgeNpcs -DevTools flags. Built/deployed hashes and PID identities match. Backup: `implementation-backup/2026-09-12-systemic-equipment/before-deploy`. The restored real profile attached after restart with bootstrapOk=true, zero tick failures and no withheld appearance. [Implementation/evidence](protocol-analysis/systemic-equipment-950.md), [metadata](protocol-analysis/equipment-types-950.md), [validation](protocol-analysis/validation-systemic-equipment-2026-09-12.json).

**Live acceptance, September12:** user answered "yes it works" to the requested Masterwork staff Wield/walk/Remove and correct appearance/movement check. This check is complete. Cache Magic99 requirement remains enforced. The user may explicitly choose `;;nxt level 6 99` for local diagnostics; no levels are granted automatically. Existing basic melee and special item effects remain separate from generic equipment capability.

## September 12: single-stack bank withdrawals and partyhats - superseded by generic equipment

User accepted Use, ordinary Drop/pickup and tinderbox-on-logs. Their follow-up reported a green partyhat Wear refusal and single grimy herbs failing to withdraw while larger log stacks worked.

The bank sender reports actor48447 after exhausting its clicked row, including non-final rows. The old filter wrongly required the next row's ID. The corrected filter admits the cleared actor only for a valid, unchanged source whose capacity-limited movable amount exhausts its positive quantity; partial/blocked requests require the real ID. Original bank handlers, capacity checks, duplicate-slot guards and Withdraw-X ownership remain enforced. Four directly used script pins were added. See [native evidence](protocol-analysis/bank-withdrawal-claims-950.md); no universal client compaction/deletion timing is claimed.

Green partyhat1044 had Wear but no server equipment capability. Added a verified cosmetic family for six original partyhats (1038-1048, even IDs), exact current950 definitions, head slot and both gender models. The original Wear/Remove handlers and live GlobalPlayerUpdater now handle them through the catalog; hair/beard remain visible. Only that verified cosmetic family receives neutral melee bonuses. Other equipment still requires existing verification, and notes are not wearable. Startup preflight validates the partyhat assets.

Validation: **1087 passed,2 existing skips (1089 discovered)**, zero failures/errors; **18 launcher checks**. Actual-cache encrypted bank acceptance passed30actions/35ticks/529frames, including reported grimy herb215, first/middle/final exhaustion, partial1/5, All, stock/capacity limits, duplicate single-herb clicks, full inventory and Withdraw-X. Six-partyhat Wear/swap/Remove, full-bag/controller/stale refusals, both-gender live appearance, neutral melee and RAM save restore passed175frames from the installed jar. Existing melee passed449ticks/1531frames; inventory Drop/pickup/XP117frames; preflight passed86script bindings plus partyhat assets. Only acceptance parser code changed after the full unit pass; its installed-jar rerun passed. [Repair notes](protocol-analysis/bank-wear-950.md), [validation](protocol-analysis/validation-bank-wear-2026-09-12.json).

Installed engine SHA256: 5359c8e81edf265eaf602d6f1a9e405c07bab404a48f60de102a1cd67bb912c7. Server PID 7512, Vulkan client PID 22584, normal -Valthyron -Collision -Vulkan -LumbridgeNpcs -DevTools flags. PID records remain authoritative; process identities and built/deployed jar hashes were verified. Previous engine/bridge, latest saves/logs and handoff are in implementation-backup/2026-09-12-bank-wear/before-deploy. Original947/910 projects and user items/levels/bank contents were not manually changed.

**Live check pending:** sign in, withdraw a single grimy herb from the middle of the bank, and Wear/Remove the green partyhat while confirming its visible model. The user has been asked; server/client are reopened.
## September 12: inventory menus, Use and Drop - accepted previous repair

User accepted the previous compass and Divination repairs. This update fixes inventory interaction routing in the isolated950 project.

The strict950 item decoder already handles the ordinary option opcodes. The adapter discarded most cache labels; those labels now survive catalog resolution, with notes retaining their own menus and equipment eligibility independently verified. The original backpack event mask disabled Use and operation8. Actual950 CS2 maps cache options1/2/3/4/5 to UI operations1/2/3/7/8; ordinary Drop is operation8/opcode66. Both live Kotlin bootstrap and engine bindings now send the native Use source/target mask, and specialized menus are gated before ordinary operation translation.

Ordinary Drop removes the exact clicked slot/whole stack, publishes owner-private floor loot and reuses the existing lifetime/pickup system. Stale claims, controller vetoes, charges/attributes/Invention data and Destroy/Discard cannot silently lose items. Ordinary Eat uses verified original Food rows, native health/animation boundaries and exact-slot portions. Existing item-on-item production/firemaking/crafting remains connected. Newly derived object-target90 supports raw food on cooking stations, logs on fires, and essence on supported altars after collision approach and final movement publication. NPC-target19 returns explicit unsupported workflow feedback. Unported ordinary effects and special menus no longer fall into arbitrary old handlers.

Validation: **1083 passed,2 existing skips (1085 discovered)**, zero failures/errors; **18 launcher checks**, including the actual live backpack bootstrap mask. Paired-cache encrypted checks passed: Drop/owner pickup/coin+note stacks/duplicate-slot guards/Destroy preservation (117frames); existing264production recipes and selected Use cooking/Eat/Bonfire/altar/controller/arrival checks (272ticks/475frames); all five NPC skill routes plus equipment and wisp feedback (410ticks/1858frames); Settings/map/compass/Run (37actions/473frames); cache preflight. Only acceptance fixtures changed after the full unit pass; their affected runs then passed. See [repair scope](protocol-analysis/inventory-actions-950.md), [native menu/packet evidence](protocol-analysis/inventory-menus-950.md), and [validation record](protocol-analysis/validation-inventory-actions-2026-09-12.json).

Installed engine SHA256: 482a87f49d03511c94022b353a9651b03b9b142f43c0e934bf5b65750e94726d. Server PID 21104, Vulkan client PID 27784. Usual flags -Valthyron -Collision -Vulkan -LumbridgeNpcs -DevTools; PID records are authoritative. Previous engine/bridge, latest saves and logs are backed up under implementation-backup/2026-09-12-inventory-actions/before-deploy. Built/deployed jar hashes match and runtime process identities were checked. Original947/910 projects and character items/levels were not edited.

**Live acceptance, September 12:** user confirmed Use, Drop/pickup and tinderbox-on-logs work. The partyhat and single-stack withdrawal follow-up is handled by the current build above. Specialized tool-belt/books/pouches/containers, special food effects and NPC-item workflows still require separate ports; this is not full910 content parity.
## September 12: wisp refusal feedback and compass lifetime - accepted previous build

The reported Pale-wisp failure was a full backpack: the saved character already held Pale energy and a Pale memory from successful harvesting, but all28 slots were occupied. Divination sent a specific capacity explanation followed by a generic dispatch failure. The generic last message is now removed; the space explanation suggests banking items or converting memories. Level and unreachable-start refusals remain explicit. Harvest capacity, atomic rewards, movement timing and wisp pause behavior stay enforced.

The compass1919 at minimap1465:12 was mounted with modal type0, so native modal cleanup could dismiss it. It now uses permanent HUD type1. Its cache defaults are visible and its existing placement/rotation remain intact. Added exact cache pins for the mount and all compass components.

Validation: **1043 passed,2 existing skips**, zero failures/errors, plus **17 launcher checks**. The new encrypted Harvest regression reproduced the old duplicate message, then passed full-backpack refusal/no reward, free-one-slot resumption, last-slot stop and higher-tier level feedback. All five NPC skill routes/cancellation/controller gates/respawn passed (369ticks/1733encryptedframes on final run). All13 rune altars, six gateways,12Divination tiers and three conversions passed. UI acceptance passed37encryptedactions/473frames including real compass bootstrap/permanent type, Settings, Escape and map/modal routes. Startup cache preflight passed.

Installed engine SHA256: dc2f7f7b1e13d637240072e9723bdb0a969713b87193b23f0ee00a2acf71e5cd. Server PID17468, Vulkan client PID21472, usual flags -Valthyron -Collision -Vulkan -LumbridgeNpcs -DevTools. PID records remain authoritative. Previous engine/bridge, latest saves and logs are backed up in implementation-backup/2026-09-12-wisp-compass/before-deploy. Compass originals are additionally in implementation-backup/2026-09-12-compass-modal-fix. No player item/level/save edits were made by these repairs; original947/910 projects remain untouched.

**Live acceptance, September 12:** user confirmed the compass works correctly and Divination is working. The previous live check is complete. See [diagnosis](protocol-analysis/wisp-feedback-950.md), [compass evidence](protocol-analysis/compass-lifecycle-950.md), and [validation](protocol-analysis/validation-wisp-compass-2026-09-12.json).


<!-- SKILLS_BATCH_STATUS_START -->
## September 12: broad skill batch - previous installed build

Implemented and installed in the isolated950 project. The original AstraNXT947 and Valthyron-PS910 sources/cache were used as references and not edited. [Player guide and commands](SKILL-PORTS-950.md) cover each new workflow and its limits.

- Crafting:103 additional leather/cloth, spinning, jewellery, glass and pottery recipes.
- Summoning:82 pouches and79 scroll conversions. Familiar world behavior/UI is a later milestone.
- Runecrafting:13 ordinary altars, six basic ruins/portal roundtrips, original essence/level/XP/multiplier rules.
- Divination:12 tiers, three conversion modes, atomic memory/energy rewards. Natural wisps pause while harvested; multiple players share the pause and the last stop restores wandering.
- Thieving:69 pickpocket NPC IDs and35 stalls, original rewards/levels/XP, failures/stun, depletion/restore. Stun damage is currently nonlethal; guards/special content remain later work.
- Hunter:four butterflies, net/jar/level checks, catches/misses, release and owner-managed respawn. Traps/other methods remain later work.
- Agility:complete beginner Gnome course, actual collision entrances, verified balance/crawl appearance sets, plane changes and ordered lap bonus. Other/advanced courses remain later work.

Shared repairs include atomic multi-output gathering rewards, stationary arrival for all NPC skills, correct legacy controller mapping, verified extra skill item actions, combined Crafting/Smelting furnace choices, safe metadata-only map borders, and butterfly owner-roster cleanup/respawn cancellation. Natural gathering NPCs reuse162 of166 original rows across22 regions (four blocked950 placements skipped); unrelated NPCs retain prior general spawn scope.

Validation: **1043 passed, 2 skipped (1045 discovered), zero failures/errors**, plus17 launcher checks. All264 new production recipes executed against the paired cache; encrypted Crafting/Summoning menus, all13altar/6gateway/12Divination-tier loops, two-harvester movement pause, seven encrypted Agility obstacles, five NPC skill paths walking/running, natural population/lifecycle, original Mining/Woodcutting/Firemaking/Smelting/Fishing/Cooking/Rewards and31Lodestone journeys passed. [Detailed results](protocol-analysis/validation-skills-batch-2026-09-12.json) retain logs and scope; per-skill technical notes are in protocol-analysis.

Installed engine SHA256: `2545a534ba7327c12e42470a793ea03bfcd6bc405006a4afa45b08b576ed2b8a`. Server PID18644, Vulkan client PID21352; PID log records remain authoritative. Start flags: `-Valthyron -Collision -Vulkan -LumbridgeNpcs -DevTools`. The rebuilt launcher passed17 checks. Startup logs confirm x's existing character restored at5429,2335,0 with healthy bootstrap, no initial tick/scheduler failures and no withheld appearance.

Pre-change sources/docs/engine and pre-deploy character saves/logs/bridge are backed up under `implementation-backup/2026-09-12-skills-batch`. Latest saved characters are in its `before-deploy/players` subtree. No levels or items were granted automatically. `;;nxt agility` moves to the course; `;;nxt level <ported skill ID> <1-99>` is an explicit localhost-only development action that changes saved XP/level.

**Live checks pending:** new skill menu pixels, animations and complete user playtests. Existing UI/mining/lodestone fixes remain user-accepted. Start with the linked guide; do not describe this batch as full910 skill/content parity.
<!-- SKILLS_BATCH_STATUS_END -->

## September 12: guide refresh and lodestone presentation - accepted previous build

User confirmed skill-guide content works and lodestone map areas now load properly. Mining arrival and stamina/progress bars were accepted earlier. This update addresses the remaining Hero refresh, initial locked icons and clipped network frame.

- Guide skill changes preserve the existing Hero/content mounts.1218 icon clicks send5690 only; external1466 selections while open send5682 then5690. No whole-window layout reload on either path.
- Lodestone unlock presentation is verified and sent during login bootstrap so the client's script-visible variables settle before first onLoad. Values/server travel policy unchanged.
- Lodestone wrapper732/host735 now fit the actual576x360 panel, preserving its centered placement and16px wrapper margin. Paired-cache CS11145 sizes both before mount; close restores the original wrapper and native host policy.

Validation: **1013 passed,2 skipped (1015 discovered)**;17 launcher checks. Actual-cache guide1406packets/all29selections; lodestone31journeys/108encryptedactions/872ticks/5415frames, including login unlocks, sized mounting and panel handoffs. See [technical notes](protocol-analysis/ui-polish-950.md) and [validation](protocol-analysis/validation-ui-polish-2026-09-12.json).

Installed engine SHA256:`17b4d68f45f2b56371d25701c02a89c61cc3c166760cc90a205fbe4eade2a038`. Server18264, Vulkanclient29644; PID log records are authoritative. Start flags remain `-Valthyron -Collision -Vulkan -LumbridgeNpcs -DevTools`. Backup: `implementation-backup/2026-09-12-ui-polish`, including source/runtime/bridge and latest saved characters/logs.

**Live acceptance, September 12:** user confirmed all three presentation fixes: "yeah everything is working well now." Skill switching without Hero reload, initial lodestone unlock display, and panel edges are now accepted alongside guide content, map-area loading, and mining arrival/bars. No visual check remains pending for this repair batch. Next work is the remaining skill ports from the earlier milestone.

## September 12: mining arrival timing correction - accepted

User confirmed yellow stamina and blue ore-progress bars work, but reported swinging **before reaching** the rock. Live clicks targeted copper113146 at3229,3148 (1x1) and113148 at3230,3147 (2x2). The server reached the correct edges. Actual950 animation/client analysis showed that sending the first mining sequence alongside the final movement can block client interpolation; see [audit](protocol-analysis/mining-arrival-950.md).

Fixed `Native950Interactions.processSkillApproach` to retain the pending object interaction while the current frame contains walking/running or teleport movement, even when its server route queue has just emptied. The final movement is published first; the original ActionManager starts the skill on the following stationary frame, matching910 RouteEvent timing. Already adjacent clicks start normally. The shared object approach also covers woodcutting, fire/bonfire and furnace interactions. No cache flags, rock footprints or rewards were changed.

The new actual-cache regression failed before the correction and passed afterward: both rocks with Run off/on, cancellation between arrival and action start, adjacent restart, bars, original mining rewards/depletion/save capture. Full suite: **1011 passed, 2 skipped (1013 discovered)**. Mining298ticks/779frames; wood/fire452ticks/1009frames; smelting89ticks/237frames; launcher17checks passed. Details: [validation](protocol-analysis/validation-mining-arrival-2026-09-12.json).

Installed engine SHA256: `abc4f2dabc96f8b7fae48b9b8056f06358931c5794e7977786681374e01bd08f`. Started server25188 and Vulkanclient20012 with `-Valthyron -Collision -Vulkan -LumbridgeNpcs -DevTools`; log PID records are authoritative. Backup of previous engine/sources, bridge, latest saves and logs: `implementation-backup/2026-09-12-mining-arrival`.

**Live acceptance, September 12:** after retesting the installed mining arrival fix, the user confirmed: "so much better. it works well." Mining approach timing is now visually accepted; the stamina/progress bars were confirmed earlier. Next live checks are the skill guide and Um/lodestone journeys, followed by the remaining skill-port work.

## September 12: mining, guide, map areas and seven basic skill ports - before arrival correction

Implemented, installed and launched in the isolated950 project. **Full910 skill/content parity is still incomplete.** The original947 and910 projects were not edited. Read [PLAYTEST-950.md](PLAYTEST-950.md) for player commands and supported workflows; [validation](protocol-analysis/validation-housekeeping-skills-2026-09-12.json) records checks and process identities.

Repairs:
- Mining now waits for collision-valid arrival, uses13 correctly bound950 pickaxes/animations, and publishes yellow stamina plus blue ore-progress bars with cancellation removal. Clay depletion/regrowth, full-bag/level/tool checks and last-slot bonus handling are tested. Old steel/mithril/adamant/rune pickaxes need current IDs45467/45494/45521/45548. Generic gem-rock levels/rewards and specialist mining remain later work.
- Skill guides now use native Hero window0, Skills page varbit18995=2, 1477:715â†’1448:3â†’1218:0â†’1217. All29 skills map correctly; client-owned category/sort handlers remain intact. The guide is session-owned and closes on other activities. Removed unsafe global guidemount state; restored the three-argument development command API.
- Map areas are decoded from the actual950 index23/group3 chunk-label RLE data joined to config2/83 identities.869areas,5197squares,332608chunks and all29lodestones are verified. Um814, Wendlewick857, Anachronia762, Karamja674, Ashdale4; ordinary mainland474. Fixed freshUm-loginâ†’mainland retaining814; debugarea/sweep state is per player.

New ordinary skill paths:
- Fishing16methods and Cooking45recipes retain the originalAction classes, tables/cadence/burn logic. ActualNet/Bait/Cage/Harpoon menus, collision approach, bait/space/level checks, fire Use/Cook choices, quantities and cancellation work. Cooking keeps original0.4 baseXP multiplier.
- Fletching, gemCrafting, herbcleaning/mixing/grinding share243 recipes derived from original910enums. Atomic inventory exchange, retained tools, level checks, quantities and XP use the existingActionManager/Skills/save infrastructure. Native1188 production choice/count menus use verified replies.
- Prayer21bone/ash offerings reuse originalXPtables with atomic consumption and verifiedanimations/effects.
- Smithing12ordinarybars reuse originallevels/XP and current950cache ingredientstructs. Furnacearrival and repeatedreach checks work. Forging/metalbank are not included.

Validation: **1011passed, 2skipped, zero failures**;17launcher/bridge checks. Actual-cache tests passed originalWorld/UI/Rewards/WoodcuttingFiremaking plus all new skills, native encrypted inputs/output, XP and save capture. All29lodestones passed31fullHomeTeleport journeys including freshUm session return. In-game visual checks are pending the user's response; do not claim pixel-level or manual acceptance yet.

Installed engine SHA256: `f4dcd345e14ccae06a1ffc6488da58104f4cdd0d392f9a5ce4b53e71ec50b773`. ServerPID18092, VulkanclientPID18764 at deployment; logs/PIDrecords remain authoritative. Start flags: `-Valthyron -Collision -Vulkan -LumbridgeNpcs -DevTools`. Backup includes pre-edit sourceZIP/runtime/bridge and pre-deploy savedcharacters/logs at `implementation-backup/2026-09-12-housekeeping-skills`.

Next: finish manual mining/guide/Um checks, then broaden Crafting and Smithing forging, implement native production/item-on-object support, and port remaining skills through original action/controller infrastructure. Toolbelt, perks/contracts/invention, quest/specialist recipes and full world NPC coverage remain separate work. NaturalNPCs still use the existing Lumbridge scope; `;;npc327` supplies a temporary beginner fishing test spot.

## Earlier milestones (historical snapshots)

## Cache name lists and diagnostic spawns â€” latest update

The actual950 cache was dumped into [items.txt](dumps/items.txt), [npcs.txt](dumps/npcs.txt) and [objects.txt](dumps/objects.txt): **63,414 / 32,762 / 140,252 definitions**, including unnamed entries, sorted by ID with no decode errors. Item note/template names resolve from the same cache. Run Export-950CacheNames.ps1 to regenerate them; hashes and coverage are recorded in dumps/export-report.json.

Added **;;npc <id>** and **;;obj <id> [type] [rotation]** at the player's exact current tile, retaining the loopback Native950 DevTools gates. Object shape is selected from the cache by default; explicit types0â€“22 and rotations0â€“3 are checked. Occupied/removed object slots and large footprints touching walls are refused. NPCs use exact-cache definitions and existing world/region/viewport/combat registries. Repurposed/new IDs have instance-specific visual admission and cache-name Examine; they cannot invoke unrelated910 content. Unsupported combat remains refused.

Spawns are temporary: diagnostic NPCs clear when the last player leaves (128 maximum), objects last until restart or removal by game logic. Existing supported interactions still apply. See [guide](protocol-analysis/diagnostic-spawns-950.md).

Validation: **947 passed, 2 skipped (949 discovered)**; actual-cache spawn checks passed with7 encrypted frames; existing world regression and17 launcher checks passed. Engine SHA-256: 27427e7451bce46c24b2f41fd72c3cc0454da6a835c77519302423f6ce7b84d2. Backup: implementation-backup/2026-09-10-diagnostic-spawns. Server9600 and Vulkan client25800 were started with the usual flags; runtime PID records remain authoritative. Live in-game rendering is pending the user's check. See [validation](protocol-analysis/validation-diagnostic-spawns-2026-09-10.json).

## Item command â€” previous update

`;;item <id> [quantity]` adds the requested item to the backpack; quantity defaults to1. `::item` also works. Examples: `;;item 1511 10` for ten logs, `;;item 1351` for one bronze hatchet. This uses the existing loopback-only development-command opt-in and authoritative inventory insertion. Invalid IDs/quantities, stack overflow and insufficient capacity grant nothing.

Current950 cache identities can now be carried and banked independently of the partial910 loot identity table, including valid noted items, and restore through a fresh catalog. This does not enable unported item actions or equipment. The existing inventory wire range remains1â€“65534; charges/custom attributes are outside this command.

Full suite: **932 passed, 2 skipped (934 discovered)**. Actual-cache grants and fresh-catalog restoration passed for coins995, logs1511, tinderbox590, abyssal whip4151 and noted bones527. Engine SHA-256: `0ea101acd8dceb259815a665564ceb243b825f52ecc1e51dd73a78f0351d9079`. See [validation](protocol-analysis/validation-item-command-2026-09-10.json). Backup: `implementation-backup/2026-09-10-item-command`.

## Woodcutting and firemaking â€” previous milestone

Implemented and deployed in the isolated950 project using original910 Woodcutting, Firemaking, Bonfire, ActionManager, item containers, Skills, World/Region and WorldTasksManager. Ordinary trees through elder and ten hatchets are supported; logs and XP, depletion/regrowth, Light, tinderbox-on-log in both directions, repeated bonfire Use, fire expiry and ashes pickup are connected. `;;nxt skilling` supplies missing bronze hatchet/tinderbox and returns to the Lumbridge banker without changing levels or erasing items. The automated test used tree38787 at3228,3267.

Full suite: **924 passed, 2 skipped (926 discovered)**. Exact installed jar passed **377 engine ticks / 841 encrypted frames**, including tool/capacity/cancellation guards, actual collision routing, native object updates, both item-use directions, bronze hatchet Wield/appearance/Remove and exact skill XP save capture. World and reward regression checks, cache preflight, Kotlin compilation and17 launcher checks passed. **Live skilling rendering is pending the user's check**; server and Vulkan client are running. Prior combat pursuit, loot, floating XP, skill circles and pickup were explicitly confirmed by the user.

Engine SHA-256: `10f9f998126535720efd597db87d0f00da8adb10f8968321b5d6ab4e418d3d0c`. Runtime PID records in logs remain authoritative (launch snapshot: server10744, client22552). Backup: `implementation-backup/2026-09-10-woodcutting-firemaking`, containing the accepted combat jar, bridge classes, saves and prior logs. Launch flags remain `-Valthyron -Collision -Vulkan -LumbridgeNpcs -DevTools`.

See [skill guide](protocol-analysis/skilling-milestone-950.md) and [validation](protocol-analysis/validation-skilling-2026-09-10.json). Object add/change11, remove26 and item-use69 were derived from the actual950 client; cached placement transforms survive stump/regrowth. Chopping uses the verified cache-linked Lumberjack animation role because old ordinary910 sequence IDs were repurposed. Optional pets, invention, contracts, custom/quest/minigame trees, protean logs, portable fires and bonfire HP bonuses remain separate ports. Native toolbelt defaults remain unverified; backpack tools work.

User acceptance (2026-09-10): pursuit, NPC loot, floating XP, skill icon progress circles, and ground pickup into inventory all confirmed working. Woodcutting and firemaking are now implemented as described below.

Updated 2026-09-10 after the woodcutting and firemaking milestone. **Full 910 feature parity is not achieved.**
Previous handoffs/builds are retained under `implementation-backup/2026-09-10-stability` and `implementation-backup/2026-09-10-effects`, with the pre-chat-fix runtime/logs in `implementation-backup/2026-09-10-chat` and the pre-force-correction runtime/logs in `implementation-backup/2026-09-10-force-arrival`.

## Combat pursuit, loot and XP - previous

Implemented and deployed using the existing910 framework: player attack cancellation is separate from NPC retaliation; the NPC follows through Entity.calcFollow and returns home when combat ends. Ordinary drops reuse NPCDropTableRolls/NPCDropsDataParser plus World/Region/FloorItem lifetimes. Take uses the existing pathfinder, controller/account checks and real inventory storage. CombatDefinitions.giveXp and shared Skills calculations now award and save combat XP; the actual950 XP popup interface is initialized with its cache-default layout and resize state.

Full suite **866 passed, 2 skipped (868 discovered)**. Final-cache melee check passed449 owner-thread ticks/1,531 encryptedframes, including five NPC fights with original-table owned drops, pursuit, exact-home return, combined level-up appearance/HP, death and respawn. Final packaged rewards check passed78 encryptedframes/5 real pickup movementticks, covering owner/public/latejoin/rebuild, quantity, Take, inventory/removal and native XP updates. World regression, cache preflight, Kotlin build and17 launcher checks passed. The user subsequently confirmed pursuit, loot, floating XP, skill progress circles and ground pickup into inventory.

Current engine SHA-256:`0e1f7183b27bea5f587039742fff59c1ca479315a824f4369600051bb5c90f29`. Backup:`implementation-backup/2026-09-10-combat-rewards` contains the prior runtime jar/bridge, saved characters and logs. Runtime PID records in logs are authoritative (launch server15240/client25720). Launch flags and Lumbridge spawn scope remain the same. The actual950 client uses a256-tile scene; ground coordinates use that native origin even though the existing server interest radius still uses104tiles.

See [milestone guide](protocol-analysis/combat-rewards-950.md), [validation](protocol-analysis/validation-combat-rewards-2026-09-10.json), [original drop reuse](protocol-analysis/npc-drops-reuse-950.md) and [ground protocol evidence](protocol-analysis/ground-items-950.md). New loot can be carried, banked and saved; unported item actions, ranged/magic, abilities, boss scripts, custom death perks and complete910 feature parity remain later work.

## Generic NPC combat - previous

The six-NPC allowlist is replaced by a shared cache/server-data resolver. **1,500 melee NPC definitions qualify automatically, including 489 multi-tile profiles**. Cache metadata supplies identity, size, combat level, Attack option, cadence and available ratings; concrete server rows supply HP, skill levels, exact maximum damage and respawn timing. 990 eligible rows explicitly lack an attack animation and fight with that animation omitted. This is not full NPC behavior parity: ranged/magic, boss scripts and missing/invalid profiles remain separate work.

Full suite **789 passed, 2 skipped (791 discovered)**. Actual-cache fights for chicken, goblin, man, cow and giant rat passed 436 accelerated ticks and 1,368 encrypted frames, including death/respawn; world regression, preflight and17 launcher checks passed. The user subsequently reported combat otherwise working, with missing pursuit when walking away; that is addressed by the latest milestone above. No individual Man/spider rendering claim is inferred. The prior blue-zero and 40-second goblin respawn checks are user-confirmed.

See [generic combat guide](protocol-analysis/generic-npc-combat-950.md), [coverage](protocol-analysis/generic-npc-combat-coverage-950.json) and [validation](protocol-analysis/validation-generic-npc-2026-09-10.json). Previous engine SHA-256:`7f008a0ca7d52e1a56ed23d241ecea086bc3c605babb279b9b56785d37499632`. Backup:`implementation-backup/2026-09-10-generic-npc-combat`. Runtime PID records in logs remain authoritative. Existing launch flags and Lumbridge spawn scope are preserved.

## Basic melee milestone - previous

Basic native 950 melee is implemented, installed and running. The user confirmed automatic attacks, good animations, 100 damage with the red sword icon, changing health bars, NPC death/removal and safe player recovery. The user also confirmed visible goblin respawn after about 40 seconds. The user confirmed the blue numeric zero correction and visible goblin respawn after about 40 seconds. The complete automated suite passed **759 tests (2 skipped; 761 discovered)**. Actual-cache checks passed approach, blocked-wall isolation, typed damage/HP displays, the banker equipment kit, NPC death/respawn and safe player recovery. The prior Cook/movement regression, startup cache preflight, Kotlin build and 17 launcher checks also passed.

Launch with `Start-950Test.ps1 -Valthyron -Collision -Vulkan -LumbridgeNpcs -DevTools`. In game, `;;nxt combat` moves beside a supported goblin; choose Attack. Unarmed or the banker bronze kit works. At that earlier build, walking cancelled combat and XP/loot were not yet connected. The latest milestone above supersedes those limitations. Death still keeps items and returns to Lumbridge; ranged/magic, abilities and broader combat content remain later work. Do not enable the legacy NPC combat or death callbacks wholesale.

See [combat guide](protocol-analysis/basic-melee-950.md) and [validation record](protocol-analysis/validation-melee-2026-09-10.json). Latest installed engine SHA-256: `5a0a2e49ea547f773344de87dad1565c75464ac10f98796766683157dd9c68c4`. Pre-combat runtime/logs/saves: `implementation-backup/2026-09-10-basic-melee`.

## Scope and runtime

All changes belong to `<project>`. `AstraNXT` is the working 947 reference and `Valthyron-PS` is the original 910 reference; both remain read-only. The paired cache is `950RevTest/cache`.

The real 950 Vulkan client connects to OpenNXT for cache, login and lobby. Kotlin `Valthyron952Handoff` transfers the game socket to the Java `Valthyron952` engine. The optional bare OpenNXT backend does not exercise this gameplay path.

```powershell
.\Start-950Test.ps1 -Valthyron -Collision -Vulkan -LumbridgeNpcs -DevTools
```

`-LumbridgeNpcs` enables verified legacy data spawns only in region 12850; `-DevTools` enables loopback-only development commands. Both are opt-in. Type `;;nxt` in ordinary game chat for help, or use `;;nxt banker`, `cook`, `effects`, `clear`, `bar`, `force`, `combat`, `status`.

Read `logs/server.pid.json` and `logs/client.pid.json` and verify process identities before stopping anything. PID values in notes are launch snapshots, not current authority. The pre-combat Cook correction used engine SHA-256 `32cb9aabc9b98bea9dcb8737590986db88c2c577a75fb6b14560d703ef11aa97` (historical launch: server PID12508, Vulkan client PID15780). The generic NPC combat section above and its validation record describe the current build. Cache startup verification remains enforced. On the preceding build, the user authenticated into World 1 and confirmed movement seems fine after testing `;;nxt banker`, `;;nxt force`, subsequent walking and banker interaction. The server log corroborates repeated two-tile moves, ordinary walking, bank reopening and transfers. The user also confirmed the corrected Cook shortcut and greeting. Completing the old dialogue then entered an unported combat instance and caused a disconnect/reconnect failure. The latest build fixes that boundary; the user confirmed the complete dialogue works without crashing after fresh login.

Live banker checks passed on the preceding build: bank opening, deposit five logs, Withdraw-X two, withdraw remaining three, Talk-to portrait/options, Never mind, dialogue reopening and walking cancellation. Original inventory counts were restored. The same session passed the corrected `;;nxt banker` command, Cook greeting/options and both portraits, dialogue reopening after world-map close, overlapping player effects, and a full green HP bar. These visual results are recorded separately from automated packet tests.

That live force test exposed a persistent two-tile display offset. The native client uses its final forced XY as a logical/path base during interpolation, so the old ordinary arrival delta moved it again. The deployed correction aligns the queued final XY, rebases the force mask, and tracks the recipient's base through waypoints and cancellation. The user confirmed the corrected movement after fresh login; this manual result is separate from byte-test evidence. The Cook shortcut also targeted a trapdoor; the deployed destination is the clear adjacent tile3208,3215, with an actual-cache invariant. Its command retest passed by user confirmation.

An earlier Computer Use session was stopped by physical Escape; the current user offered to perform acceptance manually. Native bulk typing had been ignored by this client, while individual key presses worked.

## Current implementation

- Player graphics now reach all four native slots through a running-cache identity gate. The effect survey found 6,962 identical 910/950 definitions, 297 changed and 2,005 new. Clear-all/per-slot semantics, delays and height packing follow the 950 parser. The NPC bridge shares the identity gate. Model rendering is still a separate client check.
- Player forced movement uses the native 20 ms clock and immutable endpoint snapshots. Its first packet queues final XY at WALK speed, preserving rendered position, then rebases the force mask to that queued base. Per-viewer tracking prevents duplicate XY arrivals while retaining plane changes and normal movement for viewers who missed the original mask. Cancellation corrects position before its stationary mask. New NPC additions wait during active force movement; retained updates/removals continue. A newly visible player waits only its original force-mask frame. Server waypoint timing remains authoritative at 600 ms tick resolution. See the movement evidence for the queued-path and rendered-position distinction.
- Ordinary HP bars 0/3/4 are verified against exact cache identities and included in player and NPC updates. Custom/timed bars remain refused. Basic ordinary melee hits now use verified, viewer-aware marks and life-point scaling. Other legacy hit forms remain refused.
- Lumbridge's data population admits 93 of 123 legacy rows. The other 30 are refused by the actual 910-to-950 identity table. The development banker remains separate. Native NPCs have movement/interaction presentation. The generic resolver now admits 1,500 eligible melee definitions with stats, retaliation, death and respawn. Unsupported profiles and drops remain outside combat admission.
- The preceding stability milestone fixed all typed player mask writers, NPC animation/facing/hit writers, Run `1465:15`, map `1465:11`, HP varp 13537 and the strict 950 settings/map/dialogue/quantity cache bindings. It regenerated the actual 910-to-950 entity identity table; the inherited 947 table is no longer used for 950 admission.
- Nonzero legacy tint conversion and custom graphics flags remain explicit refusals. Transparent colour clearing is supported.

Details: [milestone guide](protocol-analysis/engine-effects-and-lumbridge-950.md), [effects](protocol-analysis/player-effects-950.md), [movement](protocol-analysis/player-force-movement-950.md), [bars/hitmarks](protocol-analysis/hitbars-hitmarks-950.md), [roadmap](PORTING-ROADMAP-950.md).

## Live chat correction

The first real `;;nxt banker` attempts exposed an inherited framing error: Actions read a second packet length after transport had already removed the sole native length. This rejected opcode 87 and caused reconnection. Public/private chat (87/72) and text/name replies (17/53) now consume their actual bodies. Native allocator/sender evidence and literal wire fixtures are recorded in [chat framing](protocol-analysis/chat-framing-950-derived.md). Regression tests now include full encrypted input through the real command handler and exact status output. Real-client `;;nxt banker`, `effects`, `bar` and `force` commands now reach their handlers without reconnect. The forced-movement visual issue is separate from input decoding.

## Cook completion crash correction

The complete Yes conversation previously started the unported ImpossibleJad combat instance.
It queued an invalid dynamic-map destination and inserted a legacy boss outside the native
roster; the move phase failed on region0 and that leftover boss blocked subsequent logins.
The 950 Cook now ends safely before progress changes or instance entry. Controller admission
blocks direct/reconnect entry, and legacy NPC construction/registration is guarded before
world mutation. This does not implement the combat miniquest. See
[cause and safeguards](protocol-analysis/cook-instance-admission-950.md).

The existing x save was valid at3208,3215,0; no account edit/reset was needed. Crash logs,
pre-fix runtime and an unchanged save backup are retained under
`implementation-backup/2026-09-10-cook-instance`. The fixed full dialogue passed automated
and actual-cache checks; the user confirmed it works without crashing after manual login on the latest build. The user then authorized the next milestone: basic RS2-style combat without abilities.

## Previous Cook/effects validation

Combined Java suite: **709 discovered; 707 passed; two skipped; zero failures/errors**. The new movement, graphics, bar, scope and local-command tests are included. The skipped tests are not claimed as passes.

Real-cache preflight passed with verification enforced. `Native950UiAcceptance` passed 37 encrypted inbound actions and 430 parsed outbound frames, including settings/map/run regression. `Native950WorldAcceptance` passed scoped spawn accounting (199 rows, 147 admitted, 52 refused), outside-region exclusion, teardown/repopulation, native player/NPC viewport framing, graphics/bar/force bytes, the queued final-position publication, unchanged server origin at publication, and real world-thread arrival without duplicate recipient movement. The final probe log is `logs/world-acceptance-cook-completion.log`; it also passes the actual Cook full Yes conversation, safe ending and reopening without a position/progress/NPC mutation. These probes use temporary state and no authenticated account; they do not establish client rendering.

The preceding real-client checks confirmed World 1 entry, all six Settings tabs rendering, Escape closing/reopening Settings, mute checkbox toggling/restoration, map open/close, eating shrimp without disconnect and Run toggling. **The user confirmed manual world-map dragging works.**

Cook/effects visual checks are recorded in `protocol-analysis/validation-effects-2026-09-10.json`; current melee checks are in `protocol-analysis/validation-melee-2026-09-10.json`. Do not infer visual results from byte tests.

## Build and verification

```powershell
.\Stop-950Test.ps1
.\Build-Valthyron952.ps1 -Tasks test,jar -Deploy
.\Build-950Lobby.ps1
.\Start-950Test.ps1 -Valthyron -Collision -Vulkan -LumbridgeNpcs -DevTools
```

The engine builds with bundled/configured JDK 8 and runs beside OpenNXT on JDK 25. Kotlin overrides must be rebuilt after deploying the engine jar. The live classpath is `patches/classes;OpenNXT/runtime/lib/*`.

Read both `logs/server.out.log` (engine/UI routes) and `logs/server.err.log` (transport/SLF4J exceptions). Startup runs `com.rs.tools.modern.Native950CachePreflight` before opening the server. Do not disable cache verification to turn a failing test green.

The isolated world probe runs either from `Valthyron952` or with the absolute `-Dvalthyron952.data=.../Valthyron952/data` property, with its built/deployed jar and runtime libraries on the classpath, passing the absolute `950RevTest/cache` directory. It starts only an ephemeral daemon world and embedded transport, no listener or account persistence.

## Next milestone

Extend the working basic melee encounter with combat experience and a verified ground-drop/pickup loop, preserving stack counts and ownership. Targeting, basic animations, damage, death and respawn are already implemented for the admitted creatures. Add projectile/zone effects only when their 950 wire layouts are established. Keep the rest of the old content fenced until its full interaction loop has been checked. Broader shops, skilling, quests, social systems and instances remain later work.
