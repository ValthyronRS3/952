# Summoning — fourth-pass implementation report (skill id 23)

Worktree `temp/skills4/wt/summoning`, branch `skill/summoning`, baseline `c1c2df5`.
Specification: `reports/summoning-audit.md` (same worktree). Sources of truth: the RS3 wiki
(`https://runescape.wiki`) for mechanics, the read-only 950 cache for identities and stored numbers.
Where the two disagree on a value the cache stores, the cache wins and both are recorded below.

---

## 1. Sources

### 1.1 Wiki pages (cached under `temp/skills4/wiki/summoning/`)

Summoning · Summoning/Level up table · Summoning training · Summoning training/Obtaining charms ·
Summoning pouches · Summoning scrolls · Summoning familiars · Summoning points · Special moves ·
Special move points · Summoning obelisk · Obelisk · Small obelisk · Mini obelisk · Beasts of Burden ·
Charms · Charm · Spirit shards · Spirit gems · Summoning potion · Summoning renewal · Bogrog ·
Follower details · Familiar · Talon beast · Bunyip · Pack yak · Pack mammoth · Unicorn stallion ·
Jackalope · Jackalope pouch · Holy scarab pouch · Phoenix pouch · Reborn phoenix pouch ·
Nightmare muspah pouch · Blood/Shadow/Smoke/Ice nihil pouch · Brawler/Executioner/Deacon demon pouch ·
Spirit wolf pouch · Dreadfowl pouch · Spirit terrorbird pouch · Spirit Pig scroll (Bacon Blast) ·
Meerkats pouch · Ghast pouch · Light creature pouch · Forge regent · Granite crab · Geyser titan ·
Spirit graahk / kyatt / larupia · Elder charm · Template:Charm log.

### 1.2 Cache evidence

* Probe logs (all under `temp/skills4/out/`):
  `summoning-probe-audit.txt` (enum 6932 / 6934-6938 / 3298 / 1182 / 1183 contents, per-pouch NPC links),
  `summoning-probe-audit2.txt`, `summoning-fourthpass-probe.txt` (551 `2640==24` production records,
  1675 param-74 pouches, 104 obelisk-family objects, fresh SHA-256 pins),
  `summoning-interface-probe.txt` (no Follower-details panel found),
  `summoning-scrolls-probe.txt` (this session: all 91 scroll records with name, param 396 cost, XP, owning pouch).
* Dumps: `dumps/items.txt`, `dumps/npcs.txt`, `dumps/objects.txt`.
* Parameters used: `2640` production category (24 = Summoning), `2641` subcategory, `2645` level,
  `2653` output count, `2697` base XP ×10, `2655..2664`/`2665..2674` inputs, `2675..2684` alternative
  structs, `2989` real output item, `74`/`75` pouch↔familiar link, `394` summon level, `396` summon point
  cost and scroll special-move cost, `379` beast-of-burden capacity, `457` Bogrog swap payout,
  `770`/`771` swap skill and level.

---

## 2. What changed

### 2.1 The obelisk recipe table now comes from the cache menu, not the 910 enums (audit I-3, I-4, I-5)

`Native950Summoning.recipes()` walks pinned enum **6932** (the obelisk Make-X root: slots 0-4 are the five
charm colours, slot 5 the scroll conversions) into sub-enums 6934, 6935, 6936, 6937, 3298 and 6938.
The menu yields **191 records**; **183 are admitted** (92 pouches + 91 scroll conversions), up from
82 + 79 = 161. `EXPECTED_RECIPES = 183` is asserted by `verifyCacheBindings()`.

Every value on a row is read from the cache, never from the 910 enums: level `2645`, output `2989`,
output count `2653`, base XP = output `2697` ÷ 10, inputs `2655..2664` × `2665..2674`, cache alternative
families from structs `2675..2684`.

The ten pouch records the 910 enums could not reach, each verified by the acceptance program
(level, XP ×10, output count) and cited to its own wiki page:

| Record | Product | Level | Base XP | Notable inputs |
| ---: | --- | ---: | ---: | --- |
| 60472 | Jackalope pouch | 30 | 39.6 | 10 shards, gold charm, 1 × 60789 jackalope antlers |
| 52825 | Holy scarab pouch | 80 | 283.4 | 154 shards, green charm, whirligig shells 52795-52799 |
| 14623 | Phoenix pouch | 72 | 301.8 | 165 shards, crimson charm, 1 × 14616 phoenix quill |
| 34852 | Reborn phoenix pouch | 84 | 371.5 | 173 shards, crimson charm, 2 × 14616 |
| 31328 | Nightmare muspah pouch | 81 | 145.3 | 150 × 31312 elder energy, 1 × 31334 elder charm, 31330 |
| 31410 | Blood nihil pouch | 87 | 355.0 | 150 elder energy, elder charm, 31418 vampyre fangs |
| 31412 | Shadow nihil pouch | 87 | 355.0 | … 31420 demon horn |
| 31414 | Smoke nihil pouch | 87 | 355.0 | … 31421 aviansie talons |
| 31416 | Ice nihil pouch | 87 | 355.0 | … 31419 icyene feather |
| 49423 | Binding contract (Ancient Summoning) | 1 | 10.0 | 200 shards, blue charm, 2 × 49508, 2 × 49504 |

Blocking causes removed:

* `Native950CraftingAssets.product()` rejected every record with a non-zero subcategory `2641`. It now has
  an **overload** taking the subcategory, with the old five-argument signature delegating with `0`, so the
  elder-charm pouches (`2641=61`) and the Ancient binding contract (`2641=62`) pass. This is the only
  behavioural change to that shared file (plus a `register(Properties)` hook, §4).
* `ordinaryPouch()` now accepts the elder route (31312 elder energy + 31334 elder charm) beside the four
  basic charms + 12183 spirit shards.
* Dungeoneering is still excluded: ids in the `17000..19000` window are skipped, and the Daemonheim
  records never appear in enum 6932 to begin with.

**Eight records are refused on purpose** and the acceptance asserts they never appear
(`Native950Summoning.REFUSED`): 19621 Meerkat scroll (its pouch 19622 is a Treasure Trails reward —
"players cannot create it on their own" ([[Meerkats pouch]]) — has no infusion record in enum 6932, and is
not one of enum 1182's 91 surface familiars, so neither the conversion nor the scroll would have a source)
and the seven Ancient Summoning scrolls
49404 / 49407 / 49410 / 49413 / 49416 / 49419 / 49422 (their binding contracts 49402-49420 are produced by
*converting* the generic contract 49423, which itself needs 49508 Blood of Orcus and 49504 hellfire metal —
neither has any source in this port; see audit O-3).

### 2.2 Obelisk menu grouping (audit I-11)

The obelisk now opens a two-level menu that mirrors enum 6932's own slots: a first page of
`Gold charm (n) / Green charm (n) / Crimson charm (n) / Blue charm (n) / Elder charm (n) / Scrolls (n)`,
then the products of that group. A row is offered when the player carries its charm, its secondary (or any
cache alternative of it), or — for a scroll row — the pouch it converts. Spirit shards, elder energy and
the empty pouch no longer count as "the ingredient that makes a row visible", which is what previously
hid the Pyrelord (its tertiary, tinderbox 590, lives on the toolbelt).

### 2.3 Stations (audit I-9, I-10, M-19, M-20)

`isObelisk()` accepts both cache spellings of the option (`Infuse-pouch` and `Infuse pouch`) and both
station names (`Obelisk`, `Empowered obelisk`); **136735** and **136736** are pinned and now work.
`isSmallObelisk()` is new: name `Small obelisk`, option `Renew points` or `Renew-points`.
**59 small obelisk ids** are pinned (5787, 29938-29940, 29942-29948, 29950-29959, 44837-44842,
68237, 74830, 77030, 82053, 94313, 95090-95114, 129848, 138208). A small obelisk fully restores Summoning
points **and** heals the active familiar — "Interacting with a small obelisk will fully restore a player's
Summoning points, and will heal any damage taken by their current familiar" ([[Small obelisk]]).
The six POH ids 44837-44842 are included rather than excluded: they are ordinary `Small obelisk`
definitions with the same option and behave identically if a house ever places one.
The acceptance also asserts that a Daemonheim obelisk (50205) is still refused.

`;;nxt summoning` / `;;nxt obelisk` teleport to the Taverley obelisk beside Pikkupstix (2932, 3447), and
`;;nxt smallobelisk` to the Edgeville/Grand Exchange bridge small obelisk (3128, 3515) — coordinates from
[[Obelisk]] and [[Small obelisk]].

### 2.4 Familiar catalogue: 85 → 91 (audit I-6, M-5)

`Native950Familiars.profiles()` is driven by pinned enum **1182** slots 1..91 — the surface familiar index
the client itself uses — instead of the 910 `Summoning.Pouches` enum. Every strict check is kept (no
noted/lent/bound/shard template, `inventoryOptions[0] == "Summon"`, no NPC transform, models present,
size 1..4, param-75 back-link to the pouch, no `Attack` option, level 1..120, points a multiple of 100 in
100..12000, minutes 1..144, storage 0..32). The exact name equality is relaxed to an explicit
`name.<pouchId>` override in the pin file, needed only for the three lesser demons
("Brawler demon pouch" → NPC "Lesser demon brawler").

Six profiles added, with `pouch.`/`npc.`/`minutes.` triples in `summoning-familiars-950.properties`
(durations from [[Summoning familiars]]): 60472 Jackalope (NPC 32716, lvl 30, 400 pts, 16 min),
52825 Holy scarab (28754, 80, 800, 64), 34852 Reborn Phoenix (21092, 84, 800, 32),
34137/34139/34141 lesser demon brawler/executioner/deacon (20611/20613/20615, 82, 800, 32).

### 2.5 Summon experience (audit I-2, M-6)

A familiar's summon XP is its scroll record's base XP (`2697` ÷ 10) — "Summoning the spirit wolf gives
0.1 experience" ([[Spirit wolf pouch]]) and item 12425 stores `2697=1`. Verified against six wiki values:
spirit wolf 0.1, dreadfowl 0.1, spirit terrorbird 0.5, jackalope 1.0, pack mammoth 5.0, holy scarab 6.4,
reborn phoenix 7.2. It is awarded **after** the pouch exchange commits, never before, and is 0 for a
familiar with no scroll record.

### 2.6 Summoning point drain (audit I-1, M-7)

"Over the life of the familiar, the number of summoning points drained will be equal to the level required
to summon the familiar times 10 (or until it reaches zero)" and "the familiar is not dismissed when the
player's points reach 0" ([[Summoning points]]). The flat `drainSummoning(1)` per 100 ticks is replaced by
a per-familiar curve: the point cost (`396` ÷ 100) is charged up front, and `level − pointCost` ten-point
units are spread evenly across `durationTicks` using a fractional accumulator (`Skills.drainSummoning`
works in ten-point units, so the remainder is carried rather than rounded each minute). The accumulator
lives in the per-player state and is not saved; it resets to 0 on login.

The lifetime's last tick expires the familiar before the drain runs, so the spread is shared over
`durationTicks − 1` drains rather than `durationTicks`; dividing by the full lifetime would leave the total
ten points short of `level × 10`. The acceptance ticks a bunyip through its whole lifetime and asserts the
drain equals exactly `level` ten-point units (68 × 10 = 680 points, 70 of them charged up front), and that a
familiar with an empty point bar is still alive after another tick.

### 2.7 Charm drops — the audit's highest-value finding (audit M-1)

`data/npcs/drops.json` holds 1708 distinct drop item ids and **none** of 12158 / 12159 / 12160 / 12163 /
31334 / 12183, so before this pass Summoning could not be trained at all without `;;item`.

The wiki's per-monster charm log ("Charms" → drop rates, 87 monsters, gold/green/crimson/blue chance per
kill, one charm per monster) was saved verbatim to `reports/summoning-charm-droprates-wiki.tsv` and
resolved against `dumps/npcs.txt` into `resources/native950/summoning-charms-950.tsv`:
`npcId · name · wikiRow · gold · green · crimson · blue`, chances in 1/10000.
**535 NPC ids** across **86 of the 87 wiki rows**. Ambiguous wiki rows were merged by base name and the
merged label recorded in the `wikiRow` column (`Dagannoth (Lighthouse) + Dagannoth (Waterbirth Island) +
Dagannoth (Waterbirth Island, ranged)`, `Moss giant (40) + Moss giant (72) + Moss giant (84)`,
`Wolf (level 25) + Wolf (level 60)`); every id of one wiki row carries that row's identical chances, which
`Native950SummoningTest.chancesAreSharedByEveryIdOfOneWikiRow` asserts. A merged label's chances are the
unweighted mean of its constituent wiki rows' midpoints (Dagannoth gold `(29.5+13+12.5)/3 = 18.33 %` → 1833).

The one unresolved **row** is **Corporeal Beast**: the wiki's log renders `-nan--nan%` for all four colours
(no usable rate), so it is deliberately absent rather than guessed. Four further **cells** render `-nan--nan%`
in otherwise usable rows and are stored as 0, i.e. that colour never drops from that monster rather than
being invented: Giant Rock Crab gold, Mithril dragon green, Steel dragon green and Tormented demon blue.

`Native950SummoningCharms` loads and pins the table (`npc.<id>`, index 18 shift 7) and rolls each colour
independently — the charm log lists at most one charm of each colour per kill, and charms are dropped
independently of the monster's own drop list. `verifyCacheBindings()` re-hashes every listed monster and
refuses any that is not an ordinary attackable NPC (no transform, combat level > 0, `Attack` option, and
no param-75 familiar back-link).

The hook in `Native950NpcDrops.roll(NPC, Player)` is four lines: the ordinary loot list is built exactly as
before and the charms are appended to a copy, so the immutable-return contract is unchanged and no
existing drop is displaced.

### 2.8 Spirit shard / empty pouch supply and the Bogrog swap (audit M-2, M-3)

There is no native shop interface in this port (`grep openShop` over `game/com/rs/game/player/client` finds
nothing), so `Native950SummoningShop` hangs the counter off the shopkeepers' own cache options and opens
the already-verified production Make-X menu, which supplies the quantity input.

* Shopkeepers pinned: **6970** Pikkupstix (Taverley), **6988** Pikkupstix (obelisk side), **4472** Bogrog,
  **20229** Lord Amlodd. `Trade` opens the stock list; `Swap` (Bogrog and Lord Amlodd only) opens the swap list.
* Stock: spirit shards 12183 and empty pouch 12155, priced at the item's **own cache value** — 25 and 1.
  25 gp matches "Players can purchase spirit shards from Pikkupstix in Taverley for 25 coins each"
  ([[Spirit shards]]). No markup is invented.
* Swap payout is the pouch/scroll's own parameter **457**, behind the cache's own skill gate
  (`770 == 23`, level `771`). Granite lobster pouch → 117 shards at level 74, spirit wolf pouch → 5,
  matching the wiki's "70% of the spirit shards required to make that pouch" ([[Bogrog]]).
  Only items the obelisk menu actually produces can be swapped.

### 2.9 Beasts of burden (audit M-8, M-9, M-10, M-11)

`Native950FamiliarStorage` is a bounded per-player `Item[]` sized by the familiar NPC's parameter **379**,
which matches [[Beasts of Burden]] exactly for every standard BoB. The acceptance asserts twelve of them:
thorny snail 3, spirit kalphite 6, abyssal parasite 7, bull ant 9, spirit terrorbird 12, abyssal lurker 12,
war tortoise 18, abyssal titan 20, pack yak 30, jackalope 30, nightmare muspah 32, pack mammoth 32 — and
that a bunyip carries nothing.

* Untradeables are refused; rune/pure essence (1436 / 7936 / 7937) rides only the three abyssal familiars
  (12035 abyssal parasite, 12037 abyssal lurker, 12796 abyssal titan).
* Contents drop on the familiar's tile with the ordinary five-minute ground lifetime when the familiar
  expires, dies or is dismissed — "Your familiar has dropped all the items it was holding".
* At a bank, interface 517 component **45** ("deposit everything your familiar carries") is wired:
  it was moved out of `Native950BankUi.isUnsupportedControl` and given a branch in the bank control router.
* Away from a bank, the familiar's own cache options are dispatched by string rather than by slot:
  `Store` / `Withdraw` / `Bank` open `Native950FamiliarStorageDialogue` (store everything it will carry /
  take everything back / check what it carries / close); every other option still opens the generic
  familiar dialogue.

### 2.10 Special moves (audit M-13, M-14, M-15, M-16)

Special-move points are a second resource in the per-player familiar state: maximum **60**, recharging
**15 every 50 ticks** (30 seconds), surviving the familiar's death ([[Special moves]]).
Each scroll's cost is its own parameter **396** and its XP is the scroll record's `2697` ÷ 10.
Scrolls are fired by using one on your familiar (`Native950Interactions.itemOnNpc` → `itemOnFamiliar`);
a scroll belonging to a different familiar, or fired with too few points, is refused **without** being
consumed, and a move whose retail effect this port does not own says so explicitly and keeps the scroll.

Nine moves resolve, every figure from the [[Special moves]] table:

| Scroll | Familiar | Cost | Effect implemented |
| ---: | --- | ---: | --- |
| 12441 | Spirit terrorbird — Tireless Run | 8 | run energy + ⌈Agility/2⌉, Agility +2 |
| 12434 | Unicorn stallion — Healing Aura | 20 | heal 10 % of maximum life points |
| 12439 | War tortoise — Testudo | 20 | Defence +8 |
| 12437 | Wolpertinger — Magic Focus | 20 | Magic +7 |
| 12533 | Granite crab — Stony Shell | 12 | Defence +4 |
| 12826 | Obsidian golem — Volcanic Strength | 12 | Strength +9 |
| 12427 | Abyssal lurker — Abyssal Stealth | 20 | Agility +4 and Thieving +4 |
| 12428 | Spirit spider — Egg Spawn | 6 | spawns red spiders' eggs (223) beside the player |
| 12827 | Abyssal titan — Essence Shipment | 6 | banks all essence in the backpack and on the titan |

### 2.11 Renewal, status and other polish (audit I-13, I-14)

Using another matching pouch on the familiar renews its full lifetime, charging the point cost and awarding
the summon XP again — "Players can replenish their familiar's lifespan by using a new Summoning pouch of
the same type on the familiar" ([[Beasts of Burden]]). Previously every item-on-NPC answered "has not been
ported yet". The familiar status line now reports remaining time, Summoning points, special-move points
and carried items instead of hard-coding the bunyip sentence.

---

## 3. Persistence

`Native950SkillProgress` is bumped to format **version 5**; `decode()` still reads versions 1-4 and defaults
the new block to `{0}`. One clearly delimited block is appended at the **end** of `encode()`:

```
// --- version5 block (Summoning) ---
byte   specialPoints     // 0..60, rejected above Native950Familiars.MAX_SPECIAL
byte   carriedCount      // 0..32, rejected above Native950FamiliarStorage.MAX_SLOTS
carriedCount × {
    short itemId         // unsigned, 1..65534
    int   amount         // >= 1
}
// --- end version5 block ---
```

A player with no familiar writes two zero bytes. `capture()`/`restore()` call
`Native950FamiliarStorage.snapshot()`/`restore()`; `validateSnapshot()` rejects a null or even-length array,
points above 60, item id 0 or above 65534, amount 0, and more than 32 carried stacks, and `restore()`
additionally rejects a carried list longer than the restored familiar's own capacity (a corrupt save, not a
bonus). The existing familiar snapshot `{pouchId, remaining}` is unchanged. No player file is written or
migrated by this pass.

`Native950SkillProgressTest.rejectsUnknownBoonBitsAndResearchWithoutDroppingOldFields` computed its tail
offset from the end of the buffer; it now subtracts the two extra version-5 bytes, with the layout spelled
out in a comment. That is the only change to a pre-existing test.

---

## 4. Shared files touched (all edits minimal and local)

| File | Edit |
| --- | --- |
| `Native950CraftingAssets.java` | new `product(...)` overload taking the subcategory (old signature delegates with `0`); `register(Properties)` + `expected(key)` so a skill can add its own pin file without editing Crafting's data |
| `Native950NpcDrops.java` | four lines at the end of `roll(NPC, Player)` appending charms to a copy of the loot list |
| `Native950Interactions.java` | obelisk menu title + grouped choices; `Native950SummoningShop` in `npcSkill`/`processNpcSkillApproach`; `DEPOSIT_FAMILIAR` case in `bankControl`; familiar branch in `itemOnNpc` |
| `Native950BankUi.java` | `DEPOSIT_FAMILIAR` removed from `isUnsupportedControl` |
| `Native950SkillProgress.java` | version-5 block at the end of `encode()`/`decode()` plus the matching constructor, `capture`, `restore` and accessor |
| `Native950DevelopmentCommands.java` | three `;;nxt` rows and the help line |
| `Native950FamiliarAcceptance.java` | familiar count 85 → 91 |
| `Native950CraftingSummoningAcceptance.java` | hard-coded 161 → `Native950Summoning.EXPECTED_RECIPES` |

`crafting-summoning-assets-950.properties` was **not** edited; the new pins live in the skill-owned
`summoning-fourthpass-950.properties`, registered with the shared reader at class-load time.
`Skills.java` and its XP pipeline were not touched. `check-eol.sh summoning` prints
`0 rewritten file(s) found`; one two-line CRLF regression at the end of `Native950BankUi.java` was found
by diffing with and without `--ignore-cr-at-eol` and repaired in commit `c50ccd5`.

## 5. Pins

`resources/native950/summoning-fourthpass-950.properties` (`revision=950`, new file, this skill's own):
**8 enum** pins (6932, 6934, 6935, 6936, 6937, 3298, 6938, 1182; index 17 shift 8) ·
**36 item** pins (index 19 shift 8) · **61 object** pins (59 small obelisks + 136735 + 136736; index 16
shift 8) · **539 npc** pins (535 charm monsters + the four shopkeepers; index 18 shift 7).
`summoning-familiars-950.properties` gained six `pouch.`/`npc.`/`minutes.` triples and three `name.`
overrides (91 of each now).
`Native950SummoningAssets.verifyAll()` re-hashes every pin in the new file; it is reached from
`Native950Summoning.verifyCacheBindings()`, which `com/rs/tools/modern/Native950CachePreflight.java`
already calls.

---

## 6. Commands run and results

```
$ source <project>/temp/skills4/tools.sh
$ s4_compile summoning                                  -> exit 0, no diagnostics
$ bash temp/skills4/check-eol.sh summoning              -> --- 0 rewritten file(s) found

$ s4_run summoning com.rs.game.player.client.Native950SummoningAcceptance
PASS: enum 6932 yields 92 pouch and 91 scroll records; 8 records refused on purpose
PASS: 59 small obelisks and both Infuse pouch obelisks are recognised and restore points in reach
PASS: every new pouch and scroll record makes its exact output, gates on level, and refuses a missing charm or currency
PASS: 91 familiars summon from the current index, charging one pouch and their exact point cost and experience
PASS: a familiar drains its summoning level in points over its whole life and survives an empty bar
PASS: beasts of burden carry their parameter-379 capacity, refuse essence, survive a version5 save and drop on dismissal
PASS: scroll costs come from parameter 396, points cap at 60 and recharge 15 per 50 ticks, and renewal accepts a pouch
PASS: Stony Shell, Volcanic Strength, Abyssal Stealth, Egg Spawn and Essence Shipment resolve; every other scroll refuses untouched
PASS: 535 pinned monsters roll each charm colour independently; unlisted monsters never do
PASS: spirit shards cost their cache value and a swap pays parameter 457 behind its own level gate
PASS Summoning fourth pass: 7579 actual-cache checks, 160 original engine ticks, 1273 decoded native frames.

$ s4_run summoning com.rs.game.player.client.Native950FamiliarAcceptance
PASS familiar lifecycle: 391 actual-cache checks

$ s4_run summoning com.rs.game.player.client.Native950CraftingSummoningAcceptance
PASS: 117 Crafting and 183 Summoning recipes; 3264 original engine ticks, 3750 decoded native frames, 300 stat updates.

$ s4_test summoning Native950SummoningTest                          -> OK (8 tests)
$ (JUnitCore modern947.Native950SkillProgressTest)                  -> OK (11 tests)
$ s4_test summoning Native950BankUiTest Native950NpcDropsTest \
      Native950ProductionTest Native950BankTransactionsTest \
      Native950ProductionAlternativesTest                           -> OK (37 tests)
$ (JUnitCore modern947.{SaveStore,Bindings,ClassScan,ActionRouter,Bootstrap}Test) -> 89 run, 1 failure
```

The single failure is `Native950ClassScanTest.getClassesLoadsEveryScannedNameOnce`
("duplicate class from the directory and jar passes: com.rs.game.npc.combat.impl.AbbysalTitanCombat").
It is a harness artefact, not a regression: `s4_test` puts both `temp/skills4/out/summoning` and
`Valthyron952/build/classes/java/main` on the classpath, so every `com.rs.game.npc.combat.impl` class is
scanned twice. Nothing in this branch touches that package.

Note on `s4_test`: it always runs `com.rs.game.player.client.<Name>`, so the 58 test classes in
`tests/modern947` that declare `package modern947` must be launched by hand. The new
`Native950SummoningTest` therefore declares `package com.rs.game.player.client`, as the shared brief
prescribes and as 75 of the existing classes already do.

---

## 7. Local approximations, stated plainly

1. **Beast-of-burden storage and the familiar's inventory panel.** The Follower-details panel is not bound
   in this cache (audit O-1: a sweep of every interface group for familiar/summoning/renew/dismiss/special
   move/scroll text found only group 476 component 58, "More familiars are hunting you"; its labels come
   from clientscripts). Storage is therefore reached through a **dialogue** on the familiar's own
   `Store`/`Withdraw`/`Bank` options and through bank component 45, not through the retail panel.
2. **Bank familiar tab and withdraw-to-familiar.** Component 62 (familiar tab) is still hidden and
   component 64 (`destination = familiar`) still answers "not ported": both need the client-side familiar
   container view, which has no binding. Only deposit-from-familiar (component 45) is live.
3. **Egg Spawn spawns exactly 5 eggs.** The wiki says "up to 5 red spiders' eggs" and documents no
   distribution, so this port always spawns the stated maximum rather than inventing one.
4. **"Untradeable" for a beast of burden** is the cache's own marker (item parameters 59 / 1047, via
   `Native950Banking.bankable`), not the engine's 910 `ItemConstants.isTradeable` table, which
   misclassifies all four Summoning charms as untradeable and would make a beast of burden useless for the
   one job players actually give it. Two further [[Beasts of Burden]] rules are **not** enforced: retail
   refuses items "deemed too valuable" (over 15,000,000 coins) and lets an abyssal familiar carry *only*
   essence, whereas here an abyssal familiar carries any tradeable item and no value cap is applied. Both
   need a price source this port does not own; the essence restriction (non-abyssal familiars never carry
   essence) is enforced.
5. **Talon beast lifetime stays 48 minutes.** The two wiki pages disagree — the [[Talon beast]] infobox says
   `duration = 48`, the [[Summoning familiars]] table row says 49. The cache stores no duration. 48 is kept
   because it comes from the familiar's own page and is consistent with the 16-minute standardisation
   every other familiar follows; audit item I-8 is resolved this way rather than as written.
6. **Charm chances** are the wiki charm log's own percentages at 1/10000 precision; a logged range is taken
   at its midpoint (`4-5%` → 450, `0.8-1.3%` → 105, `23-24%` → 2350), and a merged label's chances are the
   unweighted mean of its rows' midpoints. A `-nan--nan%` cell is stored as 0. Each colour is an independent
   roll of at most one charm, which is what the log's per-colour columns and its "1 charm per monster" column
   mean; several monsters (Mithril dragon 77 % + 77.5 % + 14.5 %, Tormented demon 62.5 % + 32.5 % + 62.5 %)
   log more than 100 % in total, so the colours cannot be mutually exclusive. Charm drops do not scale with
   any drop-rate multiplier and are appended to, never substituted for, the monster's ordinary loot.
7. **The Summoning shop is a Make-X list, not a shop interface.** Prices are the items' own cache values and
   the swap payout is parameter 457; nothing is invented, but the surface is not retail's shop window.
   The **swap level gate is the cache's parameter 771**, which is the pouch's own creation level, not the
   sliding scale in the [[Summoning pouches]] table's `swaplevel` column (granite lobster 74 here vs the
   wiki's 78; the spirit wolf pouch stores no 770/771 at all, so it swaps from level 1 where [[Bogrog]] says
   "you must have a summoning level of 21 before he will swap shards with you"). The payout itself agrees
   with the wiki's `swapshards` column on 81 of the 86 regular pouches; the five that differ are
   barker toad 8 (wiki 7), holy scarab 107 (108), pack mammoth 155 (156), phoenix 116 (121) and reborn
   phoenix 122 (the wiki marks it unswappable) — the cache wins in each case, and `ceil(shards × 0.7)`
   reproduces the cache value for barker toad and phoenix, so those two wiki cells are simply stale.
8. **Offline and restricted-area lifetime.** A familiar's timer pauses while the player is logged out or in
   an area that forbids familiars, and the familiar returns free of charge. This is the third pass's
   deliberate local policy (`protocol-analysis/skills-thirdpass-combat.md`), not a retail rule, and it is
   kept unchanged.
9. **Scroll ownership** is enforced per pouch: a scroll may only be fired by a familiar whose obelisk record
   produces it. Families that share one scroll (Call to Arms ×4, Petrifying Gaze ×7, Titan's Constitution
   ×3, Ring of Fire ×3, Annihilate ×4) list several cache records for the same scroll, and every one of
   those pouches is registered as an owner; the acceptance asserts all 21 pairs.
10. **Spirit Pig scroll output count.** Item 28696 stores no parameter 2653, so the generic reader would
    produce 1 where [[Spirit Pig scroll (Bacon Blast)]] says ten. It is moot here — the spirit pig pouches
    need Player-Owned Farm pig teeth (audit O-5) — but the conflict is recorded.
11. **Wiki/cache value conflicts resolved in favour of the cache** (audit I-7, I-17), all implemented from
    the cache: phoenix pouch creation XP 301.8 (not the summary table's 301); spirit scorpion scroll 1.0
    (not 0.9); spirit terrorbird scroll 0.5 (not 0.8); abyssal lurker scroll 1.2 (not 1.9); swamp titan
    scroll 4.2 (not 4.1); giant chinchompa special-move points 10 (not 3); spirit graahk 3 / spirit larupia
    6 (the wiki has them swapped); steel titan and iron titan 18 (matching the 21 Jan 2014 patch note on
    [[Summoning points]], not the table's 12); phoenix scroll level 72 / 12 points / create XP 7.2 (the
    [[Summoning scrolls]] table says 84 / 5 / 8 on a row it shares with the reborn phoenix).
    Seven further **familiar point costs** from the [[Summoning familiars]] table disagree with parameter 396
    and are likewise implemented from the cache: spirit mosquito 40 (wiki 20), forge regent 80 (90),
    talon beast 80 (90), hydra 90 (80), reborn phoenix 80 (120), geyser titan 90 (100) and giant ent 80
    (the wiki cell reads 8, plainly a typo). Every other level, point cost, duration and familiar size in
    that table's 87 surface rows matches the cache exactly.

---

## 8. Remaining gaps

### High priority, not finished

* **Bank familiar tab / withdraw-to-familiar** (audit M-9, part). See approximation 2.

### Medium and low priority, not built

* Forager `Withdraw` inventories (beaver, fruit bat, magpie, macaw, evil turnip, stranger plant, granite
  lobster, albino rat, compost mound, ibis, the cockatrice family, void ravager, granite crab, giant ent) —
  each needs its own gather-on-a-timer behaviour (audit M-12).
* The other ~66 special moves. Every combat move needs the familiar combat path (O-2); Multichop, Herbcall,
  Fruitfall, Fish Rain, Cheese Feast, Mammoth Feast, Generate Compost, Regrowth, Ophidian Incubation,
  Bone Conjure and Winter Storage each need another skill's surface or an item table this pass does not own.
  All of them refuse with "has not been ported yet" and keep the scroll (audit M-16).
* Passive familiar boosts — beaver +2 Woodcutting, pyrelord +3 Firemaking, ibis +3 Fishing, graahk/kyatt/
  larupia +5 Hunter, arctic bear +7, obsidian golem +9, wolpertinger, holy scarab's slower Prayer drain,
  forge regent's +10 Firemaking XP per log, reborn phoenix's bonfire double-burn (audit M-17, M-18). The
  only passive implemented remains the bunyip's heal of `maxHitpoints/50` every 25 ticks within 12 tiles.
* Secondary charm sources: charm slices, charm sprites, spirit moths, Dorgesh-Kaan chests, fire spirits,
  Soul Wars zeal (audit M-4).
* Pig machines and the war/pack/prayer spirit pigs — the pig teeth 28663/28664/28665 come only from the
  Player-Owned Farm (audit M-22, O-5).

### Out of reach, documented not built (audit §3)

Follower-details panel (O-1) · familiar combat, auto-attacks and a familiar's combat XP (O-2) ·
Ancient Summoning familiars (O-3) · Dungeoneering pouches, scrolls and the Daemonheim obelisks (O-4) ·
spirit pigs (O-5) · Familiarisation, Shrine of Inanna, Wolf Whistle, quest XP (O-6) ·
Totem of Summoning, Spiritual Healing, spirit cape's 20 % cost reduction, spirit gems, spirit weed incense,
Prism of Restoration, advanced pulse core, Ardougne cloak 4 (O-7) · Summoning potion / renewal / super
restore point and special-point restoration, which is Herblore-owned (O-8) · Summoning cape and hood at 99
and the master cape at 120 (O-9) · the Ghast familiar, whose NPC 13979 has no menu options at all (O-10) ·
Devout Yak Pouch 63593 and Thera's summoning pouch 63584, which have no production record (O-11).
