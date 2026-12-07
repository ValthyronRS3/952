# Zemouregal & Vorkath - bosses10 report (agent `vorkath`, module 151, key `zemouregal-vorkath`)

Branch `q/vorkath` in `temp/bosses10/wt/vorkath` (base 938dd75). Dossier: `temp/bosses10/status/vorkath-dossier.md`.
Wiki: "Zemouregal & Vorkath" is the encounter ARTICLE (not a redirect), rev 37182386; Strategies 37180371; Vorkath (RS3 page,
no Old School values used) 37182355; Zemouregal (boss infobox) 37186911; transcript 36762013; loot pages 37134134-37134136.

## 1. What was built
| area | built | wiki basis |
|---|---|---|
| Access | Commemorative statue in the Town Hall, Fort Forinthry: cache multiloc 128574 @3310,3563 whose child 128575 is published per viewer (varbit 58376 = 1; Battle of Forinthry treated as complete, DECISIONS #2). Options Inspect (dialogue Story / Normal / Hard mode -> private instance), Join instance (name prompt), Rejoin last instance, Claim loot. The statue is reached from its north-west tiles (route-checked approach hook). | main article "Instance information", statue page 36247519 |
| Must-claim rule | Start / join / rejoin refused while the player has unclaimed rewards: "Players must claim a loot chest before they can attempt to start or join a battle". | statue page |
| Instance | Copy of the Fort Forinthry vale located in the cache (regions 4641/4642/4897/4898 = x1152-1279 y2112-2239, planes 0-3, gate 128389 @1237,2168, ballista 128403 on the wall); arrival inside the fort (pre-staging); up to 10 players; hard mode flag; free, 1 h (framework). | "up to 10 players", "takes place outside Fort Forinthry" |
| Gate | Fort Forinthry Gate 128389: Begin Encounter (everyone in the fort becomes chest-eligible; hard mode moves them straight to the arena) / Exit Instance; while a battle runs its cache "started" form 128390 (Leave Fort / Exit Instance) is overlaid in the gate's slot. Once the bosses are defeated nobody can join the instance (8 Jan 2024 fix). | "Players now have to be present when starting the ... fight via the gate to be able to claim loot"; hard mode "taken straight to the boss arena once going past the fort gates" |
| Siege (story/normal) | Three places of power (128510-128512, Disrupt) each guarded by an undead giant + four undead of the listed kinds; damaging a giant calls its guards within 25 tiles; Disrupt only after the giant dies; N disables minions, NW disables Bone Spikes, W starts the boss (story: all three required). The horde (12 siege-version undead ids) spawns from the active sites and marches (routed) on the fort walls, fighting back when struck. Story siege actors at half health / ~30 % damage. | Strategies "Places of power", siege NPC infoboxes |
| Boss phase | Vorkath 30690 + Zemouregal 30692 at wiki LP per player (story 375k/125k, normal 750k/250k, hard x2), scaled 1:1 with the players in the arena and rescaled when more arrive; phases at 75 % / 50 % / 0 % of Vorkath; the turn on Zemouregal (10,000) with his transcript lines and a ~4 s pause; barrier (phase 1 immune, then 90 % while Vorkath is present, lifted while Vorkath is away and in phase 4); power meter 75/100/125 %, zombie +25/+50 %, cap 175 %; phase 4 flight; the encounter ends at Zemouregal's death. | main article "Boss phase", Strategies "Phases", "Attacks" |
| Vorkath | Stationary; every attack hits every player in the arena and adds a Zemouregal's Empowerment stack; auto (magic 1,224 x power), Zonal Ice Breath (two 3x3 spike sets up to 4,500 magic, the first stuns; 4,500 melee slam within 2 tiles), Pools (stop-in-pool damage up to 4,000, two sets persist), Dragon breath (own dragonfire tier: no prayer effect, antifire/super antifire halve; rolls accuracy; 8,500 / 11,000 x power/125), Ice Barrage (flies off; ballista-prepared -> shot down for 10,000 + stun, else 16,000+ arena-wide magic); phase 3 uses the published loop. | Strategies Vorkath tabber, phase 3 list |
| Zemouregal | Necromancy, range ~8; Soul Sap builds Residual Souls; Soul Strike (3,600, 3 s stun + bind) after Bone Spikes in phases 1-2; Volley of Souls at 3 souls (3,800 each); from phase 3 Finger of Death (6,500 / 11,000), Blood Siphon (pulls combat minions, drains them and melee-range players, sends the total), Death Skulls (6,000, three bounces within 6 tiles); Bone Spikes 7x7 soft typeless + stun; specials lined up with Vorkath as the wiki lists; Empowerment 1 %/stack, decaying 5 at a time without Vorkath. | Strategies Zemouregal; Empowerment page |
| Minions | One combat (random of the 12 boss-version ids 30678-30689, west of Vorkath, prioritising Zemouregal's target) + one support (ghost healer heals Vorkath 1,000; empowering zombie walks to Vorkath and raises the power; skeletal shielder -25 % damage each) at intervals, per-player LP 18,000 / 3,000 (hard x2); combat only after Vorkath leaves; support minions die with his flight; a set guaranteed at every barrage. | Strategies "Minions", minion pages |
| Ballista | 10,000 to every enemy (not group-scaled), 30 s shared cooldown; while Vorkath is away it is prepared instead ("[Player name] has prepared the ballista to fire upon Vorkath's return.", no minion damage). | Extra action button page, Strategies |
| Rewards | At Zemouregal's death: KC (Beasts struct 49090; hard mode separately with record times) for damaging participants; the mode's casket (56070/56071/56072) into reward custody for every eligible participant; Zemouregal's nexus at 100 normal+hard kills; backpack tertiaries (token 1/5,000 or 1/2,500, Vorkath's head 1/500, Vorkath's claw by the pet rules 1/2,000 / 1/1,000 threshold 400 -> Vorki). Claim from Guard captain Sofía (Talk-to "Spoils of war", Claim loot, Quick leave, "Lead me away") who moves to Zemouregal's death tile, or from the statue (nexus to the floor with one free space). Caskets Open: 1/4/8 rolls, uniques once in slot 1 (normal codex 1/249, spikes 4-7 1/45; hard spikes 6-9 1/15, codex 1/150, scale 1/150), wiki x/1000 commons, non-stackables noted; log items recorded. Story: story casket, no KC. | main article "Rewards", loot pages, transcript |

## 2. Identity and data (all in `resources/native950/bosses/zemouregal-vorkath/`)
identity.properties (kill id 30692, forms = both bosses + support/combat minions + giants + guards, Beasts 49090, log 12834, max 10),
profiles.tsv (37 rows, wiki infobox numbers; minion accuracy from the cache where the wiki is blank - noted per row), attacks.tsv
(19 attacks + 51 cited constants), loot.tsv (77 rows; per-mode commons verified to total 1000/1000), pets.properties (Vorki),
pins.properties (79 SHA-256 pins: 39 NPCs, 31 items, 8 objects, varbit 58376), presentation.tsv (LOC 128510-128512, 128390),
LIMITATIONS.md. The VORKATH dragonfire tier is registered in code from its wiki quote (12 protection cells).

## 3. APPROXIMATED and LIMIT rows
See `LIMITATIONS.md` (same directory) - reproduced in full there: APX-zv-power, -icebreath, -pools, -barrage, -zauto, -fod,
-bonespikes, -healer, -empowerment, -minions, -rotation, -story, -hard, -rounding, -horde, plus tiles/scaling/grave/story-KC; LIMIT rows:
attack presentation (no proven sequences/spots), extra action button (Sofía fallback), power meter/buff icon/HUD, fly-off visuals,
the Raptor and Fort Guards, mode dialogue instead of the instance interface, poison hitsplat, defensive abilities, luck, slayer credit, familiar damage.

## 4. Shared-file insertions
- `game/com/rs/game/player/client/Native950BossModuleTable.java`: one row `{151,"zemouregal-vorkath","Native950BZemouregalVorkath",128}`
  marked `// BOSSES10 vorkath:` (CRLF preserved). No other shared file touched.

## 5. Tests
| test | result |
|---|---|
| `q_compile_full vorkath` | OK |
| JUnit `Native950BZemouregalVorkathTest` (6: attack numbers, power meter, phase-3 loop, chest tables, seeded 60,000-chest rates, scaled attacks keep their effects) | OK (6) |
| JUnit gate (`gate.sh junit`, every suite under tests/) | OK (3,008 tests, 321 suites) on the final commit = baseline 3,002 + this branch's 6 |
| `Native950BZemouregalVorkathAcceptance` (14 scenarios, real encrypted input, pinned boss RNG): module/data/cache; statue varbit + Inspect -> hard instance + fort arrival; hard gate skips the siege, 1.5M/500k LP, started gate 128390; phase 1 immunity + Empowerment; transitions (10,000 turn, 90 % barrier, 100/125 % power); ballista shoots Vorkath down (10,000, no barrage); flight at 0 LP, Zemouregal's death, hard KC, casket custody, Sofia claim, 8-roll casket, join refused after the kill; normal siege (giants, horde, Disrupt refused while the giant lives, W starts the boss, horde cleared, 750k); normal rotation (4 autos, Ice Breath, Bone Spikes, Soul Strike, combat + support minion); pools hurt a player standing in them; unanswered Ice Barrage lands; unclaimed loot blocks Inspect, statue Claim loot; late joiner (Join instance by name) not eligible + Vorkath LP doubles; story (siege giant 61,275 LP, all three sites required, 375k/125k) | PASS (76 checks) |
| Negative control: the same acceptance compiled against master classes only (O' rule holds) and run on master resources | all 14 scenarios FAIL by name (module not registered) |
| Framework acceptances BossSeam, BossData, BossRoster, BossRewards, BossWorld (gate.sh accept on out/vorkath-full) | PASS (6/6 incl. mine) |
| `q_check_eol vorkath` | 0 rewritten files |

## 6. What still differs from the wiki
- Visual presentation (animations, projectiles, spike/pool/barrage graphics, fly-off) and the HUD power meter.
- Phase 1-2 rotations, many timings and Zemouregal's filler abilities are authored approximations (table above).
- The Raptor (story) and the Fort Guards; mode choice by dialogue; the extra action button (ballista via Sofía).
- Luck on caskets; slayer task credit; achievements; familiar damage.

## 7. How to reach it in game
Fort Forinthry lodestone -> Town Hall (south-east corner), commemorative statue at 3310,3563: Inspect -> choose a mode -> inside the
fort use the Fort Forinthry Gate (Begin Encounter). Normal/story: walk out, kill the undead giant at the western place of power
(~1179,2157 in the vale) and Disrupt it (story: all three). Hard: straight to the boss. Ballista: talk to Guard captain Sofía by the
gate ("Fire the ballista!"). Dev: `;;nxt boss zemouregal-vorkath status|tp|kc|reset`.

## 8. Needs a LIVE check
- The statue child appears for the player (varbit 58376 published on login) and its click/approach from the Town Hall floor.
- The copied instance renders (4 planes of the vale) and NPC visibility across the ~25 tiles from the gate to the boss (view distance).
- Bosses' default idle/walk rendering without attack animations; overhead text; hit splats (typeless pools, necromancy).
- Place-of-power loc placement/rotation and the three site tiles; Sofía's dialogue and the casket Open/claim flows.
