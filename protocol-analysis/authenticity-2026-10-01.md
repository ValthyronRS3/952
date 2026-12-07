# RS3 authenticity work - 1 October 2026

## Current delivery

Final deployed build: **DF500D01D2B38FBB01FE378807458BCB9E40E1F1729046C24CE9C81A04E74F6F**, PID34784, started2026-10-02T07:20:34.5253440Z. All three listeners are healthy. The built and deployed JAR hashes match. Original files and eight prior runtime snapshots are retained under `backups/authenticity-20261001`; player profiles and the source cache were preserved.

Delivered improvements cover rune pouches and nexuses;104weekly shop stock rules; Grace of the Elves, dark facet, Seren spirits and skill portals; luck potions; crystal trees and mining/crystal geodes; Brooch of the Gods storage and divine blessings; ancient effigies, Minas donation and lamps; and triskelion assembly, treasure rewards and the native Reward Chest. Details and source revisions follow chronologically.

Final validation: **3,663 tests, zero failures/errors, two skips**, complete cache preflight, targeted cache-backed regression batches, and separate smoke tests against the exact deployed runtime classpath. Deployed smoke results: AncientEffigy155 and Triskelion95. The below-level30 lamp correction is included in this final build.

Review artifacts: `tools/authenticity-20261001/change-manifest.json`, `final-runtime-health.json`, `deployment-eighth-hashes.json`, and the `validation` directory. Every new gameplay family uses pinned selected-cache definitions; public Wiki responses and their revision IDs are retained beside the tools.

### Known remaining authenticity gaps

- This is an improvement pass, not a claim of complete retail parity. Unimplemented quest/reputation systems still limit some portal/nexus gates and two skill-portal destinations remain withheld.
- Triskelion money-tree-seed probability and luck adjustment are unpublished and remain omitted. Elite/master clue rewards inherit the host's incomplete clue content. Mining geodes do not yet grant statue rocks because the statue/collection-bag system is absent.
- Crystal-tree shard layout/base geode chance and some spirit timing use documented approximations. Spirit countdown/jingle presentation and the Brooch's specific combat-XP exception remain missing.
- Rune-pouch contents currently follow the host's typed death custody; retail PvP contents-loss rules still need integration.
- Effigy Assist System and a dedicated audit of legacy incubator-star Effy behavior remain. Ordinary dragonkin lamps enforce the miniquest gate. Below30 XP follows the detailed Wiki XP page; the main page contains contradictory old trivia.
- Native packet/UI bindings are tested, but this session did not manually inspect the live desktop client rendering. Brooch inspection currently uses the host's paged menu/chat. Triskelion uses real interface168; its generic item-grid publication is server-authored, not recovered from a retail packet trace.

The entries below are a chronological work log; later corrections supersede earlier checkpoints.


[Private account-usage detail omitted.]
Initial balance: 4,279.2131; 02:35 UTC balance: 4,172.19005.

Working directly in Valthyron952 (not a Git checkout). Originals for edited existing files are in backups/authenticity-20261001 with their original relative paths. No real player saves or original cache files have been edited. This is a chronological log; deployment records and final status appear below.

## Active change: native rune pouches

Current wiki source revisions and wikitext: tools/authenticity-20261001/rune-pouches-wiki.json and individual wikitext files. All 27 small/large/grasping colour variants fetched from the Wiki API. Current April 2026 capacity is INT_MAX per type, not the obsolete 16,000. Grasping requires equipped state for a 25% complete combat-bill saving chance.

New production files: Native950RunePouches, Native950RunePouchCosts, Native950RunePouchTooltip. Hooks in Native950ItemState (backward-compatible version 4), TemporaryAttributes, Native950Skilling, Native950Production, Native950Magic, Native950CombatRuneCost, Native950Interactions, Native950Containers, Native950EquipmentActions, Native950ItemVariables. New test and paired-cache acceptance: Native950RunePouchesTest, Native950RunePouchesAcceptance.

Implemented so far: per-instance contents, exact sealed/filled IDs, use-rune filling, checking/retrieving, integer-safe capacity, partial retrieval, equipped empty-pouch fallback when backpack is full, stored rune payment priority, all-or-nothing spell/recipe bills, grasping combat saving, item metadata through existing bank/death/save machinery, native four-slot tooltip derived from CS5828 -> CS13776 and enum11885.

Validation in progress: initial compile passed. First unit failures were test catalogue setup, followed by cache-free test UI refresh; both corrected. Third focused build/test is running. Real cache acceptance has been authored but not run yet. Tooltip pin resource uses Native950QuestPinFile numeric keys/count.

Remaining immediate work: run/fix tests and paired-cache acceptance; verify real save reload, equipment empty-pouch lifecycle, controller mutation/veto; add pouch crafting/dyeing and inspect spell HUD availability; broader regressions and deployment after coherent validation. Filled-item dropping currently refuses special state in the existing generic drop system; do not claim it is implemented. Bank Retrieve-runes action still needs routing. Wiki PvP contents loss needs deliberate integration (current typed death custody preserves contents with the pouch).

## 03:10 UTC checkpoint

Pouch implementation now includes native Make menus (30/100 thread and grasping upgrades), dyes/cloth, bank Retrieve runes, saved disk reload and per-instance identity preservation. 69 focused tests passed; paired-cache encrypted acceptance passed 178 checks (validation/pouches03). Full suite ran 3,642 tests: 15 failures, 2 skipped, all current traces in existing shop dataset assumptions, cache-free UI seams and class scanner; investigate separately, not yet claimed baseline. Added filled-pouch drop/pickup custody and small-pouch destruction support; tests running.

[Private account-usage detail omitted.] No deployment/restart yet.

## 03:28 UTC checkpoint

Pouch drop/pickup and confirmed small-pouch destruction added; focused pouch/drop/destroy tests pass. Pouches04 acceptance: pouch178, bank and native production pass; two mistakenly requested nonexistent acceptance class names produced runner-only ClassNotFound failures (not production failures). Separate combat regression passes: rune cost41, staff rune saving93, ranged/magic718, Pernix104.

Next feature: Nexuses. Wiki explicitly says all nexus types share character-wide storage; this is feature tag222, not item metadata. Current source snapshots: nexus-wiki.json, nexus-more-wiki.json. Implemented five-resource INT_MAX store, presence-gated costs, fill/retrieve/check, bank retrieval, native container974 publication, soul-forge 55 Crafting/115XP recipe and portal attunement. Existing Fortified Bones and Haunting Vigour passive logic retained. Current Kili Row quest predicate follows existing native quest support (unimplemented quests currently open); not claiming new Kili quest implementation.

Native CS6468 swaps inventory cache options1 and2, unlike ordinary rune pouches. First paired-cache nexus acceptance found Fill sent as Wear; corrected nexus-specific mapping with source pins for2833/6468. 14 nexus unit tests plus30 pouch tests passed before this menu fix; rebuild in progress. Nexus paired-cache acceptance not yet passing.

[Private account-usage detail omitted.] Deadline remains07:26:25 UTC. No deployment or real-save edits.

## 03:50 UTC checkpoint

Nexus acceptance now passes60; regression passes necromancy472 and rune pouches178. Latest full suite (unsandboxed to resolve Java8 Windows real-path scanner access) ran3661 tests with8 failures: seven cache-free presentation fixtures and one outdated shop-row count. The scanner failures were sandbox access, not source defects. Cache-free HarmonyPillars/Prifddinas UI guards and isolated SkillGuide fixture verification override address those seams; targeted rebuild underway.

Meilyr merchants20285/20286 now route to new retailstore2198, removing their duplicate claims from legacy26/126. The13 wiki rows include powerburst/bomb vials and140 water-vial packs; all definitions already covered by shop pins. Adjusted exact data counters and merchant acceptance counts, preserving all other stores.

Current shop research: public wiki API snapshots restock-wiki.json, dailyscape-wiki.json, rune-shops-wiki.json. Added shop-weekly-restock-950.properties with90 rows whose explicit old/new caps are exactly sevenfold and match shipped data. Native950WeeklyShopStock adds the old daily quantity at UTC boundaries to the new cap, with validation against pinned item+store data. Ali bloodrunes100->2100 was omitted as an ambiguous rate. Other rows, including Meilyr waterpack40->140, retain existing policy pending better evidence. NativeShopShelves offline catch-up now extends to seven days and counts each crossed boundary. New unit/paired-cache acceptance authored; not yet verified.

[Private account-usage detail omitted.] No deployment/restart or real-save edits.

## 04:03 UTC release checkpoint

Full test suite passed:3663 tests, zero failures, two skipped. Shop rules now104 verified rows across15stores, generated only from explicit16March2026 seven-day update blocks and exact sevenfold before/after caps matching current stock. Current source archive all-shops-wiki.json contains196 public wiki pages. Ambiguous/non-sevenfold rates remain unchanged.

Final source/classpath acceptances: weekly shop1264, rune pouches178, nexus60; complete cache preflight passes with the new features explicitly included. Merchant acceptance2523 checks/632 encrypted inputs opens257 identities; Meilyr fixture now proves Plague's End refusal before completion then allows purchases. Economy regression272 checks/17inputs passes all10blocks. Its stale ore-box base-level assertion was corrected using current Template:Ore box mechanics revision36763077: temporary Mining boosts increase capacity; expiration preserves excess stored ore and prevents further fill until capacity returns. Production ore-box behavior unchanged. Meilyr real-cache prices match all13 wiki rows; pack sell-back is correctly disabled despite generic client value.

Server33916 identity checked against workspace record and creation time; only three listeners, no active connections. Built jar and startup cache verification pass. Deployment script backs up old runtime/classes/logs, aborts on any new connection, stops only that server, rebuilds overrides and restarts. Deployment currently in progress; not yet claiming restart success.
Deployment succeeded: lobby rebuilt, full startup preflight passed, server PID27956 bound127.0.0.2:43650. Built/deployed jar SHA25615FAA028E93FDC84B8F977258B2A4A86F86AA5C581AEF45470F3BC7B286B3428. Old runtime/classes/logs backed up at backups/authenticity-20261001/deployment-first. Next investigation: Grace of the Elves, explicitly absent in Native950DivinationPorter.

## 05:03 UTC Grace batch, not deployed yet

Implemented Grace of the Elves44548/44550, using existing per-item charge/UUID save codec, 500 capacity and account Dark Facet53921 unlock (tag223) to2000. First wear confirms binding; charging/first portal attunement also bind. Inventory signs including activated remaining charges can charge one/all, with warn/consume/never overflow settings. Disabled toggle and max-capacity tooltip use pinned global fields35985/52157; item charge field30214. Added explicit native UI variable bindings and cache enum16703 for Dark Onyx Core Combine. Facet recipe85 boostable Invention,2000XP,2ticks, one53920, seven stored Seren components(index54/cache124),10onyx,5crystaltoolseeds. Light Form, Superheat Form and Chronicle Attraction all halve drain; facet uses a free-drain scheduler path rather than a zero interval. Confirmed charged destruction clears exactly that item; charge changes invalidate old confirmations.

Grace porter stages destination and necklace debit together: ordinary bank, metal bank, Archaeology material storage; ground Other-category pickups; Mining/Woodcutting paired stone/wood spirit transactions debit one charge per primary batch. Existing active signs retain precedence; Grace is fallback when none has charges. This ordering is a compatibility choice, not a newly verified wiki precedence claim. Generic porter batches remain all-or-nothing per item reward.

Seren spirit26022: first eligible gathering XP per minute10%,30-second lifetime, character-owned visibility across a short relog, capture preserves action, attraction potion auto-collect. Rewards use current rare/super table, tier2/3/4 exclusions, tier4 Vecna/HSR. Luck evaluated on capture (equipment/relics/insignia); HSR1/640 subtable is explicitly the wiki estimate, not a confirmed rate. Not claiming newly implemented luck potions or enriched Pontifex progression. Bank/backpack/floor fallback preserves noted state; bank destination normalizes note IDs. NPC countdown bar and spawn jingle are not implemented here.

Shared Max Guild skill portals92239/92240: tag224, native vars25054/25055, separate choices shared by necklace and physical portals; initial A free without garden access, second requires15 mastered skills at garden. Retune100000 minus10000 per5skills99, minimum50000; same target free.15 static destinations supported including real Deep Sea arrival2135,7106 next to cache boat110591 at2136,7105 (wiki151,130 uses map-local origin). Crystal-tree dynamic network, Menaphos VIP reputation and Anachronia Farmers' Market unlock remain explicitly unavailable. Other quest gates use the existing native quest convention. Physical mapped portal route, personalized models, necklace teleports, unboostable Divination, boostable Deep Sea Fishing access, high-bit second portal projection and actual fees tested.

Acceptance: Grace60; Seren1917; portal25; adversarialGrace17; existing DivinationCacheBoost199. Full suite found only four Native950BindingsTest failures: fake cache missing the new verified varbits. Fixture now contains exact definitions, pending rerun. Runtime remains first release PID27956.

[Private account-usage detail omitted.] Deadline07:26:25 UTC still active.

### 05:07 UTC � Grace release deployed

Full offline test/jar build passed: [3663, 0, 2] (tests, failures, skipped). Final real-cache preflight passed. Final acceptance batch passed Grace60, custody17, Seren1917, portals25, Prayer22, wood spirits53, Mining81 checks. The exact prior server had no connected players; runtime and patches preserved in `backups/authenticity-20261001/deployment-second`. Restarted only workspace server; PID11524, created05:07:03 UTC; TLS/game listener confirmed in startup log. Built and runtime jar SHA256: C411AE2E86636EFFA29B144108F08D290958F833D6F60B4F062EF8C02D4AD3F8.

### 05:34 UTC � Luck potions and crystal trees (pending final release checks)

Current Luck potion36972322 / Enhanced luck potion36320838 now drinkable: pinned37963/39820, tier2/3, single dose leaves vial or follows discard-vial setting. Uses tag225 remaining6000 game ticks; offline time does not expire them, unlike most potion timers. Highest luck tier wins. Applied to Seren spirits and metamorphic geode chance. Native buff structs33985/34527, CS4252/11073 derive matching timer variables; no invented countdown UI. Atomic item/effect exchange; one dose under reentrant callbacks. Fixed unrelated tick-based features invalidating Grace overflow confirmation: compares the relevant Grace/active-porter state plus exact inventory/equipment snapshot instead of unrelated feature-state identity. Luck acceptance22 checks; existing potion and Seren acceptance pass.

Crystal tree37179106, shard36609040, geode37128444: seven actual mapped inactive87533 + active87535 trees (Dark Wizard tower cache location2929,3332 differs from current wiki map marker). UTC two-hour periods, deterministic pseudorandom per-window selection so restart cannot reroll; configurable world seed `valthyron952.crystalTreeSeed`. Active shard87536..38 / depleted87539..41, boostable94,350XP, wiki cut-chance70000/ratio18500 through existing hatchet/skill formula and ordinary gathering hooks. Shared shard twelve-minute life from first successful chop,39-second regrowth; old object identities retire on period changes. Shards sit outside actual blocked5x5 tree base and skip existing scenery. Crystal portal dynamically follows active tree, aborting a trip if its destination rotates. Look-at uses native operation5, verified nearby scene object, direction hint or heavens message.

Explicit approximations: exact runtime shard layout is not authored in cache, so a square perimeter outside the blocked tree base with cardinal gaps is used; unpublished base geode rate uses pre-existing nest approximation1/256 per attempt. Confirmed sentinel5/7%, Brooch20%, scrimshaw300/400% additions apply; rabbit-foot/cape unknown rate boosts are not invented. No new spawn sound has been guessed. No logs means no mandatory free inventory slot; geodes fall to the ground for30 seconds unless Grove/wood box collection accepts them.

Geode29558 Shatter and cycling Shatter-all, bank backpack operation8 param1264, full inventory replacement. One reward: seed32206 (current weapon seed, NOT old4207)2/1000; next missing triskelion fragment5/1000; otherwise gems relative3:3:6:6:2. Rare selections precede gem selection, preserving exact rare odds; conditional gem weights are stated here. Rejected reward retained on same item identity until accepted. Crystal tests1086, geode10; expanded existing Woodcutting29118 (19 families219 locs20 hatchets) pass.

Portal landing audit fixes three obstructed targets to adjacent verified walkable tiles: Jadinko3034,9230; Zanaris2411,4434; idols2949,2978. All15 static arrival tiles tested. Physical portal Other Destination now opens native fairy-ring784 and reuses shared history/gates/free world teleport, verified by actual encrypted input; portal42 and existing fairy-ring229checks70inputs pass. Menaphos VIP and Anachronia farm remain unavailable because host unlock systems are absent.

Full regression build currently running; this batch is NOT yet deployed. Live runtime remains second release PID11524. [Private account-usage detail omitted.]

### 05:40 UTC � Third release deployed

Updated the unit family fixture with exact crystal94/350XP/chance70000/ratio18500/no-log values. Full tests+jar passed, final real-cache preflight passed. Final probes: crystal1086, geode10, luck22, portals42, Woodcutting29144, Grace safety17. Exact idle local server safely backed up in `deployment-third`, then restarted as PID31780 (2026-10-02T05:40:02.3343230Z). Jar SHA256 5C6BBB81E6FA28801E16751B9E3C925D3A496E75EA3CB1FE9F683CDDF6F37FB0. Brooch research has begun; no Brooch implementation is part of this release.

### 06:04 UTC � Brooch implementation and verified checks

Brooch of the Gods revision37128451 / Divine blessing37118187. New50462 first-wear confirmation binds to50464, presets cannot silently bind. Tag226 version1 stores account-owned empty decorated/exquisite urns (18 types) and incubated effigies (4), max1000 each; persists across losing the brooch, replacement, and disk save. Backpack use-to-store and Inspect withdrawals, equipped Inspect lists counts. All nine urn skills and four effigy types activate from worn storage; banked partials resume first and stored effigies suppress urn filling. Fixed existing effigy empty activation to use atomic exchange, plus same-type bank retrieval documented in wiki patch history. Storage/activation use exact source and equipment snapshots, reentry guard and controller veto checks.

Divine blessing27228: unlocked Invention, first eligible non-combat XP per minute10%, owner-only visibility,30s expiry, action-preserving capture, spirit attraction auto-capture. Four materials of one type:99% uniform22uncommon,1% uniform33rare, all55 names/definitions validated. Component cap100000 follows existing native material overflow behavior. Wiki-reported combat-XP exception with Prayer-on-death remains unimplemented. NPC countdown/jingle not added. Inspect uses the existing native paged menu/chat rather than a newly reverse-engineered retail storage screen.

New real-cache acceptances: Brooch143, adversarial13 (including encrypted NPC capture). Existing regressions: urn lifecycle72, Cooking urns49, Farming urns39, Fishing effigy19, Seren1917. Full offline test+jar build passed. Complete cache preflight currently running; release not yet deployed. Source/cache pins and API revisions are retained under tools/authenticity-20261001 and resources/native950.

### 06:03 UTC � Fourth release deployed

Full tests and real-cache preflight passed. Exact idle server backed up in deployment-fourth and replaced. New PID19652, created2026-10-02T06:03:05.3697310Z, game bind confirmed127.0.0.2:43650. Built/deployed SHA25696F7B61C10CD0201337AFE9264F161E6A4D204FE2849DC9F84429D683C76482B. No player saves edited. Next work: metamorphic geode omitted main rewards, timed mixed-type Open-all and exact half-percentage luck tiers.

### 06:18 UTC � Geode release verified, deployment pending

Metamorphic geode37173150 now has all14 equal main categories, represented by39 exact weighted outcomes (total33600): includes effigies, First Age coin, elite/master clues99:1, sequential triskelion fragments, noted concentrated alloy bars1..10, enriched bars, hydrix tips25..50, all24 equal dragon equipment outcomes, onyx dust/onyx9:1 and existing spirits/ore. All item definitions pinned. Guaranteed strange/golden rock remains unavailable because the native statue/collection-bag system is absent; granting untracked rocks would not supply that activity. Some main rewards, such as elite/master clues, retain existing host-content limitations.

Open-all now replaces mining with an interruptible action, opens all three mining geode types one every2ticks, and stops if inventory custody changes. Single Open preserves selected slot, permits last-item replacement with full backpack, and retains rolled reward on refused delivery. Bank backpack op8 uses exact same transaction. Luck uses highest existing tier0..4 with exact1%,1.5%,2%,2.5%,3% upgrade chance. Charged insignia acceptance updated from stale2% to its tier3=>2.5%; exhausted remains2%.

First Age coin44819 explicitly alchemisable despite being untradeable, current high1000000/low666666 (confirmed rendered wiki infobox; raw cache value1m is obsolete). Real high/low spell casts validate items/runes/coins/XP. Full test+jar and complete cache preflight pass. New geode33624, FirstAge actualcasts, existing Mining, Luck22, Insignia33 pass. Broad MagicFourthPass reaches an unrelated Confuse fixture failure, reproduced identically using original unmodified MagicUtility from backup; tracked as pre-existing, not suppressed. Brooch runtime remains PID19652 until deployment completes.

### 06:18 UTC � Fifth release deployed

Idle workspace runtime backed up in deployment-fifth; new PID27904, created2026-10-02T06:18:01.8177790Z. Startup preflight and game bind succeeded. SHA256DD8523DA0209B5DCD24F3321F56A465C77951B2329FF9ACA28A62788D35CEB1E. This includes geode rewards/cadence/luck/coin fixes; ancient-effigy work below is not yet deployed.

### 06:29 UTC � Ancient effigies implemented, awaiting final build

Wiki Ancient effigies37088939 and stage pages37132046/47/42, Dragonkin lamp37124364, Antique lamp37006776. Investigate18778..18781 selects one of8canonical skill pairs; per-instance charges1..8 plus existing UUID codec persist the pair and keep bank rows separate. Requirements91/93/95/97 accept visible boosts, XP15000/20000/25000/30000 uses direct reward XP with no skilling bonuses, final18782. Each next stage chooses a different pair (uniform remaining7). Native menus confirm selected skill and retain exact source identity; stale/reentrant callbacks cannot duplicate advancement or XP. Observe/bank initialization fixes uninvestigated copies; geode open action includes newly generated effigy state before its next inventory snapshot.

The initial lamp formula change recorded here was corrected in the final source audit at07:17: below30 uses the next-level XP difference; level30+ uses floor((L^3-2L^2+100L)/20). Native1263selection remains. Lamp transaction consumes exact instance only with valid XP/invention state. Effy1/100 requires Rebuilding Edgeville key292 complete and not previously unlocked. Historian Minas5931 at museum offers first-backpack-effigy donation with cancel/stale guards, giving antique18783; Rub grants5000 to base-level50+ skill. His other dialogue remains available when not carrying an effigy. No Assist System or new instant right-click skill operations added (paired cache only provides Investigate). Native lamp bank restriction uses existing param59.

Actual-cache acceptance149 checks: encrypted progression/skill choice/Minas, all64stage/pair/side combinations, boosts, XP, item identities, bank/save/reload, quest-gated Effy and callbacks. Geode33624 passes after lifecycle integration fix; existing bank and DndPass2(251) pass. Full test/jar build in progress. [Private account-usage detail omitted.]

### 06:49 UTC � Sixth release deployed; banking and magic regression resolved

The full build/test run and complete cache preflight passed. Ancient-effigy acceptance now153 checks, including actual encrypted Deposit-All preserving three independent choices/UUIDs. NativeBankCatalog and BankPresets239 also pass after aggregating multiple effigies into distinct bank rows. Deployment-sixth backed up the idle runtime; PID28588, created2026-10-02T06:49:01.2028540Z, jarSHA2566426E12AE52D45DD1DB11ED6632E20BC4AB82B8E89850E0458FC31390661EDBE. All three listeners verified healthy at07:10. No player saves edited.

The previously reported MagicFourthPass failure was isolated: its synthetic goblin was placed behind a projectile-blocking obstacle. Diagnostic output proved available=true, rune cost valid, standard book active, line-of-sight=false. The fixture now chooses a clear tile with projectile visibility; the complete acceptance passes with production combat checks unchanged. Its outdated LIMIT text was corrected to describe the actual test scope rather than incorrectly denying later Magic HUD/projectile implementations.

### 07:10 UTC � Triskelion treasure implemented; final build running

Sources: Triskelion Treasures37188994 and Crystal triskelion37044392, saved API responses/wikitext. Native950Triskelion and Native950TriskelionUi plus148 cache pins. Assemble combines all available sets of28547/28548/28549 into28550 with10.5CraftingXP per key; Locate is actual backpack op7 and describes the Fremennik cliff. Open and key-on-object both use actual rockface84472 at2787,3585. The cache models it behind a blocking cliff wall, so the approach is fixed to the walkable western tile2786,3585; distant/counterfeit rock faces are refused.

Published13 main categories sum907, with exact1/907dragonstone armour,3/907onyx,3/907dragon tool and6/907new fruit seeds. Main loot includes all herbs/seeds/charms/spirits, primal spirits, magic logs/key pieces and sequential triskelion fragments. Guaranteed5dragonstones and elite/master clue99:1, independent effigy1/64. Unpublished money-tree-seed rate and tier3luck adjustment are deliberately not invented and remain missing. Existing host limitations of elite/master clue content remain.

Reward custody is feature tag227, version1, bounded16id/quantity rows with note preference. Key consumption and durable reward ownership commit together; refused attempts retain their initial roll. Reopening recovers unclaimed loot without spending another key. Cache168 is the actual Reward Chest with native TakeAll18, BankAll27, Abandon9, Close39, toggle70; grid35 uses the verified generic inventory renderer150 and a session-owned publication on reward container99 (16 transmitted slots), not a fabricated interface. The grid binding/container choice is server-authored, not a recovered retail triskelion packet trace. Note field47707(base9514bit0) and its15104/5/6scripts are pinned. Live client visual rendering has not been manually verified.

Claims partially fill backpack/bank and atomically reduce the ledger. Note/certificate links are verified; effigies receive independent saved identities, including replacing placeholders in a full bank. Stale UI, walking away, forged row IDs, controller mutations and reentrant calls cannot duplicate rewards. Abandon requires its explicit in-game confirmation. Current95check acceptance covers encrypted assembly/Locate/key-on-rock/UI buttons, all13rewardcategories, codec/relogin, full720slot bank, stack caps, placeholders, rejected attempts and callbacks. Full build/test and cross-feature regressions pending; this feature is not yet live at this timestamp.

### 07:14 UTC � Seventh release deployed

Final full suite:3663 tests,0failures,0errors,2skips. Complete cache preflight passed. The final-cross-feature batch passed all8acceptances: Triskelion95, AncientEffigy153, Geode33624, RunePouches178, Nexus60, SkillPortal42, BroochSafety13, and MagicFourthPass. Runtime backed up in deployment-seventh; PID14332, created2026-10-02T07:14:20.9371950Z, SHA2567DBA03F87C404CD00DF35D726613A340430988B31F75A984305CF8D9F69A1192. Game43650 and web8950/80 listeners verified.

### 07:17 UTC � Final source audit: low-level lamp XP correction

Fetched the explicitly transcluded Dragonkin lamp/XP subpage, revision37054188, rather than relying on the main page's contradictory old trivia. The XP specification/table gives a full next-level difference below30 (83XP at level1,91 at2,204 at10), and the cubic formula only from30 onward. Corrected Native950AncientEffigies.lampXp to honor that boundary and the skill-specific XP table; the incubator helper delegates to the same function. The prior all-level formula was incorrect and is superseded. Actual native lamp confirmation and boundary tests now pass155checks; existing DndPass2 passes251. Full rebuild running before the final deployment.

The final source audit also confirms rockface84472's exact2787,3585placement (Rock face37188995). Money tree seed36780126 lists triskelion chests as a source but still supplies no numerical rate, so that missing reward remains explicit. Existing incubator-star Effy behavior is separate legacy code and still needs a dedicated authenticity audit; this pass gates Effy correctly for ordinary dragonkin lamps.

### 07:22 UTC — Final release and deployed-artifact verification

Deployment-eighth contains the corrected below30 lamp rule. PID34784, created2026-10-02T07:20:34.5253440Z; SHA256DF500D01D2B38FBB01FE378807458BCB9E40E1F1729046C24CE9C81A04E74F6F. Startup preflight passed. Built/deployed hashes match; game43650, web8950 and80 listeners verified, no startup fatal/exception/error lines found. Two separate disposable JVMs using the EXACT runtime classpath (patches/classes plus OpenNXT/runtime/lib/*, no development build classes) passed AncientEffigy155 and Triskelion95. Fixture teardown can emit closed-channel log warnings; the live server startup logs do not show those failures.

The complete final build again ran3663tests,0failures/errors,2skips. Source/resource/test manifest records119changedfiles (90game,21resources,8tests),72with original-file backups and47newfiles. The final source/resource manifest, deployed hashes, test totals and runtime health are saved under tools/authenticity-20261001. No additional feature work is pending for deployment.

### 07:26 UTC — Authorized work window complete

Stopped at the five-hour time limit (02:26:25–07:26:25 UTC). [Private account-usage detail omitted.] Final PID34784 remained alive with all three expected listeners and no startup error matches at the closing check. Final build, deployed-artifact smoke tests, hashes, source manifest, backups and remaining limitations are recorded above. No further changes or scheduled follow-up work are running.
