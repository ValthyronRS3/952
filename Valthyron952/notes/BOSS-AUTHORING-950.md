# BOSS-AUTHORING - how to port one boss onto the native 950 boss framework

The boss agent's reference. Design source: `temp/bosses/design/FOUNDATION.md` (revision 1); when this guide and FOUNDATION
disagree, FOUNDATION wins and the disagreement is reported to the coordinator. C0 copies this file into the repo as
`notes/BOSS-AUTHORING-950.md`; from then on that copy is authoritative for implementers.
Path shorthand: **C/** = `game/com/rs/game/player/client/`, **R/** = `resources/native950/`, **T/** = `tests/modern947/`.

Contents: 1 ground rules - 2 what you write - 3 data files - 4 the module - 5 the battle - 6 the encounter - 7 damage -
8 player effects - 9 defences and phases - 10 presentation - 11 instances, entrances, hard mode - 12 rewards - 13 pre-step
APIs - 14 helpers - 15 the kit - 16 obligations and the report - 17 pitfalls - 18 worked sketch: King Black Dragon.

---------------------------------------------------------------------------------------------------------------------

## 1. Ground rules

- **The current RS3 wiki wins every contradiction** (950 = current RS3). Legacy 910 code is reference only (ids to verify,
  rotations, chunk templates, tiles). Old School values are never used. Content the wiki marks removed is not built.
- **Your dossier** `temp/bosses/dossiers/<key>.md/.json` is your research base. Re-check anything marked UNKNOWN or
  doubtful yourself (`b_wiki "<Page>"`, `"<Page>/Strategies"`, `"Transcript:<Page>"`, Bucket `infobox_monster`/`dropsline`).
  Identity comes from infobox ids checked by name in `dumps/npcs.txt` / `objects.txt` / `items.txt`; map-pin ids can be
  years stale; size-1 cache copies are never kill ids (DECISIONS #7).
- **Add files only** (FOUNDATION 3.6). Your branch diff against master shows only `A` entries matching
  `C/Native950B<Camel>*.java`, `T/Native950B<Camel>*.java`, `R/bosses/<key>/*`. If a hook, primitive or shared-file change
  is genuinely missing, STOP and report it to the coordinator with the evidence; never patch a shared file.
- **Every number lives in data** (`profiles.tsv`, `attacks.tsv`) with page, section, revid and a verbatim quote, never as
  a Java constant. An unknown number is an APPROXIMATED row that needs the coordinator's approval id in
  `design/APPROXIMATIONS.md`; a client-visual-only gap is a LIMIT row. Neither may hide server logic.
- **Life points everywhere.** Every boss API takes wiki LP; the chain converts to engine HP (LP/10) once. Never divide by
  ten yourself.
- **World thread only, boss clock only.** No threads, sleeps, `CoresManager`, `WorldTasksManager` (including helpers such
  as `World.spawnTemporaryObject*`), no wall time; timers are `Native950BossClock` ticks through the battle timeline.
- **Randomness only through `Native950BossRandom`** (`battle.random()` / `fight.random()`; `Native950BossRandom.live()`
  returns the kit's override when one is installed).
- Java 8, ISO-8859-1 source, the surrounding style. New files may use either line-ending convention.

---------------------------------------------------------------------------------------------------------------------

## 2. What you write

| file | content |
|---|---|
| `C/Native950B<Camel>.java` | the module (`implements Native950BossModule`); `<Camel>` = the roster key in CamelCase (`king-black-dragon` -> `Native950BKingBlackDragon`) |
| `C/Native950B<Camel><Part>.java` | encounter scripts (one per NPC kind), battle script, lair/room logic, loot allocator |
| `C/Native950B<Camel>Acceptance.java` | the acceptance on the kit (section 15); compiles WITHOUT your other classes (obligation O') |
| `T/Native950B<Camel>Test.java` | JUnit for pure mechanics (selection weights, phase machines, formulas, hit chance B++) |
| `R/bosses/<key>/identity.properties` | identity (3.1) |
| `R/bosses/<key>/profiles.tsv` | one row per NPC form (3.2) |
| `R/bosses/<key>/attacks.tsv` | every attack and every script constant (3.3) |
| `R/bosses/<key>/drops.tsv` + `drops.properties` | only when R/drops-950.tsv does not cover the forms or the policy needs named groups (3.4) |
| `R/bosses/<key>/presentation.tsv` | every 950-only id you emit, with evidence (3.5) |
| `R/bosses/<key>/pets.properties` | if the boss has a pet (3.6) |
| `R/bosses/<key>/pins.properties` | SHA-256 pins of every cache id you depend on (3.7) |
| `temp/bosses/reports/<key>.md` | the report (16.2), outside the repo |

Your module row already exists in `Native950BossModuleTable` (id, key, class name, save budget); the registry loads your
class reflectively once it lands. Your tag-40 budget is the row's budget (bytes); document your slot map (0..15) in the
module's javadoc.

Workflow: `b_new <name>` -> data -> code -> `b_compile <name>` often -> JUnit (`b_test`) -> acceptance (`b_run`) ->
`b_compile_full <name>` -> `b_check_eol <name>` -> commit on `b/<name>` as you go (`git -C <wt> add -A && git -C <wt>
commit -q -m "<name>: <what>"`) -> report. Use `temp/bosses/out/<name>-scratch/` for probes and logs.

---------------------------------------------------------------------------------------------------------------------

## 3. Data files

### 3.1 identity.properties

```
key=king-black-dragon
name=King Black Dragon
killIds=50
hardModeKillIds=
forms=50                      # every encounter NPC id incl. transform children (concrete ids, never a multi-NPC parent)
beastsStruct=28652            # -1 when none (Bork, Exiled KQ, Demon Flash Mob)
log=2730
# credit.<npcId>=<otherKey>   (TokHaar-Jad 15208 -> tztok-jad)
# hardMode.<normalId>=<hmId>
instanceStruct=30558
instanceStructHard=-1
maxPlayers=200
timerMaxPlayers=1
```
The registry indexes `forms`, `killIds` and `hardModeKillIds` for your NPC hooks as well as `npcIds()`, so a transform
never loses its hooks.

### 3.2 profiles.tsv (one row per form)

Produce it with `tools/bosses/harvest_profiles.py <key> <page> <npcId>[:<versionAnchor>]...` (Bucket `infobox_monster` +
the page revid). It fails when Bucket has several rows for one id and you gave no `versionAnchor` (General Graardor 19355
has two). Then fill the animation columns yourself from the dossier (legacy id verified present in 950 and
render-compatible via `BossIdFacts render=<renderId>:<seq,...>`), and the `headIcon` column from the definition's
opcode-102 icons (`BossIdFacts npc=`).

Columns: `npcId form versionAnchor lifePoints level size speedTicks maxMelee maxRanged maxMagic maxNecro maxSpecial
accMelee accRanged accMagic accNecro armour affWeakness affMelee affRanged affMagic weakness attackLevel defenceLevel
primaryStyle aggressive poisonStart immuneStun immunePoison immuneDeflect immuneDrain immuneReflect headIcon attackAnim
blockAnim deathAnim deathTicks respawnTicks cacheDisagreement wikiPage revid bucketDate`.

Rules the builder enforces: LP a multiple of 10 (else the row says `APPROX`); accuracy, armour, affinities and speed come
from THIS file (the engine asks your profile before the cache params, H45); `bindImmune = stunImmune`; any cache value
that disagrees with the wiki is written into `cacheDisagreement` (e.g. `acc29=1924` for KBD) and verify fails if it is
missing; `respawnTicks -1` = module-owned respawn.

### 3.3 attacks.tsv (every number)

Columns: `attack form type hardness minLp maxLp prayer accuracy resolve telegraphTicks cooldownTicks weights splash effects
page section revid quote approx`.

- `type` MELEE / RANGED / MAGIC / NECROMANCY / TYPELESS. TYPELESS needs `hardness` SOFT or HARD (wiki "Hitsplat": soft
  typeless is affected by damage modifiers but not prayers; hard typeless by almost nothing). Dragonfire is `MAGIC` with
  `prayer=TIER:<tier>`.
- `prayer`: the fraction a correct protection prayer removes (0.5 ordinary PvM, 1.0 Jad, 0.25 Corp, 0 for "not reduced";
  wiki "Template:Prayer effectiveness modifiers"). Forced 0 for TYPELESS.
- `accuracy` ROLL (hit chance against the player's armour and affinity) or ALWAYS (typeless default; "A large number of boss
  mechanics" bypass hit chance, wiki "Hit chance").
- `resolve` LANDING (default: accuracy, roll and prayer are evaluated when the hit lands) or LAUNCH with a citation.
- `telegraphTicks`: telegraph (animation/spotanim/projectile) to damage, in ticks (`Native950BossClock.ticks(seconds)` =
  round(seconds / 0.6)). Obligation T asserts it on the wire.
- `weights`: `<pool>:<weight>` list for random selection (`inReach:2,outOfReach:2`).
- `splash`: `-` or `<radius>:SAME|SPLIT_EVENLY|FALLOFF[:perTile]`.
- `effects`: `;` list of `<effect>[:args][@chance]`, applied only when the hit lands: `bind:<ticks>`, `stun:<ticks>`,
  `poison:<startLp>`, `drain:<skill|all-but:ids>:<levels>`, `adrenaline:<tenths>`, `defensiveReset:<ticks>`,
  `prayerDrain:<points>`, `summoningDrain:<points>`.
- Script constants (phase thresholds, bind ticks of a non-attack mechanic, timers) are `const:<name>` rows (value in
  `minLp`/`maxLp`).
- `quote` is verbatim wiki text containing the number; `approx` is `-` or an approval id (`APX-<key>-<n>`).

`Native950BossAttacks.load(KEY)` gives you `attack(name)`, `pick(random, pool)`, `telegraphTicks(name)`,
`cooldownTicks(name)`, `constant(name)`. The generic `Native950BossAttacksTest` and `check_citations.py <key>` check every
row.

### 3.4 drops.tsv + drops.properties

Same grammar as `R/drops-950.tsv` (T/N/R/F records, `C/Native950DropTables.java:20-35`), with named groups (`main`,
`secondary`, `healing`, `journals`, `uniques`, `energy`, `tertiary`, `charms`, `pet`). Generate with
`tools/bosses/harvest_drops.py <key> <page> [--hard <page>] <npcId>...`. Omit the file when every kill id is already in
`R/drops-950.tsv` and the default most-damage policy fits (the KBD's t341 is). Pet rows live in group `pet` (rolled by the
pet rules, never by the table roll); charm rows in `charms`.

### 3.5 presentation.tsv

Columns `kind id sha256 evidence quoteOrLink note`; kinds `SPOT TRANSFORM SEQ PROJ LOC LOCSEQ SOUND IFACE VARP VARBIT HINT
CAM BAR BUFF NAME PLAYER_TINT PLAYER_TRANSFORM`. A SPOT already in the 910=950 verified list (`isVerifiedGraphic`) needs
no row. Evidence (one of):
- (a) the 950 cache links the id to this boss (the NPC's params/structs, e.g. the ability-guide structs; its render or
  sequence frames);
- (b) the 910 and 950 definitions agree on the fields that matter (spotanim: model, sequence, scale, recolours; sequence:
  frame group; loc: model) - both hashes recorded;
- (c) a literal wiki quote naming the id, with revid.
SEQ rows also need `BossIdFacts render=` compatibility; TRANSFORM rows must be `forms=`; tint values need 950 evidence
(never converted from 910 colours by guesswork).

### 3.6 pets.properties

`item=`, `petStruct=`, `petNpc=`, `denominator=`, `hardDenominator=`, `family=`, `modifier.<condition>=<multiplier>`.
Chance (wiki "Boss pets"): f = (1 + min(floor((K + K_H) / (D x P / 5)), 9)) / D; the pet goes to the loot recipient.

### 3.7 pins.properties

`B_OUT=<label> b_probe <name> tools/bosses/BossPinGen.java BossPinGen <out> key=<key> npc=.. item=.. object=.. varp=..
varbit=.. enum=.. struct=.. anim=.. spot=.. script=..` - the `Native950QuestPinFile` format (`count=` + one
`index.archive.file=<sha256>` per definition), verified at runtime by `Native950QuestPinFile.verify("/native950/bosses/<key>/
pins.properties")` from your `verifyCacheBindings`. Pin every id you depend on; never pin an id you have not checked by
name in the dumps.

---------------------------------------------------------------------------------------------------------------------

## 4. The module (`Native950BossModule`, FOUNDATION 2.1)

Implement only the hooks you need; every default is "not mine". Claims are cheap and side-effect free (they run on every
click and approach tick); the action re-checks everything the claim checked; never claim option 6 (examine); `visible` and
`matches` allocate nothing.

| need | hooks |
|---|---|
| identity and verification | `key()`, `npcIds()`, `objectIds()`, `itemIds()`, `verifyCacheBindings()` |
| entrances / exits / lair objects | `acceptsObject` + `useObject` (usually via `Native950BossEntrances`), `approach`, `examineObject`, `matches` (multiloc children), `acceptsItemOnObject`/`useItemOnObject` |
| NPC options other than Attack (Talk, Challenge, Investigate, Use) | `handlesNpc` + `interactNpc`; `acceptsItemOnNpc`/`useItemOnNpc`; `examineNpc` |
| Attack gating | `attackRefusal` (module-wide) and the encounter's `attackRequested`/`attackRefusal` |
| per-viewer NPCs (stone clones, private adds) | `visible(viewer, npc)` |
| items (keys, pieces, pet scales) | `handlesItem`/`useInventory`, `handlesPair`/`combine` |
| your interfaces and prompts | `handleButton` (check YOUR interface is open), `text` (only while YOUR prompt is pending) |
| movement into/out of areas | `afterMovement` (use `Native950BossAreas.Watch`) |
| login/logout | `onLogin`, `logoutRequest` (refuse/defer: return text, record the request), `onLogout` (idempotent, before instance cleanup) |
| deaths | `onPlayerDeath` (never move the player), `graveTile`, `respawnTile`, `safeDeath`, `teleportRefusal` |
| world | `standing()` (SUPPRESS/ADOPT rows), `adopt(npc)`, `populateRegion(region)`, `isAuthoredRow`, `worldTick`, `worldCleared` |
| ordinary NPCs you own (GWD followers) | `aggressionRadius`, `tolerant`, `aggressionSuppressed`, `onNpcDeath` |
| other systems | `portalDestination()`, `devTile()`, `describe(p)` |

Death-policy precedence: the module that owns the player's context (the session they are a member of, else the public
battle whose arena contains them) answers first, then the other modules, then the foundation defaults
(`Native950BossDeath`: grave = the instance's grave tile, respawn = the hub, practice mode = safe). A `respawnTile` inside
your own instance requires a non-null `safeDeath` (otherwise Death's office cannot open and the audit fails).

**World tear-down.** When the last player logs out, every NPC is removed (`clearNativeNpcs`). Your `worldCleared()` runs
first: drop cached battles and NPC references. Every cached battle field is tested as `battle == null || battle.closed()`.
Public battles are re-created by `populateRegion` on the next population; instance contents are rebuilt by your spec's
`onBuilt` on the next entry.

**Placement.** Legacy `spawns.json` rows of your identities: SUPPRESS in `standing()` and place your own NPC in
`populateRegion`. Pinned wiki-table rows (GWD1 `cities/gwd1`, world supplements): ADOPT and take over in `adopt(npc)`
(`battle.adopt(npc, encounter)`). Check every home tile with `Native950BossAreas.floorFree(tile, size)` (it loads the
region; `World.isFloorFree` is always false on an unloaded region).

---------------------------------------------------------------------------------------------------------------------

## 5. The battle (`Native950BossBattle`, FOUNDATION 2.2)

- Open: public lair `Native950BossBattle.open(this, bossKey(), null, ARENA, Native950BossRandom.live())`; instance: inside
  `spec.onBuilt(s -> s.open(ARENA, Native950BossRandom.live()) ...)`; staged fights call `session.open(...)` again.
- NPCs: `spawn(id, sourceTile, encounter)` (fighting NPC with a profile from `profiles.tsv`), `place(id, sourceTile)`
  (no Fighter: dormant bosses, fonts, portals, face NPCs; clicks reach your `handlesNpc`), `adopt(npc, encounter)`,
  `remove(npc)` (no death), `kill(npc, deathAnimation)` (dies with no credit). Requests made during a combat pass are
  applied right after it (R5): the NPC appears after the current pass, never mid-iteration.
- Coordinates are SOURCE coordinates; the battle maps them (`battle.tile(source)`).
- Roster (`roster().admit/release/atStart`) = who is in the fight (accepted the challenge, entered the arena); KC stays
  damage-based. `participants()` = LP dealt per player (familiars credit their owner); `aggressionTicks(p)`.
- Timeline: `after(ticks, name, action)`, `every(interval, name, keepGoing)` - FIFO per tick, boss clock, cancelled on
  close/abort. Battle script: `setScript(b -> ...)` runs every tick after the battle's fighters (escape tunnels, hazards
  with no NPC, between-phase spawns).
- Hazards: `hazardHit(p, attack)`, `hazardTiles(tiles, attack, ticks)`, `hazardArea(centre, r, attack, ticks)` - the source
  is the battle (no aggression, no retaliation, no KC).
- Arena objects: `placeObject(id, type, rotation, sourceTile, lifetimeTicksOr0)` -> handle (`remove`, `replace`,
  `animate`); allow-list them as `LOC` rows; they are removed on close/abort/release/tear-down.
- Rewards: `setLootPolicy(...)`, `setManualCredit(true)` + `creditKill(npc, player)` (multi-NPC bosses and objective kills:
  QBD's final artefact, RotS when all six are down), `setAddRewards(npcId, NONE)` only with a citation (adds and
  bodyguards otherwise keep their ordinary drops, Slayer and clue credit).
- Flags and state: `setHardMode` (before the first spawn), `setPractice`, `phase/setPhase`, `state(Class)/setState(obj)`,
  kill clock (`startClock` is automatic on first damage; `elapsedTicks`).
- Lifecycle: `abort(message)`, `close()`, `closed()`.

---------------------------------------------------------------------------------------------------------------------

## 6. The encounter (`Native950BossEncounter`, FOUNDATION 2.3)

One object per fighting NPC. It is ticked by the combat owner in a deterministic order (battles in open order, fighters
in spawn order).

| callback | when | notes |
|---|---|---|
| `attached(f)` | once, after the Fighter exists | set defences, respawn policy, first timers |
| `move(f)` | every tick (step 3), every state | return true when you moved or held the NPC (no engine follow) |
| `tick(f)` | every tick (step 6c), every state (IDLE, ENGAGED, UNTARGETABLE, INVULNERABLE, DYING, HIDDEN) | return true to let the profile swing run; most bosses return false and attack through the facade |
| `wantsIdleTicks(f)` | when the battle is idle (nobody engaged or rostered, nothing pending) | return true for dormant bosses that wake on approach, worm spawns between phases, wave gaps |
| `selectTarget(f, eligible, current, threat)` | step 3 | eligible = alive, visible, in arena, same plane, not relocating; bosses are never tolerant |
| `provokable(f, p)`, `attackRequested(f, p)`, `attackRefusal(f, p)` | Provoke; Attack clicks; every attack admission | a non-null string refuses with that text |
| `incoming(f, hit)` | a player hit on this NPC, after immunity and NPC prayer | `hit.setLifePoints(lp)`, `hit.absorb()` (splat shown, HP unchanged), read `style()`, `kind()`, `ability()`, `special()`, `weaponId()`; hits you request here land later (R7) |
| `lethal(f, hit)` | a hit would kill | return N >= 1 to survive at N LP (phase change in the same tick) |
| `died(f, credited)` | death, before rewards | then the respawn policy |
| `respawned(f)` | ENGINE or MODULE respawn done | |
| `playerDied(f, p)` | any lethal path, every battle the player is in | their pending hits/DoTs/effects are already cancelled |
| `left(f, p, why)` | LEASH, TELEPORT, LOGOUT (before instance evacuation), DEATH, DESPAWN | |
| `reset(f)` | no engagement and no roster member left | HP is not restored unless your respawn policy says so |
| `statusResisted(f, p, kind)` | a player stun/bind on your immune NPC | Telos "breaks free" style reactions |
| `playerAbility(f, p, name)` | an ability event from the ability layer | e.g. Freedom clearing your bleed (when abilities exist) |

The facade (`Native950BossFight`) is your only handle on combat: context (`npc`, `profile`, `battle`, `random`, `now`,
`state`, `home`, `target/setTarget`, `engaged`, `eligible`, `nearest/farthest/randomOf/topDamager`, `threat`,
`nextAttackTick/setNextAttack`, `inMelee`, `distance`, `lineOfSight`, `lifePoints/maxLifePoints/percent`), damage (section
7), player effects (section 8), NPC state (section 9) and presentation shortcuts (section 10).

Multi-attacker rules you can rely on: every player who clicks Attack gets their own engagement; everyone swings, uses
abilities and switches targets freely; area abilities hit every admitted battle NPC; walking away or running out of ammo
affects only that player; after a kill nobody resumes without clicking. Leash = your arena (plus a 64-tile cap).

---------------------------------------------------------------------------------------------------------------------

## 7. Damage (FOUNDATION 2.5)

Build attacks from `attacks.tsv` (`A.attack("Dragonfire")`), then:

| call | lands | use |
|---|---|---|
| `f.hit(p, a)` -> `Result` | now (inside step 6), else queued to this tick | instant melee, instant specials |
| `f.hitLater(p, a, ticks)` -> `Pending` | after `ticks` | delayed hits with a fixed delay |
| `f.projectileHit(p, a, graphic, geometry)` -> `Pending` | after the projectile's flight | breaths, bolts; flight must match `telegraphTicks` or the data is wrong |
| `f.tileHit(tiles, a, ticks)` / `f.areaHit(centre, r, a, ticks)` | on landing, to whoever stands there | dodgeable mechanics |
| `f.splitHit(players, a)` | now | "divided between the players" |
| `battle.hazard*` | as above, battle source | no-NPC hazards |
| `f.damageNpc(other, lp, look)` | now | clouds hitting souls, reavers exploding; no ledger, no credit |
| `f.dot(p, Native950BossDot)` / `f.poison(p, start, cadence, decay)` | every interval | bleeds, viruses, poison |

Resolution happens at LANDING by default (accuracy roll, damage roll, dragonfire tier, prayer fraction, deflect, modifier
matrix, one LP -> engine conversion, splat, death path). Landing-aware numbers: `Builder.lifePoints((landing, random) ->
...)` with `landing.playersWithin(r)`, `landing.distanceToNpc()`; splash rules; `onLand(landing -> ...)` and the typed
effects run only when the hit applied; `onMiss(followUp)`; `Pending.retarget(p)` for bouncing bombs; `instakill()` /
`bypass(LIFE_SIGNS, IMMORTALITY)` only with a citation.

Never: call `applyHit`, `setHitpoints`, `getNextHits().add`, `Native950Projectiles.*` or `Native950Packets.*` from boss
code (the source-rules test fails the build); deal damage from `worldTick` (it is queued to the combat phase anyway);
choose a `look` that contradicts the attack's type.

Hit display: boss hits carry a display kind (MELEE/RANGED/MAGIC/NECROMANCY/TYPELESS/POISON/HEAL/CRITICAL/BLOCKED); until
R-H binds a kind's hitmark, that kind is refused on the wire and counted as a reason - your acceptance must then list it
with `expectRefusals(reason, n)` and the report must carry a LIMIT row. Hits over 32,767 LP need `oversized()` and are an
enumerated display clamp.

---------------------------------------------------------------------------------------------------------------------

## 8. Player effects (FOUNDATION 2.21)

`f.stun(p, ticks)` (no walking, eating, teleporting, spells, attacks, keybind prayer/equipment - wiki "Stun"),
`f.bind(p, ticks)` (no walking by any route), `f.freeze(p, ticks)` (no walk/eat/teleport/attack, still hittable);
`f.effect(p, key, stacks, ticks, spec)` for stackable debuffs with buff-bar icons (`BUFF` presentation rows);
`drainSkill`, `drainPrayer`, `disablePrayers`, `addAdrenaline/scaleAdrenaline/drainAdrenaline` (TENTHS: 1000 = 100 %),
`drainSummoning`, `drainRunEnergy`, `drainPotionTimers`, `resetPotionEffects`, `defensiveReset`, `lockAbilities(MOBILITY|
DEFENSIVE|ALL)`, `knockback`, `relocate(p, tile, TELEPORT|FORCE_WALK)` (the player stays engaged), `aggress(p)`,
`clearPlayerDots()`. Durations are boss-clock ticks. Defensive abilities (Freedom, Resonance, Barricade, Devotion,
Debilitate, Reflect, Provoke, Incite, Immortality) are NOT native: declare the interaction on the attack
(`interactions(...)` / `freedomClears`) so it works when they land, and list each one the wiki names as a LIMIT row.

---------------------------------------------------------------------------------------------------------------------

## 9. Defences and phases (FOUNDATION 2.7)

- `Native950BossDefences.builder()`: `immune(styles)`, `immuneToFamiliars`, `prayer(style)` (must match the form's head
  icon), `hardCap`, `softCap`, `stunImmune/bindImmune/poisonImmune/drainImmune/deflectImmune`, `threshold(percent)`;
  `f.setDefences(d)` on every form change. Deflect-immune NPCs send "You are unable to reflect damage back to this
  creature." (wiki).
- Order for a player hit: quest hook -> style immunity -> NPC prayer -> your `incoming` -> soft cap -> hard cap -> shared
  pool -> `lethal` -> HP.
- Phases: `lethal` or `threshold`, then change phase in the same tick. Transforms: `f.transform(childId, keepLifePoints)`
  (same size; concrete child ids; allow-listed TRANSFORM row). Different size: `battle.remove(old)` + `battle.spawn(new)`.
  Scaling (enrage LP, armour drops, clones): `f.setProfile(Native950BossProfiles.derive(key, id, scale), keepPercent)`.
- `setUntargetable(true)`: no new attacks, swings do not fire. `setInvulnerable(true)`: hittable for 0 (blocked splat),
  attackers' timers and adrenaline advance. Never `setCantInteract` (it retires the fight).
- Shared health: `Native950BossSharedHealth` (combat-mechanics) - one pool for N NPCs.
- Respawn: `setRespawn(ENGINE)` (profile timer, public lairs), `MODULE` (hidden until `f.respawn()`; instances use the
  spawn-speed ticks 120/83/45), `NEVER` (adds). Regeneration of boss NPCs is off; regenerate in your script if the wiki says so.

---------------------------------------------------------------------------------------------------------------------

## 10. Presentation (FOUNDATION 2.15)

Use only the facade/presentation calls: `f.animate`, `f.graphic`, `f.say`, `f.face`, `f.faceTile`, `f.projectile`,
`f.tileGraphic`, `Native950BossPresentation.overlay/var/hint/camera/sound/npcName/bar/playerTint/scene/locAnim`. An id
that is not 910=950-verified must be a `presentation.tsv` row with evidence; it is admitted only for effects you queue on
your battle's NPCs or participants (the same id from other code stays refused). Blocks with no live use yet (NPC force
movement, tints, new hitmarks, Geometry beyond heights/delay/speed, head-icon block, camera shake) are behind verified
flags until a LIVE-LEDGER entry confirms them in the user's client; until then your report carries a LIMIT row citing
"pending ledger". The boss health display is the standard NPC hitbar until the boss-hud pre-step (DECISIONS #5).

---------------------------------------------------------------------------------------------------------------------

## 11. Instances, entrances, hard mode (FOUNDATION 2.9-2.11)

```java
Native950BossInstanceSpec spec = Native950BossInstanceSpec.builder(KEY)
    .template(Native950Instances.Template.timed("<key>", localEntry, new Native950Instances.Copy(sx, sy, w, h, srcPlane, 0, 0, dstPlane, 0)))
    .arrival(ARRIVAL_SOURCE).exit(OUTSIDE).grave(GRAVE)
    .maxPlayers(n).timerMaxPlayers(n).spawnSpeeds(true).practice(allowed).hardMode(allowed, soloOnly)
    .instanceStruct(normalStruct, hardStruct)
    .onBuilt(s -> s.open(ARENA, Native950BossRandom.live()).spawn(ID, HOME, new MyEncounter()))
    .build();
```
- Copy the whole lair the dossier names (clipping the walkable floor blocks tiles in the instance). Rotation 0 unless the
  instances stream proved rotations 1-3 for your locs.
- Instances are free (DECISIONS #9), last one hour from creation, survive the owner leaving and the world tear-down
  (contents rebuilt by `onBuilt` on the next entry), are rejoinable and joinable by name.
- Entrances: `new Native950BossEntrances.Entrance(objectId, tile, expectedOptions[1..5], kinds[])` - list only the options
  YOU own (`null` kind for options another module owns, e.g. a GWD1 chamber door's "Open"). `accepts(...)` in
  `acceptsObject`, `use(this, ENTRANCES, p, o, option, spec, requirements, publicEntry)` in `useObject`, `verify(ENTRANCES)`
  in `verifyCacheBindings`. `Requirements.refusal(p, kind)`: quest gates (`Native950BossQuestGates.refusal(p, questKey,
  activity)`), skills, KC, keys, Teleport Block, items - with the wiki's refusal text.
- Hard mode: `identity.properties` `hardMode.<id>=<hmId>`; `Native950BossHardMode.registerUnlock(KEY, rule)`; HM rows in
  profiles/attacks/drops; HM KC in tag 40.

---------------------------------------------------------------------------------------------------------------------

## 12. Rewards (FOUNDATION 2.12-2.14)

- A kill id's death pays: KC for every damaging participant (tag 26 via the Beasts struct, or tag 40), KC message,
  personal best, loot, pet roll, Slayer, clues, RuneMetrics, collection log. Practice mode pays nothing.
- Default loot policy: most damage. Others: `eachParticipant(minShare)`, `damageRanked(...)`, `topNRare(...)`,
  `container(kind, inner)`, `custom(allocator)` with the Kit (`roll(group)`, `rollRow`, `always`, `dropAt(owner, tile,
  items)`, `award(p, items, BACKPACK|BANK|CONTAINER|GROUND)`, `owns(p, item)`, `ranking()`).
- Reward containers (chest, coffer, trove, claim NPC) persist in tag 41. The reward INTERFACE is not derived yet (R7; 1284
  is the Calendar on 950): do not bind any interface id for it; use the interim route the coordinator approves.
- Pets: `pets.properties`; unlock text from the transcript in your dossier.

---------------------------------------------------------------------------------------------------------------------

## 13. Pre-step APIs you may call (FOUNDATION 2.26)

They exist as skeletons from C0 (they throw "<pre-step> not landed" until their owner merges), so you can compile and write
JUnit against them; a boss that needs one does not close before the pre-step merges.

| API | owner | used by |
|---|---|---|
| `Native950Dragonfire.resolve` (tiers in `R/bosses/dragonfire-tiers.tsv`) | dragonfire (pilot) | KBD, QBD, ED2, Vindicta (if confirmed) |
| `Native950BossLairState.register/value/set/matches` | lair-state-varbits (pilot) | KQ ropes, Nex barrier, Araxxor web, Corp cave, Telos exit, KK shortcut |
| `Native950BossWaves` (tables, run, logout deferral, resume, HUD) | wave-minigames (pilot) | Jad, Har-Aken |
| `Native950BossGwd1` (faction KC, chamber refusal/deduction, Zaros access) | gwd1-dungeon (wave 3) | generals, Nex |
| `Native950BossHud` | boss-hud (wave 4) | back-fill |
| `Native950BossHeart` (sigil, reputation, barrier) | heart-of-gielinor (wave 5) | GWD2 bosses, Telos |
| `Native950BossRotations`, `Native950BossEnrage` | rotations-enrage (wave 5) | Vorago, Araxxor, RotS, Telos |
| `Native950BossWorldEvents` | world-event-scheduler (wave 6) | Demon Flash Mob (if live) |
| `Native950BossEliteDungeons` | elite-dungeons (wave 8) | ED1-ED3 |

---------------------------------------------------------------------------------------------------------------------

## 14. Helpers

- `Native950BossClock.now()` (ticks), `Native950BossClock.ticks(seconds)`; `utcMillis()` only for wiki date rotations.
- `Native950BossRandom`: `unit`, `between`, `chance`, `pick`, `weighted`; `scripted(...)` / `seeded(seed)` in tests.
- `Native950BossAreas.rect/union`, `Area.mapped(instance)`, `floorFree(tile, size)`, `Watch`.
- `Native950BossQuestGates.refusal(p, questKey, activity)` - every gate is SATISFIED until the quest is native.
- `Native950BossKey.of(key)`, `forNpc(id)`.
- `Native950BossState.get/set/getInt/setInt(p, KEY, slot, ...)` - tag 40 within your budget.
- `;;nxt boss <key> status|tp|kc|reset` for live checks by the user (local connections only).
- Cache facts: `B_OUT=<label> b_probe <name> <project>/temp/bosses/tools/BossIdFacts.java
  BossIdFacts npc=.. obj=.. seq=.. spot=.. item=.. render=<render>:<seq,...>`.

---------------------------------------------------------------------------------------------------------------------

## 15. The kit (FOUNDATION 2.23)

```java
public static void main(String[] args) {
    Native950BossAcceptanceKit.main(args, "King Black Dragon", k -> {
        k.scenario("entry: private encounter builds the lair", s -> { ... });
        k.scenario("melee max 864 LP", s -> { ... });
        ...
    });
}
```
- Sessions: `new Native950BossAcceptanceKit(user, start)` is a real session (encrypted inputs, save store); `k.party(user,
  start)` adds another. Ticks are driven manually (`tick(n)`, `until(cond, cap, what)`), 600 ms virtual clock per tick.
- Inputs are encrypted client packets through the real router: `object`, `npc`, `attack`, `ability`, `prayer`,
  `quickPrayers`, `eat`, `drink`, `walkTo`, `use`, `button`, `text`, `closeModal`, `logoutButton`.
- Preconditions are server-side only: `levels`, `gear`, `give`, `prayerPoints`, `adrenalineTenths`, `bar`, `liveRegions`.
- Determinism: `rolls(...)`, `lethal()` (max rolls, player LP above every max, every reduction off), `harmless()`,
  `bossRandom(...)`, `dropRolls(...)`. Portents are pinned by the kit. Never depend on luck.
- Expectations decode the wire with independent decoders: `expectRolledMax`, `expectMaxHitOnWire`, `expectMinHitOnWire`,
  `expectMiss`, `expectPrayerMatrix`, `expectTelegraph`, `expectDodge`, `expectStatus`, `expectAnimation`,
  `expectSpotanim`, `expectProjectile`, `expectMapAnim`, `expectTransform`, `expectAttackCycle`, `expectMessage`,
  `expectVarbit`, `expectKill`, `expectLoot`, `expectPlayerDeath`, `relog`, `expectNoRefusals`, `expectRefusals`,
  `expectHookFailures(0)`, `expectNoForeignEngagement`.
- Scenarios are isolated: a failing scenario is reported by name and the next one still runs.
- **O' rule**: the acceptance must compile without your other classes - reference ids, keys and data only; reach your
  module with `Native950BossRegistry.module(KEY)` (null on master: every mechanic scenario then fails by name).
- JUnit: `Native950BossTestSupport` (FakeAccess/FixedRolls combat, `step()` in production phase order, `attach(npc,
  encounter)`), `Native950BossBattle.forTests(...)`, `Native950BossRandom.seeded(seed)` for the frequency test (W).

---------------------------------------------------------------------------------------------------------------------

## 16. Obligations and the report

### 16.1 Checklist (FOUNDATION section 5; TESTING.md s10 A-N)

- [ ] A+ every id pinned; 950-only presentation with evidence; every form in `profiles.tsv` with revid (versionAnchor
      where needed); every number in `attacks.tsv` with a quote; `verifyModules()` and `check_citations.py <key>` pass.
- [ ] B+ per attack: rolled LP = wiki max server-side, decoded splat floor/ceil to 10 LP, min where the wiki gives one,
      attack cycle in ticks, decoded display kind once bound.
- [ ] B++ JUnit hit chance for a pinned reference player (NPC -> player and player -> NPC); one decoded miss.
- [ ] F+ every mechanic under the WIKI page's attack/mechanic headings maps to a scenario or JUnit, or to an approved
      APPROXIMATED row / a LIMIT row (client visuals only).
- [ ] G+ prayer matrix per attack (none, matching protect, each wrong protect, matching deflect, +10 % item if named).
- [ ] T telegraph -> damage delta on the wire for every telegraphed attack; dodge window for tile hits.
- [ ] W seeded frequency JUnit for every `weights` pool.
- [ ] I+ KC for every damaging participant (two sessions), once per kill; HM separately.
- [ ] Access, placement (SUPPRESS/ADOPT proven with live spawn flags), engagement, player death inside (hub, office, grave
      where the wiki says), kill, lifecycle (leave, teleport, logout, relog, world tear-down, instance expiry),
      multiplayer, stale/forged input, wire hygiene.
- [ ] O' the acceptance on foundation master without your files fails every mechanic scenario by name (list them).
- [ ] P the verifier's mutation battery (per attack, threshold, status duration, telegraph delay) all caught.
- [ ] Q branch diff = added files only; `Native950BossSourceRulesTest` green.
- [ ] R `expectHookFailures(0)`; `expectNoRefusals()`; enumerated display refusals only.
- [ ] S three consecutive passing runs plus one with a different live seed; `expectNoForeignEngagement` with live regions.
- [ ] U every APPROXIMATED value has an approval id; every LIMIT row cites a ledger entry or "pending ledger".
- [ ] Gate: `b_compile_full`, `gate.sh junit`, `gate.sh accept --all`, `known_fail_compare.sh`, `b_check_eol` 0.

### 16.2 Report `temp/bosses/reports/<key>.md`

1. Summary: what is ported, what is not, gate delta.
2. Identity and data: ids and pins, profile rows (cache disagreements), attacks table (name, numbers, citation).
3. Mechanic -> scenario/test table, built from the wiki headings (no empty cell).
4. APPROXIMATED rows with approval ids; LIMIT rows with ledger ids.
5. Negative control O' (failing scenario list) and the mutation battery results.
6. Foundation gaps found (reported to the coordinator, never patched).

---------------------------------------------------------------------------------------------------------------------

## 17. Pitfalls (each one bit a draft or a review)

1. **World tear-down**: every logout of the last player removes all NPCs. Implement `worldCleared`; test `battle == null ||
   battle.closed()`; rebuild instance contents in `onBuilt`.
2. **Numbers in Java**: a constant without a citation fails review; put it in `attacks.tsv` (use `const:` rows).
3. **Effects at launch**: breath/bomb effects (bind, drain, poison) land with the hit - use `effects`/`onLand`, never call
   `f.bind` when you launch a projectile.
4. **Prayer is a fraction, typeless has a hardness, dragonfire is magic** - never HALVES by habit.
5. **Cache accuracy is not wiki accuracy** (KBD melee 1924 vs 1132, Jad 3031 vs 1486): the TSV wins; record the
   disagreement.
6. **Max hit on the wire**: 864 LP decodes as 860 or 870; assert the server-side rolled LP; keep the player's LP above the
   max and reductions off.
7. **View distance**: NPC_INFO shows NPCs within 15 tiles of the viewer (`Native950NpcInfo.inView`); an arrival tile far
   from the boss makes it invisible until R4 lands - check your geometry and report it.
8. **Home tiles**: `floorFree`, not `World.isFloorFree` (false on unloaded regions); legacy homes are often wrong (KBD
   2270,4701 vs cache 2269,4697).
9. **Instance templates**: copy the whole walkable lair; never a guessed sub-rectangle.
10. **Adds keep ordinary rewards**; only kill ids pay boss rewards. Multi-kill bosses use manual credit.
11. **Stun-immune implies bind-immune** (wiki "Bind"); the profile builder does it - do not undo it.
12. **Head icons come from the form**: a praying boss switches prayer by transform when its forms carry opcode-102 icons.
13. **Transforms need concrete child ids** (`setNative950Definition` refuses ids with `transformTo`) and TRANSFORM rows.
14. **Never `setCantInteract`**: use untargetable or invulnerable.
15. **Presentation only through the facade**: `setNextAnimation`, `setNextGraphics`, `setNextNPCTransformation`,
    `Native950Projectiles`, `Native950Packets`, `Native950QuestPresentation` are banned in boss files.
16. **Claims**: claim only the options you own; never examine; no side effects in claims.
17. **Respawn inside your own instance needs a safe death**, or items are escrowed with no office.
18. **Bucket duplicates**: give a `versionAnchor`; map-pin ids can be stale; size-1 copies are not kill ids.
19. **Tag 40 budget**: stay inside your row's budget; document the slot map.
20. **Teleport Block** and quest gates in entrance requirements, with the wiki text.
21. **O' compile rule**: the acceptance must not import your module class.
22. **Hit display kinds** not yet bound (typeless, poison, heal) are enumerated refusals plus LIMIT rows - never paint a
    typeless hit as MAGIC to hide the refusal.
23. **R5/R7**: spawn/remove/kill requested from callbacks happen after the pass; hits requested from `incoming`/`lethal`/
    `died` land later the same tick - design scripts for that.
24. **Wiki quotes of removed content** (Flash Events, pre-2026 affinities, old damage caps) are history, not rules.

---------------------------------------------------------------------------------------------------------------------

## 18. Worked sketch: King Black Dragon (`king-black-dragon`)

Source: `dossiers/king-black-dragon.md` (research at 5062cf8; re-check its UNKNOWN items before coding). This sketch shows
the shape; the dossier and the wiki decide every number.

### 18.1 Facts

| fact | value | source |
|---|---|---|
| NPC | 50, size 5, level 276, 45,000 LP | wiki infobox; cache |
| home (public lair) | **2269,4697,0** (cache p3336; footprint free); legacy `spawns.json` row 2270,4701 is SUPPRESSED | dossier §2.1 |
| lair floor / arena | x 2255-2289, y 4678-4712, plane 0 (region 9033) | dossier §2.1 |
| arrival and grave | 2273,4681,0 (struct 30558 p3342); grave "in the regular encounter, not the instance" | dossier §2.1, §2.5; wiki "Gravestone" |
| instance template | whole region: source chunks 280..287 x 584..591 (origin 2240,4672), rotation 0; local entry 33,9,0 | struct 30558; dossier §2.1 |
| entrances | 77834 @3051,3521 (Activate, Public encounter, Private encounter, Join private encounter, Rejoin last private encounter), exit 1817 @2273,4680 (Activate) back to the artefact used (Edgeville 3051,3520); Lava Maze 1816 belongs to wilderness-areas | dossier §2.2 |
| requirements | none; Teleport Block refuses entry | dossier §2.3 |
| instance | free, 1 h, max 200, timer only when max players = 1, spawn speeds | dossier §2.4 |
| stats | speed 4 ticks; accuracy 1132 (cache p29 = 1924: disagreement); armour 1132; affinities weakness 90 / melee 60 / ranged 50 / magic 70; aggressive; poisonous 100; immune to stun (so bind); not to poison/deflect/drain | dossier §3 |
| attacks | melee 864 (anim 17781/17782); regular dragonfire 4,960 (17786; spots 3441/3442/3443); freezing (17783; 3438/3439/3440; bind 11 ticks, chance UNKNOWN); shocking (17784; 3432/3433/3434; all stats -2 except Constitution, Prayer, Invention, Archaeology, Necromancy + summoning points); poisonous (17785; 3435/3436/3437; poison 100) | dossier §4.2 |
| selection | no chase; in reach 1/6 melee, 2/6 regular, 1/6 each special; out of reach 2/5 regular, 1/5 each special (legacy, APPROXIMATED) | dossier §4.1 |
| dragonfire | tier `KBD` (Protect from Magic caps like a shield; super antifire nullifies the regular breath, ~400 through for specials) | dossier §4.3 |
| death/block | 17780 / 17779 | dossier §3 |
| records | Beasts struct 28652, varbit 22948, log 2730 | dossier §1.3 |
| loot | most damage; t341 in `R/drops-950.tsv` + tertiaries | dossier §5 |
| pet | scale 33842, 1/2,500, threshold 500, pet NPC 20544, struct 29955 | dossier §5.4 |
| hazards | R4: arrival is 16 tiles from the home footprint (invisible until the player steps north or R4 lands) | dossier §2.1 |

### 18.2 Data (excerpts)

`attacks.tsv` (tab-separated; citations abbreviated here):
```
attack          form type       hardness minLp maxLp prayer      accuracy resolve telegraphTicks cooldownTicks weights                 splash effects                                  page                        section     revid quote                                   approx
Melee           50   MELEE      -        0     864   0.5         ROLL     LANDING 0              4             inReach:1               -      -                                        King Black Dragon           infobox     <rev> "max_melee = 864"                         -
Dragonfire      50   MAGIC      -        0     4960  TIER:KBD    ROLL     LANDING <dossier>      4             inReach:2,outOfReach:2  -      -                                        King Black Dragon           infobox     <rev> "max_spec = 4960"                         APX-kbd-1
Freezing breath 50   MAGIC      -        0     4960  TIER:KBD    ROLL     LANDING <dossier>      4             inReach:1,outOfReach:1  -      bind:11@<chance>                         Bind                        KBD         <rev> "..."                                     APX-kbd-2
Shocking breath 50   MAGIC      -        0     4960  TIER:KBD    ROLL     LANDING <dossier>      4             inReach:1,outOfReach:1  -      drain:all-but:3,5,26,27,28:2;summoningDrain:<n> King Black Dragon/Strategies Strategy <rev> "lowers all stats by 2 ..."            APX-kbd-3
Poisonous breath 50  MAGIC      -        0     4960  TIER:KBD    ROLL     LANDING <dossier>      4             inReach:1,outOfReach:1  -      poison:100@<chance>                      King Black Dragon           infobox     <rev> "poisonous = 100"                          APX-kbd-4
```
(`<dossier>` = the landing delay the dossier settles; `APX-*` ids come from the coordinator's APPROXIMATIONS.md.)

`standing` (in code), `identity.properties` (section 3.1), `profiles.tsv` (row for 50 with `cacheDisagreement=acc29=1924`,
`headIcon=-`, anims 17781/17779/17780), `presentation.tsv` (SEQ 17781-17786 and SPOT 3432-3443 with evidence (a): the
ability-guide structs 30653-30657, unless already 910=950-verified), `pets.properties`, `pins.properties`.

### 18.3 Module

```java
final class Native950BKingBlackDragon implements Native950BossModule {
    static final String KEY = "king-black-dragon";
    static final int KBD = 50, ARTEFACT_EDGEVILLE = 77834, ARTEFACT_LAIR = 1817;
    static final WorldTile HOME = new WorldTile(2269, 4697, 0);        // cache p3336 (dossier 2.1)
    static final WorldTile ARRIVAL = new WorldTile(2273, 4681, 0);     // struct 30558 p3342; also the grave (wiki "Gravestone")
    static final WorldTile EDGEVILLE_EXIT = new WorldTile(3051, 3520, 0);
    static final Native950BossAreas.Area LAIR = Native950BossAreas.rect(2255, 4678, 2289, 4712, 0);
    private static final Native950BossEntrances.Entrance[] ENTRANCES = {
        new Native950BossEntrances.Entrance(ARTEFACT_EDGEVILLE, new WorldTile(3051, 3521, 0),
            new String[]{"Activate", "Public encounter", "Private encounter", "Join private encounter", "Rejoin last private encounter"},
            new Native950BossEntrances.Kind[]{Native950BossEntrances.Kind.ENTER_PUBLIC, Native950BossEntrances.Kind.ENTER_PUBLIC,
                Native950BossEntrances.Kind.START_PRIVATE, Native950BossEntrances.Kind.JOIN_PRIVATE, Native950BossEntrances.Kind.REJOIN_PRIVATE}),
        new Native950BossEntrances.Entrance(ARTEFACT_LAIR, new WorldTile(2273, 4680, 0), new String[]{"Activate"},
            new Native950BossEntrances.Kind[]{Native950BossEntrances.Kind.EXIT}) };
    private final Native950BossInstanceSpec spec = Native950BossInstanceSpec.builder(KEY)
        .template(Native950Instances.Template.timed(KEY, new WorldTile(33, 9, 0),
            new Native950Instances.Copy(280, 584, 8, 8, 0, 0, 0, 0, 0)))            // the whole region (dossier 2.1)
        .arrival(ARRIVAL).exit(EDGEVILLE_EXIT).grave(ARRIVAL)
        .maxPlayers(200).timerMaxPlayers(1).spawnSpeeds(true).instanceStruct(30558, -1)
        .onBuilt(s -> s.open(LAIR, Native950BossRandom.live()).spawn(KBD, HOME, new Native950BKingBlackDragonEncounter()))
        .build();
    private Native950BossBattle publicBattle;

    public String key() { return KEY; }
    public int[] npcIds() { return new int[]{KBD}; }
    public int[] objectIds() { return new int[]{ARTEFACT_EDGEVILLE, ARTEFACT_LAIR}; }
    public java.util.List<Native950BossStanding.Row> standing() {
        return java.util.Collections.singletonList(new Native950BossStanding.Row(KBD, 2270, 4701, 0,
            Native950BossStanding.Action.SUPPRESS, KEY, "legacy row; the public lair battle places the KBD at the cache home"));
    }
    public int populateRegion(int region) {
        if (region != HOME.getRegionId() || (publicBattle != null && !publicBattle.closed())) return 0;
        publicBattle = Native950BossBattle.open(this, bossKey(), null, LAIR, Native950BossRandom.live());
        publicBattle.spawn(KBD, HOME, new Native950BKingBlackDragonEncounter());   // Respawn.ENGINE, respawnTicks from profiles.tsv (APPROXIMATED, open issue 12)
        return 1;
    }
    public void worldCleared() { publicBattle = null; }                         // every NPC is about to vanish
    public boolean isAuthoredRow(int id, int x, int y, int plane) { return id == KBD && x == HOME.getX() && y == HOME.getY() && plane == 0; }
    public boolean acceptsObject(Player p, WorldObject o, int option) { return Native950BossEntrances.accepts(this, ENTRANCES, p, o, option); }
    public void useObject(Player p, WorldObject o, int option) {
        Native950BossEntrances.use(this, ENTRANCES, p, o, option, spec,
            (pl, kind) -> pl.isTeleBlocked() ? "<wiki Teleport Block refusal text>" : null,   // dossier 2.3; exact predicate per the engine's teleblock state
            (pl, via) -> enterLair(pl, via.objectId == 1816));
    }
    static void enterLair(Player p, boolean viaLavaMaze) { /* move to ARRIVAL; remember the entrance for the exit; the +10 % flag (wilderness-areas calls this for 1816) */ }
    public WorldTile graveTile(Player p) { return inLairOrInstance(p) ? ARRIVAL : null; }  // "in the regular encounter, not the instance"
    public WorldTile portalDestination() { return EDGEVILLE_EXIT; }
    public void verifyCacheBindings() {
        Native950QuestPinFile.verify("/native950/bosses/" + KEY + "/pins.properties");
        Native950BossProfiles.verify(KEY); Native950BossPresentation.verify(KEY); Native950BossEntrances.verify(ENTRANCES);
        if (!Native950BossAreas.floorFree(HOME, 5)) throw new IllegalStateException("KBD home footprint blocked");
    }
    private static boolean inLairOrInstance(Player p) { /* LAIR.contains(p) || the player's boss session is ours */ return false; }
}
```

### 18.4 Encounter

```java
final class Native950BKingBlackDragonEncounter implements Native950BossEncounter {
    private static final Native950BossAttacks A = Native950BossAttacks.load(Native950BKingBlackDragon.KEY);
    private static final String[][] BREATH_FX = {                 // attack name -> {npc seq, launch spot, projectile, impact spot} from presentation.tsv evidence
        {"Dragonfire", "17786", "3441", "3442", "3443"}, {"Freezing breath", "17783", "3438", "3439", "3440"},
        {"Shocking breath", "17784", "3432", "3433", "3434"}, {"Poisonous breath", "17785", "3435", "3436", "3437"} };

    public void attached(Native950BossFight f) {
        f.setDefences(Native950BossProfiles.defences(Native950BKingBlackDragon.KEY, f.npc().getId()));   // stun + bind immune
        f.setRespawn(f.battle().instance() == null ? Native950BossFight.Respawn.ENGINE : Native950BossFight.Respawn.MODULE);
    }
    public boolean move(Native950BossFight f) {                   // "will not move closer to you" (Strategies): hold, face the target
        if (f.target() != null) f.face(f.target());
        return true;
    }
    public boolean tick(Native950BossFight f) {
        Player t = f.target();
        if (t == null || f.now() < f.nextAttackTick()) return false;
        f.setNextAttack(A.cooldownTicks("Melee"));                 // speed 4 (profiles.tsv / attacks.tsv)
        String name = A.pick(f.random(), f.inMelee(t) ? "inReach" : "outOfReach");
        if ("Melee".equals(name)) {
            f.animate(f.random().chance(0.5) ? 17781 : 17782);     // which anim is lunge/slash is UNKNOWN: report row
            f.hit(t, A.attack(name));
            return false;
        }
        for (String[] fx : BREATH_FX) if (fx[0].equals(name)) {
            f.animate(Integer.parseInt(fx[1]));
            f.graphic(Integer.parseInt(fx[2]));
            // projectile flight == attacks.tsv telegraphTicks (obligation T); effects (bind / drain / poison) are in the
            // attacks.tsv effects column and apply ON LANDING, only when the hit applied
            f.projectileHit(t, A.attack(name), Integer.parseInt(fx[3]), Native950BossPresentation.Geometry.DEFAULT);
        }
        return false;                                              // never the engine's profile swing
    }
    public void incoming(Native950BossFight f, Native950BossFight.Incoming hit) {
        // Lava Maze +10 % (Artefact page): set by enterLair(p, true), cleared on leaving; rounding APPROXIMATED
        if (hit.source() != null && lavaMazeBonus(hit.source())) hit.setLifePoints(hit.lifePoints() * 1.10);
    }
    private static boolean lavaMazeBonus(Player p) { return false; /* module state; wave-2 wilderness pre-step turns it on */ }
}
```
(The literal sequence/spot ids above are presentation ids pinned in `presentation.tsv`/`pins.properties`, not game
numbers; an implementer may equally load them from a small `fx` table in the resource directory. The impact spot is played
by the landing hit's `onLand` in the real implementation.)

### 18.5 Acceptance scenarios (`Native950BKingBlackDragonAcceptance`, kit)

1. **identity/placement**: live drain of region 9033 -> exactly one KBD at 2269,4697, none at 2270,4701 (SUPPRESS);
   relog (world tear-down) -> still exactly one.
2. **entry**: encrypted "Private encounter" on 77834 -> 1591 Start -> REBUILD_REGION of the full-region template ->
   arrival `tileOf(2273,4681)` -> exactly one KBD (step north if R4 has not landed; LIMIT row); "Public encounter" ->
   2273,4681; 1817 Activate -> 3051,3520; Teleport-Blocked player refused.
3. **numbers**: `expectRolledMax("Melee")` 864 and splat 860/870; each breath's rolled max per protection state;
   `expectAttackCycle(kbd, 4)`; B++ JUnit with wiki accuracy 1132; one decoded miss.
4. **selection**: pinned `bossRandom`: out of reach never melee; in reach melee lands with 17781/17782; each breath plays
   its sequence and spots; W frequency JUnit on both pools.
5. **dragonfire**: the tier table cells (none, super antifire, shield + antifire, Protect from Magic alone with its
   message, prayer + shield = shield) decoded; a fully negated breath still triggers auto-retaliate.
6. **effects on landing**: freezing -> an encrypted walk and an Attack-click approach refused for exactly 11 ticks;
   shocking -> the drained stats decoded; poisonous -> poison splats (or enumerated refusals + LIMIT until R-H).
7. **prayer matrix** for melee (0.5) and each breath (tier) - G+; **telegraph** delta per breath - T.
8. **death**: player death in the instance -> hub -> Death's office -> grave at 2273,4681 in the public lair (region
   loaded) -> the instance survives -> Rejoin.
9. **kill**: death animation 17780, "You defeat the King Black Dragon.", KC +1 (varbit 22948; tag 26 after checkpoint), loot =
   always rows + a pinned main roll, pet roll pinned both ways (scale 33842).
10. **multiplayer**: two sessions in the public lair both damage, both get KC once, loot to the top damager.
11. **hygiene**: `expectNoRefusals()` (or the enumerated display reasons), `expectHookFailures(0)`,
    `expectNoForeignEngagement()`; three runs + one reseeded run.
LIMIT rows: breath colours/visuals in the real client (ledger), the boss health display (hitbar until boss-hud), R4 view
distance, non-native counterplay (Freedom vs the freeze, per the Bind page).
