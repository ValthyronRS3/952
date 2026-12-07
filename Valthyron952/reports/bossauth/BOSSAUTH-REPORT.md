# BOSSAUTH: authentic major boss fights (4 Oct 2026)

User request: "spawn 12 opus 5.5 max effort agents to work on boss encounters. the goal is to make all fights authentic.
the rs3 wiki can be referenced for boss information. all mechanics, UI elements, special effects, audio, and calculations
should be authentic. give each agent 3 bosses to focus on. focus on major boss fights."

## Method

- 12 agents, one git worktree each (scratch repo `temp/bossauth/repo`, base master cc911e5 = live after DIALOGUE-UI).
  Family owners kept shared family files conflict-free (GWD1, Heart of Gielinor, Rasial's Citadel, Sanctum of Rebirth,
  elite dungeons); everything outside a family was a small marked insertion (`// BOSSAUTH <agent>:`).
- Rules (temp/bossauth/AGENT-BRIEF.md): the current RS3 wiki wins every contradiction; every id comes from the 950 cache
  with evidence (no invented ids); every number is a row of `resources/native950/bosses/<key>/attacks.tsv` with page,
  section, revision id and a verbatim quote. A number the wiki does not publish is flagged `APX-...` (APPROXIMATED); what
  the engine or client cannot show is a LIMIT, and nothing is faked.
- Proof: each agent wrote authenticity acceptances that drive the real client protocol (encrypted input, real ticks,
  decoded frames: NPC/player info, projectiles, voice, music, varps, interfaces). Each one was also run against the old
  code (negative control): its scenarios fail there by name.
- The per-agent reports (`agents/<agent>-report.md` next to this file) list every change with the before/after state,
  the evidence, the test, and a live-check list with the `;;nxt` commands.

## What changed, boss by boss

| Agent | Boss | Main changes |
|---|---|---|
| gwd1 | General Graardor | Ranged shockwave when you stand away (projectile 1200). Ten voiced battle cries. Hard mode: stand-under 250 + bind checked every tick; Mad gives a lasting +10 % accuracy; Protect and Smash clear player bleeds; Smash hits the 3x3 in front, then 7 rock waves (3863 -> 3862) follow the target. Bandos Battalion in the stronghold. The Glory of General Graardor is per-player scenery. HM effigy 1/462. |
| gwd1 | Commander Zilyana | Targets the nearest player, then the top damager. Lightning wall only on a hit. Blood-spell enrage stacks. Voiced cries. HM ceiling-drop respawn; HM Lightning bolts start on and follow players. |
| gwd1 | K'ril Tsutsaroth | Prayer destruction keys on active prayers (not prayer points), with the 20 s grace. Voiced cries + YARR. HM stomp binds 3.6 s; the three red HM notices; Charge runs to the wall and hurts him; spikes last 10 s; his own charm rates. |
| gwd1 | every timed boss instance | **Instance timer (interface 861)** in its layout slot with the client's 59:xx countdown and its "Collection log" button. 1591 spawn speed is honoured: Standard 72 s, Fast 50 s, Fastest 27 s. |
| zaros | Nex | Intro with the four calls; 24 voice lines. Spells land with their projectile (every projectile was refused before). Poison works (it threw on every roll). Zaros phase max 5,500; Blitz/Reaver heal once per attack; Embrace Darkness only in melee range; Ice Prison on impact; Contain drops her target; mage soft cap 80-100 %; Blood-phase opener rule; Wrath burst. |
| zaros | Nex: Angel of Death | Transcript-exact shouts with 18 non-overlapping voice lines; transcript messages and colours; Praesul death line; Enrage debuff icon with stacks; arena music (Prelude, then the fight track); crystal poison fixed; Icicle Slam mobility lock; Praesul abilities and animations from the cache (Impact and Wrack removed). |
| zaros | Kree'arra | Tornado impact only on the magic tornado; death spot. |
| heart | Vindicta & Gorvek | Hurricane cadence; one fire-wall hit per tick where walls cross, grace ticks at a wall's ends; fly-away breath aimed when breathed; HM phase-3 flight; kill jingle 21488. |
| heart | Helwyr | Gas binds 2.4 s once per 4.2 s (players were stuck for the whole cloud); HM rake 6,000-7,000 + protection-only prayer disable 4.8 s; filterable bleed message; "YOU. WILL. BLEED!"; alphas outlive him ~3 s; HM barrage: he keeps chasing. |
| heart | Twin Furies | Typeless damage does not lower the shared pool; HM Surge disables protection prayers 4.8 s and reflects; Rain Death attackable until take-off; Burn Phase timings + the orange bar; lava bombs bounce randomly; the blue bomb is reflected or homes in once. |
| heart | all four Heart generals | Instance music (Dragon Rider, Helwyr's Hymn, Song of the Furies, Gregorovic); boss timer player max 1; spawn speed. |
| telos | Telos, the Warden | So Much Power only at a special slot; phase 3/4 special-skip rules; Hold Still timing from its animation; stomp disables protection prayers 4.8 s with the debuff icon; uppercut aims at the marker; tendrils drag only beyond your weapon's range (+ an arena-edge crash fix); red stream +30 % on every attack; barrage can miss and is prolonged by the black stream; virus every tick; invented chat lines removed; phase-4/5 golem rules; "Anima" music; colourblind buff entries; post-kill teleport opens the Trove; Soothsayer Sybil's transcript dialogue. |
| telos | Gregorovic | Range 8 for two autos, then 2; glaive danger tiles; spirit lines; "I'm so lonely."; mania speed-up; 18 s poison with the filterable message; his music track. |
| telos | TzTok-Jad | TzHaar-Mej-Jal's chathead lines at wave 1, wave 63, victory and after leaving or dying. |
| vorago | Vorago | The transcript's face dialogue with chat heads (first meeting, eligibility, hard mode, impatience, group wipe); the accept message; the face disappears during the fight; swipe only when adjacent; red-bomb formula in The End; Destroy Tank chases; destroy phase 25,000 per player; enraged Scopulus every 2 ticks and the anticlockwise HM pairing; random blue/red corners; clone skip; Vitalis-week push; HM phase-9 clones; finale TeamSplit boxes; the strip's edges kill (the west edge was a wall); maul pieces bleed every tick with the message; team Cheer emote; Omens unlock line; "Vorago" music in the borehole; unarmed players no longer crash the clone summon. |
| vorago | Raksha | Narration no longer sent as chat; "Apex Predator" music. |
| vorago | Dagannoth Kings | Ten Spinolyps (prayer drain, poison, dive and re-emerge); Supreme/Prime launch, projectile and impact effects; each player sees the bar of the King they fight. |
| solak | Solak | Melee range 20 and shatter radius from the target; phase 1/2 rotations; unattackable window; Nature's Blessing dome holds 3 charges; conscience 100,000 LP; Burst of Nature every ~28 s; sigils in any order; Earthen Seed zones arena-wide + Bladed Dive reset; every transcript line (overhead + coloured chat); Blight messages; after-battle Talk-to; the second HUD bar (interface 1185); music mvt.1/2/3; cache animations; Solak no longer glides during specials. |
| solak | Legiones | Abilities strictly below 75/50/25 %; Quartus's pull on top of his cadence; Sextus's bolts persist until three; the second strike lands on the tile you clicked. |
| solak | Flesh-hatcher Mhekarnahz | Shouts in the chatbox; coloured completion lines; transcript kill-count line; ability bar and sac timer bars; fight music. |
| araxxor | Araxxor / Araxxi | Enrage rules (only when minions/eggs are hit); egg bombs (5 targets, eggs near him, also on the darkness path); acidic spiders now move (they never could), walk/run at random and blast for 32,000; highly acidic spiders absorbed only under him; held acid returns at phase 3; phase-2 minion cadence; noxious fumes; Cowardice; Araxxi's special priority; +20 % only after her corpse is searched; pet rules; transcript texts; Cocooned corpse victim count; Ironman public refusal; "Webbed Feat" music; a reflection overflow crash fixed. |
| araxxor | The Magister | Ten voice lines; Soul siphon and Shadow step from the cache; siphon interrupted by melee ultimates; Soul drained / Corrupted debuffs; music; journals, triskelion, effigy. |
| araxxor | Corporeal Beast | Cache melee/magic animations; devour; exactly five sub-orbs with landing effects; core chance rises as he loses LP; sigil table 1/256; gem table rolled 10 times; 13 charms; effigy. |
| citadel | Rasial | Death Spark / Shadow Step disable overheads 2.4 s with the debuff icon; phase-4 eruptions are Necromancy (prayer halves them); 1591 window with practice; he respawns per spawn speed; every line in chat + voiced; "Immune" hitsplat; "The First Necromancer". |
| citadel | Hermod | "Immune" hitsplat; smash lines in chat; "The Spirit of War". |
| citadel | Zemouregal & Vorkath | 1591 window (Story / Normal / Hard); Vorkath's linked second bar; "Power: n%"; Empowerment debuff with stacks; 32 voiced lines; transcript siege lines (invented broadcasts removed); Necromancy taunts; "Battle of Forinthry"; the statue's and Sofia's transcript texts; unclaimed-loot and nexus pop-ups. |
| sanctum | Nakatra | The Shadowsands drag no longer wipes the fight (duo kill counts were lost); 26 voice lines; chat rows; Divine Protection buffs; music; one KC line; adrenaline bar and scarab/howl bars. |
| sanctum | Kezalam | Invented revive line removed; coloured yells; music; adrenaline bar; scarab and Moonstone Prison bars; obelisk timer in the HUD. |
| sanctum | Rise of the Six | Cited numbers; rotation rules (Ahrim's pits/Telejump, turret order, Throw stalls, Guthan's throw, revival spin); 1591 window; "The Price is Wight"; victory cutscene; one shared collapse timer; revive bars; special and auto animations; Ahrim's Flight lands; Wall Slam. Sanctum plaza music. |
| fronts | Kalphite King | One form change per anti-safespot episode (he flickered every tick); invented Dig chat removed; "King of the Desert"; Beetlejuice removal messages; clue and effigy tertiaries. |
| fronts | Kerapac | 18 voice lines; transcript chat colours; "ALL. IT'S. POWER." (sic); "The Cursed Warrior"; Warp Time buff. |
| fronts | Arch-Glacor | The retail lobby: setup panel 865, six channellers with Toggle mechanic / hard mode, Enter opens 1591 on the right struct (37267 / 41050 HM), "Use last custom enrage", the Frozen Chest; channeller transcript lines with 257 voice takes; cores cut 98 % by the live barrier; Hoary Chill every 0.6 s; Freezing Blood; boss bar "Normal" / "Enrage: n%"; arm-swing autos; "Arch-Nemesis" / "The Glacor Front"; rewards (one drop at 0-1 mechanics, charms, noted gems, Hydrix tips, sealed master clue); KC and unlock lines. |
| zamorak | Zamorak, Lord of Chaos | Transcript entry menu + the 720 enrage window; Escape confirmation; red/grey secondary bar; phase-7 charge bar; warning colours + pop-ups; 19 voice lines; "Holy Zamorak"; buff-bar entries; phase-7 stacks reversed; Adrenaline Cage hits only its target; Decimate stuns = players in the arena; one KC line. |
| zamorak | Amascut, the Devourer | Transcript private-encounter menus + 720 enrage list + 1591; join/rejoin texts; "Amascut's Vision"; 48 voice lines; colours and pop-ups; phase 6/7 lines; completion time + KC line; Divine Protection revives on the spot with Recently Resurrected / Resurrection Sickness; buff-bar entries; Shadow Tear is one explosion after 9 s; Lone Soul line. |
| zamorak | Queen Black Dragon | Summoning refusal text; portal Investigate dialogue; rewards-chamber portal; "Awoken"; chat colours; tortured soul lines; extreme-breath centre columns; invented texts removed; Brandish (royal crossbow) texts. |
| elite | Temple of Aminishi (Seiryu, Guardian, Masuta) | Transcript lines (overhead + chat); Deep breath safe strip; hands outlive the knock-down; climb damage lands on landing; black hand shadow pool; Talk-to; a freed run is not resumed; section music and boss tracks. |
| elite | Dragonkin Laboratory (Black Stone Dragon, Astellarn, Verak Lith) | Lines and ability reactions; cache animations; invented messages removed; Shadowfire Spiral 20 s with no 260k cap during it; solo cycle; random anima bomb; hand slam lines and orthogonal melee; auto maxima; Astellarn pulsar by dungeon head count; Verak Lith speed 6, 4,000 autos; music. |
| elite | The Shadow Reef (Ambassador, Leviathan, Taraket) | Monologues; random fragment quote; phase-2 final rotation; phase-3 and death lines (music cleared for the death monologue); ability reactions; flame and black-hole bars; Leviathan pools bind; Taraket 3,000 autos and lines; reef Seiryu Talk-to; music. |

## Bugs found and fixed (broken, not just inauthentic)

- Nex, Fumus and Nex: AoD poison threw an exception on every poison roll, which also aborted the rest of that attack; nobody was ever poisoned.
- Every Nex and AoD spell projectile was refused by the presentation allow-list (SPOT rows instead of PROJ rows).
- `Native950NexAcceptance` (failing on master) passes again (Dig Site gate, 1591 entry).
- Nakatra: with every player dragged into the Shadowsands the fight reset its damage ledger and kill clock (lost duo kill counts).
- Araxxor's battle-placed acidic spiders could never move (no chase; Lure did nothing); a reflection above 1,000,000 threw.
- Kalphite King changed form every tick while he could not reach you.
- Arch-Glacor: Enter used a boss-portal struct, the Frozen Chest could not be clicked, unstable cores bypassed the glacyte barrier, charms never reached the player, and 0-1 mechanic kills gave three drops.
- Vorago: nobody could be shoved off the final strip (its west edge was a wall); HM phase 11 placed the team past the strip; an unarmed player crashed the stone-clone summon (Vorago's whole tick was isolated).
- Telos: tendril placement at the arena edge crashed.
- Solak glided during specials (a stale walk path); Helwyr's gas re-bound players every tick.
- The 1591 window's spawn speed was ignored (GWD1 and Heart generals); Rasial never respawned in his instance; the instance timer was an empty stub.
- `Native950BRakshaVisualsAcceptance` (failing on master) passes again.

## Shared and framework changes (additive; a boss opts in)

- Instance timer 861 for every timed boss instance (`Native950BossInstanceUi`), with the Collection log button.
- Boss music: `Native950BossModule.musicTrack/bossMusic`, `Native950BossPresentation.music/musicFor`, the instance spec's
  `music(...)`, and family hooks (AoD, Heart, elite dungeons, GWD1 generals), chained in the session's regional-music
  supplier; new `Region.getMusicNames` rows for boss areas (the regional census test counts them).
- Boss HUD: per-viewer bars (Dagannoth Kings), a linked second bar (Zemouregal & Vorkath), the third-bar colour (Zamorak).
- "Immune" hitsplat (hitmark 324) for Rasial and Hermod.
- Kill-count lines: a module's own line, an identity's `kcMessage` / `killMessage(Hard)`, or none when the module prints
  the transcript's own line; every other boss keeps the generic line.
- Per-boss join texts; a JINGLE presentation kind; boss buff structs without param 8114 can be driven; protection-only
  prayer disables (`Native950BossPlayer.disableProtectionPrayers`, Heart's own helper); Amascut's Divine Protection revive
  hook in `Native950MeleeCombat.playerDied`.

## Still not authentic, and why (cross-cutting)

- NPC force movement: leaps, charges and dives are teleports (no verified route).
- The Extra Action Button (Raksha's Inner Power, Kerapac's Warp Time, Zamorak, Solak, the Z&V ballista): enum 7716 key
  1045 -> struct 40143 -> slots 1477:581/583, but no interface in the cache names that slot. Each boss uses a fallback.
- Boss-side statuses on the combat-target panel (Rasial's stacks, Kerapac's Fury, Zamorak's hexes, Amascut's statuses,
  Nakatra's Devourer's Corruption): the target panel route is not derived.
- Voice-over where nothing ties a speech id to a line (Raksha, Solak, the Ambassador, Taraket).
- Client effects the framework refuses without protocol evidence: player tints (Nex's red glow, Vorago's TeamSplit
  colours), camera moves, skybox changes; headbars and effects with no cache id.
- Generic engine lines with no transcript: "You defeat the <name>.", the instance welcome/expiry lines, the 30/15/5-minute
  instance warnings (text unpublished), the generic kill-count line for bosses without one.
- Numbers the wiki does not publish are APPROXIMATED and flagged in each boss's attacks.tsv.

## Follow-ups (not done in this pass)

- Extra Action Button framework binding (see above).
- Shared rare drop table gaps: Vecna skull, Blurberry Special and Hazelmere's signet ring missing; quantity drift for
  golden dragonfruit seed, primal stone spirit and white berries; Saradomin's hum, femur, Mimic not modelled.
- Place Soothsayer Sybil (npc 22890): the wiki tile 3198,6961,1 is blocked; 3200,6960,1 works.
- Gregorovic tier-3 luck (x0.99 pre-roll); unify the two protection-prayer helpers.
- Framework: `Native950BossCombat` keeps an NPC's walk queue when an encounter holds it (Solak resets it itself).
- POH furniture plans from the Heart generals are left out (wiki rarity "Unknown").
- Raksha's voice-over would need the wiki's .ogg files downloaded to match the cache archives (not done without asking).
- Gate tooling: several achievement acceptances need a second argument (a save root or an output directory) and show
  "FAIL after 0" in gate.sh; they pass when given one (elite, fronts reports).
- Test kit: `Native950QuestAcceptanceKit.kill` heals the player only inside its loop, so a test that leaves the player at
  1 LP (Demon Slayer after the full-force blast) can lose the player to a hit during the approach/click ticks (flaky:
  failed once in the final gate, passed 3 reruns on the same classes).

## Gates

Final gate on the merged branch (classes frozen at d44eb6d, `temp/bossauth/final-gate.sh`, 4 Oct 16:20-17:27):
- Full compile OK.
- 935 acceptance programs: 839 pass; 95 fail with exactly the baseline's first error (the known list of master
  cc911e5, `temp/bossauth/out/known-failing-acceptances.txt`); 1 new failure, Demon Slayer, is flaky (3 reruns PASS on
  the same classes; see Follow-ups). Five programs on the known list now pass: `Native950BNakatraAcceptance`,
  `Native950BRakshaVisualsAcceptance` and `Native950NexAcceptance` (fixed in this pass), Ice Icy and Cooking fourth pass
  (load-flaky on the baseline). Comparison: `temp/bossauth/out/final-cmp.txt` (`tools/cmp_known.py`).
- JUnit: 3,777 run, 6 failures = the baseline's six (Native950CityPopulationsTest x2, Native950BindingsTest x4);
  3,726 baseline + 51 new tests.
- 32 new authenticity acceptances and 11 new JUnit classes; every agent's negative control (its acceptances against
  master) fails by name.

## Sync and deploy

- 129 commits (117 non-merge) from the 12 branches, merged into `temp/bossauth/repo` master; synced into the live
  Valthyron952 tree with `temp/bossauth/sync-to-project.sh` (baseline cc911e5; the live tree had not drifted).
  Rollback backup: `backups/bossauth-20261004` (`ADDED-FILES.txt` lists the new files). Player saves (server stopped):
  `backups/bossauth-20261004-playersaves`.
- The deploy (jar hash, server PID) is recorded in the top entry of `HANDOFF-950.md`. 950OpenSource was not refreshed.
