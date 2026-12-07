# Round 6 stream `worldnav` - audit (22 September 2026)

Scope (SYNTHESIS section 6, stream 7): goals #1 (generic object navigation), #20 (fairy rings), #21 (spirit trees and
other transports), #15 (quest ingredient gathering) and #30 (Wilderness wall crossing only; the Wilderness bounds belong
to `vitals`). Baseline `029136b`, branch `r6/worldnav`.

Paths are relative to the worktree (`temp/top50/wt/r6-worldnav`, = `Valthyron952/` subset). `S:` =
`game/com/rs/game/player/client/`. Cache evidence was produced read-only by the new probe
`tools/worldnav/WorldnavScan.java` (modes `scan`, `near`, `free`, `route`, `reach`, `pin`, `varbit`, `stack`,
`partners`); the whole-map scan covers all 5,173 map squares. Wiki pages are cached under
`temp/top50/wiki/r6-worldnav/`.

## (a) Defects a player hits

| # | Defect | Evidence | Wiki |
|---|---|---|---|
| D1 | **"Climb top" / "Climb bottom" are refused everywhere except the four Lumbridge-castle table rows.** `S:Native950ObjectNavigation.climbKind` (`:113-119`) knows Climb-up/Climb-down/Climb/Ascend/Descend only, so the Mill Lane Mill ladder (36795 `Climb up|Climb top` @3164,3307,0; 36796 `Climb|Climb up|Climb down` @plane 1; 36797 `Climb down|Climb bottom` @plane 2) answers option 2 with "That object action is not available yet". The option census (`reports/probes/navigation-option-census-950.tsv`) counts 8 spellings: `climb top` (25 placements), `climb bottom` (25), `climb top floor` (42), `climb bottom floor` (38), `climb-top` (12), `climb-bottom` (12), `top floor` (3), `bottom floor` (3). | probe `near 3166,3306,-1,4`; `scan-stairs.tsv` (76 top/bottom placements) | *Mill Lane Mill*: three floors, hopper and controls on the top floor |
| D2 | **Underground Climb-up lands in the void.** `S:Native950ObjectNavigation.climb` (`:160-183`) guards only plane bounds, so an underground (y >= 6400) Climb-up with no table row moves the player to plane+1 of the dungeon. Of the survey's 630 such placements (`out/r6s-world-probe-src/underground-climbs.tsv`), the new `partners` probe finds **282** with a down-going climb object at the same tile one plane up, **59** with one within 4 tiles (Keldagrim stairs, the off-map "Steps" 76097 at 2259,7731, the Lighthouse Dungeon ladder - real multi-plane dungeons), and **289 with no way back down anywhere near the arrival** (Dwarven Mine rope 45077 @3012,9831, Port Sarim rat-pit ladder 32015 @2962,9651, ...). The bare "Climb" dialogue's "Climb up" choice reaches the same method. | `out/r6-worldnav-work/partners.log` | retail ladders always have their other end at the arrival |
| D3 | **Stiles cannot be climbed.** 112215 `Climb over` (27 placements, 13 around Lumbridge/Draynor farms incl. Fred's farm 3199,3286) and 85080 (Falador farm, 2) and 91457 (Gnome Stronghold, 3) are claimed by nobody -> "not available yet". Round 3 filed them as decoration because gates also join the fields. | `scan1.tsv` | *Stile (Fred's farm)*, *Stile (Falador farm)*, *Stile (Catherby)*: "Agility info" level 1, xp 2; *Stile (Tree Gnome Stronghold)*: level 1, 61 for the northern river stile; *Shortcuts* list: "None / 3" (conflict recorded, object pages followed) |
| D4 | **Spirit trees are not wired** ("helper exists, nothing calls it"). The six fixed trees are placed with `Talk to|Teleport` - 68973 @2460,3447 (Stronghold), 68974 @2543,3168 (Village), 1317 @2553,3257 (Battlefield), 1317 @3186,3509 (Grand Exchange), 1317 @2417,2848 type 11 (Feldip), 92994 @2267,3368,**1** (Prifddinas) - but no native claim exists; `content/.../SpiritTree.openInterface` is reachable only from the legacy `ObjectHandler:5555`. `Native950SpiritTreeD` is only unit-tested by direct instantiation. Its table also contains player-grown destinations (Port Sarim, Etceteria, Brimhaven, Manor Farm) whose map objects are varbit patches (8338/8382/8383/114572 on varbits 64/66/68/45329) and a Prifddinas tile (2275,3371,**0**) that is a blocked tile - the probe shows plane 0 is `mask 0x40060100`, the city floor is plane 1. | `world-probe-rings.log`; `free` probe | *Spirit tree*: locations table (2542,3169 / 2462,3444 / 2557,3259 / 3185,3511 / 2416,2851 / 2338,3109 / 2275,3371), hub rules, player-grown trees |
| D5 | **Fairy rings DIS, DLS, DJS, AIS are missing** although the 950 map places them exactly at the wiki `{{Teleport map}}` pins: DIS 14082 @3092,3137,0 (Wizards' Tower, the early-game ring), DLS 14058 @3501,9821,**3**, DJS 14115 @2130,3369,**1**, AIS 14091 @2030,5982,**2**. The round-1 generator searched around the legacy tiles. `S:Native950FairyRings.load` refuses any table that is not exactly 42 rows and `verifyCacheBindings` any pin file that is not exactly 139 keys. | `world-probe-rings.log`; `free` probe: arrivals 3092,3136,0 / 3501,9820,3 / 2130,3368,1 / 2030,5981,2 are free | *Fairy ring* codes table |
| D6 | **An invalid fairy-ring code is refused** with "That code has no verified fairy-ring destination available." (`:68`). | code | *Fairy ring*: "Entering an invalid code ... will cause the player to be teleported a few spaces away from the main fairy ring in Zanaris." |
| D7 | **The prized dairy cow cannot be milked.** 137437 `Milk|Steal-cowbell` @3263,3277 (type 10, 1x2) - `S:Native950QuestIngredients.kind` accepts only 137442/137443. | `near 3263,3277` | *Prized dairy cow*: "She can be milked with a bucket to obtain a bucket of milk"; *Cook's Assistant/Quick guide* names her |

## (b) Missing content the framework supports

| # | Item | Evidence | Wiki |
|---|---|---|---|
| M1 | **Grand Exchange underwall tunnel** 9311 @3139,3516 / 9312 @3143,3514 (`Climb-into`, type 10 rot 2): the two ends 3138,3516 and 3144,3514 are free, each reaches its tunnel mouth with a zero-length route, and walking between them takes 24 steps. The Falador tunnel (9309/9310) already has Agility rows; the GE one has none. Legacy `GrandExchangeUnderwallTunnel` (910) used sequences 2589/2590/2591. | `free`, `route`, `reach` probes | *Underwall tunnel (Grand Exchange)*: Agility 21, 0 XP |
| M2 | **Wilderness wall crossing.** The 950 map places 54 main-world wall pieces 65076-65087 (`Cross`, 3x2, type 10) at y 3521 from x 2947 to 3274 plus three diagonal type-11 pieces at 3278-3282,3522-3526 (the other placements are off-map copies); 1440-1444 are defined but **not placed anywhere**; the only 23271 "Wilderness Ditch" placements (3392-3393,4545) sit inside a sealed off-map debris square whose tiles on both sides are all `mask 0x40000` (no walkable tile) - so neither can be wired. No native owner exists; the legacy route (`WildernessDitch` dialogue + `Wilderness` controller) is 910-only. The 950 cache itself carries the retail warning: interface 382 component 11 "If you proceed, you will enter the Wilderness. In the Wilderness: Other players can attack you. If you drop items, other players may take them immediately. You will leave no gravestone behind if you die. You can opt-out of PvP by speaking to Vala in Edgeville." with buttons "Enter Wilderness" / "Don't Enter". | `scan1.tsv`, `near 3392,4545`, `r6/survey/iface-index-950.json` | *Wilderness wall*: "Players are required to click on the wall to cross, after which they are presented with a warning prompt"; two safe tiles north of the wall |
| M3 | **Linked flour bins.** Every flour bin whose transform base reads **varp 3193** is the same linked bin: Mill Lane (36880 / hopper 70034 / controls 2718), Cooks' Guild (954 @3140,3449 / 24071 @3142,3452,2 / 24072 @3141,3453,2), Zanaris (52548 @2405,4457 / 70032 @2405,4457,1 / 52552 @2404,4456,1), Mill Road Mill Ardougne (1781 @2632,3383 / 70035 @2632,3384,2 / 2721 @2634,3385,2) and Marigold Farm (136461 @3567,1499 / 136460 @3567,1500,2 / 136459 @3568,1498,2). Only Mill Lane is accepted today (`mill()` bounds `:45-48`). Taverley (67770, **varbit 16630 = varp 3259**, hopper `Investigate`) and Harmony Island (22493, **varbit 9015 = varp 2084**, hopper `Investigate`) do not share varp 3193 in this cache. | `scan1.tsv`, `near`, `varbit` probes | *Flour bin*: all bins linked, 30 pots; *Hopper* |
| M4 | **Pickables.** Flax 2646 (`|Pick|||`, 193 placements) and 67263-67265 (Taverley, 76), cabbage 1161 (848) / 106544 (113) / 22301 (32) / 63788 (24) / 16530 (6) / 11494 (`Pick||||`, 6), potato 312 (699): no native claim. Legacy `Pickables` (910) is 910-only (item 1779/1965/1942, animation 827, cabbage/potato removed for 13 s, flax 3-10 picks). | `scan1.tsv` | *Flax (scenery)*: 1 Farming XP, 3/16 chance the plant disappears, respawn 10 ticks; *Potato (scenery)*: respawns 30 s after being picked; *Cabbage (scenery)*: no XP or respawn published; seeds "Uncommon" with no rate on either page |

## (c) Out of reach or deliberately not done

- **Fairy/spirit gates.** Policy (R6-BRIEF, user default): fairy rings and spirit trees stay ungated. Retail requires
  Tree Gnome Village (and The Grand Tree / The Path of Glouphrie for hubs) for spirit trees, and Lost City + a dramen/lunar
  staff for fairy rings; neither is checked.
- **Player-grown spirit trees** (Port Sarim, Etceteria, Brimhaven, Manor Farm): the map object is a Farming patch
  transform driven by per-player varbits no native Farming code sets, so they are not offered as destinations. Not a quest
  gate - there is simply no grown tree to arrive at.
- **Spirit-tree "Evil tree" topic**: needs the Evil Tree D&D, not ported natively; the Talk-to menu offers Travel/Nothing.
- **Fairy-ring wheel and travel log / spirit-tree interface**: script-driven 950 UIs, unverified; chatbox dialogues stay.
- **BJP / AJQ / CJS** (varbit transform shells) and BJS / DLP / BLQ (not placed): not added.
- **Taverley and Harmony Island mills**: different variables (varp 3259 / 2084) and `Investigate` hoppers; not linked.
- **Cornflour**: sweetcorn in the hopper is only for Recipe for Disaster; not added.
- **Prized cow "Steal-cowbell"** (Thieving 15): out of this stream's scope; stays unclaimed.
- **Seeds from cabbage/potato plants**: the wiki gives only "Uncommon" with no rate - not invented.
- **1440-1444 / 23271**: not placed / sealed (above).
- **Wilderness PvP, Vala opt-in, the Doomsayer toggle**: not implemented; the warning is always shown when crossing north.

## Plan (priority order)

1. D1 + D2 in `Native950ObjectNavigation` (top/bottom walk the object's own stack; underground up-climb needs a partner).
2. D7 + M3 in `Native950QuestIngredients` (prized cow; every varp-3193 mill triple).
3. D3 + M1 + M2: new owner `Native950WorldNav` / `Native950Crossings` with a probe-generated, collision-validated table
   `resources/native950/worldnav-crossings-950.tsv` (both directions per crossing, arrival free with a free neighbour,
   the two sides not joined by a short walk).
4. D4: native spirit-tree owner reusing `SpiritTree.teleports()` rows it can validate, with fairy-ring-style guards.
5. D5 + D6 in `Native950FairyRings` (+4 rows and their pins; invalid code lands beside the Zanaris ring).
6. M4: native pickables (global respawn, no saved state - tag 26 stays unused).

Every new id goes into `resources/native950/worldnav-950.properties` (SHA-256 of the raw definition), verified by
`Native950WorldNav.verifyCacheBindings()`; fairy-ring additions extend the fairy-ring pin file itself. Shared-file edits:
three lines in `Native950Interactions` (claim, approach, dispatch) in the worldnav object region.
