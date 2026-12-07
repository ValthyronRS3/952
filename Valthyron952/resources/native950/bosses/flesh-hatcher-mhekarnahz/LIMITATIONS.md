Current pass (29 September 2026): the pinned retail boss health HUD is now bound with live life points and phase/mode values where supported, with scoped death/reset cleanup. The older blanket HUD/sound framework-refusal statements below are historical. Wired sequences can contain their own sound effects; the current cache audio census found their referenced base archives present, which does not certify audible playback. Boss-specific unresolved UI, animation and mechanic gaps are recorded in protocol-analysis/boss-pass-modern-2026-09-29.md at the workspace root. BOSSAUTH solak (4 Oct 2026): rows L2 (ability bar, sac bar) and the framework KC-wording row are superseded - the ability bar is headbar 43 (NPC param 9115, the wiki screenshot's tan-on-grey bar filled by the four autos), the sac timer headbar 46 (param 9116), the kill-count line is the transcript's "You have killed [number] Flesh-hatcher Mhekarnahz." (identity.properties kcMessage), shouts also go to the chat box, completion lines carry the transcript colours and the track "Flesh-hatcher Mhekarnahz" (1610) plays and unlocks in the fight (temp/bossauth/status/solak-report.md).

# Flesh-hatcher Mhekarnahz - APPROXIMATED and LIMIT rows (BOSSES10, module 144)

Sources: wiki "Flesh-hatcher Mhekarnahz" revid 37152422, "/Strategies" 37088392, transcript 36894228, "Warped flesh sac"
37143085, "Warped Seeker" 37143093, entrance 37117597, ledge 36894221, portal 36894219. Approval ids are self-issued (BOSSES10
brief: APPROXIMATED rows need no coordinator approval in this pass, only a flag and a report entry).

## APPROXIMATED (numbers the wiki does not publish)
| id | what | value used | why |
|---|---|---|---|
| APX-mhek-auto-delay | magic auto / Warped Seeker magic landing delay | 2 ticks after launch | no published projectile flight |
| APX-mhek-square | square telegraph fill, bind/stun length, damage floor, accuracy | 5-tick fill; bind 3 + stun 3 ticks ("a short duration"); 0-4,000 uniform; always hits whoever stands in it | Strategies gives only "up to 4k" and "short duration" |
| APX-mhek-zones | inner / middle / outer geometry and fill | VISUALS pass: the shapes of the cache telegraph models (spot 8918 = 11x11 ring round the 5x5 footprint, 8919 = 17x17 ring, 8916/8917 = 3x17 side strips): inner 1-3, middle 4-6, outer 7-9 on one axis within 6 on the other (the corners are wall blocks; the east column 10 tiles out is in no zone); 5-tick fill each (the fills' 150-cycle sequences); 0-4,000 uniform; the three zones fire back to back | Strategies describes the shapes only ("a square around the boss", "a ring around the middle", "all peripheral edges"); the wiki publishes no numbers, the cache models give the shapes |
| APX-mhek-sac-timer | sac bar | 17 ticks | "approximately 10 seconds" (10 s = 17 ticks) |
| APX-mhek-minion-slot | where the minion phase sits in the cycle; boss behaviour while minions live | cycle AUTO x4, Square, AUTO x4, series, AUTO x4, Minions; the boss does not attack while its minions live and resumes 5 ticks after the last one dies | the rotation table puts "Repeat" and "Minions" after the series without saying how many autos precede the minions; "After every four auto-attacks ... special attack" |
| APX-mhek-minion-tiles | sac spawn tiles; sacs and seekers hold position | (2586,6177), (2598,6177), (2592,6184) | not published |
| APX-mhek-death | boss death -> corpse platform delay | 6 ticks = the death sequence 37209 (180 cycles, VISUALS pass) | not published |
| APX-mhek-tiles | arrival (2592,6153), jump landing (2592,6166), reward-platform arrival (2594,6107), corpse (2589,6110), portal return (2592,6162), Wilderness exit (3355,3756) | chosen from the cache clip map of regions 10335/10336/13370 | no published tiles |
| APX-mhek-loot-weights | Common / Uncommon / Rare weights | main roll: Common 4/91, Uncommon 1/91 (22 common + 3 uncommon rows); Seeker's charm pre-roll 1/256; charms 1/4 each | the drop table publishes only the words (Bucket dropsline has no numbers) |
| APX-mhek-time-format | completion time format | m:ss.t | not published |
| APX-mhek-portal-text | unlooted-corpse confirmation text on the Leave portal | "Leave without looting the corpse?" Yes/No | the portal page says there is a confirmation, not its wording |
| (framework) | KC message | "Your Flesh-hatcher Mhekarnahz kill count is: N." instead of the transcript's "You have killed N Flesh-hatcher Mhekarnahz." | shared Native950BossKillCount text (DECISIONS addendum #3) |

## LIMIT (client-visual or not-native gaps; no server logic hidden)
| id | gap |
|---|---|
| L1 | VISUALS pass (status/v-mhekarnahz-report.md): the boss and Warped Seeker sequences (skeleton 5202), projectiles, impacts, floor telegraphs, slam, summon, sac burst and death are wired; every role is INFERRED (no typed param or script names a role) and listed with a live-check command. Still not drawn: the warped flesh sacs' own sequences (skeleton 5152, the Croesus energy-fungus set 34441-34444: roles unknown), a block/hit reaction (37212/37205 roles unknown; the framework has no hit hook for ability damage), the 21x21 4-tick fill 8913 and the 6-tick 1x1 fill 8915 of the release block (roles unknown). |
| L2 | Ability bar above the boss: CACHE-PROVEN headbar ids 43-46 (NPC params 9114-9117, ScriptVarType 93, config 2/72 definitions on sprites 34020-34030) but the native hitbar bridge admits only bars 0/3/4 (pending ledger). The sacs' blue timer bar, yellow arrows and floor guide marker have no cache id. None is drawn (DECISIONS #5). |
| L3 | Reward interface "FLESH-HATCHER MHEKARNAHZ' CORPSE" is not derived: Take All / Bank All / Abandon All are an options dialogue on the corpse and the ledge (DECISIONS addendum #8). |
| L4 | Defensive abilities named by Strategies (Freedom vs the square stun, Devotion, Debilitate, Resonance) are not native (DECISIONS addendum #4). |
| L5 | Ruinous "Warpbane" susceptibility (extra damage from ruinous weapons) and the Punish trivia are not modelled. |
| L6 | Solo-together debuff sharing ("debuffs (such as a vulnerability bomb) will affect everyone in the instance") is not modelled: each player's copy only knows its owner. |
| L7 | Minimum combat level of the private instance ("was adjusted", value unpublished) and the 1591 instance settings screen are not applied (default private instance, DECISIONS addendum #10). |
| L8 | Christmas Santa hat variant, broadcast messages for the stalker's charm / eye, and the Ocularis Rift title are not built. |
| L9 | Slayer: task credit relies on the shared Slayer tables (Stalker creatures / Creatures of Daemonheim) knowing 30823/32509/32510. |
