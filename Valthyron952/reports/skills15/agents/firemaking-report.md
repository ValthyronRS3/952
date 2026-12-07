# Firemaking - SKILLS15 report (4-5 Oct 2026)

Branch `b/firemaking` (worktree `temp/skills15/wt/firemaking`), base master 58a416f (coordinator's zone-effects merge
included). 9 commits (head e46c1f0), 20 files, about +2,100 / -40. Audit: `status/firemaking-audit.md`. Status / API announcement:
`status/firemaking.md`.

## What changed (item -> before -> after -> evidence -> test)

| Item | Before | After | Evidence (wiki page / section / quote; cache ids + grade) | Test |
|---|---|---|---|---|
| Incense sticks: Light | cache option did nothing | 1 stick = 10 min, +10 min per stick, cap 60, potency 1 -> 4 (+1 per 10 min burning) | Incense sticks#Timer "base timer of ten minutes ... capping at sixty minutes"; #Potency "Every ten minutes, the potency increases by 1 up to a cap of potency level 4"; items 47699-47716 options [Light, Overload] CACHE-PROVEN | S15 acceptance `lightAndPotency` |
| Incense: Overload | nothing | 6 sticks -> potency 4 for 10 min; at 4: "Your burner is already at max potency." | #Potency "consumes six incense and skips straight to potency level 4"; Transcript:Incense sticks | `overload` |
| Incense: >50 min | nothing | item box "Your burner is almost full and you won't receive the full benefits of extending that incense's timer." then "Use the incense sticks anyway?" Yes -> 60 min | Transcript:Incense sticks | `fullBurner` |
| Incense: limit | none | 1 effect, 2 at 71, 3 at 95; override prompt (options dialogue) | #Multiple effects table + "prompt the player to choose which one they wish to override" | `limitAndOverride` |
| Incense: level | none | stick's cache level (param 2645, boostable) | "requiring level N Firemaking to create and use"; "It is possible to boost the level requirement" | `levels` |
| Incense: persistence | none | tag 181 version 2 (version 1 kept byte-for-byte without incense); ticks only while online; kept on death | #Timer "The timer does not decrease while logged out", "not cleared upon death" | `persistence` (relog through the real save codec), `death` (real `Player.reset(true)`), JUnit codec test |
| Incense: 15 s reminder | none | message 25 ticks before expiry | Update history 22 Jan 2024 "Added a 15 second reminder" (wording APPROX) | `expiry` |
| Incense buff bar | none | structs 6938-6955 via 10624 + countdown 4252 (varcs 6543-6560); potency stack via varbits 43692-43709 (CS11077) | struct params 2794/4677/5196/8110/8112; CS4252/11073/11077/3154/6343 decoded; CACHE-PROVEN, pinned (`firemaking-incense-950.properties`, 63 pins) | `lightAndPotency`, `limitAndOverride`, `expiry` (decoded RUNCLIENTSCRIPT + VARBIT frames) |
| Incense effects API (18 herbs) | none | `Native950FiremakingIncense` (see status file) | Template:Incense sticks effects; CS6345 tooltips; struct param 5196 | JUnit `Native950FiremakingIncenseTest` (template maxima, 81.25 % example, Fellstalk 1.01^n) |
| Tarromin | none | 25 %/potency: ashes banked when the fire is lit, none left behind | Template "This occurs as soon as the fire is lit and ashes are not left behind"; Tarromin trivia | `tarromin` |
| Torstol | none | x(1+0.005 potency) on XP gained (Skills.addXp) | Template "0.5% multiplicative increase to XP gain"; Torstol page "do not increase base XP gain" | `effectHooks` (40 -> 40.8 XP) |
| Ranarr | none | +potency prayer-drain bonus | Template "+1 Prayer bonus, up to a maximum +4" | `effectHooks` |
| Lantadyme | none | +30 s/potency on potion timers >= 6 min | Template | `effectHooks`, JUnit |
| Marrentill / Irit | none | poison hits x(1-0.125m)(1-0.25i) | Template; Incense sticks "81.25%" example | `effectHooks` (20 -> 10), JUnit |
| Blocked-tile message | "You cannot light a fire here; find a different area." | "You can't light a fire here." | Fire; Barbarian Firemaking trivia | `blockedMessage` |
| Fire "Use" with food + logs | chat options "Use fire" (Cook food / Add logs) | retail 1179 "Choose a tool" with cards 25637 "Cook" / 24291 "Add to bonfire" | Bonfire "select "Use", and then choose "Add to bonfire""; tool items param 2993 (16/17); 11 May 2020 patch (meat icon) picks 25637 over 42454; INFERRED, pinned | `fireUse` (IF_OPENSUB 1477:736 1179, varcs 1703/1704, pause button 17) |
| "Add to bonfire" with several log types | chat choice menu | every usable log in the backpack, type after type | Fire "you will add all of the logs in your backpack to the fire" (order APPROX: backpack) | `fireUse` |
| Pyro-matic lighting | tinderbox sequence 16700 | 30200 (same frames + sounds 9763, held 39651) | SeqHand scan; INFERRED (`;;anim 30200`) | `lightingAndExtras` |
| Prifddinas bonfires (110269-110272) | no log saving | 10 % save, XP still paid | Bonfire "small chance to save logs burned"; 3 Feb 2025 patch; chance APPROX | `lightingAndExtras` |
| Light sources Extinguish | not modelled | lit -> unlit for the 12 verified pairs; oil lantern "You extinguish the lantern." | Oil lantern; Transcript:Oil lantern | `lightingAndExtras` |
| Barbarian bow fires | none | bow on log, levels 21..99, no extra XP, bow kept, verbatim dark / ogre / crystal refusals, other bows "Nothing interesting happens." | Barbarian Firemaking#Bow fires (table + trivia); seq 6713 INFERRED (frame sounds 27608/30083) | `bowFires` |
| All Fired Up beacon network | none | 14 map multilocs 38448-38461 (varbits 13531-13544): Add-logs (20 same-type logs), Light, dying / out timeline per log, 5-log restore, per-beacon + network XP, sixth-beacon jingle 12223, loaded logs + earned rewards saved (tag 340), `claim()` for King Roald III | All Fired Up (minigame) #Lighting the beacons, #Experience, burn table; Transcript:Beacon; Template:Beacon Network; File:Ring of Fire (All Fired Up).ogg `id=12223`; CACHE-PROVEN, pinned | `beacons` |

## APPROX rows (`// APPROX (wiki silent)` in code)
1. Incense: override prompt wording ("Choose an incense effect to override" / "Override <herb> incense"); reminder text
   ("Your <herb> incense is about to burn out."); low-level and too-few-sticks refusals; overloading a burning herb adds 10
   minutes to what is left.
2. Prifddinas bonfire save chance 10 % (the portable brazier's published value).
3. "Add to bonfire" log-type order = backpack order.
4. Bow-fire level refusal wording.
5. Beacons: level refusal and dying-beacon refusal wording; log type chosen = first qualifying in backpack order.
6. Unchanged from earlier passes (still stated in code): bonfire per-level XP interpolation (maple/yew), fire-spirit rarity
   weights, protean bands, brawling glove charges.

## LIMIT rows
- No sequence holds the incense burner or a stick (scan of every sequence's hand items): lighting incense sends no
  animation/sound.
- Cremation: the ability (item 48424) is a ghost drop with no native source; not built. REQUEST in status.
- Beacon keepers, keeper status chart, log chests, King Roald III's reward talk (API ready, REQUEST), "no bonus when
  beacons are still on fire" refinement; lit beacons go out at logout (loaded logs and earned rewards are kept). The River
  Salve beacon (38448) has no reachable tile in this map build (all border tiles blocked) - lightable once the map allows.
- Bow-fire recoloured bow models per bow (11306-11312/11319 recolours are not provable by name): every bow plays 6713.
- Pyre ships (Ancient Cavern chewed/mangled bones, barbarian spirits), Dungeoneering bonfires, Book of Char, light orbs,
  Haunted Woods torches, dark-area insects / oil burn-out, cape light-source brightness: systems/areas not native.
- Quest gates (one predicate each, ungated because not native): All Fired Up (`Native950FiremakingBeacons.networkUnlocked`),
  Barbarian Training (`Native950FiremakingBowFires.trained`).

## Shared-file insertions (all marked `// SKILLS15 firemaking:`)
| File | Insertion |
|---|---|
| `game/.../player/Skills.java` | 1 line: Torstol `exp *= Native950FiremakingIncense.xpFactor(player)` (native branch) |
| `game/.../player/Prayer.java` | 1 line changed: drain bonus + `Native950FiremakingIncense.prayerBonus` |
| `game/.../Poison.java` | 1 line changed: native players' poison hit x `poisonDamageFactor` |
| `game/.../client/Native950PotionEffects.java` | 2 lines changed: Lantadyme on `duration` / `durationTicks` |
| `game/.../client/Native950Interactions.java` | 8 lines: fire Use chooser (1 changed line), 1179 dialogue / interface / cancel hooks, bow-on-log hook, beacon skill-option admission + dispatch + multiloc match, fallback label "Add to bonfire" |
| Not edited | Native950BuffBar (incense entries use its existing `driveBoss` from my file), Native950FeatureState (tags 181 v2 and 340 through existing APIs), Native950PacketDispatcher/Packets/Protocol |

Save tags: 181 (existing Firemaking record) version 2 for incense; new tag 340 for beacons (range 340-344). No module id
used (204 free).

## Tests
- New `Native950FiremakingSkills15Acceptance`: 94 checks PASS (encrypted client input through the real router, real ticks,
  decoded RUNCLIENTSCRIPT / VARBIT / VARC / IF_OPENSUB / MUSIC_JINGLE frames, PLAYER_INFO animation mask via the tick spy).
- Negative control: the same acceptance on master's classes (`Q_OUT=firemaking-neg`, only the new classes added) FAILS at
  its first behaviour check, "Light consumes exactly one stick" (log `temp/skills15/out/firemaking-neg.log`).
- New JUnit `Native950FiremakingIncenseTest` 4 tests PASS (with `Native950FiremakingStateTest` 4: 8/8).
- Acceptance gate: see "Gate results" below.
- Changed tests: none.

## Gate results
`q_compile_full firemaking` OK (final tree e46c1f0). `gate.sh accept` with out/firemaking-full:
- run 1 (4349b21): 23/23 PASS - Native950FiremakingSkills15Acceptance, FiremakingAcceptance, FiremakingUnstable, FiremakingProtean,
  FiremakingTinderbox, FiremakingPitchCan, FiremakingToolXp, FireSpiritSpawn, Production, SkillGuide, Skilling, Potions,
  Prayer, SpiritBuffBar, PrayerRegenerationAuthenticity, FarmingGarden, CookingFourthPass, ProductionUi, FishingCooking,
  SkillingAudio, FletchingNativeSelection, ZoneEffectsRoute, SkillingPet (a 24th name, "Native950LightSourcesAcceptance", does
  not exist - typo in the run list, not a program).
- run 2 (e46c1f0, after the bow-routing refinement): 6/6 PASS - Native950FiremakingSkills15Acceptance,
  FiremakingAcceptance, FletchingFourthPass, CraftingRouting, FletchingNativeSelection, ProductionUi.
- JUnit gate (`junit-gate.sh`, final classes): 3,781 run (baseline 3,777 + 4 new), the same 6 baseline failures
  (CityPopulations x2, Bindings x4); log `temp/skills15/out/gate-firemaking-junit/junit.log`.
- `q_check_eol firemaking`: 0 rewritten files.

## Still differs from the wiki (and why)
See LIMIT rows; plus: incense consumers in other skills (guam / bloodweed / cadantine / toadflax / wergali / avantoe /
dwarf weed / harralander / snapdragon / spirit weed / kwuarm / fellstalk) are API-only until their owners call them.

## Live checks for the user
- Incense: `;;item 47699 20` then backpack Light (buff bar entry with potency 1, timer 10:00); Light 5 more times -> the 7th
  asks "Use the incense sticks anyway?"; `;;item 47715 6` Overload (potency 4); at `;;nxt 70` a second herb asks to
  override. Relog: timers resume from where they were.
- Tarromin: Overload tarromin, light logs -> ashes appear in the bank, none on the ground.
- Fire Use: `;;item 1511 2`, `;;item 1521 2`, `;;item 317 1`, light a fire, right-click it -> Use: "Choose a tool" with
  Cook / Add to bonfire; Add to bonfire burns both log types.
- Pyro-matic: `;;item 39649`, wield, light logs (`;;anim 30200` previews the sequence).
- Bow fire: `;;item 841`, `;;item 1511`, use the bow on the logs (sequence 6713; `;;anim 6713`..`6720` preview the recolours).
- Beacons: `;;tele 3346 3510` (Rag and Bone Man beacon), `;;item 1511 20`, Add-logs then Light; burns 12:42, dying at 5:36.
- Prifddinas bonfire: `;;tele 2197 3370` (Tower of Voices, plane per map) - occasionally a log is saved.
- Extinguish: `;;item 4539` -> Extinguish.
