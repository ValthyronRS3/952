# BOSSAUTH - agent `solak` report: Solak, Legiones, Flesh-hatcher Mhekarnahz

Branch `b/solak` (worktree temp/bossauth/wt/solak, base master cc911e5). Audit (work list): status/solak-audit.md.
Wiki pages and revids used: status/solak-audit.md "Sources". Cache probes: temp/bossauth/out/solak-scratch/src (SolakFx,
SolakPins, BarDump, FxDebug, SeqResolve); outputs in out/solak-scratch (skeleton-census.txt, solak-block.txt, structs1.txt,
guide-*.txt, hud1185.txt, music-enums.txt, pins-fx.txt, bars.png, wiki-*.png).

## 1. Summary

| boss | what changed | tests |
|---|---|---|
| Solak | auto-attack geometry (melee range 20, shatter radius from the target), P1 repeat rotation (root rush again, one bomb), bomb +1 tick, P2 order / opening autos / unattackable window, Nature's Blessing 3-charge pool, conscience 100,000 LP, Burst of Nature at ~28 s, any-order sigils, Earthen Seed arena-wide zones + Bladed Dive reset, every combat line per the transcript (overhead on Solak/Merethiel + coloured chat box), Blight (status) overhead messages, after-battle Talk-to dialogue, Solak's second HUD bar (interface 1185: core / corruption / Erethdor / conscience), phase music mvt.1/2/3 (+ all three unlock at the start), animations (auto, Blight Leak, phase-4 transition + spot, Erethdor's typed weapon pair), hold drops the stale walk path | Native950BSolakAuthenticityAcceptance 64 checks PASS (negative control 16/16 scenarios FAIL on master); Native950SolakAcceptance 95 PASS |
| Legiones | abilities strictly below 75/50/25 %, Quartus's pull lightning on top of his regular cadence, Sextus's bolts persist until three, the second lightning of a pair lands on the spot the player clicked, verbatim citations | Native950BLegionesAuthenticityAcceptance 24 PASS (negative control 4/4 FAIL); Native950BLegionesAcceptance 153 PASS |
| Flesh-hatcher Mhekarnahz | shouts also in the chat box, coloured completion lines, transcript kill-count line, ability bar above the boss (headbar 43), sac timer bar (headbar 46), fight music (track 1610) | Native950BFleshHatcherMhekarnahzAuthenticityAcceptance 13 PASS (negative control 5/5 FAIL); main 116 PASS; visuals 69 PASS; JUnit Native950BFleshHatcherMhekarnahzTest 11 OK |

Gates: see section 7.

## 2. Solak, Guardian of the Grove (`solak`)

Pages: Strategies = "Solak, Guardian of the Grove/Strategies" 37025055; Transcript = "Transcript:Solak, Guardian of the Grove"
36800224; Blight = "Blight (status)" 36991151; music = "Guardian of the Grove mvt.1/2/3" 37042818/37042819/37042820;
Yakamaru = "Transcript:Yakamaru".

### 2.1 Calculations and mechanics
| item | before | after | evidence | test |
|---|---|---|---|---|
| melee auto range | hit only when adjacent | main target hit anywhere within 20 tiles (LoS) | Strategies "Auto-attacks": "in addition to possessing a range of twenty tiles" (attacks.tsv const:meleeRange) | Auth S5a-melee |
| shatter radius | 12 tiles from Solak | 12 tiles from the main target | Strategies: "hit players up to twelve spaces from his main target" (const:shatterRadius) | Auth S5b-shatter |
| auto numbers | Java literals | attacks.tsv rows Melee (0-4,000, always hits, speed 5) / Shattering strike (0-4,000, accuracy roll) | Strategies "Auto-attacks" quotes in attacks.tsv | (unchanged values) |
| P1 repeated rotation | second blight bomb repeated; no root rush after the first rotation | one bomb; root rush again | Strategies P1: "Repeat from green spore bombs" / "the deadly blight bomb is only used once instead of twice" | Auth S7-repeat |
| bomb casts delay the melee | no | +1 tick (rotation and Burst of Nature bombs) | Strategies: "his melee attack will register one tick slower than it normally would" (const:bombAutoDelay) | Auth S7-repeat |
| Earthen Seed zones | +-5 tiles of each player | random walkable tile anywhere in the arena | Strategies: "each one having a random impact zone around the arena" | Auth S9-seed |
| seed catch -> Bladed Dive | missing | Bladed Dive cooldown reset for catchers | Strategies: "If the bomb is grabbed, the players' Bladed Dive cooldown is automatically reset." | Auth S9-seed |
| P2 opening | targetable while "busy" | unattackable for 7 ticks | Strategies P2: "unattackable for around four seconds" (const:phase2UntargetableTicks, APX) | Auth S14-phase2 |
| P2 rotation | anima bombs immediately after the 4th eruption; root arrow combined with bombs | 5 autos, then anima bombs ...; root arrow / 4 / bomb / 3 / root arrow / 4 / rain | Strategies "Phase 2" list (const:phase2OpeningAutos APX for "5/6") | Auth S15-phase2-order |
| dome before each rain | dome + yell at the special | dome two autos before, yell one auto before | Strategies: "a yellow dome will appear ... Solak will yell ... one auto-attack after the dome appears" | covered by S16 (dome) |
| Nature's Blessing | each click 3 personal charges | the dome holds 3 charges in total, 1 per click; dome removed when empty (APX) | Strategies: "Each dome contains three charges of this blessing." (const:domeCharges) | Auth S16-dome |
| root arrow delay | 8-24 ticks like the P1 rush | 5 ticks ("A few seconds later", APX) | Strategies P2 "Blight Bombs & Roots" (const:rootArrowTicks) | - |
| conscience LP | 125,000 (infobox) | 100,000 | Strategies P4 table "Withering Solak 100,000" and text "The second health bar now has 100,000 life points"; cache: interface 1185 script 4296 mode 3 max = 100000 (the infobox's 125,000 contradicts both) | Auth S23; Native950SolakAcceptance (pin changed 12500 -> 10000) |
| Burst of Nature timing | 55 ticks after the phase starts | 47 ticks (~28 s), then every 47 | Strategies P4: "charged ~28 seconds after the phase begins ... and is charged every ~28 seconds hereafter" (APX rounding) | Auth S23 |
| sigils | fixed order from the south-west | any uncharged sigil Solak is led onto | Strategies: "Solak must be led to these circles to charge them" (no order) | Native950SolakAcceptance sigil step |
| Solak sliding | after an engine follow, holding (busy/adjacent) kept the stale walk path, so Solak glided during specials | holding resets the walk queue | (fight correctness; found by Auth S5b) | Auth S5b |

### 2.2 UI and text
| item | before | after | evidence | test |
|---|---|---|---|---|
| dialogue presentation | plain sendMessage, partly invented text | overhead on Solak (Erethdor's lines) / Merethiel + chat box "Erethdor: " #00DFFF / "Merethiel: " #9B30FF, line #99FF99 | Transcript header | Auth S-start |
| start / phase 2 / 3 / 4 / defeat / wipe lines | one line or invented ("Bring Solak to the first nature sigil...", "Solak is close to dying! Protect...") | every transcript line in order (3-tick spacing, APX-solak-dialogue-gap) | Transcript sections | Auth S-start, S14, S23 |
| special yells | invented additions ("Catch each earthen seed...", "Brace for five shockwaves!", "Stun Solak to break the siphon!", ...) | exact transcript lines (seed, rootlings, root rush, root arrow FRAIL CREATURES..., anima bombs, rain, crush, ARGHHH..., siphon, THIS ENDS NOW., Blight in its purest form...) | Transcript | Auth S7, S9, S15, S19 |
| MWAHHAHAHAHA (failed limbs), Pitiful mortal (crush kill), Arghhh + "Erethdor is pushing back..." (sigil) | missing | added | Transcript | (code) |
| Merethiel mind refusals / cleanse cooldown / revive | invented | transcript lines ("I haven't got a connection yet...", "I can't send you through...", "I don't have the strength...", "I can't transport you...", "I have no energy at the moment...He's draining me.", "No champion, the grove will not allow you to die after freeing Solak!") | Transcript | (code) |
| cleanse overhead | chat only | Merethiel overhead "[name] needs aid! Champions! Let me cleanse you, step into the light." + chat without "needs aid" | Transcript | (code) |
| Blight (status) overhead messages | plain / to everyone | red "Roots are preparing to rush you ... [n]", red "Blight starts to rip through your veins. You now have 5 stacks of blight.", green "You strike a deadly blow to Solak." and red "Solak lands a crushing blow against you." to the climber | Blight (status) table | Auth S14 |
| bomb message | "... Move away from your allies!" appended | "A deadly blight begins to fester within you" | Strategies | Auth S7 |
| stun notification | "[name] has disrupted Solak (n)." | "[name] has stunned Solak!" #EBE0BC | Strategies: "As with Yakamaru, the team is notified"; Transcript:Yakamaru "[name] has stunned Yakamaru!" #EBE0BC (APPROXIMATED by analogy) | Auth S22 |
| after-battle Talk to | Talk to = claim | menu "WHAT WOULD YOU LIKE TO SAY?" Claim loot. / Solak? / Why do you have a hole in your chest? with the transcript conversation; empty claim "Solak: I have nothing for you..." | Transcript "After the battle" | Auth R2-talk |
| second HUD bar | absent | interface 1185 mounted next to the boss bar; varbit 40595 mode (0 core, 1 corruption, 2 Erethdor, 3 conscience), 40594 value, 31281 team size | CACHE-PROVEN: struct 40118 p8865 = 1185; onLoad 4164 -> script 4296 (enums 6389/6390, max 200000 / 100000); Strategies "shown in the second bar", "The second bar now starts at 100%" | Auth U2, S14, A1/U2-phase3, S23 |

### 2.3 Effects (grades per temp/bosses10/VISUALS-BRIEF.md)
Skeleton proof: 950 keeps classic frames in index 48; frame header bytes 1-2 = framebase. Framebase 4921 is Solak's (render
4232 stand 31737/run 31739, freed 31743, Withering 31768); the full census lists 31 sequences, all Solak's.
| role | ids | grade | evidence | preview / test |
|---|---|---|---|---|
| melee auto | SEQ 31763 | INFERRED | skeleton 4921; 60 cycles; frame sounds swing 30285 (frame 1) + impact 30323-30325 (frame 14) | `;;nxt boss solakfx seq 31763`; Auth S5a-melee |
| Blight Leak spin | SEQ 31797 | INFERRED (strong) | skeleton 4921; 450 cycles = 15 ticks = five shockwaves 1.8 s apart (Blight (status)); 389 frames | `;;nxt boss solakfx seq 31797`; Auth S19-leak |
| phase-4 transition | SEQ 31848 + SPOT 6918 | INFERRED (weak) | 31848 = 660 cycles = 22 ticks = the ~13 s undamageable window; spot 6918 (model 38841) 665 cycles; alternative hypothesis: 31848 is the defeat collapse - check live | `;;nxt boss solakfx seq 31848`, `spot 6918`; Auth S23/E1-phase4 |
| Erethdor attack / block | SEQ 37462 / 18295 | CACHE-PROVEN | NPC 25525 p2816 -> weapon struct 14940 p2914 / p2917 (typed ANIMATION), p2954 = his render 2698 | `;;npcanim 37462 Erethdor`; Auth E1-erethdor |
| all other Solak sequences | 31762, 31764-31766, 31769-31773, 31775, 31776, 31778, 31782, 31796, 31815, 31817, 31845-31847, 31851, 31861, 36277, 36278 | UNBOUND (allow-listed for preview) | skeleton 4921; roles not provable (no typed param/struct names them; the ability guide enum 13856 is text only) | `;;nxt boss solakfx seq <id>` |
| paired effect spots | 6903 (31766), 6904 (31815), 6905 (31817), 6925 (31770), 6928 (31851) | UNBOUND (allow-listed) | equal lengths with the Solak sequences named | `;;nxt boss solakfx spot <id>` |
| manifestation attack | 18321 (struct 14937 p2914) | UNBOUND | classic frames on the animaya render 2687 - the framework's known incompatible pairing | - |

### 2.4 Audio
| item | before | after | evidence | test |
|---|---|---|---|---|
| fight music | region music | mvt.1 (1438 -> archive 35706) from the start, mvt.2 (1439 -> 35779) in phase 3, mvt.3 (1440 -> 35828) in phase 4; all three unlocked at the start | music pages: "plays during phases 1 and 2 / phase 3 / phase 4"; main page update 24 Jun 2019 "All three of the music tracks will now unlock at be beginning of the fight"; cache enums 1345/1351 (names verified at startup) | Auth A1-music, A1/U2-phase3, S23 |
| voice-over | none | none | "All lines are voiced" - no cache evidence binds speech ids (no sequence frame sound or struct names them) | LIMIT |
| frame sounds | none | come with the wired sequences | sequence frame sounds | - |

### 2.5 Rewards
Verified unchanged and authentic: grimoire page always, unique 1/100 (grimoire 1/200, crossbows 1/400 each), commons /134 with
quantities, tertiaries (mushroom 1/500, stave 1/500, cinderbane 1/1000, pages x25 1/200, ritual shard 1/1000, clue 1/100,
triskelion 1/100, effigy, Solak's core 1/500), pet Solly 1/1,200 threshold 240, charms (quantity 20, framework charm roll),
independent per-player loot, forfeit on a new encounter, full-backpack bank / clue on the ground. Changed: the empty-claim
line from the freed Solak (2.2).

## 3. Legiones (`legiones`)

Pages: Strategies = "Legiones/Strategies" 37191966 (29 Sep change = a food note only); Legio Primus..Sextus 37156429..37156438;
Transcript:Legio * 36009138..36009196; Monastery of Ascension 37125126.
| item | before | after | evidence | test |
|---|---|---|---|---|
| ability thresholds | at <= 22,500 / 15,000 / 7,500 | strictly below (<= 22,490 ...) | Strategies: "special abilities are used when health drops below 22,499; 14,999; and 7,499" | LAuth L7 |
| Quartus pull | pushed the regular attack to +10 ticks | regular cadence kept; a swing due on the pull tick waits one tick | Strategies Quartus: "launches an additional lightning attack ... on top of his regular attacks" | LAuth L9 |
| Sextus bolts | each expired after 3 cycles | persist (loop) until a fourth replaces the eldest (const:sextusBolts) | Legio Sextus: "he will spawn lightning until three bolts of lightning persist simultaneously ... the eldest of them will disappear and respawn at the players' location"; Strategies "only start to dissipate once three lightning strikes are on the field" | LAuth L10 |
| second strike | the player's current tile | the destination of the first walk the player clicks after the first strike (the queued path's end) | Strategies: "first strike the player's current spot and then on the first spot that the player clicked on when moving from their initial spot" | LAuth L6 (encrypted walk) |
| citations | one generic quote for every row | verbatim number quotes, current revids | attacks.tsv | - |
| verified authentic | stats, ranged/necromancy-only damage, distance reduction, lightning bands and 25 % prayer, Primus (magic + lightning +10 %), Secundus 3/4/all, Tertius adds, threshold lines (exact transcript), HUD 4937-4942, no boss music (List of boss music), drops/charms/pets | | | Native950BLegionesAcceptance 153 |

Legiones effects: attack 20260 / block 20255 / death 20256 stay (INFERRED, now skeleton-proven: framebase 3836 = render 2865
stand 20235). The ability guide (Beasts 28655 p4831 -> enum 9801 -> structs 30671-30676) names p4835 = 20235 = the stand, so it
proves no attack role. Other Legio-skeleton sequences 20268, 20277, 28700-28702 stay UNBOUND.

## 4. Flesh-hatcher Mhekarnahz (`flesh-hatcher-mhekarnahz`)

Pages: main 37193857 (30 Sep change: `experience = 9375` only - the implementation already awards LP/20 x 1.5 = 9,375);
Strategies 37088392; Transcript 36894228; music track 37193344.
| item | before | after | evidence | test |
|---|---|---|---|---|
| shouts | overhead only | overhead + chat box "Flesh-hatcher Mhekarnahz" #FFFF00 ": " line #99FF99 | Transcript "During the fight" | MAuth M3 |
| completion time lines | uncoloured | record: whole line #F8D918; otherwise "Completion Time:" #2DBA14 + time | Transcript "Defeating" | MAuth M4/M5; JUnit completionMessagesFollowTheTranscript |
| kill-count line | framework "Your Flesh-hatcher Mhekarnahz kill count is: n." | "You have killed n Flesh-hatcher Mhekarnahz." | Transcript "Defeating" (identity.properties kcMessage via the framework hook, section 6) | MAuth M4/M5; main acceptance check updated |
| ability bar | not drawn (LIMIT L2) | headbar 43 above the boss: 1/4 per auto, full on the 4th, empty for the special; refreshed every 5 ticks | CACHE-PROVEN id: NPC 30823 p9115 = 43 (ScriptVarType 93); role: config 2/72 #43 sprites 34027 tan / 34026 grey = the wiki image FleshAbilityBar.png; Strategies "fills as it performs auto-attacks" | MAuth M6 |
| sac timer | not drawn | headbar 46 on each sac, rising over the ~10 s timer | CACHE-PROVEN id: p9116 = 46; sprites 34030 cyan / 34029 teal = the wiki image "Warped flesh sac timer.png"; Strategies "a blue bar will fill up above each of them for approximately 10 seconds" | MAuth M7 |
| fight music | region music | track 1610 "Flesh-hatcher Mhekarnahz" (archive 84946) plays in the player's fight and unlocks | music page "This track unlocks during the Flesh-hatcher Mhekarnahz boss fight"; cache enums 1345/1351 | MAuth M9 |
| verified authentic | stats, XP 9,375, rotation, telegraph numbers (APX rows unchanged), visuals (v-mhekarnahz pass), loot (capacity 40 never reached: container bound 64) | | | main 116, visuals 69 |

## 5. APPROXIMATED and LIMIT rows (all)

APPROXIMATED (new in this pass; data rows in solak/attacks.tsv unless noted):
| id | value | why |
|---|---|---|
| APX-solak-p2-untargetable | 7 ticks | "around four seconds" |
| APX-solak-p2-opening | 5 autos | "5/6 autoattacks" |
| APX-solak-burst | 47 ticks | "~28 seconds" |
| APX-solak-seed-zone | catch radius 1 (3x3) | "stand underneath the impact zone", size not published |
| APX-solak-root-arrow | 5 ticks | "A few seconds later" |
| APX-solak-dialogue-gap | 3 ticks between consecutive lines | the transcript gives the order only |
| dome removal (code) | the dome object is removed when its third charge is taken | not stated |
| stun notification text (code) | "[name] has stunned Solak!" #EBE0BC | wiki gives it only by analogy with Yakamaru |
| Legiones const:range / warningTicks / quartusInvulnerability / healingCadence | 10 / 3 / 2 / 3 | unchanged APX rows, now with honest quotes |
Pre-existing APPROXIMATED rows kept (see resources/native950/bosses/solak/LIMITATIONS.md: limb timers, rootling timers, cleanse
cooldown, mind times, manifestation cadence/growth, corruption conversion, consciousness heal amount, seed/burst/rain/crush
delays; Mhekarnahz LIMITATIONS.md APX-mhek-*).

LIMIT (cannot be made authentic now, and why):
| item | why |
|---|---|
| Solak extra action button (Nature's Blessing, enter/leave the mind) | the EAB interface is not derived for any boss (Raksha, Kerapac, Zamorak, Zemouregal & Vorkath also fall back); Merethiel's dialogue is the fallback |
| Solak blight hitsplat (indigo) | the framework's hit display kinds have no BLIGHT kind/hitmark binding (framework, not changed) |
| Solak timer bars (seed burst, bombs, limbs) and the root-rush countdown popup | no headbar/interface id found for them; the countdown is a red chat line |
| player "overhead message" channel (Blight (status) column) | not derived; sent as coloured chat |
| fallback hints still printed | "An earthen seed is falling X of you." (seed pads UNBOUND), "An anima bomb rises beneath you." (bomb visuals UNBOUND), eruption updraft hints, "You gain Nature's Blessing. Ask Merethiel..." (EAB fallback): accessibility fallbacks for unbound visuals, not wiki text |
| storm's purple cloud under the anima storm | damage, cadence and area unpublished and no visual id |
| Solak voice-over | no speech ids provable |
| Solak projectiles (shatter) | candidate spots 6913-6917 / 7236 / 9287-9288 share Solak's projectile model but no evidence ties one to the current fight |
| Legiones gladius teleport/charge, capsarius damage-reduction buff, rorarius melee switch | thresholds/magnitudes unpublished |
| Legiones triskelion 1/2000, grips (task only), journal pages, effigy, mimic | conditional/global drop systems not native for boss tables |
| Legiones co-op Slayer duo | not native |
| Mhekarnahz yellow arrows / floor guide over minions; reward interface; solo-together debuff sharing; private-instance minimum combat level | as in its LIMITATIONS.md (no ids / unpublished) |

## 6. Shared / framework insertions (all marked `// BOSSAUTH solak:`)
| file | insertion | effect on other bosses |
|---|---|---|
| Native950BossPresentation | `music(battle, track)`, `clearMusic`, `musicTrack`, `musicFor(player, fallback)`: a battle names a cache-pinned catalogue track (Native950MusicUi row) that its members hear inside its arena; hot path returns at once while no battle names a track | none unless a boss calls music() |
| Native950Session | the regional-music supplier wraps `Native950BossPresentation.musicFor(...)` (one line) | none unless a battle names a track |
| Native950BossKillCount | `message()` uses an optional per-boss `kcMessage` from identity.properties (`{n}` = count); cached loader | none: only flesh-hatcher-mhekarnahz sets it |
No framework bug was changed. Observation (not fixed, reported): when an encounter's `move()` returns true, Native950BossCombat
does not clear the NPC's walk queue, so a path built by an earlier engine follow keeps moving the NPC (fixed locally in Solak's
encounter by resetting the queue when holding).

## 7. Tests and gates
| test | result | negative control (my classes on master cc911e5 = out/base + repo master resources; out/solak-scratch/negctl.sh) |
|---|---|---|
| Native950BSolakAuthenticityAcceptance (new) | PASS 64 | 16/16 scenarios FAIL by name (out/solak-scratch/negctl-Native950BSolakAuthenticityAcceptance.log) |
| Native950BLegionesAuthenticityAcceptance (new) | PASS 24 | 4/4 FAIL |
| Native950BFleshHatcherMhekarnahzAuthenticityAcceptance (new) | PASS 13 | 5/5 FAIL |
| Native950SolakAcceptance (changed: conscience 12500 -> 10000 engine HP, the infobox value was contradicted by the strategies text and the client HUD) | PASS 95 | - |
| Native950BLegionesAcceptance (changed: thresholds set 1 engine HP below 75/50/25 %; Quartus check now asserts the cadence is kept) | PASS 153 | - |
| Native950BFleshHatcherMhekarnahzAcceptance (changed: the kill-count line check uses the transcript wording) | PASS 116 | - |
| Native950BFleshHatcherMhekarnahzVisualsAcceptance | PASS 69 | - |
| JUnit Native950BFleshHatcherMhekarnahzTest (changed: completion lines carry the transcript colours) | OK 11 | - |
| framework: BossData / BossRoster (all 41 families) / BossRewards (266) / BossWorld (23) / BossInstanceWindow (67) | PASS | - |
| framework: BossSeam | FAIL with its known first error: log line "boss Thrower#test:boss-thrower.standing failed and was isolated: ... seam thrower: standing", stop "after 90 checks ... H31: the lodestone gate answers the module's teleport refusal and starts no HomeTeleport" - identical in every agent's gate (citadel, elite, fronts, gwd1, heart, telos, vorago, zaros) | - |
| related (my framework hooks touch music / kill counts): Native950AchievementsAcceptance (28,244), Native950ClassicBossPresentationAcceptance, Native950MusicUiAcceptance, Native950AchievementKillCountersAcceptance | PASS | - |

Final run (tree = b/solak HEAD 6713b3b, build out/solak-full from `q_compile_full solak` = "[q] full compile OK"):
`gate.sh accept --label solak-final` -> "acceptance (solak-final): 16 passed, 1 failed of 17" (the one = BossSeam above);
logs out/gate-solak-final/*.log, summary out/gate-solak-final-accept.txt.
JUnit gate (label solak-junit-final2, out/solak-scratch/junit-gate.sh = gate.sh junit with a one-process class list, see
section 10): 424 suites, "Tests run: 3726, Failures: 6" - the same six failures, by name and order, as the master
baseline out/master-junit.log (Native950CityPopulationsTest x2, modern947.Native950BindingsTest x4); no new failure.
Log out/gate-solak-junit-final2/junit.log.
`q_check_eol solak`: "0 rewritten file(s) found"; `git status` clean; 8 commits on b/solak over master.

## 8. What still differs from the wiki (and why)
- Everything in the LIMIT table (section 5).
- Solak's other animations and effects (seed launch, roots, rain arm, crush slam, siphon slam, rooted stances, death) are
  UNBOUND: the cache proves which sequences are Solak's (skeleton 4921) but not their roles; each is allow-listed for a live
  check (`;;nxt boss solakfx seq <id>`), and 31848 (phase-4 transition) may in fact be the defeat collapse.
- Numbers the wiki does not publish remain APPROXIMATED (section 5).

## 9. Live checks for the user
| check | command / route |
|---|---|
| Solak arena, start a fight | `;;nxt boss solak tp` (Lost Grove) -> Merethiel -> Normal / Practice encounter -> instance window; inside, Solak's start option (or Talk to -> "Start the fight"); `;;nxt boss solak status|kc|reset` |
| intro lines overhead + chat; mvt.1 plays | fight start |
| second HUD bar | next to the boss bar: core LP in P1, corruption % in P2, Erethdor in P3, conscience in P4 |
| auto / Blight Leak / P4 transition visuals | `;;nxt boss solakfx seq 31763`, `seq 31797`, `seq 31848` + `spot 6918` |
| identify remaining Solak roles | `;;nxt boss solakfx seq <31762..31861, 36277, 36278>` and `spot <6903 6904 6905 6925 6928>` |
| freed Solak Talk-to menu | after a kill, Talk to Solak |
| Legiones fight | `;;nxt boss legiones tp|status|kc|reset` |
| Legiones second strike | stand still for the first lightning, then click a tile: the second lands on the clicked tile |
| Sextus | three bolts loop until a fourth replaces the eldest |
| Mhekarnahz fight | `;;nxt boss flesh-hatcher-mhekarnahz tp|status|kc|reset` |
| Mhekarnahz ability bar / sac bar / music | jump down the ledge; previews `;;nxt boss mhek auto|square|inner|middle|outer|series|minions` (minions for the sacs) |
| Mhekarnahz kill lines | coloured Completion Time + "You have killed n Flesh-hatcher Mhekarnahz." |

## 10. Requests and notes for the coordinator
- Music hook: Native950BossPresentation.music/musicFor + the one Native950Session line are generic (any boss can name a
  cache-pinned track for its battle); if another agent added a similar hook, keep one.
- Extra action button: not derived for any boss (Solak, Raksha, Kerapac, Zamorak, Zemouregal & Vorkath fall back).
- Framework observation (not changed): Native950BossCombat keeps an NPC's walk queue when an encounter's move() holds it,
  so a path from an earlier engine follow keeps moving the NPC; Solak's encounter resets the queue itself.
- Framework: no BLIGHT hit display kind (Solak's indigo blight hitsplat stays a LIMIT).
- gate.sh junit: the per-file shell loop that lists the test classes took ~70 min on this loaded machine (my first run,
  label solak-junit, started 13:25, listed at 14:36, then hit NoClassDefFoundError because out/solak-full was being
  rebuilt at that moment - not a result). The final JUnit gate used out/solak-scratch/junit-gate.sh: gate.sh's junit mode
  step for step, except the class list comes from one Python process (out/solak-scratch/junit_classes.py) through the
  same `sort`; its list is identical to gate.sh's (424 suites, diff empty). Two earlier runs of mine were stopped with
  TaskStop but their gate.sh shells may survive (the first one did): a leftover run under label solak-junit-final may
  still take one slot for a JUnit run later; I was not permitted to end those processes by pid.
