# Dagannoth Kings native 950 pilot

Implemented in the shared port checkout, September 26, 2026. This is a playable partial port, not complete authenticity sign-off.

## Implemented

- The three public Kings at their current cache/wiki homes, replacing the obsolete 910 spawn coordinates. Independent encounter identities, attack clocks, health and respawn clocks.
- Supreme accepts melee, Prime ranged, Rex magic. All three reject Necromancy; typeless damage remains possible. Supreme and Prime resist stun/bind; Rex does not. All are poisonable.
- 35,000 life points, combat 303, 4-tick attacks, 1,788 maximum hits, accuracy 1,924 and armour 1,409. Prime's cache maximum of 4,000 is explicitly overridden by the current wiki profile.
- Prime attacks one target. Supreme attacks eligible players in range; Rex attacks players within one tile or beneath his footprint.
- Public ladder, private timed instance, join/rejoin via the shared instance service, copied exit ladder, and nearby stepping rock. Instance identity, max 200, Standard default, no timer award. The existing native King loot tables and boss reward service remain the reward source.
- Nine animation definitions, three NPCs, three objects and two structs pinned from the installed read-only 950 cache.

## Sources and evidence

- https://runescape.wiki/w/Dagannoth_Kings and https://runescape.wiki/w/Dagannoth_Kings/Strategies were browsed during this implementation.
- Current per-King Bucket/raw wiki evidence, fetched September 24, 2026, is preserved in `temp/bosses/dossiers/dagannoth-kings.md` and `.json`: Supreme revision 37174152, Prime 37156405, Rex 37156403.
- Installed 950 cache NPC home param3336, render families, object placements, and instance struct30557. The profile and presentation TSVs record provenance.
- 910 scripts informed the multi-target shape and projectile delay only; obsolete damage and wrong-style reduction were replaced.

## Explicit approximations and missing mechanics

- Spinolyps are absent. Their ten documented locations are floor-blocked water; ordinary combat registration rejects those tiles. Their ranged maximum, attack-choice distribution and submerge parameters remain unresolved in the source dossier. No invented water-spawn permission or unverified attack values were introduced.
- Aggression/ranged radius7 retains the legacy/native range; the current wiki describes the pre-EoC range but does not publish the number.
- Supreme's exact secondary target set is unknown; the current implementation hits every eligible target within range7/line of sight. Rex hits every eligible target within footprint-distance1, including underfoot. These are declared approximations, not verified geometry.
- Ranged/magic impacts are delayed1tick from the 910 timing. Exact live projectile timing is unverified. No unverified projectile/spot graphics are emitted.
- Animation identities are cache-pinned with legacy/render-family evidence; visual roles need live-client verification.
- Public respawn uses approved default120ticks (72seconds). Private spawn speeds use the shared instance approximation. The grave anchor is the public arrival.
- Music1319, Balmung effects, Fremennik sea-boots noted bones, optional teleport items, and Spinolyp prayer-drain/poison/submerge are not supplied by this module. Existing equipment/travel code may cover some independently.
- The current loot tables are reused; they have not been re-authenticated against every modern wiki drop here.

## Validation

- `Native950BossCombatTest` plus `Native950MeleeCombatTest`: 49 tests passed, including real admission/tick/damage paths, multi-attacker independence, incoming defences/lethal intercept, profile change, reset/respawn, reflected kill credit without XP, and null-source hazard.
- `Native950BDagannothKingsAcceptance`: 53 checks passed against the read-only 950 cache. Real ISAAC-encrypted public/private ladder and two-player NPC Attack inputs, decoded native frames, all twelve King/style immunity combinations, independent HP, copied private exit and membership release. The style matrix supplements encrypted Attack inputs using the production ability-damage route.
- Repeated-kill and independent-respawn checks passed: Supreme respawns without resetting Prime health, and both kills award one shared King kill count each.
