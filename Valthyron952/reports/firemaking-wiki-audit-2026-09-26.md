# Firemaking - RS3 wiki audit (26 Sep 2026)

Worktree `temp/fmcook/wt/firemaking`, branch `q/firemaking`, baseline `d8e5964`. Rule: the current RS3 wiki wins;
on a wiki-vs-wiki conflict the most specific current page (item page / Infobox Recipe) wins and the conflict is
recorded. Wiki pages fetched 26 Sep 2026 with `q_wiki` into `temp/fmcook/wiki/` (raw wikitext), plus the parsed HTML
of `Bonfire` (api.php?action=parse) and the recipe Bucket
(`bucket('recipe')...where('uses_skill','Firemaking')`, 182 rows). Cache identities by
`tools/firemaking/FiremakingWikiPassProbe.java` (output `tools/firemaking/wikipass-probe-output.txt`).

Pages read: Firemaking, Bonfire (raw + parsed), Fire, Fire spirit, Fire spirit (item), Bonfire Boost Active,
Firelighter buff, Gnomish firelighters, Brooch of the Gods, Crystal tinderbox, Augmented crystal tinderbox,
Ring of fire, Flame gloves, Fired up set, Brawling gloves (Firemaking), Brawling gloves, Dwarven army axe, Pyrelord,
Forge regent, Phoenix (familiar), Lava titan, Reborn phoenix, Firemaking cape, Template:Skill cape perks, Portable
brazier, Pitch can, Protean logs, Driftwood, Incense sticks + every incense recipe (Bucket), Tinderbox,
Pay-to-play Firemaking training, Game tick/Ticks per action, Module:Skill calc/Firemaking/data,
Module:Skill calc/bonusGenerator, Calculator:Firemaking, Calculator:Firemaking/Burning logs, every log page's
`{{Firemaking info}}` (Logs, Achey, Oak, Willow, Teak, Arctic pine, Maple, Acadia, Mahogany, Eucalyptus, Yew, Magic,
Corrupted magic, Blisterwood, Cursed magic, Elder, Driftwood, Eternal magic, Cursed willow, Red logs), and the
light-source pages (White/Black candle (lit), Candle lantern variants, Oil lamp, Oil lantern, Bullseye/Sapphire/
Emerald lantern, Unlit/Lit torch, Mining helmet (lit), Unlit/Lit bug lantern). "Pyromancer outfit" does not exist on
the RS3 wiki (search returns only Greater demon pyromancer etc.; it is an OSRS item) - there is no Firemaking outfit
in RS3.

## MATCH (verified, unchanged)

| Area | Evidence |
|---|---|
| 22 of 25 log rows: level, light XP, bonfire XP, bonfire interval (11/7/6), fire object, burn time, boost minutes | each log page's `{{Firemaking info}}`; `Bonfire` Experience / Burning time / Life point tables |
| Bonfire group bonus +1/2/3/4 % | `Bonfire#Firemaking boost` |
| Life-point boost ceil((lvl+1)/2) x 0.1 %, cap 5.6 % / 750 LP, 5 same-type logs, per-log minutes | `Bonfire#Life point boosts`, `Bonfire Boost Active` |
| Fire spirit 1/100 per log, x5 crystal tinderbox, 1 minute, next 1-5 logs +50 % base XP, extension | `Fire spirit`, `Bonfire#Fire spirit` |
| Coloured logs 50 XP and their fires | `Red logs` (xp 50), `Gnomish firelighters` ("increased by 10 points, for a total of 50") |
| Fired up set +2/+2/+5 % additive; brawling gloves x1.5 first (multiplicative) | `Fired up set`, `Brawling gloves (Firemaking)` |
| Pyrelord / Forge regent: tinderbox + 10 base XP on ground fires, not bonfires | `Pyrelord` (applies/does-not-apply lists), `Forge regent` |
| All 32 incense records (level, Firemaking XP, Prayer XP on coating) | recipe Bucket vs cache params 2645/2697/2699: 0 differences |
| Driftwood damaged on cancel | `Driftwood` |
| Tick cadence: line lighting 4 ticks/log, bonfire 6 (magic) | `Game tick/Ticks per action` ("Lighting a fire: 4 per item", "Adding logs to a bonfire: 6 per item"); measured in the acceptance: XP drops at [4,8,12,16] and [0,6,12,18]. The fourth pass's "one tick slow" was fixed at merge for the bonfire (`Native950Skilling.cadence`) and lighting was already 4 |
| Firemaking cape "Boost" operate | generic, `skillingfix-capes-950.tsv` rows 9804/9805/31289 |

## WRONG (value fixes)

| # | Item | Was | Wiki | Source (conflict recorded) |
|---|---|---|---|---|
| W1 | Cursed magic logs level | 82 | 75 | `Cursed magic logs` Firemaking info level 75 (also Level up table, Fire recipe); the `Firemaking` table says 82 |
| W2 | Blisterwood logs light XP | 303.8 | 303.5 | `Blisterwood logs` Firemaking info xp 303.5; `Firemaking` table / Fire recipe say 303.8 |
| W3 | Acadia logs bonfire XP | 167.6 at 47 -> 180 at 99 (interpolated) | 180 flat | `Acadia logs` Firemaking info bonfirexp 180 (Bucket also 180); the `Bonfire` table says 167.6 and has no "*" endpoint pair for acadia |
| W4 | Incense cadence | 5 ticks passed verbatim for all stages (measured 6-tick gaps) | cut/coat 5, herb 6 | each incense Infobox Recipe `ticks` (Wooden/Impious 5; Guam...Fellstalk 6); measured after fix: [1,6,11] and [1,7,13] |
| W5 | Dwarven army axe | wielded only, ground fires only | wielded **or carried**; also on bonfires | `Dwarven army axe` ("wielded or carried in the inventory ... added to the base experience"), `Bonfire#Firemaking boost` lists the axe, `Calculator:Firemaking/Burning logs` (bonfire normal logs 53) |
| W6 | Fire-spirit rewards | 3-item subset into the backpack | full table, bank first | `Fire spirit` Obtainable rewards + 22 January 2024 update |

Kept on purpose (item page wins, conflict recorded): maple light XP 135 (Maple logs page) over 135.5 (Firemaking
table/Fire recipe); elder light XP 434.3 (Elder logs page) over 450; coloured logs 50 (Red logs page) over 40 (Fire
recipe); cursed willow level 47 (item page) over 30 (Fire recipe); maple bonfire 141 (item page) over 165
(Module:Skill calc).

## MISSING -> implemented this pass

| # | Feature | Wiki |
|---|---|---|
| M1 | Brawling gloves 1,277 charges, one per XP drop, disintegrate | `Brawling gloves (Firemaking)` |
| M2 | Crystal tinderbox 3.57 % per spirit (28 uses) then crystal tool seed | `Crystal tinderbox`; cache 32638 param 3385 = 5600, 3382 = 32208 |
| M3 | Brooch of the Gods: spirit rewards x1.2, brazier save 20 % | `Fire spirit`, `Brooch of the Gods` |
| M4 | Firelighter "Strike": 5-min buff, 60-min cap, auto-collect, rewards x1.3 (x1.5 with brooch) | `Gnomish firelighters`, `Firelighter buff` |
| M5 | Full fire-spirit table: 9 stone spirits, 5 firelighters, 8 runes, 8 gems, coins, noted ashes; 4 charms rolled separately; per-log sealed clues | `Fire spirit`, `Fire spirit (item)` |
| M6 | Firemaking cape perk: spirit clue denominators -75 (cape family in the shared passive-cape catalogue) | `Template:Skill cape perks` |
| M7 | Bonfire Boost Active (struct 31989) and firelighter buff (6957) on the 950 buff bar | `Bonfire Boost Active` id 31989, `Firelighter buff` id 6957; cache scripts 11073/4252 (varc 4982 / 6561) |
| M8 | Reborn phoenix 7 % two logs at once on bonfires/braziers | `Reborn phoenix`, `Pay-to-play Firemaking training` |
| M9 | Portable brazier: Deploy / Extend existing, +10 % base and 5-player bonus (x1.144), 10 % save (20 % brooch) with XP, 66-minute boost refreshed by every log, 5 min / 60 min cap | `Portable brazier` |
| M10 | Protean logs 34528: Light by level band, fire 96599, bonfire band, 8 ticks, 66-min boost | `Protean logs` |
| M11 | Light sources: tinderbox "Light" on 12 candles/torches/lanterns/mining helmet at their levels, no XP | `Firemaking#Torches, candles, and lanterns`, recipe Bucket |

## Re-checked "unpublished" items (fourth pass approximations)

| Item | Result |
|---|---|
| Bonfire XP per-level constant | still unpublished: parsed `Bonfire` HTML has no chart/formula ("small, constant percentage" only); not in Module:Skill calc/Firemaking/data, Module:Skill calc/bonusGenerator, Calculator:Firemaking, or the recipe Bucket. Maple and yew keep the linear endpoint interpolation (stated approximation) |
| Lighting success roll / burn-hand failure | unpublished ("slightly easier", "occasionally"); invisible familiar levels therefore stay inert |
| Burn times of achey, coloured, corrupted/cursed magic, driftwood; bonfire XP of coloured and cursed willow | still unlisted on their pages; approximations unchanged |
| Brawling glove charges | now implemented without a save change: per-item `Item.charges`, persisted by `Native950ItemState` |
| Fire-spirit reward rates | rarity words only (Common/Uncommon/Rare/Very rare) - weights are a stated approximation; clue fractions ARE published and are exact |

## OUT OF REACH (with the concrete reason)

| Feature | Reason |
|---|---|
| Permanent bonfires (Yeti Town, Menaphos, Tower of Voices, Max Guild, Mazcab, Hollow Hill) and the Prifddinas log-saving | objects not placed in this map build (fourth-pass placement sweep, unchanged) |
| Pitch can (instant lighting, bonfire 6 -> 5 ticks, 2,000 charges) | only source and refill is Char's training cave, which is not native; not implemented |
| Char's training cave, Book of char | area not native |
| Barbarian bow lighting, pyre ships | Barbarian Training not native |
| Pyre logs / Shades of Mort'ton, Vyre corpses | minigame / Legacy of Seergaze not native |
| All Fired Up beacons | quest/minigame not native (the ring and gloves themselves work) |
| 'Accidental' Firemaking (Anachronia), Jadinko Lair curly roots | areas not native |
| Haunted Woods torches | scenery not verified/placed; not implemented |
| Superheat Form, Always Adze, Inferno adze auto-burn | The Light Within / Archaeology relics not native (inferno adze burn belongs to Woodcutting's pass) |
| Invention perks on the augmented tinderbox (Pyromaniac, Tinker, Rapid, Prosper) | native Invention perks absent |
| Divine fire spirits, forge phoenixes | Memorial to Guthix perk / Orthen furnace core not native |
| Cremation (bones on bonfires/braziers) | Halloween-event unlock not native |
| Dungeoneering bonfires | Daemonheim floors not native |
| Incense burning effects (tool-belt burner, potency, overload) | cross-skill buff system not native; only production is implemented |
| Balloon transport, Dorgesh-Kaan light orbs, Evil Tree, Phoenix Lair | quests / D&Ds not native |
| Fire spirit visible only to its owner | no per-player NPC visibility in the native layer |
| Fire-spirit bonus-XP buff-bar entry (22 Jan 2024) | the wiki does not name its struct; not bound |
| Temporary boosts (spicy stew, smoulderberry, god banners, pulse cores) | generic consumables, not Firemaking-owned |
| Bonfire cooking +10 % | Cooking's pass |
