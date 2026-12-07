# TOP50 shops, life items, capes and material catalogue - 20 September 2026

Work in <project>. Continue ROADMAP-TOP50.txt; entry49 is explicitly excluded. The full roadmap is NOT complete. 950OpenSource was not edited. This note supersedes the runtime and next-work sections of HANDOFF-TOP50-CONTINUATION-2026-09-20.md.

## Environment and preservation

Use explicit project working directory and require_escalated for project IO; ordinary sandbox reads previously returned stale content. Preserve existing line endings (CookingTable is LF, most other files CRLF). Build via Build-Valthyron952.ps1 with JDK8. Runtime JDK25. Actual paired cache OpenRS2 2691,950.1,2026-09-07 16:45:24.

User authorized local authentication and account creation for testing, and restarts. Use test z/z; primary x/x remains untouched. Computer Use uses @oai/sky through deferred node_repl, one action then observation. Native chat uses individual press_key; type_text does not work there.

Original shared sources, deployed jar, lobby classes and modern950 profiles were copied to implementation-backup/2026-09-20-shops-life-capes-materials-105127 before integration. Never restore whole historical profiles over current progress. Previous deployment was0C4760D43FE91F09992B27833B6930B5A4FCDF2D177C82EBA321FAEF4CDAAE14. Primary x baseline SHA256:C0EA28D066F5D0E9E0D6DB62657C0697BF7A6CC23F85ABD862259153E3BBA951.

## Implemented scope

### Shops (#3)

Native950Shops explicitly binds24 current NPC identities to coin shops using actual Trade option indices and clear approach. The legacy Aubury553 is now a banker; current Aubury5913 uses option4. Nurmof594 previously opened donor shop159. Gerrant uses current transformed identities. Betty Trade now reaches her full shop while quest dialogue remains available. Five bounded stocks added: Aubury, Betty, Nurmof, Gerrant, Harry. No new world spawns.184cache pins.

Native950ShopTransactions stages exact inventory/coin/pouch/stock exchange and commits only after controller policies and ownership snapshots remain valid. Proven RED previously debited1260coins and stock while controller denied the item. Checks cover stale objects, moved/removed merchant, controller/channel/dialogue/account mode and origin, stock replacement, overflow/capacity and typed-item refusal. Non-GP exchanges and clue purchases are explicitly unsupported. Not all legacy merchants are claimed audited.

ShopPojo copies now deep-copy stock for independent ironman shelves. Canonical NPC mapping cannot be overwritten by alternate rows; iron offset applied once. ShopViewer registry now uses identity keys because mutable stock changed ShopPojo hash and made reopening fail. Master-cape purchase requirements use current cache virtual120 requirements. Shop report records exact stock/identity scope.

### Life sign and portent (#27)

Native950LifeSigns: equipped ordinary Sign of life29290 in pocket17 has priority over carried ordinary Portent of life29292. At native melee/ranged/magic combat death boundary, restore max(1,current maximumHP/4) and consume exactly one item; save a common absolute one-hour cooldown in optional feature tag16. Earlier tags1..15 remain compatible. No new wire opcode or required schema version.

Rescue precedes death escrow/prayer cleanup. It retains prayers and potion state; Abilities.resurrect clears active defensive effect/adrenaline but retains recharge. A later lethal hit during cooldown follows ordinary death. Requires a current bound durable Native950Session. Invalid/over-capacity feature state, modified/stacked items, stale channel, teleport/controllers/PvP/dungeon refuse without consuming. Capacity is validated using FeatureState.capture(player).with(tag16,...) including live mill/bank preference bytes, not only the stored snapshot. Exact-capacity full save and near-capacity refusal regressions pass.

Actual inventory Check cooldown is option3. Environmental/poison/legacy deaths, equipped cooldown operation, resurrection animation/healing splat/buff icon, other life modifiers and sign families remain. No guessed healing splat was retained.

### Cooking and Agility capes (#40)

Native950SkillcapePerks verifies16 real cape variants (8 per skill), including hooded/master/inverted, across19 cache pins. Requires ordinary amount-one cape actually equipped in cape slot and earned mastery. Temporary skill drains do not revoke earned perk. Virtual120 master requirement uses cache-backed requirements. Lookalikes10648/10658 and carried capes do not grant perks. Hooks replace the prior incomplete Cooking list and Agility backpack check. Real encrypted equip/Make-X/course tests:195checks/85inputs.

Other perks and customizer remain. Current cache ColourCustomizer is interface20 with materially different components than legacy; Native950Appearance has no item customization payload yet, so merely opening that UI is insufficient.

### Archaeology material catalogue (#26)

Workbench View stored materials now opens actual read-only477 at1477:735 inside wrapper732,520x420content. Container885 has45 ordinary material slots. Cache enum14058 lists47 identities including2tutorial materials; map each ordinary ID to historical64-slot append-only saved order. No save format, material quantities, transfer/capacity policy changes. Tutorial balances stay saved and withdrawable through existing menu.

Current scripts build categories/tooltips/detail popup. Local detail Close21 stays local; main Close11 is verified. Live balances update885 without remounting. Owner channel and host checks protect replacement windows; walking/logout/death/settled close retire it. Immediate dialogue-close echo is absorbed. Forged catalogue operations cannot transfer items.89cache pins; encrypted actual object/menu test and independent inventory decoder:161checks/9inputs. Existing deposit/withdraw/restoration choices remain. Interactive transfer660, collections, relics and mysteries remain pending.

## Shared hooks and evidence

Root changed Native950Interactions (shop NPC approach, inventory cooldown, material lifecycle), Native950MeleeCombat death boundary, Native950Abilities, Native950Archaeology.showMaterials, CookingTable, AgilityCourses and Native950CachePreflight. New helpers each verify paired-cache pins at preflight. ShopViewer/parser/ShopPojo changes preserve the nonnative transaction branch.

Reports under Valthyron952/reports: top50-shops-2026-09-20.md, top50-life-signs-2026-09-20.md, top50-skillcape-perks-2026-09-20.md, top50-archaeology-storage-2026-09-20.md. Generators/verifiers under tools and evidence under protocol-analysis. Isolated logs retained, including demonstrated failures before fixes. Shared first build exposed eager shop-stock loading during unrelated NPC input unit fixtures; routing metadata was split from priced stock initialization. Unchanged8 combat input tests passed afterward. Shop acceptance also checks in-place amount/price mutations and a competing buyer callback: only the second valid exchange commits; the first stale exchange is refused.

## Final shared release

Initial integrated release8944AFB71FA89A22E415FD4BE579A6257D40DF60023DD810B8E1B2C12832F308 passed1,998tests,0failures/errors,2existing skips; cache preflight and lobby rebuild passed. Actual-cache shared acceptance prefix logs/top50-shops-life-shared-:
- Native950ShopSafetyAcceptance156checks/92inputs/1570frames; ShopAcceptance38checks/404frames.
- LifeSigns4024checks/4inputs/1317frames; DeathLedger28checks; Abilities366checks/35inputs; Potions12checks.
- SkillcapePerks195checks/85inputs; ArchaeologyStorage161checks/9inputs.
- Bank104inputs/4904frames; MoneyPouch399frames; Trade5231checks/83inputs/1616frames.
- InventionArchaeology83manufacture/242restoration recipes,5472ticks/6687frames; ProductionUi102ticks/610frames.

Signed-in z World1 login passed on8944. Material UI was not reached yet: existing archaeology and digsite development shortcuts falsely refused unloaded destination collision. A common move() preparation fix and final redeployment follow. The computer-use helper then exited3221225477 and the client capture went fully black; no new material UI had opened, and no gameplay exception appeared. Client closed cleanly and server recorded z removal. Do not describe that event as a verified material UI defect.

Final deployed SHA256:80AF46A4C663205DFC7178E37C8F88C899D3DF56E6D25D5C5514D765129285DF. Full shared suite again1,998tests,0failures/errors,2existing skips. Lobby rebuilt and all cache preflight verification passed. Final actual-cache Native950WorldNavigationAcceptance also passed (logs/top50-shops-life-final-Native950WorldNavigationAcceptance.log). Jar content comparison with8944 showed only DevelopmentCommands and WorldNavigationAcceptance classes changed; the thirteen successful gameplay acceptances above apply to identical feature binaries/resources.

Common DevelopmentCommands.move now synchronously loads all regions covered by the destination footprint before the existing collision refusal. Coordinates remain unchanged; reply is neutral instead of incorrectly calling every destination the Lumbridge banker/Cook. Cold Archaeology/Burthorpe pass; genuinely blocked Smithing3228,3255 remains refused and needs a separate destination correction. Custom destination-search helpers were not expanded.

Final live z/z World1 check PASS: ;;nxt archaeology reaches3356,3394; real workbench Restore -> View stored materials opens477; all45 category icons/empty counts appear, scrollbar reaches Zarosian materials, Third Age iron detail shows count/required level/source, local Close retains catalogue, main X closes it, and normal walking to3356,3396 works afterward. This validates empty-state rendering; nonzero balances are acceptance-tested, not visually populated. Test z session was closed cleanly; primary x hash unchanged. No test NPCs or objects spawned. Client was reopened for the user.

Observed runtime: serverPID19716, clientPID24656. Inspect pid files/process creation time before later actions; these are not permanent IDs. Server remains running. Build log logs/build-valthyron952.log. Backups include first-integrated-8944.jar plus earlier release/source/profile copies in the directory above.


## Next scope

Continue remaining bounded entries from ROADMAP-TOP50-IMPLEMENTATION.md. Pending large systems include achievement backend, playable minigames, POH/dynamic regions, GE, broader quests/combat abilities and full skill-specific content. No all-roadmap completion claim. For these new systems, interactive Archaeology660 and other cape/sign families are explicit remaining work; do not overwrite verified basic paths or substitute speculative packet/interface IDs.
