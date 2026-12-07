# In-game test checklist: skills11 passes 1+2 and coins (29 Sep 2026)

Collected from each agent's "live checks" section. Pass 1 = protocol-analysis/skills11-<skill>-2026-09-28.md;
pass 2 = protocol-analysis/skills11p2-<skill>-2026-09-29.md. `;;nxt level <skill> <n>` sets level and XP.

## Coins above 2.147B (coins64)
- Backpack/bank coin stacks still cap at 2,147,483,647 (wiki).
- Put more than 2.147B in the money pouch (e.g. add several max stacks): the pouch amount should keep going and turn
  blue at 10B+ (label B). Yellow <100K, white K, green M, blue B, purple T, orange Q.
- Withdraw from a pouch over 2.147B: at most one 2,147,483,647 stack arrives in the backpack; the rest stays.
- Trade (two accounts): 'Add from pouch' offers more than 2.147B; the receiver's coins land in their pouch.
  In the Wilderness pouch coins cannot be traded.
- Grand Exchange: buy offers can use pouch + backpack; sale proceeds go to the pouch.
- Shops: sale proceeds go to the pouch.
- Log out and back in with a pouch over 2.147B: the amount is kept.

## Magic

### Pass 1
1. `;;nxt spellbook ancient` (or pray at the altar at 3232,9311 in the Jaldraocht Pyramid). Open the Magic HUD: the Ancient book
   should be drawn. Click Ice Barrage, wield a staff, give runes with `;;item 555 100` and `;;item 565 50`, and fight a group of
   creatures: they freeze and take 3×3 splash damage.
2. `;;nxt spellbook lunar`, then `;;item 9075 100` and `;;item 229 20`, and click Humidify. Then try oak logs with an astral rune
   (Plank Make) and flax with Spin Flax.
3. On Lunar at level 96, click "Spellbook Swap (Standard)", cast Varrock Teleport, and check that the Lunar book returns.
4. Pray at the Astral altar at 2157,3863; the book should toggle Lunar and standard.
5. Relog and check that the book persists (tag 110).

### Pass 2
1. Open the Magic HUD on the standard book with `;;item 561 10` and `;;item 554 30`. Right-click High Level Alchemy →
   "Cast", then click a backpack item. The item should turn into coins at 65 XP.
2. Cast Confuse from the HUD on a goblin. Its hits should land less often for 60 s. Wear the Magic master cape and the
   effect should last 120 s.
3. `;;item 556 5` and `;;item 563 5`. Drop coins, step away up to 8 tiles, and cast Telekinetic Grab on them.
4. Two accounts, the second with Accept Aid on. `;;nxt spellbook lunar` on the first, then cast Heal Other or Cure
   Other from the HUD on the second.
5. `;;nxt spellbook lunar`. Cast Tele-group Moonclan with a friend (Accept Aid on) standing next to you; both should
   arrive.
6. Wear a Magic cape at a bank. Right-click it in the equipment tab and choose "Ancient spellbook"; the book should
   switch.
7. Open Powers → Magic in the main menu and click Varrock Teleport. The spell should cast.

## Summoning

### Pass 1
Use `;;summoning` (obelisk), `;;level summoning 99`, `;;item <id> <n>`.
1. Pouch then scroll on familiar:
   - magpie 12041 + 12426: Thieving goes up by 2
   - honey badger 12065 + 12433: Attack/Strength +25%, Defence halved; a second cast says "already enraged"
   - ibis 12531 + 12424 in the open: fish appear around the ibis
   - holy scarab 52825 + 52827: a bone in your backpack
2. Scroll on an item:
   - pack yak 12093 + scroll 12435 used on a log: the log goes to your bank
   - spirit cobra 12015 + scroll 12436 on an egg 1944: you get a cockatrice egg 12109
3. Beaver 12021: leave it out for a few minutes, then Withdraw from it. Using Store on it should be refused.
4. Void spinner 12780 + scroll 12443: you teleport to the Void Knights' Outpost.
5. Summon a spirit graahk, then check Hunter catch rates at box traps. Mining damage with an obsidian golem: about +7 per
   swing.
6. At 99 Summoning with 99k coins, Trade Pikkupstix: the cape-and-hood row appears.

### Pass 2
1. Summon a thorny snail (12019).
   - Use Slime Spray scrolls (12459) on it: they are stored.
   - Interact → "Special move and scrolls." → "Set autofire interval" → 5.
   - Attack a creature: the snail fires Slime Spray from its store.
   - Dismiss it: the stored scrolls return to your backpack.
2. Summon a talon beast (12794). Attack something, then use a Deadly Claw scroll (12831) on the creature: 3 hits.
3. Summon a beaver (12021) and use a Beaver scroll (12429) on a normal or oak tree: up to 3 logs, no Woodcutting XP.
4. Summon a geyser titan (12786). Interact → Special move and scrolls → Request a boost: Ranged goes up by 1 + 3%.
5. Summon a bunyip (12029) and use a raw shark on it: water runes.
6. Try to summon right next to the Taverley obelisk: refused. Step away a few tiles: allowed.

## Slayer

### Pass 1
- `;;nxt level` Slayer 99 / combat 99, then `;;nxt slayertask 24` (green dragons) and fight any placed green dragon: task counter drops, +68.6 Slayer XP per kill.
- A jungle strykewyrm mound (NPC 9466, spawns.json): Investigate -> wyrm emerges; kill = 249.8 Slayer XP.
- Talk to any master -> Rewards and task management -> More rewards -> "Buy, Learn and helmet upgrades."
- Wear a full slayer helmet and buy the tier-1 upgrade (100 points) -> reinforced slayer helmet.
- Use two Slayer helmet parts on each other after learning helm crafting (55 Crafting).
- Buy a ring of slaying, Rub -> Morytania Slayer Tower; ring becomes (7).
- Mazcab (4189,888) shows Beastmaster's hounds; Laniakea/Mandrith can now roll onyx/hydrix/abyssal sub-tasks.

### Pass 2
- `;;nxt level` Slayer 99; `;;nxt slayertask 51` (rock slugs); fight a rock slug with no salt: it stays at 10 LP; right-click
  Salt with a bag of salt (Slayer Equipment shop) -> dies, +34.6 Slayer XP. Buy "Quicker killing blows" (400) and fight
  another with a bag in the pack: it dies at 0.
- Gargoyle (Slayer Tower): hammer in pack or on belt, fight to the floor, right-click Smash.
- Talk to Mandrith with a blocked task: he may still assign it.
- Mudskipper Point (fairy ring AIQ): use a fishing explosive on an ominous fishing spot -> a mogre (27 Slayer XP).
- `;;tele 1880 5230 0` (SoS level 1) - minotaurs; Burthorpe Slayer Cave (entrance 2915,3465) - gelatinous abominations.
- `;;item 31282` (Slayer master cape), wear it, ask for tasks until the choice list appears (20%).
- `;;item 28692` (Mask of Granite): Check kills; ask Kuradal for a task -> gargoyles forced.
- Kuradal: "Can I buy a Slayer cape?" with 99,000 coins at 99 Slayer.

## Hunter

### Pass 1
- Tracking: `;;tele 2322 3574` (common kebbit burrow 19493), `;;nxt` level Hunter >= 3, Inspect the burrow, follow the
  drawn tracks, Attack the bush. Razor-backed: `;;tele 2353 3593` (49 Hunter). Polar: `;;tele 2716 3818`.
  Desert devil: `;;tele 3396 3104`. Feldip weasel: `;;tele 2525 2887`.
- Pitfall: `;;tele 2536 2899` (Feldip pit 19261), bring logs + teasing stick, Trap the pit, Tease a spined larupia, stand on
  the far side and Jump. Graahk pits `;;tele 2771 3002`, kyatt pits `;;tele 2730 3786`.
- Magic box: get a magic box (10025) + a bead; `;;tele 2610 3126` (Yanille-north imps), Activate, step off the box.
- Rabbits: `;;tele 2330 3535` (south Piscatoris ring), lay rabbit snares next to burrows, Flush another burrow with a
  teasing stick or ferret in the backpack.
- Charming moths: `;;tele 3372 3740` (Wilderness, 88 Hunter / 83 Agility, no net wielded).
- Rare implings: spawn one with the dev NPC command if available (no world spawns) and catch with a wielded net + impling jar.

### Pass 2
- **Implings:** spawn baby impling 1028 near you (dev NPC command) and click Catch barehanded with no jar: you get the loot and 25 XP. With a jar you get the baby impling jar; Loot it for a jar-page item.
- **Provoked creatures:** `;;tele 2536 2899` (Feldip pit 19261), build the pit, then Tease a spined larupia. It should hit you (up to 384). Jump the pit.
- **Big Game Hunter:** `;;tele 5333 2317` with 75 Hunter / 55 Slayer, raw sharks and a hatchet. Start encounter at the bait pad, cut logs/vines, Fletch logs, Extract poison at the frogs, Build the plate and scorpions, Arm, Bait, Skin.
- **Charm sprites:** `;;tele 2402 3372` with 72 Hunter and 4,000 coins. Open-shop Yaktwee twice, wield the stick, Target a neverberry bush, then Target the sprites.
- **Hunter cape:** at 99 Hunter, Activate the cape, then Lay a box trap.
- **Imp-in-a-box:** use any item on an Imp-in-a-box (2).
- **Taverley polar kebbits:** `;;tele 2873 3487`, Inspect the hole.

## Agility

### Pass 1
- `;;nxt apeatoll` then `;;item 4025` and wield it; `;;nxt level 16 48`: run the six obstacles, expect 615 per lap.
- `;;nxt werewolf` (level 60): Open + Climb-down the trapdoor, jump the stones (a stick is thrown into the room past the
  pipes), take it, finish with the deathslide (no helmet), Give-Stick to the Agility Trainer: 750 per lap.
- `;;nxt pyramid` (level 30): climb to the top, take the pyramid top, leave by the doorway (700), Talk-to Simon Templeton
  for 1,000 coins.
- `;;nxt brimhaven` with 200 coins: Pay Cap'n Izzy, Climb-Down, follow the arrow, tag two consecutive pillars for a ticket,
  Trade with Pirate Jackie outside.
- Right-click the run orb -> Toggle Rest: energy should refill in ~15 s at 99 Agility.
- Check the new animations visually (section 5 item 9).

### Pass 2
- `;;nxt dorgeshkaan` (80 Agility; for the grapple route 80 Ranged/Strength, a crossbow and a mithril grapple): Help Turgall,
  climb the stairs, run the cables/ladders to the south-west, take the part from the boiler, come back, Help Turgall: 5,500
  Agility per Agility-route lap.
- `;;nxt serenity` (75 Agility): Balance on a post, pick the pose Lady Hefin announces: 9.9-19.3 XP every 2 ticks.
- GWD boulder: right-click "Squeeze past" (60 Agility) - the Agility engine now handles it.
- Paterdomus statue east of Varrock (65 Agility): refused until Priest in Peril is complete.
- Right-click a musician -> Listen to; Cap'n Izzy -> Talk to at 99 Agility.
- Check the shortcut animations visually (section 10 item 6).

## Construction

### Pass 1
- `;;tele 3287 3553 0`, `;;nxt level construction 99` (or low levels), `;;item 54452 8` + `;;item 54460 6` + hammer
  2347 + saw 8794: "Check plans" on the blueprints table -> Buildings -> Workshop (Tier 1) -> Start; hotspots appear
  around the workshop (one glowing); Build until the Workshop appears. Try the Workshop sawmill (Process planks).
- Estate agent (Varrock `;;tele 3240 3476 0`): Contracts at level 40+, read the contract, go to the house, Repair the
  highlighted spaces with planks/nails/candles/cloth; Shop for the plank box.
- `;;item 31043 1` + logs + coins: Deploy, Make Planks.

### Pass 2
- `;;tele 3281 3558 0`, build the Workshop tier 1 (pass-1 flow) then Smith at an anvil, Smelt at the furnace, Use the bank chest.
- Town Hall tier 1: log out 30+ min, log in, talk to Aster (3302,3571) "Bonus"; Copperpot at 3303,3546.
- Kitchen tier 3: cook inside the Kitchen at the range; Ranger's Workroom: fletch arrow shafts inside it.
- `;;nxt level construction 99`, estate agent Shop -> Construction cape; wear it and do a contract.

## Necromancy

### Pass 1
1. `;;nxt` to the Um ritual site (or City of Um lodestone). Draw 3 Attraction glyphs at level 107+ (or use lower-tier
   Attraction/Speed glyphs) and run any ritual: chat shows "A ... has appeared on the ritual site!"; click the
   creature (ritual pauses), then "Start ritual"/continue on the platform.
2. Click the ritual chest after a ritual: output is listed there (24 slots); the focus storage "Store" deposits bones.
3. Try to wield a tier 20 death guard bought/spawned (`;;item 55504`) - refused with the wiki message; craft one at the
   soul forge and it wields.
4. Walk south-east of the Um bank to the large cave opening, "Enter" - you arrive inside with the ghostly trolls;
   the inner opening leads back out.
5. After some rituals a deathshead moth may appear by the platform; "Catch" it (6 xp for the first).

### Pass 2
1. `;;nxt` to the City of Um dock (1078,1723,1) with 99 Necromancy: The Spirit of Accomplishment is there (not at 98);
   Trade -> cape and hood for 99,000 (92,000 wearing a ring of charos (a)). At 120: The Spirit of Mastery beside it.
2. Wear the cape -> "Alteration glyph" -> pick Multiply II; run lesser necroplasm: 140 lesser necroplasm in the ritual chest.
   Try to change it mid-ritual: refused.
3. Wield an augmented tier 70 death guard you have not crafted, or load a preset with an uncrafted tier 20 guard: refused.
4. Carry Underworld Grimoire 2+ and "Collect free supplies" from Lupe; again the same week: refused. Wear it: Um Ritual Site /
   Ungael Ritual Site teleports.
5. Grimoire "Ungael Ritual Site", draw glyphs on the Ungael pedestal: durabilities 7/14/21; a ritual pays 80 %.

## Smithing

### Pass 1
- `;;nxt smithing` (anvil 113258, forge 113259, furnace 113261 near 3229,3254): Begin Project -> an "Unfinished smithing item" appears in the
  backpack, the bars are gone; XP ticks up on every strike; log out mid-project and back in -> examine the item, progress
  kept; use it on the forge to reheat.
- Put 80 elder rune bars in the metal bank (anvil "Deposit-all"), hold an elder rune platebody + 4, open the anvil, pick
  the +5 upgrade -> Begin Project.
- Smelt rune bars at 57+ Smithing and watch for the green double-bar message; wear smelting gauntlets -> bars go to the
  metal bank. Wear a ring of forging and smelt iron bars from 1 ore each.
- Blast Furnace: Keldagrim (1940,4960): Put-ore-on the conveyor belt, Pedal, collect coke with spades, Refuel the stove,
  Operate the pump until the bars pour, Fill a bucket at the sink, Cool then Take at the dispenser.

### Pass 2
- `;;tele 3043 3336` (Artisans' Workshop): smith at the anvils, watch respect via Egil's "Rewards" (title shows %), mend a burst pipe
  (steaming), buy Repair expert, activate a luminite injector.
- Any furnace with 99 Smithing and one of each core bar in the metal bank: smelt a concentrated alloy bar; 10 enriched -> immaculate;
  use it on an anvil to fold (60 per click, examine shows the count).
- Anvil with a glorious bar: Masterwork melee plate (10,000 progress). Unfinished masterwork piece: "Apply Rivets" with rivets.
- Keldagrim Blast Furnace (1940,4960): talk to the Foreman below 60 Smithing; use noted ore on Ordan; repair the drive belt when it breaks.

## Herblore

### Pass 1
- `;;item 25485` then Apply; attack a man/goblin: green poison hitsplats; Poisonous buff on the buff bar.
- `;;nxt level 15 85` (Herblore), `;;item 123` + `;;item 11324` -> use -> Attack mix (8 XP); drink it at low LP.
- `;;npc 6524` (Bob Barter) with mixed-dose potions + coins -> "Decant" option; `;;npc 3037` for Zahur's dose options.
- `;;item 31044` Deploy, click "Mix Potions"; `;;item 19890` Read (needs 49 Herblore + 49 Dungeoneering); `;;item 9774`
  Activate with grimy herbs.
- `;;item 20003` drink, mine copper: occasional copper stone spirits.

### Pass 2
- `;;nxt level 15 120`, wear `;;item 31278`, `;;item 15309 4` ... (all six extremes x4) + `;;item 269 4`, then use one on
  the torstol: the make-X lists "Batch of overload (3)"; 5 overloads for 4,000 XP.
- `;;item 49121` Apply, relog: the Poisonous buff comes back; die: it is gone. Wear `;;item 41106` and attack a goblin: tier
  2 poison.
- `;;npc 6524` or visit the GE (3148,3498): decant `;;item 11431 2` (Two doses), `;;item 5781 2` (Four doses), ogre
  flasks.
- Rogues' Den (3038,4968,0): Brian O'Richard, Quick start with 75 Thieving/Agility and 50 Herblore. Mix at the mixers,
  then Abandon, then Claim rewards for botanist's outfit pieces.
- `;;item 6701` + `;;item 20007` -> strange potato; `;;item 7068` -> juju gumbo (68 Cooking).

## Divination

### Pass 1
1. `;;level divination 70` (or `;;nxt`), `;;tele 2272 3548 0`, then click the memorial pool → Hall. Expect the jar/jar/Aagi gift.
2. Offer the full jar at the unstable rift (north): +3,400 XP. Take jars at the depot (east room), then harvest a lustrous memory:
   16 XP a splash and the jar % on "Check".
3. At 99, capture knowledge fragments when the overflow starts (hourly) and place core memory fragments on the six plinths.
4. `;;item 29275` and wear it, then chop logs: they go to the bank and the sign shows 5 → 0 charges, then disappears.
   `;;item 31313` at 80 Constitution: falling under 50% LP heals 1,050.

### Pass 2
1. **Tutorial:** `;;tele 2288 3554 0` and talk to Orla: you get 80 strands and the Naragi engram. `;;item 29313 500`, then
   "Check" the engram and charge it. Talk to Orla again: +68,769.1 XP at 99. Then:
   - check a plinth twice
   - talk to Orla
   - Investigate the statue west of the pool; it becomes the fountain
   - Direct: Harmony of Naragun
   - talk to Orla once more
2. **Engrams:** `;;tele 3203 3292 0` (Fred's house). The Sheep engram now shows "Collect" and a Guthixian butterfly appears.
3. **Prestige:** with all 12 echoes added, right-click the fountain and choose Prestige: +40,512 XP at 99.
4. **Wisps:** harvest any wisp colony for a few minutes. Strand messages come roughly every 5 minutes (20% a minute).
5. **Cape seller:** Orla in Draynor (3133,3231) sells the Divination cape at 99.
6. **Degradation damage:** `;;item 31313` at 80 Constitution, then fight a monster under 50% LP. It heals 1,050 and the
   monster takes 60 (600 LP).

## Prayer

### Pass 1
- `;;nxt level` Prayer 12, switch on Burst of Strength: the Stats panel melee damage shows +2%; at 13 it becomes +4%.
  Watch prayer points: 10 a minute at 12, 40 a minute at 13.
- Rapid Restore with a boosted stat: it falls 2 levels a minute.
- `;;nxt hefin`, walk to the cathedral stone (2189,3447, first floor), carry cleansing crystals (item 32615) at 75
  Prayer, click Cleanse: +2,100 immediately, +275 every 6 s, +2,475 at the end (9,800 total).
- Wear a demon horn necklace (19888) and bury dragon bones: +150 prayer points; with a bonecrusher kill dragons.
- Wear the Dragon Rider amulet (30929) and bury dragon bones: 144 XP.
- Carry an ectoplasmator (25354) and kill a Ghost: +4.5 Prayer XP.

### Pass 2
- Build the Fort chapel (Construction fort blueprints), go to the chapel altar at 3332,3560. At tier 1, offering bones
  gives 9 XP each (Offer Bones). Offer Ashes offers only ashes. At tier 3 the altar shows Swap Prayers.
- Burn clean herbs at a Chapel Burner, then use Inspect to see the remaining time. While it is lit, offerings sometimes
  show "Divine intervention saves your offering." (3/6/10%).
- `;;nxt level` Prayer 80, switch to curses: Light Form and Dark Form both activate and replace each other.
- Use 100 ghostly essence (32341) on an ectoplasmator (25354), then kill a Ghost: 15 XP. Kill a demon with infernal
  ashes: they are scattered automatically for 62.5 XP.
- Wear the full First age outfit and bury big bones: 15.9 XP.
- Talk-to option "Trade with" on a Hefin monk in the cathedral: buy cleansing crystals for 110,000 coins each, then use
  one on the Corrupted Seren Stone.

