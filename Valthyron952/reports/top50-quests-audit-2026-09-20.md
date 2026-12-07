# TOP50 #13 Multi-stage varbit quests - audit (stream `quests`, 20 September 2026)

Baseline e92f813, worktree `temp/top50/wt/quests`, branch `top50/quests`. This audit precedes implementation.

## 1. Goal and audited gap

Original goal #13: "297 of the 362 catalogued quests use a varbit rather than a varp for state, some running stages 5 to 175. The save field and status reader already handle the range; each quest needs its own guard."

Audit row #13 (Partial): Druidic Ritual is the only varbit quest; `status` treats any stage >= 8 as complete and masks flags with `&7`; Restless Ghost/Sheep Shearer/Witch's Potion/Cook are varp quests and do not finish the varbit goal; strict saved-state tests are missing.

Catalogue facts measured on the paired 950 cache with a probe over `Native950QuestCatalog` (`temp/top50/out/quests-catalog.tsv`, 362 rows): **297 varbit-only, 65 varp-only, 0 mixed; 48 of the varbit quests are free-to-play.** The catalogue's op3/op4/op22 rows give each quest's variable, started value and completed value; those are the only stage values the cache declares. Intermediate values are the server implementation's own transitions.

## 2. Defects in the current implementation (a)

| # | Where | Defect | Effect |
| --- | --- | --- | --- |
| D1 | `Native950DruidicRitual.status` | `s>=COMPLETE?2:...` | A saved stage 9, 15, 175 or 1,048,576 is reported **complete** and earns 4 QP without the quest ever having been finished. |
| D2 | `Native950DruidicRitual.publish` | `Math.min(15,stage)` is written to varbit 13366 | The client's own quest list treats any value >= 8 as complete, so a corrupt stage displays as finished even where the server would not award. |
| D3 | `Native950DruidicRitual.flags` | `&7` mask | Saved flags 8..255 at stage 2 are silently accepted as a legal sub-state; flags on stages other than 2 are silently zeroed instead of being recognised as malformed. |
| D4 | `Native950DruidicRitual.journal/dialogue` | stage 3..7 reach the "not supported" journal line only by accident of `stage!=STARTED`; stage >= 8 with flags is described as complete | Same root cause as D1. |
| D5 | `Native950SheepShearer.status` | `stage==COMPLETE?2` without `valid(p)` | Stage 21 with flags 2..255 (only flag 1 is legal there) is reported complete although `deliver`/`claimBonus` refuse it; stage 5 with flags 1 reports started although every transition refuses. |
| D6 | `Native950CooksAssistant.stage` | out-of-range stage (3..MAX_STAGE) is clamped to NOT_STARTED | The quest reports not started **and** `start` succeeds, overwriting the malformed row with stage 1: the one place where a malformed state is silently destroyed. Flags outside `FLAG_MASK` at stage 1 are masked rather than refused. |
| D7 | `Native950RestlessGhost`, `Native950WitchsPotion` | already fail closed (`valid` gates status, start, publish and every transition; status 0 for a malformed row) | No defect; they choose "not started" rather than "last legal in-progress state". Documented, left unchanged; their acceptances assert the current rule. |

Rule adopted for D1-D6 (documented in the final report): a malformed or unsupported saved row is reported as **in progress** (status 1) when its stage is non-zero, never as complete; it is published to the client as the quest's **started** value (the last legal in-progress value that carries no sub-state), the journal says the saved state is unsupported, every transition and reward requires an exact legal state, `start` refuses because the stage is non-zero, and the row is never rewritten. One warning per player per session is logged. A zero stage with non-zero flags is treated the same way except that status is 0 (nothing to protect but nothing to award either); Cook's Assistant's zero-stage `FLAG_REFUSED` remains legal.

## 3. Missing content the framework supports (b)

### Candidate evaluation (paired 950 catalogue; NPC/object/item ids from `dumps/*.txt`, placements from `data/npcs/spawns.json` and the live map)

| Quest | Key/def | State var | Stages | Verdict |
| --- | --- | --- | --- | --- |
| Imp Catcher | 7/72 | **varp 2669** {1,2} | 2 | Rejected: varp, not varbit. |
| Doric's Quest | - | absent (replaced 2012 by What's Mine is Yours 3/varbit 9998 {4..55}; Doric's Task I-IV are miniquests on varbit 10010/10012/10011/10014 {1..3/5}) | - | Rejected: WMIY needs Living rock brawler encounters, a Sir Amik cutscene and Doric's cave instance; the Tasks need the Gofannon amulet WMIY awards and the Artisans' Workshop. |
| Goblin Diplomacy | 6/137 | **varbit 9363** (varp 2137 bits 0-5) {1..6} | 6 | **Selected.** Generals 4493/4494 spawned at 2956/2957,3510; crates 16560 (2949,3507,0), 16559 (2959,3517,0), 16561 (2955,3497,2) exactly on the wiki pins with a `Search` option and no varbit morph; goblin mail 288, dyes 1763/1765/1767/1769 already combine through `Native950Dyes` (288+1769 -> 286, 288+1767 -> 287, 1763+1765 -> 1769); rewards gold bar 2357 + Crafting XP lamp 41353 (cache param 58 = 2000 = 200 XP, 4242 = Crafting) + 5 QP. Grubfoot is shell 4495 (varbit 9367, varp 2137 bits 9-10 -> 4496 brown, 4497 orange, 4498 blue, 3 hidden); the shell is not an admitted spawn id, so the changing-room scene needs a private child NPC per player. Aggie 922 (3086,3261) has the cache `Make-dyes` option; Wyson 36 (2998,3376) sells woad leaves. |
| Vampyre Slayer | 16/258 | **varbit 9655** (varp 2170 bits 0-1) {1..3} | 3 | **Selected.** Morgan 755 at 3100,3268; garlic drawers 46250 at 3096,3270,1; Dr Harlow 756 is in the cache but the spawn file places him elsewhere, wiki pin 3222,3397 (Blue Moon Inn) is clipped in the paired map, adjacent free tile 3222,3396 is used; bartender 733 at 3226,3399 (beer 2 coins); stake 1549, stake hammer 15417, garlic 1550, beer 1917; coffin 158 (3080,9785,0, 3x3, `Open`); Count Draynor 9357 lvl 28 with cache melee params 29=316, 641=3000 (300 LP), 14=6, 2865=316; reward Combat XP lamp 41374 (58=48250 -> 4,825 XP, 124=10 level gate) + 3 QP. |
| Ernest the Chicken | 5/15 | **varp 2183** {1,3} | - | Rejected: varp. |
| Rune Mysteries | 194/358 | varbit 16863 {1..170} | 170 | Rejected: 2012 rework with Wizards' Tower/Ariane cutscenes and an instanced rune essence mine sequence (`REBUILD_REGION` unverified). |
| Gunnar's Ground | 17/341 | varbit 9188 {5..100} | 100 | Rejected: Dororan (1175) is not placed, the ending is a cutscene at the barbarian village and the poem/ring exchange needs Crafting content the port does not route; larger than the two selected. |
| Demon Slayer | 2/51 | varbit 17841 {1..9} | 9 | Rejected: 2014 rework needs the Silverlight crypt trials (mind puzzle, faith maze, 10 skeletons), cultist barriers and the Delrith arena cutscene - instanced content. |
| Pirate's Treasure | 9/60 | **varp 2227** {1,4} | - | Rejected: varp. |
| Prince Ali Rescue | not in this catalogue by that name (2026 removal) | - | - | Rejected. |
| Black Knights' Fortress | not in this catalogue by that name | - | - | Rejected. |
| Other F2P varbit quests (Wolf Whistle, Blood Pact, Swept Away, Myths of the White Lands, Stolen Hearts, Song from the Depths, Missing Presumed Death, Broken Home, Perils of Ice Mountain, Death Plateau, A Soul's Bane, ...) | - | varbit | 13..200 | Rejected for this pass: each needs an instanced area or cutscene chain (`REBUILD_REGION` refused as unverified) or an unbound system (Summoning obelisk, Dungeoneering). |

### Content to build

1. Goblin Diplomacy end to end: generals' dialogue (accept, hints, three handovers via item-on-NPC), three once-only crates (server flags), private Grubfoot in the handed colour, completion scroll, saved pending reward (gold bar + lamp), lamp Rub = 200 Crafting XP, journal per stage, cache pins, acceptance.
2. Natural dye channel: Aggie `Make-dyes` (3 redberries / 2 onions / 2 woad leaves + 5 coins -> red/yellow/blue dye) and Wyson's 20-coin two-leaf woad purchase, so the quest is completable without spawned dyes. Onion picking already exists (Witch's Potion); redberry bushes are Farming only, so red dye depends on redberries the player already holds or grows.
3. Vampyre Slayer end to end: Morgan accept, garlic drawers, Blue Moon Inn beer (bartender, 2 coins), Dr Harlow (beer -> stake + stake hammer, replacements), coffin -> private Count Draynor with a quest-only profile, kill credited through the native combat death chain: with an ordinary stake and stake hammer the count is staked (stake consumed); without them his dark magic regenerates him and he returns to the coffin; Morgan completion, saved pending lamp, lamp Rub with a level-10 combat-skill choice, journal, pins, acceptance.
4. Strict state readers and JUnit tests for Druidic Ritual, Sheep Shearer and Cook's Assistant (D1-D6).

## 4. Out of reach (c)

- Retail cutscenes (Grubfoot's changing room camera, the coffin/stake opening, Count Draynor's stone collapse) are narrated in dialogue and chat; no animation, camera or graphic ids are guessed.
- Count Draynor's prison cell on defeat and garlic's numeric weakening are not stated with a retail value on the wiki; defeat uses the ordinary death path and garlic is a message only. Both stated as approximations.
- Crate varbits 9364/9365/9366 (varp 2137 bits 6-8) sit beside the quest varbit and are probably retail's crate flags, but no client script evidence names them; crate state stays in saved server flags and those varbits are not written.
- Grubfoot's retail per-player transform (shell 4495) cannot be spawned by this world (`Native950IdValidity` does not admit the shell, `createNative950Diagnostic` refuses transform bases); a private concrete child NPC is used per player.
- Achievements for either quest (#17) and Adventurer's Log entries are outside this stream.

## 5. Commands used for this audit

```
t5_compile quests                                  # clean, exit 0
t5_probe quests .../QuestCatalogProbe.java QuestCatalogProbe <out.tsv>
t5_probe quests .../QuestMapProbe.java QuestMapProbe
t5_probe quests .../QuestDefProbe.java QuestDefProbe
```
Wiki pages fetched to `temp/top50/wiki/quests/`: Goblin Diplomacy (+quick guide, transcript, Grubfoot, General Wartface, goblin mail, Crafting XP lamp, Aggie + transcript, Wyson, woad leaf, redberries), Vampyre Slayer (+quick guide, transcript, Count Draynor, Dr Harlow, Blue Moon Inn, bartender, stake, stake hammer, garlic drawers, coffin, Combat XP lamp), Imp Catcher, Demon Slayer (+quick guide), Ernest the Chicken, Rune Mysteries, Gunnar's Ground, Pirate's Treasure, Doric's Task I, What's Mine is Yours.
