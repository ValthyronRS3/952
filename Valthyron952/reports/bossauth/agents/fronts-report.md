# BOSSAUTH fronts - final report (Kerapac, the bound / Arch-Glacor / Kalphite King)

Branch `b/fronts` (worktree `temp/bossauth/wt/fronts`, base master cc911e5, head 684c833, 10 commits, 34 files).
Audit (work list): `status/fronts-audit.md`. Evidence and tools: `status/fronts-work/` (voice-id tables from the wiki File
pages, struct/enum/varbit/loc dumps and probes, the negative-control runner `neg.sh`, the CS2 switch-table readings quoted
below). Every wiki revision cited was current on 4 Oct 2026.

## 1. Summary

| boss | what changed (all on the wire, tested) | new acceptance | negative control on master |
|---|---|---|---|
| Kalphite King | one form change per anti-safespot episode (was a new form every tick); invented Dig chat removed; "King of the Desert" in the chamber; Beetlejuice names the defensive effects / Disruption shield it removes; hard clue, elite/master roll and effigy tertiaries | `Native950BKalphiteKingAuthenticityAcceptance` 23 checks PASS | 9 of 23 FAILED (music, 2x form flicker, Dig chat, 2x Beetlejuice lines, 3 tertiaries) |
| Kerapac, the bound | every spoken line plays its in-game voice take (18 ids); chat in the transcript colours; "IT'S" (sic); "The Cursed Warrior" in the colosseum; Warp Time's own buff entry | `Native950BKerapacAuthenticityAcceptance` 31 checks PASS | 19 of 31 FAILED (every audio/chat/buff check; the mechanics checks pass) |
| Arch-Glacor | the retail lobby: setup panel 865 + its varbits, the six channellers (per-viewer multi-NPC forms, "Toggle mechanic"/"Toggle hardmode"), Enter opens the 1591 window on struct 37267 (41050 in hard mode; 45594 was a boss-portal struct), "Use last custom enrage", the Frozen Chest (cache multiloc 121366); the channellers' transcript lines + 257 voice takes instead of invented chat; "focuses its attacks" and the red barrier line; cores cut 98 % by the live barrier; Hoary Chill every 0.6 s with its icon; Freezing Blood (stacks, icon, 10-stack stun); boss bar "Normal"/"Enrage: n%"; arm-swing autos; "Arch-Nemesis" in the arena, "The Glacor Front" in the lobby; rewards (one drop at 0-1 mechanics, charms, noted 0-1 gems/salvage, Hydrix bolt tips, sealed master clue); transcript kill-count and unlock lines | `Native950BArchGlacorAuthenticityAcceptance` 58 checks PASS | 46 of 58 FAILED |

Gates on the final head (section 8): `q_compile_full fronts` OK; JUnit 3,726 run / 6 failures = exactly the baseline six;
every acceptance of the three bosses PASS; BossData / BossRoster / BossRewards / BossWorld / BossInstanceWindow PASS; BossSeam
keeps its known first error; `q_check_eol fronts` 0 rewritten; tree clean, everything committed.

## 2. Kalphite King (`kalphite-king`)

| item | before | after | evidence | test |
|---|---|---|---|---|
| Unable to attack > 10 s | `changeForm` on EVERY unreachable tick (forms flickered 16698 -> 16697 -> 16699 ...) while healing | ONE form change when the episode starts, heals every tick until he attacks or is attacked | Kalphite King/Strategies 37165415, Overview: "If the Kalphite King is unable to attack his target for more than 10 seconds, he will immediately change his combat form and rapidly heal for 26,000 health until he attacks or is attacked." | KKAuth 11-13 |
| Dig warning | chat "The Kalphite King's horn appears beneath you!" (not on the wiki) | no chat; the warning is the spike (LIMIT: effect id unproven) | Strategies "Dig": "the spike on his back will appear near his target's location as a warning indicator" | KKAuth 14 |
| Music | silence (region 11803 had no row) | "King of the Desert" (enum 1345 track 1140 -> enum 1351 archive 27872) | List of boss music 36998475: "Kalphite King - King of the Desert"; King of the Desert 36751374 | KKAuth 5-6 (MUSIC frame 27872) |
| Beetlejuice messages | only the immobilised line | + "The king's attack has removed your [ability] effect!" per active defensive effect (book-3 rows and Anticipation) and "The king's attack has removed your Disruption shield!" (the shield is removed) | Defensive ability reset 36991207, Kalphite King row | KKAuth 15-18 (encrypted Freedom cast) |
| Tertiaries | no clue scrolls, no effigy | Sealed clue scroll (hard) 42008 10/1280; elite roll 1/128, 1 % of it Sealed clue scroll (master) 42010, else elite 42009; Starved ancient effigy 18778 at 1/180 (reduced per owned effigy) | Kalphite King 37156424 Tertiary "rarity=10/1280"; elite note "There is a 1/128 chance to roll for an elite clue scroll. If successful, there's a 1% chance it'll be upgraded to a sealed clue scroll (master)"; DropsLineEffigy level=2500 + Template:DropsLineEffigy 37167588 (floor(45000000/500^2) = 180) | KKAuth 19-22 (pinned-RNG kill) |

Verified unchanged (AUTHENTIC): the three rotations and stun-skip rules, thresholds 195,000/65,000 with 5/10 marauders, 25 %
prayer, 500 reflect cap, 75 % over 5,000, Beetlejuice 32,000 / 7.8 s / 6 s reset, Charge 4,500 / Wall impale 5,500 / Dig 5,000,
Immortality (20 %, < 30,000, 30 s, once, 35,000), auras, main/drygore/head/perfect chitin/RDT/charms(20)/pet (1/2000, 400).

## 3. Kerapac, the bound (`kerapac`)

| item | before | after | evidence | test |
|---|---|---|---|---|
| Voice-overs | none | the in-game take of every line, VORBIS_SPEECH_SOUND on the tick he says it: start 50460, Shatter 50455, slams 50438 / 50486 (matching the chosen line), Lightning 50476, phase 2 50461 then 50468, phase 3 50440, normal phase 4 50449, hard phase 4 50457, Devotion 50491, end 50463, kills 50456 / 50465+50466 / 50472 / 50493+50494 | Transcript:Nodon Front 36867275 "Kerapac battle" (the take that plays; the others marked cache-only); each wiki File page names its id `{{Voice license|Kerapac|id=N}}` (File page revids in presentation.tsv, evidence c); archives present in cache index 14 | KerapacAuth 7, 10, 12, 13, 15, 17, 22, 25, 27, 29 |
| Chat lines | "Kerapac: text" (plain) | `<col=dec510>Kerapac:</col> <col=99ff99>text</col>`; `<col=ffd700>` "Kerapac overcharging the needle..." / "Use Warp Time..."; `<col=00ff00>` "Kerapac becomes enraged!"; `<col=ff0000>` stun / anti-stun lines | the transcript's own colours (#DEC510 speaker, #99FF99 line, #FFD700, #00FF00, #FF0000) | KerapacAuth 8, 11, 14, 18, 26 |
| Phase 3 line | "ALL. ITS. POWER." | "ALL. IT'S. POWER." | Transcript:Nodon Front: "I... can... contain... ALL. {{Sic\|IT'S}}. POWER." | KerapacAuth 23 |
| Music | silence | "The Cursed Warrior" (track 1545 -> archive 78574) in map square 1282 | List of boss music: "Kerapac, the bound - The Cursed Warrior"; The Cursed Warrior 36911912 | KerapacAuth 5 |
| Warp Time buff | none | struct 45399 on the buff bar with its 10-second countdown while a snapshot is armed (cleared on restore / early recall) | cache struct 45399 p2794 "Warp Time: Takes a snapshot of your life points, ability cooldowns, adrenaline, prayer points and location...", p8112 = 1 | KerapacAuth 19-21 |

Text kept: "Witness the power of the Staff." (Transcript:Nodon Front with its audio; the older Transcript:Kerapac, the bound 35936097
says "raw power"). Verified unchanged: LP/phases/Fury maths, rotation, Shatter/Slam/Lightning rules, echoes, hard mode, three-pile
rewards (every common/unique/tertiary row matches the wiki tables). Verified: "Players no longer receive damage from Kerapac,
the bound after he has been defeated" (UH 10 Feb 2025) - new attacks are gated on `complete`, his pending hits are cancelled by
the framework on defeat (`Native950BossCombat.npcDied` -> `Native950BossDamage.cancelOnSourceDeath`; his rows have no
landsAfterDeath) and `died()` clears his hazards.

## 4. Arch-Glacor (`arch-glacor`)

| item | before | after | evidence | test |
|---|---|---|---|---|
| Mechanic selection | chat menus ("Start solo encounter / Start group encounter / Configure mechanics / Hard mode") | the cache's setup panel, interface 865 "Arch-Glacor Setup", in the HUD Overlays slot (enum 7716 key 1005 -> struct 21302, wrapper 1477:637, host 1477:639; the panel's own frame names key 1005) while in the lobby; icons 8-12 / boxes 1-5 toggle a mechanic, box 22 hard mode | Arch-Glacor 37193665 Mechanics: "Mechanics can be toggled either from the user interface or by speaking to the mage"; Strategies 37180168: "click the buttons on the overhead panel"; CS2 16051 (onVarpTransmit varps 10171/10173) | AGAuth 4-7, 19 |
| Panel varbits | none | 50129 Flurry, 50132 Pillars of Ice, 50128 Exposed Core, 50130 Frost Cannon, 50131 Glacyte Minions (1 = on), 50136 hard mode unlocked, 50127 hard mode on, 50143 active count, 50178 enrage (hard mode on) | CS2 16051 reads exactly these | AGAuth 5-7, 51 |
| Channellers | not in the world; a dead op-1 toggle for some ids | both cache forms of each multi-NPC (28262 Ariane, 28256 Arianwyn, 28265 Akthanakos, 28259 Charos, 28253 Enakhra, 28250 Azzanadra; transformTo by those varbits) at the wiki map pins, one form drawn per viewer; op 3 "Toggle mechanic" / "Toggle hardmode" | cache NPC defs 28250-28267; wiki Bucket coordinates (Ariane 1756,1107 ... Azzanadra 1758,1112) | AGAuth 2-3, 8-11, 51 |
| Enter | chat menu; spec struct 45594 | the 1591 window on struct 37267 "Arch-Glacor", or 41050 "Arch-Glacor (HM)" while hard mode is on; hard mode's Start asks the enrage | cache instance structs 37267 / 41050 (p3815 names); 45594 = p1266 "Arch-Glacor", p1273 "The Arch-Glacor looms to the south of Senntisten." (a boss-portal entry); "Game Jam QoL, Simpler Enrage Scaling & More!" 37026657: "Players can now start at any enrage level they choose" | AGAuth 16-17, 52-54 |
| Portal option 4 | unhandled | "Use last custom enrage" starts hard mode at the enrage last chosen | Aqueduct Portal 37117570 options "Enter, Join instance, Rejoin last instance, Use last custom enrage" (cache 121338 agrees) | AGAuth 15, 57 |
| Frozen Chest | not clickable (the module listed 121367/121368, which no map square places) | the map's own multiloc 121366 at 1750,1113 (type 11 rot 3) on varbit 50180 - the varbit that already turns the arena exit into "Claim reward": 0 draws 121368 (closed), 1 draws 121367 (open); registered as a lair multiloc, "Claim loot" on the drawn child opens the Frozen Vault (863) | Frozen Chest 37118705 (map x:1750,y:1113, ids 121367/121368: "interact with the chest to collect drops or continue the challenge"); cache: loc 121366 transforms [121368,121367,121368,121367,121368], the two children differ only in model 68884 / 70769 = the models of "Locked chest" 117324 / "Opened chest" 117325; LOC pins 16.474.22-24 | AGAuth 12-14 |
| Mechanic lines | invented: "Arch-Glacor: Flurry!" (and per mechanic), "Creeping ice closes in. Move away from the ice!", "The Arch-Glacor gathers blue magic." / "draws back its arm" / "prepares a ranged ice shard" on every Flurry attack | one transcript line per event (creeping ice, Flurry, Pillars, Exposed Core, Frost Cannon + follow-up, Glacyte Minions, barrier hits, last glacyte, arm broken, beam/ice hits, hits >= 10,000, defeat) with the speaker in the transcript colour (Ariane #009900, Azzanadra #CC3399) and one of that line's voice takes; "The Arch-Glacor focuses its attacks." after the Flurry call; `<col=ae0000>`"The Arch-Glacor is immune to all damage while there are glacytes nearby." | Transcript:Glacor Front 36659878 section "Arch-Glacor" (110 lines -> `voices.tsv`); 1 Nov 2021 update "Voice lines from the Mages have been added to the Arch-Glacor boss fight"; 257 voice ids from the File pages' `{{Voice license}}` (SOUND rows, evidence c) | AGAuth 23-28, 30, 36, 38, 41, 44 |
| Unstable cores | bypassed the minion barrier (1,240-1,249 LP while glacytes lived) | still work through the exposed-core immunity, but the live barrier takes 98 % (~25 LP) | Strategies 37180168: "Unstable glacyte cores clicked before all minions are killed ... will reduce damage dealt to the Arch-Glacor to around 50 each"; UH 11 Oct 2021 98 % shield | AGAuth 35 |
| Hoary Chill | a stack and a hit every 2 ticks | every 0.6 s; its icon (struct 41057) while the core is out, gone 2.4 s after an arm breaks | Hoary Chill 36254704: "1 stack is applied alongside some magic damage every 0.6 seconds"; "Last until 2.4 seconds after you destroy one of the Icy Arms" | AGAuth 39-42 |
| Freezing Blood | absent | every successful glacyte attack +1 stack (at most one a tick) on varbit 50198 with the struct 45584 icon; at 10 all removed and a 3 s stun + bind; cleared with the last glacyte | Freezing Blood 36991175; CS2 11077 (buff stack switch) case 45584 -> varbit 50198 | AGAuth 31-33, 37 |
| Boss bar | mode 1 always = "Enrage: 0%" in every normal fight | 0 "Normal" in normal mode; 1 + varbit 50177 = enrage in hard mode | CS2 17553 switch on struct 45585: varp 10950 = 0 -> "Normal", 1 -> "Enrage: " + varbit 50177 + "%" | AGAuth 21, 55 |
| Auto attack | no sequence on normal autos; 34273 for every Flurry attack | an arm swing per style: magic 34272/34273, ranged 34274/34275, melee 34276/34277 (INFERRED) | Strategies: "swings either of its arms up and launches a magical attack"; the Beasts guide names 34273 Flurry; the pairs share frame sounds on skeleton 5145 (render 4560) | AGAuth 22 (NPC_INFO) |
| Music | silence | arena "Arch-Nemesis" (archive 78735, through the instance spec), lobby "The Glacor Front" (archive 78640, region 6929) | List of boss music: "Arch-Glacor - Arch-Nemesis"; Arch-Nemesis 36833527; The Glacor Front (music track) 36833531 | AGAuth 18, 56 |
| Drops per kill (0-1 mechanics) | three piles | one drop (to the top damager) | Arch-Glacor update history 14 July 2025: "only give 1 drop per kill instead of 3" | AGAuth 48-49 |
| Charms | none (the allocator dropped on the ground, so the kit's charm stack never applied) | one stack per drop: 1 at 0-1 mechanics, 3-9 at 2+ (rates from charms.properties) | 14 July 2025: "Drops 1 charm in 0 and 1 mechanic fights. Drops 3-9 charms in 2+ mechanic fights." | AGAuth 47 |
| 0-1 mechanic gems/salvage | unnoted | noted (1624, 1622, 47263, 47215) | hotfix 14 July 2025: "Sapphires, emeralds, and the salvage ... on zero to one mechanics are now noted." | data (loot.tsv) |
| Rare row | 9194 = Onyx bolt tips x100 | 31867 Hydrix bolt tips x100 | main page rare row "Hydrix bolt tips quantity=100" | AGAuth 50 |
| Master clue upgrade | 41791 (an unsealed "Clue scroll (master)") | 42010 Sealed clue scroll (master) | "There's a 1% chance an elite clue scroll will be upgraded to a master clue scroll" (sealed = the drop form) | code |
| Kill-count / unlock lines | "Your Arch-Glacor kill count is: N."; no unlock line | "You have killed N Arch-Glacor in normal mode."; `<col=00ff00>`"Killing the Arch-flacor without the help of any of the channellers has unlocked hard mode." (the transcript's spelling) | Transcript:Glacor Front "Upon defeating the Arch-Glacor" | AGAuth 45-46 |

The death-related mage lines ("No, you cannot die!", "Pulling you out.", "Teleporting... now!", ...) sit under the transcript's
"Uncategorised or unused voice lines", so no trigger is invented for them.

## 5. APPROXIMATED, INFERRED and LIMIT rows

APPROXIMATED (unpublished numbers or rules; flagged in data/comments):
- Kalphite King (unchanged unless noted): anti-safespot heal cadence (26,000 per tick); form change at rotation end 1/5; auras
  1/7, 8 ticks; per-ability damage ranges, Shove 1,000 + 2-tile push; bleed values; Binding Shot bind 12; Incendiary delay 5;
  Charge 5-tick wind-up / 8 tiles; Dig 8 + 3 ticks; Beetlejuice reach 7; marauder spawn 3 ticks, poison 27/17 linear, antipoison
  erosion; Barricade/Rejuvenate 1/7 and 26,000; Immortality interpretation (LIMITATIONS.md).
- Kerapac (unchanged): the `APX-kerapac-*` rows (auto flight, Shatter, rift, slam, root, lightning, transition, tear cadence,
  unsynced, clone shots, drain, entrance, re-arm), arena tiles, clone profile, reroll-token id. New: the chat colours are `<col>`
  tags on game messages (the transcript's colours; the client's NPC-chat channel is not used).
- Arch-Glacor: normal glacyte LP 1,250..2,500 by mechanics; Frost Cannon 7,000..16,000-21,000; Pillars 1,000-1,500 hard typeless;
  Hoary Chill damage 100 x stacks^2 (cap 30,000); creeping-ice bands and timing; Flurry cadence 4 ticks, 0-1,368; 28-tick special
  spacing; which channeller speaks (uniform over the transcript's lines, one per event) and the rate limits (barrier message once
  per 5 ticks per player, beam/ice line once per mechanic); the critical-line threshold 10,000 (the transcript's own {{fact}});
  the lobby rectangle 1744-1775 x 1096-1119; varbit 50178 = the current enrage while hard mode is on; "Use last custom enrage"
  starts directly (no window, no prompt); the hard-mode enrage is asked in the chatbox (the April 2026 chooser interface is not
  identified in the cache); charm quantity 3-9 uniform. Unsourced texts kept from the port: the safe-death line "Azzanadra
  teleports you to safety." (the wiki only says he teleports the player out), "The Frozen Vault is empty.", the hard-mode exit
  refusal.
INFERRED (cache evidence, no naming source): the Arch-Glacor arm-swing sequences 34272 and 34274-34277; the Frozen Chest's
open/closed reading of 121367/121368 (their models are the "Opened chest" / "Locked chest" models).

LIMIT (engine/client cannot, or no evidence):
- Shared: the extra action button (enum 7716 key 1045 -> struct 40143 "Extra Action Button", wrapper 1477:581 / host 1477:583):
  no interface names that slot (only 1477's own components reference key 1045; no interface or struct uses the Warp Time icon or
  an "extra action" op) -> Warp Time has no in-game trigger (REQUEST: Raksha, Solak, Zamorak, Zemouregal need it too).
- Kalphite King: the Dig spike's effect id (candidates 3741 model 82798, 3745 model 82790 - unproven); Keris / desert-amulet and
  armour-spike soft-cap exceptions; the green tint.
- Kerapac: Kerapac's Fury on the target panel (struct 45400, displayedon = Target: no NPC-buff route; the target panel is a
  framework protocol item); Warp Time does not restore ability cooldowns; projectiles (auto, Shatter energy, echo shots)
  UNBOUND; the dive is a teleport (NPC force movement unverified); clone appearance / golden tint; cutscene; Elder Troves;
  pontifex ring.
- Arch-Glacor: Freezing Blood's +25 armour per stack (no positive player-armour hook in boss accuracy); Hoary Chill's stack number
  (struct 41057 is not in the CS2 11077 stack switch and has no p9486 variable); the channellers' "Talk to"; the lobby's ambient
  conversations; the hard-mode unlock pop-up; projectile / creeping-ice / cannon-beam / pillar visuals and the boss's retreat
  animation; "Completion Time:" (the boss kill timer is the gwd1 agent's framework item); per-player chest state is the varbit,
  so it can only be as current as Native950BArchGlacorHardRewards.refresh; Elder Troves, Lorehound, luck.

## 6. Tests

Added (each one encrypted session through the real router and real ticks; `-Dfronts.soft=true` lists every failing check):
- `Native950BKalphiteKingAuthenticityAcceptance` - 23 checks PASS. Negative control (compiled against out/base, run on master):
  9 of 23 FAILED - music 27872, both form-flicker checks, Dig chat, the Freedom and Disruption shield removal lines, the three
  tertiaries.
- `Native950BKerapacAuthenticityAcceptance` - 31 checks PASS. Negative control: 19 of 31 FAILED - every voice, chat-colour, IT'S,
  music and Warp Time buff check; the mechanics checks pass on master.
- `Native950BArchGlacorAuthenticityAcceptance` - 58 checks PASS. Negative control: 46 of 58 FAILED - channellers, panel + varbits,
  panel/NPC toggles, the Frozen Chest (not handled), the window structs (no window on master), portal op 4, music x2, the invented
  lines ("Arch-Glacor: Flurry!", repeated "gathers blue magic", "Creeping ice closes in"), the barrier message, Freezing Blood x4,
  a core dealing 1,240 LP through the barrier, Hoary every 2 ticks + icon, arm/defeat/KC/unlock lines, charms, three drops at
  0 mechanics, Onyx tips, hard mode toggle/window/prompt/enrage/op 4. (On master the window route does not exist; the test then
  builds the same instance directly so the fight checks still run.) Logs: out/fronts-neg-*.log, out/fronts-neg-ag-final.txt.

Changed (each pinned behaviour the wiki contradicts):
- `Native950BKerapacAcceptance`: three chat checks now expect the transcript colours.
- `Native950BArchGlacorAcceptance`, `Native950BArchGlacorHardAcceptance`: the 1188 chat-menu entry replaced by the setup panel,
  the channellers and the 1591 window (helpers `panel`, `enableAll`, `enterSolo`, `enterGroup`, `enterSoloAllMechanics`,
  `hardOn`, `window`); the stale-menu checks became stale-window checks.
- `Native950GlacyteCoreAcceptance` (shared, marked `// BOSSAUTH fronts:`): the entry uses `enterSoloAllMechanics`; the check
  "Encrypted remote core bypasses minion barrier at fixed1249LP" became "cut 98 % by the live minion barrier" (Strategies quote).
- `tests/modern947/Native950RegionMusicCatalogTest` (shared, marked): regional census 315/307/241 -> 318/310/244 (+3 rows).

## 7. Shared / framework insertions (all marked `// BOSSAUTH fronts:`; additive and opt-in)

1. `game/com/rs/game/Region.java` - `getMusicNames` cases 11803 "King of the Desert", 1282 "The Cursed Warrior", 6929 "The Glacor Front".
2. `Native950BossInstanceSpec` - optional `music(String)` (the arena's track by catalogue name) + getter; null keeps the source
   region's music.
3. `Native950RegionMusicCatalog` - `named(String)`: a track by its enum-1345 name.
4. `Native950Session` - `bossMusic(...)`: inside a boss instance whose spec names a track, that track; used by the music lambda.
   Why: the Arch-Glacor arena is region 6928 plane 1 and region 6928 plane 0 is open south Senntisten, so a Region row cannot
   scope "Arch-Nemesis" to the arena.
5. `Native950BuffBar.driveBoss` - a boss BUFF struct with NO param 8114 is driven in 8114's default category 0 (like the fixed
   EQUILIBRIUM/ASYLUM_SURGEON rows) and `verifyCacheBindings` accepts it; an explicit 8114 must still be > 0. Before, a boss row
   without 8114 could not load at all, so no existing boss changes behaviour (Freezing Blood 45584 needs it).
6. `Native950BossKillCount.message` - an identity may name its own kill-count line (`killMessage` / `killMessageHard`, one %d);
   every other boss keeps the generic line.
7. Tests: `Native950GlacyteCoreAcceptance`, `Native950RegionMusicCatalogTest` (section 6).
Used, not changed: `Native950BossLairState.register` (the Frozen Chest joins the arena exit on varbit 50180; same owner, slot 0,
transient). No framework BUG fixes.

## 8. Gate results (final head 684c833, classes out/fronts-full)

- `q_compile_full fronts`: OK (2 pre-existing warnings).
- JUnit (`temp/bossauth/junit-gate.sh`, 424 suites): Tests run 3,726, Failures 6 - CityPopulations x2, Bindings x4, the same six
  as master (out/gate-fronts-junit/junit.log; out/fronts-junit-final.txt).
- Acceptances (`gate.sh accept --parallel 3`, out/fronts-accept-final.txt, logs out/gate-fronts/): PASS - BKerapacVisuals,
  BKerapac, BKerapacAuthenticity, BArchGlacor, BArchGlacorHard, BArchGlacorHardRewards, BArchGlacorAuthenticity, BKalphiteKing,
  BKalphiteKingAuthenticity, BossData, BossWorld, BossRoster, BossInstanceWindow, BossRewards, GlacyteCore, KingQueenLifecycle,
  AchievementKalphiteWalls, ClassicBossPresentation, Defensive, AvFoundation, AbilityBar, DndPass2, MusicUi, BAraxxorVisuals,
  DivinationCacheTimers; plus (out/fronts-accept-extra.txt) GlacorSuperheat, BKalphiteQueen and, for the buff-bar insertion
  (out/fronts-accept-buffbar.txt), BHeartVisuals, BKezalamVisuals, BTelosVisuals, BloatSnapshot, BloodSiphon. FAIL, all on
  master's known list with identical first errors: BossSeam ("boss Thrower#test:boss-thrower.standing failed and was
  isolated"), AchievementKalphiteKing ("FAIL after 0"), AchievementDesertCombat (AIOOBE 1), BRakshaVisuals ("energy waves: wave
  7403 and its hit on ticks ..."). (Three further names in those runs - AchievementArchGlacor, BuffBar and RegionMusic
  acceptances - do not exist; they were typos in my gate lists, not tests.)
- The two "known" Kalphite failures only fail because the gate passes no second argument. With a save root as args[1]:
  `Native950AchievementKalphiteKingAcceptance` (Beetlejuice, defensives, retaliation, KK kills) master 5/5 PASS (193 checks),
  b/fronts 8 of 9 PASS (193 checks; logs out/fronts-kkach*.log). The one failing run stopped at "Deflect Magic actually active"
  (retaliation route 2: `switchPrayer(11)` right after login, a prayer path none of my changes touch) and did not reproduce in
  eight reruns; NPC indexes differ run to run (66 vs 108 for the same NPC), i.e. world population order is not deterministic -
  reported as a flake. `Native950AchievementSoloEntryAcceptance` with a save root fails identically on master and b/fronts
  ("Encrypted private entrance waits for native choices", a Kalphite Queen route). `Native950AchievementDesertCombatAcceptance`
  needs a completion-data file as args[1] (not run).
- `q_check_eol fronts`: 0 rewritten file(s).
- `git status`: clean; no test artifacts committed.

## 9. Live checks for the user

- `;;nxt boss kalphite-king tp` -> Enter -> Start: "King of the Desert" plays; stand out of his reach for 10 s: he changes form
  once and heals; Beetlejuice with Freedom active prints "The king's attack has removed your Freedom effect!".
- `;;nxt boss kerapac tp` -> Colosseum gateway -> Enter -> Start -> run to the drain: every line has his voice and the gold/green
  chat colours; "The Cursed Warrior" plays; `;;nxt boss kerapacfx auto|shatter|slam|lightning|phase` replays each voiced attack.
- `;;nxt boss arch-glacor tp` (1751,1104): the "Arch-Glacor Setup" panel appears (HUD Overlays); click the five icons and the
  hard-mode box; right-click a channeller -> "Toggle mechanic" (her form changes); "The Glacor Front" plays; the Frozen Chest
  north of the portal answers "Claim loot" (closed chest; open after a hard-mode win); Enter opens the instance window
  ("Arch-Glacor", or "Arch-Glacor (HM)" with hard mode on); in the arena "Arch-Nemesis", the channellers' voiced lines, the boss
  bar "Normal" (or "Enrage: n%"), the Freezing Blood and Hoary Chill icons.
- INFERRED sequences to eyeball: `;;npcanim 34272 Arch-Glacor`, then 34274, 34275, 34276, 34277 (magic/ranged/melee arm swings).
- `;;nxt boss <key> status|kc|reset` for kerapac, arch-glacor, kalphite-king.
