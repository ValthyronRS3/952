# citadel - final report (BOSSAUTH, 4 Oct 2026)

Agent `citadel`: Rasial, the First Necromancer (`rasial`), Hermod, the Spirit of War (`hermod`), Zemouregal & Vorkath
(`zemouregal-vorkath`), plus the shared Rasial's Citadel chamber doorway. Branch `b/citadel` in
`temp/bossauth/wt/citadel`, based on master cc911e5. Audit (work list): `status/citadel-audit.md`. Probes, logs and the
negative-control script: `temp/bossauth/out/citadel-scratch/` (`neg.sh`, `neg-*.log`, `Cit*.java`, `cs2dis.py`).

Commits (oldest first): 6a9d562, df4f165, efe3fe2, 239d444, 1d14349, f389648, 939b183, 66cc047, 75ed1f1, 834c3a9
(the final state is 834c3a9).

## Gates ("Done means")
| gate | result |
|---|---|
| `q_compile_full citadel` | OK at 834c3a9 (built into out/citadel2-full with Q_OUT=citadel2, so an older gate run of mine kept its own out/citadel-full) |
| JUnit gate (`junit-gate.sh`, label citadel2-junit, at 834c3a9) | Tests run: 3,727, Failures: 6 - exactly the baseline six (Native950CityPopulationsTest x2, Native950BindingsTest x4); +1 run vs the 3,726 baseline = the new `respawnFollowsTheInstanceSpawnSpeed` |
| my 9 acceptances (gate label citadel2, at 834c3a9) | all PASS: Rasial 67, RasialVisuals 121, RasialAuthenticity 38 (new), Hermod 73, HermodVisuals 53, HermodAuthenticity 11 (new), ZV 80, ZVVisuals 130, ZVAuthenticity 52 (new) checks |
| framework acceptances (same run) | BossData, BossRoster (41 families), BossRewards (266), BossWorld (23), BossInstanceWindow (67) PASS; BossSeam keeps its known first error ("boss Thrower#test:boss-thrower.standing failed and was isolated: ... seam thrower: standing"; it then stops at H31 after 90 checks exactly as on the other agents' trees) |
| `q_check_eol citadel` | 0 rewritten files |
| everything committed | yes, at 834c3a9; nothing untracked except the gate-created `data/playersaves/`, which is gitignored (never committed) |

Gate logs: `out/gate-citadel2/*.log`, `out/gate-citadel2-junit/junit.log` (final); earlier runs `out/gate-citadel/`,
`out/gate-citadel-junit/`; master baseline of my 6 acceptances: `out/gate-citadel-master/`.

Wiki revisions used (read 4 Oct 2026): Rasial 37182383, Rasial/Strategies 37145543, Transcript:Rasial 37138006; Hermod
37182384, Hermod/Strategies 37163991, Transcript:Hermod 36235842; Zemouregal & Vorkath 37182386, ZV/Strategies 37180371,
Transcript:ZV 36762013, Transcript:Commemorative statue (ZV), Guard captain Sofia transcript section (in Transcript:ZV);
Instance 37158127; Chamber doorway 37117582; Hitsplat 37161580; Death Spark (Rasial) 36995411; "Protection prayers and
deflection curses disabled" 36991144; achievement "Connection lost. Please wait - attempting to reestablish" 36774850;
music pages The First Necromancer 37195433, The Spirit of War 36628624, Battle of Forinthry 37001172; Zemouregal's
Empowerment 36244281; Template:Pop-up; File: pages + Bucket `sound_id` for every voice id.

Evidence grades: CACHE-PROVEN (the cache ties the id to the role), INFERRED (derived; preview command given), UNBOUND.

## Rasial, the First Necromancer (30165)
| # | item | before (master) | after (b/citadel) | evidence | test |
|---|---|---|---|---|---|
| R5 | Death Spark: overheads disabled after the 6-stack empowered auto (not stun immune) | 2 ticks (1 s) | 4 ticks (2.4 s) | Death Spark (Rasial) 36995411, Status effect info: "disables protection prayers/curses for 2.4 seconds if the player is not stun immune"; debuff page 36991144 "Death Spark ... 2.4 seconds". CONFLICT: Strategies 37145543 Phase 1 says "1 second" - the buff's and the debuff's own pages win | JUnit `Native950BRasialTest` (SPARK_PRAYER = ticks(2.4) = 4); RasialAuthenticity "Death Spark" (block in (1800, 2400] ms) |
| R6 | Shadow Step overhead disable | 5 ticks (3 s) | 4 ticks (2.4 s) | "Protection prayers and deflection curses disabled" 36991144, Monsters: "Shadow Step / 2.4 seconds / Rasial will barge towards the player's position"; CONFLICT: Strategies "3 seconds" | JUnit SHADOW_PRAYER; RasialAuthenticity "Shadow Step" |
| R22 | the player's debuff icon while overheads are disabled | none | struct 37423 on the debuff bar (10624 on/off, 4252 4-tick countdown), re-armed by a new block, cleared when it ends | wiki "|id = 37423" (debuff page 36991144); cache struct 37423 (8109 = 1 debuff, 8112 = 1 countdown; CS2 4252/11073 cases) - CACHE-PROVEN struct, pinned (22.1169.15) | RasialAuthenticity "Death Spark", "Shadow Step" |
| R9 | phase-4 necrotic explosions | TYPELESS, prayer factor 0 | NECROMANCY, Protect/Deflect Necromancy halves (0.5), ALWAYS | achievement strategy 36774850: "These will deal up to 4,500 necromancy damage, but can be mitigated with defensive abilities and prayers/curses" | JUnit explosion row; RasialAuthenticity "phase 4 eruptions" (405 unprotected -> halved under Protect) |
| R16 | entry UI | Enter -> Rasial created a default instance (no window) | the 1591 instance window on struct 47800 (solo, spawn speed row, practice row); Start builds the instance | cache struct 47800 (3343 = 30165, 3387 = 1, 3042 = 1 spawn speed adjustable, practice row visible, 3815 "Rasial"); wiki Instance 37158127 has no "spawn speed selection not available" note for Rasial | RasialAuthenticity "entry"; Rasial/RasialVisuals/Hermod acceptances press Start |
| R17 | respawn inside the instance | Respawn.NEVER (one kill per instance) | a fresh Rasial after the chosen spawn speed: Standard 120, Fast 83, Fastest 45 ticks | Instance 37158127 "Standard: 72 seconds" / "Fast: 50 seconds" / "Fastest: 27 seconds" (attacks.tsv const rows) | JUnit `respawnFollowsTheInstanceSpawnSpeed`; RasialAuthenticity "respawn" (Fast: 83 ticks) |
| R18 | practice mode | practice(false) | practice(true) (the window's practice row) | wiki Instance "Most bosses also have a practice mode"; struct 47800 practice row not hidden (7433 = 0) | RasialAuthenticity "entry" |
| R20 | boss lines in the chatbox | overhead only | overhead + chat "<col=2ee295>Rasial</col>: <col=99ff99>line</col>" to the fight's players | Transcript:Rasial 37138006: "(The following appear in chat box as transcribed here and also as usual overhead messages.)", {{Colour|#2EE295|Rasial}} / {{Colour|#99FF99|...}} | RasialAuthenticity "phase 2 line" |
| R27 | voice-over for every fight line | none | VORBIS_SPEECH_SOUND with the line: 56034 phase 2, 56035 phase 4, 56042 Spectral Scythe, 56040 / 56041 Shadow Step avoided, 56037 Volley, 56043 conjure, 56039 Dive, 56036 Finger of Death, 56044 ghost wall | each File: page "{{Voice license|Rasial, the First Necromancer|id=N}}" + Bucket sound_id; cache index 14 archive N file 0 = the wiki ogg + ~40 B header - CACHE-PROVEN, pinned (14.N.0) | RasialAuthenticity "phase 2 line" (56034, conjure 56043) |
| R24 | "Immune" hitsplat for melee/ranged/magic | blocked 0 splat (hitmark 458) | hitmark 324 "Immune" (text, no symbol); necromancy still damages | wiki Hitsplat 37161580: "'''Immune''' text (no symbol) - Indicates that the monster is currently immune to incoming damage"; cache hitmark 324 = text "Immune" with no sprite opcodes (its FR/DE/PT texts 325-327 follow; 330-333 are byte-identical twins; 335/342-345 add sprites 23354-23356 = the symbol variants) - CACHE-PROVEN text/layout, pinned (2.46.324) | RasialAuthenticity "immune" (encoder snapshot: types [324]) |
| R28 | music | none (region 3355 has no track) | "The First Necromancer" (track 1571, archive 81964) while in his instance | The First Necromancer (music track) 37195433: "|id = 1571", "|location = [[Rasial's Citadel]]", unlocked "after having defeated Hermod ... and Rasial ... attacks you"; music-ui-950.tsv row 1571 | RasialAuthenticity "entry" (MUSIC 81964) |
| R3 | "Rasial cannot miss" | every attack ALWAYS | unchanged (AUTHENTIC) | Rasial/Strategies 37145543: "Although Rasial cannot miss with his attacks, you can still dodge the attacks of the minions." | existing Rasial acceptance |

Unchanged and AUTHENTIC after re-verification: R1 stats/affinities, R2 necromancy-only + indirect damage lands, R4 phases
700k/400k/200k, R7 Shadow Step stun/bind + follow-up, R11 obelisks, R14-R15 minions (post Combat Style Modernisation
affinities), R19 Death Mark (native), R21 HUD 47805, R26 graphics, R29 drops.

## Hermod, the Spirit of War (30163)
| # | item | before | after | evidence | test |
|---|---|---|---|---|---|
| H7 | "Immune" on melee/ranged/magic/familiar hits | blocked 0 splat (458) | hitmark 324 "Immune" | Hermod/Strategies 37163991: "He cannot be damaged by Summoning familiars, dreadnips, melee, ranged, or magic attacks; ''Immune'' will appear when hits land."; hitmark 324 as R24 | HermodAuthenticity "immune" |
| H9 | smash lines in the chatbox | overhead only | overhead + chat "<col=893143>Hermod</col>: <col=99ff99>Grrr..</col>" ("Grrr.." / "..arrrh!", "Ooorh!", "Pr..arf!") | Transcript:Hermod 36235842: "(The following are also shown as regular overhead message:)", {{Colour|#893143|Hermod}}: {{Colour|#9f9|...}} | HermodAuthenticity "smash lines" |
| H14 | music | none | "The Spirit of War" (track 1572, archive 81806) in his instance | The Spirit of War (music track) 36628624: "|id = 1572", location Rasial's Citadel, "unlocked ... when fighting Hermod" | HermodAuthenticity "music" |
| H15 | voice-over | none | none (AUTHENTIC: the transcript has no audio buttons; his grunts ride his sequences' sound tables) | Transcript:Hermod | - |
| doorway | the shared chamber doorway's Rasial branch | Enter -> Rasial forwarded to a default instance | Enter -> Rasial opens Rasial's 1591 window (R16); Hermod's branch unchanged (already the 1591 window, struct 47799) | Chamber doorway 37117582 (options Enter / Join Instance / Rejoin last instance; "Rasial is a solo-only boss") | HermodAcceptance "shared doorway with Rasial" |

Unchanged and AUTHENTIC: H1 stats/scaling, H2 rotation, H4 Obliterate, H5 no lockout, H6 phantoms, H8 window/respawn, H10
HUD 47804, H11 exit confirmation, H12 Kharen, H13 sequences (INFERRED, previewable), H16 drops.

## Zemouregal & Vorkath (30692 / 30690)
| # | item | before | after | evidence | test |
|---|---|---|---|---|---|
| Z1 | entry UI | chat menu "Story / Normal / Hard" (1188) | the statue's Inspect opens the 1591 window on struct 47892; the Hard mode box switches to 47893; the practice row is labelled "Story mode" and starts story mode (not a practice battle) | wiki ZV Infobox instance: "Can choose between 3 different modes when starting instance. Story, Normal and Hard mode."; cache 47892 (3345 = 47893, 3387 = 10, 8574 label "Story mode", no 3042) / 47893 "Zemouregal & Vorkath (HM)" - CACHE-PROVEN (identity.properties instanceStruct/instanceStructHard) | ZVAuthenticity "entry" x2; ZV acceptance start() drives the window |
| Z2 | Vorkath's bar under Zemouregal's | Zemouregal's bar only | the linked bar: struct 49042's param 8990 = 49043 (Vorkath) -> varps 11535 (LP) / 11536 (max), -1/-1 once he flies off | cache CS2 17545/17548/18325 (17548 onLoad reads param 8990 and draws a second bar from varps 11535/11536; phase marks 75/50 from 49043); update 8 Jan 2024 "phase markers on Vorkath's HP" - CACHE-PROVEN, pinned (2.60.11535/11536) | ZVAuthenticity "HUD", "phase 2", "phase 4" |
| Z3 | "Power: n%" counter | not sent | varps 10947 = power, 10948 = 100 (75 -> 100 -> 125) | CS2 18324 case 49042 -> 17555 "Power: " + 17557 = varp10947 * 100 / varp10948 %; Strategies 37180371: "Below Vorkath's health bar, there is a power level bar ... starts at 75% ... increase 25% after every phase" - CACHE-PROVEN | ZVAuthenticity "HUD", "phase 2" |
| Z4 | Zemouregal's Empowerment on the player | server-side only | debuff 49071 (10624 on/off) with its stack count in varp 11534 | Zemouregal's Empowerment 36244281: "|id = 49071", "|displayedon = Self", "|buffordebuff = Debuff", "|stacks = Yes"; CS2 11077 case 49071 = getvar 11534 - CACHE-PROVEN, pinned | ZVAuthenticity "Empowerment" |
| Z5/Z6 | Zemouregal's lines | overhead only, no voice | overhead + chat "<col=ffff00>Zemouregal</col>: <col=99ff99>line</col>" + voice for all 32 transcribed lines (transitions, Ice Barrage, summons, pools, shot down, Finger of Death "DIE!", flee, deaths, Bone Spikes) | Transcript:ZV 36762013 ({{Colour|#FFFF00|Zemouregal}} / #99FF99, Bone Spikes "is also shown as regular overhead message"); voice ids from File: pages / Bucket sound_id 56895-56954; cache index 14 sizes 0.86-0.97x the uploads - CACHE-PROVEN, pinned | ZVAuthenticity "siege", "phase 2" |
| Z9 | siege lines | an invented "Zemouregal's undead march on Fort Forinthry..." broadcast | one of the 3 transcript siege lines in chat + voice (56931 / 56917 / 56950) when the gate starts the siege | Transcript:ZV "Siege Phase" (story and normal only) | ZVAuthenticity "siege" |
| Z8 | invented messages | arrival "You enter Fort Forinthry (...). Use the gate...", "... place of power has been disrupted.", "The undead giant falls...", the march broadcast, the story completion line | removed (the wiki transcribes none of them) | Transcript:ZV (sections "Interrupting the ... place of power" are empty) | ZVAuthenticity "siege" (no march broadcast) |
| Z20 | "If using Necromancy" taunts | none | against a target wielding a Necromancy weapon, a basic attack occasionally carries one of the 5 lines (chat + overhead + voice 56912 / 56952 / 56960 / 56946 / 56909) | Transcript:ZV "If using Necromancy" (5 lines); File: pages rev 36238435 / 36237665 / 36237657 / 36237663 / 36237659 "{{Voice license|Zemouregal|id=N}}"; cache index 14 sizes 79,132 / 74,223 / 48,066 / 90,140 / 104,378 vs uploads 83,097 / 76,428 / 52,605 / 93,030 / 111,776 - CACHE-PROVEN, pinned; trigger rate APX-zv-lines | ZVAuthenticity "If using Necromancy" (bow: none; Death guard 55502: taunt + voice) |
| Z21 | Bone Spikes line frequency | a line on every cast | 1 in 3 (APX-zv-lines) | Transcript: "One of the following is occasionally shown"; 15 Jan 2024 "He will now shout at you less!" | data row |
| Z7 | music | none | "Battle of Forinthry" (1584, archive 82315) from the boss phase (siege and fort keep the region's music) | Battle of Forinthry (music track) 37001172: "|id = 1584", unlocked "when first encountering Zemouregal and Vorkath after disrupting the three places of power" | ZVAuthenticity "HUD" |
| Z22 | statue answers | "You must claim your rewards from Sofia or the commemorative statue before starting another battle." / "... joining another battle." / "You have no live instance of this battle to rejoin." | "Claim your loot before continuing." (Inspect, Join, Rejoin with loot), "You do not have a battle to rejoin.", Claim loot: "You find a casket next to the statue." | Transcript:Commemorative statue (ZV): "With loot to claim / Inspect, join instance, or rejoin last instance: Claim your loot before continuing."; "Without an instance to rejoin: You do not have a battle to rejoin."; "With backpack space: You find a casket next to the statue." | ZVAuthenticity "statue transcript" |
| Z26 | the statue's Join instance | the framework's "Whose private boss instance would you like to join?" / "That player has no joinable private instance of this boss." | "Enter the name of a player in a battle you wish to join." (the chatbox text prompt, CS2 110) / a name without a battle: "That player is offline, or has privacy mode enabled." | Transcript:Commemorative statue (ZV) "Join instance": {{Tinput|Enter the name of a player in a battle you wish to join.}}, "After entering a name without an instance: {{RSFont|That player is offline, or has privacy mode enabled.}}" | ZVAuthenticity "statue Join instance" |
| Z23 | Sofia after the fight | an options menu titled with her line; Spoils of war answered with game messages | her chathead line "You did it! Shame Vorkath managed to escape." then "Select an option" (Spoils of war / Lead me away / Wait a moment); Spoils of war answers in message boxes and the casket item box "Sofia hands over a casket containing the spoils of the battle." | Transcript:ZV "Guard captain Sofia / Talk to" ({{tbox}} lines) | ZV acceptance (Sofia claim) |
| Z24 | message colours + pop-ups | uncoloured unclaimed-loot and nexus messages; no pop-ups | "Lead me away"/Quick leave with loot: "<col=eb2f2f>You have unclaimed loot ...</col>" repeated in the centre pop-up; 100 combined kills: the #0f0 nexus message repeated in a #0f0 pop-up | Transcript:ZV: {{RSFont|...|colour=#EB2F2F}} "(Repeated in a pop-up:)" {{popup|...}}; "Reaching 100 combined killcount" {{RSFont|...|colour=#0f0}} + {{popup|...|colour=#0f0}}; Template:Pop-up (no warning param = no red border) -> the compact centre pop-up CS2 1211 (Native950GatheringPopups, pinned in gathering-popups-950.properties) | ZVAuthenticity "100 combined kills", "Sofia's Quick leave" |

Unchanged and AUTHENTIC: Z11 phases/power/turn/barrier, Z13 LP per mode, Z17 rewards (loot.tsv re-diffed 4 Oct against
the loot pages story/normal/hard revs 37134134/37134136/37134135 - unchanged since the port: every DropsLineReward line
matches name, quantity and rarity; the tertiaries - weapon override token 1/5000 normal, 1/2500 hard, Vorkath's head
1/500 - and the nexus at 100 combined kills match the main page 37182386), Z18 animations (INFERRED, previewable).
Rasial and Hermod drops were re-diffed the same way against their main pages' DropsLine rows (37182383 / 37182384): all
29 / 17 rows match name, quantity and rarity, the "(noted)" rows carry the noted item ids (e.g. 15271 raw rocktail, 990
crystal key, 7937 pure essence), and Hermod's armour spike 1/2,000 with a threshold of 400 is the pet row
(`hermod/pets.properties`).

## APPROXIMATED rows (all that apply to my three bosses)
New or changed in this pass:
- APX-rasial-explosion-delay (kept, row re-sourced): phase-4 eruption telegraph 3 ticks - unpublished.
- APX-zv-lines (new id): DIE! 1 in 3 per Finger of Death; a Bone Spikes line 1 in 3 per cast; an "If using Necromancy"
  taunt 1 in 3 per basic attack on a Necromancy wielder, at most once per 50 ticks (`necromancyLinePercent`,
  `necromancyLineGapTicks`) - the wiki says only "occasionally", "Said occasionally", lists the Necromancy lines with no
  trigger, and 15 Jan 2024 "He will now shout at you less!".
- Rasial respawn ticks: 50 s = 83.3 ticks -> 83 (rounding).
- The statue/Sofia answers are sent as game messages for the statue (the statue transcript writes them as plain lines with
  no {{Tact|continue}}, unlike its Extra-action-button message box) and as message boxes for Sofia ({{tbox}}).
Kept from earlier passes (re-verified, still unpublished): Rasial R30 timers (conjure period, obelisk charge/return, ghost
cadence, explosion count, rotation order); APX-hermod-1..9 (`hermod/LIMITATIONS.md`); APX-zv-power, -icebreath, -pools,
-barrage, -zauto, -fod, -bonespikes, -healer, -empowerment, -minions, -rotation, -story, -horde, -hard, -rounding,
-visuals and the tile/placement rows (`zemouregal-vorkath/LIMITATIONS.md`).
Conflicts resolved (the wiki contradicts itself): R5/R6 (2.4 s, the buff/debuff pages), R8 Shadow Step from phase 2 (the
attack's own tab row), R10 explosions 1x1 (Strategies twice + GIF caption), R12 obelisks persist (3 statements vs 1), R13
volley 2,300 (infobox), H3 / APX-hermod-6 (literal rotation vs "every 80 ticks"), Z12 zombie boost 25/50 (per-mode
sentence), Z14 Bone Spikes 3,000 / 7,500.

## LIMIT rows (cannot be shown faithfully now)
- Rasial's boss-side buffs (Death Spark stacks 47801, Necrosis 47806, Residual Soul 47807, stack varps 10936/10951/10952)
  are displayed on the combat-target panel (slot 2008), which is not derived (DECISIONS #5).
- Rasial's body animations 35632-35644 are legacy-frame sequences on the animaya BAS 2687 (render gate; v-rasial) and his
  "modified Death by Air" death is not shown.
- ZV ballista: the Extra action button (enum 7716 key 1045 -> struct 40143, slots 1477:581/583) is not bound; the ballista
  is fired through Guard captain Sofia's "Fire the ballista!" (she stands by the gate during the battle, while the wiki has
  her run in afterwards); the statue's first-time "This encounter uses the 'Extra action button' component..." box is not
  shown (no button). REQUEST below.
- ZV siege lines have no siege Zemouregal NPC to carry the overhead (30 Sep 2024: "Changed the dialogue type used in combat
  ... Fort Forinthry siege to overhead text"): chat + voice only.
- "Zemouregal Die.ogg" (reward section) has no id on its File page - UNBOUND.
- Joining: the statue's prompt and no-instance answer follow the transcript (Z26); its "Last name entered: [name] (click to
  reuse this name)" line is not built (framework prompt), the outcomes the transcript leaves as "Transcript missing" (a name
  with an instance, rejoin with an instance) use the framework's behaviour, and the Chamber doorway's join texts stay the
  framework's (no transcript for them).
- Hermod: the blood reaver passive (the one immunity exception) is not native; Hermodic plate tier-3 luck not modelled.
- ZV: the Raptor's help (story) and the Fort Guards are not modelled; pools show the typeless splat; defensive abilities,
  luck, Vorkath slayer credit, familiar damage from the barrage are not native.
- Boss instance timer 861 ("|timer = 1" on the Chamber doorway): framework item owned by gwd1 (`Native950BossInstanceUi.timer`
  is a stub on master); my bosses pick it up through the framework when it lands.

## Shared / framework insertions (all marked `// BOSSAUTH citadel:`, additive, no behaviour change for other bosses)
No FRAMEWORK CHANGE (no existing behaviour was altered; every insertion is inert until a boss opts in).
| file | insertion | why inert for others |
|---|---|---|
| `Native950BossHud.java` (LF) | `LINK_PARAM = 8990`, varps 11535/11536, `Config.linked/linking`, `static void linked(Native950BossBattle, NPC)`, a refresh block that sends 11536 then 11535 (-1/-1 when the NPC is gone) | runs only after a boss calls `linked(...)`; only ZV does |
| `Native950BossModule.java` (LF) | `default int musicTrack(Player p) { return -1; }`, `static Native950RegionMusicCatalog.Track bossMusic(Player p)` | default -1 -> null -> the old music path |
| `Native950Session.java` (CRLF, ed.py) | the region-music lambda asks `Native950BossModule.bossMusic(player)` first, else the old `Native950Pof.seasonalMusic(...)` | null for every module that does not override musicTrack |
| `Native950BossFight.java` (CRLF) | `Incoming`: `private boolean immune`, `showImmune()`, `immuneShown()` | false unless an encounter calls showImmune (Rasial, Hermod) |
| `Native950BossHitDisplay.java` (mixed) | enum `Kind.IMMUNE` | new constant only |
| `Native950Hits.java` (mixed) | `IMMUNE -> hitmark 324` | only reached for Kind.IMMUNE |
| `Native950BossCombat.java` (CRLF) | the zero-damage splat kind: `hit.immuneShown() ? IMMUNE : BLOCKED` | immuneShown false -> BLOCKED as before |
| `Native950BossInstanceUi.java` (LF) | `JOIN_TEXTS` (key -> {prompt, no-instance answer}) + `static void joinTexts(...)`; `joinPrompt` uses the key's prompt, `text()` answers a name without an instance with the key's line | only keys that register a row (ZV, from its static initialiser) change; everyone else keeps the generic texts and flow |
Called but not edited: `Native950GatheringPopups.centre` (CS2 1211), `Native950BossPresentation.voice/buff/clearBuff`,
`Native950BossInstanceWindow.open`, `Native950QuestPresentation.itemDialogue`, `Native950CombatStyles.classify`.
New helper (mine): `Native950BRasialLines.java` (chat formatting + voice lookup by `line=` notes in presentation.tsv;
used by all three bosses).

## Tests added / changed
Added (each scenario FAILS on master on its own assertion - negative control with `out/citadel-scratch/neg.sh`, which
compiles the authenticity acceptances against out/base and runs them with master's resources/data):
- `Native950BRasialAuthenticityAcceptance` - 8 scenarios / 38 checks: data (2.4 s blocks, necromancy eruptions, spawn
  speeds), 1591 window + Fast speed + practice + music 81964, Immune hitmark 324, Death Spark block + debuff 37423,
  phase-2/conjure lines (chat + 56034/56043), Shadow Step block + debuff, eruptions halved by Protect, respawn after 83
  ticks. Master: 8/8 FAIL (`neg-Native950BRasialAuthenticityAcceptance.log`).
- `Native950BHermodAuthenticityAcceptance` - 3 scenarios / 11 checks: music 81806, Immune 324, smash lines in chat.
  Master: 3/3 FAIL.
- `Native950BZemouregalVorkathAuthenticityAcceptance` - 12 scenarios / 52 checks: window entry hard / story, siege line +
  voice, HUD linked bar + Power + music 82315, Empowerment debuff + varp 11534, phase-2 power + transition line + voice,
  bar hidden at the flight, Necromancy taunt (none for a bow user), nexus message + #0f0 pop-up at 100 kills, unclaimed-loot
  message + pop-up on Quick leave, statue transcript lines, statue Join prompt + no-instance answer. Master: 12/12 FAIL
  (`neg-Native950BZemouregalVorkathAuthenticityAcceptance.log`; e.g. the join scenario fails on "the transcript's join
  prompt: [Whose private boss instance would you like to join?]").
- JUnit `Native950BRasialTest.respawnFollowsTheInstanceSpawnSpeed` (120 / 83 / 45 ticks).
Changed (the pinned behaviour was inauthentic):
- `Native950BRasialTest`: SPARK_PRAYER 2 -> 4 and SHADOW_PRAYER 5 -> 4 ticks (R5/R6), explosion row TYPELESS/0 ->
  NECROMANCY/0.5/ALWAYS (R9).
- `Native950BRasialAcceptance`, `Native950BRasialVisualsAcceptance`, `Native950BHermodAcceptance` (shared doorway): choosing
  Rasial now presses Start on the 1591 window (R16) - no check removed or weakened.
- `Native950BZemouregalVorkathAcceptance`: `start()` drives the 1591 window (109 Story, 4 Hard, Start) instead of the chat
  chooser (Z1); the unclaimed-loot refusal text is the statue transcript's "Claim your loot before continuing." (Z22).
Results: see Gates.

## What still differs from the wiki, and why
- Rasial: boss-side buff icons (target panel LIMIT); body/death animations (render LIMIT); unpublished timers (APX);
  unused voice lines 56007 / 56030 / 56033 ("Non-transcribed or unused lines") and the City of Um level-up lines (not part
  of the fight) are not played; story-mode Rasial (quest) not built.
- Hermod: summon cadence conflict (APX-hermod-6); blood reaver exception; doorway encounter choice wording ("Which
  encounter?") is not documented anywhere (the 1591 window has no multi-boss list).
- ZV: Extra action button (ballista) and Sofia's in-fight presence; Raptor / Fort Guards; the 16 "Unsorted quotes" (voice
  ids 56894-56961) have no trigger on the wiki and are not said; siege-line overhead; framework join texts; Bone Spikes
  1-tick delay and dragonfire scaling (APX); pools' typeless splat.
- All three: the boss kill/instance timer (gwd1 framework item; the Instance table's "Boss Timer player max" is 1 for Hermod
  and ZV and N/A for solo-only Rasial - his spec keeps timerMaxPlayers = 1); kill-count message wording is the framework's
  generic "Your <boss> kill count is: n." (no transcript gives it).

## Live-check list (for the user)
- `;;nxt boss rasial tp` -> Chamber doorway -> Enter -> Rasial: the 1591 window (Rasial, solo, Spawn speed row, Practice
  mode); Start; check: "The First Necromancer" plays; melee/ranged/magic hits show "Immune"; after the 6th Death Spark
  stack the empowered hit disables overheads for 2.4 s with the "Protection prayers and deflection curses disabled" debuff
  icon counting down; phase 2 "Rasial: You've come a long way..." in green chat + voice; phase-4 eruptions hit as
  Necromancy (halved under Protect from Necromancy); after the kill a new Rasial appears after the chosen spawn speed.
  `;;nxt boss rasial status|kc|reset`; effects preview `;;nxt boss rasialfx <auto|spark|touch|sap|finger|scythe|conjure|volley>`.
- `;;nxt boss hermod tp` -> Chamber doorway -> Enter -> Hermod: "The Spirit of War" plays; non-necromancy hits show
  "Immune"; smash lines "Hermod: Grrr.." in chat (red name, light green text). `;;nxt boss hermod status|kc|reset`;
  `;;nxt boss hermodfx <7833|7834|7835|7836|7837|8122|8123> [tile]`.
- `;;nxt boss zemouregal-vorkath tp` -> statue Inspect: the 1591 window ("Zemouregal & Vorkath", up to 10 players, Hard
  mode box -> "(HM)", "Story mode" box); story/normal: a siege line + voice at the gate; boss phase: "Battle of Forinthry",
  Vorkath's bar under Zemouregal's, "Power: 75%" -> 100% -> 125%, the Empowerment debuff with its stack count; Zemouregal's
  lines in yellow/green chat + voice; with a Necromancy weapon an occasional Necromancy taunt; after the kill Sofia's
  chathead line then "Select an option"; Quick leave with loot: red message + pop-up; at 100 combined kills the green nexus
  message + green pop-up; statue Join instance asks "Enter the name of a player in a battle you wish to join." and answers
  an unknown name with "That player is offline, or has privacy mode enabled.".
  `;;nxt boss zemouregal-vorkath status|kc|reset`; `;;nxt boss zvvis <role> | spot <id>
  [vorkath|zemouregal|me|tile]`; `;;npcanim <seq> Vorkath`.

## REQUESTS (coordinator)
- Extra Action Button binding (enum 7716 key 1045 -> struct 40143, 1477:581/583) is a shared framework item; ZV's ballista
  keeps the Sofia fallback until it exists (Raksha/Kerapac/Zamorak/Solak need the same).
