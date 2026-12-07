# Round 6 `skillingfix` audit (2026-09-22)

Stream: `skillingfix` (priority 9). Goals #27, #48, #38, #40, #28, plus the long-failing
`Native950InventionFourthPassAcceptance`. Baseline `029136b`, branch `r6/skillingfix`.
Every number below was re-read from the RS3 wiki (fetched into `temp/top50/wiki/r6-skillingfix/`)
and from the 950 cache (`SkillingfixCacheProbe`, log `temp/top50/out/r6-skillingfix-cacheprobe.log`).
The survey's figures were treated as leads only.

Engine unit: `Player.getMaxHitpoints()` is `Constitution * 10`, so **1 engine HP = 10 wiki life points (LP)**.

## (a) Defects

| # | Defect (baseline 029136b) | Evidence | Player impact |
|---|---|---|---|
| D1 | `Native950Portents.restore` has no production caller, so restoration portents made by the weave recipes do nothing. | `grep Native950Portents` finds only the class and its JUnit test. | Players carry a portent through a fight and it never activates. |
| D2 | `Native950Portents` stores wiki LP (150..2300) and heals that many **engine** HP: 10x too much. The class comment wrongly says the units are equal. | Wiki `Portent of restoration I`: "automatically heal 150 life points". | Wiring it as written would heal portent I for 1,500 LP. |
| D3 | No Constitution gate. Every ordinary portent's examine says "Requires level N Constitution": 10/15/25/30/40/50/62/80/88/93 for I-X. The disambiguation table says 95 for X, but the item's own page and examine say 93, so 93 is used. | Wiki pages `Portent of restoration I`..`X`. | A level-3 character could use a portent X. |
| D4 | The portent heals through `applyHit(HEALED_DAMAGE)`, whose healing splat Native950 has never proven (`Native950LifeSigns.java:50` avoids it for that reason). | Code. | Unverified client splat. |
| D5 | Native combat bypasses `Player.applyHit`: `Native950MeleeCombat.damage` sets HP directly (`:666-667`), so no defensive effect can run for native players. | Code. | The portent needs a hook in `damage()` for player targets. |
| D6 | Daemonheim food heals 10x too much: `Native950DaemonheimResources.java:211` heals the legacy pre-EoC value `*10` in engine HP. Heim crab = 200 engine = 2,000 LP. | Wiki: Heim crab 200, Red-eye 250, Dusk eel 500, Giant flatfish 750, Short-finned eel 1,000, Web snipper 1,250, Bouldabass 1,500, Salve eel 1,750, Blue crab 2,000, Cave moray 2,250 LP (each fish's own page). | A heim crab fully heals a level-10 character. |
| D7 | Eleven wiki-published pet modifiers are set to -1 ("unpublished"): Archaeology 40, Attack 48, Strength 48, Defence 48, Ranged 48, Magic 48, Necromancy 48, Constitution 16, Prayer 40, Slayer 42, Summoning 23. | Wiki `Skilling pets`, "Experience-based" table (fetched 2026-09-22). | Archie can never drop, even though Archaeology XP flows. |
| D8 | Archaeology XP sites never roll the pet: `Native950Archaeology.java:237` (excavation), `:269` (material cache), `:376` (restoration), `:420` (screening). | Code. | As D7. |
| D9 | The XP-lock rule is inverted: `roll` refuses when `p.isXpLocked()`. | Wiki `Skilling pets`: "If experience gain is blocked via Nastroth, players are still eligible to receive skilling pets on experience drops." | XP-locked players never get pets. |
| D10 | Ground fires never roll Bernie; only bonfires do. | Wiki `Game tick/Ticks per action`: "Lighting a fire: 4 per item", "Lighting a fire via a Pyrelord: 5 per item". | Line firemaking can never give the pet. |
| D11 | Dwarven army axe adds +3 Mining XP on every rock (`Mining.java:1074`). | Wiki `Mining` boosts table and `Dwarven army axe`: "+3 experience per strike when mining copper or tin". | Extra XP on every rock. |
| D12 | Dragon manure 43965 is not an ultracompost input. | Wiki `Ultracompost`: "A bucket of dragon manure or Infernus pyroclasts will fill the compost by one unit"; cache item 43965 "Dragon manure". | Refused at the compost mound. |
| D13 | `Native950InventionFourthPassAcceptance` has failed for 3-5 rounds with "Version-5 Invention block is not u16(20) + 20 bits + u8 progress" (reproduced on 029136b). Root cause: the **test** counts the bytes after the Invention block backwards and omits the Music block (u16 track count + tracks) and the optional feature-state extension that `V5.encode` writes after Quests. The save layout is correct and deployed (`HANDOFF-950.md`, "Trailing bytes in saved section 6" entry, documents Music as the last V5 block). | `Native950SkillProgress.V5.encode`. | Every later persistence check in that acceptance never runs. Fix the test, never the layout. |

### Unit audit of the Native950 layer (heal and damage constants)

Grep of `heal(`, `setHitpoints(`, `HEALED_DAMAGE` and damage tables in `game/com/rs/game/player/client/Native950*.java`:

| Site | Verdict |
|---|---|
| `Native950Portents` heal table | Wrong unit (D2). |
| `Native950DaemonheimResources.eat` | Wrong unit (D6). |
| `Native950Thieving` stun: `stunBase..stunMax` is documented in `thieving-targets-950.tsv` as "a flat life-point range" and applied as engine HP. Wiki `Man`: "10 + 3% of base life points". | Wrong unit: the flat part is 10x (Man: 100 LP instead of 10). |
| `Native950ThievingSafes` spike: `spikeMin/Max = "dealing 20-60 life points of damage"`, applied as engine HP. Wiki `Wall safe`: "deal 20-60 life points damage". | Wrong unit: 200-600 LP. |
| `Native950ThievingBlackjack` failure: `failDamage` = the target page's `damage1`, e.g. `Menaphite Thug` "100 life points", applied as engine HP. | Wrong unit: 1,000 LP. |
| `Native950AgilityFailure` pits/stones: `floor(lp/7.75)+8` evaluated on **engine** HP, so the flat +8 (+10 skulled) is 80 (100) LP. | Wrong unit on the flat term. |
| `Native950DeathProtection` Fury shark 247/280 | Correct (documented lp/10). |
| `Native950Food` fallback `food.getHeal()*10` | Consistent for surface food (lobster 12 -> 1,200 LP); ordinary foods use the wiki table. Not changed. |
| `Native950OffensiveAbilities`, `Native950Conjures`, `Native950Familiars`, `Native950FamiliarSpecials`, `Native950CombatPrayer`, `Native950EclipsedSoul`, `Native950ThievingDoors` | Percentages of engine values or engine damage: unit-consistent. |

## (b) Missing content the framework supports

| # | Item | Plan |
|---|---|---|
| M1 | Defence cape perk: "provides the effects of a sign of life/portent of life once an hour, and unlike them, it is not destroyed upon activation", sharing the 1-hour cooldown (wiki `Template:Skill cape perks`, `Sign of life`). | Add the 8 verified Defence cape variants as a non-consumed candidate at the existing `Native950LifeSigns` death boundary on the tag-16 cooldown (skilling band: "with the same death-boundary hook"). Route the cape's own "Check cooldown" (backpack op 3/4, worn op 3). |
| M2 | Mining cape: "+5% double core ore chance. Whenever double ore is received, bonus XP equal to the level requirement to mine that rock" (wiki `Mining`, `Template:Skill cape perks`). | `Mining.grantNativeYield`, core rocks only. |
| M3 | Fishing cape: "5% chance to gain an additional catch. No experience is given for the additional catch." | `Native950Fishing.catchFish`, only when there is room. |
| M4 | Skillcape "Boost": "Wearing the cape and selecting the "Boost" option in the equipment menu temporarily boosts the player's effective level in the cape's skill by one ... The boost effects ... last from 2 seconds to 60 seconds, as with other temporary skill boosts ... cannot be reactivated until the skill has dropped back to 99." (wiki `Capes of Accomplishment`). | Route the worn-equipment Boost op. Client evidence: CS2 8471 sets worn ops as `cc_setop(i+1, 3290(item,i))` for i=1..7; 3290 maps i=1..5 to params 528, 529, 530, 531, 1211. So "Boost" is worn op 4 on 26 skills' capes (param 530), op 6 on Magic capes (param 1211) and op 2 on the Divination cape 29188 (param 528). The server currently arms 1462:31 with events 1026 (ops 1 and 10 only), so the client cannot send Boost: the fix must also arm the Boost op bit for the cape slot while a supported cape is worn. |
| M5 | Pet rolls for Archaeology (D8) and ground fires (D10). | As above. |

## (c) Out of reach, or deferred with reason

- Pet followers, Call pet and the Pets/Customisations interface: unbound UI and no verified follower NPC lifecycle.
- Combat-skill pets (Attack ... Necromancy, Constitution, Prayer, Slayer, Summoning): setting the modifiers is in scope, but no native combat or Prayer/Summoning/Slayer XP site calls `Native950SkillingPets.experience`. A base-XP-per-hit hook belongs to the combat owner (`combatmath` region of `Native950MeleeCombat`), which this stream may not edit.
- Other skillcape perks (Woodcutting nest boost has no published number; Constitution, Crafting, Herblore, Thieving, Farming, Construction, Summoning, Divination, activated perks): not in this round's scope.
- Retro skillcapes (e.g. 34620): their cache definitions carry no worn ops (no Boost/Emote); they are excluded, like the existing Cooking/Agility perk catalogue.
- Portents of death/degradation, sign of the porter, divine locations: deferred (not in scope; divine locations need a user decision).
- Daemonheim tool requirement, crush rule, per-chance fishing, smuggler supply: out of scope (#48 next steps 2-5).
- Compost potion, leprechaun auto-compost: out of scope (#28 next steps 2-3).

## Shared-file plan

- `Native950MeleeCombat.java`: ONE line in `damage()` for player targets, calling `Native950DefensiveEffects.beforePlayerDamage` between the damage clamp and `setHitpoints`.
- `Native950Interactions.java`: the worn-equipment handler (`equipment()`, near :2419) gets one routing line for Boost / Defence cape Check cooldown; `sendEquipment()` and `bootstrap()` each get one line that re-arms the cape slot's events. (The survey's ":2204" line is the backpack dispatcher; Boost is a worn-equipment op, see M4.)
- `content/.../Mining.java`: army axe condition and the Mining cape perk in `grantNativeYield`.
- Owners edited: `Native950Portents`, `Native950LifeSigns`, `Native950DaemonheimResources`, `Native950SkillingPets`, `Native950Archaeology`, `Native950Firemaking`, `Native950Fishing`, `Native950FarmingExtras` (input lookup), thieving/agility damage owners.
- New: `Native950DefensiveEffects`, `Native950SkillcapeBoost` (cape catalogue, Boost, perk checks), `resources/native950/skillingfix-950.properties` (SHA-256 pins), `resources/native950/skillingfix-capes-950.tsv`.
- Persistence: no new save state is planned. The Defence cape uses the existing tag-16 life cooldown; tag 23 stays unused unless needed.
