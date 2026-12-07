# Rasial, the First Necromancer - BOSSES10 report (rasial agent, module 150, branch q/rasial)

## 1. Summary
Rasial is built natively on the 950 boss framework as a solo instanced fight behind the Chamber doorway in Rasial's Citadel.
The build covers every attack and mechanic on the wiki "/Strategies" page across all four phases, plus the rewards (one
common roll, independent weapon and armour unique rolls, Rasial's crown, the Miso pet) and kill count. The wiki gives no
enrage or hard mode for Rasial, so there is none.
Sources: `Rasial, the First Necromancer` rev 37182383, `/Strategies` rev 37145543, `Transcript:` rev 37138006,
`Skeleton warrior (Rasial)` 37148856, `Putrid zombie (Rasial)` 37148861, `Soul obelisk (Rasial)` 37144003,
`Chamber doorway` 37117582, `Kharen` 37158973, `Miso` 37137805. Dossier: status/rasial-dossier.md.

Gate results:
- `q_compile_full rasial`: OK.
- JUnit gate: OK, 3,009 tests. That is the baseline 3,002 plus 7 new ones; no new failures.
- `Native950BRasialAcceptance`: PASS, 64 checks, three consecutive runs.
- BossSeam, BossData, BossRoster, BossRewards and BossWorld acceptances: all PASS.
- `q_check_eol rasial`: 0.

Negative control: on master the acceptance does not compile, because `Native950BRasial` / `Native950BRasialEncounter`
are absent. So it FAILS.

Commits on q/rasial, oldest first:
- 1c5432b: data
- 84fce0c: module and encounter
- 43aad74: acceptance
- 89b9c9a: adopt Hermod's doorway split
- eed7cc2: JUnit
- e673b20: no-refusal check
- 8908f82 (HEAD): relocation guard

## 2. What was built (files)
- `C/Native950BRasial.java`: the module.
  - Instance: solo, a copy of the whole map square 3355 on all planes; arrival at 864,1747,1; exit and grave at
    864,1742,1; instance struct 47800.
  - Chamber doorway 127142 at 861,1745,1:
    - Enter starts the instance.
    - Join instance answers "solo-only".
    - Rejoin last instance works.
    - Inside the instance, the module places the exit doorway 127143 at the doorway tile.
  - Kharen 30170 in Um (1080,1810,1), Travel option: takes the player to the citadel landing at 864,1736,1.
  - A registered Hermod module owns both the doorway and Kharen, and forwards the Rasial choice to this module (see §6).
  - Quest gate: Alpha vs Omega, quest key 338. It counts as satisfied until the quest is native.
  - Also: `describe`, `devTile`, `graveTile` and `verifyCacheBindings` (pins, profiles, presentation, floor tiles).
- `C/Native950BRasialEncounter.java`: the fight.
  - Four phases at 700,000 / 400,000 / 200,000 LP.
  - A timeline clock that pauses while Rasial is stunned ("if not stunned").
  - Autos from the Necromancy abilities: Necromancy, Touch of Death (+2 Necrosis), Soul Sap (+1 Residual Soul).
  - Death Spark: every auto adds a stack; at 6 stacks the next auto deals double damage and closes and blocks overhead
    prayers for 1 s, unless the player is stun immune (native Freedom/Anticipation are honoured).
  - Finger of Death ("Suffer at my hand!") spends the Necrosis stacks.
  - Volley of Souls at 5 souls in phases 2-3 ("This is true power!"): five hits that land together.
  - When the player is within 2 tiles: Dive (3 in 4, then conjures) or Spectral Scythe (1 in 4).
  - Shadow Step in phases 2-3, every ~78 s. Players who stay within 3 tiles of their earlier spot take damage, a
    3 s stun and bind, and a 3 s overhead block. Otherwise Rasial says "URGH!" or "HA, HARAR!". A Spectral Scythe
    follows if the player is still within 2 tiles.
  - Conjures ("Rise, my minions!"): first at 26 s. Two skeleton warriors, plus a putrid zombie in phase 3.
  - Phase 2 ("You've come a long way..."): two soul obelisks of 12,000 LP each. Each full charge bar gives Rasial a
    soul in phases 2-3. A destroyed obelisk returns shortly after. Obelisks persist, inert, in phase 4.
  - Phase 3 ("Join us....in death!"): an immediate ghost wall of seven Ghost NPCs (30168), two tiles behind the player,
    walking the way the player faces. Contact deals soft typeless damage up to 4,000 at most every 3 ticks. Running
    towards the wall passes through it. At the north edge the wall never reaches the player.
  - Phase 4 ("Ha! No more games!"):
    - The conjures die.
    - Rasial moves to the stage at 864,1778, stun immune and immobile.
    - Every auto carries Death Spark.
    - Each attack also casts 4 necrotic explosions (1x1, up to 4,500), one always on the player's tile.
  - Only Necromancy damages him: direct melee, ranged and magic hits deal 0. Reflected, familiar, conjure and hazard
    damage still lands.
  - If the chamber empties, Rasial resets to full LP and phase 1.
- `C/Native950BRasialAcceptance.java`, `T/Native950BRasialTest.java`, and `R/bosses/rasial/*`: identity, profiles
  (5 forms), attacks (13 attacks + 24 constants), drops (T/R/N + pins), pets, presentation (LOC 127143), pins
  (15 definitions).

## 3. Identity and data
| id | what | evidence |
|---|---|---|
| 30165 | Rasial, the First Necromancer, 800,000 LP, level 8,462, speed 3, necro acc 4,656, armour 2,458, aff 55x4, poison immune | infobox; cache p14=3, p2865=2458, p8879=4656 |
| 30166 / 30167 | Skeleton warrior (7,800 LP, 1,008 max, speed 4) / Putrid zombie (7,800, 857.5, speed 5), acc/armour 1,486 | infoboxes; cache p29/p2865=1486, p14 |
| 30168 | Ghost (ghost wall), passive, untargetable | cache name, next to the other minion ids |
| 30169 | Soul obelisk, 12,000 LP, not aggressive | infobox |
| 127142 / 127143 | Chamber doorway Enter / Exit | Chamber doorway id1/id2; 127142 cache placement at 861,1745,1 |
| 48464 / 7577 | Beasts struct / boss log | beasts-progress-950.properties `boss.48464=30165,7577,...` |
| 47800 | instance struct (Rasial, max 1) | cache struct p3343=30165, p3387=1 |
| 48453 / 30523 / 55670 / 55674 | Miso pet struct / NPC / item / Miso's collar token | pet NPC p5051=48453 |

Drops (wiki "Drops", rev 37182383). The main table sums to 128/128. Noted items resolve to their noted ids
(51104, 53508, 55319, 15271, 55630, 55632, 990). Uniques use two TERT groups: weapons 2 x 1/640 = 1/320, armour
5 x 1/640 = 1/128. Rasial's crown is 1/500. Miso's collar is 1/1,500 with threshold 300, through pets.properties.

## 4. Mechanic -> test
| wiki mechanic | acceptance check numbers / JUnit |
|---|---|
| identity, cited attack table, 800,000 LP | 1-3; JUnit everyWikiNumberIsInTheAttackTable |
| Kharen gondola (Um -> citadel) | 4-5 |
| Chamber doorway: Join (solo-only), Enter, arrival, exit doorway placed | 6-13 |
| necromancy only (melee 0, necromancy lands) | 14-15 |
| timeline, Touch of Death -> Finger of Death, Death Spark + overhead block, Soul Sap | 16-20; JUnit rotationFillsFiveSoulsAroundOneMinute |
| timeline pauses while Rasial is stunned | 21 |
| conjures at 26 s, skeleton warriors 7,800 LP | 22-24 |
| Dive + follow-up conjures | 25-26; JUnit nearPoolFrequency (W) |
| phase 2: two obelisks 12,000 LP, charge -> souls, Volley of Souls (5 hits land together), obelisk destroyed/returns | 27-34 |
| Shadow Step: pause, stun + bind when standing still, steps onto the spot, avoided by moving 3 tiles | 35-38 |
| phase 3: immediate ghost wall, contact damage, fade, putrid zombie, north edge safe | 39-43 |
| phase 4: conjures die, stage + stun immune, obelisks persist inert, Death Spark autos + explosions, explosion on the player's tile | 44-49 |
| kill, KC +1, common drop, obelisks removed | 50-53 |
| Exit / Rejoin / inside doorway / fresh Enter | 54-61 |
| empty chamber resets Rasial (also seen after a player death in development runs) | 62 |
| wire hygiene: no presentation/display refusals, no isolated hooks | 63-64 |
| drop table shape (1 main roll = 128/128, weapons 1/320, armour 1/128, crown 1/500) | JUnit dropTableShape |
| derived attacks keep table effects; source rules (no banned tokens) | JUnit derivedAttacksKeepTheirTableEffects, rasialFilesUseOnlyTheBossClockAndBossRandom |

## 5. APPROXIMATED rows (the wiki publishes no number)
- APX-rasial-auto-flight: 1-tick flight for the autos.
- APX-rasial-touch-damage / APX-rasial-sap-damage: Touch of Death and Soul Sap use max_necromancy 2,300.
- APX-rasial-finger-damage: 6,900. This is 3 x 2,300, from the player ability ratio 330/110.
- APX-rasial-scythe: 1,840. This is 2,300 x 88/110, from the level-1 scythe ratio.
- APX-rasial-dive-weight: Dive 3 : Scythe 1 ("usually dive away").
- APX-rasial-shadow-damage: 2,300, with a 3-tick pause.
- APX-rasial-ghost-interval: contact damage at most every 3 ticks.
- APX-rasial-ghost-travel: 12 ticks, 1 tile per tick.
- APX-rasial-ghost-period: 24 ticks between walls in phase 3.
- APX-rasial-explosion-delay: 3 ticks; the explosion type is TYPELESS SOFT.
- APX-rasial-explosion-count: 4 per attack, within 4 tiles of the player.
- APX-rasial-zombie-poison: poison 100.
- APX-rasial-conjure-period: 130 ticks.
- APX-rasial-obelisk-charge: 50 ticks.
- APX-rasial-obelisk-return: 25 ticks.
- In code: the auto rotation order (Soul Sap, Necromancy, Touch of Death, Necromancy x3; gives the first volley in
  about 60 s).
- In code: the dive target is at least 5 tiles from the player.
- In code: conjures spawn within 2 tiles of Rasial.
- In code: the obelisk tiles (855/873,1760) and the stage perch (864,1778).
- In code: Ghost profile LP 10; obelisk armour 0 and affinities 55 (the wiki leaves them blank).
- Volley per-soul maximum: 2,300 (infobox max_spec 11,500) over the Strategies prose "up to 2,200".

## 6. LIMIT rows and shared-file insertions
LIMIT (client visuals only; no server logic hidden):
- Rasial plays no attack, cast, dive or death animation. He is on the animaya player rig (stand 37632). The Omni guard
  struct 48358 shares his render 2687 and names basic attack 35449, but 35449 is legacy-frame, and the engine's
  legacy-on-animaya guard refuses it. It needs a live check.
- No ability spotanims or projectiles (volley souls, scythe, finger).
- No explosion shadows. The server rule "one always on your tile" is authentic, but the shadows are not visible
  (pending ledger).
- No Death Spark, Necrosis or Residual Soul HUD icons, and no obelisk charge bar. The boss uses the standard hitbar
  (DECISIONS #5).
- Minions (renders 4703/4707, animaya) have no attack animation.
- Overhead block closes and blocks protection prayers through the engine's "PrayerBlocked" rule, which also refuses
  them with the "injured" message.
- Reflect, Resonance and Devotion are not native (DECISIONS addendum 4). Freedom and Anticipation stun immunity are
  honoured through `Native950Abilities.stunImmune`.
- Instance interface 1591 is unbound: a default instance is started directly (DECISIONS addendum 10).
- Tier-4 luck rarities are not modelled.
- Story mode (Alpha vs Omega) and the achievements are not built.
- The citadel Kharen return trip is provided by the Hermod module when it is merged.

Shared-file insertion, only one: `Native950BossModuleTable.java` gets `{150,"rasial","Native950BRasial",64}`, placed
after row 142.
- Budget 64, not 128. The table sums to 7,104 today, so ten rows of 128 would pass FIELD_BOUND 8,192.
- The coordinator must merge the ten new rows. Rasial uses no tag-40 slot.

Shared doorway: `status/um-chamber-doorway.md` is Hermod's split, and it was adopted (see `status/um-citadel-shared.md`).
- With Hermod merged, Hermod claims 127142 options 1-3 and Kharen, and calls `Native950BRasial.useObject(p, door, n)`
  for Rasial.
- Rasial only claims its own instance's doorway tile.
- The acceptance answers Hermod's choice dialogue with option 2 when a Hermod module is registered.

## 7. What still differs from the wiki
- The real flow uses the 1591 boss-instance interface; here it is a default instance or Hermod's choice dialogue.
- The auto order and timers are approximations (see §5).
- No animations or ability graphics (see §6).

## 8. How to reach it in game
Either of these:
- `;;nxt boss rasial tp` goes to the antechamber at 864,1742,1.
- Kharen in the City of Um (1080,1810,1): Travel (with Hermod merged, Hermod's Kharen does this).

Then click the Chamber doorway: Enter. With Hermod merged, pick "Rasial, the First Necromancer". Use Necromancy only.
Stand at the north edge of the chamber for the ghost wall.

## 9. Needs a LIVE check
- The instance renders correctly (all four planes of region 3355 are copied), and the exit doorway 127143 is visible
  and clickable.
- Rasial is visible from the arrival tile (13 tiles) and on the stage.
- Ghost NPC 30168 walks visibly.
- Overhead text appears.
- Rasial's damage feels right for 2,300 autos, 4,600 Death Spark and 11,500 volleys; players should hit Protect from
  Necromancy.
- Phase 4 explosions are invisible (LIMIT), so decide whether that is acceptable to play.
- Whether 35449 plays on Rasial's model without breaking the client (it is not bound; only a candidate).
