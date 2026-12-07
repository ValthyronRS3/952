# Araxxor / Araxxi - BOSS AV pass report (av-araxxor, branch q/av-araxxor, 28 Sep 2026)

Worktree `temp/big8p2/wt/av-araxxor`, base master 8746a91, foundation merged from av-telos at aec371a.
Commits: 91a7e04 (roles, wiring, 1515 overlay, previews), 7aa9dd1 (visuals acceptance, egg/carrier/arrival fixes),
dc991ea (merge foundation aec371a), 9c675c6 (boss bar 1181, overlay via the foundation, fuse headbar), 21365c6 (JUnit,
LIMITATIONS), 0f7c13f (EOL), a84f3eb (Araxxi summon copy), 27bae6d (enrage check), db61edb (duo visuals).

## 1. Why "nothing showed" (root causes)
Diagnosed with a headless probe (`out/av-araxxor-scratch/AxDiag.java`, real encrypted session, real ticks, RNG pinned):
**no presentation was refused** (`battle.refusalReasons()` = {}, `Native950EntityMasks.refusals()` = 0 over spawn, 40
natural ticks and every special) - every id the first pass queued did reach NPC_INFO / PLAYER_INFO / MAP_PROJANIM. The fight
looked bare because:
1. **Roles were never queued**: magic/ranged launch and impact spots, egg drop/burst/hatch, minion spawn spots and spit
   projectiles, the acid puddle and explosion, cocoon reinforcement, the darkness-path retreat, the charge, the wall smash,
   the phase-3 drop, the roof and pulsing-spider heals, the player dodges.
2. **Projectiles were not timed**: `Geometry.DEFAULT` everywhere (magic flew 95 cycles for a 1-tick hit, the egg bomb 57
   cycles for a 5-tick explosion).
3. **Wrong actor / order**: Araxxi played Araxxor's copies (her render 3198 owns 24092/24094-24096); the takeover
   transformed into Araxxi first and then played Araxxor's being-devoured sequence 24062 on her; the cocoon spot 4983 (the
   boss guide's effect for Araxxor's 24083) was put on the player.
4. **No UI at all**: the retail encounter interface 1515 (darkness, dodge arrows, path bars, buff icons) and the boss bar
   1181 were never opened; the charge used a chat menu.
5. **Placed araxytes lost their sequence**: acidic / highly acidic spiders are placed at the end of the pass, so a
   sequence queued on the placement tick was dropped; two eggs could land on one tile (the deferred placement then failed
   and was isolated); a highly acidic spider could spawn inside the absorption range and vanish the tick it appeared.
6. Audio: every Araxxor sound in the cache is a **sequence-frame sound** (sound block 45913-46039 on 24042..24118, spot
   sequences 24061/24080/24088...), so it plays client-side with the animations above - wrong/missing animations were also
   the missing audio.

## 2. Evidence (strongest first)
- **Boss guide (CACHE-PROVEN)**: Beasts struct 24975 p4831 = enum 9786 -> structs 30560..30572 + 33557. Typed params:
  Cocoon 30561 p4835 24083 + (p4836 24084, p4837 96806) = spot 4983; Web Shield 30562 24075 + (24061, 96809) = 4987;
  Cleave 30563 24050 + (24053, 96805) = 4986; Burn spawn 30565 24085 + (24086, 96803) = 4994; Acid Spiders 30567 24046;
  Charge 30570 24113; Stage four (Araxxi) 30572 24047 + (24048, 96826) = 4978. Guide texts also give durations ("A web
  shielding will cover the boss for 10 seconds").
- **Frame bases** (legacy frames in cache index 48): Araxxor render 3195 and Araxxi render 3198 = 4181, minions 3196 =
  4182, Cocooned victim 3199 = 4183, players = 0. Render defs: Araxxor stand 24041 walk 24042 run 24043 turn 24045
  turn180 24051 runTurn180 24052; Araxxi stand 24089 walk 24090 run 24091 turn 24093 turn180 24097 runTurn180 24098 -
  so 24092/24094/24095/24096 are Araxxi's parallel copies of 24044/24046/24047/24050 (identical cycle counts and sound
  lists), and the 910 "jump" 24098 is Araxxi's run-turn, not a jump. `Native950BAraxxorVisuals.verify()` re-proves every
  sequence role's frame base at startup.
- **Timing**: drop-in 24076/24077 180 cycles, retreat 24056/24057 185, takeover 24062 (485) / spot 5000 seq 24118
  (484, Araxxi's own model 96793), cocoon 24083/24084 270, minion spawns 24054/24055 30 and 24078/24081 60, web 24061
  480 cycles = the guide's 10 s. Wiki GIF durations corroborate (cocoon 5.47 s, wall smash 3.4-3.75 s).
- **Effect triples**: model + launch/travel/impact sequences 24086/24087/24088 (egg 96803: 4994/4995/4996; poison 96814:
  4997/4998) and 24048/24049 (magic 96826: 4978/4980).
- **Interface 1515 components** (decoded with `Valthyron952/tools/verify_950_components.py`): 1515:31..34 have the cache
  ops Dodge-Right / Dodge-Left / Dodge-Down / Dodge-Up with keyboard keys 97/96/99/98 (arrow keys) and arrow sprites
  22097/21194/18782/23779 (rendered to confirm the direction); 1515:12 is a full-size filled rectangle with
  varcTransmit [4280] -> 10096 -> 10097 (fade to 75 / 255); 1515:18/20 bar driven by 10102/10104/10105 with varcs
  4274/4275; 1515:19 buff row 21/23/24 (sprites 12332/12324/12315) with tooltip 10109 over varcs 4276/4277/4278. The 910
  code used the same interface, varcs (its "global configs" 4274-4280) and scripts 10098/10104 - the 950 cache still ships
  them. Boss bar structs 32142 (Araxxor) / 32143 (Araxxi) with 18324's Araxxor counter cases.
- **910 legacy** (reference only) for role pairing where the cache names no role.

Grades: P = CACHE-PROVEN, I = INFERRED (wired, live check), I-low = weaker inference (wired, easy to rebind in
`fx.properties`), U = UNBOUND.

## 3. Every visual (attack / phase -> ids -> grade -> evidence -> preview)
Preview: `;;nxt boss araxxor tp`, enter a private encounter, then `;;nxt boss araxxorfx <role>` (list: `araxxorfx list`;
raw rows: `araxxorfx seq <id>` / `spot <id>`; UI: `araxxorfx dark|light|dodge|hide|bar burn|acid|wall|off|icons`).

| attack / phase | what plays | id(s) | grade | evidence | preview role |
|---|---|---|---|---|---|
| Spawn (drop from the ceiling) | NPC seq + spot | 24076 + 4984 | I | TIME 180/180, 910 | dropIn, dropInGfx |
| Magic auto (Araxxor) | seq + launch spot, projectile landing on the 1-tick hit, impact | 24047 + 4978, 4979, 4980 | P (24047+4978 guide 30572); I (4979/4980) | guide; TRIPLE 96826 | autoMagic, magicLaunch, magicProjectile, magicImpact |
| Ranged auto (Araxxor) | seq + launch, projectile on the 2-tick hit, impact | 24047 + 4981, 4997, 4998 | I; 4981 I-low | TRIPLE 96814; 4981 = 96814 on a launch-shaped seq | autoRanged, rangedLaunch, rangedProjectile, rangedImpact |
| Melee auto (Araxxor) | seq | 24046 | P (profile) / I | profile attackAnim, 910 | autoMelee |
| Araxxi autos | melee / ranged+magic seq (+ same spots and projectiles) | 24094 / 24095 | I | SET (render 3198 copies); wiki "same animations" | araxxiMelee, araxxiRanged, araxxiMagic |
| Darkness-path autos | projectile from above beside the target (height 127) | 4997 / 4979 | I | 910 "from the ceiling" | - |
| Cleave | seq + spot (Araxxi: her copy) | 24050 + 4986 (Araxxi 24096) | P (Araxxi I) | guide 30563 | cleave, cleaveGfx, araxxiCleave |
| Web shield | seq + web | 24075 + 4987 | P | guide 30562 | webShield, webGfx |
| Cocoon | seq + boss effect; cocoon spot on each player (renewed every 9 ticks); reinforcing web every 2 ticks + burst on the tile; release | 24083 + 4983; 5002; 4991 -> 4992; 4993 | P; I-low; I; I | guide 30561; 5002 = same model 96806, 270 cycles; 910 | cocoon, cocoonGfx, cocoonPlayerGfx, reinforceProjectile, reinforceImpact, cocoonRelease |
| Egg bomb (burn spawn) | seq + launch; 3 egg drops; slow bomb landing on the 5-tick explosion; explosion; eggs burst / hatch | 24085 + 4994; 5009; 4995; 4996; 5010 / 5008 | P; I | guide 30565; TRIPLE 96803; egg block 96961-96963 = egg loc 91641's model | eggBomb, eggGfx, eggDrop, eggProjectile, eggImpact, eggDestroyed, eggHatch |
| Acidic spider | seq; acid projectile to the tile (1 tick); puddle splash; spider emerges 24054; fuse headbar; explosion | 24046; 4997; 5006; 24054; BAR 5; 24122 | P; I-low; I; I; I; I | guide 30567; 910; headbar 5 = amber sprite 11515 (wiki "filled yellow") | acidSpider, acidProjectile, acidOoze, minionSpawn, acidExplode |
| Highly acidic spider | Araxxor seq; spider 24054 on arrival; absorbed = 24122 | 24046; 24054; 24122 | I | 910 | carrier |
| Minions (summon) | Araxxor spits (Araxxi: her copy); spawn pairs alternate | 24047 (24095); 24054+4982 / 24078+5005 | I-low; I | TIME 30/30, 60/60; 910 | summon, minionSpawn(Gfx), minionSpawnAlt(Gfx) |
| Bladed / imbued / spitting attacks | 24074; 24071 + 4988 + 4989; 24071 + 4990 (projectiles on the 1-tick hit) | as listed | I | profiles, 910 | casterAttack, imbuedLaunch, imbuedProjectile, spittingProjectile |
| Pulsing spider heal | 24071, heal projectile to Araxxor, heal spot on landing | 24071, 5003, 5004 | I | heal pair 96816/96817 (base 4184), 910 | healProjectile, healGfx |
| Minion death | profile | 24070 | I | profile, 910 | - |
| Web burn | burning web locs animate by themselves | 91505-91507 (loc anims 24138/24128/24139) | P (loc defs) | cache loc definitions | - |
| Darkness (temporary / darkness path) | overlay darkness; spotlight loc | varc 4280 -> 1515:12; loc 91665 | P (interface) | 1515:12 varcTransmit | `araxxorfx dark` / `light` |
| Darkness path start | retreat to the ceiling | 24056 + 4985 | I | TIME 185/185, 910 | retreat, retreatGfx |
| Charge | directional charge 6 ticks before it lands + dodge arrows; the player's dodge; wall smash; back to the ceiling | right 24111 / left 24099 / down 24101 / up 24113; dodges 24112 / 24100 / 24102 / 24114; 24103; 24056+4985 | 24113 P, rest I | guide 30570; 910 pairing with 1515:31..34 whose ops name the direction | chargeRight..chargeUp, dodgeRight..dodgeUp, wallSmash, `araxxorfx dodge` |
| Acid path | pool states while the ramp degrades | locs 91521 (first drip) / 91522 (half) / 91526 (broken) | I | 910 states, loc anims 24143/24144/24147 | - |
| Phase 3 arrival | drop from the ceiling; the ramp jump on the player (acid path) | 24076 + 4984; 2588 | I; I-low | TIME; 910 | dropIn, rampJump |
| Roof heal (phase 3, refuse-to-die) | heal projectile from above + heal spot | 5003 + 5004 | I | 910 | healProjectile, healGfx |
| Araxxi takeover | Araxxor plays 24062 while Araxxi's own model (spot 5000) comes down on him; the form changes when it ends | 24062 + 5000, then 19464 | I | TIME 485/484, spot model 96793 = Araxxi, 910 order | devour, devourGfx |
| Putrid acid wave | bounce projectile, warn, hit | 5012, 5014, 5017 | I-low (first pass / 910 dormant code) | - | sludgeProjectile, sludgeWarn, sludgeHit |
| Araxxi death | profile death | 24106 (241 cycles = 8 ticks = profile deathTicks) | I | 910, timing | - |
| Araxxi's body | corpse loc idle | 91673 (loc anim 24124) | P (loc def) | cache | - |

### UI
| element | binding | grade | preview |
|---|---|---|---|
| Encounter interface 1515 | foundation overlay `Native950BossPresentation.overlay(p, 1515, true)` -> IF_OPENSUB 1477:640 (HUD Overlays) | P (interface) / I (slot) | opens in the arena |
| Darkness | varc 4280 = 1 / 0 | P | `araxxorfx dark` / `light` |
| Charge dodge | RUNCLIENTSCRIPT 10098(0/1); IF_BUTTON 1515:31..34 op 1 (click or arrow key) -> the dodge; chat menu kept as a fallback (`chargeDialogueFallback=1`) | P | `araxxorfx dodge` |
| Burn / acidity / wall bar | 10104(60) while the chosen web burns; 10104(-1) + varc 4274 (acidity %) on the acid path; 10104(-1337) + varc 4275 (wall %) on the darkness path | P (scripts) / I (value scale: legacy percent) | `araxxorfx bar burn|acid|wall|off` |
| Buff row | 1515:21 spiders left (varc 4276), 23 acid in pool (varc 4277), 24 roof healing (varc 4278) | P (tooltips) / I (when shown) | `araxxorfx icons` |
| Boss bar | foundation `Native950BossHud.track(battle, npc, 32142/32143)`: 1181 in 1477:572, LP, "Phase: n" (varp 10949), "Enrage: n%" (varp 10950), "Burn: n%" (varps 10947/10948 = web burnt / 100) and Araxxi's "Acidity level: n%" (absorbed acid / pool) | P | automatic |
| Acidic spider fuse | foundation `bar(npc, 5, fill)` every tick of its 12-tick fuse | I | acidic spider |

### AUDIO
All Araxxor/Araxxi/araxyte audio found in the cache rides on sequence frames (e.g. 24046 frames 1-2, 24075 frames 3/59,
24106 frames 0-18, web spot 24061, heal 24080, impacts 24088/24049), so it now plays with the roles above. The foundation's
`sound()` is not used: 56 ids in the 45900-46059 block are not referenced by any sequence, but nothing in the cache ties any
of them to a role (no names, no CS2 reference) - listed as UNBOUND rather than guessed. The wiki Bucket `sound_id` has no
Araxxor rows (av-telos finding 3).

## 4. UNBOUND and why
| id / element | why | how to check live |
|---|---|---|
| Player transmog into Cocooned victim 19472 (render 3199) + struggle 24115 | the global appearance owner refuses NPC morphs; 24115 is on the victim's frame base 4183, not a player's | - |
| Camera for the charge / takeover | CAM packets are pending ledger (facade `camera` refuses) | - |
| Araxxor hidden on the ceiling in the darkness path | hiding the NPC (module `visible`) would also refuse his hits (`Native950BossDamage` visibility rule) and his targets | - |
| NPC force movement (charge run, takeover walk 24042) | pending ledger R9 | - |
| Soul Split underbody effect | no id in the cache ties to it | - |
| Cocoon spider rush (910 spot 2839) and acid-absorption projectiles | 2839 is a generic model outside the Araxxor block; no evidence for the Araxxi absorption visual | - |
| Spots 4999, 5001, 5011; seqs 24121, 24126, 24135; player seqs 24152/24153/24156; vignette 1515:13 (script 10094) | in the Araxxor blocks, role not derived | `araxxorfx spot 4999|5001|5011`, `seq 24121|24126|24135` |
| Buff structs 33227 / 34499 / 41645 (same texts as the 1515 icons) | shown through the 1515 buff row instead, to avoid a double display; the foundation `buff()` could show them on the buff bar if the 1515 row is dead live | - |
| Sounds 45900-46059 not on any sequence | no role evidence | - |
| Rope/gap/cave lobby anims (828, 10738) and corpse Leave (3254/3255) | outside the battle (the facade animates members only) and banned direct `setNextAnimation` in boss files | - |

## 5. Mechanics touched (my boss files only)
- Web shield lasts 16 ticks (was 10) with its five heals 3 ticks apart: boss guide struct 30562 "10 seconds", web spot
  480 cycles.
- The Araxxi takeover is 16 ticks longer (24062/5000 play on Araxxor, then the form changes); "Araxxi ready" at +28.
- Eggs never share a tile (a duplicate made the deferred placement fail); a highly acidic spider spawns outside the 4-tile
  absorption range; the acid puddle object appears when the acid lands (1 tick later, same removal tick); exploding
  spiders stay 2 ticks for their 24122 before removal.
- Charge directions relabelled to the 1515 order (0 right, 1 left, 2 down, 3 up); the chat fallback uses the same order.
- profiles.tsv: Araxxi attack/block anims 24095/24092 (were Araxxor's 24047/24044).
- Existing acceptance: +16 ticks for the takeover, and `healingPool=0` before the mirrorback-reflect tick (the longer
  takeover moved the 7-tick roof-heal cadence onto it).

## 6. Shared-file insertions
None by av-araxxor. Everything is in `Native950BAraxxor*.java`, `resources/native950/bosses/araxxor/*` and
`tests/modern947/Native950BAraxxorVisualsTest.java`. The branch contains the av-telos foundation merge (aec371a) unchanged.
New files: `Native950BAraxxorVisuals.java`, `Native950BAraxxorHud.java`, `Native950BAraxxorVisualsAcceptance.java`,
`fx.properties`, `hud-pins.properties`; 31 new presentation.tsv rows (SPOT 7, PROJ 4, SEQ 16, IFACE 1, HUD 2, BAR 1).
Note for the framework owner: `Native950BossPresentation.Geometry` accepts heights 0..255 but `Native950Packets.mapProjAnim`
rejects anything above 127 (signed bytes) - a 910 "ceiling" height of 196 would throw inside the projectile loop.
Araxxor's geometry clamps to 127.

## 7. Tests
| test | result |
|---|---|
| `Native950BAraxxorVisualsAcceptance` (new; 76 decoded-wire checks over rotations 1/1/0 + a duo run: 1515 open, varcs, scripts, encrypted IF_BUTTON dodge, boss bar 1181 varps incl. enrage 40%, headbar 5, every role above on its tick, projectile end cycles = damage ticks, duo overlay/bar/projectiles, previews) | PASS (22 s) |
| `Native950BAraxxorAcceptance` (first pass, 85 checks) | PASS |
| `Native950BAraxxorVisualsTest` (JUnit: landing geometry for every offset/tick/flight, roles, charge/dodge pairing, guide pairs) | OK (5) |
| BossSeam, BossData, BossRoster, BossRewards, BossWorld + AvFoundation (gate.sh accept, earlier full build) | 8/8 PASS |
| Negative control `out/av-araxxor-scratch/neg/AxNegative.java` on master classes + master resources | FAILS by assertion at its first check ("interface 1515 opens in the HUD Overlays slot 1477:640"); PASSES on the branch (3/3) |
| `q_compile_full av-araxxor` | OK |
| `q_check_eol av-araxxor` | 0 rewritten |
| JUnit (all 336 suites under tests/, compiled by gate.sh against the branch full build; run directly with the gate's own command line because the gate's shell class scan stalled under the machine load) | OK (3137 tests = master 3132 + 5 new; no failures) - `out/av-araxxor-scratch/junit-direct/junit.log` |
| Final acceptance gate on the last commit's full build (`out/gate-av-araxxor-final`) | 8/8 PASS (BossSeam, BossData, BossRoster, BossRewards, BossWorld, BAraxxor, BAraxxorVisuals, AvFoundation) |

## 8. LIVE checks (in the user's client)
1. **Overlay slot**: enter a private Araxxor fight. Does 1515 appear, and does `;;nxt boss araxxorfx dark` darken the
   whole game view or only a centred 640x480 box? If only a box, the darkness needs the full-screen slot the 910 client
   had (report; the rest of 1515 still works). Then `light`.
2. **Dodge**: darkness path, wait for "Araxxor prepares to come down from the ceiling and charge!" - 6 ticks before the hit
   Araxxor plays his charge and the arrows appear; press the matching arrow key. If a direction is mirrored, swap the
   charge roles in fx.properties. When the arrows work, set `chargeDialogueFallback=0`.
3. **Bars**: burn a web (orange "Burn" bar for 60 s), acid path (green "Acidity level"), darkness path (blue "Wall health");
   boss bar 1181 with Phase / Enrage / Burn, Araxxi's "Acidity level".
4. `araxxorfx magicLaunch|rangedLaunch|magicImpact|rangedImpact` - rangedLaunch 4981 is I-low.
5. `araxxorfx cocoonPlayerGfx` (5002 on you) vs `cocoonGfx` (4983 on Araxxor) - swap if 5002 belongs on the boss.
6. `araxxorfx devour` + `devourGfx` - Araxxi should come down on Araxxor; `araxxiMelee|araxxiMagic` on Araxxi.
7. `araxxorfx chargeRight|chargeLeft|chargeDown|chargeUp`, `wallSmash`, `retreat`, `dropIn`.
8. Egg bomb: `eggDrop`, `eggImpact`, `eggDestroyed`, `eggHatch` on your tile; acidic spider fuse bar colour.
9. Minions: spawn pairs, imbued/spitting projectiles, pulsing heal; `araxxorfx seq 24121|24126|24135` for the unbound
   minion sequences.
