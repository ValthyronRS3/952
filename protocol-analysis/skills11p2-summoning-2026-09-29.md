<!-- skills11p2 summoning report, 29 Sep 2026 -->
# SKILLS11 PASS 2 - Summoning (29 Sep 2026)

Branch q2/summoning, head b475964, in temp/skills11p2. The baseline is f15ca7d, which equals the live Valthyron952 tree including
pass 1. The branch was merged into temp/skills11p2/repo master and synced to Valthyron952. It was not deployed.
Pass overview: protocol-analysis/skills11p2-pass-2026-09-29.md.

## Coordinator review and merge notes
- Verdict: ACCEPTED. I checked these against the wiki, and all match:
  - Egg Spawn makes up to 8 red spider eggs (Spirit Spider scroll (Egg Spawn)).
  - A familiar stores up to 500 scrolls (Summoning scrolls).
  - Autofire is 0-30 seconds, with 0 = off (Follower details). This page is more specific than the older "1-15" wording on the
    Summoning scrolls page.
  - Multichop gives no Woodcutting XP (Beaver scroll (Multichop)).
- Merge: clean. The agent warned that pedit inserts LF lines into CRLF regions. That did happen on other branches; see the
  per-line EOL repair in the pass overview.
- Merged gate: JUnit OK 3,338 tests in 367 suites (baseline 3,260 / 355); acceptance 305/349 - the 44 failures are all on the baseline known-failing list with identical first errors, Native950CursePrayerAcceptance now passes (off the list), and all 22 Native950<Skill>Skills11/Skills11P2 acceptances pass (master 6a75cd4).

---

# SKILLS11 pass 2 - Summoning report (29 Sep 2026)

Branch `q2/summoning` (worktree `temp/skills11p2/wt/summoning`), base master `f15ca7d`. Everything is committed.
The RS3 wiki pages were re-fetched on 29 Sep 2026 before any value was implemented or asserted. Each value cites its page
in the code.

## Summary
- **Shared capability "familiar combat data" is READY.**
  - `familiar-combat-950.tsv` has grown from 25 to 62 verified rows. There are 37 new rows, marked `SKILLS11P2`.
  - Each new row is the familiar's own `{{Infobox Monster}}` (familiar version, matched by NPC id): life points,
    attack / ranged / magic level, defence level and primary style.
  - Damage, accuracy, armour, speed and class still come from cache params 641/643/965, 29/4/3, 2865, 14 and 26, as before.
  - `Native950FamiliarCombat.CATALOGUE = 62`.
- **Combat scrolls.** 29 blocked combat scrolls now work (`Native950FamiliarCombatScrolls`). Ring of Fire now also hits
  its extra targets. The surface scroll table now reads **31 moves, 41 strikes and 3 refused** (pass 1: 26 / 12 / 37).
  The 3 still refused are Howl, Famine and Enlightenment.
- **Scroll storage and autofire (tag 115).**
  - Using a scroll on your familiar now **stores** it, up to 500.
  - Stored scrolls come back to the backpack (or the bank if the backpack is full) on dismiss, expiry, death, Corp
    devour, or an orphaned store.
  - Autofire is set in seconds, 0 to 30 (0 = off). "Seconds" familiars fire on their interval. "Familiar attacks"
    familiars fire in place of a basic swing. "None" familiars refuse autofire.
  - The special move is cast with Interact → "Special move and scrolls." → "Cast special move.", or by using a combat
    scroll on the creature you are fighting.
- **Target-cast scrolls.**
  - Multichop is used on a tree, Regrowth on a farmed tree stump, and Generate Compost on the compost bin. All three go
    through the existing item-on-object route.
  - Dig for Soil and Venom Shot are self-cast.
- **P2.**
  - Ring of charos (a) cape price.
  - Spirit cape -20% special move cost.
  - Summoning potion and summoning renewal special move points now reach the native familiar.
  - Refusal to summon at a big obelisk.
  - Interact boosts for the geyser titan, compost mound and stranger plant.
  - Bunyip turns raw fish into water runes.
- **Pass-1 bugs fixed:**
  - Egg Spawn made 5 eggs; it now makes 8.
  - Ring of Fire hit its primary target only.
  - Using a scroll on the familiar cast the special; the wiki says it stores the scroll.

## Implemented (wiki source)
### Familiar combat profiles (SHARED, owner summoning)
The 37 new rows, as pouch: LP / attack / ranged / magic / defence / style.

| Familiar | Pouch | LP / att / rng / mag / def / style |
|---|---|---|
| thorny snail | 12019 | 3500 / 12 / 12 / 12 / 11 / ranged |
| spirit tz-kih | 12808 | 3200 / 20 / 20 / 20 / 18 / magic |
| spirit kalphite | 12063 | 9500 / 23 / 23 / 23 / 20 / melee |
| giant chinchompa | 12800 | 3900 / 27 / 27 / 27 / 24 / melee |
| vampyre bat | 12053 | 4100 / 28 / 28 / 28 / 25 / melee |
| evil turnip | 12051 | 5200 / 38 / 38 / 38 / 34 / ranged |
| 7 cockatrice variants | 12095-12107 | 5300 / 39 / 39 / 39 / 35 / magic |
| abyssal parasite | 12035 | 24000 / 49 / 49 / 49 / 44 / magic |
| spirit jelly | 12027 | 6500 / 50 / 50 / 50 / 44 / melee |
| spirit kyatt | 12812 | 6700 / 52 / 52 / 52 / 46 / melee |
| spirit larupia | 12784 | 6700 / 52 / 52 / 52 / 46 / melee |
| spirit graahk | 12810 | 6700 / 52 / 52 / 52 / 46 / melee |
| karam. overlord | 12023 | 6800 / 53 / 53 / 53 / 47 / ranged |
| smoke devil | 12085 | 7100 / 55 / 55 / 55 / 49 / magic |
| stranger plant | 12045 | 9000 / 72 / 72 / 72 / 64 / melee |
| barker toad | 12123 | 7600 / 60 / 60 / 60 / 53 / melee |
| arctic bear | 12057 | 8100 / 64 / 64 / 64 / 57 / melee |
| phoenix | 14623 | 8200 / 65 / 65 / 65 / 58 / magic |
| reborn phoenix | 34852 | 9400 / 76 / 76 / 76 / 68 / magic |
| granite lobster | 12069 | 8400 / 67 / 67 / 67 / 60 / melee |
| praying mantis | 12011 | 8500 / 68 / 68 / 68 / 60 / melee |
| forge regent | 12782 | 8600 / 69 / 69 / 69 / 61 / ranged |
| talon beast | 12794 | 8700 / 70 / 70 / 70 / 62 / melee |
| giant ent | 12013 | 8800 / 71 / 71 / 71 / 63 / melee |
| spirit dagannoth | 12017 | 9300 / 75 / 75 / 75 / 67 / melee |
| lava titan | 12788 | 9300 / 75 / 75 / 75 / 67 / melee |
| swamp titan | 12776 | 9500 / 77 / 77 / 77 / 68 / melee |
| blood nihil | 31410 | 20000 / 80 / 75 / 75 / 80 / melee |
| shadow nihil | 31412 | 20000 / 75 / 80 / 75 / 75 / ranged |
| smoke nihil | 31414 | 20000 / 75 / 75 / 80 / 80 / magic |
| geyser titan | 12786 | 9900 / 81 / 81 / 81 / 72 / ranged |

- **Ice nihil (31416): not built.** Its infobox is Necromancy-styled, cache param 643 is missing and its class is 17.
  The familiar engine has styles 0-2 only.
- **Wiki data problems (the row uses the correct value):**
  - Karam. overlord's infobox has the typo `magic53`; the row uses 53.
  - Spirit jelly's defence is on `defence2` = 44.
  - The ice nihil page lists stale ids 14958 and 14961.
- **Attack sequences.** The 950 NPC definitions carry no attack animation, so each sequence was taken from the 910
  legacy data:
  - Where it exists, the combat definition's attack anim: snail 8143, tz-kih 8257, kalphite 8519, lava 7980,
    swamp 8222, geyser 7879.
  - Otherwise the legacy familiar class's own special-move sequence: turnip 8251, cockatrices 7766, parasite 7675,
    kyatt 5229, larupia 7919, smoke devil 7820, stranger plant 8211, toad 7260, bear 4929, lobster 8118, mantis 8071,
    regent 7871, talon 5989, ent 7858, dagannoth 7787.
  - Each one is sha256- and duration-pinned in `familiar-combat-animations-950.properties` and checked against the
    NPC's render.
  - 9 familiars have no verified sequence (`-1`: they strike without one): chinchompa, vampyre bat, jelly, graahk,
    overlord, phoenix, reborn phoenix and the 3 nihils.
- All 37 pouch ids and NPC ids were verified by name in `dumps/items.txt` and `dumps/npcs.txt`.

### Combat scrolls (`Native950FamiliarCombatScrolls`, via `Native950FamiliarCombat.special` → `familiarStrike`)
Every cap below is the scroll page's own text. "cache" means the page prints no number, so the familiar's cache damage
(= its infobox `max_*`) is used.

| Scroll | Max hit | What else it does |
|---|---|---|
| Slime Spray | 80 | |
| Fireball Assault | cache | +4 targets |
| Sandstorm | cache | +4 targets |
| Explode | cache | +8 targets; the chinchompa is destroyed |
| Vampyre Touch | cache | heals the player 50% of the damage dealt |
| Evil Flames | cache | |
| Petrifying Gaze | 100 | |
| Abyssal Drain | cache | restores up to 50 prayer points |
| Dissolve | 720 | |
| Ambush | 3 × regular maximum | |
| Rending | cache | |
| Goad | cache | 2 hits |
| Doomsphere | 763 | |
| Dust Cloud | 791 | +5 targets |
| Poisonous Blast | 1,036 | 50% chance to poison for up to 200 |
| Toad Bark | cache | ranged |
| Arctic Blast | 921 | stun |
| Rise From the Ashes (both scrolls) | cache | ashes (592) drop at the player |
| Crushing Claw | 964 | |
| Mantis Strike | cache | bind for 3 ticks |
| Inferno | 853 | |
| Deadly Claw | 1,008 | 3 hits |
| Acorn Missile | 1,022 | acorn (5312) chance |
| Spike Shot | 1,080 | stun for 2 ticks |
| Ebon Thunder | 1,300 | |
| Swamp Plague | 1,108 | poisons for up to 200 |
| Annihilate | cache | 3.6 s (6-tick) stun with a 50-60% chance |
| Boil | cache | +50% when the titan's armour is higher than the target's |
| Ring of Fire | cache | +6 targets within 4 squares |

- Extra targets use the read-only `Native950MeleeCombat.chainTargets` helper and `abilityDotHit`, so the owner's
  ability and weapon modifiers do not apply to them.
- The combat engine's familiar accuracy roll applies to every hit.
- Cost and XP stay on the scroll table. All 75 scroll pages were re-fetched and matched **0 differences**.

### Scroll storage and autofire (`Native950FamiliarScrollStore`, tag 115)
- **Wiki sources:**
  - [[Summoning scrolls]]: 500 scrolls; "0 indicates never"; scrolls go to the inventory, or the bank if it is full.
  - [[Follower details]]: "0-30 seconds, with 0 turning autofire off"; the Cast button uses stored or inventory scrolls.
  - [[Summoning]] 14 June 2021: every familiar except the pack/prayer pigs may store scrolls.
  - Bucket `infobox_familiar` `autofire` field: seconds = 9 scrolls, familiar attacks = 38, none = 28.
- **Famine** is "familiar attacks" on the wiki, but it is PvP-only and not built, so it cannot autofire here.
- **Save.** Tag 115 is 8 bytes: version 1, scroll id, count (0-500) and seconds (0-30). It is validated as item custody
  in `Native950FeatureState.decode`, so an invalid block raises a CustodyException.
- **Interface.** The Follower-details panel is still not bound. Its functions are in the familiar Interact chat menu,
  whose fifth option is now "Special move and scrolls.":
  - Cast
  - Take all stored scrolls
  - Set autofire interval: count prompt 1418/1469, kind `FAMILIAR_AUTOFIRE`
  - Turn autofire off
  - Request a boost (for familiars that have one)

### Scroll-on-object and self-cast moves (`Native950FamiliarScrollTargets`)
- **Multichop** ([[Beaver scroll (Multichop)]])
  - Works on the wiki's tree families (tree, oak, hollow, willow, arctic pine, eucalyptus, maple, yew, magic).
  - Cuts 0-3 of the tree's logs, with **no Woodcutting XP** (wiki). The brief said "logs + Woodcutting XP"; the wiki wins.
  - Needs a free backpack slot; if the backpack is full afterwards, the logs go on the ground.
- **Regrowth** ([[Hydra scroll (Regrowth)]]): a chopped farmed tree regrows at once; the elder tree is refused.
- **Generate Compost** ([[Compost Mound scroll (Generate Compost)]]): +15 ready compost in the shared compost mound,
  10% supercompost, capped at 1,000.
- **Dig for Soil** ([[Jackalope scroll (Dig for Soil)]]): soil chance ×1.1 for 1 minute per cast, up to 5 minutes.
- **Venom Shot** ([[Spirit Scorpion scroll (Venom Shot)]], patch notes 6 Nov 2017): Herblore's weapon-poison buff,
  tier 1, for 50 ticks.

### P2
- **Ring of charos (a)** ([[Summoning cape]]): the cape and hood cost 92,000 while a ring of charos (a) 6465 or (a)(i)
  15016 is worn.
- **Spirit cape** ([[Spirit cape]]): -20% special move cost (`Native950SummoningPerks.specialCost`). This applies to
  every cast path, including autofire.
- **Summoning potion** ([[Summoning potion]]): "15 special move points per dose" now reach the native familiar. Summoning
  renewal's special points do too.
  - Super restore already restored Summoning points ("80 + 25%").
  - The summoning potion's points part ("70 + 25%") was already native.
- **Forbidden area** ([[Summoning]] "Forbidden areas for familiars"): no summoning within 3 tiles of a big (infusing)
  obelisk.
- **Interact boosts**
  - [[Geyser titan]]: Ranged 1 + 3%.
  - [[Compost mound]]: Farming 1 + 2%.
  - [[Stranger plant]]: Farming 1 + 4%.
  - A second request while you are boosted gets "Your stat cannot be boosted this way right now."
- **Bunyip** ([[Bunyip]]): a raw fish used on the bunyip gives 1 to (cooked heal / 100) water runes 555. Raw shark gives
  1-20. The wiki's excluded fish are refused.
- **Bogrog / Lord Amlodd swaps** were already native (cache param 457 payout, param 771 level). Nothing changed.

## Pass-1 bugs found and fixed
1. **Egg Spawn** made 5 eggs. [[Spirit Spider scroll (Egg Spawn)]] says "up to 8"; it now makes 8.
2. **Ring of Fire** hit the primary target only. The page says "up to 6 targets within 4 game squares"; those targets
   are now built.
3. **Scroll used on the familiar** cast the special move. The wiki says it stores the scroll; casting moved to the
   Cast option and to scroll-on-opponent.
   - `Native950FamiliarCombatAcceptance` `titan()` / `refusals()` now cast with the scroll used on the opponent.
   - That acceptance is still on the known-failing list with the same first error ("eighth tick"), which comes before
     these steps.
4. **"Scroll storage is not available yet."** The status message now shows the stored count and the autofire setting.
5. **Wolpertinger "+5% Defence"** is DROPPED. [[Wolpertinger]]: "Prior to the Evolution of Combat ... increased magic
   defence by 5%. This was later removed."

## Shared-file insertions (all marked `// SKILLS11P2 summoning`)
| File | Insertion |
|---|---|
| `Native950Interactions.itemOnObjectMode` | 1 line: mode 1150 (scroll on tree / patch / bin) |
| `Native950Interactions.completeItemOnObject` | 1 line: the dispatch for that mode |
| `Native950Interactions.itemOnNpc` | 1 line: combat scroll on your opponent, before the other NPC handlers |
| `Native950FeatureState.decode` | 1 line: tag 115 validation (custody) |
| `Native950BankHooks.Kind` | 1 enum constant `FAMILIAR_AUTOFIRE` |
| `Native950ArchaeologyBoosts.soilChance` | the return value is wrapped by `Native950FamiliarScrollTargets.soilChance` (Dig for Soil) |
| `Native950Farming` | 2 small public methods, `regrowthRefusal` and `regrowNow` (they need the private plot/stump state) |
| `content/.../Pots.java` SUMMONING_POT `extra` | 1 line |
| `Native950PotionBuffs` renewal tick | 1 line |

- Summoning-owned files changed: `Native950Familiars`, `Native950FamiliarCombat`, `Native950FamiliarSpecials`,
  `Native950FamiliarDialogue`, `Native950SummoningCape`, `Native950SummoningAcceptance` (the fixture stands away from
  the obelisks it spawns), `Native950FamiliarCombatAcceptance` and `Native950SummoningSkills11Test` (counts).
- **New files:**
  - `Native950FamiliarCombatScrolls`, `Native950FamiliarScrollStore`, `Native950FamiliarScrollTargets`
  - `Native950FamiliarPoison`, `Native950FamiliarInteractions`, `Native950SummoningAreas`, `Native950SummoningPerks`
  - `Native950SummoningSkills11P2Acceptance`
  - `tests/modern947/Native950SummoningSkills11P2Test`
- **Resources:**
  - `familiar-combat-950.tsv`: +37 rows, appended.
  - `familiar-combat-animations-950.properties`: +21 pins, appended.
  - `summoning-specials-wiki-950.tsv`: handling/reason columns updated.
- **Save tags:** 115 only. **Module id:** none. **Shared counters:** none changed.

## Tests
- **`Native950SummoningSkills11P2Acceptance`: PASS, 3,076 checks** (encrypted client input, real ticks). It covers:
  - the 37 rows against the wiki
  - 8 new combat scrolls on a real Moss giant, cast by an encrypted scroll-on-opponent click, each at its wiki cap
    with exact cost and XP
  - 500 scrolls stored by an encrypted scroll-on-familiar click, and the 501st refused
  - "seconds" autofire firing exactly on ticks 1, 6 and 11 at 3 s
  - autofire in place of the familiar's attack; the beaver refusing autofire
  - stored scrolls returned on dismissal
  - Multichop on a real Lumbridge map tree: 3 logs at the top roll, no Woodcutting XP
  - Dig for Soil, Venom Shot, Egg Spawn 8, charos price, spirit cape cost, the summoning potion's +15 points (drunk by
    an encrypted click), the obelisk refusal, the geyser boost, and bunyip shark → 20 runes

  It fails on master: there the 37 profiles and the store are missing.
- **JUnit `Native950SummoningSkills11P2Test`** (4 tests): combat rows against the infoboxes, the 30 scroll specs, the
  autofire mode counts and the tag-115 validation, and the object-scroll and perk constants.
  - The pass-1 `Native950SummoningSkills11Test` counts were updated to 31 moves / 41 strikes / 3 refused.
- **JUnit gate** (full build out/summoning-full): **OK (3264 tests), 356 suites**. Baseline was 3260 / 355; the +4 tests and +1 suite are the new P2 test, and there are no new failures.
- **Acceptance gate (27 run):** 23 PASS plus `Native950SummoningAcceptance`, which PASSES after its fixture fix in
  b475964 (7,576 checks).
  - `Native950FamiliarCombatAcceptance`: known failing, same first error ("eighth tick allows second familiar hit").
  - `Native950FarmingRoutingAcceptance`: known failing, same "Constr..." error as the baseline.
  - `Native950DialogueInputSmoke`: fails identically on out/base ("Timed out: consume encrypted opcode 33"). It is
    pre-existing and not caused by this branch.
  - Passing: SummoningSkills11, Familiar, CraftingSummoning, BossFamiliarDevour, BankUiPass2/Review, the 5 Farming
    acceptances, 3 Archaeology, Potions, HerbloreSkills11, Woodcutting, HunterTraps, Mining, Prayer, QWolfWhistle,
    Firemaking and InventionRouting.
- `q_check_eol`: 0 rewritten files. The per-line EOL of every edited line was also restored (1b29e22).

## Still missing vs the wiki (and why)
- **Stat drains of combat scrolls**: Evil Flames, Petrifying Gaze, Abyssal Drain, Dissolve, Rending, Doomsphere, Toad
  Bark, Crushing Claw and Rise From the Ashes. They wait for Magic's per-target modifier API, which is being built in
  parallel; the matrix says nobody adds a second debuff mechanism.
- **Rise From the Ashes cast on ashes**: needs a ground-item target. Magic owns that route this pass.
- **Engine and PvP-only**
  - Howl: NPC flee AI.
  - Famine: PvP.
  - The PvP parts of Mantis Strike, Inferno and Ebon Thunder.
  - The ice nihil: a Necromancy-styled familiar.
- **Fetch Casket**: Meerkats pouch 19622 exists, but it is not in the familiar index (enum 1182), so there is no
  profile.
- **Enlightenment and Siphon Self portents**: Divination/Hefin systems.
- **Nightmare muspah passive** ("+3% enriched memories, 5% chance of 4× energy"): Divination hook, not done.
- **Macaw herb-drop improvement**: unquantified on the wiki.
- **Firemaking invisible levels**: there is no Firemaking success roll to apply them to.
- **Fruit bat "Fly" on Karamja**: no verified Karamja bounds in the port.
- **Compost mound "seeds" forage and bucket-on-mound**: not done.
- **Forbidden areas without verified bounds**: Tears of Guthix, Nature Grotto, the POH aquarium, the Keldagrim and
  Dorgesh-Kaan stations, The Pit, Golrie's, the Brimhaven Agility Dungeon and Lumbridge Crater. The "spirit plane"
  areas are not done either: GE, Oo'glog spas, Varrock Museum, Fish Flingers and Fight Cauldron.
- **Follower-details interface**: still unbound; its functions are in the chat menu. The Magic HUD dispatcher could
  wire the summoning orb Cast at merge.
- **Lord Amlodd's +10% with the hard Tirannwn achievements**: not done.
- **No acceptance coverage** for Regrowth or Generate Compost. They are compiled and hooked but need a real farmed
  stump and a real compost bin in the fixture.

## Approximations (APPROX, the wiki is silent)
- Multi-target radius is 1 tile around the target for Fireball Assault, Sandstorm, Explode and Dust Cloud. For Ring of
  Fire, the 4 squares are measured from the target, not the familiar.
- Explode uses the cache damage (the page only says it is "higher" than the normal attack). Arctic Blast stuns for
  3 ticks. The Annihilate stun chance is 55%.
- Poison hits every 30 ticks, starting at 200 LP and falling 20 LP per hit. The acorn chance is 1/4.
- Autofire seconds are converted to ticks rounding up (3 s = 5 ticks). "Familiar attacks" scrolls fire on the
  familiar's swing once the interval has passed. The Cast option uses stored scrolls before backpack scrolls.
- Multichop gives 0-3 of the tree's own logs, uniformly; the rare unrelated logs and planks are not rolled. Bunyip runes
  are uniform from 1 to the maximum.
- The spirit cape counts as "purchased" if owned (worn, in the backpack or banked), and its cost is rounded to the
  nearest point. Venom Shot uses poison tier 1.
- Interact boosts decay with the normal stat restore. The big-obelisk range is 3 tiles.
- Attack sequences come from the 910 special-move sequence where no combat definition exists.

## Live checks for the user (`;;item`, `;;level summoning 99`)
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
