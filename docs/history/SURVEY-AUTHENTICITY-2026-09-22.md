> **Authenticity survey of the whole project, 22 September 2026.** Ten read-only survey agents audited
> all 50 roadmap goals against the RS3 wiki and the 950 cache, diagnosed the user's live session from
> the afternoon of 22 September, and took a census of the 910 systems that were never ported. Band reports:
> `temp/top50/r6/survey/{combat,world,quests,economy,systems,skilling,instances,live,census}.md`.
> Section 6's plan is being carried out as round 6 (branches `r6/*`, brief `temp/top50/R6-BRIEF.md`),
> with one deliberate change: Legacy combat mode is NOT deleted. It is a real RS3 player setting, so the
> `combatmath` stream follows the player's own combat mode (Legacy mode keeps the Legacy auto-attack;
> every other mode uses the Basic Attack).

# Round 6 survey: synthesis and plan (2026-09-22)

Inputs: ten band reports in this folder (`combat.md`, `world.md`, `quests.md`, `economy.md`,
`systems.md`, `skilling.md`, `instances.md`, `live.md`, `census.md`), `ROADMAP-TOP50.txt`, and the top of
`HANDOFF-950.md` (rounds 2-5). Source surveyed: scratch `temp/top50/repo` at **029136b** (the deployed
round-5 build). Nothing under `Valthyron952/`, `OpenNXT/`, `players/` or `cache/` was changed by the
survey. The only file written for this synthesis is this one.

---

## 1. Headline

After five rounds, the project has a broad, mostly verified RS3 skeleton. All 29 skills work.
Shops, potions, prayers, trading, bank presets, quest registry, fairy rings, dynamic instances and
Death's office all run on real 950 client routes. Instancing has now been seen working in the real
client: 8 scene builds in the afternoon log. The weakest part is the one a new player meets first,
**early-game combat in Lumbridge**. Five separate defects stack up there:

1. Native characters never regenerate life points (an Accept-Aid flag gates regen).
2. Respawns can come back at 100 of 1,000 LP.
3. A Lumbridge Man hits 100 LP where RS3's maximum is 8, because the engine damage unit is 10 LP.
4. The player's own swings use Legacy Combat Mode's 230% window beside 2026 abilities, so pressing an
   ability *lowers* damage.
5. 112 of the 239 attackable Lumbridge placements are refused combat. This includes the goblins in the
   east field, because a 910 id-validity gate is applied to wiki-authored 950 placements.

The other systemic problems are these:

- **Unit scale.** The 10-LP engine unit also causes 10x heal errors in portents and Daemonheim food.
- **NPC-to-player accuracy** still uses the pre-EoC RS2 roll against 2009scape defence bonuses.
- **Drops** still come from the 910 tables with the 910 algorithm. A Cow drops a Staff of air 71% of
  the time.
- **Dialogue** often plays the wrong section. Duke Horacio uses the historical section, the Men play
  the THING scene, and Hans is cut to one line.
- **Content breadth is thin.** 5 of 52 F2P quests exist, 6 of 99 easy clue steps, and 0 native bosses.

Mean authenticity across the 49 in-scope goals is **4.4 / 10**. Status counts: 9 core, 29 partial,
7 minimal, 3 absent, 2 excluded.

---

## 2. The fifty goals

Status comes from the band reports: core, partial, minimal, absent or excluded. The score is the band's
0-10 authenticity against the RS3 wiki. Every production route listed was grep-verified by its band,
except #32 (none exists) and #49.

| # | Goal | Status | Auth | State (one line) | Top gap |
|---|---|---|---|---|---|
| 1 | Generic object navigation | partial | 6 | 313-row placement table plus door/gate/ladder rules; early towns mostly answered | 'Climb top/bottom' is refused on 146 placements, including the Cook's Assistant mill ladder; underground Climb-up has no row and drops players into the void (84 placements) |
| 2 | IF1/component decoder and CS2 tooling | core | 8 | 104,285/104,285 components and 21,098/21,098 scripts decode | Documented entry points and memory still point at the stale 20,918-script decoder, and the r4/r5 tools import it |
| 3 | Shops | partial | 5 | 193 wiki stores, client-script prices, personal shelves, restock | 210 rows in 25 stores sell Convert-only legacy ids for 1 coin; 60 free samples are charged; value-1 items are sold at 1 coin |
| 4 | Potions | core | 8 | 1,023 pinned ids; a live-wiki spot-check agreed in every case | Daemonheim potions, beer and wine keep unaudited 910 effects; antifire is state-only |
| 5 | Prayers: combat effects | partial | 7 | Book, quick prayers, drain, protection, curses, Soul Split | Defence prayers feed the RS2 NPC roll, not an RS3 armour rating |
| 6 | NPC dialogue at scale | partial | 4 | 1,832 transcripts, 79% of placed talkers reach one | Wrong sections for high-traffic NPCs (Duke, Man x23, Woman x20, Veronica); Hans truncated; {{Tact}} actions not executed; 56 names shadowed by legacy 910 text |
| 7 | Death mechanics | partial | 5 | Escrow, gravestones and the office instance work in the live client | Office opens on no-risk deaths; wiki "always kept" items are escrowed; wrong Death NPC with no Reclaim; respawn 40 tiles off |
| 8 | NPC placement | core | 6 | 4,349 overlay ids / 14,297 placements | The id-validity gate leaves 1,547 placements inert; a dev Turael stands in Lumbridge; Jacquelyn is disabled |
| 9 | Combat abilities and adrenaline | partial | 4 | 19 abilities with wiki windows and cooldowns; 2026 ability damage formula | Legacy auto-attacks (230%) coexist with abilities; no Constitution abilities and few Defence ones; the 141-item gear gate refuses most weapons |
| 10 | Ranged and magic NPC attackers | partial | 4 | 526 exact max hits, 15 creatures with projectiles, damage-type split | RS2 hit chance with crushDef for every style; 232 SPECIAL attackers refused; aggression only within 1 tile |
| 11 | Combat data for modern monsters | partial | 4 | 1,926/2,701 rows admitted; Cow, Goblin 12355 and Guard match the wiki | Sub-10-LP maxima inflated (Man 8 -> 100 LP); Lumbridge goblins 11232-11240 and all 950-only creatures refused |
| 12 | Quest registry and requirements | core | 5 | 7 registered; cache prerequisites, skill and QP gates enforced | Only 14 QP reachable; no shared completion pipeline; the accept screen is disarmed |
| 13 | Multi-stage varbit quests | partial | 4 | 7 quests end to end with exact wiki rewards | 5 of 52 F2P quests; WitchsPotion acceptance dead at line 61 for five rounds |
| 14 | World item spawns | core | 7 | 1,007 rows seeding; town samples match the wiki pins | One 60 s timer for all but 5 items; 17 untakeable rows; no dungeon spawn lines |
| 15 | Quest ingredient gathering | core | 7 | Dairy cows, wheat, hopper/controls/flour bin, eggs | Prized dairy cow ignored; only Mill Lane's flour bin is linked; mill ladder refused (#1) |
| 16 | Treasure Trails | partial | 3 | Easy tier, 6 steps, caskets matching the wiki | 6 of 99 easy steps; no emote or map clues; only 8 goblin ids drop clues |
| 17 | Achievements | minimal | 1 | Navigation to the page only | No award path; the cache index-57 catalogue (5,086 records) is unread |
| 18 | Minigames | minimal | 1 | Activities browser only | Nothing playable; the solo candidates (Sorceress's Garden, Brimhaven, Puro-Puro, Fight Cave) are unported |
| 19 | Player-owned houses | absent | 0 | Furniture workbenches only | The post-rework house (portals, homestead 63,33, storage 139146) has no handler; the legacy House.java builds the pre-rework house |
| 20 | Fairy rings | partial | 5 | 41 codes plus Zanaris, chatbox code entry | 4 placeable rings (DIS, DLS, DJS, AIS) refused because the probe searched around the wrong anchor; invalid codes refused instead of landing near Zanaris; no quest/staff gate |
| 21 | Spirit trees and transports | partial | 4 | Ships, charters, carpets, canoes, 29 lodestones | Spirit trees unrouted natively; every lodestone unlocked at login; no gliders |
| 22 | Weapon poison | absent | 0 | Probe only | No Apply buff, proc or poison damage |
| 23 | Defenders | partial | 5 | Warriors' Guild dummy and cyclopes loop, 1/50 defender roll | No defender passive; Attack points only |
| 24 | Familiar combat | partial | 4 | 25 cache-verified profiles, 2 offensive scrolls | 59 combat familiars refused; creatures never target familiars |
| 25 | Invention augmentation | partial | 4 | Augment, gizmos, charge drain, combat and tool item XP | Augmented items cannot be disassembled or siphoned; 81 of 84 perks inert; the save acceptance has been broken for 3 rounds |
| 26 | Archaeology collections and relics | minimal | 2 | Adjacent content only (40% donation bin) | No collector hand-in; no chronote sink; no relics or mysteries |
| 27 | Divination portents and signs | partial | 4 | Signs of life, item protection and respite work | Restoration portents never called, and 10x over-heal when they are; death and degradation signs inert |
| 28 | Farming extras | core | 7 | Compost mound, scarecrow, leprechaun | Dragon manure missing; no compost potion; no auto-compost |
| 29 | Slayer coverage | partial | 3 | 13 masters, 509 wiki assignment rows | 61 of 159 categories unassignable because the melee-only table was never regenerated; the task pool depends on regions loaded since boot |
| 30 | Wilderness and PvP | minimal | 2 | Legacy bounds feed a few checks | No wall crossing, Vala toggle or skull; the bounds wrongly include a strip east of Varrock |
| 31 | Player trading | core | 7 | Two-screen bilateral atomic trade, 11,673 eligible ids | No money-pouch coins, wealth scale or lending |
| 32 | Grand Exchange | absent | 0 | Refused; the clerk's Exchange opens Sets | Offer packet not derived (candidate opcode 154, 21 bytes) |
| 33 | Friends and clan chat | partial | 4 | Friends, ignores, PMs, local public chat | Friends Chat and Clan buttons fail silently; flat 400 capacity |
| 34 | Random events | excluded | 7 | Legacy customs correctly unreachable | Roadmap row mis-scoped; the authentic Seren spirit, Divine blessing and Catalyst are absent |
| 35 | Appearance and makeover | partial | 5 | Makeover Mage, Thessalia, Hairdresser | Non-retail "remove your equipment" refusals; ribbon Appearance tab is display-only |
| 36 | Music player | partial | 5 | Catalogue UI, playlist, jingle channel | Only about 241 of 1,400 tracks can ever unlock (910 region table) |
| 37 | Emotes | partial | 5 | 22 base emotes, 24 cape emotes | Curtsy is silently dropped; rows 22-229 are unarmed |
| 38 | Skilling pets | partial | 5 | 29 pets with production roll hooks | 11 wiki-published modifiers hard-coded as -1; XP-lock refusal; no follower |
| 39 | XP lamps, dailies, trivia | partial | 5 | 116 ordinary lamps, exact wiki XP table | 753 special lamp ids uncovered; no Daily Challenges |
| 40 | Skillcape perks | minimal | 2 | Cooking and Agility perks only | 27 of 29 perks absent; the Boost option says "not ported" |
| 41 | Item sets, recolours, capes, ore box | partial | 6 | All 183 cache sets, hooded capes, dyes, ore boxes | Ore-box cap reads the boosted level; the clerk's Exchange opens Sets |
| 42 | Bank presets and metal bank | partial | 6 | 18 presets, placeholders, metal bank | No preset names, Load Last, BoB presets or pouch deposit |
| 43 | Day/night and skyboxes | partial | 4 | Atmosphere packet; dev-only `;;nxt sky` | The retail Skybox/Filters menu (interface 623) and High Contrast are dead clicks |
| 44 | In-game object editor | core | 7 | Dev tool, atomic save, pinned | One stale row disables every saved edit |
| 45 | Tutorial | minimal | 1 | Invented, optional Lumbridge guide | RS3 Tutorial Island is in the cache (area 714, NPCs 25273+) and unbuilt |
| 46 | Quest completion scroll | partial | 3 | Opens and closes correctly | Uses the Davendale tutorial screen 859; no QP total or jingle |
| 47 | Dungeoneering floors | minimal | 2 | Four fixed real-map chambers | No procedural floors; instances are rotation 0 only and one map square |
| 48 | In-dungeon skilling | partial | 4 | Wiki-matched XP tables for 7 skills | Food heals 10x too much; no tools required; guaranteed catches |
| 49 | Sophanem Slayer Dungeon | excluded | 0 | Not attempted, per the roadmap | Map squares are empty shells in the cache |
| 50 | Region.clip transform-aware | partial | 7 | Resolves 7,477 of 17,581 transforming placements | 1,753 placements differ from the client's var-0 drawing (none are town doors) |

---

## 3. Live-session defects (22 Sep afternoon capture), by severity

The source is `live.md`. "Proven" means reproduced against a copy of the save through the real engine.

| Sev | ID | Defect | Confidence | Root cause (file:line) |
|---|---|---|---|---|
| 5 | D1 | Native characters never regenerate LP | proven | `World.java:523` skips `!isAcceptingAid()`; `acceptAid` defaults false (`Player.java:1539`) and nothing native sets it. When regen does run it is a flat 10 LP per 11 ticks; RS3 gives 0.1% of max per 6 s out of combat |
| 4 | D2 | Respawns at 100 LP instead of full; respawn restores no stats | suspected | `Native950MeleeCombat.java:292` uses `getMaxHitpoints()` from the *current* Constitution level, and nothing restores drained stats. The trigger (Constitution level 1) points at the unlogged `;;nxt level` (`Native950DevelopmentCommands.java:487-502`), but the XP arithmetic does not close. **Ask the user whether `;;nxt level` was used on 21-22 Sep** |
| 4 | D3 | Lumbridge Man hits 0 or 100 LP (wiki max 8) | proven | Sub-unit wiki max refused, 910 row kept (`Native950NpcCombatCatalog.java:195`); roll ×10 at `Native950MeleeCombat.java:526`. 101 early-game placements affected |
| 4 | D4 | Legacy 230% auto-attacks alongside abilities; abilities weaker than swings | proven | `Native950MeleeLoadout.java:19` sets `LEGACY_AUTO_ATTACKS=true`, with a stale comment |
| 4 | D5 | 36% of attackable early-game placements refused, including goblins 11234/11236/11240 | proven | `Native950NpcCombatCatalog.java:28-29,69,79,111`: the 910 identity gate plus missing rows. 251 of 698 across six towns |
| 3 | D6 | Death's office opens on deaths that risked nothing (7 of 8) | proven | `Native950Death.java:131-136`, `Native950DeathsOffice.java:335` |
| 2 | D7 | Respawn tile 3217,3258; wiki 3221,3219 | proven | `Native950Death.java:53` |
| 2 | D8 | Unarmed swings always deal 0 | proven | 10-LP floor at `Native950MeleeFormulas.java:189` |
| 2 | D9 | Unarmed ability says "Attack a nearby creature" | likely | `Native950AbilityLoadout.java:75` returns null, which becomes a target error at `Native950OffensiveAbilities.java:282` |
| 2 | D10 | varp 10348 (Het's Oasis masonry) dropped; 722/1899 unbound | proven | Missing from `ui-bindings-950.json` |
| 2 | D12 | NPC-to-player accuracy is the RS2 roll | proven | `Native950MeleeCombat.java:513-515` |
| 2 | D13 | Death valuation by cache value; overflow fee floor 1,000 | suspected | `Native950DeathLedger.java:178-193, 62-65` |
| 2 | D14 | Unhandled client opcodes logged without payload | proven | `Native950GameTransport.java:139` |
| 1 | D11 | Rejection messages end in ".." | proven | `Native950Interactions.java:2637` |

**Found by the census, not by the user, but it will disconnect a player:** using Exchange or History on a
GE clerk from a distance runs a legacy RouteEvent that dereferences the null `geManager`
(`NPCHandler.java:1048/2017`). The exception escapes the unguarded `Native950Interactions.afterMovement:1025`,
and `Native950World.phase` closes the session. It affects clerks in Varrock, Prifddinas and a modern area,
plus the GE Tutor. Reproduced in `census-work/legacy-npc-route-probe.log`.

**What the player saw, explained:** "killed by a Man, missing every swing". The player entered each fight
at 100 LP (no regen, plus D2). Each Man landing was 100 LP (D3). Unarmed damage of 0.5-1.6 LP floors to 0
(D8). With the Bronze 2h, the Legacy window (D4) one-shots the Man at Strength 1.

---

## 4. The most important unported 910 systems

The source is `census.md`. A native player reaches legacy code through only seven routes. Legacy
controllers never auto-start for native players (refuted by probe), and legacy NPC subclasses cannot be
constructed in the native world (`NPC.java:458-460`).

| System | Native status | Why it matters | Port approach |
|---|---|---|---|
| **NPC drops** (drops.json, `NPCDropTableRolls`) | runs, but with the 910 algorithm | Largest roadmap blind spot. 862 of 1,089 tables have rate sums over 300%; Cow drops a Staff of air 71%; 299 attackable identities drop nothing; charms roll per colour; ground timer is 60 s (wiki 120 s) | Replace with the wiki Bucket `dropsline` model (Always + one main roll + tertiary + RDT) |
| **NPC encounter scripts** (193 CombatScripts, 372 keys) | none run | 321 SPECIAL rows refused: every adult dragon, KBD, KQ, GWD generals, Corp. Blocks dragon Slayer tasks | Build a native encounter seam; start with standard dragonfire (about 25 placed dragon identities) |
| **Legacy NPC click handler** (`NPCHandler`) | fallback | GE clerk disconnect; shadows 56 transcripts; custom donor, trivia and "get lost" branches | Contain failures; deny-list; claim natively |
| **Legacy object handler** (7,578 lines) | unreachable | Entry point for minigames, boss lairs, pickables, crystal chest | Port feature by feature (pickables first) |
| **Teleport jewellery, tablets, spade Dig** | unreachable | Glory "Rub", tablet "Break" and generic Dig are all missing | Native item options with wiki destinations |
| **Bosses** (GWD, KBD, KQ, Corp, DKs...) | none | High player value; placed identities are refused or fight as plain monsters | After the encounter seam; static lairs first |
| **Barrows, Fight Caves** | none | Solo, high value; the Fight Cave can use a rotation-0 instance | Needs the encounter seam, ranged/magic NPCs and generic Dig |
| **POH (legacy House)** | none | About 3,400 lines, but it is the *pre-rework* house | Reference only; the 950 cache is the post-rework house |
| **Procedural Dungeoneering** (12,032 lines) | none | Blocked on instance rotations 1-3 and multi-square instances | Validate rotations first |
| **Lunar and Ancient spellbooks** | none | Outside the roadmap; quest-gated in retail | Later, with the quest framework |
| **World events** (Evil Tree, Shooting Star, WildyWyrm...) | excluded | Authentic RS3 and not in the roadmap | Later |
| **Do not port** | - | Legacy achievements, random events, Duel Arena, Crucible, Bounty Hunter, bots, gambling, donations, GIM seasons, Root of Evil, Death's Bounty, TriviaBot | Gate or deny-list the reachable pieces (`;;` commands, Wise Old Man, Druid) |

---

## 5. Cross-cutting authenticity problems

1. **The 10-LP engine unit.** One engine HP is 10 LP, and damage floors to that unit. The effects:
   - Sub-10-LP hits vanish: unarmed damage is always 0.
   - Sub-10-LP maxima are replaced by inflated 910 figures (Man 8 -> 100, Rat 4 -> 150, Cave goblin 4 -> 300).
   - Reflect, heal and poison effects are quantised.
   - Mixing units has produced two 10x heal bugs: portents and Daemonheim food.

   The long-term fix is moving the engine to 1 LP (XL, touching saves and hundreds of acceptances). The
   round-6 fix is LP-resolution rolls with probabilistic rounding to engine units, plus one shared
   `wiki LP -> engine` helper and a grep of every heal and damage constant in the Native950 layer.
2. **Two combat models at once.** Player-to-NPC uses RS3 (affinity, f(x), damage potential). NPC-to-player
   uses RS2 levels from 910 npcstats against the player's 2009scape crushDef, for all three styles. Legacy
   auto-attacks also run beside 2026 abilities. This affects #5, #9, #10, #11, #23 and #24.
3. **The 910 identity gate applied to wiki-authored 950 placements.** 713 placed ids (1,547 placements)
   are inert. It blocks #8, #11 and #29 (Jacquelyn), and the Lumbridge training field.
4. **Stale generated tables.** Slayer monsters were filtered against the melee-only catalogue of the
   fourth pass and never regenerated. Shops mapped wiki names to the first same-name id and hit 710
   deprecated Convert-only ids. A boot check that refuses Convert ids in content tables would prevent a
   recurrence.
5. **Runtime state used as a content index.** The Slayer task pool reads `World.getNPCs()` over lazily
   loaded regions.
6. **Native combat bypasses `Player.applyHit`.** `Native950MeleeCombat.damage` sets HP directly, so every
   legacy defensive effect is dead (portents, Ancestor spirits, Dungeoneering portents). New defensive
   effects need one explicit hook there.
7. **Silent failure surfaces.**
   - Unrouted interface buttons only increment `rejectedActions` (`Native950Interactions.java:1754`).
   - Unhandled opcodes are logged without payload.
   - A deferred RouteEvent exception closes the whole session.

   Live captures cannot tell a dead button from a working one.
8. **Legacy 910 text and behaviour shadowing RS3 data.** The NPCHandler chain runs before transcripts, and
   910 examine text carries a "GE: <cache value>" prefix. The cache and the wiki are richer than the 910
   source for achievements, the tutorial, the POH and the completion screen.
9. **Tests protecting wrong content.** `Native950TranscriptsAcceptance.java:142` asserts the historical
   Duke menu. WitchsPotion (line 61) and InventionFourthPass (line 446) have been stuck for 3-5 rounds, so
   their later checks never run.
10. **Tooling drift.** The complete CS2 decoder lives only in `Valthyron952/tools`. The documented entry
    points and the memory note point at a stale copy that misses 180 scripts, and `verify_950_components`
    silently reads the 947 cache when it is imported.
11. **Undecided target date.** Content removed from the wiki after the 950 cache (divine locations,
    16 Mar 2026) needs one user decision: "current wiki" or "revision-950 era".

---

## 6. Round-6 plan

**Setup.** Scratch repo `temp/top50/repo`, baseline **029136b**. One worktree per stream at
`temp/top50/wt/r6-<stream>` on branch `r6/<stream>`. The survey's `r6s/*` branches hold no commits and can
be deleted. Each agent follows `AGENT-BRIEF.md`: audit, implement, test with real encrypted client inputs
through the router, report, then adversarial verification. Every report must end with **live steps that
tell fixed from broken in one attempt**, because rounds 4 and 5 showed that a passing acceptance is not
proof.

**Save feature tags.** 1-21 are in use. The next free tag is 22, assigned to `systemsui` (skybox and
filters). Tag 23 is reserved for `skillingfix` if it needs one. Any other stream must request a tag rather
than take one.

**Shared files and contracts.**

- `Native950MeleeCombat.java` is touched by four streams, each in a separate region:
  - `vitals`: respawn and death, about lines 285-300 and 797-831, plus the tolerance check at 634-635.
  - `combatmath`: swing, ability and NPC roll, lines 400-530.
  - `npccombat`: catalogue registration only.
  - `skillingfix`: one call inserted in `damage()` for player targets, about line 660, to a new
    `Native950DefensiveEffects.beforePlayerDamage`.
- `Native950NpcCombatCatalog.java` is owned by `npccombat`. It adds `Profile.maxHitLifePoints()` (wiki
  LP, -1 when unknown). `combatmath` only reads that accessor, with the old `maxHit*10` path as fallback.
- `Native950Interactions.java` is touched by five streams, each in a separate block:
  - `dialogue`: afterMovement guard at :1025 and NPC claims.
  - `worldnav`: object claims at :1109-1151 and :1277-1281.
  - `quests`: quest NPC and object claims.
  - `skillingfix`: the Boost line at :2204.
  - `systemsui`: the fallthrough log at :1754, `reject` at :2637 and the 1465:11 ops.
- `Native950ActionRouter.java` is touched by `dialogue` (clerk claims and the deny-list) and possibly
  `worldnav`.
- `Native950World.java` is touched by `quests` (quest NPCs, :755-760) and `npccombat` (Turael
  suppression). The latter should prefer the population tables.

**Merge order.** vitals -> npccombat -> combatmath -> skillingfix -> dialogue -> worldnav -> quests ->
economy -> drops -> systemsui. Run the full acceptance batch after **every** merge, not only at the end:
round 5's double adrenaline payment auto-merged cleanly.

### Stream 1: `vitals` (priority 1). Life points, respawn and death flow
Goals #7 and #30 (bounds only). Live defects D1, D2, D6, D7.

- **D1.** Drop the Accept-Aid clause from the player branch of the restore task (`World.java:523`).
  Implement the wiki rate: 0.1% of max LP per 6 s out of combat, carried with a fractional LP
  accumulator. Cite the wiki's out-of-combat definition, and refuse to guess resting unless its page gives
  a number.
- **D2.** Make respawn restore every skill to its XP level before setting HP to the base max. Log hp, max,
  Constitution level, equipment bonus and HPReduction at every native respawn. Log every `;;nxt`
  sub-command before dispatch.
- **D6.** `commit()` returns whether *this* death escrowed anything. Owe the office only then, or when the
  first-death tutorial is owed.
- **D7.** Move `RESPAWN` to a verified clear tile at 3221,3219.
- Import the wiki `kept_on_death` table (27,964 name-verified ids, cached). Items marked always or
  alwaysinclwild are never escrowed and do not count toward the three kept.
- Spawn the office Death as 8867, route option 4 "Reclaim items", and re-pin `death-950.properties`.
- Use the message "Oh dear, you are dead!".
- Add native wiki Wilderness bounds (wall at about y 3525) that drop the Varrock strip, and switch the
  five native callers to them.

**Proof.** Log in with the save copy (hp 10): the LP orb rises over 60 s out of combat. Die to a Man
carrying only a bronze pickaxe and tinderbox: the player respawns at 3221,3219 with full LP, both items
are kept, and no office instance is built. Die carrying a rune item: the office opens and Death 8867
shows "Reclaim items". Acceptances must fail on 029136b and pass on the branch.

### Stream 2: `combatmath` (priority 2). RS3 damage and accuracy on both sides
Goals #9, #10, #5, #11. Live defects D3 (roll half), D4, D8, D9, D12.

- **LP-resolution rolls.** Roll in LP, then round probabilistically to engine units, so the expected value
  is exact. Apply this to player swings, ability hits, bleeds and NPC hits. NPC max hits come from
  `maxHitLifePoints()` when present.
- **D4.** Delete `LEGACY_AUTO_ATTACKS`. The ordinary swing becomes the 2026 basic attack: fixed 3-tick
  cadence, 110-130% of `Native950AbilityLoadout.base`, usable unarmed, and keeping round 5's single 9%
  adrenaline payment.
- **D12.** Rebuild NPC-to-player hit chance as H = affinity × NPC accuracy / (armour + f(Defence including
  prayer levels)). Use the player's per-style affinity from the wiki, NPC accuracy from cache param 29,
  and armour rating from worn param 2870. Remove 2009scape crushDef from the live path.
- **D9.** Give unarmed and gear refusals their own message before the target check.
- Widen the melee ability gear gate from the 141-item roster to "resolved melee weapon plus unmodified
  worn items".

**Proof.** A distribution probe of at least 10,000 rolls agrees with the wiki formulas. A regression fails
if the Legacy window returns. Live, a Strength-1 player with a Bronze 2h fights a Lumbridge Man:
- Swings land about 10-20 LP (log shows 160-190 before).
- Over 20 Man landings, none is 100 LP.
- Unarmed punches occasionally show 10.
- Adaptive Strike unarmed names the missing weapon.

**Risk.** Familiar cadence, Invention per-hit XP and many pinned acceptances assume weapon-speed swings.
Update them explicitly, never by loosening the tests.

### Stream 3: `npccombat` (priority 3). Early-game creatures can be fought; Slayer table regenerated
Goals #11, #8, #29. Live defects D5 and D3 (data half).

- **Identity gate.** Admit ids placed by a pinned wiki table on that table's own cache-name pin, instead of
  the 910 comparison (`Native950NpcCombatCatalog.java:28-29`).
- **Author native rows from RS3 infoboxes.** Each row carries LP, `maxHitLifePoints`, Attack/Defence
  levels, armour, accuracy and speed. Attack animation only where the param-2816 struct chain verifies it.
  The set:
  - Goblins 8638, 11232-11241 and 13247-13250.
  - Giant rats 20500/20501, giant spider 20499, swamp frog 27733, spider 61, imp 708.
  - Woman, Warrior, Archer, Monk and Wizard 32424-32436.
  - Cow 14999, Guard 9234, Lumbridge guardsman 9213.
  - Then the remaining Lumbridge and Draynor placements by count.
- **Wiki LP maxima for the 101 legacy-unit placements.** Man, Woman, Chicken, Rat, Thief and Dark wizard
  rows get their wiki LP maximum (Man 8, Chicken 15, ...).
- **Slayer.** Regenerate `slayer-monsters-950.tsv` without the `profile==true` melee filter. Replace the
  `World.getNPCs()` gate with a static placed-and-admitted index. Settle abyssal demons (42 vs 180) from
  the cache. Enable Jacquelyn. Suppress the dev Turael `spawns.json` row in Lumbridge.

**Proof.** At startup, refused attackable Lumbridge placements drop from 112 to a stated small remainder,
each with a reason. Live:
- Attacking goblin 11234 in the Lumbridge east field starts a fight, with no "not available" message.
- Jacquelyn in Lumbridge gives a task.
- Turael is absent at 3219,3258.
- A Slayer task for a ranged or magic category can be credited.

### Stream 4: `dialogue` (priority 4). The GE clerk disconnect and wrong conversations for common NPCs
Goal #6.

- **Disconnect.** Contain deferred RouteEvent exceptions in `afterMovement` (log, reject, keep the
  session). Claim GE clerks 24853/24854/19911-19915/24539-24542 and tutor 6521 natively: Exchange keeps
  today's Sets behaviour until #32 exists, History gets a reply, Talk-to plays the transcript.
- **Harvester section choice.** Never pick a Historical, event or "During..." section when a current
  sibling exists. Prefer the "Random Interactions" and "Generic" pools. This fixes the Duke, Man and Woman.
  Veronica, Xenia and Gertrude also get their current sections, though `quests` claims Veronica and
  Gertrude natively.
- Parse plain-bullet menus after "Select an option" lines. This restores Hans and 84 others.
- Execute `{{Tact}}` shop-open and fixed-price exchanges (Karim's 1-coin kebab) through `Native950Shops`
  and the atomic exchange helpers.
- Deny-list legacy branches that shadow transcripts or are custom: Horvik, Lowe, Zaff, Thessalia Talk-to,
  Aubury, Wydin, Scavvo, Ellis, the Wise Old Man donor store, Pikkupstix and the Druid donator gate. Keep
  real services behind native claimants.
- Fix the Duke assertion at `Native950TranscriptsAcceptance:142`, and the probe's fixed-tile placement.

**Proof.** An encrypted-input acceptance clicks Exchange on a distant clerk and the session survives. Live:
- Duke Horacio offers "Have you any quests for me?".
- Hans's "Talk about something else" shows a four-option menu.
- A Lumbridge Man gives a random-interaction line, not the THING scene.
- The general store's "What are you selling?" opens the shop.

### Stream 5: `drops` (priority 5). RS3 drop model and tables
Goals #11 and #16 (clue sources). Census system: NPC drops.

- Harvest the wiki Bucket `dropsline` (`drop_json`, `rare_drop_table`) for placed attackable identities,
  in order of placement count.
- Replace the independent-row, 3-item algorithm with the wiki model: Always, one main-table roll,
  tertiary, then RDT access where published. Keep the 910 table only for identities with no wiki data,
  and flag them.
- Charms drop one per kill. The public ground timer becomes 200 ticks (120 s).
- Easy clue sources and rates follow the wiki's published F2P sources.
- Record provenance per row.

**Proof.** A 1,000-kill probe per creature. Cow: always bones, cowhide and raw beef, never a Staff of air.
Goblin: the published main table plus the clue rate. Live: kill a Lumbridge cow and a goblin and check the
drops. Dropped loot stays visible for 2 minutes.

### Stream 6: `economy` (priority 6). Shop ids, free samples, examine, guide prices
Goals #3, #41, and #32 (data only).

- Remap the 210 Convert-only shop rows to the wiki GE ids (`work/legacy-remap.tsv`). Add a boot check
  that refuses any content-table id whose option 1 is "Convert".
- Withhold value-1 rows whose client price diverges from the wiki by 10x or more (Thalmund's Wares, toy
  stores, Slayer gloves...), each with a named reason.
- Bind the client's varp-305 "Free!" section for the 60 free-sample rows, with Take 1/5/10/50/500/All and
  per-player free stock.
- Examine by id from the wiki item infobox, with no "GE:" prefix. Remove the Sell-tab "Item ID:" debug
  line (`Inventory.java:664`).
- Import Module:GEPrices, GELimits and GEIDs into a pinned resource with a `Native950GuidePrices` loader,
  for later death valuation, the wealth scale and the GE.
- Read the ore-box milestone from the base Mining level.

**Proof.** Live:
- The Lumbridge General Store shows the bronze dagger, tinderbox and hammer under "Free!", and Take 1
  costs no coins.
- A remapped Rune platebody (45543) is bought at the wiki price and can be worn.
- Examining it prints "A rune platebody." with no price.

### Stream 7: `worldnav` (priority 7). Navigation, transports and gathering the framework already supports
Goals #1, #20, #21, #15, #30 (wall crossing).

- **Ladders.** "Climb top/bottom" climbs to the top or bottom of the object's own same-tile stack.
  Underground Climb-up with no table row at y >= 6400 is refused instead of moving the player into the
  void.
- **Stiles and shortcuts.** Stile 112215 "Climb over". GE underwall tunnel 9311/9312 (Agility 21, wiki).
- **Wilderness.** Wall and ditch crossing (1440-1444, 65076-65087, 23271), with the wiki warning.
- **Fairy rings.** Rows for DIS, DLS (plane 3), DJS (plane 1) and AIS (plane 2) at the probed placements,
  lifting the exactly-42 check. An invalid code lands near the Zanaris ring. State the ungated policy.
- **Spirit trees.** A native owner for 68973/68974/1317/92994 "Teleport" and "Talk to", reusing
  `SpiritTree.teleports()` and the fairy-ring guards. State the quest-gate policy.
- **Gathering.** Milk the prized dairy cow 137437. Link every hopper, controls and flour-bin triple.
  Native pickables for flax, cabbage and potato with the wiki Farming XP and respawn.

**Proof.** Live:
- "Climb top" on the Mill Lane Mill ladder lands on plane 2 beside the hopper.
- Climbing a Lumbridge farm stile crosses it.
- Code DIS reaches the Wizards' Tower ring.
- The GE spirit tree (1317 at 3186,3509) teleports to the Gnome Stronghold.
- Picking flax gives 1 flax and Farming XP.

### Stream 8: `quests` (priority 8). Completion pipeline and two more F2P quests
Goals #13, #12, #46.

- Fix `Native950WitchsPotionAcceptance` line 61 to buy through Betty's shop, then remove the dead Trade
  branch.
- Add a registry `complete(player, key)` that publishes QP, opens the completion screen, plays the "Quest
  Complete 3" jingle (id pinned from the cache) and sends the chat line. Migrate all 7 quests to it.
- Implement Ernest the Chicken (varp 2183) and Gertrude's Cat (varp 2175) from their wiki quick guides and
  transcripts. Rewards must match the wiki pages exactly; re-read them, the survey figures are
  second-hand. Claim Veronica, Oddenstein, Gertrude, Shilop, Wilough and Fluffs natively.
- If time remains, decode which completion interface retail uses (1244 vs 277/380) and switch
  `Native950QuestCompletion` to it.

**Proof.** WitchsPotion runs to its final check. On a new character, each new quest runs start to finish
through encrypted inputs, with save/relog at every stage. Live: complete Gertrude's Cat and see the quest
points go from 14 to 15, hear the jingle, and receive the kitten.

### Stream 9: `skillingfix` (priority 9). Unit-mix heal bugs and wiki-published values left at "unpublished"
Goals #27, #48, #38, #40, #28.

- **Shared unit helper.** Add one `wiki LP -> engine` helper, and grep the Native950 layer for heal and
  damage constants in the wrong unit.
- **Portents.** Wire restoration portents: heal ÷ 10, gated on Constitution (and Divination when
  attuned), called from the new `Native950DefensiveEffects.beforePlayerDamage` hook.
- **Defence cape.** Add its perk on the tag-16 life cooldown through the same hook.
- **Daemonheim food.** Use the wiki LP ÷ 10 (`Native950DaemonheimResources.java:211`).
- **Skilling pets.**
  - Set the 11 wiki-published modifiers and add the Archaeology roll hooks.
  - Remove the XP-lock refusal.
  - Firemaking rolls on ground fires with T=4.
- **Cape perks and Boost.**
  - Mining: 5% double core ore.
  - Fishing: 5% extra catch.
  - Skillcape "Boost" gives +1 through the timed boost owner.
- **Small data fixes.**
  - Dragon manure 43965 counts as an ultracompost input.
  - The Dwarven army axe gives its +3 XP only on copper and tin.

**Proof.** JUnit checks the pet `chance()` against the wiki formula. Live:
- With a portent of restoration I, a creature hit below 50% heals 150 LP, not 1,500.
- A cooked heim crab in a dungeon heals 200 LP.
- The skillcape "Boost" raises the level by 1.

### Stream 10: `systemsui` (priority 10). Dead clicks, dropped writes, diagnostics and tooling
Goals #37, #43, #35, #33, #2. Live defects D10, D11, D14.

- **Emotes.** Route Curtsy on both ops for both genders, with a cache-verified sequence.
- **World-map button 1465:11.**
  - Op 3 gives the single-world reply.
  - Op 4 opens Skybox and filters (623), whose varbits 28041/42883-42885/42898-42909 persist on tag 22
    and republish at login.
  - Op 5 is High Contrast (varbit 55460).
- **Dead Social buttons.** Friends Chat (1109) and Clan (1440) buttons reply "not available on this
  server".
- **Diagnostics.**
  - A distinct "unrouted interface action" log line at the fallthrough.
  - D11: fix the doubled full stop.
  - D14: a 32-byte hex preview for unhandled opcodes.
- **D10 bindings.** Pin and bind varp 10348 with varbits 50890-50893, and varbit 1899 through
  `Native950ExitUi`.
- **Makeover.** Remove the non-retail equipment refusals from the Makeover Mage and Hairdresser. Thessalia
  uses her transcript line.
- **Tooling.** Redirect the root `tools/verify_950_ui_scripts.py` and
  `protocol-analysis/ui-scripts-950-evidence.json` to the round-3 versions. Switch
  `tools/death2/cs2_decode_950.py`. Pin FLAT to the 950 cache on import. Update `AGENT-BRIEF.md`; the user
  updates the memory note.

**Proof.** Live:
- Right-click the world map, choose Skybox/Filters: 623 opens and the chosen skybox survives a relog.
- A male's right-click Curtsy animates.
- Login no longer logs "Dropped sendConfig(10348".
- The Makeover Mage opens while armour is worn.
- Clicking Join Chat produces a reply.

### Deferred (one line each)

- **Engine unit migration to 1 LP.** XL, touching saves, food, poison, prayer and hundreds of
  acceptances. Probabilistic rounding in round 6 covers the player-visible harm first.
- **Dragonfire and native encounter seam (#10, bosses, dragon Slayer tasks).** High value, but a new
  system. Plan it for round 7, after `combatmath` settles the NPC roll.
- **Grand Exchange (#32).** Blocked on deriving the offer packet (candidate opcode 154) from the client
  binary. `economy` supplies the price data first.
- **Death valuation by GE price (D13).** A small follow-up once `economy`'s `Native950GuidePrices` has
  merged. The overflow over-50 rule needs a user decision.
- **Achievements (#17).** Needs the index-57 decoder and derivation of how completion reaches the client
  first. Research, not implementation.
- **Music region table (#36).** Value 5, but it needs about 28 batched wiki fetches plus validation. First
  in line for round 7.
- **Instance rotations 1-3 and multi-square instances (#47, #19).** A research unblocker, best done as one
  live-look experiment. Procedural Dungeoneering and POH wait on it.
- **POH (#19).** The post-rework house needs the build-mode interface and plot terrain identified first.
- **Tutorial Island (#45).** XL, and needs a policy decision on mandatory enrollment plus a lobby choice.
  Do the feasibility probe of region 15170 first.
- **Minigames (#18) and Fight Cave.** Depend on the encounter seam and on ranged/magic NPC combat.
  Sorceress's Garden is the first solo candidate.
- **Invention disassembly of augmented items and perk effects (#25).** A self-contained M-L block. Fix the
  broken save acceptance alongside it.
- **Treasure Trails expansion (#16).** Each target needs a cache pin and a placed NPC. Better after
  `dialogue`, `npccombat` and `drops` land.
- **Weapon poison (#22).** Worth doing only after the LP-resolution rolls exist.
- **Defender passive, Warriors' Guild points (#23).** Small value; fold into the round-7 combat follow-up.
- **More familiars and familiar targeting (#24).** Encounter ownership assumes one player target.
- **Archaeology collections (#26).** Needs bounded new save state and a dialogue substitute; round 7
  skilling.
- **Lodestone activation (#21).** Needs a migration decision for saves that have everything unlocked.
- **Fairy ring and spirit tree quest gates (#20, #21).** Gating now would lock everyone out; this is a
  policy decision.
- **Trading pouch coins, wealth scale (#31).** Low urgency for a single-player server.
- **Friends Chat and Clans (#33).** Unverified wire; low single-player value.
- **Seren spirit and Divine blessing (#34 re-scope).** End-game only. Record in the roadmap that the
  legacy random events must not be ported.
- **Bank presets extras (#42), lamps and dailies (#39), item-set dyes (#41).** Low value per effort.
- **Region.clip var-0 transforms (#50).** Census shows no town door is affected.
- **Object editor row isolation (#44).** Dev tool; no edits are saved yet.
- **Item spawn extras (#14).** Low value.
- **Sophanem Slayer Dungeon (#49).** Excluded by the roadmap.

### Questions for the user (decisions the plan needs)

1. Was `;;nxt level` used on 21-22 September? This would confirm or rule out D2's trigger.
2. Target date for removed content: the current wiki (divine locations are historical since 16 Mar 2026)
   or the revision-950 era?
3. The fairy ring and spirit tree quest and staff gates: keep them ungated until the quests exist?
4. Death overflow beyond 50 stacks: RS3's destroy-cheapest rule, or keep today's deliberate refusal?

### Answers from the user (22 September 2026)

1. Yes, `;;nxt level` was used during the live test. It sets both level and XP, so the low life-point
   maximum came from a Constitution level set by hand, and D2 reduces to restoring stats on respawn.
2. Revision 950 is the current RS3 revision and the wiki describes exactly this cache: follow the current
   wiki, with no era split. Content the wiki lists as removed (for example divine locations) should be
   withdrawn.
3. Fairy rings and spirit trees stay ungated until their quests exist.
4. Death follows the RS3 wiki's rules, including overflow beyond what Death can hold. That is scheduled
   right after the round-6 merge (it needs the guide prices and the new death policy together); see
   `temp/top50/r6/FOLLOWUPS.md`.
