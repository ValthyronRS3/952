# World-object utilities: water sources and common bank chests

Implemented against the installed OpenRS2 cache **2721, build 950.1**, on 29 September 2026. This pass reuses the native object approach, controller permissions, bank, inventory transactions and production menu.

## Water sources

The existing source census accepted only vial item uses through the general water helper, and the visible **Fill** option had no native object-click route. `Native950WaterFilling` now supplies six container families through that option. Bucket, jug, incomplete watering-can and incomplete waterskin item uses select their own family. Vial uses retain their existing menu. Existing automatic bowl item uses remain with `Native950QImpCatcherWater`; clicking the water source itself also offers bowls.

| Input | Output | Base XP | Cadence |
| --- | --- | --- | --- |
| Vial 229 | Vial of water 227 | 0 | 1 tick |
| Bucket 1925 | Bucket of water 1929 | 0 | 1 tick |
| Jug 1935 | Jug of water 1937 | 0 | 1 tick |
| Bowl 1923 | Bowl of water 1921 | 0 | 3 ticks |
| Watering can 5331, 5333–5339 | Watering can (8) 5340 | 0 | Existing 1-tick local cadence |
| Waterskin 1831, 1829, 1827, 1825 | Waterskin (4) 1823 | 0 | Existing 1-tick local cadence |

All **22 item definitions** are SHA-256 pinned in `water-filling-950.properties`. Cache production records verify category, primary ingredient, quantity, level and zero XP. Watering-can production uses cache material 6797, a synthetic ingredient; the implementation consumes only the pinned real can IDs. There are **16 incomplete input IDs**. Filled, noted and unrelated inputs are not accepted. Alternatives combine mixed incomplete doses into one Make-all family.

Each completion rechecks player readiness, the still-present object, exact source identity and pathfinder-confirmed adjacent reach. Removed scenery, walking away and submitting an old Make-X selection after moving all cancel without consuming another container. Existing transactional inventory exchange allows a full backpack of empty containers to fill in place. Bowls now use the same three-tick delay for the first and subsequent completions when started by the new Fill menu.

The existing **23 source IDs** remain the allowlist: 11661, 14352, 14353, 24161, 24214, 26945, 34496, 34547, 34579, 36781, 45299, 66664, 67063, 67270, 85042, 95604, 96497, 96498, 96499, 96500, 99779, 110282, 114248. The installed-map census confirmed at least one actual current placement for **all 23 IDs**, including the Lumbridge furnace trough, Grand Exchange fountains, Falador pump and Edgeville well. Their existing source pins are still enforced.

Sources consulted directly through web browsing:

- [Water source](https://runescape.wiki/w/Water_source): both using a container and clicking Fill; adjacency; the six ordinary container families.
- [Bucket of water](https://runescape.wiki/w/Bucket_of_water), [Jug of water](https://runescape.wiki/w/Jug_of_water), [Bowl of water](https://runescape.wiki/w/Bowl_of_water): conversions, zero XP and published production times.
- [Watering can](https://runescape.wiki/w/Watering_can): eight-dose capacity, source refills, real dose IDs and zero Farming XP. Its refill tick count is unspecified.
- [Waterskin](https://runescape.wiki/w/Waterskin): four-dose capacity and dose identities; source filling is also documented by Water source.

Timing limits: no retail timing is claimed for can/skin refills. The wiki lists a zero-tick special case for creating a single bucket of water; this action keeps one tick for a bucket, including a one-item batch. No unverified filling animation was added.

## Common bank chests

`Native950Bankers` already routed Bank, Collect and Load Last Preset from. Most common chests instead use **Use**, and only a few special whitelisted IDs could open a bank. `Native950BankChests` admits precisely the following 19 wiki common variants, pinned by raw current-cache object definition. `Native950Bankers.objectService` sends their actual Use slot to the existing BANK service. This also handles the slot-1 menus of Gamers' Grotto and Heist, whose lack of Last Preset previously prevented their recognition as banking scenery.

| ID | Wiki variant / example | Installed cache sample |
| --- | --- | --- |
| 20607 | Gamers' Grotto / Clan Wars | 3003,9679,0 |
| 21301 | Neitiznot | 2334,3808,0; four chests in sampled region |
| 42192 | Soul Wars | Sample region 8748 unavailable to this static map probe |
| 43807 | Exam Centre / Everlight / Yeti Town / Dream of Iaia | 3362,3358,0 |
| 79036 | Lumbridge Market / Burthorpe training camp | 3215,3257,0 |
| 83634 | Castle Wars / Death's office / Deathmatch / War's Retreat | 2447,3085,0 |
| 85341 | Artisans' Workshop | 3061,3339,0 |
| 89398 | Heist lobby | 2592,1063,0 |
| 90271 | Cabbage Facepunch Bonanza / Gamers' Grotto | 2992,9702,0 |
| 92225 | Barbarian Assault | 2537,3572,0 |
| 96775 | Champions' Arena | 3188,9770,0 |
| 97884 | Mazcab | 4321,825,0, type 11 |
| 100955 | Invention Guild | 6169,1052,0 |
| 102510 | Blast Furnace | 1948,4957,0 |
| 104002 | Waiko / Tuai Leit | Sample region 15134 unavailable to this static map probe |
| 106235 | Memorial to Guthix | 2280,3559,0 |
| 114750 | War's Retreat | 3299,10132,0 |
| 115427 | Archaeology dig sites / Rimmington | 3363,3397,0 |
| 127271 | City of Um | 1150,1804,1, type 11 |

**17 of 19** identity samples were also located directly in the installed map. Soul Wars and the Arc retain valid cache definitions and wiki identity evidence; the static region probe could not load those two sample regions. Runtime still requires an actual visible, reachable world object. No placement is invented or spawned by the feature.

Bank behavior continues through the existing `boothService`, `Bank.openBank`, bank PIN handling, range checks and controller click permission. No bank items, balances, presets or limits are changed. Collect and Last Preset continue through their existing service owners.

Excluded from the new Use behavior: Manor Farm upgrade chests, Fort Forinthry chests, May's Quest Caravan, Menaphos tiers, temporary/event chests, decorative chests, treasure/reward chests and variants with unverified extra access requirements. Existing specialised owners keep their routes. In particular, the implementation does not infer banking from an arbitrary Use label or from a name substring.

Identity and behavior source: [Bank chest](https://runescape.wiki/w/Bank_chest), including its explicit version/ID/location/menu table, read from the project's existing saved wiki text `temp/skills11p2/wiki/Bank_chest.wikitext`. Direct requests to that page were denied by the web browser, and a fresh API fetch was unavailable because network sockets were restricted. This source was checked against current cache definitions and map placements instead of treating its listed coordinates as current automatically. [Transcript:Bank booth](https://runescape.wiki/w/Transcript:Bank_booth), saved in `temp/top50/wiki/r7-reach/Transcript_Bank_booth.json`, documents the shared bank/collect/preset service behavior.

## Validation

Both isolated, current-cache acceptance programs passed with the current native dispatcher and navigation overlay. They decode real ISAAC-encrypted input through `Native950Interactions` in an in-process player fixture, with no server listener, account persistence, restart or deployment.

- `Native950WaterFillingAcceptance`: all 16 input conversions, no XP, first-completion timing, a full 28-slot inventory, mixed dose Make-all, exact item-family selection, wrong/full/noted inputs, invalid quantities, stale menu range, removed source, walking cancellation, encrypted Fill and jug-on-source routes.
- `Native950BankChestsAcceptance`: all 19 pinned identities and every option slot, invalid option bounds, excluded special/decorative IDs, encrypted Use on 83634/20607/115427/89398, bank close on walking, and controller veto.

Evidence files:

- `temp/worldobjects-utilities/cache-evidence.tsv`: item production records and all source menus from the current cache.
- `temp/worldobjects-utilities/bank-definitions.tsv`: current chest definition census and raw hashes.
- `temp/worldobjects-utilities/map-evidence.tsv`: installed-map samples above and every existing source ID.
- `temp/worldobjects-utilities/acceptance-direct.log`, `acceptance-integrated.log`, `bank-acceptance.log`: passing helper and encrypted-route checks.

The parent task owns the final combined build, preflight and regression script. This pass does not claim visual client verification or coverage of every world object.

## File inventory and integration

New runtime files: `Native950WaterFilling.java`, `Native950BankChests.java`, their two acceptance programs and resources `water-filling-950.properties`, `world-bank-chests-950.properties`.

Modified runtime files owned by this pass: `Native950HerbloreWater.java` (container use dispatch and per-batch checks through the new helper), `Native950Bankers.java` (pinned common Use routing and startup verification).

Read-only evidence tools: `Valthyron952/tools/worldobjects/WaterUtilityCacheProbe.java`, `BankChestCacheProbe.java`, `UtilitySceneProbe.java`.

Parent-owned integration in `Native950Interactions.java`: `Native950WaterFilling.accepts` in skill admission, Fill dispatch to `choices(player, object, -1)`, and mode 12 passing `action.sourceItemId()` to `Native950HerbloreWater.choices`. Parent-owned preflight verifies both new helpers.
