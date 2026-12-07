# Summoning — fourth-pass gap audit (skill id 23)

Worktree `temp/skills4/wt/summoning`, branch `skill/summoning`, baseline `c1c2df5`.
Audit date 2026-09-14. Sources of truth: the RS3 wiki (`https://runescape.wiki`) for mechanics, the
read-only 950 cache at `<project>\cache` for identities and stored numbers.
Nothing in this stage changes gameplay; this file plus `reports/summoning-charm-droprates-wiki.tsv`
and the probe logs listed in §5 are the only outputs.

---

## 0. Exhaustive inventory of what is implemented today

### 0.1 Owned source

| File | Lines | Role |
| --- | ---: | --- |
| `game/com/rs/game/player/client/Native950Summoning.java` | 79 | Obelisk recipe list, obelisk predicate, `Renew-points`, Make-X choice list, item catalog entries |
| `game/com/rs/game/player/client/Native950Familiars.java` | 184 | Familiar catalogue (`Profile`), summon, follow tick, renew/recall/dismiss, save snapshot |
| `game/com/rs/game/player/client/Native950FamiliarDialogue.java` | 20 | Owner-only 5-option dialogue (check / call / renew / dismiss / close) |
| `game/com/rs/game/player/client/Native950FamiliarAcceptance.java` | 54 | 367 cache-backed lifecycle checks |
| `game/com/rs/game/player/client/Native950CraftingSummoningAcceptance.java` | 95 | Shared with Crafting; drives all 161 recipes once each |
| `resources/native950/summoning-familiars-950.properties` | 257 | 85 `pouch.<id>` + 85 `npc.<id>` SHA-256 pins + 85 explicit `minutes.<id>` durations |
| `resources/native950/crafting-summoning-assets-950.properties` | 664 | Shared Crafting/Summoning pin file (items, station objects, structs, sequence 725) |

Delegated-to originals: `content/com/rs/game/player/actions/summoning/Summoning.java` (`Pouches` enum,
90 surface rows + Dungeoneering rows), `.../defs/SummoningPouches.java` (82 rows),
`.../defs/SummoningScrolls.java` (79 rows). `npc/com/rs/game/npc/familiar/Familiar.java` (691 lines) and
the `Clayfamiliarclass*` subclasses are the 910 familiar engine; **the Native950 layer deliberately does
not invoke them** — familiar NPCs are plain `NPC`s owned by `Native950Familiars.OWNERS`.
Shared helpers used: `Native950CraftingAssets` (`product()`, `pin()`, `item()`),
`Native950Production`/`Native950ProductionAction`/`Native950ProductionMenu`, `Native950Skilling`
(`canExchangeSlot`/`exchangeSlot`), `Skills.addXp`/`drainSummoning`/`restoreSummoning`,
`Native950SkillProgress` (nested save), `Native950World` tick phase `"familiars"`.

Router hooks (`Native950Interactions`): line 784/854-856 obelisk object options; line 883/924-925 familiar
NPC options; line 1504-1506 inventory `Summon`; line 492 logout. Preflight:
`com/rs/tools/modern/Native950CachePreflight.java:48` calls `Native950Summoning.verifyCacheBindings()`.

### 0.2 Production (pouch / scroll infusion) — exactly what exists

* Source of the whitelist: the **910 enums**, not the cache menu. `recipes()` walks
  `SummoningPouches.values()` then `SummoningScroll.values()` then the fixed id window `25590..25600`.
* Each admitted product is re-read from the cache by `Native950CraftingAssets.product("Infuse pouch"|"Create scrolls", id, Skills.SUMMONING, 725, 2, …)`:
  level = param `2645`, output = param `2989` (default self), output count = param `2653` (default 1),
  base XP = output item param `2697` ÷ 10, inputs = params `2655..2664` × `2665..2674`,
  alternatives = structs `2675..2684`, tools = `2650..2652`. Animation 725, 2-tick delay.
* Admission filters: `id>=17000 && id<19000` (Dungeoneering) and `id>65534` are skipped;
  `ordinaryPouch()` requires empty pouch 12155 **and** one of gold 12158 / green 12159 / crimson 12160 /
  blue 12163 **and** spirit shards 12183 and output count 1; scroll rows require exactly one input that is
  an already-admitted pouch and output count exactly 10.
* Result: **82 pouch recipes + 79 scroll recipes = 161**, asserted by
  `Native950Summoning.verifyCacheBindings()` (`recipes().size()!=161` throws).
  Verified this session: `Native950CraftingSummoningAcceptance` → `PASS: 117 Crafting and 161 Summoning
  recipes; 3044 original engine ticks, 3486 decoded native frames, 278 stat updates.`
* Alternative-ingredient rows already present: Call to Arms ×4 (ravager/spinner/torcher/shifter),
  Petrifying Gaze ×7 (cockatrice family), Titan's Constitution ×3 (fire/moss/ice), plus structs
  16067 (snake hide) and 16068 (flowers) for spirit cobra / praying mantis.
* Every one of the 82 pouch rows was cross-checked against the wiki `{{Summoning pouches row}}` table
  (86 rows) for level, base XP, shard count and charm colour: **only one difference in the whole table**
  (§1 row I-7).

### 0.3 Station (obelisk) handling

`Native950Summoning.isObelisk(o)` accepts an object only if: pinned via `Native950CraftingAssets.pin("object", id, 16, 8)`,
`ObjectDefinitions.name` equals `"Obelisk"` case-insensitively, no transforms, 1..16 tiles each way,
and one of its options is literally `"Infuse-pouch"`. `accepts()` additionally admits `"Renew-points"`.
Pinned and accepted today: **28716, 28719, 28722, 28725, 28728, 28731, 28734, 67036, 94230, 107720, 107728**.
`renewPoints()` requires reach + `Recipe.ready(p)`, refuses when `getLevel(SUMMONING) >= getLevelForXp(SUMMONING)`
("You already have full Summoning points."), otherwise `Skills.restoreSummoning()`.
`inReach()` = `Native950Mining.current(o) && Native950Mining.inReach(p,o)` plus no pending walk step / teleport.
`choices()` lists a recipe **only if the player's backpack holds at least one ingredient that is not
12183/12155/12158/12159/12160/12163**.

### 0.4 Familiar catalogue and lifecycle

`Native950Familiars.profiles()` iterates `Summoning.Pouches.values()`, keeps ids that have a
`pouch.<id>` pin, and builds `Profile{pouchId, npcId, size, level, pointCost, durationTicks, name}` from:
pouch param `74` → NPC, param `394` → level, param `396` → points (stored ÷100 as engine level-units),
NPC param `75` → back-link (must equal the pouch id), NPC `size`, and `minutes.<id>` from the pin file ×100 ticks.
Strict rejects: noted/lent/bound/shard template, `inventoryOptions[0] != "Summon"`, NPC transform,
no models, size outside 1..4, **`itemName.replace(" pouch","")` not equal to the NPC name**,
NPC has an `Attack` option, level outside 1..120, points outside 100..12000 or not a multiple of 100,
minutes outside 1..144.
**85 profiles** (`verifyCacheBindings()` requires ≥ 60; the acceptance asserts exactly 85).
All 85 ids, NPC ids, sizes, levels, raw `396` values and minutes are listed in
`protocol-analysis/summoning-familiars-950.tsv`.

Behaviour implemented:

| Mechanic | Current implementation |
| --- | --- |
| Summon | base level ≥ `profile.level`; current point level ≥ `profile.pointCost`; exact unmodified pouch in the clicked slot; controller allows familiars and not in a native Dungeoneering room; free footprint found by `findSpace()` up to radius 5; NPC spawned first, pouch consumed through `Native950Skilling.exchangeSlot`, NPC removed if the exchange fails; `drainSummoning(pointCost)` |
| XP on summon | **none** |
| Duration | `profile.durationTicks` from the pins file; warnings at 100 and 50 ticks remaining; cleared at 0 |
| Point drain | `drainSummoning(1)` (= 10 displayed points) every 100 world ticks, flat, for every familiar |
| Follow | re-path when > 2 tiles, teleport to a free tile when plane differs / distance > 12 / stuck ≥ 8 ticks |
| Interaction | any NPC option 1..5 that exists opens `Native950FamiliarDialogue` (check time+points / call / renew / dismiss / close); owner-only |
| Renew | consumes another matching pouch from the backpack + `pointCost` again, resets `remaining` |
| Passive effects | **one**: pouch 12029 bunyip heals `maxHitpoints/50` every 25 ticks while within 12 tiles |
| Death | familiar preserved on player death |
| Logout | entity removed, `{pouchId, remainingTicks}` saved; timer paused offline |
| Restricted area | NPC suppressed and timer paused; returns free of charge |
| Save | `Native950SkillProgress` nested section, `Native950Familiars.snapshot/validateSnapshot/restore`, bounds `pouchId ≤ 65534`, `remaining ≤ MAX_TICKS = 14400` |
| Points resource | `Skills` "level" for skill 23 (1 unit = 10 displayed points); client bar varbit 41524 = points × 10 (`ui-bindings-950.json → vars.summoning_points`, scripts 873/874) |

### 0.5 Everything that is *not* implemented (summary; details in §2/§3)

Summoning scrolls cannot be used; there is no special-move point resource; no beast-of-burden storage;
no familiar combat or auto-attack; no forager/`Withdraw` inventories; no familiar passive skill boosts
except bunyip healing; no small obelisks; no Bogrog/Lord Amlodd shard swap; no Summoning shop
(spirit shards, empty pouches, Summoning cape); **no charm drops anywhere in the game**;
no `;;nxt` route to an obelisk; no Follower-details panel.

---

## 1. (A) Inaccuracies — current value vs wiki vs cache

Severity: **H** = blocks or misprices normal 1-99 training, **M** = visible wrong behaviour, **L** = cosmetic/edge.

| # | Item / method | Current value (file:line) | Wiki value (page) | 950 cache value | Sev |
| --- | --- | --- | --- | --- | --- |
| I-1 | Summoning point drain while a familiar is out | flat `drainSummoning(1)` = 10 points per 100 ticks (1 min) for every familiar — `Native950Familiars.java:141` | Total drained over the familiar's life = `summoning level × 10` points, of which the point cost is taken immediately; the rest is spread over the lifetime ([Summoning points](https://runescape.wiki/w/Summoning_points)) | level = param `394`, initial cost = param `396`; e.g. bunyip 68/700 → 680 total, 70 up front, 610 over 48 min ≈ 12.7/min (current gives 480); rune minotaur 86/900 → 770 over 144 min ≈ 5.3/min (current gives 1440, i.e. 3× too fast) | H |
| I-2 | XP for summoning a familiar | none awarded — `Native950Familiars.summon()` never calls `addXp` | "Summoning the spirit wolf gives 0.1 experience" ([Spirit wolf pouch](https://runescape.wiki/w/Spirit_wolf_pouch)); 0.1 dreadfowl, 0.5 spirit terrorbird, 1 jackalope, 5 pack mammoth, 6.4 holy scarab, 7.2 reborn phoenix | Equals the familiar's scroll record param `2697` ÷ 10 — verified on all six samples above (wolf 12425 `2697=1`; terrorbird 12441 `=5`; mammoth 36063 `=50`; scarab 52827 `=64`; reborn 34834 `=72`; jackalope 60474 `=10`) | H |
| I-3 | Obelisk pouch products | 82 (`Native950Summoning.recipes()`); `verifyCacheBindings()` pins the total at 161 | Every pouch on [Summoning pouches](https://runescape.wiki/w/Summoning_pouches) is made at an obelisk | Obelisk menu enum **6932** → sub-enums 6934/6935/6936/6937/3298 list **92** products (10 missing; §2) | H |
| I-4 | Obelisk scroll products | 79 | [Summoning scrolls](https://runescape.wiki/w/Summoning_scrolls) — "These scrolls are created by using Summoning pouches on an obelisk" | Enum **6938** lists **99** scroll records (20 missing; §2) | H |
| I-5 | Root cause of I-3/I-4 | `Native950CraftingAssets.product()` line 55: `if (… d.getCSOpcode(2641,0)!=0 …) return null` | n/a | The elder-charm pouches carry `2641=61` (14623, 31328, 31410, 31412, 31414, 31416, 34852) and the Ancient Summoning binding contract carries `2641=62`, so all eight are silently dropped before any whitelist check | H |
| I-6 | Familiar catalogue size | 85 profiles | 91 surface familiars are summonable from obelisk pouches | Cache enum **1182** slots 1..91 is the ordered surface familiar index; missing 60472 jackalope, 52825 holy scarab, 34852 reborn phoenix, 34137/34139/34141 lesser demons | H |
| I-7 | Phoenix pouch creation XP | 301.8 (cache-derived, correct) | `301` in the [Summoning pouches](https://runescape.wiki/w/Summoning_pouches) table; `301.8` on [Phoenix pouch](https://runescape.wiki/w/Phoenix_pouch) | item 14623 `2697=3018` → 301.8. Cache wins; the summary table is stale | L |
| I-8 | Talon beast duration | 48 min (`minutes.12794=48`) | **49** min ([Summoning familiars](https://runescape.wiki/w/Summoning_familiars) table) | not a cache field; 49 is the odd one out of the 16-minute standardisation | L |
| I-9 | Obelisk recognition | name must equal `"Obelisk"` and an option must equal `"Infuse-pouch"` — `Native950Summoning.java:53-54` | Obelisks are the pouch/scroll stations ([Obelisk](https://runescape.wiki/w/Obelisk)) | Two 3×3 stations are rejected: **136735 "Obelisk"** (`opts=[Infuse pouch, Renew points]`, space not hyphen) and **136736 "Empowered obelisk"** (same options). Neither is pinned | M |
| I-10 | Small obelisks | not handled at all | "Interacting with a small obelisk will fully restore a player's Summoning points, and will heal any damage taken by their current familiar" ([Small obelisk](https://runescape.wiki/w/Small_obelisk)) | 59 objects named `Small obelisk` carry `Renew points`/`Renew-points`: 5787, 29938-29940, 29942-29948, 29950-29959, 44837-44842 (POH), 68237, 74830, 77030, 82053, 94313, 95090-95114, 129848, 138208 | H |
| I-11 | Obelisk product menu filtering | a recipe appears only when a non-charm/non-shard/non-pouch ingredient is in the **backpack** — `Native950Summoning.java:70` | The obelisk opens the full production menu grouped by charm colour | Enum 6932 is exactly that grouping (slot 0 gold, 1 green, 2 crimson, 3 blue, 4 elder, 5 scrolls). Side effect today: Pyrelord (tertiary = tinderbox 590, supplied by `Native950Toolbelt`) can never be listed, and a player carrying only charms + shards + pouches sees an empty menu | M |
| I-12 | Familiar NPC options | every option 1..5 opens the same generic dialogue — `Native950Familiars.handlesNpc/interact` | Options differ per familiar: `Store`/`Withdraw` (BoB and foragers), `Interact`, `Cure` (unicorn stallion), `Restore prayer` (spirit prayer pig), `Talk to` (lesser demons) | NPC `menuOptions` carry those exact strings; BoB capacity is NPC param **379** | M |
| I-13 | Renewing a familiar | dialogue option only | "Players can replenish their familiar's lifespan by using a new Summoning pouch of the same type on the familiar, or by using the Renew button in the Follower details interface" ([Beasts of Burden](https://runescape.wiki/w/Beasts_of_Burden)) | `Native950Interactions.itemOnNpc()` (line 1454) currently answers "has not been ported yet" for every item-on-NPC | M |
| I-14 | Familiar status text | hard-codes the bunyip sentence and "familiar combat, scrolls and carried-item storage are not available yet" — `Native950Familiars.java:109-110` | n/a | n/a — becomes wrong as §2 lands | L |
| I-15 | Offline / restricted-area lifetime | timer paused, familiar suppressed and restored free of charge — `Native950Familiars.tick()` | Not a retail rule; documented in `protocol-analysis/skills-thirdpass-combat.md` as a deliberate local policy | n/a | L (keep, restate) |
| I-16 | Spirit Pig scroll output count | not implemented | "can be made into **ten** Spirit Pig scrolls" ([Spirit Pig scroll (Bacon Blast)](https://runescape.wiki/w/Spirit_Pig_scroll_(Bacon_Blast))) | item 28696 has **no param 2653** → the generic reader would produce 1. Wiki/cache conflict; record both | L |
| I-17 | Scroll table wiki/cache disagreements (implementation follows the cache and is therefore correct) | cache | wiki | cache | L |
| | Spirit Scorpion scroll create XP | 1.0 | 0.9 | 12432 `2697=10` | |
| | Spirit Terrorbird scroll create XP | 0.5 | 0.8 | 12441 `2697=5` | |
| | Abyssal Lurker scroll create XP | 1.2 | 1.9 | 12427 `2697=12` | |
| | Swamp Titan scroll create XP | 4.2 | 4.1 | 12832 `2697=42` | |
| | Giant Chinchompa special-move points | 10 | 3 | 12834 `396=10` | |
| | Spirit Graahk / Spirit Larupia points | 3 / 6 | 6 / 3 | 12835 `396=3`, 12840 `396=6` | |
| | Steel Titan / Iron Titan points | 18 / 18 | 12 / 12 | 12825 `396=18`, 12828 `396=18` (matches the 21 Jan 2014 patch note on [Summoning points](https://runescape.wiki/w/Summoning_points)) | |
| | Phoenix scroll level / points | 72 / 12 | 84 / 5 (duplicated row shared with reborn phoenix) | 14622 `394=72`, `396=12` | |

---

## 2. (B) Missing content

Feasibility: **data** = new rows on an existing code path · **code** = moderate new logic on an already-bound
surface · **system** = needs an unbound UI, instancing or a large subsystem.
Priority: **high** = needed for a normal 1-99 progression · medium · low.

### 2.1 Charm and material supply (the actual blocker for 1-99)

| # | Content | Detail | Feas. | Pri |
| --- | --- | --- | --- | --- |
| M-1 | **Charm drops from monsters** | `data/npcs/drops.json` holds 1708 distinct drop item ids and **none** of 12158/12159/12160/12163/31334/12183. Charms "are obtained primarily as drops from any of hundreds of different monsters" ([Charms](https://runescape.wiki/w/Charms), [Summoning training/Obtaining charms](https://runescape.wiki/w/Summoning_training/Obtaining_charms)). Without this there is no charm source at all, so no pouch can be made without `;;item`. The wiki's per-monster charm log (87 monsters, gold/green/crimson/blue chance per kill) is saved to `reports/summoning-charm-droprates-wiki.tsv`; 79 of the 87 names resolve to an exact 950 NPC name in `dumps/npcs.txt` (the 8 that do not are level/location disambiguations: Dagannoth ×3, Moss giant ×3, Wolf ×2) | data + code (one hook in `Native950NpcDrops.roll`) | **high** |
| M-2 | **Spirit shards and empty pouches for sale** | Pikkupstix sells spirit shards at 25 gp and empty pouches; every obelisk has a Summoning shop beside it ([Spirit shards](https://runescape.wiki/w/Spirit_shards)). There is no native shop system at all (`grep openShop` over `game/com/rs/game/player/client` → nothing) | code (a buy dialogue on the already-verified `Native950Dialogues` + quantity input surface) | **high** |
| M-3 | Bogrog / Lord Amlodd pouch→shard swap | 70 % of the shards used; the cache stores the exact per-pouch figure in item param **457** (spirit wolf 5, jackalope 7, pack yak 148, holy scarab 107, reborn phoenix 122 — each matches the wiki `swapshards`) and a skill requirement in params **770=23 / 771** ([Bogrog](https://runescape.wiki/w/Bogrog), [Summoning pouches](https://runescape.wiki/w/Summoning_pouches)). Bogrog is NPC **4472** | data + code (dialogue) | medium |
| M-4 | Charm slices / charm sprites / spirit moths / Dorgesh-Kaan chests / fire spirits / Soul Wars zeal | secondary charm sources listed on [Charms](https://runescape.wiki/w/Charms) | code (other skills' surfaces) | low |

### 2.2 Obelisk products that exist in the cache but not in the server

All ten are ordinary members of obelisk menu enum 6932; all values below are read from the cache.

| Record | Product | Lvl | XP | Inputs | Blocking cause | Feas. | Pri |
| ---: | --- | ---: | ---: | --- | --- | --- | --- |
| 60472 | Jackalope pouch | 30 | 39.6 | 10 × 12183, 1 × 12158 gold, 1 × 12155, 1 × 60789 jackalope antlers | not in the 910 `SummoningPouches` enum | data | high |
| 52825 | Holy scarab pouch | 80 | 283.4 | 154 × 12183, 1 × 12159 green, 1 × 12155, 52795+52796+52797+52798+52799 whirligig shells | not in the 910 enum | data | high |
| 14623 | Phoenix pouch | 72 | 301.8 | 165 × 12183, 1 × 12160 crimson, 1 × 12155, 1 × 14616 phoenix quill | `2641=61` rejected by `product()` | data + 1-line code | high |
| 34852 | Reborn phoenix pouch | 84 | 371.5 | 173 × 12183, 1 × 12160, 1 × 12155, 2 × 14616 | `2641=61` + not in the 910 enum | data + code | high |
| 31328 | Nightmare muspah pouch | 81 | 145.3 | 150 × 31312 elder energy, 1 × 31334 elder charm, 1 × 12155, 1 × 31330 muspah spine | `2641=61`; also `ordinaryPouch()` demands 12183 and one of the four basic charms | data + code | medium |
| 31410 | Blood nihil pouch | 87 | 355.0 | 150 × 31312, 1 × 31334, 1 × 12155, 1 × 31418 vampyre fangs | as above | data + code | medium |
| 31412 | Shadow nihil pouch | 87 | 355.0 | … 1 × 31420 demon horn | as above | data + code | medium |
| 31414 | Smoke nihil pouch | 87 | 355.0 | … 1 × 31421 aviansie talons | as above | data + code | medium |
| 31416 | Ice nihil pouch | 87 | 355.0 | … 1 × 31419 icyene feather | as above | data + code | medium |
| 49423 | Binding contract (Ancient Summoning) | 1 | 10.0 | 200 × 12183, 1 × 12163 blue, 1 × 12155, 2 × 49508 blood of Orcus, 2 × 49504 hellfire metal | `2641=62`; output is not a pouch so `ordinaryPouch()` rejects it | data + code | low |

Missing obelisk **scroll** records (20). XP shown is per conversion; `pts396` is the special-move point cost.

| Record | Scroll | Lvl | XP | From | Out | Pri |
| ---: | --- | ---: | ---: | --- | ---: | --- |
| 60474 | Jackalope scroll (Dig for Soil) | 30 | 1.0 | 60472 | 10 | high |
| 52827 | Holy scarab scroll (Bone Conjure) | 80 | 6.4 | 52825 | 10 | high |
| 14622 | Phoenix scroll (Rise From the Ashes) | 72 | 7.2 | 14623 | 10 | high |
| 34834 | Rise from the ashes scroll | 72 | 7.2 | 34852 | 10 | high |
| 36063 | Pack Mammoth scroll (Mammoth Feast) | 99 | 5.0 | 36060 (pouch already supported) | 10 | high |
| 31332 | Muspah scroll (Siphon Self) | 81 | 1.6 | 31328 | 10 | medium |
| 31401 / 31380 / 31381 / 31382 | Nihil scroll (Annihilate) | 87 | 1.6 | 31410 / 31412 / 31414 / 31416 | 10 | medium |
| 33965 / 33966 | Ring of fire scroll (alternates) | 82 | 3.9 | 34139 / 34141 (34137 already supported) | 10 | medium |
| 19621 | Meerkat scroll (Fetch Casket) | 4 | 0.1 | 19622 meerkats pouch (Hunter-obtained, no infusion recipe) | 10 | low |
| 49404 / 49407 / 49410 / 49413 / 49416 / 49419 / 49422 | Ancient Summoning scrolls (abyssal demon 85, blood reaver 73, gargoyle 75, hellhound 45, Kal'gerion 90, ripper demon 96, waterfiend 50) | — | 1.0 each | 49402 / 49405 / 49408 / 49411 / 49414 / 49417 / 49420 binding contracts | **20** | low |

### 2.3 Familiar catalogue

| # | Content | Detail | Feas. | Pri |
| --- | --- | --- | --- | --- |
| M-5 | 6 missing familiar profiles | 60472 → NPC 32716 Jackalope (1×1, lvl 30, 400 pts, 16 min); 52825 → 28754 Holy scarab (1×1, 80, 800, 64); 34852 → 21092 Reborn Phoenix (2×2, 84, 800, 32); 34137 → 20611 Lesser demon brawler, 34139 → 20613 Lesser demon executioner, 34141 → 20615 Lesser demon deacon (1×1, 82, 800, 32). All six have a correct param-75 back-link and no `Attack` option. The three demons are blocked only by `profiles()`' `name.equalsIgnoreCase(npc.name)` check ("Brawler demon pouch" → "Brawler demon" vs NPC "Lesser demon brawler") | data + small code | high |
| M-6 | Summon XP | see I-2 | data + code | high |
| M-7 | Correct point drain curve | see I-1; needs a fractional accumulator because `Skills.drainSummoning` works in 10-point units | code | high |

### 2.4 Beast of Burden storage

| # | Content | Detail | Feas. | Pri |
| --- | --- | --- | --- | --- |
| M-8 | BoB inventories | NPC param **379** is the slot count and matches the wiki [Beasts of Burden](https://runescape.wiki/w/Beasts_of_Burden) table exactly for every standard BoB: thorny snail 3, pack pig 4, spirit kalphite 6, abyssal parasite 7, bull ant 9, spirit terrorbird 12, abyssal lurker 12, war tortoise 18, abyssal titan 20, pack yak 30, jackalope 30, nightmare muspah 32, pack mammoth 32. The `Store` NPC option marks them | data + code | **high** |
| M-9 | BoB through the bank | `resources/native950/ui-bindings-950.json` already binds bank 517 components `familiar_mode=62`, `deposit_familiar=45`, `destination_familiar=64`, `deposit_pouch=48`. `Native950BankUi` currently lists 45/64 under `FEEDBACK` (a "not supported" reply) and **explicitly hides component 62** on open (`openControls()` hides 122, 62, 58). Un-hiding and wiring them is the cheapest retail-shaped BoB surface | code | **high** |
| M-10 | BoB away from a bank (`Store`/`Withdraw` on the familiar, give-all) | needs either the Follower-details familiar inventory (not bound, §3) or a fallback through `Native950ProductionMenu.openChoices` / a dialogue | code (approximation) | medium |
| M-11 | Items dropped when a BoB expires | "Your familiar has dropped all the items it was holding" — 5-minute ground lifetime | code | medium |
| M-12 | Forager `Withdraw` inventories (param 379 = 30): beaver, fruit bat, magpie, macaw, evil turnip, stranger plant, granite lobster, albino rat, compost mound, ibis, cockatrice family, void ravager, granite crab, giant ent | needs the corresponding gather-on-a-timer behaviour | code | low |

### 2.5 Special moves (scroll use)

| # | Content | Detail | Feas. | Pri |
| --- | --- | --- | --- | --- |
| M-13 | Special-move point resource | Maximum is always **60**; recharges **15 points per 30 seconds** (50 ticks) and survives the familiar's death; a Summoning potion dose restores 15 ([Special moves](https://runescape.wiki/w/Special_moves)). This is a second resource, separate from Summoning points, and needs new bounded saved state | code + persistence | medium |
| M-14 | Scroll cost table | every scroll item stores its cost in param **396** — full list decoded, ranging 3 (Howl, Dreadfowl Strike, Multichop, Ophidian Incubation, Swallow Whole, Petrifying Gaze, Slime Spray, Goad, Ambush, Pester, Call to Arms, Doomsphere) to 30 (Crit-i-Kal) | data | medium |
| M-15 | XP for using a special move | equals the scroll record's `2697` ÷ 10 (same number as the summon XP, e.g. Bacon Blast 0.2) | data | medium |
| M-16 | Special moves that map cleanly onto existing mechanics | Tireless Run (restore run energy), Healing Aura / Swallow Whole / Blood Siphon (heal), Cure (poison/disease — `Unicorn stallion` NPC option 5 is literally `Cure`), Herbcall / Fruitfall / Fish Rain / Cheese Feast / Mammoth Feast (spawn items on the floor), Multichop, Generate Compost, Thieving Fingers, Stony Shell/Testudo/Volcanic Strength/Magic Focus (temporary stat boosts) | code | medium |
| M-17 | Storing scrolls on a familiar (up to 500) and the auto-fire rate 0-15 | needs the Follower-details panel (§3) | system | low |
| M-18 | Passive familiar boosts (the wiki "Boost" column): beaver +2 Woodcutting, pyrelord +3 Firemaking, ibis +3 Fishing, graahk/kyatt/larupia +5 Hunter, abyssal lurker +4/+4, arctic bear +7, obsidian golem +9, wolpertinger +5/+5 %/+7, holy scarab 50 % slower Prayer drain, forge regent +10 Firemaking XP per log, reborn phoenix 7 % double-burn on bonfires | code (per-familiar hooks in other skills) | low |

### 2.6 Stations and navigation

| # | Content | Detail | Feas. | Pri |
| --- | --- | --- | --- | --- |
| M-19 | Small obelisks (59 ids, §I-10) — Renew points + heal the familiar | data + code | **high** |
| M-20 | Obelisks 136735 and 136736 (`Infuse pouch` spelling, `Empowered obelisk` name) | data + 1-line predicate change | medium |
| M-21 | `;;nxt` routes to a Summoning station | none exist. Concrete surface obelisk coordinates from [Obelisk](https://runescape.wiki/w/Obelisk): Taverley/Pikkupstix 2932,3447 (obj 67036) · Gu'Tanoth 2521,3055 (28722) · Nature Grotto 3440,3336 (28719) · NW Brimhaven 2716,3211 (28731) · SW of Pollnivneach 3304,2897 (28725) · Well of Voyage 2312,3217 (28728) · Piscatoris 2328,3645 (28734) · Prifddinas Amlodd 2138,3373 (94230) · Menaphos 3233,2799 (107720). Small obelisk examples from [Small obelisk](https://runescape.wiki/w/Small_obelisk): Draynor 3094,3221 · Edgeville/GE bridge 3128,3515 · Catherby 2853,3439 · Trollheim 2891,3677 | data | medium |
| M-22 | Pig machines (objects 84980/84983/84984/84985/84986) making war/pack/prayer pig pouches (level 14, 15.6 XP, 6 shards + gold charm + pouch + pig tooth 28663/28664/28665) and Bacon Blast scrolls | the pig **teeth** come from the Player-Owned Farm; no source exists, so the recipe would be unreachable | code, blocked by POF | low |

---

## 3. (C) Out of reach — concrete blockers

| # | Retail feature | Blocker |
| --- | --- | --- |
| O-1 | **Follower details panel** (Renew button, familiar inventory, scroll store, auto-fire rate, special-move button) | No binding. A full sweep of every interface group in the 950 cache for components whose static `ops`/`text`/`name`/`opBase`/`targetVerb` mention familiar / summoning / renew / dismiss / special move / scroll returned **exactly two groups and one irrelevant hit** (group 476 component 58, "More familiars are hunting you") — log `temp/skills4/out/summoning-interface-probe.txt`. The panel's labels are produced by clientscripts, so binding it requires clientscript decompilation, which is out of scope for this pass. Expose Renew through `itemOnNpc` + the existing dialogue, and BoB through the bank components instead |
| O-2 | Familiar combat, auto-attacks and combat XP from a familiar's kills | Requires the full NPC-as-ally combat path. `Native950Familiars` deliberately creates plain diagnostic NPCs with no combat controller, and `npc/com/rs/game/npc/familiar/Familiar.java` (the 910 engine) is not invoked. Out of scope for a skill pass |
| O-3 | Ancient Summoning familiars (abyssal demon, blood reaver, gargoyle, hellhound, Kal'gerion, ripper demon, waterfiend) | Their binding contracts (49402/49405/49408/49411/49414/49417/49420) are produced by *converting* the generic contract 49423, which itself needs 49508 Blood of Orcus and 49504 hellfire metal — neither has any source in the server. They are also purely combat familiars (O-2) |
| O-4 | Dungeoneering pouches/scrolls (`2641=62`: bloodrager, stormbringer, hoardstalker, skinweaver, worldbearer, deathslinger × 10 tiers = 181 records) and the Daemonheim obelisks 50205/50206/50207/53883/55605 | Explicitly out of scope for this pass; also needs the Dungeoneering charm-transmutation obelisk |
| O-5 | Spirit pigs (war/pack/prayer, 3 tiers) | Pig teeth 28663/28664/28665 come only from raising spirit pigs at the Manor Farm; no Player-Owned Farm exists |
| O-6 | Familiarisation D&D, Shrine of Inanna, Wolf Whistle's 275 gold charms, quest XP | Quest / D&D systems |
| O-7 | Totem of Summoning (+16 min), Spiritual Healing (+20 %), spirit cape (−20 % move cost), spirit gems (charm saving), spirit weed incense, Prism of Restoration, advanced pulse core, Ardougne cloak 4 | Anachronia totems, Lunar spellbook, pocket-slot charge items, incense and Seren spells — none of these subsystems exist |
| O-8 | Summoning potion / Summoning renewal / super restore restoring points and 15 special-move points | Herblore-owned items; the restore hook belongs in this skill but the potions themselves are another skill's port |
| O-9 | Summoning cape and hood at 99 from Pikkupstix, Summoning master cape at 120 | Needs the shop of M-2 plus skillcape handling |
| O-10 | Ghast familiar (pouch 21444, NPC 13979) | NPC has **no** menu options at all and the pouch has no production record; quest content (Nature Spirit / Morytania) |
| O-11 | `Devout Yak Pouch` 63593 (NPC 22922, option `Bank`, param 379 = 32) and `Thera's summoning pouch` 63584 | No production record; event/quest items |

---

## 4. (D) Prioritised implementation plan

### Phase 1 — make a 1-99 progression possible (highest value first)

**1.1 Charm drops.**
New `resources/native950/summoning-charms-950.tsv`: `npcId<TAB>name<TAB>goldPct<TAB>greenPct<TAB>crimsonPct<TAB>bluePct<TAB>charmsPerKill`, built from
`reports/summoning-charm-droprates-wiki.tsv` by resolving each monster name against `dumps/npcs.txt`
(79/87 resolve exactly; resolve the 8 disambiguated names by base name and record the chosen ids).
New `resources/native950/summoning-fourthpass-950.properties` gets an `npc.<id>=<sha256>` pin
(index 18, shift 7) for every row. New class
`game/com/rs/game/player/client/Native950SummoningCharms.java`: loads + pins the table, exposes
`roll(NPC, Player, Rolls)` returning 0 or 1 charm (each colour is an independent roll, as the wiki notes
"charms are dropped independently from the monster drop list"). One-line hook at the end of
`Native950NpcDrops.roll(NPC, Player)` appending the charm to the returned list — keep the existing list
immutable-return contract by building the result before wrapping.

**1.2 Spirit shard / empty pouch supply.**
New `Native950SummoningShop.java` driven from `Native950Dialogues` + the bound quantity input:
`Buy spirit shards` (12183, 25 gp each, coins 995), `Buy empty pouch` (12155). Attach to NPC 4472 Bogrog
and to Pikkupstix 6970/6971/6988 (verify the live ids by `dumps/npcs.txt` and pin each). Same class
carries the Bogrog/Amlodd swap of M-3 (`shards = item param 457`, level requirement param 771, skill param 770 = 23).

**1.3 Rebuild the recipe list from the cache menu instead of the 910 enums.**
Rewrite `Native950Summoning.recipes()` to walk pinned enum **6932** → 6934, 6935, 6936, 6937, 3298
(pouches) and 6938 (scrolls). Pin the six enums (`enum.<id>`, index 17, shift 8) in the new
`summoning-fourthpass-950.properties`. Keep the Dungeoneering exclusion by skipping any record whose
`2641 == 62` **except** 49423, and any record in the 17000..19000 window.
Two minimal edits are required outside this class:
* `Native950CraftingAssets.product()` line 55 — accept the subcategory when the caller passes it, e.g.
  add an `int subCategory` overload and keep the existing signature delegating with `0`. This is a
  1-line-plus-overload change in a file shared with Crafting; do not reformat anything else.
* `Native950Summoning.ordinaryPouch()` — allow the elder route (31312 elder energy + 31334 elder charm)
  alongside the four basic charms + 12183, and allow the binding-contract product.
Target after this phase: the 92 pouch records and 99 scroll records of enum 6932 — i.e. **up to 191 rows**,
10 and 20 more than today. A few scroll records may still be refused on purpose (19621 meerkat, whose pouch
has no infusion recipe, and the seven Ancient Summoning contract scrolls of §3 O-3); whichever total the
implementation actually reaches must replace the `recipes().size()!=161` assertion in
`verifyCacheBindings()` and the acceptance's printed count, and be stated in the implementation report
together with the id of every record deliberately refused.
Every new product id, output id and new ingredient id (60789, 52795-52799, 14616, 31312, 31330, 31334,
31418-31421, 49504, 49508, 36023, 32609, 33934, 47072, 47074) needs an `item.<id>` pin in the new
properties file — **do not add them to `crafting-summoning-assets-950.properties`**, which Crafting also owns.
Add a `Native950SummoningAssets` shim (or a second `Properties` consulted by `Native950CraftingAssets.pin`
via an explicit registration call) so `item()`/`pin()` can see the new file without editing Crafting's data.

**1.4 Complete the familiar catalogue (85 → 91).**
Drive `Native950Familiars.profiles()` from pinned enum **1182** slots 1..91 instead of
`Summoning.Pouches.values()`. Keep every existing strict check except the exact name equality, which must
become "the pouch name minus ' pouch' is a token subset of the NPC name, or matches a
`name.<pouchId>=<npc name>` override in the pins file" — required for 34137/34139/34141
("Brawler demon" vs "Lesser demon brawler"). Add the six new `pouch.<id>`/`npc.<id>` pins and
`minutes.<id>` durations to `summoning-familiars-950.properties` (this file is Summoning-owned):
`minutes.60472=16`, `minutes.52825=64`, `minutes.34852=32`, `minutes.34137=32`, `minutes.34139=32`,
`minutes.34141=32` (source: [Summoning familiars](https://runescape.wiki/w/Summoning_familiars)).
Also correct `minutes.12794` from 48 to **49** (I-8).

**1.5 Summon XP and the correct point drain.**
* `Native950Familiars.Profile` gains `summonXp` = the familiar's scroll record param `2697` ÷ 10, read
  from the scroll id that enum 6938 links to this pouch (fall back to 0 when a familiar has no scroll record,
  e.g. the ghast). Award it with `p.getSkills().addXp(Skills.SUMMONING, summonXp)` **after** the pouch
  exchange commits, never before.
* Replace the flat drain in `tick()` with a per-familiar curve: `totalPoints = profile.level * 10`,
  `initial = profile.pointCost * 10`, `overLife = max(0, totalPoints - initial)`; accumulate
  `overLife` tenths across `profile.durationTicks` and call `drainSummoning(1)` each time a whole
  10-point unit accrues. Keep the accumulator in `State` (not saved; it may reset to 0 on login).
  The familiar must **not** be dismissed when points reach 0 ([Summoning points](https://runescape.wiki/w/Summoning_points)).

**1.6 Small obelisks and the two unrecognised obelisks.**
New `Native950Summoning.isSmallObelisk(o)`: pinned object, name equals `Small obelisk`, an option equals
`Renew points` or `Renew-points`. Route it in `Native950Interactions.skillOption`/`processSkillApproach`
next to the existing `Native950Summoning.accepts(object, option)` branch (lines 784 and 854). Behaviour:
full `restoreSummoning()` **and** heal the active familiar to full. Pin all 59 ids (`object.<id>`, index 16,
shift 8) in `summoning-fourthpass-950.properties`; exclude the POH ids 44837-44842 unless Construction's
mini-obelisk is live, and record the exclusion. Relax `isObelisk()` to accept the `Infuse pouch` spelling
and the name `Empowered obelisk`, and pin 136735/136736.

### Phase 2 — beast of burden

**2.1 Storage model.** New `Native950FamiliarStorage.java`: a bounded `Item[]` sized by NPC param 379,
owned per player alongside the familiar state, refusing untradeable items and any rune/pure/impure essence
except for the three abyssal familiars ([Beasts of Burden](https://runescape.wiki/w/Beasts_of_Burden)).
Persistence: extend `Native950SkillProgress` `encode()`/`decode()` with a clearly delimited block at the
**end**, guarded by `version>=5` (keep reading 1-4): `byte slotCount` then `slotCount × {short itemId,
int amount}`, validated against the active familiar's capacity and rejected outright when no familiar is
saved. Add matching `capture`/`restore` calls. Describe the exact bytes under a "Persistence" heading
in the implementation report.
**2.2 Bank route.** In `Native950BankUi`: move `DEPOSIT_FAMILIAR` (45) and `DESTINATION_FAMILIAR` (64)
from `FEEDBACK` to `PRIMARY`, stop hiding component 62 in `openControls()`, and implement
familiar-tab view / deposit-all-from-familiar / withdraw-to-familiar in `Native950Banking`.
**2.3 Away from a bank.** Route the familiar's own `Store` / `Withdraw` NPC options (`Native950Familiars.interact`
must dispatch on the cache option string rather than collapsing everything into the dialogue) into a
`Native950ProductionMenu.openChoices` list or a dedicated dialogue, and say plainly in the report that this
substitutes for the unbound familiar inventory panel.
**2.4 Expiry.** Drop the contents on the familiar's tile when it despawns or is killed.

### Phase 3 — special moves

Add a `specialPoints` resource (0..60) to the familiar state, recharging 15 per 50 ticks, restored by nothing
yet (Summoning potions belong to Herblore). Read the cost from scroll param `396` and the XP from `2697` ÷ 10.
Route scroll use through `Native950Interactions.itemOnNpc` (use the scroll on your familiar) and through the
backpack `Native950Familiars.handlesItem` path, then implement the moves in M-16 that map onto existing
mechanics; every other move must refuse with an explicit "not ported" message rather than silently consuming
a scroll. Save `specialPoints` in the same version-5 block as 2.1 (one byte, clamped 0..60).

### Phase 4 — polish

Renew by using a matching pouch on the familiar (`itemOnNpc`); per-option familiar dialogue
(`Cure` for the unicorn stallion, `Restore prayer` for the prayer pig, `Talk to` for the lesser demons);
group the obelisk Make-X list by charm colour using enum 6932's five slots and stop hiding recipes whose
tertiary is on the toolbelt (I-11); rewrite `Native950Familiars.status()` to describe what actually exists;
`;;nxt summoning` / `;;nxt obelisk` teleports to the coordinates in M-21.

### Files to touch (summary)

Owned by this skill, edit freely:
`game/com/rs/game/player/client/Native950Summoning.java`, `Native950Familiars.java`,
`Native950FamiliarDialogue.java`, `Native950FamiliarAcceptance.java`;
`resources/native950/summoning-familiars-950.properties`.
New: `Native950SummoningAssets.java`, `Native950SummoningCharms.java`, `Native950SummoningShop.java`,
`Native950FamiliarStorage.java`, `Native950SummoningAcceptance.java`,
`tests/modern947/Native950SummoningTest.java`;
`resources/native950/summoning-fourthpass-950.properties`, `summoning-charms-950.tsv`,
`summoning-familiar-specials-950.tsv`, `summoning-obelisks-950.tsv`.
Shared, keep every edit to one line or one added branch: `Native950CraftingAssets.java` (subcategory
overload + new pin file registration), `Native950NpcDrops.java` (charm hook),
`Native950Interactions.java` (small-obelisk branch, `itemOnNpc` branch, familiar option dispatch),
`Native950BankUi.java` / `Native950Banking.java` (three components), `Native950SkillProgress.java`
(version-5 block at the end), `Native950DevelopmentCommands.java` (`;;nxt` rows).
Never: `Skills.java` XP pipeline, `crafting-summoning-assets-950.properties`, any other skill's files.

### Pins required

`resources/native950/summoning-fourthpass-950.properties` (`revision=950`):
`enum.6932`, `enum.6934`, `enum.6935`, `enum.6936`, `enum.6937`, `enum.3298`, `enum.6938`, `enum.1182`
(index 17, shift 8) · `item.<id>` for the 10 new pouch records, the 20 new scroll records, every new
ingredient and every output (index 19, shift 8) · `object.<id>` for 136735, 136736 and the 53 non-POH
small obelisks (index 16, shift 8) · `npc.<id>` for every charm-dropping monster in the table and for
26869/26871/26873/26875/26877/26879/26881 if Ancient Summoning is ever wired (index 18, shift 7).
`summoning-familiars-950.properties`: six new `pouch.`/`npc.`/`minutes.` triples plus optional
`name.<pouchId>` overrides. Fresh hashes for every id above are already printed in
`temp/skills4/out/summoning-fourthpass-probe.txt` under `== ITEM PINS` / `== NPC PINS` / `== OBELISK SCENERY`.

### Acceptance checks to add (`Native950SummoningAcceptance`, plus extensions to the two existing programs)

1. `Native950Summoning.recipes().size()` equals the new pinned total (at least 82+10 pouch rows and
   79+11 scroll rows); every recipe completes exactly once, consumes exactly its inputs, and awards
   exactly `xp` (extend the existing loop in `Native950CraftingSummoningAcceptance`).
2. Each of the 10 new pouches and 20 new scroll records individually: level gate refuses at level−1,
   missing charm / missing shard / missing elder energy refuse, full backpack refuses, output count
   (1 / 10 / 20) is exact, Ancient Summoning contracts give 20.
3. `Native950Familiars.profiles().size() == 91`; summoning each of the 91 consumes exactly one pouch,
   charges exactly `pointCost`, awards exactly `summonXp`, spawns the pinned NPC with no `Attack` option.
4. Point drain: summon a bunyip at full points, advance `durationTicks` ticks, assert the total drained
   equals `level*10` (clamped at 0) and that the familiar is still alive at 0 points.
5. Small obelisk 29938 (and one `Renew points` spelling and one `Renew-points` spelling) restores points
   to maximum and heals a damaged familiar; obelisk 136735 and 136736 open the infusion menu;
   a Dungeoneering obelisk 50205 does not.
6. Charm drops: a pinned monster's drop roll yields at most one charm of each colour, never a charm the
   table does not list, and never when the NPC id is absent from the table.
7. BoB: store/withdraw respects the param-379 capacity, refuses untradeables and essence (except abyssal),
   survives a save round-trip through `Native950SkillProgress` v5, is refused entirely for a non-BoB
   familiar, and drops on expiry.
8. Special moves: cost is taken from param 396, the move is refused at insufficient points, points cap at 60
   and recharge 15 per 50 ticks, one scroll is consumed per use and the correct XP is awarded.
9. Malformed-state regressions: keep all seven existing `validateSnapshot` cases and add the new
   storage/special-point bounds.
10. Re-run `Native950FamiliarAcceptance` (367 checks today) and `Native950CraftingSummoningAcceptance`,
    both of which pass at the baseline, plus `s4_compile summoning` before every commit.

---

## 5. Evidence

Commands run this session (Git Bash, `source temp/skills4/tools.sh`):

* `s4_compile summoning` → exit 0, no diagnostics.
* `s4_run summoning com.rs.game.player.client.Native950FamiliarAcceptance` →
  `PASS familiar lifecycle: 367 actual-cache checks`.
* `s4_run summoning com.rs.game.player.client.Native950CraftingSummoningAcceptance` →
  `PASS: 117 Crafting and 161 Summoning recipes; 3044 original engine ticks, 3486 decoded native frames, 278 stat updates`.
* `s4_probe summoning …/SummoningFourthPassProbe.java SummoningFourthPassProbe <out>` →
  `done production=551 pouches=1675`; log `temp/skills4/out/summoning-fourthpass-probe.txt`
  (551 `2640==24` records, 1675 param-74 items, 104 obelisk-family objects, fresh SHA-256 pins).
* `s4_probe summoning …/SummoningInterfaceProbe.java SummoningInterfaceProbe <out>` →
  log `temp/skills4/out/summoning-interface-probe.txt` (no familiar panel found; see O-1).
* Earlier probe retained and re-verified: `temp/skills4/out/summoning-probe-audit.txt`
  (enum 6932/6934-6938/3298/1182/1183 contents, per-pouch NPC links and params).
* Cross-checks: wiki `{{Summoning pouches row}}` table (86 rows) vs cache — 1 difference (I-7);
  wiki scroll table (74 rows) vs cache — 12 differences, all recorded in I-17;
  `data/npcs/drops.json` — 1708 distinct drop ids, zero charms or shards (M-1).

Wiki pages used (all cached under `temp/skills4/wiki/summoning/`):
Summoning · Summoning/Level up table · Summoning training · Summoning training/Obtaining charms ·
Summoning pouches · Summoning scrolls · Summoning familiars · Summoning points · Summoning obelisk ·
Obelisk · Small obelisk · Beasts of Burden · Special moves · Charms · Spirit shards · Spirit gems ·
Summoning potion · Summoning renewal · Summoning focus · Bogrog · Follower details ·
Spirit wolf pouch · Dreadfowl pouch · Spirit terrorbird pouch · Pack mammoth pouch · Pack pig pouch ·
Jackalope pouch · Holy scarab pouch · Reborn phoenix pouch · Phoenix pouch · Spirit Pig scroll (Bacon Blast) ·
Bunyip · Pack yak · Unicorn stallion · Talon beast · Template:Charm log.

Counts: **17 inaccuracy groups (I-1..I-17, I-17 covering 8 wiki/cache value conflicts)**,
**22 missing-content entries (M-1..M-22) covering 10 pouch products, 20 scroll records, 6 familiar
profiles, 13 beast-of-burden capacities, 59 small obelisks and 2 obelisks**, **11 out-of-reach
items (O-1..O-11)**.
