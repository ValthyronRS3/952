# Necromancy missing features - 2 October 2026

The user asked to "use the rs3 wiki to implement missing necromancy features/abilities". Marker in code: `// NECROFEATURES`.
Backups of every pre-existing file touched: `backups/necro-features-20261002/`. Probe and runner: `temp/necro-features/`.

## Survey: what was already there

Checked against the current wiki before writing anything:

- **Abilities.** [Necromancy abilities](https://runescape.wiki/w/Necromancy_abilities) lists 19 basic, enhanced and
  ultimate rows, including the conjure/command pairs and the three Spectral Scythe stages. All of them already exist in
  `Native950NecromancyAbilityExpansion` (book 29, enum 16973).
- **Incantations.** All 10 rows on [Incantations](https://runescape.wiki/w/Incantations) exist.
- **Talents.** The 21 talents on [Talents](https://runescape.wiki/w/Talents) exist, with their tiers, souls and quest gates.
- **Weapon specials.** Death Grasp, Death Essence and Soul Crush exist.
- **Weapon and armour passives.** Death Spark, Soul Reave, Soul Siphon, Haunting Vigour, Fortified Bones and Veil Breach
  exist. So do the Deathwarden and Deathdealer set effects, the First Necromancer set and the raising amulet.
- **Necromancy prayers and curses.** Decay through Accelerated Decay, Hand of Judgement through Hand of Doom, Sorrow,
  Ruination, Sanctity and the Necromancy protect, deflect, leech and sap curses all exist.

To find real gaps, a read-only cache probe (`temp/necro-features/probe/.../NecroPassiveProbe.java`) listed every item that
needs Necromancy and carries passive param 8928. That turned up 8 passive structs. I then checked the Necromancy gear
pages ("Other slots" on [Necromancy armour](https://runescape.wiki/w/Necromancy_armour)) item by item.

## Implemented

| Feature | Wiki | Cache | Code |
|---|---|---|---|
| **Infliction** (Occultist's ring) | [Occultist's ring](https://runescape.wiki/w/Occultist%27s_ring): Necromancy attacks have a 10% chance to give 2 Necrosis with each cast. It works with all-class abilities and in Classic mode, but not on Bloat's later hits or on conjures. | 56878, param 8928 = 49828 | `Native950NecromancyRings.cast` |
| **Soul Spring** (Zorgoth's soul ring) | [Zorgoth's soul ring](https://runescape.wiki/w/Zorgoth%27s_soul_ring): 5% chance of 1 Residual Soul with each hit. Area abilities roll per target and per hit. | 56771, 8928 = 49394 (the unupgraded 56770 has none) | `Native950NecromancyRings.hit` |
| **Slayer Spirit for Necromancy** | [Spectral lens](https://runescape.wiki/w/Spectral_lens) and [ensouled spectral lens](https://runescape.wiki/w/Ensouled_spectral_lens) give +12.5% accuracy and +7.5% damage on task. [Full slayer helmet](https://runescape.wiki/w/Full_slayer_helmet): using an ensouled lens on any full slayer helmet variant upgrades all of them permanently, with "equivalent" Necromancy boosts. | 57871 / 57873, 8928 = 51050 | `Native950SlayerHelmet.necromancyTier/attachLens`, `Native950AccuracySnapshot.Slayer.capture` |
| **Warpbane** (ruinous weapons, including the Necromancy ruinous guard and lantern) | [Warpbane](https://runescape.wiki/w/Warpbane): +12% damage against creatures of Daemonheim with ruinous weapons in both hands, or a ruinous two-hander. | 8928 = 2908 on every functional ruinous record; the broken records lack it | `Native950Warpbane` |
| **Occultist's hex necklace** | [Occultist's hex necklace](https://runescape.wiki/w/Occultist%27s_hex_necklace): Saradomin's hum + chaotic remnant, no skill needed. | 61117 + 31449 -> 61424 | `Native950OccultistNecklaces` |
| **Occultist's blood necklace** | [Occultist's blood necklace](https://runescape.wiki/w/Occultist%27s_blood_necklace): hex necklace + blood necklace shard, 80 Crafting, 200 XP. | 61424 + 32692 -> 61114 (cache params 2645 = 80, 2697 = 2000 agree) | `Native950OccultistNecklaces` |

### Hooks (shared files, each marked `// NECROFEATURES`)

- **`Native950OffensiveAbilities.consume`.** Infliction runs after `activated()`, using the weapon style. This order means
  Finger of Death and Death Grasp consume their stacks first, so the proc "effectively refunds 2" as the wiki says.
- **`Native950MeleeCombat`.** Infliction is called at both basic-attack release sites. These sites run in Classic too, as
  the wiki requires. Soul Spring is called next to the two existing `Native950DgRingCombat.onHit` sites, for the primary hit
  and for every `abilityHit`. Warpbane is added in `abilityDamage`, next to Ek-ZekKil's multiplier.
- **`Native950BossCombat`.** Soul Spring is added at the boss ability-hit site. Warpbane is multiplied into the
  basic/ability outgoing multiplier, so Daemonheim floor bosses get it.
- **`Native950Interactions.itemOnItem`.** Routes ensouled lens + slayer helmet, and the two necklace recipes.
- **`Native950DgPass2Acceptance`.** Gains a `warpbane` dispatch line, used by the new floor acceptance.

### Interpretations (the wiki is silent)

- **What counts as a "cast".** An attack released at a target, including basic and auto attacks. Self-casts and
  incantations are not attacks.
- **What counts as a "hit".** A landed direct hit. Damage over time and zero-damage hits do not count.
- **Warpbane scope.** A "creature of Daemonheim" is an NPC inside the player's current generated floor. Damage over time is
  excluded, matching the Slayer helmet and Ek-ZekKil here.
- **Lens upgrade storage.** The upgrade is one account flag (`AbilityUnlocks` key `slayer_helmet_ensouled_lens`, inside the
  existing tag). That matches "applies to all variants ... including any crafted afterwards". No new save tag was added.
- **Random rolls.** Rolls are drawn only when the ring is worn, so existing pinned acceptance rolls are unchanged.

## Tests

- **`Native950NecromancyFeaturesAcceptance`: 87 checks, PASS.** It covers:
  - Cache identities.
  - Seven real encrypted action-bar Touch of Death casts: with no ring, and with each ring at the proc roll, at the exact
    boundary and above it.
  - Finger of Death: 8 Necrosis, minus 6, plus the 2 from Infliction, leaves 4.
  - The lens on and off task, and against melee.
  - The plain helmet, then attaching the lens (consumed, flag set), the reinforced tier at 13% / 8%, and a second lens
    being refused.
  - The ability accuracy snapshot.
  - Both necklace recipes, including the 79 Crafting refusal and exactly 200 XP.
  - The Warpbane equipment matrix.
- **`Native950WarpbaneFloorAcceptance`: 9 checks, PASS.** It runs on an actual generated floor-1 guardian:
  - A real Necromancy ability hit deals **1120 vs 1000** with the ruinous pair against guard only.
  - Damage over time is unchanged, and there is no Warpbane after leaving the floor.
  - Soul Spring passes the 5% boundary check and gives no soul on damage over time.
- **`Native950NecromancyFeaturesTest` (JUnit, 5 tests).** It covers proc boundaries, that no roll is drawn without a ring,
  lens pairing and recipe pairing.
- **Full JUnit: 3,668 tests in 416 suites, 0 failures or errors, 2 skipped.**

## Round 2 (same day): more wiki features

| Feature | Wiki | Code |
|---|---|---|
| **Austin and Austin's Place** | [Austin](https://runescape.wiki/w/Austin) and [Austin's Place](https://runescape.wiki/w/Austin%27s_Place) (stock and rules); dialogue verbatim from [Transcript:Austin](https://runescape.wiki/w/Transcript:Austin) | `Native950NecromancyAustin`, routed by module 166 |
| **Ritualist's mask add-on** | [Ritualist's mask add-on](https://runescape.wiki/w/Ritualist%27s_mask_add-on) | `Native950NecromancyAustin.addToMask` |
| **Blood necklace passive** (all blood necklaces, param 6186 = 38780) | [Occultist's blood necklace](https://runescape.wiki/w/Occultist%27s_blood_necklace) and [Arcane blood necklace](https://runescape.wiki/w/Arcane_blood_necklace) (identical text) | `Native950BloodNecklace`, `Native950BossCombat.bloodNecklaceHit` |

**Austin's Place:**
- Austin (30350) appears at base Necromancy 68. The cache wrapper 30349 uses varbit 53632; visibility is per viewer through the module's `visible` hook.
- Talk-to plays the wiki transcript, including the random small-talk variant and "View Austin's shop?".
- Giving him a ghost impling jar is a one-time payment. It adds 25 souls to the Well of Souls (new `Native950Rituals.addSouls`) and unlocks the shop (account flag `austin_ghost_impling`).
- Stock is the five ritualist's outfit pieces at 1,500 ectoplasm each and the add-on at 2,500. Ectoplasm comes from the backpack stack only, never a nexus.
- The add-on needs 70 caught deathshead moths. Opening the shop shows "You have caught X/70 moths ...".

**Ritualist's mask add-on.** The cache option "Add to mask", or using the add-on on the mask, makes the modified ritualist's mask.

**Blood necklace passive.**
- It triggers on a landed direct hit and when a real attack takes life points: a 1/3 chance to deal 200-500 LP to the target and heal the same actual amount.
- Cooldown is 20 ticks (12 seconds) from the proc.
- Empty records (3793 = 1) and spent charge data give nothing.
- Bosses are immune except the wiki's list: Dagannoth Kings, Corporeal Beast, KQ, KK, Durzag, Yakamaru, the four GWD1 generals, Helwyr, Gregorovic, Vindicta/Gorvek and the Twin Furies.
- The proc is reflected damage with no combat XP, like deflect curses. Charge use is not modelled.

**Tests.**
- `Native950NecromancyFeaturesAcceptance` now has **136 checks** and passes. New in round 2:
  - Austin's visibility at 67 and 68 through the real module hook.
  - The jar: absent, paid, refusing a second one, +25 souls.
  - Exact ectoplasm spending.
  - Refusal at 69 moths and purchase at 70.
  - Making the modified mask.
  - Blood necklace on an ordinary NPC: 26 engine HP dealt and healed at roll 0.2, blocked by the cooldown, procs again after 20 ticks, no proc from damage over time.
  - A non-excepted boss is immune.
  - The "when damaged" proc from a real scripted NPC attack with an arcane blood necklace.

## Gate

- **Full JUnit (final build): 3,671 tests in 417 suites, 0 failures or errors, 2 skipped.**
- **Full acceptance batch (792 programs, frozen round-2 classes): 737 passed, 55 failed.**
  - 28 failures are on `temp/npcspawns3/out/known-failing-acceptances.txt`.
  - The other 27 were rerun against the pre-change jar (`build/libs`, built 02:19 today, identical to the tree minus these changes). All 27 fail there too, with the **same first error**, so they were already failing.
  - **0 regressions.** Logs: `temp/necro-features/acc` and `acc-jar`.
- A first batch run was invalidated because I recompiled `build/classes` mid-run. The runner now copies the classes to `temp/necro-features/frozen-classes` first.

## Still missing vs the wiki (not built, and why)

- **Blood necklace degradation.** The 60,000 charges and the empty/used morphs are not modelled; the passive itself is built in round 2.
- **Conjure animations.** Vengeful Ghost has no attack sequence or projectile mapping (spawn and exit only). The 30 Sep
  audit found no cache role for one, and none was guessed here.
- **Undead Army.** Selecting by dragging icons onto overlay components 31-34 is not routed. Select and Remove work.
- **Death Skulls.** Bounce origins on large NPCs should depend on which way the NPC faces. That still needs a verified
  direction mapping.
- **Ritual extras.** Still not built, as listed in the skills11p2 report:
  - Ensoul moonstone (needs the Ramarno tools).
  - Kili's task list.
  - The retail ritual interfaces and the 1225 overlay.
  - The grimoire extras that belong to other skills.
- **Scriptures.** The general-combat pocket items (Scripture of Amascut, Ful, Jas, Wen, Bik, Elidinis) have no combat
  effects. They are not Necromancy-specific; they belong to a combat-engine pass.
