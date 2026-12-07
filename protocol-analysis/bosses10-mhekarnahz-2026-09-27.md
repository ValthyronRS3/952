# Flesh-hatcher Mhekarnahz - BOSSES10 report (mhekarnahz agent, module 144)

Branch `q/mhekarnahz` (worktree temp/bosses10/wt/mhekarnahz), key `flesh-hatcher-mhekarnahz`, classes
`Native950BFleshHatcherMhekarnahz{,Encounter,Minion,Rewards,Acceptance}`, data `resources/native950/bosses/flesh-hatcher-mhekarnahz/`.
Dossier: `temp/bosses10/status/mhekarnahz-dossier.md`. Wiki: "Flesh-hatcher Mhekarnahz" revid 37152422, "/Strategies" 37088392,
transcript 36894228, "Warped flesh sac" 37143085, "Warped Seeker" 37143093, "Mysterious entrance (Flesh-hatcher Mhekarnahz)"
37117597, "Ledge" 36894221, "Portal" 36894219, "Mhekarnahz's eye" 37054232, Bucket dropsline (27 Sep 2026).

## 1. What was built
- **Access (separate from Dungeoneering floors).** The Wilderness mysterious entrance 134744 (3354,3757) with its five cache
  options: Enter / Public encounter -> the shared resource dungeon (regions 10335/10336, "not considered a part of the
  Wilderness"); Private encounter -> a free boss instance of both whole regions (struct 922: 64x128 tiles, max players 10, boss
  timer max 10); Join / Rejoin -> the framework routes. Level 40 Dungeoneering gate on every route ("You must have level 40
  Dungeoneering.", Beasts tooltip). The resource dungeon grants no Dungeoneering XP (wiki) and is intentionally absent from
  `dungeoneering-resource-dungeons-950.tsv`; nothing in `Native950Dungeoneering*` is touched. Dungeon exit 134745 returns to the
  Wilderness (or leaves the instance).
- **Ledge 134746** (one-way): jumping starts the player's fight and the boss timer ("the boss timer will not start until the
  player jumps down"); with unclaimed loot it opens the reward choice instead ("attempting to jump down the ledge opens the
  reward interface").
- **Solo-together.** Every player who jumps gets an individual battle with their own boss (125,000 LP), minions and corpse,
  visible only to them (`visible`), with other players' damage refused ("Damage dealt by other players does not contribute to
  another player's kill") - in the public dungeon and in private instances alike.
- **Fight** (all numbers in attacks.tsv): magic auto max 1,750 every 5 ticks (infobox); the ability-bar cycle "After every four
  auto-attacks ... special attack": AUTO x4 -> Square -> AUTO x4 -> telegraph series -> AUTO x4 -> Minions -> repeat.
  - Square telegraph: shout "SKREEEEHHHHhhhkkhh!", 3x3 under the player, up to 4,000 RANGED (Protect/Deflect Ranged apply), bind
    + stun; dodged by stepping out.
  - Inner / Middle / Outer: one shout "HhkkrrrRRRRAAAHHHhhhhh!" per series, the three zones in a random order with no repeat,
    each up to 4,000 soft typeless.
  - Minions: shout "Srrrhhhhhhhhh!", the boss becomes immune (blocked splats), three level-58 warped flesh sacs (2,000 LP, no
    attack) per player; after the bar each surviving sac turns into a Warped Seeker (6,500 LP, magic max 1,250) with its LP
    proportional to the sac's; killing all minions makes the boss damageable again.
  - The 5x5 boss blocks its game squares (wiki category), holds the arena centre (marker loc 134739).
- **Kill**: KC through Beasts struct 52661 (tag 26, kills varbit 60353), personal best, "Completion Time: ... - New Personal
  Record! An improvement of N seconds!" per the transcript, the 50 % combat-XP boost ("It also offers a unique 50% boost in combat
  experience": the kill's style pools are paid again at 50 %), then the player is moved to the reward platform with their own
  corpse 32508.
- **Rewards**: "Seven rolls ... in addition to a guaranteed drop from the charm table": each roll pre-roll (dragon harpoon 1/128,
  stalker's charm 1/128, seeker's charm) else main table (25 rows), tertiaries (hexhunter bow 1/1,000,000, trophy eye 1/500),
  charm (gold 8 / green 6 / crimson 6 / blue 2), pet token Mhekarnahz's eye (1/800, threshold 200 -> up to 10/800) via
  pets.properties; all into the corpse container (tag 41). Corpse "Loot" -> Take All / Bank All / Abandon All; "The corpse is
  empty." afterwards. The reward-platform portal 134748 "Leave" (placed by a persistent lair battle per dungeon copy, since the
  static map does not place it) returns to the ledge platform, with a confirmation while the corpse is unlooted.
- **Lifecycle**: player death, logout, teleport out, leaving the arena or the platform end that player's fight (loot stays
  claimable from the ledge); world tear-down clears state; instance contents rebuild on re-entry; login inside the public arena
  wakes on the arrival platform.

## 2. Ids (cache-verified, pinned in pins.properties / drops.properties / pets.properties)
NPC 30823 boss (size 5, kill id), 32508 corpse (Loot), 32510 warped flesh sac, 32509 Warped Seeker, 32515 pet; 32511 is a size-1
copy (not a kill id). Locs 134744 entrance, 134745 exit, 134746 ledge, 134747 stalker portal (examine only, behind the boss),
134748 Leave portal (spawned; the wiki's object-map pins of 134747/134748 are swapped). Items 60101, 60088, 41580, 60108, 60107,
60106, 63514, 41582 + every main-table item (35 drop pins). Structs 52661 (Beasts), 922 (instance), 52659 (pet).
Profile cache disagreements recorded: p29 (melee accuracy) 750 vs wiki 850, p3 (magic accuracy) 1,594 vs wiki 1,386 (wiki used).

## 3. APPROXIMATED / LIMIT rows
Full table: `resources/native950/bosses/flesh-hatcher-mhekarnahz/LIMITATIONS.md`.
APPROXIMATED: APX-mhek-auto-delay (2-tick landing), APX-mhek-square (5-tick fill, bind 3 + stun 3, 0-4,000, always hits),
APX-mhek-zones (inner 1-3 / middle 4-7 / outer 8+ tiles from the footprint, 5-tick fills, back to back), APX-mhek-sac-timer
(17 ticks = "approximately 10 seconds"), APX-mhek-minion-slot (minions after 4 autos following the series; boss idle while
minions live), APX-mhek-minion-tiles, APX-mhek-death (3 ticks), APX-mhek-tiles (arrival/landing/platform/corpse/return/exit
tiles from the clip map), APX-mhek-loot-weights (Common 4/91, Uncommon 1/91, seeker's charm 1/256, charms 1/4), APX-mhek-time-format,
APX-mhek-portal-text; framework KC wording ("Your ... kill count is: N." vs transcript "You have killed N ...").
LIMIT: L1 no animations/spotanims/projectiles/floor telegraph visuals (no cache evidence binds any id to the boss's animaya
render); L2 ability bar and sac timer bars; L3 reward interface (dialogue instead); L4 defensive abilities; L5 ruinous
susceptibility; L6 solo-together debuff sharing; L7 private-instance minimum combat level; L8 seasonal hat, broadcasts, title;
L9 Slayer tables for these NPC ids.

## 4. Shared-file insertions
- `Native950BossModuleTable.java`: one row `{144,"flesh-hatcher-mhekarnahz","Native950BFleshHatcherMhekarnahz",64}` marked
  `// BOSSES10 mhekarnahz: module row` (CRLF kept). Budget 64 (not 128) because the tag-40 field bound is 8,192 and master already
  sums 7,104: ten new rows at 128 would exceed it (7,104 + 1,280 = 8,384) - the coordinator should size the other nine rows so the
  total stays <= 8,192 (`Native950BossContractsTest.budgetsFitTheTag40Field`). No other shared file changed.

## 5. Tests and results
- `q_compile_full mhekarnahz`: OK. `q_check_eol mhekarnahz`: 0 rewritten files.
- JUnit gate (`gate.sh junit`, tree = worktree): **OK (3012 tests)** = baseline 3,002 + 10 new
  (`Native950BFleshHatcherMhekarnahzTest`: wiki cycle, zone partition of the arena, W frequency of the series order (60,000
  seeded samples, each permutation 1/6 +- 1 %), attack/const numbers, identity, drop-table completeness and exact numeric rates,
  pet threshold 1/800 -> 10/800, XP-boost share, completion messages, loot stacking).
- `Native950BFleshHatcherMhekarnahzAcceptance` (real encrypted input, real sessions and ticks, boss random pinned): **PASS, 116
  checks** - requirement refusals, public/Enter/private routes, exit, portal placement, ledge jump + timer, solo-together
  visibility and damage isolation for two players, teleport-out ends only that fight, the first cycle on the wire (exactly four
  autos 5 ticks apart then the square), square hit + bind/stun + expiry, square dodge by an encrypted walk, footprint blocking,
  each zone hits inside / misses outside, series (one zone fired, two queued, then minions next), minion phase (3 sacs, owner-only
  visibility, boss immunity, sac kill, sac -> seeker with proportional LP 1000/2000 -> 3250/6500, seeker casts every 5 ticks,
  phase end, boss damageable again), no presentation/wire refusals in the fight, kill (KC +1, completion time, KC message, XP =
  1.5 x base pool exactly: 412.5 = 1.5 x 275), corpse platform, loot on the wiki table with exactly one charm, Take All, "The
  corpse is empty.", Leave portal, second kill + unlooted-leave confirmation + ledge reward choice + Abandon All, death ends the
  fight, logout ends the fight, private instance arrival / portal / ledge / fight / exit, no hook failures, both sessions healthy.
- Boss-framework acceptances on the branch: see section 8 (gate log temp/bosses10/out/gate-mhekarnahz-acc).
- Negative control: on master the acceptance class and module do not exist (row 144 absent -> `Native950BossRegistry.module`
  returns null); the gate run against `out/base` fails (section 8).

## 6. What still differs from the wiki
Visuals (L1/L2) are the main gap: the boss stands without attack/death animations, telegraphs have no floor markers (the shouts
are the only cue), and the ability bar is not shown. Timings/geometry of the telegraphs, the minion phase's place in the cycle and
all Common/Uncommon weights are educated approximations. The reward interface is a dialogue. Debuffs are not shared between
solo-together copies. KC wording is the framework's.

## 7. How to reach it in game / live checks needed
- Walk to the mysterious entrance in the eastern level-30 Wilderness at 3354,3757 (north of Fort Forinthry / east of the Wilderness
  Crater), or `;;nxt boss flesh-hatcher-mhekarnahz tp` (devTile = 3355,3756). Needs Dungeoneering 40. "Public encounter" (or
  "Enter") for the shared dungeon, "Private encounter" for an instance; jump down the ledge to fight.
- LIVE checks: (1) that 5 identical 5x5 boss copies at one tile render correctly per viewer in the real client (per-viewer NPC
  info); (2) the typeless and ranged splats of the telegraphs; (3) the corpse "Loot" dialogue and the Leave portal model at
  2587,6106 (placement/rotation 0 approximated); (4) that the boss standing on its marker loc looks right without animations;
  (5) arrival/landing tiles feel right; (6) the NPC hitbar is the boss health display (no boss HUD).

## 8. Gate results (27 Sep 2026, branch q/mhekarnahz)
| gate | result |
|---|---|
| `q_compile_full mhekarnahz` | OK (out/mhekarnahz-full) |
| `gate.sh junit --tree wt/mhekarnahz --classes out/mhekarnahz-full` | OK (3012 tests) = 3,002 baseline + 10 new; log out/gate-mhekarnahz/junit.log |
| `gate.sh accept` (label mhekarnahz-acc) | Native950BFleshHatcherMhekarnahzAcceptance PASS (116 checks); Native950BossSeamAcceptance PASS; Native950BossDataAcceptance PASS; Native950BossRosterAcceptance PASS; Native950BossRewardsAcceptance PASS; Native950BossWorldAcceptance PASS (6/6) |
| negative control | on master (repo + out/base) the acceptance class does not exist -> FAIL; the branch-compiled acceptance run against master classes fails its first check "module 144 flesh-hatcher-mhekarnahz is registered" (out/mhekarnahz-negctl) |
| `q_check_eol mhekarnahz` | 0 rewritten files |
| branch diff vs master | added files only (5 C/ classes, 1 T/ test, 9 R/bosses/flesh-hatcher-mhekarnahz files) + the one module-table row |
