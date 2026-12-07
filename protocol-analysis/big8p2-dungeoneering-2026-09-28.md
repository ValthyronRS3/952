# BIG8P2 - Finish Dungeoneering with floor generation (pass 2) - report (28 Sep 2026)

Branch `q/dungeoneering` in `temp/big8p2/wt/dungeoneering` (18 commits on master, head edb2ab2).
Everything is native-950 code in `Native950Dg*` / `Native950Dungeoneering*` files plus one-line marked hooks
(`// BIG8P2 dungeoneering:`) in four shared files. XP is exactly 1x wiki. No save tags were needed (nothing new is
persisted); module row 157 was not needed (the existing floor-boss module, row 135, carries the new hooks).

## 1. What was built (wiki pages cited per item)

### 1.1 Retail interfaces bound (replacing chatbox menus)
- **Party window 91** in the Minigames slot (ring of kinship "Open party interface"; wiki *Dungeoneering#Parties*):
  Form/Invite/Leave/Change Floor/Change Complexity, member names (varcstr 2376-2380), floor/complexity/progress varcs
  1180-1183. **Floor select 947**, **complexity 938**, **invitation 949**, **floor settings 1049** (the dungeon entrance:
  size, hard-mode row gated on the elite tasks, Enter). Commit 0f242c3.
- **Daemonheim spellbook** (wiki *Dungeoneering spellbook*): magic-book struct 2871 book 4 shown through var 1725 >= 11,
  rows 158-168 of enum 6740 - Dungeon Home Teleport, Create Gatestone / Gatestone Teleport, Group Gatestone Teleport,
  Create Gatestone 2 / Gatestone 2 Teleport (elite tasks gate). Commit d44e198.
- **Smuggler shop 956** (wiki *Shop (Smuggler)*, *Smuggler*): Trade (NPC 11226 op 3) opens the central modal; the client
  builds the list itself from enums 2987 (resources) + 2988 (tools); the server answers Info / Buy 1/5/10/50/250 /
  Examine on 956:3 children with the client's own price rule (script 2262: cost x param 1046 / 100, a tenth off with
  varbit 20536 = elite achievements), paid in rusty coins. Every checked price equals the wiki table (novite ore 525,
  promethium ore 102,000, sagewort seed 2,250, spectral ink 160; elite novite ore 473). Low complexity: "Sorry, but I
  don't have anything to sell." Commit c991318.

### 1.2 Floor generation and the starting room
- Re-check of floor generation (wiki *Dungeoneering/Rooms*, *Complexity*): room counts/sizes as pass 1; the themed
  start-room exits were broken (fixed); every challenge-room template, theme and door order verified at
  install (doors, template objects, key spots on open floor - one legacy key spot on blocked ground moved).
- **Starting room tables** (wiki *Dungeoneering/Rooms#Starting room tables*): 9 (low) / 7 (high) cooked fish on the eight
  table spots; high complexity adds a random armour piece and a weapon set of the party's best combat style, a second
  lower-tier set, a pickaxe/hatchet when the floor has a Mining/Woodcutting door or puzzle, and 490-510 rusty coins.
- **Low-complexity allocation** (same page, *Allocated armour and weapons*): the wiki's backpack order - melee body,
  platelegs/plateskirt, rapier, battleaxe, robe top/bottom, catalytic runes (mind/chaos/blood by Magic), 86-165 air runes,
  runecrafted staff / fletched staff / wand + orb, leather body + chaps, knives / off-hand knives / shortbow + arrows,
  Necromancy robes, guard, lantern, ectoplasm - at skill level - 20, members' cap level 70 (tier 8). Commit a5e3244.
- Group gatestone to the leader and the group gatestone portal in the high-complexity start room (d44e198).
- Everything the tables, the allocation or the Smuggler hand out is Daemonheim-only: the leave/logout purge and the
  bank/trade guards now know it (edb2ab2; before, fletched staffs, high-tier textiles, hides, summoning ingredients,
  antipoison, spectral ink/candles and impure essence from the Smuggler would have reached the surface).

### 1.3 Challenge rooms (wiki *Dungeoneering/Puzzles*; 17 types, all five themes, 7 door orders)
A per-puzzle framework (`Native950DgPuzzle` + registry `Native950DgPuzzles`): template column per type, theme art per
room (some templates borrow another theme's art - handled), key spots, puzzle-locked exits, NPC/item/item-on-object/
item-on-NPC routing through the floor-boss module, and the shared skill rules ("capped to the party's level":
critical-path best level - 0..9, bonus rooms 30-106 / 30-100 for Prayer and Summoning; (level x 5) + 10 XP for the
first four uses per skill and 10% of it as Dungeoneering XP).
- Levers, Flip tiles (migrated from pass 1), Poltergeist, Unhappy ghost, Fremennik camp, Crystal, Flower roots, Return
  the flow, Sliding block, Coloured recess, Sliding statues, Three statue weapon (chisel removed per the 11 May 2020
  patch; the tool belt carries one), Monolith (passive Mysterious shades drain it until fought, burst/restart, shades
  die on full charge), Fishing ferret (feathers, burn rate, thrown fish, ferret walks diagonal-then-straight, falls
  through holes; only the first three fish give Fishing XP, no Ranged XP), Follow the leader (active pads = party size,
  emote menu Wave/Nod head/Shake head/Laugh/Cry, 3 rounds, failure hurts everyone), Ghosts (only the spirit's host can
  be harmed, spirit passes to the closest ghost on death / a random one when not killed in time, half life points,
  melee), Toxin maze (the original maze generator, barriers, mineable pedestals, 80-tick grace then toxin, thief chest).
- Rooms without ordinary monsters where the original engine had none (Fremennik camp, Monolith, Fishing ferret, Sliding
  block, Follow the leader, Ghosts, Toxin maze) - the floor now honours this at reveal.

### 1.4 Quick fixes (bd4fee6)
- Keys go to the party key bag without a backpack slot (wiki *Dungeoneering keys*).
- Boss chest loot to a random party member in the chamber (wiki *Dungeoneering#Rewards*).
- Full drop table (Template:Dungeoneering droptable): torn bags, grimy herbs, seeds, charms, essence, feathers, vials,
  bowstrings, rods, thread, anti-dragon shield.
- Warped gorajan trailblazer outfit 7% off in the rewards shop (wiki *Warped gorajan trailblazer outfit*).
- Gatestones: dropped at the death site, destroyed on leaving; Dungeon Home Teleport free in any complexity.

## 2. Not built (honest list)
- **Ring of kinship roles** (wiki *Ring of kinship*: 15 roles x 10 tiers bought with tokens, interface 993, all effects
  active in Daemonheim) - needs a saved per-role tier table (save tags 85-89 are free for it) and combat/skilling hooks.
- **Daemonheim achievements** tracker: the gates (boss selection, potion bind, 16 binds, hard mode, Gatestone 2, elite
  shop discount, 100 rusty coins per task at the start, Smuggler "Change my starting items") are coded against
  `Native950DgTasks`, which reads only the test/operator override `-Dnative950.dungeoneering.tasks=easy|medium|hard|elite`.
- **WINterface 933** (end of floor): the client computes every modifier itself in script 3267 (4,755 instructions,
  ~20 varcs); completion still reports in chat. **Dungeon map 942**, key-bag varcs, dark unopened rooms (all rooms
  are copied at install).
- Smuggler **selling** (no proven 950 backpack sell path while 956 is open), **Smuggler storage** (interface not
  identified), Bind setup (116) and Claim-reward on the Smuggler.
- Surface items hidden inside dungeons.
- The wiki-only challenge rooms with no original-engine port: collapsing room, ten statue weapon, lodestone power,
  suspicious grooves, agility maze, barrel, hunter ferret, magical construct, hoardstalker riddles, keystone bridge,
  grapple tightrope, pondskaters, broken plank bridge, statue bridge, winch bridge, mercenary leader, ramokee familiars,
  coloured ferrets, icy pressure pad, seeker sentinel, sleeping guards.

## 3. Interfaces / client data bound
91, 947, 938, 949, 1049 (party screens); magic book rows 158-168 (var 1725, struct 2871 book 4); 956 (Smuggler shop,
enums 2987/2988, param 1046, varbit 20536); interface events on 956:3 (ops 1-6, 10). Projectiles 2383 (ghost spirit),
2522 (thrown fish); graphics 2521, 2609.

## 4. Shared-file insertions (all one line, `// BIG8P2 dungeoneering:`, EOL preserved)
- `Native950Containers` - `Result.consumed(int)` (a Take that uses no backpack slot: the key bag).
- `Native950PowersUi` - Daemonheim spellbook casts.
- `Native950Interactions` - (1) closeModal for the party screens, (2) gatestone Drop, (3) item-on-object "thrown"
  items (vile fish onto the ferret's island, no walk to the object).
- `Native950MeleeCombat` - damage to a puzzle ghost is 0 unless the spirit is inside it.
`q_check_eol dungeoneering` = 0 rewritten files (one neighbouring line had lost its CR in an earlier insertion; restored
in df8b582 so every shared change is a pure insertion).

## 5. Tests
- `q_compile_full dungeoneering` OK.
- JUnit gate on the head build (`gate.sh junit --label dungeoneering`): OK (3,132 tests, 335 suites) - the master
  baseline, no new failures.
- Acceptance gate (full build, `gate.sh accept --label dungeoneering`): PASS - Native950DgPass2Acceptance,
  DgFloorAcceptance (276 checks), DgLifecycle, DgCosts, DgOccult, DgWarped, DungeoneeringAcceptance,
  DungeoneeringRoutingAcceptance, DaemonheimResourcesAcceptance, MeleeAcceptance, MeleeExpansionAcceptance,
  CombatMathAcceptance, CombatImpactsAcceptance, RibbonPowersCustomAcceptance, MagicFourthPassAcceptance.
  Known master failures unchanged (same failure point on master, `--label dungeoneering-master`): DgBossAcceptance
  (129 ok, "native matching crystal pickups"), DgRewardsAcceptance (59 ok, "actual encrypted journal pickup records"),
  StarterCombatAcceptance (0 ok, "PLAYER_INFO tail"). Final run on the head build (`--label dungeoneering-final`): the
  same PASS set plus ShopAcceptance and BankAcceptance; Native950DgPass2Acceptance 551 checks, DgFloorAcceptance 276.
- Native950DgPass2Acceptance scenarios: drops, spellbook, themed exits, party gatestones, party screens, puzzles, rewards
  discount, Smuggler shop, start items (including: every given item is Daemonheim-only and leaving takes it back).
  `-Ddg.only=puzzles -Ddg.puzzleThemes=all` (re-run on the head build): every one of the 17 types solved
  through native clicks on all five themes, 939 checks, PASS. The new acceptance does not build against master (101
  compile errors: the classes it drives do not exist there).

## 6. LIVE checks needed (not provable headless)
- Party window opening in the Minigames slot (unlock script 8862 / open 8310), spellbook redraw on var 1725.
- Puzzle visuals: rotated templates, NPC walking (sliding blocks, ferret, poltergeist), push/pull force movement,
  barrier go-through movement (toxin maze), thrown-fish projectile, statue emotes (follow the leader plays the player
  emote sequences on the human-skeleton statue), flower-roots colour change racing a click.
- Monolith pace: the wiki gives none; the original engine's 5% per tick is used.
- Smuggler 956: the list and printed prices (client-built) against the server's charges; the elite varbit.
- Start-room table piles visible on the table surfaces; allocated backpack order.
