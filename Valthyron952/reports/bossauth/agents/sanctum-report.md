# sanctum - final report (BOSSAUTH, 4 Oct 2026)

Agent `sanctum`: Nakatra, Devourer Eternal (`nakatra`), Kezalam, the Wanderer (`kezalam`), Barrows: Rise of the Six
(`rise-of-the-six`) and the Sanctum of Rebirth hub. Branch **b/sanctum** (worktree temp/bossauth/wt/sanctum, base master
cc911e5). Detailed item audit: status/sanctum-audit.md.

Commits (oldest first): 0ccd15b, 7bb9cb8 (Nakatra Shadowsands plane), 22080eb (RotS rotations/attacks.tsv/cutscene/timer),
52a7787 (Nakatra voice + chat rows + buffs; Kezalam revive line), 2664d0c (area music), bfabb5f (RotS instance window),
b60f4a2 (Nakatra KC line), 0fcdd2a (headbars), 6208d2b (RotS sequences, Flight landing, Wall Slam landing), 3e8a2d9
(Kezalam HUD obelisk timer + prison bar), 72a00c4 (Kezalam scarab-bar scenario), 855cfe7 (Nakatra JUnit: voice rows
checked against voice.tsv; every other presentation row stays grade a).

Evidence grades: a = cache-proven (the 950 cache itself pairs the id with this use), b = cache + wiki inference,
c = wiki/legacy only. INFERRED = an id whose role is reasoned (stated chain), never guessed.

## 1. Nakatra, Devourer Eternal

| item | before | after | evidence | test |
|---|---|---|---|---|
| Shadowsands drag kept the fight's state | sands on instance plane 0, Nakatra on plane 1: with everyone in the sands the framework saw no live member (`Native950BossCombat.inside` same-plane rule) and `resetIfEmpty` wiped the damage ledger, participants and kill clock (the known failing "both damaging players get one kill count") | the sands are copied onto plane 1 (source coordinates unchanged) | Strategies rev 37180951 (the encounter continues while players are in the Shadowsands; completion time is the whole run) | Native950BNakatraAcceptance (duo KC, ledger/clock/plane checks; neg: "the drag keeps the player's damage in Nakatra's ledger ({})" fails on master); NakatraVisuals (fragment plane) |
| Voice-over | none | 26 lines on VORBIS_SPEECH_SOUND (voice.tsv line -> id; SOUND rows pinned 14.<id>.0) | wiki File:Nakatra, Devourer Eternal - <line>.ogg revs 36814356-36814386 `{{Voice license|...|id=58712..58737}}`; Transcript:Nakatra rev 37033700 audio buttons (c) | NakatraAuthenticity: "26 voice lines...", opening line, Obliterate (58714/58715 4 t apart), phase 2 (58722) |
| NPC chat rows | overhead only | each Nakatra/Nefthys line also a chat row `<col=458391>Name</col><col=99FF99>: text</col>`; the Avatar of Amascut's row #DE3163 to the dragged player | Transcript:Nakatra rev 37033700 (rows in those colours) | NakatraAuthenticity opening line + phase 2/Avatar |
| "(seen occasionally)" Soulfire / Hieroglyph lines | always | 50 % (APX-nakatra-occasional-line, rate unpublished) | Transcript "(The following is seen occasionally:)" | covered by the rotation scenarios |
| Divine Protection / Recently Resurrected / Resurrection Sickness buffs | absent in Nakatra's fight | driven buff entries 50063 (stacks varp 11774), 50064, 50065 | cache structs 50063-50065 (a), Kezalam route | NakatraAuthenticity opening (50063) and revive (50064/50065, no invented line) |
| Area music | none (regions 22548/22549 had no track) | "The Devourer Eternal" (archive 82961) | wiki The Devourer Eternal (music track) page; music catalogue name (b) | NakatraAuthenticity music scenario |
| Kill-count lines | transcript line + an extra generic "Your ... kill count is: N." | transcript line only | Transcript "Finishing the encounter" | NakatraAuthenticity kill scenario |
| Boss adrenaline bar | none | headbar 7 above her: +1/3 per auto (P1-P2), +1/7 in P4 (HM p4AutosHard), empty after most specials, P3 fills between specials | Strategies rev 37180951 Overview quote; bar 7 = gold 15254 over grey 15253 (config 2/72), the 910 NPC adrenaline bar type (INFERRED) | NakatraAuthenticity adrenaline scenario (85/255 after one auto, drained after a special) |
| Healer/volatile scarab and Nefthys howl bars | none | headbar 49 (blue 34223 over grey 34222) over each charge/howl | Strategies "charge a blue bar", "signified by a blue progress bar above them" (INFERRED) | NakatraAuthenticity (volatile scarab akh on headbar 49 from 2 ticks after appearing) |

## 2. Kezalam, the Wanderer

| item | before | after | evidence | test |
|---|---|---|---|---|
| Revive chat line "Divine Protection resurrects you. Stacks remaining: N." | sent | removed | no source; the wiki has first-time pop-ups only | KezalamAuthenticity revive scenario |
| Yell rows | plain "Kezalam, the Wanderer: Dhaaarken" | `<col=458391>Kezalam, the Wanderer</col><col=99FF99>: Dhaaarken</col>` | Transcript:Kezalam rev 36477222 | KezalamAuthenticity; Native950BKezalamAcceptance strings updated |
| Area music | none (region 21783) | "Kezalam the Wanderer" (archive 82882) | wiki music page (b) | KezalamAuthenticity |
| Adrenaline bar | none | headbar 7, 25 % per auto, carried over between phases | Strategies "Each auto-attack fills 25% of her adrenaline bar" (INFERRED type) | KezalamAuthenticity (headbar 7) |
| Unstable Scarab charge | none | headbar 49 from 2 ticks after spawning over the charge time | Strategies "2 ticks after spawning, they will start to charge a blue bar" | KezalamAuthenticity scarab scenario |
| Moonstone Prison bar | none (LIMIT note in code) | headbar 49 over every player in the arena, 85/170/255 over the 3 ticks before the trap | Strategies "a quick filling blue bar ... lasting only 3 ticks", "before the blue bar (above yourself) fills up" (INFERRED type) | KezalamAuthenticity prison scenario |
| Obelisk timer | none | during the siphon the boss HUD's second bar (varbits 53295/53296) holds the 40-tick timer (40 -> 1), cleared when an obelisk falls, on the timeout and on a restart | Strategies "indicated by the progress bar temporarily replacing the boss's life points on the top of the interface"; client script 17545 draws 53295/53296 in place of the life points while both are positive (a) | KezalamAuthenticity timer scenario (38/40 -> 33 -> 0/0) |

## 3. Sanctum of Rebirth hub
| item | before | after | evidence | test |
|---|---|---|---|---|
| Plaza music | none (region 3990) | "The Sanctum of Rebirth" (archive 83051) | wiki music page (b) | KezalamAuthenticity plaza scenario |

## 4. Barrows: Rise of the Six

| item | before | after | evidence | test |
|---|---|---|---|---|
| Numbers | hard-coded in Java | attacks.tsv: every constant with page/section/revid/quote; unpublished ones flagged APX | The Barrows: Rise of the Six rev 37152307, /Strategies rev 37017021, boss-guide structs 30581-30608, infoboxes | RiseOfTheSixAuthenticity "attacks.tsv carries the wiki numbers" |
| Ahrim's second special | always Telejump | Shadow Pits (Teleport/normal) at random, then the one not used | Strategies "Attack rotations" | Ahrim pits scenario |
| Turret/Lightning spot | Ahrim north, Karil south fixed | first spinner north, second south | Strategies | turret scenario |
| Throw | advanced the rotation | "stalls the next special attack in line" | Strategies | Throw scenario |
| Guthan's third special | Guthan thrown | Guthan throws Ahrim/Karil/Verac (Surges over) | guides 30591/30594 | Guthan scenario |
| Revival spin | immediately on revival | on the next attack | Strategies "the next attack that the melee brothers make will be a spin attack" | revival scenario |
| Empowerment while dashing | only Karil stayed | no hop at all while Karil dashes | Strategies conditions | empowerment scenario |
| Shadow Drag trigger / invented lines | fixed threshold; invented chat lines | random trigger per attempt (APX range); invented lines removed | Strategies "a random health/time requirement" | drag scenario; defeat scenario |
| Well "Jump in" | invented chat menu | retail instance window 1591 on struct 24181 ("Shadow realm", max 4, totem entry, practice) | cache struct 24181 (a); framework instance window | Jump-in scenario |
| Music | none | "The Price is Wight" (track 1208, archive 1880) in 9308/9310/9822 | wiki music page (b) | music scenario |
| Victory cutscene + chest | chest at once, loc anims never played | pillars 21960 at +2, portal swirl 21958 at +5, chest/chasm at +13 | locs 88087/88089/87993 (a), legacy timings (c) | defeat scenario |
| Tunnel escape | per-player | one shared 30 s timer on interface 312 "Total collapse in:" | cache interface 312, scripts 9190/9191 (1500 client ticks) (a) | defeat scenario |
| Revive timer bar | none | headbar 5 (amber 11515 over blue 11514) over defeated brothers, filling over the 30 s | Strategies "A blue bar ... slowly turning to orange in a 30-second time period"; 910 RotS timer type 5 (INFERRED) | defeat scenario (headbar 5) |
| Special-attack sequences | spots only, brothers static | the guide sequence + spot of each special: Telejump 21917+2873, Turret/Lightning 21911+4409/4408, Greatest Axe 21940+4406, Wall Slam 21948, Hurricane 21941+4415, Impale 21944, Throw 21929 (+ Surge spot 3537), Portal Dash 21917+4414, Bombard 18224+4410, Whack 21935, Deathcopter 21942 | boss-guide structs 30584/30586/30588-30590/30592-30594/30596-30598/30600-30603/30605-30607: param 4834 = the brother's own NPC id, 4835 = the sequence, 4836/4837 -> the spot (a) | "specials play the boss-guide sequences and spots", Telejump check in the pits scenario |
| Auto-attack sequences | none (except Ahrim in the air) | Dharok 37373, Guthan 37379, Torag/Verac 37369, Karil 18232, Ahrim 18288, spearless Guthan 18224 | INFERRED (b/c): each brother's render (2955) + stance (2918) equal a weapon class struct's (Guthan = spear 14931 only; Torag/Verac/Dharok = 2689/18026 classes), and that class's 2914 attack carries exactly the frame sounds of the 910 RotS auto (18223->37379, 18222->37369, 18236->37373); Karil/Ahrim keep the 910 sequences (no unique conversion; guide 30598 proves frame-based sequences play on these models) | "auto-attacks play each brother's sequence" |
| Ahrim's Flight | never ended | lands after flightTicks (Flight down 21927, back to 18538), once per life | Strategies "until he comes down", "until Flight concludes" (duration APX 200 t, the 910 RotS value) | Flight scenario |
| Wall Slam | 3-tick delay, brother stayed put | 4 ticks (the slam sound of 21948 at cycle 114 = 3.8 t), the brother lands on the slammed area | guide sequence timeline (b); Strategies "slamming down on the area the player was in" | specials scenario |

## 5. APPROXIMATED and LIMIT rows (what still differs and why)

APPROXIMATED (unpublished numbers or routes, flagged in data):
- Nakatra: quad LP 3,200,000 (NM table cell contradicts itself; HM table is linear 4 x 1.2M); occasional-line rate 50 %;
  minima/ranges flagged in attacks.tsv; chat rows use the game-message route (the 950 NPC-chat message type is not derived).
- Kezalam: obelisk timer direction (counts down); geometry/timings flagged in attacks.tsv; generic KC message.
- RotS: Dharok scaling, Ahrim heal portion, special cadence, pit/soulspot/turret durations, drag trigger range, Flight
  duration (200 t), Wall Slam delay (from the sequence) and landing (teleport: no NPC force-movement route in the boss
  facade), Deathcopter helper (an idle Guthan/Torag), legacy disrupt/defeat wording, KC message; spin/whack/copter loops
  are replayed sequences (the legacy switched the NPC render to 2989/2990/2988/2984; the 950 NPC encoder has no BAS
  override block); the partner's Surge shows its spot 3537 but not 18358 (one animation slot on the throw tick).

LIMIT:
- Nakatra: Devourer's Corruption on the boss (49998 "displayedon = Boss": the client draws boss-side buffs from an NPC
  buff record - scripts 10823 -> 2921 -> 10884/17676 with param 8106 lookups - and the 950 NPC encoder has no derived block);
  headbar removal (the facade sends fills only, so a disrupted howl shows an empty bar); hieroglyph wall patterns; Soulfire
  wave visual; Barricade removal; gold tint; pop-ups; Shadowsands health UI; sickness haze; chest interface; Shadowsands
  music and defeat jingle (no published ids); aura/luck/rare-drop effects; death animation/auto projectile/phase channels
  (no cache link).
- Kezalam: pop-ups; Soul Bomb projectile, siphon beam, sweep wave; defeat jingle.
- RotS: the drag announcer's "Rejuvenate animation" (chosen per player weapon family, no NPC route); Deathcopter's
  "charging animation" (unidentified); legacy-only sequences not adopted (rip 21947/21945, Whack 21933/21936/21934/21937
  player render, copter launch 21943); camera shake.

## 6. Shared / framework insertions (all marked `BOSSAUTH sanctum:`)
- `Native950RegionMusicCatalog.lookup`: 3 lines - `Native950BKezalamSanctum.areaMusic(regionId)` resolves the boss
  areas' track names (21783, 22548/22549, 3990, 9308/9310/9822) before the regional list; every other region unchanged.
- `Native950BossKillCount`: `OWN_KILL_LINE = {"nakatra"}` and one guarded `sendMessage` (bosses whose module sends the
  transcript's own KC line skip the generic one); every other boss unchanged.
- No other shared file changed (Native950BBarrows* untouched; RotS lives in Native950BRiseOfTheSix + Native950Rots*).

## 7. Tests
New: Native950BNakatraAuthenticityAcceptance (8 scenarios), Native950BKezalamAuthenticityAcceptance (6),
Native950BRiseOfTheSixAuthenticityAcceptance (14). Real encrypted sessions and ticks; the wire is decoded independently
(NPC/PLAYER_INFO animation, spotanim and headbar blocks, MUSIC, VORBIS_SPEECH_SOUND, IF_OPENSUB, LOC_ANIM, HUD varbits).

Existing acceptances changed (only where they pinned inauthentic behaviour; no check weakened):
- Native950BNakatraAcceptance: added the ledger / participants / kill clock / attempt / plane checks around the drag.
- Native950BNakatraVisualsAcceptance: the soul-fragment tiles now use the fragments' own plane (the Shadowsands moved from
  instance plane 0 to Nakatra's plane 1; the old literal 0 pinned the bug).
- Native950BKezalamAcceptance: the two yell checks expect the transcript's coloured row instead of the plain
  "Kezalam, the Wanderer: Dhaaarken" line (Transcript:Kezalam rev 36477222).
- Native950RotsAcceptance: the Well opens the instance window (Start / totem refusal "You need a barrows totem to start an
  instance!") instead of the invented chat menu; a revived melee brother spins on his next attack, not at once
  (Strategies quote); the chest appears after the victory cutscene, not on the kill tick.
- Native950BNakatraTest (JUnit) `everyVisualIdIsAPinnedPresentationRow`: it required grade a for every presentation row,
  which the 26 voice SOUND rows cannot meet (the cache does not tie a speech archive to an NPC; every agent grades voice c).
  Those rows are now checked more strictly instead - grade c, a voice.tsv line, and the exact File page with
  `id=<row id>}}` in the citation - and every other row must still be grade a.

Negative controls (each acceptance compiled against master's out/base and run with master's resources):
Nakatra 8/8 scenarios FAIL by name, Kezalam 6/6 FAIL, RotS 14/14 FAIL (logs scratchpad/sanctum/*-neg*.log).

| gate | result |
|---|---|
| `q_compile_full sanctum` | OK (out/sanctum-full at 72a00c4; 855cfe7 only touches tests/) |
| JUnit (`junit-gate.sh`, label sanctum-junit2) | 3,726 run, 6 failures = exactly the master baseline (Native950CityPopulationsTest x2, Native950BindingsTest x4); no new failure. The first run (sanctum-junit) also failed `Native950BNakatraTest.everyVisualIdIsAPinnedPresentationRow` on the grade-c voice rows - fixed in 855cfe7 (see the test notes) |
| my acceptances | Native950BNakatraAcceptance 128, Native950BNakatraVisualsAcceptance 151, Native950BNakatraAuthenticityAcceptance 63, Native950BKezalamAcceptance 278, Native950BKezalamVisualsAcceptance 210, Native950BKezalamAuthenticityAcceptance 26, Native950RotsAcceptance 174, Native950BRiseOfTheSixAuthenticityAcceptance 149 checks - all PASS |
| framework acceptances | BossData, BossRoster (41 families), BossRewards (266), BossWorld (23), BossInstanceWindow (67) PASS; BossSeam keeps its known first error ("boss Thrower#test:boss-thrower.standing failed and was isolated") |
| related acceptances | ClassicBossPresentation (2086), Achievements (28244), AchievementKillCounters, AvFoundation (50), MusicUi (2937), QuestPresentation (38158) PASS; TutorialIslandFlow fails with its known first error ("native lodestone map", known-failing list) |
| `q_check_eol sanctum` | 0 rewritten files |

Gate logs: temp/bossauth/out/gate-sanctum-accept/, out/gate-sanctum-junit2/.

## 8. Live check (local `;;nxt` commands)
- `;;nxt boss nakatra tp|status|kc|reset`; `;;nxt boss nakatra-step <STEP>` (one rotation step on demand). Listen for the
  voice lines, watch the adrenaline bar over her and the blue bars over scarabs/Nefthys, check the chat rows' colours, the
  Divine Protection icons, the music "The Devourer Eternal", one KC line at the kill.
- `;;nxt boss kezalam tp|status|kc|reset`; `;;nxt boss kezalamfx <role>` (visual roles). At 400k/200k watch the HUD bar
  switch to the obelisk timer and back; the blue bar above you before the Moonstone Prison; scarab charge bars; music
  "Kezalam the Wanderer"; the Sanctum plaza plays "The Sanctum of Rebirth".
- `;;nxt boss rise-of-the-six tp|status|kc|reset`: Well "Jump in" opens the instance window (Shadow realm); in the
  fight watch each brother's auto and special sequences (Hurricane spin, Turret, Greatest Axe, Wall Slam landing, Impale,
  Whack, Bombard, Portal Dash, Throw), Ahrim's flight and landing, the revive bar over defeated brothers, the victory
  cutscene, and the "Total collapse in:" countdown; music "The Price is Wight".
