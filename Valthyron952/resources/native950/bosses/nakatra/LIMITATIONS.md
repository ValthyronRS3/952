Current pass (29 September 2026): the pinned retail boss health HUD is now bound with live life points and phase/mode values where supported, with scoped death/reset cleanup. The older blanket HUD/sound framework-refusal statements below are historical. Wired sequences can contain their own sound effects; the current cache audio census found their referenced base archives present, which does not certify audible playback. Boss-specific unresolved UI, animation and mechanic gaps are recorded in protocol-analysis/boss-pass-modern-2026-09-29.md at the workspace root.

# Nakatra, Devourer Eternal - approximations and limits (bosses10, 27 Sep 2026)

Wiki sources: Nakatra, Devourer Eternal rev 37176423; Sanctum of Rebirth/Strategies rev 37180951 and (Hard Mode) rev
37176137; Transcript:Nakatra, Devourer Eternal rev 37033700; Transcript:Sanctum of Rebirth rev 36478182; add pages as in
attacks.tsv. Every number is an attacks.tsv / loot.tsv row with its quote; the rows below are the ones the wiki does not
publish exactly.

## APPROXIMATED (flagged in attacks.tsv `approx`)
| id | value used | why |
|---|---|---|
| APX-nakatra-soulfire-range | 4,800-6,000 magic | "up to over 6,000"; minimum unpublished (80 % of the stated figure) |
| APX-nakatra-hieroglyph-damage | 4,800-6,000 hard typeless | no published number |
| APX-nakatra-shockwave-damage | 4,800-6,000 hard typeless | no published number |
| APX-nakatra-obliterate-min | 12,960-14,400 magic | infobox max_spec 14,400 ("over 14,400"); minimum 90 % |
| APX-nakatra-volatile-range | 5,670-6,300 soft typeless | max_spec 6,300; minimum 90 %; hardness unpublished (page says "typeless") |
| APX-nakatra-barrage-range | six hits of 5,000-5,500 soft typeless | "six hits of 5,000+"; all six land on the same tick |
| APX-nakatra-feline-rounding | 1,166 | infobox 1166.4 LP rounded down |
| APX-nakatra-quad-lifepoints | 800,000 x players | the quad start cell 3,600,000 contradicts its own 80/40 % cells (2,560,000 / 1,280,000); 3,200,000 used |
| APX-nakatra-threshold-immunity | 3 ticks (up to the running special, max 12) | "immune for a few game ticks or longer if she was in the middle of a special attack" |
| APX-nakatra-obliterate-message | "Be obliterated!" 4 ticks after "Prepare for death..." | second-line timing unpublished (the hit at 7 ticks is published) |
| APX-nakatra-phase3-spacing | 8 ticks between phase-3 specials | unpublished; puts Heal Nefthys at the published "roughly 24 seconds" |
| APX-nakatra-nefthys-disable | 25 % per Nefthys hit closes protection prayers | "occasionally" |
| APX-nakatra-nefthys-distance | -10 % per tile beyond melee, floor 10 % | "Similarly to the Legiones" (the Legiones model) |
| APX-nakatra-barrage-reduction | 90 % | "greatly reduced damage" |
| APX-nakatra-hieroglyph-pattern | 3 random safe 9x9 squares per cast | the wall-glyph shapes are not published |
| (code) special recovery | next action = max(auto cadence, special duration) | "every 5 ticks whenever she isn't performing one of her special attacks" |
| (code) auto flight | autos land 1 tick after launch | projectile flight unpublished |
| (code) scarab tiles, Nefthys tiles, Shadowsands tiles, chest/portal/Mekhat tiles | see Native950BNakatraFight | positions only described in prose |
| (code) wave lane widths | large lane 9, small side lane 3 (v-nakatra: the width of the Sanctum's 3 x 27 soulfire telegraph strip, model 133997 / spotanim 8322, so the drawn lane is the burning lane) | "2 large waves" / "2 smaller waves" |
| (code) crosswave | 33 3x3 squares every third tile along N-S, E-W and both diagonals (v-nakatra: exactly the drawn telegraph, spotanim 8334) | "octal-based" |
| (code) shockwave rings | centre 3x3 then 3-wide rings to the edge | "first square covering 2x2 ... every other square ... 3 game squares wide" (27x27 arena has an odd centre) |
| (code) hard-mode shockwave | 1-tick ring spacing | "Because the Sanctum Shockwaves are performed faster" |
| (code) group size | fixed when the first player crosses the gap | scaling moment unpublished |
| (code) per-player loot | every damaging player rolls the whole table | the signature-reward selection rule is unpublished |
| (code) Soul Split | Full Manual player bands (10 % / 5 % / 1.25 %) | the NPC's heal rate is unpublished |

## LIMIT (client visuals / systems not native)
- VISUALS (v-nakatra pass, temp/bosses10/status/v-nakatra-report.md): Nakatra's attack animations (11 sequences bound to
  her by pose identity with her stand, roles INFERRED), the soulfire / hieroglyph / crosswave / shockwave floor telegraphs
  (arena-sized telegraph spotanims, INFERRED), impact and burst graphics, and minion attack / death / explosion / devour
  animations are wired (Native950BNakatraVisuals). Still not shown: a projectile for her autos (no spotanim can be tied to
  her), her death animation (no idle-linked death sequence), phase-transition channels, the soulfire wave travelling down
  its lane (the lane telegraph is shown), and the gold screen tint of Obliterate (player tint: pending ledger).
- Wall hieroglyph lighting (locs 130680) is not driven (no varbit on those locs). The 16 wall hieroglyph locs 130681..130696
  share one 10.9 x 10.9-tile geometry (models 133664..133679); which glyph lights which safe squares is in their textures,
  so the safe pattern stays random (APX-nakatra-hieroglyph-pattern) and no wall glyph is shown.
- Adrenaline bar above Nakatra, the Nefthys howl bar and the scarab charge bars (Native950BossPresentation.bar unsupported).
  Lead: Nakatra and Nefthys carry NPC params 9114..9117 (cache type 93) = 44/43/46/45, the same values as Amascut,
  Mhekarnahz and Vermyx - probably the client's boss bar definitions.
- Buff-bar icons for Devourer's Corruption, Divine Protection, Recently Resurrected and Resurrection Sickness (no BUFF
  evidence rows); their first-time pop-ups.
- Soul Split overhead icon in phase 4.
- Typeless hitsplats (hieroglyphs, shockwave, scarab explosion, barrage) are enumerated display refusals ("hits").
- Barricade removal by Soulfire Waves (no native route to cancel only Barricade).
- Tier-4 luck rates (1/124, 1/148 ...), the Devourer aura unlock at 100 hard-mode kills, achievements, Reaper credit.
- Mekhat has no transcript; he is placed without dialogue.
