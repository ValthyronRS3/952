# BOSSAUTH gwd1 - final report

General Graardor (`general-graardor`), Commander Zilyana (`commander-zilyana`), K'ril Tsutsaroth (`kril-tsutsaroth`), plus
the FRAMEWORK item: the boss instance timer (interface 861).

- Worktree `temp/bossauth/wt/gwd1`, branch `b/gwd1`, base master `cc911e5`. Commits (oldest first): `78fc6ef`, `23d542d`,
  `8cdc311`, `01436aa`, `62a061e`, `8c8c583`, `e649efc`, `a32f5b5`, `4766370`, `cbb9ba7`, `a83e81c`. The working tree is
  clean. The gates ran on `cbb9ba7`; `a83e81c` changes only the text of one dev-command reply (it compiles).
- Work list: `status/gwd1-audit.md`. Logs: `status/gwd1-logs/` (branch run, master negative control, gate summaries).
- Wiki revisions used (fetched 4 Oct 2026): General Graardor 37171419, General Graardor/Strategies 37170751, Commander
  Zilyana 37171420, Commander Zilyana/Strategies 37137174, K'ril Tsutsaroth 37171422, K'ril Tsutsaroth/Strategies
  37144702, God Wars Dungeon 37197200, Hard mode 37180294, Instance 37158127, Bind 36991033, Earth spikes 36505331, The
  World Wakes 37153063, Bandos's Stronghold 37133256, The Glory of General Graardor 37014623, Zilyana's Notes 37022970,
  Razulei's Tale 37019620. Voice and drop data come from the wiki Bucket API (`voice`, `dropsline`), queried 4 Oct.
  There is no `Transcript:` page for any of the three bosses.
- Short names in the evidence columns: GG/GGS = General Graardor page / Strategies, CZ/CZS = Zilyana, KT/KTS = K'ril,
  INS = Instance, GWD = God Wars Dungeon.

## 0. Gates ("Done means")

| gate | result | evidence |
|---|---|---|
| `q_compile_full gwd1` | OK (`cbb9ba7` and the final `a83e81c`) | - |
| JUnit gate (`junit-gate.sh`, 425 suites, final build) | 3,733 run, 6 failures. Master is 3,726 run with the same 6 failures (City populations x2, Bindings x4); +7 are my new tests. No new failures. | `out/gate-gwd1-junit/junit.log`, `status/gwd1-logs/gate-junit-final.txt` |
| My boss acceptances | `Native950BGwdGeneralAuthenticityAcceptance` PASS (24 scenarios, 162 checks); `Native950BGwd1Acceptance` PASS (135 checks) | `status/gwd1-logs/authenticity-branch.log`, `gwd1-acceptance-branch.log` |
| Framework acceptances | `Native950BossDataAcceptance`, `Native950BossRosterAcceptance`, `Native950BossRewardsAcceptance`, `Native950BossWorldAcceptance`, `Native950BossInstanceWindowAcceptance` PASS; `Native950BossSeamAcceptance` keeps its known first error (`boss Thrower#test:boss-thrower.standing failed and was isolated`) | `status/gwd1-logs/gate-accept-final.txt`, `gate-own-final.txt` |
| Related acceptances (Beasts, Death's office, navigation, UI, achievements touching the GWD generals, Heart, approach, music, KBD) | PASS; `Native950AchievementSoloEntryAcceptance` and `Native950InstanceAcceptance` fail with exactly their known first errors | `status/gwd1-logs/gate-accept-final.txt` |
| 54 instance-creating acceptances (to check the timer framework change) | 46 PASS, 8 FAIL; all 8 are on the known-failing list with the same first error | `status/gwd1-logs/gate-instance-acceptances-861.txt` |
| Negative control (the new acceptance against master classes, master resources and master data) | 23 of 24 scenarios FAIL, each at its own check; only H1 ("no boss hook failures") passes, as it does on both | `status/gwd1-logs/authenticity-master-negative-control.log` |
| `q_check_eol gwd1` | 0 rewritten files (28 checked) | - |

## 1. FRAMEWORK CHANGE - the boss instance timer (interface 861)

Before: `Native950BossInstanceUi.timer(...)` was an empty stub that nothing called. No boss instance showed a timer.

After (this applies to every timed boss instance, not just mine):
- **Countdown.** Each world tick, `Native950BossInstanceUi.refreshTimers()` (called from `tick()`) goes over
  `Native950BossInstances.live()`. Every member of a timed session (`expiresTick != MAX`, instance not released) gets 861
  mounted into its layout slot: `IF_OPENSUB 1477:655 <- 861`, `IF_SETHIDE 1477:653 false`, registered as a native open.
  The member also gets varp 9925 = the expiry instant in Unix minutes, sent again only when its value changes. Anyone
  who leaves the instance (or logs out) gets `IF_CLOSESUB 1477:655` and has the wrapper hidden again.
- **Evidence (CACHE-PROVEN):**
  - Enum 7716 key 1021 -> struct 28660 "Boss Kill Timer", param 3503 = 1477:653 (wrapper), param 3505 = 1477:655
    (host). `verifyTimerSlot()` re-checks these against the cache and refuses the window if they ever change.
    ENCOUNTERS.md's 654/656 were wrong.
  - 861 root onLoad 15913 sets the tooltip "The time remaining before this instance expires." and arms 15914 -> 15915
    on every client cycle.
  - CS2 15915 prints `minutes = varp 9925 - op0x0380() - 1` and `seconds = (3000 - cycle counter) / 50`, then "00:00"
    and "This instance has expired." below zero. op 0x0380 is the client's Unix-minute clock: port timer script 7632
    compares it with 22,000,000 + a varbit.
  - So a fresh one-hour instance shows 59 minutes and X seconds, exactly as INS (12 Jul 2021) says: "the timer will
    show 59 minutes and X seconds (depending when the instance started) instead of the full 60 minutes."
- **Collection log button.** 861:6 op 1 "Collection log" has cache optionMask 2 and onLoad 12110 with the tooltip "Open
  the boss collection log for the boss you are currently fighting." INS says "The timer includes a button which opens
  the Boss Collection Log for the enemy you're currently facing." The click now opens the Adventures > Beasts browser
  (the same route as the Death's office log) and shows the instance boss's log overlay: 656 at 1477:731, varp 9212 =
  2631, varp 9213 = the ordinal of the identity's `log=`.
- **Expired arenas.** The window stays while members are still inside an expired but unreleased arena, so the client's
  own "00:00 / This instance has expired." state shows. The framework's existing expiry message ("This arena has now
  expired and no further bosses will spawn.", INS) and its 5-minute evacuation are unchanged.
- **Files:**
  - `Native950BossInstanceUi.java`: the timer section, `collectionLogButton` / `collectionLog`, and the class doc
    updated. This is my framework item.
  - `Native950BossInstances.java`: one marked line, `static List<Session> live()`.
  - `Native950Interactions.java`: one marked line routing 861:6.
  - `Native950Beasts.java`: one marked additive method, `openBossLog(int log)`.
- **Tests:**
  - T1: 861 opened in 1477:655, wrapper unhidden, varp 9925 = expiry minute, 59 minutes shown.
  - T2: closed and hidden on leaving.
  - T3: the encrypted 861:6 click opens 1448 at 1477:716 plus 656 at 1477:731, varp 9212 = 2631, varp 9213 = ordinal 13
    (Graardor's log 2724).
  - JUnit `timerVarpArithmetic`.
  - The 54-program instance batch and the final gate show no new failures.
- **Limits:**
  - The 30/15/5-minute chat warnings (INS 1 Jul 2019, "Everyone in a boss instance is now messaged when there's 30/15/5
    minutes to go") are not sent. Their wording is not published anywhere (wiki search: no hits; the legacy 910 code
    has none), so they would have to be invented. LIMIT.
  - The Gameplay Settings > Information windows on/off toggle is not routed. The timer always shows, which matches INS
    "Boss timers will now always show by default." LIMIT.

## 2. General Graardor

| # | item | before (master cc911e5) | after (b/gwd1) | evidence | test |
|---|---|---|---|---|---|
| G-1 | Attack choice | Attacked only while the target was in melee reach (2/3 melee, 1/3 ranged), so he never attacked at range. | In reach: melee 2 : ranged 1 (APX weights). Out of reach: ranged shockwave only. HM uses the hard-mode rows. | GG intro r37171419: "a Ranged shockwave attack that is capable of hitting all players in the room for up to 1,676 damage". GGS HM: kite "outside of his Melee distance ... greater resistance to Graardor's Ranged attacks" | G1; JUnit selectionWeightsSeededFrequency |
| G-2 | Shockwave presentation | Spot 1200 played on Graardor; hit at +1. | MAP_PROJANIM 1200 to every eligible player (geometry 41,16,41,35); damage on landing (`projectileHit`). | 910 GeneralGraardorCombat `sendProjectile(npc,t,1200,41,16,41,35,16,0)`; spot 1200 is the flight model (seq 7006, 60 ms loop). INFERRED | G1 |
| G-3 | Maxima / LP / armour | Same values, but uncited. | Every number in cited `attacks.tsv`: melee 3,000, ranged 1,676, 250 bind, and so on. | GG intro: "He attacks with a melee arm thrust that can hit a maximum of 3,000 damage." | JUnit wikiNumbers, everyRowIsCited |
| G-4 | HM maxima | 3000 / 1500 | Unchanged values, now flagged APX-gwd1-graardor-hm-max. | CONTRADICTION: the HM infobox (max_melee2 1224, max_ranged2 0) copies The Mighty Fall's; GGS only says "slightly higher max hit and increased accuracy with his ranged attack". Cache 17098 p641/p643 = 30000/15000. | JUnit |
| G-5 | Battle cries | Exact text, no voice. | Each cry is said and sends VORBIS_SPEECH_SOUND of its voice line (10 ids). | GG Quotes: "all of which are voiced as of 10 January 2011"; wiki Bucket `voice.sound_id` 3219 3216 3221 3229 3206 3220 3224 3205 3207 3228 | G2 |
| G-6 | Instance spawn speed | ENGINE respawn 120 ticks after a 6-tick death (126 measured), ignoring the 1591 setting. | MODULE respawn after death: Standard 120 / Fast 83 / Fastest 45 ticks. Public room 120 (APX). No respawn once the session has expired. | INS: "Standard: 72 seconds, Fast: 50 seconds, Fastest: 27 seconds" (50 s = 83.3 ticks, rounded) | G3 (45 measured); JUnit |
| G-7 | HM standing under | 250 + bind 3, checked only on his attack turns. | Checked every tick, at the attack-speed cadence. He holds position (no walking) while anyone is under him. 250 hard typeless + bind 3 ticks. | GG HM: "Running under Graardor will result in the player getting dealt with 250 damage and be bound for three ticks." (GGS says "4.2 seconds"; the boss page is followed) | K2 (shared base path); JUnit (constant 3) |
| G-8 | Mad: 5 punches / 2 ticks, 2 tiles toward the target, +10 % damage taken | yes | Kept. Front geometry is now edge-relative (`axis`/`inFront`) and he does not walk during the special. | GGS HM: "every 1.2 seconds (2 ticks) for 5 attacks", "damaging anything 2 tiles in front", "Graardor will take 10% more damage" | G6; Gwd1Acceptance; JUnit geometry |
| G-9 | Mad: lasting attack boost | missing | After a Mad, his rolled auto-attack accuracy is +10 % (APX) for the rest of the fight. It resets on death. | GGS: "Graardor boosts his attack stats (that remains for the rest of the fight)" | G6 |
| G-10 | Protect: x0.125 taken + 50 % reflected after 2 ticks | yes | Kept. | GGS: "1.2 seconds (2 ticks) after saying this, damage inflicted on him is reduced by 8x" | Gwd1Acceptance |
| G-11 | Protect / Smash: bleeds given during the stance | Cleared at the shout only. | Player bleeds on Graardor are cleared on every tick of the stance and of the fists-down window. | GGS: "any bleeds given when Graardor is in his defensive stance will be cleared instantly" | G8 (encrypted Dismember; master keeps the bleed) |
| G-12 | Smash fist area | Chebyshev <= 3 cone (bigger than 3x3). | The 3x3 block directly in front of his footprint toward the main target. Never misses. | GGS: "never misses to anyone in front of Graardor in a 3x3 tile attack range" | G5 (master hits the player 2 off the band); JUnit geometry |
| G-13 | Smash rocks | Area fixed at the target's tile at the shout. The impact graphic 3862 was shown at shadow time. | 7 waves (from age 5, every 2 ticks) of 4 rocks (+4 per extra player), each wave inside a 9x11 around the main target's CURRENT tile. Falling-rock graphic 3863 at the wave, a 3x3 hit of 600-1,000 hard typeless 2 ticks later, impact 3862 at landing. | GGS: "in a 9x11 tile area of the main target (which the 9x11 tile area will constantly update when the main target moves) for 7 times"; GG: "Each rock deals 600-1000 damage"; "Shadows will appear in the area they are about to fall" | G4 |
| G-14 | +25 % taken while fists down | yes | Kept, for 7 ticks (APX window). | GGS: "While Graardor's hands are on the ground, he will take 25% more damage." | Gwd1Acceptance (100 at the shout, 125 after 2 ticks) |
| G-15 | Area music | Region 11347 resolved to Armageddon (494), the main-hall track. | Bandos Battalion (track 492, archive 8623) inside Bandos's Stronghold (lobby, chamber and camp rows); Armageddon in the main hall. | Bandos's Stronghold r37133256 infobox music = Bandos Battalion | G7; JUnit bandosBattalionArea |
| G-16 | The Glory of General Graardor | Ground item for each roster member. | Per-player scenery: wrapper loc 75466 at the death centre, varbit 15169 = 0 for players who do not own the book and 1 for owners. Take on loc 75471 gives item 25042 once. Kept for 200 ticks (APX). | Item page r37014623: "always dropped alongside a unique drop", "will always appear to players who haven't picked it up yet", "generates as a piece of scenery". Cache: loc 75466 transforms [75471 'The Glory of General Graardor' (Take), -1] via varbit 15169. CACHE-PROVEN | R1; Native950Gwd1LootTest |
| G-17 | HM Starved ancient effigy | Missing from the hard-mode table. | `hard:main` TERT 1/462 (normal 1/128 unchanged). | Bucket dropsline "General Graardor#Hard mode" Starved ancient effigy 1/462 (DropsLineEffigy, level 624) | JUnit rewardRowsFollowTheWiki |
| G-18 | LP, level, size, speed, armour, affinities, bodyguard stats, HUD 4929/4930 | AUTHENTIC | Unchanged. Bodyguard LP rounding is a LIMIT (section 8). | GG infobox; sergeant pages | Gwd1Acceptance, BossData |

## 3. Commander Zilyana

| # | item | before | after | evidence | test |
|---|---|---|---|---|---|
| Z-1 | Targeting | Kept the current target, else the nearest. | Nearest on spawning. Once players have damaged her, the top damager among eligible players. | CZ: "She targets the player closest to her upon spawning, but she switches to the player who has currently done the most damage to her" | Z1 |
| Z-2 | Lightning wall | Spot 1194 on every player before the hit roll. | 1194 only on players her magic actually hits (onLand, not on a miss). | CZ: "If the attack hits a player, a small wall of lightning will appear around the player" | Z2 |
| Z-3 | Magic hits everyone in the room; both attacks only at close range | yes | Kept. The 1:1 melee/magic split is APX. | CZ: "Both her magic and melee attacks only work at close range"; GWD: "Her magic attack targets all players in the room" | Z2; JUnit frequency |
| Z-4 | Blood-spell enrage | missing | Every 3 Desert Treasure blood-spell hits (Exsanguinate is not one) add a stack: +10 % damage per stack, cap 5 (numbers APX). The caster gets the wiki message. | CZ intro: "her power will be boosted, granting her stronger attacks. This effect stacks (to a cap)"; message "Commander Zilyana becomes more enraged by your spells and tries to channel them to increase her own power!" | Z5 |
| Z-5 | Battle cries | Text only. | Text + voice (10 ids). | CZ Quotes; Bucket `voice.sound_id` 3247 3242 3263 3262 3251 3260 3245 3266 3250 3258 | P1 (cry 0 -> 3247); shared path G2 |
| Z-6 | HM respawn | 19876 played at the phase-1 transition only. | 19876 on every hard-mode (re)spawn and at the end of the transition. | CZ trivia: "unique respawn animation in her hard mode fight, by gracefully dropping down from the ceiling". Role INFERRED | Z3 |
| Z-7 | HM Lightning | 10 static random tiles within 5 of her, 3 hits, every 9 autos. | One bolt per player, starting on that player's tile (5019). It hits whoever stands on it for 200-1,700 hard typeless every 2 ticks and bounces to a random free tile within 2 (APX). First batch after her 2nd auto-attack, then every 8-10. | CZS HM: "200-1,700 hard typeless damage every 2 ticks ... the first batch appears after two auto-attacks, while the second appears after approximately 8-10 auto-attacks ... randomly bounces around the chamber and may hit players other than its original target" | Z4 |
| Z-8 | HM two 50,000 pools, 10 s transition without damage, Ultimate Death (17085, 17 ticks, only a damaging ultimate kills, else 25,000 LP + "This isn't over!") | yes | Kept, now in the per-boss encounter. All numbers are in attacks.tsv. | CZS HM: "two phases. She has 50,000 life points in both phases", "ten second period ... Zilyana will take no damage", "she will restore 25,000 life points" | Gwd1Acceptance; JUnit |
| Z-9 | HM standing under | 250 + bind 3 | Kept. The bind duration is APX (her pages give none; the shared GWD rule on the Graardor page is used). | CZS: "Zilyana can bind players for 250 damage if they walk under her." | JUnit |
| Z-10 | Instance spawn speed | ignored | As G-6. | INS | shared (G3) |
| Z-11 | Zilyana's Notes | Ground item. | Per-player scenery 75464 / varbit 15155 -> 75469 Take -> item 25040. | Item page r37022970: "generates as a piece of scenery". Cache loc 75464. CACHE-PROVEN | code shared with R1 |
| Z-12 | Music, bodyguards, Shadow Barrage reduction, blood necklace cannot finish HM | AUTHENTIC | Unchanged. | - | Gwd1Acceptance |

## 4. K'ril Tsutsaroth

| # | item | before | after | evidence | test |
|---|---|---|---|---|---|
| K-1 | Prayer destruction trigger | Checked prayer POINTS > 0. | Checks ACTIVE prayers. Pools: first 34 ticks after his first attack = melee/magic only. Praying = melee:magic:PD 1:1:1. Not praying = 2:2:1. All weights APX. Never in hard mode. | KT: "occurs more frequently if the player is using prayers"; ACH K'ril Will Be Done: "as long as you are using any prayer"; GWD: "at least 20 seconds into one" (20 s = 33.3 ticks, so 34); KTS HM: "he does not use his prayer-draining attack" | K1 (no YARR before 34 ticks: 36 measured); JUnit |
| K-2 | Prayer destruction effects | YARR + 14968, split, half prayer | Kept. Adds voice 3274 and a game message to every player it hits. | KT/GWD: split "anybody standing on or one space near that player"; "drain half of the player's prayer points"; KTS: "A game notice will notify the player that K'ril has penetrated through their prayer and that they feel drained" (exact text unpublished -> legacy wording, APX) | K1 |
| K-3 | Melee/magic split | 2/3 melee, 1/3 magic | Equal (APX). | KTS: "three special attacks that he will use in equal amounts" | JUnit frequency |
| K-4 | Battle cries | Text only. | Text + voice (10 ids). YARR has voice 3274. | KT Quotes; Bucket sound ids 3278 3282 3276 3277 3290 3280 3270 3273 3286 3279, YARR 3274 | K1 |
| K-5 | HM standing under | 250 + bind 3 | 250 + bind 6 ticks (3.6 s), checked every tick at the attack-speed cadence. He holds position while anyone is under him. | Bind r36991033: "if the player is stood underneath K'ril, he may stomp them, binding them for 3.6 seconds"; KTS: "K'ril can bind players for 250 damage if they are under him." | K2 |
| K-6 | HM special order | Never Enraged first, never repeats. | Kept: the first special is Charge or Spikes, never the same twice in a row; chance 20 % per in-reach turn (APX). | KTS: "usually ... Spikes or Charge first, followed by Enraged mode ... never use the same special attack twice in succession" | Gwd1Acceptance |
| K-7 | HM red notices | none | The three exact red messages are sent to the players in the fight. | KTS: "K'ril prepares to charge.", "K'ril smashes his blade into the ground, which bursts into spikes from the impact.", "K'ril becomes enraged, swiping at you with wild but inaccurate strikes. You should try to avoid them." | K3, K4, K5 |
| K-8 | Charge | Direction taken from his SW tile; hit anyone within 1 on any side; teleported 1 tile per tick. | Direction from his edge toward the target (`axis`). After a 3-tick pause (APX) he runs (walk steps) to the farthest free footprint. He hits each player under or in front of him once (1,000-4,000 typeless, APX) and is invulnerable while charging. At the wall: anim 19852 and 500-2,000 self-damage (APX). | KTS: "after a brief pause, will charge towards the player he is targeting until he hits the wall; if you are under or in front of him you will be hit ... invulnerable while he charges"; The World Wakes: "he will hit a wall front of him and take some damage" | K3 |
| K-9 | Spikes | Loc lifetime 10 TICKS (6 s). | Loc 83098 for 17 ticks (10 s). 900-1,200 hard typeless every 2 ticks to a player on the tile; K'ril takes 100-500 per tick while standing over it. | Earth spikes r36505331: "They disappear after 10 seconds has passed."; KTS: "900-1200 damage every two ticks", "between 100-500 every tick" | Gwd1Acceptance (present at 16, gone at 17); K5 |
| K-10 | Enraged mode | A swing every tick for 8 ticks. | Runs; 100 %-accurate cleaves of up to 2,500 in front of him, on a 2-tick cadence (APX) for 8 ticks. | KTS: "100% accuracy ... deal up 2,500 damage each ... cleave attack in the direction K'ril is facing for roughly 8 ticks whenever he attacks" | K4 |
| K-11 | Charm drops | Graardor's template values. | K'ril's own log, per million: gold 102,126, green 51,332, crimson 99,144, blue 161,499. | KT r37171422 CharmDataTable: 249,103 logged kills - gold 25,440, green 12,787, crimson 24,697, blue 40,230 | JUnit rewardRowsFollowTheWiki |
| K-12 | Razulei's Tale | Ground item. | Per-player scenery 75465 / varbit 15157 -> 75470 Take -> item 25041. | Item page r37019620; cache loc 75465. CACHE-PROVEN | shared with R1 |
| K-13 | Poison 450 | 20 % of magic hits | Kept. The carrier attack is APX. | KT infobox "poisonous = 450" | - |
| K-14 | Instance spawn speed | ignored | As G-6. | INS | shared (G3) |
| K-15 | Music, profiles, melee 1,500 / magic 1,500 (1210/1211), no enrage across respawn | AUTHENTIC | Unchanged. All numbers are in attacks.tsv. | KT, KTS | JUnit |

## 5. All three generals (shared encounter base `Native950BGwdGeneralEncounter`)

- Every attack/constant comes from cited `attacks.tsv` rows: page, section, revid, quote, and an APX id when the wiki has
  no number. JUnit checks that every row is cited and every approximation is flagged.
- Respawn is MODULE-driven and per spawn speed (G-6). The roster is reset and the bodyguards respawn with the general.
  The HM bodyguard 120-tick interval is unchanged (APX).
- Every hard-mode stand-under check is per tick (G-7, K-5); the general holds position while a player is under him.
- Cry rate: 10 % per attack (APX). Each line is said and voiced through `Native950BossPresentation.voice`.
- The live-check tool `;;nxt boss gwdfx ...` is described in section 12.

## 6. Presentation ids (all through the presentation facade; new rows are sha-pinned in `presentation.tsv`)

| id | kind | role | grade | evidence | preview |
|---|---|---|---|---|---|
| 3219 3216 3221 3229 3206 3220 3224 3205 3207 3228 | SOUND (voice) | Graardor's 10 cries | CACHE-PROVEN (external) | Wiki Bucket `voice.sound_id` per voiced file ("File:General Graardor - <line>.ogg"). Each archive 14.<id> exists in the 950 cache (sha pins). The cache has no NPC->voice param of its own. | `;;nxt boss gwdfx cry <0-9>` |
| 3247 3242 3263 3262 3251 3260 3245 3266 3250 3258 | SOUND | Zilyana's 10 cries | CACHE-PROVEN (external) | same | same |
| 3278 3282 3276 3277 3290 3280 3270 3273 3286 3279, 3274 | SOUND | K'ril's 10 cries + YARR | CACHE-PROVEN (external) | same | `cry <n>`, `yarr` |
| 1200 | PROJ | Graardor's shockwave | INFERRED | 910 GeneralGraardorCombat projectile 1200 (41,16,41,35); spot 1200 model 28216 seq 7006 (flight loop); 2007 GWD block 1194-1213 | `;;nxt boss gwdfx shockwave` |
| 3863 | SPOT (tile) | falling rock / shadow | INFERRED | Spot 3863 model 84391 seq 19877 (1,800 ms; its only frame sound at 1,180 ms = the 2-tick fall); 2013 HM block next to 3862 | `;;nxt boss gwdfx rocks` |
| 3862 | SPOT (tile) | rock impact | INFERRED (master row) | Now played at landing instead of at shadow time | `rocks` |
| 19876 | SEQ | Zilyana HM ceiling drop | INFERRED (master id, new role) | 2013 HM block; CZ trivia | `;;nxt boss gwdfx drop` or `;;npcanim 19876 Zilyana` |
| 5019 | SPOT (tile) | HM Lightning bolt | INFERRED (master id) | Master's static lightning tiles; now aimed at and following players | `;;nxt boss gwdfx storm` |
| 1194 | SPOT | lightning wall on a magic hit | 910 legacy (master) | Now on landing only | `;;nxt boss gwdfx wall` |
| 19851 / 19852 / 19853 | SEQ | K'ril charge / wall crash / spikes slam + enraged cleave | INFERRED (master ids) | 2013 HM block | `;;nxt boss gwdfx charge`, `crash`, `slice` |
| 14968 | SEQ | prayer destruction | master (910) | - | `yarr` |
| 83098 | LOC | earth spikes | master id | Wiki Earth spikes infobox id 83098 (corroboration); lifetime now 17 ticks | `;;nxt boss gwdfx special 2` (inside a HM K'ril instance) |
| 75466 / 75464 / 75465 + varbits 15169 / 15155 / 15157 | LOC + VARBIT | lore-book scenery | CACHE-PROVEN | Each loc's own varbit transform names its book loc (75471 / 75469 / 75470, op "Take") | Kill a general with a unique drop |
| 17389 17391 19843 19844, 6964 6967 10419, 14962 14963 1210 1211 | SEQ / SPOT / PROJ | autos and existing specials | master/910 | Unchanged ids; only the timing or conditions changed as described above | `;;npcanim <id> <name>` |
| UNBOUND | - | K'ril's prayer-destruction "black gas" (if any), Zilyana's Ultimate Death bar, K'ril charge/enrage renders 2827/2828 | UNBOUND / LIMIT | No cache evidence for the gas spot or the headbar type; NPC render override has no framework route | - |

Sequence frame sounds: the sequences above carry their own frame sounds where the cache has them (for example 19877's
sound at 1,180 ms). No separate SOUND packets were added for attacks.

## 7. APPROXIMATED rows (the wiki publishes no number; every one is flagged in data or code)

| id / place | value | why |
|---|---|---|
| APX-gwd1-graardor-choice | In reach melee 2 : ranged 1; out of reach ranged | The ratio is unpublished (legacy 2/3). Out-of-reach ranged follows GGS kiting. |
| APX-gwd1-graardor-hm-max | HM 3,000 / 1,500 | The HM infobox copies The Mighty Fall (contradiction); master/cache values kept. |
| APX-gwd1-graardor-special-rate | 1/6 per in-reach attack | "periodically" |
| APX-gwd1-graardor-mad-damage | 2,000-4,000 hard typeless | "heavy, rapid damage" |
| APX-gwd1-graardor-mad-boost | +10 % rolled accuracy after a Mad | "boosts his attack stats" (amount unpublished) |
| APX-gwd1-graardor-protect-duration | 4 ticks (x0.125 window = ticks 2-3) | Duration unpublished |
| APX-gwd1-graardor-smash-damage | MELEE 0-4,000, never misses | "extreme, heavy damage" |
| APX-gwd1-graardor-smash-window | Fists down 7 ticks | Unpublished |
| APX-gwd1-graardor-rock-timing | First wave at tick 5, every 2 ticks | "Shortly afterwards" |
| APX-gwd1-graardor-rock-scaling | +4 rocks per extra player | "The more players there are in the arena, the more rocks will fall." |
| APX-gwd1-graardor-rock-shadow | Fall/impact 2 ticks after the shadow | Matches the 1,180 ms frame sound of seq 19877 |
| APX-gwd1-standunder-type | 250 hard typeless | Type unpublished |
| APX-gwd1-zilyana-choice | Melee : magic 1:1 | Unpublished |
| APX-gwd1-zilyana-bind | Bind 3 ticks | Her pages give no duration |
| APX-gwd1-zilyana-blood | +10 %/stack, cap 5, 1 stack per 3 blood-spell hits | "stacks (to a cap)" |
| APX-gwd1-zilyana-storm-lifetime / -bounce | 3 strikes, bounce radius 2 | "randomly bounces around the chamber" |
| APX-gwd1-kril-choice / -smash-rate | Weights in section 4 (K-1, K-3) | "equal amounts"; "more frequently if ... using prayers"; ACH "roughly 20-25 seconds" |
| APX-gwd1-kril-poison | Poison on 20 % of magic hits | Carrier unpublished |
| APX-gwd1-kril-special-rate | 20 % per in-reach HM turn | Unpublished |
| APX-gwd1-kril-charge-damage / -pause / -wall | 1,000-4,000 typeless; 3-tick pause; 500-2,000 self-damage | "moderate damage", "brief pause", "take some damage" |
| APX-gwd1-kril-enrage-cadence | Cleave every 2 ticks | "whenever he attacks" during roughly 8 ticks |
| APX-gwd1-cry-rate | 10 % per attack | Unpublished |
| APX-gwd1-public-respawn | 120 ticks in the public room | No published time (DECISIONS #12) |
| code: `Native950BGwdGeneralJournal.LIFETIME_TICKS` | Book scenery kept 200 ticks | The wiki says only that it shows to players who have not taken it |
| code: K'ril PD message | "K'ril Tsutsaroth slams through your protection prayer, leaving you feeling drained." | Legacy wording; KTS says it was reworded without quoting the new text |
| code: K'ril `SPIKE_CAST_TICKS` 2, `CHARGE_LIMIT_TICKS` 24 | Spikes appear 2 ticks after the slam; a charge ends after at most 24 ticks | Unpublished (24 is a safety cap) |
| code: stomp cadence | One stomp per attack-speed interval while someone stays under | "Running under ... will result in" (frequency unpublished) |
| master (unchanged): HM bodyguard interval | 120 ticks after death | HM: "spawn at set intervals ... significantly faster" |

## 8. LIMIT rows (cannot be shown faithfully; nothing is faked)

| item | why |
|---|---|
| 30/15/5-minute instance warnings | The text is unpublished (wiki and legacy). The 861 countdown shows the remaining time exactly. |
| 861 on/off setting (Information windows) | The settings entry is not bound on this client build; the timer always shows, matching "Boss timers will now always show by default". |
| Zilyana's Ultimate Death bar ("a bar will appear above her that begins filling") | No cache evidence for which headbar this is; the 17-tick window and outcomes are implemented. |
| K'ril charge/enrage run renders 2827/2828 | There is no framework route to override an NPC's render; he runs via `setRun`. |
| Bodyguard LP 5,475 | Engine HP units of 10 make it 547.5 -> 547/548 engine HP. |
| Steelwill "may not detect the player immediately" from the north wall | Bodyguards use the framework's arena aggression; the detection range is unpublished. |
| K'ril killed by his own spikes | The self-damage hit has no player source; kill credit follows the damage roster as for any other kill. |
| Prayer destruction "black gas" visual | No spot animation could be bound with evidence (UNBOUND). |

## 9. Shared / family / framework insertions (every one; all marked `// BOSSAUTH gwd1:` or `/* BOSSAUTH gwd1 */`)

GWD1 family files (I own them; Kree'arra is the zaros agent's guest and its behaviour is unchanged):

- `Native950Gwd1Encounter.java`: `final class` -> `class` (my subclasses replace the role-0 callbacks of factions
  0/1/3), plus the field `Family.brain`.
- `Native950Gwd1HardMechanics.java`: one line in `begin()` delegates to `family.brain.beginSpecial` when a brain exists.
  Kree'arra has no brain, so its path is byte-identical.
- `Native950BGwdGeneral.java`:
  - `spawn` uses `Native950BGwdGeneralEncounter.create(family,i)`. Kree'arra and every non-general role still get
    `new Native950Gwd1Encounter`.
  - `objectIds` / `acceptsObject` / `useObject` route the lore-book scenery for factions 0/1/3.
  - One line in the constructor registers `;;nxt boss gwdfx`.
- `Native950Gwd1Loot.java` (mixed EOL; in-line edit only): factions 0/1/3 place the per-player book scenery instead of
  the ground journal. Kree'arra keeps the ground journal.
- Tests: `Native950BGwd1Acceptance` and `Native950Gwd1LootTest` (see section 10).

Framework files (minimal, additive):

- `Native950Session.java`: the region-music lambda is wrapped by `Native950BGwdGeneralMusic.track(player, ...)`. That
  returns Bandos Battalion only inside Bandos's Stronghold; everywhere else the incoming track is returned unchanged.
- `Native950BossInstances.java`: `static List<Session> live()` (a copy of the live list).
- `Native950BossInstanceUi.java`: the 861 timer and collection-log route. This is my assigned framework item (section 1).
- `Native950Interactions.java`: one line before the boss-hook button dispatch routes 861:6 (only for a member whose
  timer is shown).
- `Native950Beasts.java`: `openBossLog(int log)`, used only by that route.
- Shared data tables: none. Only my bosses' `resources/native950/bosses/<key>/` files changed:
  - `attacks.tsv`: new in all three.
  - `presentation.tsv`: appended rows.
  - `general-graardor/drops.tsv`: the effigy row.
  - `kril-tsutsaroth/charms.properties`.

## 10. Tests added / changed, results, negative control

New:

- `Native950BGwdGeneralAuthenticityAcceptance`: real sessions, ISAAC-encrypted door, 1591, NPC, ability-bar and 861
  input, decoded frames.
  - 24 scenarios, 162 checks; branch PASS.
  - Against master (classes `out/base`, master resources and data): 23 of 24 FAIL, each at its own check:
    - T1: no IF_OPENSUB 861.
    - T2 and T3: no timer shown.
    - G1: no ranged animation at range.
    - G2: no voice.
    - G3: respawn 126 ticks, not 45.
    - G4: no 3863.
    - G5: the player 2 tiles off the band is hit.
    - G6: no lasting boost.
    - G7: no Bandos Battalion.
    - G8: the bleed is not cleared ("1 left").
    - Z1-Z5: wrong target, wrong wall, no drop, no aimed Lightning, no message.
    - K1-K5: no YARR on an active prayer, no 6-tick stomp, no red notices.
    - R1: no scenery.
    - P1: no preview command.
    - H1 ("no boss hook failures") passes on both.
  - The `GWD1_ONLY=<ids>` environment variable runs a subset.
- `tests/modern947/Native950BGwdGeneralAuthenticityTest`: 7 JUnit tests - citations/APX flags, wiki numbers, seeded
  selection frequencies, front/under geometry, timer varp arithmetic, the Bandos area, and the reward rows.
  Master: the class does not compile there (it uses the new encounter/music classes). Its reward checks fail against
  master's data (no HM effigy row; K'ril's charms equal Graardor's).

Changed (the behaviour each one pinned was inauthentic):

- `Native950BGwd1Acceptance`:
  - Smash: damage-taken is now checked as 100 % at the shout and 125 % from the fists-down tick. Master read 125 at the
    shout.
  - The special sequence must end after 17 ticks (7 rock waves), through the new encounter.
  - The charge loop allows up to 30 ticks of a walked charge (was teleport steps).
  - Spikes must be present at 16 ticks and gone at 17 (was 10).
  - The Kree'arra checks are unchanged and pass.
- `Native950Gwd1LootTest`: the ground-journal assertion moved to Kree'arra (faction 2). Factions 0/1/3 must not drop a
  ground journal, because their books are scenery.

Results on the final build (`cbb9ba7`):
- `Native950BGwdGeneralAuthenticityAcceptance`: PASS (24 scenarios, 162 checks).
- `Native950BGwd1Acceptance`: PASS (135 checks).
- The five framework acceptances: PASS. Seam: its known first error.
- JUnit: 3,733 run, the 6 master failures only.

The broader related gate (Beasts, Death's office, navigation, UI, achievements, Heart, approach, music, KBD; 21 PASS + 3
known failures) ran on `a32f5b5`. That build has the same production code apart from K'ril's 33 -> 34 tick constant and
a test accessor.

## 11. What still differs from the wiki, and why

- Everything in sections 7 and 8.
- HM Graardor's maxima: the wiki's HM numbers belong to another boss, so master's values stay (APX).
- The Glory/Notes/Tale books persist for an approximated 200 ticks. The POH bookshelf replacement mentioned on the item
  pages is not part of this pass.
- Project-wide rare-drop-table gaps found while verifying the three drop tables against the Bucket. These tables are
  shared, not mine; see REQUESTS.
  - Missing RDT items: Vecna skull, Blurberry Special, Hazelmere's signet ring.
  - Unmodelled drops: Saradomin's hum, furniture plans, Femur, Mimic.
  - RDT quantity drift: Golden dragonfruit seed, Primal stone spirit, White berries.
- The 1591 window, KC spending and the altars were already correct (DIALOGUE-UI) and were left alone.

## 12. Live-check list (local connection, `;;nxt` dev commands)

1. `;;nxt boss general-graardor tp` (likewise `commander-zilyana`, `kril-tsutsaroth`) -> the lobby. `;;nxt boss <key>
   status | kc | reset` show the battle, kill counts, or clear saved rows.
2. Entry needs level 70 in the room's skill and 40 faction KC. Open the Big door (Graardor 26425, Zilyana 26427, K'ril
   26428) -> "Private encounter" -> the 1591 window (Hard mode, spawn speed) -> Start.
3. Timer: 861 appears top-left in its layout slot, showing 59:xx and counting down. "Collection log" opens Beasts with
   the boss's log. Leaving through the altar removes the window.
4. In a fight:
   - `;;nxt boss gwdfx cry <0-9>`: a cry with its voice.
   - `;;nxt boss gwdfx shockwave` (Graardor): 17391 + projectile 1200.
   - `rocks`: 3863 then 3862.
   - `drop`, `wall`, `storm` (Zilyana).
   - `yarr`, `charge`, `crash`, `slice` (K'ril).
   - `special <1-3>`: the real hard-mode special; it damages you. Graardor: 1 mad, 2 protect, 3 smash + rocks.
     K'ril: 1 charge, 2 spikes, 3 enraged. Zilyana: 1 = Lightning, hard mode phase 2 only.
   - `seq <id>`: any allow-listed sequence.
5. Natural checks:
   - Graardor shoots 1200 when you stand away from him.
   - Fastest spawn speed: about 27 s between death and respawn.
   - Bandos Battalion plays from the stronghold door onwards.
   - A unique drop leaves the lore book as scenery that only players without the book see.
   - HM K'ril: red notices, 6-tick stomp, spikes for 10 s.
   - HM Zilyana: drops from the ceiling; bolts on players' tiles that move.

## 13. REQUESTS / notes for the coordinator and zaros

- Coordinator: the shared rare-drop table gaps listed in section 11 need an owner. They affect every RDT boss, not just
  mine.
- zaros: Kree'arra still runs on `Native950Gwd1Encounter` / `Native950Gwd1HardMechanics` exactly as on master. To give
  Kree a per-boss encounter, subclass `Native950BGwdGeneralEncounter` and add `case 2` to
  `Native950BGwdGeneralEncounter.create`. `Family.brain` then routes `HardMechanics.begin` automatically. The journal
  stays a ground item for faction 2 until `Native950BGwdGeneralJournal.BOOKS[2]` is filled in. Kree's wrapper loc in
  the 75464-75466 block is not verified by me.
