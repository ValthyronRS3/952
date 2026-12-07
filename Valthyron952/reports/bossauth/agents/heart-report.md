# heart - final report (BOSSAUTH, 4 Oct 2026)

Agent `heart`: Vindicta & Gorvek (`vindicta-gorvek`), Helwyr (`helwyr`), the Twin Furies (`twin-furies`), normal and hard
mode. Branch `b/heart` in `temp/bossauth/wt/heart` (base master cc911e5), 8 commits:
5db43c5 (cited data + mechanics), 0a91238 (authenticity acceptance + retrying respawn), c117385 (JUnit), a46bc77 (Burn Phase
headbar), d273fc2 (protection-only prayer disable), 5fad880 (timer max per identity file; Gregorovic unchanged), f3fd0b8 (boss tracks inside the instances only;
Region.java back to master), d0735df (javadoc only; the gates ran on f3fd0b8).
Audit (work list, with the T11 correction and a resolution section): `temp/bossauth/status/heart-audit.md`.

Wiki revids (fetched 4 Oct 2026, shared cache `temp/bossauth/wiki`): V&G 37185268, V&G/Strategies 37134111 ("S" below for
the boss's own Strategies page), V&G/Strategies/Hard mode 36647562 ("HM"), Vindicta 37185267, Gorvek 37185266, Helwyr 37185262,
Helwyr/Strategies 37178595, The Twin Furies 37185265, The Twin Furies/Strategies 37195787, Avaryss 37185261, Nymora
37185260, Cywir Alpha 37142295, Instance 37158127, Bleeding 37004884, "Protection prayers and deflection curses disabled"
36991144 ("PPD"), Heart of Gielinor 37187608 ("HoG"), File:Vindicta.ogg 35551087.

## Gates
| gate | result |
|---|---|
| `q_compile_full heart` | OK (out/heart-full) |
| JUnit gate (`junit-gate.sh` = `gate.sh junit` step for step with the class list from one Python process, as the coordinator asked; label heart-junit, classes out/heart-full) | 425 suites, 3,734 run (baseline 3,726 + my 8), 6 failures = exactly the baseline 6 (City populations x2, Bindings x4); log `out/gate-heart-junit/junit.log` (15:15). The first `gate.sh junit` run (Region.java version) had 7: the 6 + Native950RegionMusicCatalogTest, fixed in f3fd0b8 |
| Native950BHeartAcceptance / Native950BHeartVisualsAcceptance / Native950BHeartAuthenticityAcceptance | PASS 134 / PASS 195 / PASS 127 checks (out/gate-heart) |
| Native950BossDataAcceptance, BossRosterAcceptance, BossRewardsAcceptance, BossWorldAcceptance, BossInstanceWindowAcceptance | PASS (out/gate-heart) |
| Native950BossSeamAcceptance | known first error unchanged ("boss Thrower#test:boss-thrower.standing failed and was isolated") |
| related programs that touch these bosses or the shared code I touched: AchievementHeartReputation, AchievementHeartSpeed, AchievementImpact, AchievementKillCounters, Achievements, HeartControls, CraftingSpecialUi, InventionDiscoveryUi, MusicUi, AvFoundation, ClassicBossPresentation | all PASS (out/gate-heart-related) |
| programs that exercise regional music (the Session hook): BossMole, InventionFourthPass, QuestPresentation, Pof, MusicUi, Achievements | all PASS (out/gate-heart-music, out/gate-heart-related) |
| Native950InstanceAcceptance, Native950LevelUpAcceptance, Native950TutorialIslandFlowAcceptance (known failing) | same first errors as the known list |
| `q_check_eol heart` | 0 rewritten files (23 files checked; Native950BVindictaGorvek stays mixed(1/49)) |
| negative control | `out/heart-logs/auth-master-negctl-3.log`: the final acceptance compiled against out/base and run with master resources: all 30 mechanic scenarios FAIL by name (the 31st line is the "no boss hook failures" hygiene check). Targeted: `out/heart-logs/auth-negprayer.log` (this branch with the shared `disablePrayers` call put back): exactly the two "Thick Skin stays on" scenarios fail. The JUnit class does not compile on master (no Native950BHeartGeneralData / attacks.tsv). |

## How the numbers are held
Every attack and timing of the three fights is now a row of `resources/native950/bosses/<key>/attacks.tsv` (38 + 47 + 48
rows: 13 + 13 + 16 attack rows, the rest `const:` rows) with page, section, revid and a verbatim quote; hard-mode values are the same row name +
" (hard)". `Native950BHeartGeneralData` (new, owned) loads and parses them at startup (verifyCacheBindings) and builds attacks under
the display names other systems key on ("Ranged spines", "Thrash", "Mushroom gas", ...). Rows with an unpublished number
carry an `APX-<key>-*` id (56 rows, listed below). JUnit `Native950BHeartAuthenticityTest` pins the cited numbers.

## Shared (Heart family)
| # | item | before (master) | after (b/heart) | evidence | test |
|---|---|---|---|---|---|
| H1 | respawn after a kill | V&G/Helwyr: engine respawn from the NPC profile (about 120 ticks after the 6-tick death); Furies `after(120)`; the 1591 window's Fast/Fastest choice ignored | MODULE respawn 120 / 83 / 45 ticks after the death for Standard / Fast / Fastest (`Settings.spawnSpeed`); retried each tick while the home footprint is blocked; never after the instance expired | Instance (37158127): "the instance owner can configure the spawn speed (the approximate time measured from the death of a boss to its respawn) ... Standard: 72 seconds, Fast: 50 seconds, Fastest: 27 seconds"; the Heart rows have no "not available" note; instance structs 33236/33237/33239 p3042 = 1 (CACHE-PROVEN) | auth: "V&G respawn ... 45 ticks", "Helwyr ... 83 ticks", "Twin Furies ... 45 ticks"; JUnit respawnFollowsTheInstanceSpawnSpeed |
| H2 | boss timer player max | 2 | 1 for V&G, Helwyr, the Furies (identity.properties + instance spec, the spec now reads each boss's identity file); Gregorovic unchanged (his own file says 2; owner telos, REQUEST) | Instance (37158127) table column "Boss Timer player max" = 1 for the four generals | auth "Instance: 'Boss Timer player max' = 1" (+ Gregorovic follows his file) |
| H3 | arena music | silent, nothing unlocked (the instances play their source square's regional music, and the Heart squares have none) | inside the boss instance only, Dragon Rider (track 1314, archive 21485) / Helwyr's Hymn (1312 / 21050) / Song of the Furies (1313 / 21211) play and unlock with the standard message (`Native950HeartMusic`, asked by the session's regional lookup); the real-world antechamber - the same 64x64 square - keeps its regional choice and unlocks nothing | HoG (37187608): "the Dragon Rider / Helwyr's Hymn / Song of the Furies music track is unlocked upon entering the boss instance"; track pages: "Dragon Rider is a music track unlocked in the Heart of Gielinor by entering the boss battle with Vindicta & Gorvek" (same wording for the other two); enum 1345 names / enum 1351 archives (CACHE-PROVEN) | auth: three "entering the boss instance plays and unlocks ..., the antechamber does not" scenarios (no MUSIC/unlock in the antechamber; MUSIC archive id + unlocked + chat line in the instance) |
| H4 | "prayers disabled" (Helwyr HM rake, Avaryss HM Surge) | shared `Native950BossPlayer.disablePrayers` -> `Player.setPrayerDelay` closes EVERY prayer (Soul Split, Turmoil, Thick Skin...) | `Native950BHeartGeneralData.disableProtection`: closes only Protect from Melee/Missiles/Magic/Necromancy and Deflect Melee/Missiles/Magic/Necromancy (`Prayer.closeDamageProtectionPrayers`) and locks them with the same `PrayerBlocked` timer (quick prayers included) | PPD (36991144): "Disables protection prayers and deflect curses and prevents them from being reactivated"; Helwyr/Strategies HM tip "Turn on Soul Split while protection prayers are disabled"; buff 37423 = the PPD infobox id (CACHE-PROVEN, av-gwd2) | auth HM rake + HM Surge: "Thick Skin stays on"; auth-negprayer.log |

## Vindicta & Gorvek
| # | item | before | after | evidence | test |
|---|---|---|---|---|---|
| V6 | Hurricane cadence + damage | next attack 6 ticks later; damage 0..max melee | 5-tick attack speed kept; 0-3,000 (HM 4,500) melee, 100% hit chance, everyone within 2 tiles (APX: no wiki number, uses her melee max) | Vindicta infobox speed 5; S: "Vindicta hits all players within two spaces of her with a melee hit with 100% hit chance" | auth "Hurricane keeps her 5-tick attack speed" |
| V8 | fire wall damage | fixed 1,000 / 1,500 | 900-1,000 / 1,350-1,500 magic every tick (APX range between the quotes) | S: "rapid magic damage, up to 1000 every tick"; HM: "around 1,500 every tick compared to 900 in normal mode" | auth "overlapping walls burn a player once per tick, 900-1,000" (800-910 LP after Defence 99 armour) |
| V10 | wall spawn/despawn grace | burns from the tick after creation until expiry | burns ticks 1-48 of its 50 (1-tick grace each end, APX "shortly") | V&G update 11 Apr 2016: "Players no longer take damage from Gorvek's fire shortly before or after it's spawned or despawned" | auth "no damage ... it burns ticks 1-48 of 50" |
| V11 | overlapping walls | one hit per wall per tick (two walls = two hits) | one fire hit per player per tick | S "up to 1000 every tick" | auth "overlapping walls burn a player once per tick" |
| V14 | phase 2 fly away | line aimed at the player's tile at take-off; untargetable until tick 10 | breath aimed where the target stands when it is breathed (+5); attackable again on touch-down (+4) | S: "in a straight line towards the players from whichever corner of the arena that Gorvek has landed in"; "When Vindicta and Gorvek land, cast Surge or Barge to close the distance ... and proceed with the fight"; guide 35398 | auth "Phase 2 fly-away: attackable again on touch-down; ... aimed where the player stands" |
| V16 | HM phase 3 flight | fire launched after landing, untargetable 10 ticks, no attacks, no wall cap | every 10th attack he flies up, breathes at the player's position (+2) BEFORE landing in the centre (+3); hitbox stays attackable at the old tile; 2-tick attacks continue; max 3 walls | HM: "After every 10 attacks, Gorvek will fly up into the air and launch dragonfire at the player's position, before landing in the middle of the room. Despite having "disappeared", the player will still attack at the area Gorvek was at"; "Up to three dragonfire walls can be active at any given time." | auth "Hard mode phase 3 ..." |
| V17 | HM: Vindicta killed just before her fly away | not implemented | Gorvek still flies to a corner and breathes a wall after the fall | S Hard mode: "If Vindicta is killed just as she was about to use her fly away attack, Gorvek will continue to fly away, land in one of the four corners, and perform a fire wall attack." | auth "Hard mode: Vindicta killed just before her fly away" |
| V21 | kill jingle | none | jingle 21488 to every member on the encounter's death (JINGLE facade, pinned) - INFERRED | File:Vindicta.ogg (35551087) "{{Non-free music track\|type=jingle\|id=21488}}"; Vindicta page Listen "Vindicta and Gorvek are slain."; index-40 archive 21488 present | auth "Kill jingle ... 21488" (MUSIC_JINGLE on the wire); JUnit theKillJingleIsTheWikiNamedArchive |
| V1-V5, V7, V12, V13, V15 | LP/phases (100k/150k mount, Gorvek 300k HM), P1 rotation (opener 2 autos, 8 slots), ranged hit to the other players (100% hit, 1,500/2,500), P2 4-slot rotation, spines 3x3 (1,500/2,000), Gorvek HM melee 4,500 every 2 ticks | hard-coded | same behaviour, now cited data rows | V&G, HM, Vindicta/Gorvek infoboxes (rows in attacks.tsv) | JUnit vindictaAndGorvekRowsCarryTheWikiNumbers; Native950BHeartAcceptance |

## Helwyr
| # | item | before | after | evidence | test |
|---|---|---|---|---|---|
| L5 | gas bind | re-bound EVERY tick after the 7th in the gas (stuck for the whole cloud) | bound 4 ticks (2.4 s) on the 8th consecutive tick, counter restarts (free to walk out) | S: "If the player is in a gas cloud for more than 4.2 seconds then they will also be bound for 2.4 seconds" | auth "Helwyr gas ... one bind, then free to walk out" |
| L7 | HM rake & rend | 0-6,000; prayers disabled 1 tick (all prayers) | 6,000-7,000; protection prayers/curses disabled before impact for 8 ticks (4.8 s), others stay on (H4) | S Hard mode: "disables protection prayers/curses before impact and does 6,000-7,000 damage"; PPD table "Helwyr / Rake / 4.8 seconds" (infobox max_spec2 6000 contradicts two text pages - text wins) | auth "Hard-mode rake: 6,000-7,000 ... 4.8 s" |
| L9 | bleed messages | first message on every stack | first stack "Helwyr's attacks cause you to lose blood."; further stacks "Helwyr's continued attacks cause you to lose even more blood!" as a filterable message | Helwyr update 24 Feb 2020: "The "Helwyr's continued attacks cause you to lose even more blood!" message ... can now be filtered" | auth "Helwyr bleed: first stack ..., further stacks the filterable ..." (game message type 109) |
| - | overhead text | rake "You will bleed!"; howl "Aroo!" (invented) | rake "YOU. WILL. BLEED!"; howl silent | S: Message "YOU. WILL. BLEED!"; no line quoted for the howl | auth "Helwyr overhead text" |
| L12 | alphas after Helwyr's death | removed with him | keep fighting 5 ticks, then die (no loot: TASKS_ONLY) | S Cywir alphas: "persisting for around 3 seconds before doing so" | auth "Cywir alphas persist ~3 s" |
| L13 | HM mushroom barrage | rotation slot 15 (skipped autos bring it earlier, nature never first); he stands still | timed 12 ticks after the alphas step (APX); no autos while it runs but he chases; if the autos were skipped the aid of nature comes first; nature follows it | S Hard mode: "Helwyr will not perform any auto-attacks for the entire duration of this mechanic, although he will still try to chase the player"; "Helwyr may perform an aid of nature attack before the mushroom barrage starts if too many auto-attacks are skipped" | auth two HM barrage scenarios |
| L2-L4, L6, L8, L10, L11 | claw 1,224/1,296 reach 2, gas 250/450 typeless per tick, rake cone 3,000, bleed 50/100 per stack every 2 ticks (cap 5, 27 s), thrash 1,800/3,600, 2 alphas per howl (cap 4; HM rake after 2 sets), alpha 792/864 and 3,000/5,000 LP | hard-coded | cited rows | S, Helwyr/Cywir Alpha infoboxes, Bleeding (37004884) | JUnit helwyrRowsCarryTheWikiNumbers; Native950BHeartAcceptance |

## Twin Furies
| # | item | before | after | evidence | test |
|---|---|---|---|---|---|
| T2 | what reaches the shared pool | only poison bypassed it | only typed damage (melee / ranged / magic incl. necromancy's magic look) reduces the shared pool; typeless and poison only the struck sister's own pool | Avaryss trivia (37185261): "poison hitsplats and typeless damage do not damage the shared health pool of Avaryss and Nymora, but still deplete their individual health pool" | auth "typeless damage depletes only the struck sister's own pool"; JUnit onlyTypedDamageReachesTheFuriesSharedPool |
| T6 | HM Surge prayer disable | 5 ticks, all prayers | 8 ticks (4.8 s), protection prayers/curses only, debuff 37423 | PPD table "Avaryss' Surge / 4.8 seconds" (S says "for 3 seconds"; the status page's dedicated duration column was taken) | auth "Hard-mode Surge: a hit disables protection prayers for 4.8 s" |
| T7 | HM Surge reflect | missing | while she surges, a player's basic/ability damage on Avaryss reflects 50 % back (APX fraction) as soft typeless | S Hard mode: "If you damage Avaryss while she is performing the attack, she will also reflect part of the damage back onto you." | auth "damaging Avaryss during it reflects part of the damage back" (encrypted Attack swing) |
| T8 | Rain Death | Nymora untargetable from tick 0; fixed 1,000 | attackable until take-off (+2), unattackable until she drops (+21); 0-1,000 ranged every 3 ticks | S: "After a few seconds she will fly up and become unattackable"; "up to 1,000 every three ticks" | auth "Rain Death: Nymora stays attackable ... until she flies up" |
| T9 | Burn Phase | ring 2,500 every tick; bolts fixed 350; ring and explosion back to back (+30) | ring 2,500 (HM 5,000) every 3 ticks on ticks 2-29 (APX cadence); bolts 0-350 (HM 700) per tick inside; explosion 4,500 (HM 9,000) soft typeless on tick 34 inside the ring, landing with the blast; 2x damage taken while channelling | S: "dealing up to 2,500 damage every few ticks"; "up to 350 damage per tick while charging"; "A few seconds prior to the bomb detonating, the ring of fire around the edges of the arena will disappear; the radius affected by the bomb detonation is the area that was previously not covered by the fire"; "eat up to sufficient health to tank the 4,500 damage" | auth "Burn Phase: the ring hits every few ticks ... explosion follows" |
| T10 | the orange bar | none | headbar 5 over both sisters, depleting tick by tick until the explosion - INFERRED | S: "When the orange bars above the Furies' heads are completely depleted the bomb will detonate"; guide 35456; config 2/72/5 (fill sprite 11515 orange over 11514) = the 910 ChannelledBomb HitBarTimer type 5 | auth Burn Phase scenario (headbar 5 on the wire, fill decreasing) |
| - | Burn Phase lines | speakers swapped (Avaryss said "Come to me, my sister!") | Avaryss "Burn, burn, BURN", Nymora "Come to me, my sister!" | S: "Avaryss and Nymora will fly to the centre of the room, saying Burn, burn, BURN and Come to me, my sister!" | auth "Burn Phase lines" |
| T11 | HM Lava Bomb | every bounce landed on a player's tile | first landing on a player, then random arena tiles; 6 bounces, second bomb after 3 of the first's bounce cycles (timing was already right) | S Hard mode: "The Lava Bomb randomly bounces all over the arena"; "Halfway through the first Lava Bomb, a second one will appear." | auth "Hard-mode Lava Bomb ... randomly bounces" |
| T12 | HM Blue Lava Bomb | homed in after EVERY unreflected bounce (up to 3 x 6,500) and kept bouncing after a reflect | a player in its 5x5 when it lands reflects it onto both Furies (6,000-6,500 magic each) and it is gone; unreflected after its 3rd bounce it homes in once (6,000-6,500 hard typeless) | S Hard mode: "If the player is hit by it before it has bounced three times then it will reflect onto both Furies, dealing 6,000-6,500 magic damage to each of them. If the player does not reflect the Blue Bomb in time, then it will home in on the player" | auth two Blue Lava Bomb scenarios |
| T1, T3-T5 | pools 200k/300k, autos 816/864 every 3 ticks, rotation Surge / Rain / Burn, Surge 4 legs 2,000/4,000 | hard-coded | cited rows | S, Avaryss/Nymora infoboxes | JUnit twinFuriesRowsCarryTheWikiNumbers; Native950BHeartAcceptance |

## Rewards (verified, unchanged)
Scripted comparison of the three drops.tsv against the wiki Drops sections (normal + hard): 144 rows match item, quantity
and rate (commons, Zarosian/Serenist/Zamorakian essence, pre-roll uniques, tertiaries, rare drop table); the 100% Dragon
bones / Bones rows are present (the checker's name-keyed duplicate warnings are artefacts). Seals (1-2, HM top 4 x3, only
while another faction is below maximum reputation, every contributor) and the sigil piece (top damager, also in practice)
are dropped by `Native950HeartLoot`; pets (Vindiddy/Rawrvek, Lilwyr, Ava/Nylessa) 1/2000 NM, 1/1000 HM, threshold 400 are
in pets.tsv. KC counts once per kill on 22460/22463, 22438/28182, the Furies encounter (Native950BossRewardsAcceptance PASS).
Not dropped (see "What still differs"): POH furniture plans (wiki rarity "Unknown"), Kili's unpowered necromantic seals.

## APPROXIMATED rows (56; the wiki publishes no number - every one is flagged in attacks.tsv)
| APX id | rows | value | why |
|---|---|---|---|
| APX-vindicta-gorvek-hurricane | Hurricane (hard) | 0-3,000 / 0-4,500 | no Hurricane number; her melee max |
| APX-vindicta-gorvek-firewall | Fire wall (hard) | 900-1,000 / 1,350-1,500 | "up to 1000", "around 1,500 ... compared to 900" |
| APX-vindicta-gorvek-spines | Gorvek spines (hard) | 0-1,500 / 0-2,000 | "Its damage increases each rotation" - the ramp is unpublished; infobox caps kept |
| APX-vindicta-gorvek-opener | openerAutos | 2 | first fire wall "around 23 seconds" in |
| APX-vindicta-gorvek-wall-life / -wall-grace / -wall-line | fireWallTicks, fireWallGraceTicks, fireWallReach | 50 / 1 / 45 | wall life, "shortly", line length unpublished |
| APX-vindicta-gorvek-transition | mountTicks, swoopTicks, fallTicks | 4 / 2 / 4 | call/mount/fall durations (sequence lengths) |
| APX-vindicta-gorvek-fly | flyTeleportTicks, flyLandTicks, flyBreathTicks, flyRecoverTicks | 2 / 4 / 5 / 10 | fly-away timings |
| APX-vindicta-gorvek-p3-fly | p3BreathTicks, p3LandTicks | 2 / 3 | HM flight timings |
| APX-helwyr-gas | Mushroom gas (hard) | 250 / 450 per tick (fixed) | "up to 250", "~450 per tick" |
| APX-helwyr-skip, -nature-flight, -gas-life, -rend-cone | autoSkipTicks, natureFlightTicks, gasLifeTicks, rendReach | 1 / 2 / 97 / 2 | unpublished timings / cone size |
| APX-helwyr-thrash-hits | thrashHits, thrashRecoverTicks | 5 / 12 | hit count unpublished (bleed cap 5) |
| APX-helwyr-barrage-timing / -barrage-area | barrageDelayTicks, barrageWaveTicks, barrageTicks, barrageRadius | 12 / 3 / 18 / 1 | barrage timing and blast size |
| APX-twin-furies-surge | Avaryss' surge (hard), surgeLegTicks, surgeHoldTicks | 0-2,000 / 0-4,000 ("roughly twice"), 4, 19 | leg timing unpublished |
| APX-twin-furies-surge-reflect | surgeReflectPercent | 50 % | "part of the damage" |
| APX-twin-furies-rain | Rain Death, rainTakeoffTicks, rainFirstWaveTicks, rainWaves, rainLandTicks | 0-1,000, 2, 5, 6, 21 | "a few seconds", wave count |
| APX-twin-furies-ring / -bolt / -explosion | Burning ring, Burning firebolt, Burn phase explosion (hard) | 2,500/5,000 fixed every 3 ticks; 0-350/700; 4,500/9,000 fixed | typeless hazards keep the published amount (the page treats the explosion as a fixed "4,500 damage" to tank); typed bolts roll to their max |
| APX-twin-furies-burn | burnRingStartTicks, burnRingEndTicks, burnExplosionTicks | 2 / 29 / 34 | "a few seconds prior" |
| APX-twin-furies-rotation | firstSpecialTicks, afterSurge/Rain/BurnTicks | 25 / 55 / 47 / 65 | "several auto-attacks" between specials |
| APX-twin-furies-ranged-reach | nymoraReach | 7 | blade range unpublished |
| APX-twin-furies-lava | lavaBounceTicks | 6 | 3-tick flight + 3-tick rest per bounce |

## LIMIT rows (cannot be shown faithfully here)
- NPC force movement: leaps and charges (Avaryss' Surge legs, both Burn Phase leaps, Helwyr's pounce, Gorvek's flights)
  are framework teleports hidden for the re-add tick; the 950 Surge land/turn sequence 28503 stays UNBOUND because its tick
  is that hidden tick.
- Voice-over: none of the three has a voice line with evidence (overhead text only, all quoted lines implemented).
- Bind message: the framework bind (Entity.addFreezeDelay) prints "You have been frozen."; no RS3 source for the bind text
  was found (framework-owned).
- Reflect hitsplat: Avaryss' HM reflect lands as a soft typeless hit (the boss facade has no NPC-to-player reflect splat).
- Kill-count message: generic framework text "Your <name> kill count is: N." (`MESSAGE_VERIFIED=false`); no wiki quote.

## Shared / framework insertions (all additive, marked `// BOSSAUTH heart:`; no FRAMEWORK CHANGE)
1. `Native950Session.java` (one line, the regional music lookup): `Native950Pof.seasonalMusic(player, Native950HeartMusic.track(player,
   musicCatalog.lookup(region)))` - the same wrapping the POF seasonal override already uses. `Native950HeartMusic.track`
   returns the lookup unchanged unless the player stands inside a V&G / Helwyr / Twin Furies boss instance. (A first
   version added the three squares to `Region.getMusicNames`; the JUnit gate showed it moved the regional census pinned by
   `Native950RegionMusicCatalogTest` (315 -> 318 declared squares) and it played the tracks in the antechambers too, so
   Region.java is back to master byte for byte.)
2. `Native950BossPresentation.java`: the `JINGLE` kind's pin key (`jingle.<id>`, as the level-up jingles are pinned) and
   `static int jingle(Native950BossBattle,int)` - allow-listed per boss (a boss without a JINGLE row is refused), played
   through `Native950PacketDispatcher.sendNative950Jingle` (MUSIC_JINGLE). Only vindicta-gorvek has a JINGLE row.
3. Owned family files: `Native950BHeartGeneral` (timer max read from each identity file; `verifyCacheBindings` loads the
   cited attacks.tsv and the three tracks at startup for my three keys only), `Native950BHeartVisuals` (JINGLE and BAR roles
   + preview cases), `Native950BHeartGeneralData` and `Native950HeartMusic` (new). Gregorovic (guest) behaves exactly as on
   master.

## Tests
- Added `Native950BHeartAuthenticityAcceptance` (31 scenario lines, 127 checks; real encrypted client input, real ticks,
  pinned RNG, wire decoding): PASS on the branch; master FAILS all 30 mechanic scenarios by name (negative control above).
- Added `tests/modern947/Native950BHeartAuthenticityTest` (8 tests: cited rows x3, spawn-speed ticks, pool rule, display
  names, >= 30 flagged approximations, kill jingle row): PASS in the JUnit gate.
- Changed `Native950BHeartAcceptance` (PASS 134) only where it pinned inauthentic behaviour: (1) "hard mushroom barrage
  suspends autos" checked `held` (Helwyr frozen) - now `barrageUntil` with no hold, because he "will still try to chase";
  (2) Rain Death checked Nymora untargetable at tick 0 - now attackable at 0, unattackable from +2, attackable again at +21;
  (3) the kill loop clears `surgeUntil` as it already cleared `heldA/heldN`, because the authentic HM Surge reflect would
  otherwise hit the test player.
- Unchanged and passing: `Native950RegionMusicCatalogTest` (its regional census 315/307/241 is untouched now that
  Region.java equals master; the first JUnit gate run caught the Region version: 7 failures, the 6 known + this census).
- Changed `Native950BHeartVisualsAcceptance` (PASS 195): the HM barrage scenario arms the new timer instead of rotation
  slot 15 and checks he keeps chasing; the Burn Phase loop runs 40 ticks instead of 34 because the explosion moved from +30
  to +34 (the ring now ends before it).

## What still differs from the wiki, and why
- The 56 APPROXIMATED numbers above (no published value).
- POH furniture plans (Zaros/Seren/Zamorak rug and altar, wiki "rarity=Unknown", added 13 July 2026): not dropped -
  every rate would be invented, no boss in the tree drops furniture plans yet, and they trade for millions (GE guide);
  needs one cross-boss decision (REQUEST below).
- Unpowered necromantic seals: drop only during Kili's Knowledge VII, whose task system is not native here.
- Wiki contradictions resolved by the stronger/more specific source: Gorvek infobox LP 150,000 vs four text statements of
  300,000 (text); Helwyr HM rake infobox 6,000 vs 6,000-7,000 on two pages (text); Surge disable "3 seconds" (Strategies)
  vs "4.8 seconds" (the status page's duration table) - 4.8 s; guide 35462 "any attack Helwyr strikes with will cause bleed
  damage" (Rend) vs Strategies "It does not add any bleed stacks" (wiki).
- The LIMIT rows above.

## Live-check list (for the user)
Commands: `;;nxt boss vindicta-gorvek tp|status|kc|reset`, `;;nxt boss helwyr tp|status|kc|reset`,
`;;nxt boss twin-furies tp|status|kc|reset`; visual roles: `;;nxt boss <key>fx list` and `;;nxt boss <key>fx <role>`.
New INFERRED presentation ids from this pass (please confirm live):
- `;;nxt boss vindicta-gorvekfx kill.jingle` - jingle 21488 ("Vindicta and Gorvek are slain.").
- `;;nxt boss twin-furiesfx burn.bar` - headbar 5 (should be the orange bar over the sisters' heads).
INFERRED roles inherited from the 28 Sep AV pass (av-gwd2), unchanged: vindicta-gorvek 23 (v.spawn, v.melee, v.block,
v.ranged, v.hurricane, v.hurricaneGfx, v.firewall, v.gorvekFlyby, m.mount, m.melee, m.block, m.ranged, spine.projectile,
spine.impact, spine.splash, fire.tile, m.takeoff, m.takeoffGfx, m.land, m.landGfx, m.death, m.fall, g.melee), helwyr 19
(h.spawn, h.spawnGfx, h.spawnGfx2, h.claw, h.block, h.death, h.nature, h.natureLaunch, h.natureOrb, h.natureImpact, h.gas,
h.gasEnd, mushroom.swell, h.barrageBurst, h.pounce, a.spawn, a.bite, a.block, a.death), twin-furies 26 (a.spawn, n.spawn,
a.melee, n.ranged, n.blade, a.block, a.death, n.block, n.death, a.surgeLeap, a.surgeJump, a.surgeEnd, n.leap, n.takeoff,
n.land, a.leap, n.burn, n.burnGfx, burn.ring, burn.bolt, n.explode, lava.red, lava.blue, lava.marker, lava.impact,
player.knockback) - each previewable with `;;nxt boss <key>fx <role>`.
What to watch in a live fight:
- Music: the antechamber stays as before; stepping into the instance plays and unlocks the general's track; V&G's death
  plays the short jingle, then the track resumes.
- Respawn: pick Fastest in the 1591 window - the boss returns ~27 s after the kill (Fast ~50 s, Standard ~72 s).
- V&G: Hurricane every 5 ticks; one fire hit per tick even where walls cross, no damage at a wall's first/last tick; P2
  touch-down attackable at once; HM P3 Gorvek breathes at you, then lands in the centre while his old spot stays hittable.
- Helwyr: one 2.4 s bind per 4.2 s in gas; "YOU. WILL. BLEED!"; HM rake turns off only your protection prayer (Soul
  Split / other prayers stay on) for 4.8 s; alphas outlive him ~3 s; HM barrage - he keeps chasing you.
- Furies: typeless damage (e.g. reflect) does not lower the boss bar; Nymora attackable for ~1 s before flying; Burn Phase
  ring every 3 ticks, orange bars deplete, explosion ~3 s after the ring vanishes; HM Surge reflects your hits, disables
  protection prayers 4.8 s; lava bombs bounce randomly; blue bomb ends when reflected.

## REQUESTS (also in status/heart.md)
- telos: set `resources/native950/bosses/gregorovic/identity.properties` timerMaxPlayers=1 (wiki Instance: 1 for all four
  generals) - the family spec now follows that file, so nothing else is needed; Gregorovic's music can be one marked
  `// BOSSAUTH telos:` line in `Native950HeartMusic.trackId` ("gregorovic" -> his track id); tell me if his rotation changes affect the Gregorovic scenarios in
  `Native950BHeartVisualsAcceptance`.
- coordinator: one policy for POH furniture plans dropped by bosses (wiki rarity "Unknown").

## Summary
1. V&G, Helwyr and the Twin Furies now follow the current RS3 wiki: 27 audit items fixed incl. hard mode (fire walls, P2/P3 flights, gas bind, HM rake/barrage, Furies pool rule, Surge reflect, Rain/Burn/lava/blue bombs).
2. Every number is a cited attacks.tsv row (page/section/revid/quote); 56 unpublished values are flagged APPROXIMATED; spawn-speed respawn, timer max 1, arena music, V&G kill jingle and the Burn Phase bar added.
3. Protection-only prayer disable (PPD) via a Heart-local helper; only two marked shared insertions (Session music lookup hook, JINGLE facade); Gregorovic unchanged.
4. Gates: full compile OK, JUnit 3,734 run with only the 6 baseline failures, all Heart + framework acceptances PASS (Seam known first error), EOL 0; new acceptance PASS 127 checks, master fails all 30 mechanic scenarios.
5. Report: temp/bossauth/status/heart-report.md (LIMITs: NPC force movement, no VO evidence, framework bind/KC texts; furniture plans need a rate decision).
