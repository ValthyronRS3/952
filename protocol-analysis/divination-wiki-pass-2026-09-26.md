# Divination - RS3 wiki review (26 Sep 2026)

Sources (fetched 26 Sep 2026, `temp/divination/wiki/`): the Divination page (Harvesting, Divine energy, Chronicle
fragments, Memory Overflow, Critical chance, Spring duration, Converting), every wisp and memory page, the outfit pages,
Template:Skill cape perks and the wiki recipe Bucket (389 Divination rows). Backup: `backups/divination-20260926/`.

## Already matching

- Harvest XP per tier (1.3 / 2.3 / 3.5 / 4.6 / 5.5 / 6 / 7 / 8 / elder 8.5 / 9 / 10 / 11 / 12, doubled for enriched) and
  memory conversion XP (4 / 4.6 / 5.6 / 7.7 / 13 / 19 / 25 / 32 / elder 33.5 / 35 / 38 / 42 / 45), the Feb 2026 values.
- "Memories and energy to XP" x1.25 matches every tier's published figure within one decimal (glowing: 9.625 vs the
  wiki's 9.7 is the only visible rounding difference); energy conversion rates per tier and level; enriched x1.5 energy.
- Energy per harvest (1-3 / 2-3 from 45 / 3 from 75), critical milestones +2/4/7/10% at 39/59/79/99, crit above 100%,
  enriched wisps +100%, spring 60 s + 15 s per extra harvester (max +75 s), chronicle fragments (30/15 to overflow,
  6-second enhanced window, Hunter XP 10 x level), boons, rift overflow spawning the enriched wisp.

## Added (`Native950DivinationBoosts` + hooks)

| Effect | Source |
|---|---|
| Memory Overflow buff: 10 minutes to players within 16 tiles of an overflowing rift (re-overflow resets it): +10% crit, +1 energy per memory converted to energy, +5% XP from converted memories | Divination "Memory Overflow" |
| Divination cape (8 variants, added to the skillcape catalogue): +30 s spring duration once per spring (max 2:45) | Template:Skill cape perks; Spring duration |
| Divination energy/chronicle/memory outfit: 5% chance of +100% crit on a harvest, 5% double chronicle fragments; elder divination outfit 7% / 7% and 5% chance of five times the energy | Outfit pages |
| Diviner's outfit 1% XP per piece + 1% set (6%); divination outfit pieces count for their slot | Diviner's outfit |

## Verification

- `Native950DivinationFourthPassAcceptance`: PASS incl. a new boosts stage (the cape's +30 s on a real spring and only
  once; the Memory Overflow granted by the run's real rift overflow and its expiry; outfit procs; XP percentages).
- JUnit green; 18 related acceptance programs: 17 pass, the 1 failure (LifeSigns) is a known baseline failure.

## Not done (with reason)

- Fading memory (+20% crit, +25% conversion XP) needs activation and charges; prism of dowsing; skillchompas; "temporarily"
  for the outfit crit proc is unquantified (applied per harvest); Memorial to Guthix benefits, Guthixian Cache, engrams,
  Hall of Memories, the Arc/Anachronia divine springs; the "owned/worn once" outfit inheritance history.
