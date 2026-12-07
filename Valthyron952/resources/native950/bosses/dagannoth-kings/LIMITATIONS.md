# Dagannoth Kings - approximations and limits (BOSSAUTH vorago, 4 Oct 2026)

Sources: Dagannoth Kings (revid 37156408), /Strategies (37112626), Dagannoth Supreme (37174152), Prime (37156405), Rex (37156403),
Spinolyp (37143989), Boss pets (37149361); 950 cache: Beasts ability guide structs 30624-30627, boss bar structs 4917-4919.
Report: temp/bossauth/status/vorago-report.md.

## Authentic (this pass)
- Attack effects from the ability guide: Supreme 29372 + spot 6358, Prime 29379 + spot 6355 (CACHE-PROVEN); Supreme's
  projectile 6359, Prime's projectile 6356 and impact 6357 (INFERRED: same models); every flight lands on its hit's tick.
- The retail boss bar of the King each player fights (structs 4917 Supreme, 4918 Prime, 4919 Rex; per-viewer HUD).
- Spinolyps: the wiki's ten pins in the water, guide attack 2868, magic max 100 with a 10-point prayer drain on a hit, a
  poisoned (68) ranged attack, the dive into "suspicious water" and the re-emergence, the 5-10 minute instance despawn.

## APPROXIMATED (attacks.tsv rows)
- APX-dk-legacy-flight: the Kings' ranged/magic hits land 1 tick after the swing (no published delay).
- APX-dk-spinolyp-1/2: the attack choice (1:1) and the ranged maximum (the infobox gives the magic attack only: 100).
- APX-dk-spinolyp-3: spinolyp range 7 with line of sight.
- APX-dk-spinolyp-4/5: the dive at or below 50 % LP, once per life, for 8-16 ticks (the wiki: "when dealt enough damage",
  "for a short time").
- Spinolyp respawn 120 ticks (Standard, DECISIONS #12); projectile heights (visual only).
- Supreme's/Rex's secondary targets: every eligible player in reach (the wiki: "can hit multiple players at once").

## LIMIT
- Spinolyps have no projectile or death sequence: the guide names only their attack 2868 and nothing ties a spot to them.
- "Suspicious water": its "rapid, inaccurate melee attack" is unpublished and not modelled (the water form is passive).
- Balmung (+12.5 % damage, +10 % hit chance) and Fremennik sea boots 4 (noted bones) are equipment effects outside the boss.
- The drop tables (shared drops-950.tsv t141-t143) keep the wiki's own rarities, which sum to 131/128, scaled to 128/131.
