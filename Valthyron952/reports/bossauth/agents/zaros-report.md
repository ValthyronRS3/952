# BOSSAUTH zaros - report: Nex: Angel of Death, Nex, Kree'arra (4 Oct 2026)

Branch `b/zaros` (worktree `temp/bossauth/wt/zaros`, base master cc911e5): 10 commits d525f1c .. fef380f, 22 files,
+1140/-62. Audit / work list: `status/zaros-audit.md`. Evidence logs (final branch runs + master negative controls):
`status/zaros-evidence/`.

Wiki revisions used (pages cached in `temp/bossauth/wiki/`, revids from the API on 4 Oct 2026): Nex 37152399,
Nex/Strategies 37179727, Transcript:Nex 37075753, Fumus 37145405, Umbra 37146972, Cruor 37148628, Glacies 37143784,
Nex, Angel of Death 37156445, Nex, Angel of Death/Strategies 37188148 (27 Sep 2026, newer than the 26 Sep port's
37083231), Transcript:Nex, Angel of Death 37116205, Kree'arra 37171421, Kree'arra/Strategies 36958467, Poison 37186363;
also Wrack (deleted content), Runic Charge, Template:Prayer effectiveness modifiers, the music pages (Zaros Zeitgeist,
Angel of Death (Prelude), Angel of Death, Armadyl Alliance) and the wiki Buckets `sound_id`, `infobox_buff`, `music`.

## 0. Gates (final, on fef380f)

| gate | result |
|---|---|
| `q_compile_full zaros` | OK (out/zaros-full, 13:53) |
| acceptances: `gate.sh accept --label zaros-final`, 20 programs, logs `out/gate-zaros-final/` | **18 PASS**: Native950BNexAuthenticityAcceptance (69 checks), Native950BNexAngelOfDeathAuthenticityAcceptance (76), Native950BKreeArraAuthenticityAcceptance (9), Native950NexAcceptance (90; **on the known-failing list on master**, fixed), Native950AodAcceptance (65), Native950BGwd1Acceptance (133), Native950AchievementAodAcceptance (1103), Native950AchievementNexMasteryAcceptance (826), Native950AchievementNexVoragoAcceptance (124), Native950AchievementKillCountersAcceptance (3066), Native950AchievementsAcceptance (28244), Native950BossDataAcceptance, Native950BossRosterAcceptance, Native950BossRewardsAcceptance (266), Native950BossWorldAcceptance (23), Native950BossInstanceWindowAcceptance (67), Native950MusicUiAcceptance (2937; Session music hook), Native950BVoragoVisualsAcceptance (159; dev-command registry). **Native950BossSeamAcceptance** keeps its known first error ("boss Thrower#test:boss-thrower.standing failed and was isolated") and its known end (after 90 checks, H31 lodestone gate - identical in every agent's run). **Native950AchievementSoloEntryAcceptance** (known-failing, touches kree-arra) keeps its known first error "FAIL after 0" (the gate passes no save-root argument: AIOOBE); run directly with a save root it fails identically on master and on b/zaros at its first check "Encrypted private entrance waits for native choices" (a pre-1591-window expectation; logs `out/zaros-soloentry/`) |
| JUnit | `junit-gate.sh ... zaros-junit2` (the coordinator's gate.sh-junit equivalent; tests freshly compiled against the final out/zaros-full; same 425 suites as gate.sh's own listing): **3,732 run, 6 failures = exactly the baseline's six** (City populations x2, Bindings x4), no new failure; 3,732 = 3,726 + the 6 new tests. The earlier `gate.sh junit --label zaros-junit` run (JUnitCore 13:54, also on the final classes) gave the same result. Log `out/gate-zaros-junit2/junit.log` |
| `q_check_eol zaros` | **0** rewritten files |
| `git status` | clean, nothing uncommitted, no test artifacts |

Root causes found on master (beyond wiki drift):
1. **Every Nex and AoD projectile was refused**: the presentation tables listed the graphics only as SPOT rows and the facade
   requires PROJ rows (`Native950BossPresentation.projectile` -> `permitted(...,"PROJ",id)`), so no spell projectile was ever
   drawn. (Kree'arra's PROJ rows existed.)
2. **Nex/Fumus/AoD poison threw**: the code passed `Native950BossDot.Decay.WIKI_WEAPON_POISON`, which
   `Native950BossDamage.poison` rejects (`UnsupportedOperationException`). Every successful poison roll aborted the rest of
   that attack's effects (e.g. the Drag) inside an isolated hook failure, and nobody was ever poisoned.
3. **Spells resolved before their projectile**: autos used the instant `f.hit` plus a (refused) cosmetic projectile.
4. **No audio**: no voice line was wired for either Nex; the AoD arena region has no regional track.
5. **Native950NexAcceptance failed on master**: The Dig Site is a native quest now, so the authentic key-assembly gate refused
   the test player, and the private-encounter choice is the 1591 window since DIALOGUE-UI.

## 1. Nex (`nex`)

Grades: CACHE-PROVEN (typed param / script / wiki literal id + cache check), INFERRED (legacy 910 role with a 910=950
identical definition, `player-effect-identities-950.properties`, render-compatible), APPROXIMATED (number unpublished).

| item | before (master) | after (b/zaros) | evidence | test |
|---|---|---|---|---|
| Intro | "AT LAST!" only, attacks at once | "AT LAST!" (17412 + 3353), then "Fumus!", "Umbra!", "Cruor!", "Glacies!" (Nex 17413/17414 alternating, mage 17403 + own spot 3359/3361/3358/3360, projectile 2244 Nex->mage), then "Fill my soul with smoke!"; Nex attacks after it | Transcript:Nex "Initial phase" + "Smoke phase"; cadence 2 ticks per call = APX-nex-intro ("Reduced the length of the intro animation", 14 Mar 2022); ids INFERRED (legacy ZarosGodwars) | NexAuth `intro` |
| Voice lines | none | 24 voice lines (VORBIS_SPEECH_SOUND) with every transcript fight shout: AT LAST 3295, Fumus! 3325, Umbra! 3313, Cruor! 3299, Glacies! 3304, Fill my soul with smoke 3310, virus 3296, There is... 3294, NO ESCAPE 3292, Fumus/Umbra/Cruor/Glacies don't fail me 3321/3307/3298/3327, Darken my shadow 3302, Fear the shadow 3314, Embrace darkness 3322, Flood my lungs 3306, siphon 3317, sacrifice 3293, Infuse ... ice 3303, Contain this 3316, prison 3308, NOW THE POWER OF ZAROS 3312, Taste my wrath 3323 | wiki Bucket `sound_id` names each transcript file's id; **every id checked against the 950 cache**: index-14 JAGA header samples/rate = the wiki file's duration (e.g. 3295 = 3.800 s = File:At last!.ogg). CACHE-PROVEN | NexAuth `intro`, `wrath`; JUnit `everyVoiceLineIsAPinnedSoundRow` |
| Spell delivery | instant hit + refused projectile | `projectileHit` per target; hit and effects resolve when the bolt lands; impact spot on landing: Smoke/Zaros 3371 -> 3373, Shadow 380, Blood 374 -> 376 (splash shares the primary bolt's flight), Ice 362 to every player -> 369 | BOSS-AUTHORING 7/17.3 (effects land with the hit); ids INFERRED (legacy NexCombat) | NexAuth `smokeProjectile`, `shadowProjectile`, `bloodHealOnce`, `iceBolts` |
| Zaros-phase magic | max 1,250 | max 5,500 (prayer 50 % -> 2,750) | Nex/Strategies, Zaros: "up to 5,500 if not protected against" (`const:zarosMagicMax`) | NexAuth `zarosMagic` (5,490 LP lost unprotected; master 1,240) |
| Blood Blitz heal | 600 per damaged target | 600 once per attack | "heals her for around 600 life points per attack" (`const:bloodHeal`) | NexAuth `bloodHealOnce` (+600 with two players hit) |
| Reaver heal | 92 per damaged target | 92 once per attack | "heal her for 92 life points for every successful attack they make" (`const:reaverHeal`) | code (same pattern as the Blitz) |
| Embrace Darkness | once triggered, damage every tick also while away (until 20 t away) | damage only while in melee range; exposure resets after 20 t away | "Players within melee range of Nex for at least five seconds ... 400-700 soft typeless damage every tick ... must remain outside of Nex's melee range for 10-15 seconds"; 20 t = APX-nex-darkness-reset | NexAuth `darknessRange` (master: 550 LP lost while away) |
| Ice Prison | sealed at the cast | stun/bind/prayers-off + icicles when the 362 bolt lands | "shooting an ice projectile at her target. Upon impact, the targeted player will be stunned..." | NexAuth `icePrisonImpact` |
| Contain this! | target kept | Nex drops her target when the icicles land | "Nex generally loses aggression of her current target upon performing this attack" | NexAuth `containDropsTarget` |
| Glacies vs Protect Magic | attack skipped entirely | the cast happens and lands a 0 (auto-retaliate fires, no freeze) | Glacies: "0% hit chance ... if Protect/Deflect Magic is active" | NexAuth `glaciesPrayer` |
| Mage soft cap | always 80 % | reduction rolled in 80-100 % (`mageCap`) | "any excess damage over 1,000 being reduced by 80-100%"; uniform roll = APX distribution | NexAuth `mageCap` (master 1,400 at the 100 % roll); JUnit `mageCapReducesTheExcessByEightyToOneHundredPercent` |
| Soft caps | inline | `softCap` (numbers unchanged) | "a 6,000 damage hit would be reduced to 5,500"; "a 6,000-damage hit would be reduced to 3,000" | JUnit `nexSoftCapsReproduceTheWikiExamples` |
| Blood opener | "last Shadow special was Darkness" (Darkness is always followed by a trap, so almost always Sacrifice) | Siphon whenever Darkness was used in the Shadow phase | "Nex will start off with blood siphon if embrace darkness was used during shadow phase" | NexAuth `bloodOpener`; JUnit `phaseOpenersFollowThePreviousPhase` |
| Siphon heal window | 8 t (legacy) | 5 t = sequence 17409's own length (2,700 ms) | "If attacked in her summoning animation, any damage dealt will instead heal her"; 17409 = 2.7 s (cache). APX-nex-siphon (17409's role is legacy-inferred) | mastery acceptance `fullBlood` |
| Shadow miss follow-up | absent | on a missed shadow bolt, 50 % chance of an unavoidable ranged hit up to 50 % of the max | "occasionally, a second, unavoidable hit immediately takes its place, dealing even less damage"; both 50 % = APX-nex-shadow-follow-up | code (`onMiss`) |
| Approach to melee in Smoke/Shadow | never (only phases 3-5) | also in phases 1-2 when melee is the target's weakest defence (melee affinity above ranged and magic), 25 % per attack | "During the first two phases, she will only do this if her target's melee values are lower than their ranged/magic values"; 25 % = the existing APX | code |
| Poison | threw on every roll (never applied) | 360 every 17 t, linear (Fumus 300) | infobox "poisonous = 360"; Poison: "it strikes every 10 seconds"; Fumus "about 250-350" (APX-nex-fumus-poison) | NexAuth `smokePoison` (360 LP 17 t later; master throws) |
| Drag | - | stays rolled with the cast (as master's instant hit did) | "Nex's magic attack has a chance to drag a player towards her"; 20 % unchanged (APX) | NexMastery (unchanged test passes) |
| Wrath | damage only | + burst: 2261 to seven points 2 tiles out, 2260 to the south-west | legacy Nex.sendDeath; INFERRED | NexAuth `wrath` |
| Soul Split | heal only | + orb: spot 2264 on the target, projectile 2263 back to Nex | legacy sendSoulSplit; INFERRED | code |
| Blood Sacrifice failure | heal + damage | + 17414 / 3375 on Nex | legacy; INFERRED | code |
| Darkness re-trigger | text only | + 17412 / 3353 and its voice | INFERRED | NexAuth `darknessRange` |
| Spell effects on melee | prayer drains and the Ice bind also on melee hits | Shadow/Blood/Ice drains and the Ice bind come with the spells only | Strategies: the drains/bind are properties of the phase spells | code |

Numbers kept and re-verified: LP 200,000, level 1001, accuracy 2,023, armour 1,924, affinities 40, speed 4 (profiles.tsv,
37152399); thresholds 160k/120k/80k/40k; Zaros heal 33,333; Soul Split 2,500 x 3; shadow trap 50 % max LP after 2 t; ice bind
4 s; prison 6,000-8,000 hard typeless after 6 s; Contain 3,500 hard typeless + 3 s; sacrifice 7 tiles / 4 s / max-LP heal /
10 % / prayer halved; Wrath ~4,000 5x5; mages 10,000 LP, max 700/800/900/1,000, speed 3; reaver 7,400 LP max 370 speed 5.
Rewards (ids checked by name in `dumps/items.txt`): unique pre-roll 6/128 (18 x 1/384), 128-weight main table, RDT 1/50 x2,
emblem 1/50, Followers, clues, wings 1/500, charms, pet 1/2000 t400 - AUTHENTIC. Music Zaros Zeitgeist - AUTHENTIC.
Access: unchanged (only its acceptance, section 7).

## 2. Nex, Angel of Death (`nex-angel-of-death`)

| item | before | after | evidence | test |
|---|---|---|---|---|
| Shout texts | Strategies paraphrases, some invented | Transcript-exact: "The elements, they call to me", "WITNESS THEIR RAW POWER", "The stones, they empower me", "Taste the true power of a blood sacrifice", "Let the shadow engulf you. Give in to it", "Feel the smoke flow all around you. LET IT CONSUME YOU", "Even I cannot control the element of smoke, let us see if you can", "You... Stay...", "DOWN", "Noooo..."; phase 2 = three lines + "Not just I have mastered the elements. Feel the wrath of those who have bent it to their bidding" at the amalgamation spawn; phase 3 = three lines | Transcript:Nex, Angel of Death 37116205 | AoDAuth `lockdown`, `orbs`, `reaverSacrifice`, `phaseTwo`, `phaseThree`, `smokeBlades`, `unstableSmoke`, `icicleSlam` |
| Voice | none | 18 lines; multi-line speeches are queued so voices never overlap (each line waits for the previous voice's cache duration) | Bucket sound_id + JAGA duration check; **"Feel the uncontrollable nature of it overcome you" = 21921** (5.835 s = the wiki file); the Bucket also gives it 21926, but 21926 is 5.600 s = File:21926.ogg, the blood-sacrifice line (wiki data error) | same scenarios |
| Messages | some invented / altered | transcript text and colour (#EB2F2F): "Nex begins to summon forth her mages.", "Nex has marked you to take the full force of the elements." (no invented "Reach the shield at the centre!"), "The shield blocks most the damage, but you feel the elements boiling up inside." (sic), "Ice begins to form at your feet, locking you in place.", "An icicle falls from the ceiling, pinning you in place.", virus "You feel the effects of the virus drain your prayer." + "The virus drains your prayer slightly!"; new: "[Player] has unleashed the power of the unstable smoke.", "The sheer power of the smoke breaks through your defensive abilities!", "The sheer force of the pillars smashes through your Immortality effect!", "Nex is currently being shielded by the crystals contained within the pillars.", "Nex has begun directing her full attention to someone else.." | Transcript | AoDAuth `mark`, `shield`, `icicleSlam`, `unstableSmoke`, `enrage` |
| Praesul death | invented "<mage> has fallen (n of 4)." | "<col=mage colour>Name</col>: Master, I have failed you..." to the arena (Umbra #b026ff, Glacies #00ffff, Cruor #d30000, Fumus #d3d3d3 silver) | Transcript "Killing one of the Praesul"; patch 25 Mar 2019 "shout and message in your chatbox"; Fumus silver 7 Apr 2026 | AoDAuth `praesulDeath` |
| Enrage debuff UI | stacks only server-side | buff-bar icon struct 35817 + stack number varbit 34871 + clear message after 30 s | wiki infobox_buff "Enrage (Nex, Angel of Death)" id 35817 = cache struct 35817 (8109=1, 8110=1); client script 11077 case 35817 reads varbit 34871 (varp 6774 bits 0..15). CACHE-PROVEN | AoDAuth `enrage` |
| Melee prayer drain | none | 20 points per landed melee hit | "it drains prayer points and adds one enrage stack"; amount = APX-aod-melee-prayer-drain | AoDAuth `enrage` |
| Arena music | silent (region 11292 has no track) | "Angel of Death (Prelude)" (1372, archive 29154) before the fight, "Angel of Death" (1373, archive 29106) once it starts; both unlock on entry | music pages (hints "unlocks prior to fight" / "during fight"); update 22 Jul 2019 "The two music tracks for Angel of Death are now unlocked on entry to the arena." | AoDAuth `music` |
| Crystal poison | threw (same bug as Nex) | 1,600 every 17 t, linear | "deals around 1600 damage per poison hit at maximum"; infobox "poisonous = 1600" | code (shared fix) |
| Icicle Slam mobility | absent | Surge/Escape/Dive locked 25 t | "Surge, Escape, Dive, and Bladed Dive are placed on a 15 second cooldown" | AoDAuth `icicleSlam` |
| Praesul abilities | Combust, **Impact**, Chain, Wild Magic, Asphyxiate, Omnipower, Metamorphosis, Freedom, **Wrack** | Impact and Wrack removed | 950 cache NPC 24010-24013 param 2817 -> enum 12097 = Metamorphosis, Omnipower, Asphyxiate, Wild Magic, Combust, Runic Charge, Chain, Freedom (wiki infobox: the same with Wrack); Wrack page "Deleted content", removed 2 Mar 2026, its struct 14725 is now Runic Charge | code |
| Praesul animations | legacy 18452 / 18394 / 18370 / 18355, block -1 | cache: Combust 35842 (+ impact spot 8170 = struct 14729 p2933), Asphyxiate 18392, Omnipower 18364, basic attack 18269, block 18292 (profiles.tsv) | NPC p2816 = attack struct 14938; ability p9410 enums keyed by 14938; struct 14938 p2914 attack / p2917 block. CACHE-PROVEN | AoDAuth `praesulCombust` |
| Projectiles | refused (no PROJ rows) | PROJ 3371 (magic auto), 2730, 2729, 3551, 3565 (Praesul) | 910=950 identical; INFERRED | AoDAuth `magicProjectile` |
| Entry | - | players face north | update 1 Apr 2019 "Players now face north when they enter the instance." | code |

Numbers re-verified unchanged: 3,000,000 LP / level 7000 / acc 2,765 / armour 2,765 / aff 55; gates 2.1m/1.8m/600k; magic hits
everyone, main target 100 % and +3 t; lockdown reavers 50,000, sacrifice 50 % split + heal; siphon 3 x 3,500; orbs 300/t;
amalgamations 40,000 + 4,000 on spawn; Praesul 300k / 150k (level 750); 4-9 autos without repeats; smoke blades 2,000 magic;
unstable smoke 37,500 / 14,000; icicle 6 s bind / 9 s stun, 5,000/2,500/1,666, 20k icicle, bleed 2,000 after 6 s;
mark/dome/bomb 3,000 per 2 t; rewards (7 primary, 3 secondary at 8+, wand/core 1/(284n) or 1/10000, codex 1/(36 min(7,n)),
chests 1/1024 in order, 44-weight primary, 13 secondary, books, pet 1/3000 t600, crystals 1/500) - ids checked by name.

## 3. Kree'arra (`kree-arra`, guest in the GWD1 family)

| item | before | after | evidence | test |
|---|---|---|---|---|
| Ranged tornado impact | spot 1196 on every tornado | 1196 only on the magic tornado (1198); the ranged one (1197) has none | legacy Kreearra.sendMagicAttack (1198 + target 1196) vs the ranged branch (1197 only); 910=950 identical; INFERRED | KreeAuth `ranged tornado` (+ positive control `magic tornado`) |
| Death | 17398 only | 17398 + spot 3350 | legacy KreeArra.sendDeath; 910=950 identical; INFERRED | KreeAuth `death` |
| Numbers | - | unchanged, re-verified: 75,000 / 100,000 LP, level 580, melee 1,676 (HM 1,500), tornado 1,080 (HM ranged 3,000 / magic 700), speed 3, acc 1,694, armour 1,132 (HM 1,694), aff 10/10/70/70 (HM 50/50/60/70); bodyguards 10,000 LP, max 900/250/250, speed 5 | Kree'arra 37171421; bodyguard pages | GWD1 acceptance |
| Drops | - | kree-arra/drops.tsv reproduces the wiki rates (hard clue 10/1280, elite 495/128000, Armadyl's Assault 1/64, head 1/500, pet 1/5000 / HM 1/1000 t1000) | Kree'arra drops | - (data unchanged) |
| Music | - | Armadyl Alliance (region 11346 catalogue = wiki) | music page | probe |

## 4. APPROXIMATED rows (unpublished numbers, flagged `APX-...` in attacks.tsv)

| id | value | why |
|---|---|---|
| APX-nex-intro | 2 ticks between intro calls | the 2022 patch only says the intro was shortened |
| APX-nex-siphon | siphon heal window 5 t | = sequence 17409's length (2.7 s); 17409's role is legacy |
| APX-nex-darkness-reset | 20 t away resets the exposure | wiki "10-15 seconds" (17-25 t) |
| APX-nex-shadow-follow-up | 50 % chance, <= 50 % of the max | wiki "occasionally ... even less damage" |
| APX-nex-fumus-poison | 300 | wiki "about 250-350" |
| APX-aod-melee-prayer-drain | 20 prayer points | wiki gives no amount |
| (existing, unchanged) | Nex auto max 1,250 in phases 1-4 | infobox + cache 12500 vs Strategies "around 2500"; Template:Prayer effectiveness modifiers lists Nex as "Unconfirmed/needs testing", so prayer stays 50 % |
| (existing) | drag 20 %, Smoke poison 20 %, virus 2 levels / 5 t / 50 t, Turmoil 25 %, Umbra -2 Attack, approach 25 %, public respawn 100 t | unpublished |
| (existing) | AoD timings (amalgamation 53 t, summon 16 t, orbs 50 t, mark 19+16 t, virus 15/30 t), Praesul ability damage base 2,123, ability choice | see `bosses/nex-angel-of-death/LIMITATIONS.md` |
| (existing) | Kree'arra melee only when "generally not under attack" (= nobody engaged), knockback 1 tile per tornado, HM whirlwinds 2 / align every 8th attack | unpublished |

## 5. LIMIT rows (engine/client cannot show it faithfully, or the trigger is unpublished)

- Nex Blood Sacrifice "glow red": PLAYER_TINT is refused by the framework (`unsupported:PLAYER_TINT`).
- Nex Embrace Darkness screen darkening: no 950 mechanism found (910 used global config 1435).
- Nex No Escape flight: NPC force-movement is not available to bosses; teleport + damage on the corridor.
- Nex deflect curses, "Attacks have a chance to be reflected back": chance/amount unpublished; not implemented (the
  deflected style still deals 0).
- Nex "At the Frozen Door" lines (Transcript, 6 lines, Bucket sound ids 3163-3168): trigger and cadence unpublished; none
  of the 141,163 loc definitions in the 950 cache carries them as a background sound (opcode 78/79 scan), so the client
  does not play them by itself, and the legacy source has no trigger. Not built.
- AoD pop-up warnings (Transcript `{{Pop-up}}`): no pop-up route; only the chat lines are sent.
- AoD passive pillar enrage ("You notice Nex's power is being increased by the nearby pillar.") and its boss status
  (infobox_buff 33226, varbit 34893 from script 11077): rate/effect unpublished and no boss-status route - not built.
- AoD "The shadow becomes unstable and flares up." (orbs) and the mark's whisper sound: trigger / sound id unknown.
- AoD Praesul "Runic Charge" (cache struct 14725): empowers abilities the Praesul do not have; not cast.
- Kree'arra melee attempt "pushed back by Kree'arra's wings": message text unpublished; melee still deals 0.
- Framework `disablePrayers` (`Player.setPrayerDelay`) switches off every active prayer when applied and then blocks only
  protection prayers; the wiki says "disable their protection prayers". Framework behaviour, unchanged.
- Boss kill-count message stays the framework's "Your X kill count is: N." (AoD transcript: "You have killed [n] Nex, Angel
  of Death.") - a framework item.

## 6. Shared / framework insertions (all marked `BOSSAUTH zaros`)

| file (owner) | change | why |
|---|---|---|
| `Native950Session.java` line 159 (framework) | the regional music lookup is wrapped by `Native950AodMusic.track(player, ...)` | AoD arena music; returns the regional track unchanged unless the player is inside an AoD instance (MusicUi acceptance PASS) |
| `Native950Gwd1Encounter.java` (gwd1 family) | two call-sites: `Native950BKreeArra.tornadoImpact(f,victim,style)` replaces `f.graphic(victim,1196)` (line 38); `Native950BKreeArra.died(f)` for faction 2 role 0 (line 54) | Kree'arra presentation; logic lives in `Native950BKreeArra` |

No FRAMEWORK CHANGE. Everything else is in owned files (`Native950BNex*`, `Native950Nex*`, `Native950Aod*`,
`Native950BKreeArra*`, `bosses/nex*/`, tests).

## 7. Tests

Added (real session and ticks, encrypted client input, pinned random, decoded NPC_INFO / PLAYER_INFO / MAP_PROJANIM /
VORBIS_SPEECH_SOUND / MUSIC / VARBIT frames):
- `Native950BNexAuthenticityAcceptance` - 15 scenarios, 69 checks: intro + voices, smoke/shadow/blood/ice projectiles and
  landing timing, smoke poison, Blitz heal once, prison on impact, Zaros 5,500, darkness range, Blood opener, Contain drops
  target, Glacies 0, mage cap, Wrath burst + voice, `nexfx` preview.
- `Native950BNexAngelOfDeathAuthenticityAcceptance` - 16 scenarios, 76 checks: music, arrival voice, lockdown, orbs, reaver
  sacrifice, phase 2/3 speeches, smoke blades, unstable smoke, icicle slam + mobility lock, mark message, enrage buff /
  varbit / prayer drain / 30 s clear, magic projectile, Praesul Combust (35842 + 8170), shield message, Praesul death line.
- `Native950BKreeArraAuthenticityAcceptance` - 3 scenarios, 9 checks.
- `tests/modern947/Native950BNexAuthenticityTest` - 6 JUnit tests (soft caps and mage cap against the wiki's worked
  examples, phase openers, cited constants, every voice id a pinned SOUND row).

Negative control (the acceptances compiled alone against `out/base` + master resources, run from `repo`; final logs
`status/zaros-evidence/*-negative-control-master.log`):
- NexAuth on master: **all 15 scenarios FAIL by name** (incl. the preview: "No registered boss module matches "nexfx""),
  plus the hook check (master isolates the poison throw).
- AoDAuth on master: **all 16 scenarios FAIL by name**.
- KreeAuth on master: both changed behaviours FAIL; the magic-tornado positive control passes on both.

Changed:
- `Native950NexAcceptance` (known-failing on master): completes The Dig Site for the test player (the AUTO quest gate is
  authentic now that the quest is native) and enters through the 1591 window (DIALOGUE-UI); 90 checks PASS.
- `Native950AchievementNexMasteryAcceptance`: not changed (the Drag stays a cast-time roll); PASS 826 checks.

## 8. What still differs from the wiki and why

- Nex phases 1-4 auto damage keeps the infobox/cache max 1,250, not the narrative "around 2500" (the wiki marks Nex's prayer
  effectiveness as unconfirmed); Smoke's "significantly higher damage" is unquantified.
- The unpublished timings and chances in section 4, and the LIMIT items in section 5 (red glow, darkness screen, No Escape
  flight, deflect reflect, Frozen Door lines, AoD pop-ups, pillar enrage, unstable-orb line, Runic Charge, Kree melee
  message, prayer-disable scope, kill-count wording).
- Praesul ability damage is the player coefficient x 2,123 (no NPC ability-damage stat is published).
- Kree'arra hard-mode whirlwind count / cadence / alignment path remain approximations (gwd1-owned mechanics file).

## 9. Live-check list (local connection)

- Nex: `;;nxt boss nex tp`, `;;nxt boss nex status|kc|reset`; private encounter from the Prison Barrier (1591 window).
  Watch the intro (four calls + voices), the spell bolts landing with impacts, the Zaros phase voice and heal.
  Previews (stand in the fight): `;;nxt boss nexfx list`, then `;;nxt boss nexfx <intro|call|smoke|shadow|blood|ice|virus|
  noescape|darkness|trap|siphon|sacrifice|prison|contain|zaros|soulsplit|melee|wrath>`; `;;nxt boss nexfx voice <id>`
  (ids in section 1).
- Nex, Angel of Death: `;;nxt boss nex-angel-of-death tp|status|kc|reset` (Hidden Door, charged frozen key). The Prelude
  plays on entry, the fight track once you interrupt the flowing energy; enrage icon + stack number on the debuff bar after
  a melee hit; `;;nxt boss aodfx <arrival|lockdown|landing|siphon|orbs|smokeblades|magic|melee|virus|icicle|death>`,
  `;;nxt boss aodfx voice <id>`.
- Kree'arra: `;;nxt boss kree-arra tp|status|kc|reset`; ranged vs magic tornado impacts, death spot;
  `;;nxt boss kreefx <melee|ranged|magic|death|align>`.
- `;;npcanim <sequence> [name filter]`, e.g. `;;npcanim 35842 Glacies` (also 18392, 18364, 18269, 18292), to eyeball the
  Praesul's cache animations.

Note: a superseded `gate.sh junit --label zaros-junit-final` run of mine was stopped with TaskStop while stuck in the
class-listing loop; its child shell may still finish on its own and write `out/gate-zaros-junit-final/` (ignore it; the
gate result above is `out/gate-zaros-junit2/`).
