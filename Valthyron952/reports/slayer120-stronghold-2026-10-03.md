# Slayer 1-120: Stronghold and Tarn's Lair access

The Stronghold of Security's existing Slayer populations now have twelve verified entrance,
inter-floor and exit routes. This closes the September 29 report's requirement to use `;;tele`
to enter these floors. Minotaurs, flesh crawlers, catablepon and shades were already placed;
this change adds player access without inventing monster locations. Tarn's Lair now also has
nine Wiki-derived terror dog placements, a ring-of-slaying arrival and the two-way chamber passage.

## Changed

- `resources/native950/object-navigation-950.tsv`: twelve placement-keyed passages from the
  Barbarian Village entrance through all four Stronghold floors, back up the floor ladders,
  through both Vault of War surface exits, through the wiki-marked Famine rope to the Vault,
  and through both Bone Chains back to Barbarian Village.
- `resources/native950/object-navigation-950.properties`: ten paired-cache object hashes and
  refreshed hash of the full navigation table. Existing rows and requirements are preserved.
- `game/com/rs/game/player/client/Native950SlayerStrongholdAcceptance.java`: isolated
  encrypted-click regression for all twelve movements, shifted-placement refusal and the four
  unimplemented reward-gated shortcut portals.
- `tools/slayer120/build_stronghold_routes.py`: reproducible navigation candidate generation.
  `NavigationValidate` supplies each object's real placement type/rotation and validates the
  free landing and reachable source in the paired cache before candidates become table rows.

Sources fetched directly on October 3, 2026:

- <https://runescape.wiki/w/Stronghold_of_Security>
- <https://runescape.wiki/w/Map:Stronghold_of_Security>
- <https://runescape.wiki/w/Bone_Chain>

The wiki defines the floor connections and destination areas. Exact landing squares are
free adjacent tiles of the paired-cache exit objects, selected by map survey. These are
documented landing choices, not claimed retail teleport coordinates. Existing generic wall
`Open` handling already covers the Stronghold doors; no new door or reward logic is added.

## Verification

- `NavigationValidate`: **12 kept, 0 rejected, 10 pinned object definitions**.
- `Native950SlayerStrongholdAcceptance`: **PASS**, all twelve movement routes driven through
  encrypted object clicks, destinations reached on free floor, misplaced duplicate IDs refused.
- The four entrance-room shortcut portals remain unavailable; this change does not bypass their
  reward/combat gates. Rewards and the other unspecified escape ropes are not implemented here.
- The initial `SlayerKillabilityProbe` found **153 of 156 assignable categories** with an
  admitted placed combat target. Stronghold navigation does not change this metric; Tarn's
  population adds category 86. The final probe is recorded below. This metric does not prove
  every monster variant, encounter mechanic or world access route.

Evidence lives in `tools/slayer120/evidence/stronghold/`: saved wiki source, surveyed landings,
validated routes and hashes, and the encrypted-click acceptance log. The broader family audit
log is `../temp/slayer120-spawns/killability-current.log`.

## Unresolved placement/access families

| Task category | Missing placed targets | Remaining work |
| --- | --- | --- |
| 119, Muspah | 19150-19152 (combat variants) | Freneskae/World Gate access and supported encounter/placement evidence. |
| 120, Nihil | 19146-19149 (combat variants) | Freneskae/World Gate access and supported encounter/placement evidence. |

No monster coordinates were fabricated for these families. No server restart or deployment
was performed. Client scene rendering and a full walk through every Stronghold room remain
manual integration checks; the acceptance exercises all new transitions independently.

## Tarn's Lair

Sources fetched directly on October 3, 2026:

- <https://runescape.wiki/w/Terror_dog>
- <https://runescape.wiki/w/Ring_of_slaying>
- <https://runescape.wiki/w/Lair_of_Tarn_Razorlor_(dungeon)>
- <https://runescape.wiki/w/Lair_of_Tarn_Razorlor_(miniquest)>
- <https://runescape.wiki/w/Module:Map_coordinates/transform-data.json>
- <https://runescape.wiki/w/Module:Map_coordinates/transform-data>

The exact Wiki map-30 subarea transform resolves the previously ambiguous map frame. The
ring's local `(49,62)` maps to world `(3185,4598,0)`; all nine terror-dog local pins map with
`x+3104,y+4568` on plane zero. `build_tarn_spawns.py` regenerates the candidate rows from
the saved Wiki source and map transform. All nine full NPC footprints (size 2 for 5417,
size 1 for 5418) and the ring landing were confirmed free in the paired 950 cache.

The Wiki places the chamber immediately north of the ring's empty arrival room. Its real
northern passage is object 20871 at `(3185,4602,0)`, type 10/rotation 3, reached from
`(3185,4601,0)`. The dog room's southern passage is 20466 at `(3149,4643,0)`, type 10/rotation
1, reached from `(3149,4644,0)`. Both raw object definitions and both NPC definitions are
SHA-256 pinned. The landing squares are reachable, free adjacent tiles surveyed in the cache.

`Native950SlayerTarn` owns these two exact passage placements and the Wiki's ten Prayer
points per two game ticks chamber drain. `Native950Interactions.beginTick` drives the drain;
the ring arrival room is excluded and leaving the chamber resets the cadence. The ring's
ordinary Rub menu now offers Tarn's Lair, and fused Slayer helmets share the destination and
charge checks. The cache's existing worn-option labels remain authoritative.

The ring uses the Haunted Mine condition and chamber entry uses Haunted Mine plus Lair of
Tarn Razorlor. Both use `Native950SlayerRequirements.questDone`: implemented native quests
are enforced, unimplemented quests remain ungated under the established server convention.
The exit cannot trap a player when a quest predicate is false. This is Slayer access, not an
implementation of the miniquest, trapped dungeon traversal or Tarn boss encounter.

The existing native combat catalogue already supports both terror dogs; no fallback combat
rows were added. The current Wiki labels the primary style Ranged but supplies melee attack,
accuracy and max-hit values and recommends melee defence; the cache's damage-class parameter
is also Ranged. This change preserves the existing admitted profile rather than claiming to
resolve that inconsistent style evidence. Full live client visuals, cannon restrictions and
multicombat behaviour are not established by this access acceptance.

Evidence is saved under `tools/slayer120/evidence/tarn/`. `map30-transform.json` is the map-30
entry extracted from the full Wiki JSON source. The footprint survey's tenth row is a dummy
size-1 floor probe at the ring arrival, not a tenth production spawn.

### Tarn verification

- `Native950SlayerTarnAcceptance`: **PASS** using the final combined Gradle build. It exercises encrypted
  ring Rub operation 3, fourth destination response, both passage clicks, and fused-helmet
  Teleport operation 2. Refused quest conditions consume no charges; successful travel uses
  exactly one. Unsupported ring operation 2 remains rejected.
- The encrypted test found and fixed a pre-existing routing gap: these items use CS6468,
  whose first two labels are swapped. The final narrow menu translator derives this order
  before the special-item guard; unknown menus remain closed.
- The production `beginTick` hook drains exactly ten Prayer points per two accelerated ticks,
  clamps at zero, excludes the arrival room and resets after leaving. The acceptance clears
  the existing wall-clock stair lock between accelerated transition checks; it does not wait
  for real-time movement animation or verify client rendering.
- All nine NPCs actually join the authored population and are admitted by native combat.
  A second region population call adds zero duplicates. This verifies access and admission,
  not a complete player kill, loot roll or every monster combat mechanic.
- Final `SlayerKillabilityProbe`: **154/156** categories have an admitted placed target.
  Category 86 now contains four 5417 and five 5418 placements. Categories 119 (Muspah) and
  120 (Nihil) remain unplaced. Saved full log: `tools/slayer120/evidence/tarn/killability-final.log`.

## Review of proposed basic combat additions

The independent Wiki review recommended excluding Vyrewatch guard 14100 because its mandatory
Blisterwood weapon susceptibility cannot be reproduced by a generic combat row, and Iorwerth
scout 19875 because it uses Smash/Quake and kneels instead of dying. Saved source is under
`tools/slayer120/evidence/combat-review/`. Twig 1128 already has a private Troll Stronghold
encounter profile, so a global row is redundant. Root owns the final combat catalogue changes.
