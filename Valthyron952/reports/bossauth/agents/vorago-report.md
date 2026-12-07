# BOSSAUTH - agent `vorago` final report: Vorago, Raksha, Dagannoth Kings (4 Oct 2026)

Branch `b/vorago` (worktree `temp/bossauth/wt/vorago`, base master cc911e5). Audit with outcome per row:
`status/vorago-audit.md` section 4. Evidence logs (branch and master runs of each new acceptance):
`status/vorago-evidence/`. Probes, patch tools, run logs: `out/vorago-scratch/`.

Commits: c382da9, 356acf7, 2698f8a, 198f867, fb702dd, b13f10e, b03bd2d, 5e1dacd, b638589, 3199664.

Wiki revisions (all re-checked against the live API on 4 Oct 2026): Vorago 37160761; Vorago/Strategies 37175872;
Vorago/Strategies/Hard mode 37175836; Transcript:Vorago 36613804; Hard mode 37180294; Scopulus 37144491; Vitalis
37143221; Stone clone 37143983; Gravity field 37058129; Maul of omens 37017729; Ancient weapon piece (a) 37006723,
(b) 37006724, Ancient weapon handle 37006722; Vorago (music track) 36626912; Cave entrance (Vorago) 37182369; Borehole
37129749; Module:Rotations/js 37168688. Raksha, the Shadow Colossus 37195415; /Strategies 37179725; Transcript
35819855; Orthen Oubliette 37130935; Apex Predator 36833532. Dagannoth Kings 37156408; /Strategies 37112626; Supreme
37174152; Prime 37156405; Rex 37156403; Spinolyp 37143989; Boss pets 37149361; Dagannoth Dawn 36623536.

Abbreviations for tests: VA = Native950BVoragoAuthenticityAcceptance check number, RA = Native950BRakshaAuthenticity-
Acceptance, DA = Native950BDagannothKingsAuthenticityAcceptance, VT = JUnit Native950BVoragoAuthenticityTest, DT =
JUnit Native950BDagannothKingsTest. Evidence grades: P = CACHE-PROVEN, I = INFERRED (presentation.tsv rows, sha pinned).

=====================================================================================================================
## 1. Vorago (`vorago`)

### 1.1 Changes
| item | before (master) | after (b/vorago) | evidence (page / section / quote) | test |
|---|---|---|---|---|
| Face dialogue | an invented menu "Vorago: The Immoveable. The Enduring." (Can I face you? / What are you? / Leave); "What are you?" answered "I am of this earth. I am of its power..." in chat | Transcript:Vorago verbatim with chat heads (`Native950BVoragoDialogue`): first meeting "Welcome, stranger." / "I'm no stranger. Call me [Player]." / "So be it, [Player]. I am the Immoveable. The Enduring. You may call me Vorago."; "[Player] returns." / "[Player] defeats me, and yet returns..."; What are you? (3 sub-branches); What are you doing here? -> Worthy of facing you? / Can I face you?; "So, do we fight?" -> We fight. / Not right now. ("A wise decision, [Player]."); "It is wise of you to leave. Farewell." | Transcript:Vorago 36613804 "Dialogue" | VA 2, 3, 5 |
| Eligibility | the first menu choice made the player eligible and challenged at once | the first "Can I face you?" ends with the two coloured messages and the transcript's box text, then the questions return; afterwards "So, do we fight?" | Transcript ("If this is the player's first time asking Vorago to fight..."); Vorago "Starting a fight" | VA 4 |
| Challenge message | "You accept Vorago's challenge." + invented "Vorago will test those who accept in twelve seconds. Prepare for the entry hit." | "Vorago accepts your challenge and begins to charge a massive attack." (#DC7800), also for each player joining a charging challenge; the 20-tick (12 s) charge is unchanged | Transcript "We fight." | VA 6 |
| Hard-mode dialogue | invented "The host must first maul all six normal rotations." | "[Player], I'm glad you've come. Now that I've warmed up a bit, how about a real fight?" / "Haven't you had enough?" / "Never. I told you before that I am the Enduring. So, do we fight?" / "A wise decision. I'll be waiting."; when the instance creator lacks the six mauls: "I'm impressed you've come this close, however I'm not going to spend my time on the unworthy." (talk) / "I don't think you are quite up to the challenge. Begone." (challenge) | Transcript "Hard mode"; Hard mode 37180294: "the instance creator must have mauled all six rotations ... Players who haven't mauled all six rotations can still join" | VA 8 |
| Challenge before talking | game message | the same transcript line ("So impatient you surfacers are...") as a chat head | Transcript | (dialogue walk in VA 2-8) |
| Face during the fight | stayed in the lobby | removed when the fight starts | Vorago "Starting a fight": "If Vorago is not currently fighting players for whatever session you are in, his face will be visible" | VA 7 |
| Whole group dies to the entry blast | nothing | the face says "...and so another group fails to survive my power." | Transcript "Dying to the power wave" | VA 9 |
| Melee swipe reach | at footprint distance <= 2 | only at melee distance (const swipeReach 1); the splash rule is unchanged | Strategies "Melee Swipe": "He can only perform this attack if he is within melee distance of his current target" | VA 10, 11 (positive control) |
| The End red bombs | flat 2,000 (HM 3,000) on the tagger only | the red bomb formula (shared `explosion()`): 2,000 + 1,000 per other player within 5 (cap 7,000; HM 3,000 / 1,500 / 10,500) on everyone within 2, -5 % adrenaline, defensive reset 8 ticks | Strategies "Explosive Bomb": "base damage of 2000 and increases by 1000 for every player within a 5 square radius ... capping at 7000"; HM "The End": "Red bombs use their hard mode values" | VA 12; VT |
| Destroy Tank movement | Vorago stood still for the whole smash sequence | chases his target between the smashes (phases 2-4) | Strategies "Destroy Tank": "Vorago will always chase after his target while performing this mechanic" | VA 15 |
| Destroy-phase damage needed | 15,000 x players (duo 30,000) | 25,000 x players (duo 50,000) - APX-vorago-1 | Strategies Phase 2: "(50k damage is needed to pass Bring Him Down)"; "scales with players" | VA 13, 14 |
| Enraged Scopulus | attacked every tick | every 2 ticks (const scopulusEnragedSpeed) | Scopulus 37144491: "attack speed increases to 9 (one tick between attacks)"; Strategies: "doubles its attack speed" | VA 19-21 |
| HM Scopulus pairing | the next one got heal AND enrage; proximity to the nearest | each draws power from the next anticlockwise (SW -> SE -> N); on a death the NEXT one heals 15,000 + roars, the one that drew power from the dead one is enraged; proximity is to its partner | Scopulus page (anticlockwise example) | VA 16-18 |
| The End corners | blue always second, red third; damage taken by corner index (1/2 then 1/3) | second/third corner blue or red at random; damage taken by the corner's bomb (initial 1, blue 1/2, red 1/3, purple 1/4); an untagged purple (vitalis) bomb is activated at the end | Strategies "The End" table and "The second corner contains either red or blue bombs and the third corner contains the other type"; guide struct 32140 "Vorago will activate the vitalis bomb, if it has not been activated already" | VA 22-24; VT |
| Clone skip | skipped at most 6 of the 7 autos | goes straight to the weekly special | Strategies Phase 4: "skip the next seven auto-attacks and head straight into the weekly special attack" | VA 25 |
| Final-phase Vitalis week | the orb did not push; near the west edge: a red bomb, then straight to the bleeds | the orb pushes the team back one square; near the west edge (push <= -3, APX-vorago-2) a red bomb, 4 autos, then the reflect is skipped | Strategies Phase 5 "Vitalis": "Vorago automatically pushes the team one square back when he creates the vitalis orb"; "If Vorago is too close to the western edge, he uses a red bomb instead ... followed by 4 attacks and the reflect mechanic is skipped" | VA 26-28 |
| HM phase 9 clones | 7 autos (the normal rule) | "3 attacks or 20 seconds, whatever is longer" (3 autos; special held to 33 ticks after the summon) | Hard mode "Phase 9" | VA 29, 30 |
| Final-phase TeamSplit boxes | the general nine-square section rule (boxes could land behind Vorago, unreachable on the 5-wide strip) | west end of the strip; the centre once Vorago is pushed 5+ squares east (APX-vorago-3) | Strategies Phase 5: "There are only 2 spots each box can appear in on phase 5: the west and centre of the strip. The latter location can only contain the boxes after Vorago has been pushed far enough east" | VA 44, 45 |
| Final strip edges | the west death line x <= 3089 is a wall (no one could ever be shoved off); HM phase 11 put the team at x 3117, past the strip's east end | shoved past x 3091 (phases 5/10) or 3114 (phase 11) = hard instant kill; phase 11 starts on the strip: Vorago at 3105, the team at 3112 | Strategies Phase 5: "he will eventually shove them off, causing a hard instant kill"; HM: "Vorago will then jump over the team and onto the other side" | VA 46, 47 |
| Unformed maul pieces | 100 hard typeless every 2 ticks, no message | 100 every tick + "The weapon component comes alive and bleeds you whilst it isn't reformed!" (#E12323) | Maul of omens 37017729 / Ancient weapon piece (a)/(b)/handle: "they will be dealt 100 damage every tick" (Strategies says every 2 ticks; the four item pages win) | VA 41, 42 |
| Maul creation message | uncoloured | #00C800 | Maul of omens ({{RSFont ... color=#00C800}}) | VA 43 |
| Team cheer | none | every other team member performs the Cheer emote, sequence 862 (grade b: emote enum 3874 row, sha pinned), on both mauls | Vorago Trivia: "everyone in the team automatically performs the Cheer emote, including the end of phase 10" | VA 35 |
| Omens unlock | invented "You have personally defeated this hard-mode rotation. Your Omens progress has been recorded." on every HM maul | "Congratulations, you have unlocked [piece] customisation override." (#A6F9FD) only when newly unlocked | Hard mode "Outfit of Omens" | VA 36 |
| Messages | plain; the green bomb chat line carried the overlay's "Run!" | red bomb (red), link (#E12323), release (green); green bomb "Vorago has sent a green bomb after you." | Strategies "Explosive Bomb", "Target Link", "Green bombs" | VA 31-34 |
| Music | the Borehole fight floors had no track | "Vorago" (track 1155) on regions 12383/12125/12126/12381/12382; the lobby (12127) stays silent - the track unlocks on entering the battle | Vorago (music track) 36626912: "unlocked upon entering the lower levels of the borehole after starting a fight with Vorago", location "When fighting Vorago" | VA 38, 40; census JUnit |
| Unarmed player | the stone-clone summon threw "That weapon does not have a supported basic attack yet.", isolating Vorago's whole tick | an unarmed/unsupported main hand is cloned as melee | Stone clone (clones copy the player's style; Necromancy users get melee) | VA 29, 30 (player b unarmed) |

Verified unchanged (VA 48 added for the one the audit had wrong): after a kill in an instance the exit (84960) leads
to the regular room (3047,6121, untranslated) and the instance releases the player - Vorago "Instance information":
"After a kill in the instance, all participants in the battle will end up in the regular room, not instanced" (passes
on master too). Also AUTHENTIC on master and re-read against the current pages: 250,000 LP per phase, level 10,000,
armour 2,178 (destroy form 1,486), accuracy 2,458, affinities 40, speed 4; blue bomb 5,000 / 7x7 / farthest target / two
bombs in HM or at 11+; destroy tank 1,200 (HM 3,000) -1/12 per square, 6,000 (HM 10,000) / finale 4,500 (7,500), 5 or 3
smashes; target link 16 ticks 100-200 %; jump-smash fractions and the 1,500 LP rule; auto-heal 12,500 -> 80,000 (not
phase 3); cowardice 20 %; entry hit 70 % / 90 %; Bring him down! 250/400 per 2 ticks, windows 20/12 ticks; ceiling
collapse 8,000 split (HM 6,000 flat), debris 4,000/7,000; Scopulus 150,000 LP / max 1,653 / heal 15,000; Vitalis orbs
2,000/3,000, 5/8 per orb, cap 15/25, finale 2-4 / 3-5; vitalis 20,000 LP; green bomb and mist; TeamSplit 8,000/9,000;
purple bombs 2,000/4,000 radius 2/3; waterfall 9,000-10,000 / 10,000-11,000; stone clones; final-phase proximity levels;
every rotation table (normal 1-5, HM 1-11, weekly rotation from 2025-07-23); rewards (5 role piles, the common table with
noted ids 15271/47315/1748/1514 verified in the item dump, seismic, arm, Vitalis, Bombi); boss bar 4911; the Bring him
down! bar (1413 / varc 2770). The Defeater titles are achievement-driven (achievement 23130 -> title 3871,
Native950AchievementVoragoAcceptance) - not changed.

### 1.2 APPROXIMATED (Vorago) - every row is a cited `const:` row in `vorago/attacks.tsv` (VT counts them)
| id | value | why |
|---|---|---|
| APX-vorago-1 | destroy phase 25,000 per player | the wiki's only number is the duo's "50k"; "scales with players" gives no formula |
| APX-vorago-2 | "too close to the western edge" = push <= -3 | distance unpublished |
| APX-vorago-3 | finale TeamSplit centre boxes once push >= 5 | "pushed far enough east" unpublished (5 clears the centre boxes) |
| inherited (LIMITATIONS.md) | smash spacing, blue bomb split/splash, cowardice trigger, Scopulus proximity scale, mist lifetime 50 ticks, purple timer distribution, bring-down clicks, one push tile per damaging tick | unpublished |
| entry hit | 70 % / 90 % uncapped | the wiki contradicts itself (Strategies "capping at 12,500"; main page + 14 Mar 2022 patch: the caps were the old system) - main page + patch kept |
| eligibility text | the transcript's "20 seconds ... 50,000" messages and box sent verbatim | only source of the text; its numbers are the 2013 entry hit (flagged in `Native950BVoragoDialogue`) |
| join prompt | "Challenge Vorago?" / "We fight." / "Not right now." for players offered a running challenge | the invitation wording is unpublished; transcript strings reused |
| unsourced lines kept | "Vorago is already engaged in battle.", the destroy-phase loosen/recover lines, "Bring him down! Click Vorago rapidly!", the signpost line, "Detonation in: N" (purple counter stand-in), "TeamSplit: enter the red/blue box." (tint stand-in) | no wiki text; the last two compensate LIMITs |

### 1.3 LIMIT (Vorago)
The entry "progress bar over Vorago" / "timer bar" (no cache-proven headbar type); the purple-bomb counter and its bar;
the on-screen warning overlays (the native dispatcher degrades them to chat); TeamSplit player colours (PLAYER_TINT
refused); the first-person camera in Bring him down! (CAM refused); the "swirling green animation" on link release (no
proven spot); debuff clearing (no native NPC Vulnerability/Smoke Cloud/Stagger); familiar damage from the HM jump-smash
(familiars are outside the boss framework); dynamic stone-clone names/levels (NAME refused); Kili's Knowledge fragment of
anima; random red/blue targets at 11+ players (chance unpublished).

=====================================================================================================================
## 2. Raksha, the Shadow Colossus (`raksha`)

| item | before | after | evidence | test |
|---|---|---|---|---|
| Narration in chat | game messages "Raksha charges towards the western chamber, and is trapped above the metal grate on the floor." and "Raksha collapses on the ground." | not sent | Transcript 35819855: both are {{Qact}} narration of what happens, not messages | RA 6, 8 |
| Music | the Oubliette had no track | "Apex Predator" (track 1536) on regions 22828/23084 | Apex Predator 36833532: "continues to play in Orthen Oubliette afterwards" (quest treated complete, DECISIONS #2); Orthen Oubliette infobox | RA 3; census JUnit |
| Visuals acceptance (master failure) | Native950BRakshaVisualsAcceptance FAILED on master: the rotation's next auto (after the siphon ends) landed inside the 18-tick wave window | the wave-hit window ends at the siphon end (fixture only; behaviour unchanged) | known-failing list | PASS (74 checks) |

AUTHENTIC, re-read against the current pages (main page 37195415 differs from the data's 37182356 by a lore edit only):
the infobox numbers (800,000 / 1,600,000 LP, level 6,000, armour 2,178, defence 85, accuracy 3,862/3,862/4,756,
affinities 55/55/65/55, speed 5, max 2,570); phase floors and the phase-4 heal; the four rotations; autos; tail
sweep/charge; shadow bombs and bombardment (3 + 1 per 25 %, max 7) and clouds; energy waves; colossal stomp (5x5 since
14 Mar 2022); mind flay; manifestations; shadow detonation and Inner Power; every transcript line (Raksha overhead, the
Keeper); drops (noted ids 47299/51104/51106/1748/48076/990 verified in the item dump); HUD 45037. Sub-page revids in
`raksha/attacks.tsv` (Shadow anima pool 37144475, Shadow manifestation 37144441, Shadow energy 36659351, Shadow infused
power 37027744, Shadow infused hide 36202162, Inner Power 36201921, Extra action button 37059244).

APPROXIMATED: unchanged (APX-raksha-1..22 in `raksha/attacks.tsv` and its LIMITATIONS.md).
LIMIT: Raksha's and the Keeper's voice-over (the transcript is voiced, but nothing in the cache ties vorbis ids to the
lines; comparing against the wiki's .ogg files would need a download, not done without the user's permission); the
chatbox echo of Raksha's overhead lines (no derived NPC-chat message type); the detonation "bar above him" (no
cache-proven headbar type); the Inner Power extra action button (auto-activates instead); NPC force movement for the
charges.

=====================================================================================================================
## 3. Dagannoth Kings (`dagannoth-kings`)

| item | before | after | evidence + grade | test |
|---|---|---|---|---|
| Spinolyps | absent | ten at the wiki's pins (Spinolyp LocLine, mapID 16, + the lair offset that places the Kings' own pins), ids 2892/2894/2896; level 75, 1,000 LP; guide attack sequence 2868 (P: struct 30627); magic max 100 with a 10-point prayer drain on a hit, poisoned ranged (68); range 7 with line of sight; when hit to <= 50 % (once per life) they dive into "suspicious water" (2891/2893/2895, untargetable) and re-emerge 8-16 ticks later; in instances they despawn 500-1,000 ticks after the instance opens | Spinolyp 37143989 ("Their ranged attacks can also cause poison, which starts at 68 life points. Their magic attacks can drain prayer by 10 if they hit"; "turn into level 15 suspicious water when dealt enough damage"); Strategies 37112626 ("tend to completely despawn after 5-10 minutes"); TRANSFORM rows I (id adjacency + name) | DA 3-7, 16; DT |
| Supreme's attack | sequence 29372 only | + effect spot 6358 on Supreme (P: guide struct 30626 p4836 29374 + p4837 model 114237) + spine projectile 6359 (I: same model) landing on the hit's tick | 950 ability guide | DA 8, 9; DT (flight geometry) |
| Prime's attack | sequence 29379 only | + cast spot 6355 (P: guide struct 30625 29380 + 114236) + projectile 6356 (I) + impact 6357 (I: model 114234, sequence 29382 which carries 9 impact sound references) | 950 ability guide | DA 10-12 |
| Boss bar | the standard target panel (a shared last-spawn bar would show the wrong King) | each viewer sees the retail bar of the King they fight: 4917 Supreme / 4918 Prime / 4919 Rex (P: param 8849 names, 8850 35000, 8866 = Beasts struct 28646) via the per-viewer HUD | cache structs | DA 13, 14 |

AUTHENTIC (re-verified): 35,000 LP, level 303, speed 4, max hit 1,788 (Prime's cache param 965 = 40000 disagrees; the
wiki's 1,788 is used), accuracy 1,924, armour 1,409, defence 68, affinities 75 / 60, each King damaged only by its
weakness style, Necromancy immune, Rex not stun/bind-immune, independent respawns; familiar hits carry the familiar's style
so wrong-style familiars deal nothing = Strategies "This boss is immune to non-melee familiar damage" (non-magic / non-
ranged for the others) - the main page Trivia says the opposite ("This does not apply to familiars"); the Strategies'
per-King infobox is kept. Pets 1/2,500 with threshold 1,500 (2,500 x 3 pets / 5, Boss pets). Music "Dagannoth Dawn"
(36623536: "unlocks in Waterbirth Island Dungeon", region 11589). The Kings' attack sequences carry their own sounds
(29372: 10, 29379: 12, 29367: 13 sound references; spinolyp 2868: none).

APPROXIMATED (`dagannoth-kings/attacks.tsv`): APX-dk-legacy-flight (Kings' hits land 1 tick after the swing);
APX-dk-spinolyp-1 attack choice 1:1 / -2 ranged max 100 (the infobox gives the magic attack only) / -3 range 7 /
-4 dive at <= 50 % once per life / -5 dive 8-16 ticks; spinolyp respawn 120 ticks (DECISIONS #12); projectile heights;
Supreme's/Rex's secondary targets (every eligible player in reach).
LIMIT: spinolyp projectiles and death sequence (nothing in the cache ties a spot to them); the suspicious water's "rapid,
inaccurate melee attack" (unpublished; the water form is passive); Balmung / Fremennik sea boots 4 (equipment effects);
the drop tables keep the wiki's own rarities, which sum to 131/128 (shared drops-950.tsv t141-t143 scales them).

=====================================================================================================================
## 4. Shared / framework insertions (all marked `// BOSSAUTH vorago:`, all additive)
| file | insertion | effect on others |
|---|---|---|
| `game/com/rs/game/Region.java` (getMusicNames) | cases 12383/12125/12126/12381/12382 -> "Vorago"; 22828/23084 -> "Apex Predator" | none (those regions had no music) |
| `Native950BossHud.java` | Config fields `perViewer` / `perViewerStruct`; `trackPerViewer(battle, npcFor, structFor)`; `refresh()` uses the viewer's own NPC/struct only when set | none when unset (`c.tracked` / `c.struct` as before). Proven: AvFoundation, Gwd1, KalphiteQueen, QueenBlackDragon, Aod, Legiones, KalphiteKing, ZemouregalVorkath acceptances all PASS on the branch build (gate-vorago-hud), plus Vorago/Raksha/DK |
| `Native950ClassicBossPresentationAcceptance.java` (shared test) | DK now requires exactly the HUD rows 4917-4919 (was: no DK HUD, because a shared last-spawn bar would be wrong) | the bar is per viewer now |
| `Native950AchievementVoragoAcceptance.java` (shared test) | the challenge step uses the eligible player's encrypted right-click Challenge (`Native950BVoragoAcceptance.challenge`) | the old step answered the invented menu |
| `tests/modern947/Native950RegionMusicCatalogTest.java` (shared test) | census `315 + 7` declared / `307 + 7` resolved / `241 + 2` archives | the seven new music regions; MERGE NOTE: any other branch adding regional music changes the same three numbers |

No FRAMEWORK CHANGE (bug fix) - every shared change is additive.

## 5. Tests (final build `out/vorago-full`)
| test | branch | negative control (master classes + master resources, `out/vorago-scratch/neg.sh`) |
|---|---|---|
| Native950BVoragoAuthenticityAcceptance (new, soft mode) | PASS 48 checks | 39 of 48 FAIL; the 9 passing on master are controls/unchanged rules (1, 11, 14, 16, 20, 21, 28, 37, 48) - `vorago-evidence/...-master.log` |
| Native950BRakshaAuthenticityAcceptance (new) | PASS 8 | 3 of 8 FAIL (RA 3, 6, 8) |
| Native950BDagannothKingsAuthenticityAcceptance (new) | PASS 16 | 10 of 13 FAIL (the spinolyp attack/dive checks cannot run without spinolyps) |
| VT Native950BVoragoAuthenticityTest (4) / DT Native950BDagannothKingsTest (3) (new JUnit) | OK | do not compile on master (new consts, `divisor`, Fx/Spinolyp classes) |
| Native950BVoragoAcceptance (changed: dialogue walk, push loop from the current push, 25,000 fixture, The End bomb check) | PASS 155 | - |
| Native950BVoragoVisualsAcceptance (changed: dialogue walk) | PASS 159 | - |
| Native950BRakshaAcceptance / Native950BRakshaVisualsAcceptance (fixture window) | PASS 67 / PASS 74 (master: FAILED) | - |
| Native950BDagannothKingsAcceptance | PASS 58 | - |
| Native950AchievementVoragoAcceptance / NexVorago / KillCounters / Achievements | PASS 789 / 124 / PASS / 28,244 | - |
| Native950ClassicBossPresentationAcceptance | PASS 2,025 | - |
| Native950ShadowReefAcceptance / ShadowReefLootAcceptance (Raksha route, agent elite's files untouched) | PASS 109 / 65 | - |
| Framework: BossData, BossRoster, BossRewards, BossWorld, BossInstanceWindow | PASS | - |
| Native950BossSeamAcceptance | known first error unchanged: "boss Thrower#test:boss-thrower.standing failed and was isolated: java.lang.IllegalStateException: seam thrower: standing" | - |
| JUnit gate (every class under tests/) | 3,733 run, 6 failures = the baseline's (CityPopulations x2, Bindings x4) | baseline 3,726 / 6; +7 = the new VT/DT tests |

Changed existing tests (why): the Vorago acceptances answered the invented single menu (now the transcript); the push
loop assumed the final phase starts at push 0 (a Vitalis-week orb now pushes first); the destroy fixture used 15,000
(now the cited 25,000); The End check pinned "second corner halves damage" (now the corner's bomb decides); the Raksha
visuals wave window counted the next auto; the region music census counts the seven new regions.

Gate note: `gate.sh junit` builds its class list with ~7 MSYS forks per test file; under today's load that step ran 40+
minutes for every agent. `out/vorago-scratch/junit-gate.sh` runs the identical javac/java commands, slot and log
location (`out/gate-vorago-junit/`), with the class list from one Python process (`junit_classes.py`, same rules, same
`sort`). Logs: `out/gate-vorago-final/`, `out/gate-vorago-final2/`, `out/gate-vorago-hud/`, `out/gate-vorago-junit/`.

## 6. What still differs from the wiki, and why
Only the LIMIT rows (client presentation the engine cannot send with cache evidence: headbars, overlays, camera, tints,
dynamic NPC names, voices, NPC force movement, extra action button; or systems outside the boss: debuffs, familiars,
Kili's Knowledge, equipment effects) and the APPROXIMATED rows (numbers the wiki does not publish, or where it
contradicts itself: entry-hit cap, piece bleed rate, DK familiars). Each is listed above with its reason.

## 7. Live checks for the user
- `;;nxt boss vorago tp`, Cave entrance -> Private encounter, talk to the face: the transcript dialogue; the first
  "Can I face you?" prints the green/orange lines; "We fight." -> the orange accept line; the face disappears when the
  fight starts; the "Vorago" track plays below. `;;nxt boss vorago status|kc|reset`.
- In the fight: melee swipes only when adjacent; Destroy Tank: Vorago walks to his target between smashes; final phase:
  TeamSplit boxes at the west end, a player shoved past the west end dies; the team cheers on the maul;
  `;;nxt boss voragofx cheer` previews the Cheer (862). After the kill the exit leads to the public room.
- Hard mode (host with all six mauls): the hard-mode greeting; phase 11 starts on the strip with the team east of Vorago.
- `;;nxt boss raksha tp`, through the security gate: Apex Predator plays; no "charges towards..." / "collapses..." lines.
- `;;nxt boss dagannoth-kings tp` -> Public encounter: ten spinolyps in the water (prayer drain / poison), they dive when
  hit hard; Supreme/Prime launch spots, projectiles and Prime's impact; the boss bar names the King you attack.
  `;;nxt boss dkfx list`, `;;nxt boss dkfx supremeLaunch|supremeProjectile|primeCast|primeProjectile|primeImpact|spinolypAttack`
  (INFERRED: supremeProjectile 6359, primeProjectile 6356, primeImpact 6357 - if one looks wrong, set it to -1 in
  `dagannoth-kings/fx.properties`). `;;nxt boss dagannoth-kings status|kc|reset`.

## 8. Done-means checklist
- `q_compile_full vorago`: OK at 3199664.
- JUnit gate: 3,733 run, 6 failures = baseline (no new failures).
- Every acceptance of the three bosses PASS; BossData/Roster/Rewards/World/InstanceWindow PASS; BossSeam keeps its known
  first error.
- `q_check_eol vorago`: 0 rewritten files.
- Everything committed on b/vorago; REQUESTS: none.
