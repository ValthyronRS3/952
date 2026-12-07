# Magic (skill 6) — fourth-pass audit (950RevTest)

Audit stage only: no gameplay code was changed. Everything below was read from the worktree at baseline `c1c2df5`, the RuneScape Wiki (wikitext cached under `temp/skills4/wiki/magic/`), and the read-only 950 cache through seven audit probes whose sources and full decoded output are committed under `reports/magic-audit-evidence/` (`MagicAuditProbe*.java`, `magic-probe-*.txt`): probe 1 spell structs/enum 6740/staves/items, probe 2 jewellery/teleport tiles/bones, probe 3 pin hashes, probe 4 Enchant Crossbow Bolt (enum 6761 + product-item recipes), probe 5 obelisk spawn tiles read from the map regions, probe 6 obelisk object hashes/options, probe 7 cache item `value` for alchemy targets. Run with `s4_probe magic <file> <Main>`. Item/struct/enum/object hashes quoted here are SHA-256 of the raw definition bytes (item index 19 shift 8, object 16/8, sequence 20/7, struct 22/5, enum 17/8), the same convention the existing pin files use.

---

## 1. What is implemented today (exhaustive inventory)

### 1.1 Native (950-reachable) Magic

| Piece | File | Behaviour in use |
| --- | --- | --- |
| Automatic air spell | `game/com/rs/game/player/client/Native950AutoSpells.java` | Five hard-coded rows: Air Strike (lvl 1, cap 16, 1 air), Air Bolt (17, 40, 2), Air Blast (41, 61, 3), Air Wave (62, 80, 4), Air Surge (81, **99**, 5). `select(level)` always picks the strongest unlocked air spell; there is no player choice, no other element, no curse/bind/utility spell. `damageTier = max(1, min(level, weaponTier, spellCap))`. |
| Weapon profile | `Native950CombatStyles.java` | `classify()` uses `ItemDefinitions.isMagicTypeWeapon()`. Attack/block sequences come from weapon struct param 686 → struct params 2914/2917. Speed = item param 14 (staves 6 ticks, wands 4), range = param 13 (staves 8). Tier = item param 23, else the equip requirement (param 749/750), else 1. `airStaff` = item param **972 == 1 only**. `costRefusal/consume` only ever look at air rune 556 (`Native950Skilling.exchange`), and skip the cost when `airStaff`. `maxHit` = `Rs2CombatFormula.meleeOrRangedMaxHit(effectiveLevel(min(level,tier,cap)), 4+effective, 1)` — the server's classic formula, not the RS3 9.6×tier one. |
| Combat loop | `Native950MeleeCombat.java` | One hit per `speed` ticks; accuracy roll uses `Rs2CombatFormula.roll(attack, attackBonus)` versus the NPC's **melee** defence bonus (`Native950NpcCombatProfile.meleeDefenceBonus`); hit look `MAGIC_DAMAGE`; supplies are consumed by `Profile.consume` before the swing; running out sets `outOfSupplies` and stops. |
| XP | `Native950CombatExperience.java` | `CombatDefinitions.giveXp(target, damage/2.5, damage/7.5)` — the original 910 selected-skill split (Magic, or Magic+Defence) and Constitution. No base cast XP for combat spells (correct for elemental spells). |
| Teleports | `Native950LodestoneTeleport.java`, `Native950Lodestones`, `resources/native950/lodestones-950.json` | Lodestone network only (29 verified destinations, interface 1092, sequences 16385/16386/16393, graphics 3017/3018). No spellbook teleport, no law-rune teleport. |
| Acceptance / tests | `Native950CombatStylesAcceptance.java` (69 checks incl. air staff supply, no mind rune, no cast XP, Surge = 5 runes, tier cap), `tests/modern947/Native950CombatSecondPassTest.java` (level boundaries 1/16/17/40/41/61/62/80/81/120 and the `damageTier` min rule), `Native950CombatStylesTest.java`, `Native950CombatExperienceTest.java`. | |
| Dev routes | `Native950DevelopmentCommands.java` | `;;nxt combat` (walk to a melee creature), `;;item`, `;;npc`, `;;obj`, `;;tele`. No magic-specific route, no spell chooser. |
| Persistence | `CombatDefinitions.spellBook` (legacy byte); `mainHandSpellId/offHandSpellId` are runtime only. `Native950SkillProgress` is at version 4 (invention, archaeology, excavation, dungeoneering, farming plots, research, boons, familiar, toolbelt). Nothing Magic-specific is saved. | |

### 1.2 Legacy 910 Magic code present in the worktree but NOT reachable from the 950 client

`content/com/rs/game/player/content/Magic.java` (2267 lines: struct-driven spell data via enum 6740 → struct params 2794/2807/2871/2873/2874/2880/2891/2898-2912/2941, teleports, Bones to Bananas/Peaches, spellbook swap, borrowed power), `game/com/rs/game/item/MagicOnItem.java` (Low/High Alchemy, Superheat, Enchant 1-6, Plank Make keyed by 910 component ids 38/59/50/29/41/53/61/76/88/33), `content/.../crafting/Enchanting.java`, `content/.../smithing/SuperHeating.java`, `content/.../magic/BoltEnchanting.java`, `content/.../magic/CombatSpell.java` (entirely commented out), `content/.../magic/lunar/*` (30 Lunar spells), `SpellOnSomethingWalkAction`, `DreamSpellAction`.

Why they are unreachable: the native router (`Native950Interactions.itemOnItem`) rejects any `ItemOnItemAction` whose source/target hash is not the backpack (`1473:5`), and the Magic ability book (interface 1461, layout slot 5 "Magic" / 34-36 "Magic Spells (Combat/Teleport/Skilling)") is not bound anywhere in `ui-bindings-950.json` or `Native950Bootstrap`, so the client never shows a spell to click or drag. `Native950InventoryMenu.usesOrdinaryOperations` only admits cache backpack captions (Eat/Drop/Bury/Clean/Loot/Release/Craft…); there is no "Cast" caption on any item. The values inside those legacy classes are audited in §A anyway because an implementer would otherwise be tempted to reuse them.

---

## 2. Retail content (wiki) versus the 950 cache — standard spellbook, levels 1-99

Wiki pages read (titles as fetched with `s4_wiki magic`): Magic, Magic training, Free-to-play Magic training, Pay-to-play Magic training, Magic/Level up table, Standard spells (from "Standard spellbook"), Combat spells, Elemental spells, Air spells, Water spells, Earth spells, Fire spells, Strike spells, Bolt spells, Blast spells, Wave spells, Surge spells, Hex spells, Skilling spells, Enchantment spells, Teleport spells, Spellbook, Spells, Ability damage, Auto-attack, Weapon/Magic weapons, Staff, Battlestaff, Wand, Staff of air, Mystic air staff, Air battlestaff, Elemental staves, Combination runes, Runes, Mud/Lava/Steam/Smoke/Mist/Dust rune, Air Strike … Fire Surge (all 20 elemental pages), Confuse, Weaken, Curse, Vulnerability, Enfeeble, Stagger, Bind (spell), Snare, Entangle, Teleport Block, Crumble Undead, Slayer Dart, Divine Storm, Storm of Armadyl, Polypore Strike, Charge (spell), Low Level Alchemy, High Level Alchemy, Superheat Item, Lvl-1 … Lvl-6 Enchant, Enchant Crossbow Bolt, Charge Air/Water/Earth/Fire Orb, Bones to Bananas, Bones to Peaches, Telekinetic Grab, Home Teleport, Varrock/Lumbridge/Falador/Camelot/Ardougne/Watchtower/Trollheim/Ape Atoll/God Wars Dungeon/Taverley Teleport, Tele-other Lumbridge/Falador/Camelot, Teleport to house, Lodestone Network, Jewellery, Ring of Fortune, Onyx ring, Ring of recoil, Games necklace, Dig Site pendant, Amulet of magic, Unpowered orb, Air orb, Bones, Banana, Peach, Experience, Experience/Table, Calculator:Magic/Enchanting, Calculator:Magic/Superheat, Lunar spells, Ancient Magicks, Magic tablet, Obelisk of Air, Obelisk of Water, Obelisk of Earth, Obelisk of Fire, Rune platebody, Magic shortbow, Battlestaff, Dragon scimitar, Magic/Level up table (unlock list, cross-checked against §2.1-2.3 and §2.8: every standard-book unlock from 1 to 99 is accounted for in this report).

Training-guide method list (Free-to-play Magic training / Pay-to-play Magic training, "Non-combat training methods"): Confuse 1-7 (13 XP), Lvl-1 Enchant 7-27 (17.5), Low Level Alchemy 21-27 (31), Lvl-2 Enchant 27-43 (37), Superheat Item 43-55 (53 + Smithing; "1.8 seconds", "click to Superheat each bar individually"), Camelot Teleport 45+ (55.5; "once per 1.8 seconds"), Lvl-3 Enchant 49-55 (59), High Level Alchemy 55-99 (65; 5 ticks), Lvl-4 Enchant 57+ (67; "an inventory of 27 amulets can be enchanted at a time" - F2P enchants "are enchanted one by one automatically until all are enchanted"), Watchtower Teleport 58-66 (68), Charge Air Orb 66-71 (76), then Lunar skilling spells (Humidify 68, Hunter Kit 71, Superglass Make 77, String Jewellery 80, Plank Make 86, Sift Soil 91 - §C) and combat on monsters at every band.

Cache facts (probe 1, `magic-probe-spells.txt`): enum **6740** (`72926682…2b79`, 248 entries, spell slot → struct) still exists in 950 and the wiki `Infobox Spell |id=` field is exactly that struct id. Struct params decoded: 2794 name, 2795 description, 2796 cooldown ticks, 2802 icon, 2807 level, 2809 members, 2871 spellbook (0 standard, 1 ancient, 2 lunar, 3 all), 2873 element (1 air, 2 water, 3 earth, 4 fire), 2874 autocast, 2875 "cast on item", 2876 "backpack item", 2877 **base damage ×10**, 2878 = 96 (9.6 per level), 2879 **damage-scale level cap**, 2880 type (0 combat, 1 teleport, 2 skilling, 4 home, 5 ability), 2891 **XP ×10** (teleports, curses, binds, Telekinetic Grab only), 2898 air, 2900 water, 2899 earth, 2901 fire, 2902 mind, 2903 body, 2904 chaos, 2905 death, 2906 blood, 2907 soul, 2908 astral, 2909 nature, 2910 cosmic, 2911 law, 2912 armadyl rune counts, 2913 "no target", 2914 cast sequence, 2919 alternate sequence, 2920 graphic, 2933/2940 projectile graphics, 2941 packed teleport tile (`plane<<28 | x<<14 | y`), 5542 book category (10 combat, 2 skilling, 1 teleport).

### 2.1 Elemental combat spells (wiki level/runes/damage = cache level/runes/2877/2879 in every row)

| Spell | Struct | Level | Runes (wiki = cache) | Wiki base dmg / scale cap | Cache 2877/2879 | Members (2809) | Cast seq 2914 | Struct sha256 (prefix) |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Air Strike | 14738 | 1 | 1 air | 9.6 / 16 | 96 / 16 | F2P | 37251 | 3b63d06a |
| Water Strike | 14741 | 5 | 1 air, 1 water | 48 / 22 | 480 / 22 | F2P | 37261 | 65463e74 |
| Earth Strike | 14743 | 9 | 1 air, 1 earth | 86.4 / 28 | 864 / 28 | F2P | 37271 | b1a39981 |
| Fire Strike | 14746 | 13 | 1 air, 1 fire | 124.8 / 34 | 1248 / 34 | F2P | 37281 | 4610bed4 |
| Air Bolt | 14748 | 17 | 2 air | 163.2 / 40 | 1632 / 40 | F2P | 37253 | 9ea937e9 |
| Water Bolt | 14752 | 23 | 2 air, 2 water | 220.8 / 45 | 2208 / 45 | F2P | 37263 | 1e925ca2 |
| Earth Bolt | 14755 | 29 | 2 air, 2 earth | 278.4 / 52 | 2784 / 52 | F2P | 37273 | 0c60519b |
| Fire Bolt | 14758 | 35 | 2 air, 2 fire | 336 / 58 | 3360 / 58 | F2P | 37283 | 2b331b7a |
| Air Blast | 14761 | 41 | 3 air | 393.6 / 61 | 3936 / 61 | F2P | 37255 | 50b0d310 |
| Water Blast | 14764 | 47 | 3 air, 3 water | 451.2 / 64 | 4512 / 64 | F2P | 37265 | 011d2d20 |
| Earth Blast | 14769 | 53 | 3 air, 3 earth | 508.8 / 69 | 5088 / 69 | F2P | 37275 | bacb5b9b |
| Fire Blast | 14774 | 59 | 3 air, 3 fire | 566.4 / 74 | 5664 / 74 | F2P | 37285 | 4353a692 |
| Air Wave | 14779 | 62 | 4 air | 595.2 / 80 | 5952 / 80 | P2P | 37257 | 45e19dd9 |
| Water Wave | 14782 | 65 | 4 air, 4 water | 624 / 80 | 6240 / 80 | P2P | 37267 | 1c3eef8d |
| Earth Wave | 14786 | 70 | 4 air, 4 earth | 672 / 80 | 6720 / 80 | P2P | 37277 | 5e8aa52d |
| Fire Wave | 14789 | 75 | 4 air, 4 fire | 720 / 80 | 7200 / 80 | P2P | 37287 | a7389c74 |
| Air Surge | 14793 | 81 | 5 air | 777.6 / 100 | 7776 / 100 | P2P | 37259 | d4ed6107 |
| Water Surge | 14796 | 85 | 5 air, 5 water | 816 / 100 | 8160 / 100 | P2P | 37269 | 3df7050f |
| Earth Surge | 14798 | 90 | 5 air, 5 earth | 864 / 100 | 8640 / 100 | P2P | 37279 | d4f77254 |
| Fire Surge | 14800 | 95 | 5 air, 5 fire | 912 / 99 (infobox, stale) — page text and Elemental spells table say 100 | 9120 / **100** | P2P | 37289 | cf0abd2d |

All elemental spells: XP 0 per cast (wiki `exp = 0`; cache has no 2891), cooldown 4 ticks (2796 = 4), autocast 2874 = 1, sequence 2914 verified present and decodable in index 20 (probe 3). Damage rule (Elemental spells, Ability damage): spell damage = 9.6 × min(weapon tier, spell scale level) where the spell scale level = min(Magic level, scale cap) and at least the spell's own level; two-handed weapons use 14.4 instead of 9.6; hard cap level 100.

Other standard combat spells present in the cache with matching wiki numbers: Confuse 14739 (lvl 1 — level-up table says 3; infobox and cache say 1; use 1), 1 mind, XP 13; Weaken 14745 (11, 1 body, XP 21); Curse 14749 (19, 1 chaos, XP 29); Bind 14750 (20, 1 nature, XP 30); Snare 14766 (50, 2 nature, XP 60); Slayer Dart 14767 (50, 3 air + 1 death, 480/65, needs Slayer 55 and a slayer staff); Divine Storm 14777 (60, 5 air, 576/78); Vulnerability 14784 (66, chaos+soul, XP 76); Enfeeble 14787 (73, body+soul, XP 83); Storm of Armadyl 14790 (77, 1 armadyl, 739.2/85, quest); Crumble Undead 51273 (78, cache 4 air + 4 earth; wiki adds 1 Time rune 58450 — the cache struct has no time-rune param, only 9235=1; undead-only); Entangle 14791 (79, 3 nature, XP 89); Stagger 14792 (80, mind+soul, XP 90); Teleport Block 14795 (85, chaos+death+law, XP 80, PvP only).

### 2.2 Skilling spells

| Spell | Struct | Level | Runes (wiki = cache) | XP (wiki; cache 2891 is absent for these) | Cooldown (wiki) | Cache seq / gfx | Target flags |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Lvl-1 Enchant | 14742 | 7 | 1 water, 1 cosmic | 17.5 | 2 ticks ("enchants at 1.2 seconds", F2P guide) | none in struct; 910 used 719/114 (both verified present) | 2875=1, 2876=1 |
| Bones to Bananas | 14747 | 15 | 2 water, 2 earth, 1 nature | 25 | – | 722 / 141 | 2913=1 |
| Low Level Alchemy | 14751 | 21 | 3 fire, 1 nature | 31 | 3 | 712 (staff alt 9625) / 1698 | 2875, 2876 |
| Lvl-2 Enchant | 14754 | 27 | 3 air, 1 cosmic | 37 | 2 | – | 2875, 2876 |
| Telekinetic Grab | 14757 | 33 | 1 air, 1 law | 43 (cache 2891 = 430) | – | 18300 / 142, projectile 143/144 | 2875 (ground item) |
| Superheat Item | 14762 | 43 | 4 fire, 1 nature | 53 Magic + the furnace Smithing XP | 3 | 18300 / 5230 | 2875, 2876 |
| Lvl-3 Enchant | 14765 | 49 | 5 fire, 1 cosmic | 59 | 2 | – | 2875, 2876 |
| High Level Alchemy | 14770 | 55 | 5 fire, 1 nature | 65 | 5 | 713 (staff alt 24891) / 1698 | 2875, 2876 |
| Charge Water Orb | 14771 | 56 | 30 water, 3 cosmic, unpowered orb | 66 | – | 18604 / 149 | obelisk 2151 |
| Lvl-4 Enchant | 14772 | 57 | 10 earth, 1 cosmic | 67 | 2 | – | 2875, 2876 |
| Charge Earth Orb | 14775 | 60 | 30 earth, 3 cosmic, orb | 70 | – | 18605 / 151 | obelisk 29415 |
| Bones to Peaches | 14776 | 60 | 4 water, 4 earth, 2 nature | 35.5 | – | 722 / 141 | 2913=1; cache 4030=12698 + text "Unlocked from the Mage Training Arena." |
| Charge Fire Orb | 14780 | 63 | 30 fire, 3 cosmic, orb | 73 | – | 18606 / 152 | obelisk 2153 (and 74862) |
| Charge Air Orb | 14783 | 66 | 30 air, 3 cosmic, orb | 76 | – | 18607 / 150 | obelisk 2152 |
| Lvl-5 Enchant | 14785 | 68 | 15 water, 15 earth, 1 cosmic | 78 | 2 | – | 2875, 2876 |
| Lvl-6 Enchant | 14797 | 87 | 20 earth, 20 fire, 1 cosmic | 97 | 2 | – | 2875, 2876 |
| Enchant Crossbow Bolt | 14740 | 4+ | per gem - fully decoded in §2.8 (enum 6761 + product-item recipes) | 9 … 131.6 | – | 4463 | sub-menu; 10 bolts per cast |

Alchemy coin rule (High/Low Level Alchemy pages): High = 60 % and Low = 40 % of the item's **value** (the cache `ItemDefinitions.value`, not GE price); noted/stackable items alch one unit per cast; untradeable/no-value items refused; XP is flat regardless of the item.

### 2.3 Teleport spells (standard book) — cache tile from param 2941, XP from 2891

| Spell | Struct | Level | Runes | XP (wiki = cache/10) | Arrival tile (cache) | Retail unlock |
| --- | --- | --- | --- | --- | --- | --- |
| Home Teleport | 14875 | 0 | none | 0 | lodestone chooser (already native) | – |
| South Feldip Hills | 14744 | 10 | 1 air, 1 water, 1 law | 19 | 2413,2847,0 | none (members) |
| Taverley | 11762 | 19 | 3 air, 1 fire, 1 law | 38 | 2912,3423,0 | none |
| Varrock | 14753 | 25 | 3 air, 1 fire, 1 law | 35 | 3212,3434,0 | none |
| Wendlewick | 53006 | 28 | 3 air, 1 water, 1 law | 38 | 3481,1554,0 | members |
| Lumbridge | 14756 | 31 | 3 air, 1 earth, 1 law | 41 | 3219,3248,0 | none |
| Falador | 14759 | 37 | 3 air, 1 water, 1 law | 48 | 2965,3378,0 | none |
| House | 14760 | 40 | 1 air, 1 earth, 1 law | 30 | 2953,3224,0 (Rimmington portal) | owns a house |
| Camelot | 14763 | 45 | 5 air, 1 law | 55.5 | 2757,3478,0 | members |
| Ardougne | 14768 | 51 | 2 water, 2 law | 61 | 2661,3302,0 | Plague City |
| Watchtower | 14773 | 58 | 2 earth, 2 law | 68 | 2933,4712,2 | Watchtower quest |
| Trollheim | 14778 | 61 | 2 fire, 2 law | 68 | 2882,3668,0 | Eadgar's Ruse |
| God Wars Dungeon | 28493 | 61 | 2 fire, 2 law | 68 | 2910,3713,0 | Trollheim unlock + GWD |
| Ape Atoll | 14781 | 64 | 2 water, 2 fire, 2 law + 1 banana | 74 | 2797,2798,1 | RFD (Awowogei) |
| Tele-other Lumbridge/Falador/Camelot | 14788/14794/14799 | 74/82/90 | earth/water/– + soul + law | 84/92/100 | as above | target player with Accept Aid |
| Mazcab / Anachronia / Lost Grove | 37901/31921/51276/51277/51278 | 70-85 | see probe | 35/42/60/72/93 | – | quests / areas not in scope |

The teleport animation pair used by the 910 engine (8939 up, 8941 down, graphics 1576/1577) exists unchanged in the 950 cache (probe 3: `sequence.8939` 190 cycles `dfb90dad…`, `8941` 90 cycles, graphics 1576/1577 verified by `Native950PlayerEffects`). Teleport speed on the wiki: "fastest possible cast speed is once per 1.8 seconds" (3 ticks).

### 2.4 Staves and rune supply (Elemental staves, Combination runes, item params)

| Item | Cache params (probe 1) | Wiki |
| --- | --- | --- |
| Staff of air/water/earth/fire 1381/1383/1385/1387 | 972/973/974/975 = 1 respectively, accuracy param 3 = 150, no equip requirement, no param 23 | unlimited runes of that element; tier 5 (Staff of air infobox `tier = 5`, accuracy 150) |
| Air/Water/Earth/Fire battlestaff 1397/1395/1399/1393 | 97x = 1, accuracy 454, requirement 749=6/750=30 | tier 30, Magic 30 |
| Mystic air/water/earth/fire 1405/1403/1407/1401 | 97x = 1, accuracy 628, requirement 40 | tier 40, Magic 40 |
| Mud battlestaff 6562 / Mystic mud 6563 | 973=1 **and** 974=1 | water + earth |
| Lava battlestaff 3053 / Mystic lava 3054 | 974=1 and 975=1 | earth + fire |
| Steam battlestaff 11736 / Mystic steam 11738 | 973=1 and 975=1 | water + fire |
| Elemental battlestaff 41885 | 972+973+974+975 = 1 | all four |
| Armadyl battlestaff 21777 | 972=1, requirement 77 | air |
| Avernic wand 31765, Caitlin's staff 15598, Mindspike (air) 23044, Air staff (b) 16169 | 972=1 | air |
| Combination runes 4694 steam (water+fire), 4695 mist (air+water), 4696 dust (air+earth), 4697 smoke (air+fire), 4698 mud (water+earth), 4699 lava (earth+fire) | ordinary stackable items | each counts as one of both elements |

### 2.5 Enchantable jewellery in the 950 cache (probe 2 scan of item param 4800; product names from `dumps/items.txt` and the Enchantment spells table)

| Spell | Base → product (950 ids) |
| --- | --- |
| Lvl-1 | Sapphire ring 1637 → Ring of recoil 2550; Sapphire necklace 1656 → Games necklace (8) 3853; Sapphire amulet 1694 → Amulet of magic 1727; Sapphire bracelet 11072 → Bracelet of clay 11074; Opal ring 39322 → Ring of metamorphosis 39354; Opal necklace 39326 → Featherfingered necklace 39360; Opal bracelet 39324 → Headhunter's sacrifice 39357; Opal amulet 39328 → Amulet of bountiful harvest 39363; Lapis lazuli ring 39816 → Ring of Luck 39818 |
| Lvl-2 | Emerald ring 1639 → Ring of duelling (8) 2552; Emerald necklace 1658 → Binding necklace 5521; Emerald amulet 1696 → Amulet of defence 1729 (Amulet of nature 6040 comes from the Pre-nature amulet 6041); Emerald bracelet 11076 → Castle wars brace (3) 11079; Jade ring 39332 → Ring of respawn 39366; Jade necklace 39336 → Traveller's necklace 39372; Jade bracelet 39334 → Flamtaer bracelet 39369; Jade amulet 39338 → Botanist's amulet 39375 |
| Lvl-3 | Ruby ring 1641 → Ring of forging 2568; Ruby necklace 1660 → Dig Site pendant (5) 11194 (retail: requires The Dig Site); Ruby amulet 1698 → Amulet of strength 1725; Ruby bracelet 11085 → Inoculation brace 11088; Topaz ring 39342 → Columbarium ring 39378; Topaz necklace 39346 → Necklace of gluttony 39384; Topaz bracelet 39344 → Headhunter's thrill 39381; Topaz amulet 39348 → Enlightened amulet 39387 |
| Lvl-4 | Diamond ring 1643 → Ring of life 2570; Diamond necklace 1662 → Phoenix necklace 11090; Diamond amulet 1700 → Amulet of power 1731; Diamond bracelet 11092 → Forinthry bracelet (5) 11095 |
| Lvl-5 | Dragonstone ring 1645 → Ring of Wealth (4) 20659; Dragonstone necklace 1664 → Skills necklace (4) 11105; Dragonstone amulet 1702 → Amulet of glory (4) 1712; Dragonstone bracelet 11115 → Combat bracelet (4) 11118; Moonstone ring 56406 → Ring of imbuing 56418; Moonstone necklace 56408 → Alteration necklace 56412; Moonstone bracelet 56410 → Passing bracelet 56416; Moonstone amulet 56404 → Conjurer's raising amulet 56414 |
| Lvl-6 | Onyx ring 6575 → **Ring of Fortune 39808** (Ring of Fortune page: "made by casting Lvl-6 Enchant on an onyx ring"); Onyx necklace 6577 → Berserker necklace 11128; Onyx amulet 6581 → Amulet of fury 6585; Onyx bracelet 11130 → Regen bracelet 11133; Hydrix ring 31857 → Ring of death 31869; Hydrix necklace 31859 → Reaper necklace 31872; Hydrix amulet 31863 → Amulet of souls 31875; Hydrix bracelet 31865 → Deathtouch bracelet 31878; Alchemical onyx ring 39810 → Luck of the Dwarves 39812; Alchemical onyx necklace 44546 → Grace of the elves 44548; Alchemical hydrix brooch 50460 → Brooch of the Gods 50462 |

All base and product ids above are present and named in `dumps/items.txt`; their hashes are in `magic-probe3.txt` (`item.<id>=…`).

### 2.6 Bones, fruit, orbs, obelisks

Bones to Bananas converts "all normal bones, big bones and monkey bones": 526 Bones, 532 Big bones, 3183 Monkey bones → 1963 Banana (heals 200, param 963 = 200). Bones to Peaches converts "all bones up to and including big bones" → 6883 Peach (param 963 = 500): using the cache Prayer value param 238 (×10 XP) ≤ 150 and a Bury option gives 526, 528 Burnt bones, 530 Bat bones, 532 Big bones, 2859 Wolf bones, 3125 Jogre bones (150), 3183 Monkey bones, 3185/3186 zombie monkey bones, 3187 Skeletal monkey bones; dragon/zogre/ourg/dagannoth (238 > 150) are excluded, matching the wiki exclusion list. Unpowered orb 567 → Air/Water/Earth/Fire orb 573/571/575/569 (each carries the recipe on the orb: 2655 = 567, 2656 = rune, 2657 = 564, 2666 = 30, 2667 = 3, 2645 = level, 2697 = XP×10 → 760/660/700/730 — identical to the wiki XP 76/66/70/73). Obelisk objects and their spawn tiles, read from the 950 map regions by probe 5 (`World.getRegion(...).getObjects()` over x 2500-3200, y 3300-3620 and 9400-9990) and hashed/named by probe 6 (`magic-probe6.txt`): **2152 Obelisk of Air at 3088,3569,0** (1×1, level-7 Wilderness surface above Edgeville Dungeon; wiki: "located in level 7 Wilderness … ladder north of the black demons"), **2151 Obelisk of Water at 2844,3422,0** (2×2, Water Obelisk Island off Catherby; wiki: "island off the shore of Catherby"), **29415 Obelisk of Earth at 3085,9933,0** (3×3, Edgeville Dungeon; wiki), **74862 Obelisk of Fire at 2819,9828,0** (2×2, Taverley Dungeon black-dragon area; wiki "near the black dragons"). The legacy id 2153 "Obelisk of Fire" exists in the definitions but is **not placed anywhere in the scanned map** - the implementation must bind 74862 (`object.74862=a09c61b13648e8490660c41b0bb16cc5a223096b9dfa18b1fed849389dba4011`), not 2153. None of the four has a click option (`options=[null×5]`), so the only surface is item-on-object (unpowered orb on the obelisk).

### 2.7 Native spellbook binding evidence (layout enum 7716, probe `magic-probe-layout.txt`)

Enum 7716 (`63a614bc…`) slot key 5 = struct 21289 "Magic" (attach 1477:169, wrapper 1477:167, params 3514-3517 = 1459:6/3/4/5), key 33 = 29363 "Magic Abilities" (1477:180/178), key 34 = 37419 "Magic Spells (Combat)" (1477:191/189), key 35 = 37426 "Magic Spells (Teleport)" (1477:202/200), key 36 = 37427 "Magic Spells (Skilling)" (1477:213/211). Interface groups 1460/1461/1452/1449 exist in index 3 with 12 files each (1461 file 0 sha `0aa93560…`), but no onLoad/onOp CS2 for the spell buttons has been decoded and no component hash for a spell is known. Nothing in `protocol-analysis/` mentions 1461 or the ability books. Binding the real spellbook therefore has no verified evidence in this pass (see §C).

### 2.8 Enchant Crossbow Bolt (probe 4, `magic-probe4.txt`; wiki Enchant Crossbow Bolt tables)

Enum **6761** (`4e2601c6238030b10d1088a50c152261295a1b3933c49700e28bfcf89d613b8a`, 11 entries) lists the enchanted-bolt products of the base spell; every product item carries its own recipe in item params (2640 = 4 category, 2645 level, 2696 = 4 skill, 2697 XP×10, 2653 = 10 output count, 2655+n inputs, 2665+n amounts) - the same layout the legacy `BoltEnchanting` read. The eleven bakriminel products are not in the enum but carry the same params. Wiki level/runes/XP equal the cache except Pearl (cache 29.5, wiki 29) and Red topaz (cache 33.5, wiki 33): use the cache values.

| Product (950 id) | Base bolts (id) | Level | Runes (cache = wiki) | XP (cache 2697/10) | Product sha256 prefix |
| --- | --- | --- | --- | --- | --- |
| Opal bolts (e) 9236 | Opal bolts 879 | 4 | 2 air, 1 cosmic | 9 | bbf228b6 |
| Sapphire bolts (e) 9240 | Sapphire bolts 9337 | 7 | 1 water, 1 mind, 1 cosmic | 17.5 | cab48336 |
| Jade bolts (e) 9237 | Jade bolts 9335 | 14 | 2 earth, 1 cosmic | 19 | 5ad59f36 |
| Pearl bolts (e) 9238 | Pearl bolts 880 | 24 | 2 water, 1 cosmic | 29.5 (wiki 29) | 35606c79 |
| Emerald bolts (e) 9241 | Emerald bolts 9338 | 27 | 3 air, 1 nature, 1 cosmic | 37 | 7dc752b2 |
| Topaz bolts (e) 9239 | Topaz bolts 9336 | 29 | 2 fire, 1 cosmic | 33.5 (wiki 33) | 92f82a70 |
| Ruby bolts (e) 9242 | Ruby bolts 9339 | 49 | 5 fire, 1 blood, 1 cosmic | 59 | 32fb704a |
| Diamond bolts (e) 9243 | Diamond bolts 9340 | 57 | 10 earth, 2 law, 1 cosmic | 67 | e0846232 |
| Dragon bolts (e) 9244 | Dragon bolts 9341 | 68 | 15 earth, 1 soul, 1 cosmic | 78 | 38d4d986 |
| Onyx bolts (e) 9245 | Onyx bolts 9342 | 87 | 20 fire, 1 death, 1 cosmic | 97 | 4fd787b8 |
| Ascendri bolts (e) 31881 | Ascendri bolts 31868 | 90 | 20 fire, 1 death, 1 cosmic | 120 | f98bfaef |
| Opal bakriminel bolts (e) 41623 | 41634 | 89 | 2 air, 1 blood, 1 cosmic | 118.7 | 1d3a38e1 |
| Sapphire bakriminel bolts (e) 41624 | 41639 | 90 | 1 water, 1 mind, 1 blood, 1 cosmic | 120 | 6dc6d27d |
| Jade bakriminel bolts (e) 41625 | 41644 | 91 | 2 earth, 1 blood, 1 cosmic | 121.2 | b6012574 |
| Pearl bakriminel bolts (e) 41626 | 41649 | 92 | 2 water, 1 blood, 1 cosmic | 122.5 | f1cd9a83 |
| Emerald bakriminel bolts (e) 41627 | 41654 | 93 | 3 air, 1 nature, 1 blood, 1 cosmic | 123.8 | 1ed0335d |
| Red topaz bakriminel bolts (e) 41628 | 41659 | 94 | 2 fire, 1 blood, 1 cosmic | 125.1 | 25b43c3d |
| Ruby bakriminel bolts (e) 41629 | 41664 | 95 | 5 fire, 2 blood, 1 cosmic | 126.4 | 530dadd4 |
| Diamond bakriminel bolts (e) 41630 | 41669 | 96 | 10 earth, 2 law, 1 blood, 1 cosmic | 127.7 | 168cecf5 |
| Dragonstone bakriminel bolts (e) 41631 | 41674 | 97 | 15 earth, 1 soul, 1 blood, 1 cosmic | 129 | d1cca938 |
| Onyx bakriminel bolts (e) 41632 | 41679 | 98 | 20 fire, 1 death, 1 blood, 1 cosmic | 130.3 | cf8ed696 |
| Hydrix bakriminel bolts (e) 41633 | 41684 | 99 | 20 fire, 1 death, 1 blood, 1 cosmic | 131.6 | 495501d0 |

Wiki rule: "Each cast of spell enchants up to 10 bolts" (input param 2665 = 1 with output 2653 = 10 is the cache's per-10 encoding; the implementation consumes min(10, held) base bolts and produces the same number of (e) bolts per cast). Full base-bolt hashes are in `magic-probe4.txt`.

### 2.9 Alchemy coin base (probe 7, `magic-probe7.txt`)

`ItemDefinitions.value` is decoded from item opcode 12 (`ItemDefinitions.readValues`, line 1434). The cache value equals the wiki infobox `value` for Rune platebody **45543** = 4168 (→ 2500 high / 1667 low), Battlestaff 1391 = 7000 (→ 4200 / 2800), Fire battlestaff 1393 = 15500, Dragon scimitar 4587 = 100000 (→ 60000 / 40000), Amulet of glory (4) 1712 = 17625 (→ 10575 / 7050), Rune bar 2363 = 417, Onyx bolts (e) 9245 = 15000. Magic shortbow 861 is 3600 in the cache but 1600 on the wiki (cache wins; recorded below). The pre-rework ids 1127/1079/1163/1201/1333/1319/1275 ("Rune platebody", "Rune scimitar"…) decode with `value = 1` and **no params at all** - they are retired Mining & Smithing rework shells; the live rune equipment is 45528-45548 (e.g. 45543 platebody, 45528 scimitar, 45538 2h). Any alchemy acceptance test or `;;item` example must use the live ids. Coins 995 and Cabbage 1965 have value 1 (0 coins after flooring).

---

## A. Inaccuracies (current value vs wiki vs cache)

| # | Item / method | Current value (file) | Wiki value (page) | Cache value | Severity |
| --- | --- | --- | --- | --- | --- |
| A1 | Elemental spell coverage & selection | Only the five air spells, chosen automatically by level (`Native950AutoSpells.select`) | 20 elemental spells across four elements; the player autocasts/selects one (Standard spells, Elemental spells) | Structs 14738…14800 all present with level/runes/damage (§2.1) | **High** — 15 of 20 elemental spells and every other spell are absent; a level-5+ player can never cast Water/Earth/Fire |
| A2 | Air Surge damage-scale cap | `SURGE(…, 99, 5)` | Elemental spells table: Surge spells scale to level 100 (Fire Surge infobox still shows 99) | 2879 = 100 for all four surges | Low |
| A3 | Basic elemental staff damage tier | `tier = param 23 else equip level else 1` → Staff of air/water/earth/fire = tier **1**, so the damage tier is 1 at any level | Staff of air / Elemental staves: tier 5 (accuracy 150); Air Strike "scales up to level 16" with such a staff | No param 23, no requirement; accuracy param 3 = 150 (tier-5 accuracy; battlestaff 454 = tier 30, mystic 628 = tier 40) | Medium — every new player's spell damage is capped at tier 1 |
| A4 | Staff rune supply | Only param 972 (air) is honoured (`airStaff`) | Elemental staves: water/earth/fire staves supply their rune; mud/lava/steam supply two; Elemental battlestaff all four | Params 973/974/975 present on the corresponding items (§2.4) | High (once non-air spells exist), otherwise latent |
| A5 | Combination runes | Not accepted as spell cost | Combination runes count as one of each element (mist/dust/mud/smoke/steam/lava) | Items 4694-4699 ordinary stackables | Medium |
| A6 | Magic damage formula | `Rs2CombatFormula.meleeOrRangedMaxHit(effective, 4+effective, 1)` in the server's HP units | Ability damage: main-hand spell damage = ⌊9.6 × min(weapon tier, spell level)⌋ (+ level term), 2h 14.4 ×; "spell damage caps at the level of your weapon" | 2877/2878/2879 give the exact 9.6 × level and cap per spell | Documented approximation (second pass): keep the server formula but drive the tier from the cache; not a number the verifier can compare directly |
| A7 | Magic accuracy target | Rolls against the NPC's **melee** defence bonus (`meleeDefenceBonus`) | Accuracy depends on the target's magic affinity/armour, not melee | `Native950NpcCombatProfile` has no magic defence field | Approximation, out of scope (system) |
| A8 | Enchant jewellery XP (`content/.../crafting/Enchanting.java`) | `enchantLevel * 10` = 10/20/30/40/50/60 | 17.5 / 37 / 59 / 67 / 78 / 97 (Lvl-1…6 Enchant, Enchantment spells) | no XP param; wiki values | High (if reused) |
| A9 | Lvl-3 Enchant runes (same file) | 1 cosmic + **3** fire | 1 cosmic + 5 fire | 14765: 2901 = 5, 2910 = 1 | Medium |
| A10 | Lvl-6 Enchant onyx ring product | Onyx ring 6575 → Ring of stone 6583 | Onyx ring → Ring of Fortune (Ring of Fortune page, Enchantment spells table) | 39808 "Ring of Fortune" exists; 6583 "Ring of stone" is a separate legacy item | Medium |
| A11 | Lvl-3/4 enchant animation branch (same file) | `if (enchantLevel == 3 && enchantLevel == 4)` never true — no animation for level 3/4 | – | sequences 719/720/721 present | Low |
| A12 | Enchant coverage | Sapphire…hydrix gold jewellery only | Also opal/jade/topaz/lapis (silver) and moonstone (ensouled), alchemical onyx/hydrix | All ids present (§2.5) | Medium |
| A13 | Alchemy coin value (`MagicOnItem.processAlchemy`) | `EconomyPrices.getAlchCoins(item, tier)` custom economy tiers, paid into the money pouch (`player.addMoney`) | High = 60 %, Low = 40 % of the item's cache value; coins to the backpack | `ItemDefinitions.value` (opcode 12) - §2.9: Rune platebody 45543 = 4168 → 2500/1667, Battlestaff 1391 = 7000 → 4200/2800, Dragon scimitar 4587 = 100000 → 60000/40000 (all equal to the wiki infobox value); Magic shortbow 861 = 3600 (wiki 1600); the legacy 1127 "Rune platebody" is a retired shell with value 1 | High |
| A14 | Alchemy target checks | Uses `ItemConstants.isTradeable`; noted item id rewritten in place | Untradeable/valueless items refused; noted or stacked items alch one unit per cast | – | Medium |
| A15 | Superheat Magic XP (`content/.../actions/smithing/SuperHeating.java`) | `smelt()` awards **200** Magic XP per cast (`addXp(Skills.MAGIC, 200)`, line 312) after the per-bar Smithing XP; animation 725 / graphic 148; only the nine ores 436-453 accepted | 53 Magic XP per cast plus the furnace Smithing XP (Superheat Item) | struct 14762 level 43, 4 fire + 1 nature, sequence 18300 / graphic 5230 | High |
| A16 | Superheat Smithing XP / inputs | 910 values: bronze 6.2, iron 12.5, steel 2 coal, no luminite bars | "same Smithing level, same ore amounts and Smithing experience as a furnace" | `Native950Smelting.recipes()` from item params 2645/2697/2675-2677: Bronze lvl 1 xp 1.0 (copper+tin), Iron lvl 10 xp 2.0 (2 iron ore), Steel 20 xp 3.0 (iron+coal), Silver 20 xp 3.0, Mithril 30 xp 5.0 (mithril+coal), Adamant 40 xp 7.0 (adamantite+luminite), Gold 40 xp 7.0, Rune 50 xp 10.0 (runite+luminite), Orikalkum 60 xp 13.0, Necronium 70 xp 17.0, Bane 80 xp 21.0 (2 banite), Elder rune 90 xp 26.0 | High |
| A17 | Bones to Bananas level check (`Magic.handleSpell` case 14747) | Requires level **60** for the check, then deducts with level 15; converts every unnoted item whose name contains "bones" | Level 15; only bones, big bones, monkey bones | 14747: 2807 = 15 | Medium |
| A18 | Bones to Peaches targets | Converts all "*bones*" incl. dragon/ourg | "up to and including big bones" | param 238 ≤ 150 rule (§2.6) | Medium |
| A19 | Telekinetic Grab XP (`Magic.handleSpellOnFloorItem`) | 10 | 43 | 14757: 2891 = 430 | Low (spell itself is out of reach, §C) |
| A20 | Plank Make XP (`MagicOnItem`, Lunar) | 90 | 90 (Pay-to-play guide) | – | none; Lunar is out of scope |
| A21 | Confuse level | – (not implemented) | Level-up table lists Confuse at 3; infobox 1 | 14739: 2807 = 1 | Use cache 1 |
| A22 | Crumble Undead runes | – | 4 air, 4 earth, 1 Time rune | 51273: 4 air, 4 earth only (no time-rune param; 9235 = 1) | Record both; low |
| A23 | Teleport spell coverage | Lodestones only | Varrock…Ape Atoll law-rune teleports with XP (§2.3) | Structs with 2941 tiles and 2891 XP | High |

---

## B. Missing content the framework can support

Feasibility: `data` = rows on existing code paths, `code` = moderate new logic on existing surfaces, `system` = unbound UI / instancing / large subsystem. Priority: high = needed for a normal 1-99 progression.

| # | Missing content | Feasibility | Priority | Notes (surface, data source, mechanics) |
| --- | --- | --- | --- | --- |
| B1 | All 20 elemental spells (§2.1) as autocast choices | code | **High** | Replace the hard-coded air table with rows read from the pinned structs (level 2807, element 2873, runes 2898-2901, base 2877, cap 2879, sequence 2914). Keep `select()` (strongest unlocked spell the player can afford **of the chosen element**) as the fallback when nothing is selected. |
| B2 | Spell selection (autocast) without the spellbook | code | **High** | Existing surfaces: (a) item-on-item **inside the backpack only** (`Native950Interactions.itemOnItem` rejects any hash other than `1473:5` on both ends, so the wielded staff is not a target) — using an elemental rune (554-557) or combination rune (4694-4699) on an unequipped magic weapon (`Native950CombatStyles.classify == MAGIC`) or on another rune opens `Native950ProductionMenu.openChoices("Autocast spell", …)` listing the elemental spells the player has the level for, with "Strongest available" and "None" entries; (b) `Native950Dialogues` options for a short list; (c) dev command `;;nxt spells`. Persist the chosen struct id (§D.6). |
| B3 | Elemental rune substitution from staves 973/974/975, combination staves, Elemental battlestaff, combination runes 4694-4699 | code | **High** | In `Profile.costRefusal/consume`: build the per-element requirement, subtract elements supplied by the weapon (972-975), then satisfy remaining counts from single runes first and combination runes second, in one `Native950Skilling.exchange`. |
| B4 | Basic staff tier 5 | data/code | High | `Native950CombatStyles.decode`: when no param 23 and no requirement and `isMagicTypeWeapon`, derive tier from accuracy param 3 through the pinned list (150 → 5) or a fixed row for 1381/1383/1385/1387/1389/1379; cite Staff of air infobox. |
| B5 | High/Low Level Alchemy | code | **High** | Surface: item-on-item **nature rune (561) on the target item** in the backpack → chooser "Low Level Alchemy (level 21) / High Level Alchemy (level 55)" (only the ones the level allows). Cost 3/5 fire (fire supplied by 975 staves, steam/lava staves, smoke/steam/lava runes) + 1 nature; refuse coins 995, items whose definition has no value/params (retired shells such as 1127, §2.9), untradeable/bound/lent/augmented items (`ItemConstants.isTradeable` plus `lendTemplateId/bindTemplateId` checks - the wiki's "cannot be alchemised" category has no decoded cache flag, say so), and the runes being consumed; noted/stacked targets alch one unit (wiki: "can be cast on noted items"); coins = ⌊value × 0.6⌋ / ⌊value × 0.4⌋ from `ItemDefinitions.value` added to the backpack (995 stack, needs a free slot if none); XP 65/31 after the exchange; sequence 713/712 (24891/9625 when a fire-supplying staff is wielded) + graphic 1698; action delay 5 ticks high (wiki `{{ticks|5}}`) / 3 ticks low; cancels on walk/combat like other `Native950ProductionAction`s. |
| B6 | Superheat Item | code | **High** | Surface: nature rune on an ore (436/438/440/442/444/447/449/451/453/44820/44822/44824/44826/44828/21778/44830/44832) → chooser of the `Native950Smelting.recipes()` rows that use that ore and that the backpack can supply; cast = 4 fire + 1 nature, Smithing level of the bar, one bar per cast, Magic 53 + Smithing `recipe.xp`, sequence 18300 + graphic 5230, 3-tick delay; unnoted ores only; when cast on coal/luminite prefer the highest bar the backpack can make (wiki rule). |
| B7 | Lvl-1 … Lvl-6 Enchant (all §2.5 rows) | data + code | **High** | Surface: cosmic rune (564) on the jewellery → single-choice chooser naming the spell; level 7/27/49/57/68/87; runes from structs 14742/14754/14765/14772/14785/14797; XP 17.5/37/59/67/78/97; one item per cast, 2-tick delay; animations 719/720/721 with graphics 114/115/116/452 (all verified in probe 3). Dig Site pendant is quest-gated in retail — either omit or flag as a local approximation. |
| B8 | Bones to Bananas / Peaches | data + code | High (F2P level 15) / Medium (Peaches needs the MTA unlock) | Surface: nature rune on any eligible bone → chooser; converts **every** eligible unnoted bone in the backpack in one cast (wiki), one rune cost, XP 25 / 35.5, sequence 722 + graphic 141. Peaches: gate on level 60 only (no MTA state exists) and say so. |
| B9 | Standard teleport spells with no quest gate: Taverley 19, Varrock 25, Lumbridge 31, Falador 37, Camelot 45, South Feldip Hills 10, Wendlewick 28 | code | **High** (Varrock/Lumbridge/Falador/Camelot are the wiki's power-training methods 25-58) | Surface: law rune (563) used on another rune or on an unequipped staff in the backpack (backpack-to-backpack only, see B2) → chooser of teleports the level allows; also `;;nxt spells`. Reuse the `HomeTeleport` + `Native950LodestoneTeleport.Journey` timeline with sequences 8939/8941 and graphics 1576/1577 (all verified), arrival tile from 2941, XP from 2891 awarded on arrival, 3-tick recast rule, same combat/lock/controller refusals. |
| B10 | Quest-gated teleports: Ardougne 51, Watchtower 58, Trollheim 61, God Wars Dungeon 61, Ape Atoll 64 (+1 banana), House 40 | code | Medium | Same mechanism; the server has no quest/house state, so either exclude or expose with an explicit "quest requirement not modelled" note in the report. Watchtower lands on plane 2 (2933,4712,2) — verify the floor is free. |
| B11 | Charge Air/Water/Earth/Fire Orb | code | Medium (66/56/60/63; they are the wiki's 56-66 alternative) | Surface: item-on-object unpowered orb 567 on obelisk 2152 (air, 3088,3569,0) / 2151 (water, 2844,3422,0) / 29415 (earth, 3085,9933,0) / **74862** (fire, 2819,9828,0 - the placed object; legacy 2153 has no spawn) via a new `itemOnObjectMode` mode 10; cost 30 elemental + 3 cosmic (elemental part suppliable by the matching staff), Magic level from the orb's 2645 (66/56/60/63), XP from the orb's 2697/10 (76/66/70/73), sequence 18604-18607 + graphics 149-152, one orb per cast with a Make-X count (wiki: "a make-x screen allows for automatic inventory completion"), 2-tick delay. Add `;;nxt obelisk <air|water|earth|fire>` teleports to the tiles above (§2.6, probe 5); the air obelisk stands in level-7 Wilderness, so the route must not require PvP state. |
| B12 | Curse spells: Confuse 1, Weaken 11, Curse 19, Vulnerability 66, Enfeeble 73, Stagger 80 | code | Medium (Confuse is the F2P 1-7 method: 13 XP/cast) | Combat spells with XP on a successful cast (2891) and a −5 %/−10 % accuracy/damage/defence debuff for 60 s; one active curse per target; runs through the same combat loop as a selected spell (no damage). |
| B13 | Bind 20 / Snare 50 / Entangle 79 | code | Medium | XP 30/60/90; freeze the NPC for 3-12 / 4.5-18 / 6-24 s ("creatures 18 s" text in 14766) with a 5 s immunity; needs a freeze flag in `Native950MeleeCombat` follow logic. |
| B14 | Enchant Crossbow Bolt - all 22 recipes of §2.8 (opal 4 … ascendri 90; bakriminel 89-99) | data + code | Medium (Opal 4 / Sapphire 7 / Jade 14 are F2P-level fillers; bakriminel rows are the only 89-99 skilling XP in the standard book) | Cosmic rune (564) on any base bolt stack in the backpack → single-choice chooser naming the recipe; read level/runes/XP/count from the product item's params (2645/2655-2665/2697/2653) exactly as `Native950Smelting` reads bars, pinned via enum 6761 + the 22 product items; consume min(10, held) base bolts + the rune set per cast, produce the same count of (e) bolts, XP once per cast; 2-tick delay; Make-X repeats while bolts and runes last. |
| B15 | Slayer Dart 50, Divine Storm 60, Storm of Armadyl 77, Crumble Undead 78, Polypore Strike 80 | code | Low | Special weapon/quest/undead gates; Slayer Dart needs Slayer 55 and a slayer staff; Storm needs armadyl runes 21773 and a quest; Crumble Undead needs an undead classification of NPCs. |
| B16 | Cast-speed rule for skilling spells | code | High (part of B5-B8) | Use the wiki cooldowns (alch 5/3, superheat 3, enchant 2, teleport 3) as `ActionManager` delays; never start a second cast before the delay elapses. |
| B17 | Dev/test routes | code | Medium | `;;nxt spells` (chooser), `;;nxt mage` (walk beside a low-level creature with a staff of air and 200 runes supplied like `;;nxt skilling`), `;;nxt obelisk <element>`. |

Level-band coverage after B1-B9: 1-16 Air/Water/Earth/Fire Strike + Confuse; 7 Lvl-1 Enchant; 15 Bones to Bananas; 17-40 Bolts; 21 Low Alchemy; 25/31/37 Varrock/Lumbridge/Falador; 27 Lvl-2; 41-61 Blasts; 43 Superheat; 45 Camelot; 49 Lvl-3; 55 High Alchemy; 57 Lvl-4; 62-80 Waves; 68 Lvl-5; 81-99 Surges; 87 Lvl-6 — every band has at least one retail method.

---

## C. Out of reach (concrete blockers)

| Item | Blocker |
| --- | --- |
| Real Magic ability book / spellbook UI (interface 1461, layout slots 5/33/34/35/36) | No decoded CS2 for the spell buttons' onLoad/onOp, no component hash for any spell, nothing in `ui-bindings-950.json` or `protocol-analysis/`; the client sends spell casts as interface-component-on-item/NPC packets whose hashes the router cannot verify. Needs a UI-evidence pass like the action bar (1430:0 onLoad 8109) before binding — `system`. |
| Action-bar autocast slot, "Autocast" outline, spellbook filters | Depend on the ability book above. |
| Retail damage/accuracy (EOC ability damage, magic affinity, adrenaline, abilities, dual-wield off-hand spells) | The server keeps its classic tick engine and NPC profiles have no magic defence; documented approximation since the second pass. |
| Telekinetic Grab | Needs a spell-on-ground-item packet/component; no bound surface. |
| Tele-other Lumbridge/Falador/Camelot | Requires another player with Accept Aid and a confirmation dialogue on the target; no native accept-aid state. |
| Quest/unlock gates: Plague City (Ardougne), Watchtower, Eadgar's Ruse (Trollheim), RFD (Ape Atoll), house ownership (House Teleport), Mage Training Arena (Bones to Peaches, cache 4030=12698), The Dig Site (Dig Site pendant), Ritual of the Mahjarrat (Storm of Armadyl), Desert Treasure / Lunar Diplomacy (Ancient/Lunar books) | No quest state in the native save; any inclusion must be flagged as ungated. |
| Ancient Magicks and Lunar spellbooks, Spellbook Swap, Borrowed Power, Daemonheim spells | Spellbook switching UI/altars, quest gates, and (for Lunar) 30 individually scripted effects; structs exist but this pass is standard-book only. |
| Lunar skilling methods the P2P guide lists for 66-99: Humidify 68, Hunter Kit 71, Superglass Make 77, String Jewellery 80, Plank Make 86, Sift Soil 91 | All require Lunar Diplomacy (and Dream Mentor for Humidify/Plank Make) plus the Lunar book being active; the native save has no quest or spellbook state and the astral-rune Lunar altar switch is not bound. Standard-book coverage of the same bands: Charge orbs 56-66, Lvl-5/6 Enchant 68/87, Ape Atoll/Tele-other 64-90, bakriminel bolt enchanting 89-99 (B14), High Alchemy 55-99, Surges 81-99. |
| Magic tablets, Enhanced alchemy animation override, Explorer's ring free casts, Alchemiser | Not part of ordinary training; the tablet lectern needs the house system. |
| Rendered spell projectiles (2933/2940) | Projectile packets are not part of the native layer ("rendered projectiles remain later work"). |

---

## D. Prioritised implementation plan

### D.1 New files (owned by Magic)

1. `resources/native950/magic-fourthpass-950.properties` — pins generated by a dump tool (copy `MagicAuditProbe3` into `game/com/rs/game/player/client/Native950MagicAssetDump.java`): `enum.6740`, `enum.7716`, `struct.<id>` for every standard spell used (all 71 hashes are already in `magic-probe3.txt`), `object.2151/2152/29415/74862` (not 2153 - it is unplaced), `enum.6761`, `sequence.712/713/719/720/721/722/4463/8939/8941/9625/18300/18604-18607/24891/37250-37291/37296/37297`, `item.<id>` for runes 554-566 + 9075 + 4694-4699, staves/wands in §2.4, every jewellery base/product in §2.5, bones 526/528/530/532/2859/3125/3183/3185/3186/3187, 1963, 6883, 567/569/571/573/575, the 22 base + 22 enchanted bolt items of §2.8, the ores/bars used by superheat, and 995.
2. `resources/native950/magic-spells-950.tsv` — one row per standard spell: struct, name, kind (elemental/curse/bind/skilling/teleport), level, element, air/water/earth/fire/mind/body/chaos/death/blood/soul/nature/cosmic/law counts, base damage ×10, scale cap, XP ×10, sequence, alt sequence, graphic, cooldown ticks, arrival x/y/plane, members, unlock note. Values are copied from the cache structs and cross-checked against the wiki at load time (a mismatch between the TSV and the pinned struct must fail `verifyCacheBindings`).
3. `resources/native950/magic-enchanting-950.tsv` — spell struct, base item, product item, wiki page.
4. `resources/native950/magic-bones-950.tsv` — bone id, banana-eligible, peach-eligible (from §2.6).
5. `game/com/rs/game/player/client/Native950Magic.java` — loads the pins/TSVs, `verifyCacheBindings()`, `Spell` records (`fromStruct`), `elementalSpells()`, `spell(struct)`, `runeCost(spell, weaponId)` implementing B3, `damageScale(spell, level, weaponTier)` (`min(max(level, spell.level), cap, tier)`), per-player autocast state (`autocast(Player)`, `setAutocast(Player,int)`), `select(Player)` fallback (strongest affordable spell of the chosen element, or air).
6. `game/com/rs/game/player/client/Native950MagicUtility.java` — alchemy (B5), superheat (B6), enchant (B7), bones (B8), charge orbs (B11): `pair(int a,int b)` → chooser rows for `Native950Interactions.itemOnItem`, `acceptsItem(WorldObject,int)` for obelisks, and `Native950ProductionAction`-style actions with the wiki tick delays. Coins go to the backpack through `Native950Skilling.exchange(consumed, produced{995×coins})` in the same transaction as the item removal.
7. `game/com/rs/game/player/client/Native950MagicTeleports.java` — teleport rows from the TSV (B9/B10), refusal rules copied from `Native950LodestoneTeleport.refusal`, a `Journey`-like class using sequences 8939/8941 and graphics 1576/1577, XP on arrival.
8. `game/com/rs/game/player/client/Native950MagicMenu.java` — builds the `Native950ProductionMenu.Choice` lists (autocast chooser, spell-on-item chooser, teleport chooser).
9. `game/com/rs/game/player/client/Native950MagicAcceptance.java` — acceptance program (D.7).
10. `tests/modern947/Native950MagicTest.java` — JUnit for pure logic (D.7).

### D.2 Existing files to touch (one-line hooks / local edits)

- `Native950AutoSpells.java`: keep the class (tests reference it) but make `select(level)` delegate to `Native950Magic` air rows and fix `SURGE` cap 99 → 100 (A2).
- `Native950CombatStyles.java`: `Profile.airStaff` → element supply bit set from params 972-975 (A4); `costRefusal/consume/maxHit` use `Native950Magic.autocastOrDefault(player)` (B1-B3); tier derivation for basic staves (A3/B4); set `Profile.animation` from the spell's 2914 when a spell is selected (elemental cast sequences differ per spell; the weapon struct's 2914 = 18321 is the generic staff attack).
- `Native950MeleeCombat.java`: no change needed for elemental spells; B12/B13 need a `frozenUntil` tick on `Fighter` (skip `follow` while frozen) and a per-fighter curse map — add fields only.
- `Native950CombatExperience.java`: unchanged (elemental spells give no cast XP; curses/binds award their 2891 XP from the caster path in `Native950Magic`, not here).
- `Native950Interactions.java`: in `itemOnItem`, before the "not available yet" rejection, add `java.util.List<Native950ProductionMenu.Choice> magic = Native950MagicUtility.pair(player,action.sourceItemId(),action.sourceSlot(),action.targetItemId(),action.targetSlot());` and open it with `productionMenu.openChoices("Cast a spell", magic)`; in `itemOnObjectMode` add `if(Native950MagicUtility.acceptsItem(object,itemId))return 10;` and in `completeItemOnObject` `else if(mode==10)productionMenu.openChoices("Charge orb",Native950MagicUtility.obeliskChoices(player,object,action.sourceItemId()));`.
- `Native950DevelopmentCommands.java`: `;;nxt spells`, `;;nxt mage`, `;;nxt obelisk <element>` cases and the help line.
- `com/rs/tools/modern/Native950CachePreflight.java`: `com.rs.game.player.client.Native950Magic.verifyCacheBindings();`.
- `Native950SkillProgress.java`: version 5 block (D.6).

### D.3 Order of work

1. Pins + `Native950Magic` table + `verifyCacheBindings` (blocks everything else).
2. B1/B3/B4/A2 in `Native950CombatStyles` with the autocast fallback (no UI yet) — regression-run `Native950CombatStylesAcceptance`, `Native950CombatSecondPassTest`, `Native950CombatStylesTest`.
3. B2 autocast chooser (rune-on-staff item-on-item + `;;nxt spells`) and persistence (D.6).
4. B5 alchemy, B7 enchanting, B6 superheat, B8 bones (all on the item-on-item chooser).
5. B9 teleports (+ B10 flagged), `;;nxt` routes.
6. B11 charge orbs, B12 curses, B13 binds, B14 bolt enchanting, if time allows.

### D.4 Pins needed (from `magic-probe3.txt`; the implementation regenerates the file with the dump tool)

Structs (all 71 listed, e.g. `struct.14738=3b63d06ab62cceb2995592be60116d871f21d12150a677b46443801eb4d0bc5e`, `struct.14770=0d1782f260cde3869552dc551e4a217f51b73a59dfa347885f2313baa4797c59`, `struct.14762=d5482ccd49cba5db00c8429f6e44993e8b2abad5e2aa4b13008a7d81b61912a3`, `struct.14742=1d7108a1d678152dc955eb3b3872f640604be65306868950a3ec1906837ec9d7`, `struct.14797=02e2be72eb2eef1e2a0ec0883ec7bcdfcc7c675c41c13a22aa81cd90d15664c3`, `struct.14753=011f2f17aa4b9ff5f94e99ecb79bc6573c7460d05988d7ca21c7376be931a4f2`, `struct.14800=cf0abd2ddc46281d481c19f599bc43861c9e4f6c051b70bf3b060a346521614d`), enums `enum.6740=72926682822aac66097fcc64db49d4ea8bd8711f8c1b482e2f0ffbe6e1ce2b79`, `enum.7716=63a614bce39c6953c96821e6fda3ad88ea42b5d3a6d0b8feb82819b2ce84694a`, objects `object.2151=72fb6ae84b31aa1647af066ac5135ed12ba57d11e2a8d5f53946b44e46d4b543`, `object.2152=ee3b0e2983e375e0724bb3585e9554ccd19c06c55bb9fa7adb44de3d8cf91f4c`, `object.74862=a09c61b13648e8490660c41b0bb16cc5a223096b9dfa18b1fed849389dba4011` (fire obelisk placed at 2819,9828,0; the legacy `object.2153=96412760…` is unplaced and must not be bound), `object.29415=61bf74f7bee0dfe3cd26a07353df7496ed4e460ae91ce4af68d43240dca35a8d`, `enum.6761=4e2601c6238030b10d1088a50c152261295a1b3933c49700e28bfcf89d613b8a` with the 22 enchanted-bolt product hashes and their 22 base-bolt hashes in `magic-probe4.txt` (e.g. `item.9236=bbf228b656684b40a240f534d324665ce37f4a7c868b90de190e8849a041aa16`, `item.41633=495501d0d6781af87e3878ec22395e4a1fe0cf5fdd6f20dd2111111ad3f985ca`), sequences (`sequence.712=22133b24…`, `713=db282608…`, `722=8f784618…`, `8939=dfb90dad…`, `8941=e52dcf5c…`, `18300=c836ad0c…`, `37251=be9d9d68…` … full list in the evidence file), 136 item hashes (runes, staves, jewellery, bones, orbs, ores/bars, coins) — none missing.

### D.5 Data values the implementation must use (summary)

- Elemental spells: §2.1 rows (level, runes, base ×10, cap) — read from structs, cross-checked with the TSV; XP 0.
- Skilling XP: Lvl-1…6 Enchant 17.5/37/59/67/78/97; Low/High Alchemy 31/65; Superheat 53 (+Smithing per `Native950Smelting` row); Bones 25/35.5; Charge orbs 66/70/73/76 (orb param 2697/10); teleports from 2891/10 (Taverley 38, Varrock 35, Lumbridge 41, Falador 48, Camelot 55.5, Ardougne 61, Watchtower 68, Trollheim 68, GWD 68, Ape Atoll 74, South Feldip 19, Wendlewick 38, House 30).
- Delays: alch 5/3 ticks, superheat 3, enchant 2, bones 2 (no wiki cooldown; treat as one action), teleport 3, orb 2.
- Coins: `Math.floor(value*0.6)` / `Math.floor(value*0.4)` per unit, min 0 → refuse when 0.

### D.6 Persistence (version 5 addition to `Native950SkillProgress`)

Append after the version-4 toolbelt block, guarded by `version>=5`: one `int autocastSpell` — the pinned standard-book struct id of the selected elemental spell or `-1`. Validation on decode: value must be `-1` or one of the 20 elemental struct ids in `magic-spells-950.tsv`; anything else throws `IOException("Invalid autocast spell.")`. `capture` reads `Native950Magic.autocast(p)`, `restore` calls `Native950Magic.setAutocast(p,value)` (which re-validates the level and silently clears an unaffordable choice). No other state.

### D.7 Acceptance checks to add (`Native950MagicAcceptance`, `s4_run magic com.rs.game.player.client.Native950MagicAcceptance`)

1. `verifyCacheBindings()` passes; every TSV row matches its struct's 2807/2873/2898-2901/2877/2879/2891/2941.
2. For each of the 20 elemental spells: at level `lvl-1` the chooser refuses; at `lvl` it is selectable; `consume` removes exactly the cache rune counts; a 972/973/974/975 staff removes only the other element; a mud/lava/steam staff removes nothing for Water/Earth… combos; Elemental battlestaff removes nothing; a single mist rune satisfies 1 air + 1 water for Water Strike; no XP is added by the cast itself; damage tier = `min(level, weaponTier, cap)` with Air Surge cap 100 and Staff of air tier 5.
3. Alchemy: Battlestaff 1391 (value 7000, wiki = cache) → 4200 / 2800 coins in the backpack, 65 / 31 base XP, staff removed, 5 fire + 1 nature removed (only nature with a staff of fire 1387, a lava/steam staff, or a smoke/steam/lava rune supplying the fire part); Rune platebody 45543 (4168) → 2500 / 1667; the retired shell 1127 (value 1, no params) is never offered; coins 995 refused; a noted Battlestaff 1392 alchs one; full backpack without a coin stack refused before any consumption; level 20/54 refused; a second cast started within 5 ticks of a high alch waits.
4. Superheat: iron ore ×2 → iron bar, Magic 53 + Smithing 2.0; coal + iron + mithril prefers mithril; noted ore refused; missing Smithing level refused; runes removed once per bar; one bar per cast.
4b. Enchant Crossbow Bolt: 25 opal bolts 879 + 2 air + 1 cosmic at level 4 → 10 opal bolts (e) 9236, 9 XP, 15 base bolts left; 7 sapphire bolts 9337 → 7 sapphire bolts (e) 9240 (min(10, held)), 17.5 XP; hydrix bakriminel 41684 refused at 98 and accepted at 99 (131.6 XP); pearl gives 29.5 (cache).
4c. Charge orbs: unpowered orb 567 on 74862 at 2819,9828,0 with 30 fire + 3 cosmic at 63 → fire orb 569 and 73 XP; refused at 62; with a staff of fire only the 3 cosmic are removed; orb on 2152 (3088,3569,0) at 66 → air orb 573, 76 XP; the legacy id 2153 is not a valid target.
5. Enchant: sapphire ring → ring of recoil (17.5 XP, 1 water + 1 cosmic); onyx ring → Ring of Fortune 39808 (97 XP, 20 earth + 20 fire + 1 cosmic); level 6 refused at 86.
6. Bones: backpack with bones, big bones, monkey bones, dragon bones → bananas for the first three only, dragon bones untouched, 25 XP, runes removed once; peaches at 60 include bat/wolf/jogre bones, exclude dragon.
7. Teleports: Varrock at level 25 lands on 3212,3434,0 after the 8939/8941 timeline, 35 XP on arrival, runes removed at start, refused at 24, refused within 10 s of combat, cancelled by walking before departure with no rune loss.
8. Persistence round-trip: autocast Fire Bolt saved and restored; a tampered struct id fails decode; an unaffordable saved spell restores to none.
9. Regression: `Native950CombatStylesAcceptance`, `Native950CombatSecondPassTest`, `Native950CombatStylesTest`, `Native950LodestoneTeleportTest`, `Native950SkillProgressTest` still pass; full `s4_compile magic` before the final commit.

JUnit (`Native950MagicTest`): rune-cost arithmetic with staves/combination runes, `damageScale` table for all 20 spells at levels 1/16/17/40/41/61/62/80/81/99/120 with tiers 5/30/40/75/100, alch coin rounding, bone eligibility from param 238, TSV/struct cross-check, save-block encode/decode bounds.

---

## Persistence

Only the version-5 `int autocastSpell` described in D.6 is proposed; nothing is written in this audit stage.

## Wiki/cache disagreements recorded

- Fire Surge infobox `damage_scale = 99` vs cache 2879 = 100 and the Elemental spells table (100): use 100.
- Confuse: level-up table 3 vs infobox/cache 1: use 1.
- Crumble Undead: wiki adds a Time rune; cache struct lists only 4 air + 4 earth (the extra requirement is not encoded in the rune params): out of scope, recorded.
- Superheat Smithing XP/inputs: the wiki defers to the furnace values; the cache furnace rows (bronze 1.0, iron 2.0 with 2 ore, …) are the retail 950 values and differ from the 910 `SuperHeating` constants.
- Enchant Crossbow Bolt XP: Pearl cache 29.5 vs wiki 29; Red topaz cache 33.5 vs wiki 33 (product params 2697 = 295 / 335): use the cache.
- Magic shortbow 861 value: cache 3600 vs wiki infobox 1600 (all other sampled alch values agree): use the cache, but do not use 861 as an acceptance example.
- Obelisk of Fire: the wiki/legacy id 2153 exists in the definitions but the 950 map places 74862 at 2819,9828,0; bind 74862.
- Legacy rune equipment 1127/1079/1163/1201/1333/1319/1275 are retired Mining & Smithing rework shells (value 1, no params); the live items are 45528-45548.
