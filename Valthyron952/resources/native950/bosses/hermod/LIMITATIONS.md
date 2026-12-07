Current pass (29 September 2026): the pinned retail boss health HUD is now bound with live life points and phase/mode values where supported, with scoped death/reset cleanup. The older blanket HUD/sound framework-refusal statements below are historical. Wired sequences can contain their own sound effects; the current cache audio census found their referenced base archives present, which does not certify audible playback. Boss-specific unresolved UI, animation and mechanic gaps are recorded in protocol-analysis/boss-pass-modern-2026-09-29.md at the workspace root.

# Hermod, the Spirit of War - approximations and limits (bosses10, module 145)

Wiki: "Hermod, the Spirit of War" rev 37182384, "/Strategies" rev 37163991, "Armoured phantom (Hermod)" rev 37141374,
"Chamber doorway" rev 37117582, "Instance" rev 37158127, Transcript rev 36235842.

## APPROXIMATED (numbers or rules the wiki does not publish)
- APX-hermod-1: basic Necromancy attack lands 2 ticks after the cast starts (v-hermod: the inferred cast 20943 releases at
  1.73-1.90 t - its own sounds at cycles 52/57 - so a +1 hit would show before the cast; first pass: +1 after the fidget 20831);
  range is the framework's non-melee reach (7 tiles, line of sight). The wiki gives only max 1,750, speed 5 and the style.
- APX-hermod-2: Obliterate impact 3 ticks after the wind-up starts (the inferred smash sequence 21654 lasts 5 ticks); the hit is
  not reduced by protection prayers (prayer factor 0) and always hits the 3x3 area (no accuracy roll); the prayers are turned off
  on landing with no lockout. Wiki: "up to 2,250 damage in a 3x3 area and disabling any protection or deflect prayers", "avoided by
  moving at least two tiles away before the hit lands"; the Strategies recommendation flags "protection prayer disabled".
- APX-hermod-3: the two phantoms appear two tiles west and east of Hermod's footprint (spawn tiles unpublished).
- APX-hermod-4: the two-part smash line ("Grrr.." / "..arrrh!") is spoken one tick apart; each smash picks one of the three
  transcript variants uniformly ("sometimes" is not quantified).
- APX-hermod-5: Hermod's spawn tile is the chamber centre (863,1762,1 south-west corner); arrival just inside the doorway
  (864,1747,1); the exit/grave tile just outside it (864,1743,1, the wiki's "Near the doorway").
- APX-hermod-6: the rotation keeps running while the phantoms live, and a summon slot that comes round while the previous pair
  still stands spawns nothing. The wiki's "Approximately every 80 ticks" cannot be reconciled with the published rotation
  (9 steps x 5 ticks = 45 ticks); the rotation is implemented literally.
- APX-hermod-7: every player who damaged Hermod receives their own drop (no minimum damage share is published).
- APX-hermod-8: animation roles are inferred (re-derived by the v-hermod visuals pass, 27 Sep; evidence per id in
  presentation.tsv and status/v-hermod-report.md). Hermod's sequences were identified exactly (animaya keyframe sets on
  skeleton 5215, the skeleton of render 4698's stand 20830). Only five carry the action marker (sequence opcode 24, carried by
  every cache-proven attack of other bosses and by no stand/walk/fidget): basic 20943 (4.0 t cast, no sword sound), Obliterate
  21654 (5.0 t: draw back 0.33 t, smash 2.87 t), summon 21652 (2.0 t, opens with the sound of the player's Conjure animation
  35502), death 21650 (7.0 t, own sound family) and 21651 (7.0 t, unplayed spawn candidate). 20831 is the idle fidget of the
  non-combat render 4697 (loopAnimations 20830 x95 / 20831 x5); 21653 has no action marker.
- The armoured phantom swings 37372, the two-handed sword family's attack (struct 14930 p2914); its render 2692 is that
  family's p2955 and its twin 30025 (same drawn models) carries p2816 = 14930. Inferred, not typed on 30164 itself.
- APX-hermod-9: armoured phantom death takes 2 ticks (no death sequence identified).
- Drumsticks bad-luck counter uses Hermod's total kill count (the wiki does not say whether it resets after a drop).

## LIMIT (engine / client presentation)
- (superseded, BOSSAUTH citadel 4 Oct 2026) Melee, ranged, magic and familiar hits show the "Immune" hitsplat (hitmark 324).
- Blood reaver passive (typeless damage to the primary target) is not native, so the one exception to the immunity never occurs.
- Visual roles (v-hermod, all INFERRED, preview commands in status/v-hermod-report.md): Obliterate plays the green floor
  smoke 7833 on the aimed tile at wind-up and the impact 7835 there on the damage tick. UNBOUND: no projectile or impact
  graphic for the basic cast (7834, a 1-tick loop on the smoke's particle model, is the only projectile-like candidate), no
  summon graphic, no spawn animation (21651 + ground burst 7836 are the candidates; playing them needs a spawn hold the wiki does
  not publish), no death graphic (8122 and 7836 are 7 t candidates), 7837 / 8122 / 8123 unassigned (listed for hermodfx preview).
- Armoured phantom death sequence unidentified (the family structs publish attack/block only; the 2h block 18293 is a legacy
  sequence the animaya stand 37643 cannot play); phantoms die without an animation.
- (superseded) The boss HUD (struct 47804) is bound since the 29 Sep pass; BOSSAUTH citadel (4 Oct 2026) adds the fight music
  "The Spirit of War" (track 1572) and the smash lines in the chatbox; Hermod has no voice lines (his grunts ride his sequences).
- (superseded) The Chamber doorway's Enter opens the instance window 1591 (struct 47799: spawn speed and practice rows), so
  the Fast/Fastest respawns and practice mode are reachable.
- Tier-3 luck (Hermodic plate 1/9) is not modelled: no luck tiers exist natively.
- The Spirit of War (quest 335) is not native, so the quest gate is satisfied (DECISIONS #2); the shared gate table has no row for it
  (unknown keys are treated as satisfied with a one-time log line).
- Achievements (Spirit War I-VI, speed killers, "My Spirit of War Has No Pathetic Attacks", "War, huh...") are not tracked.
- Story-mode Hermod (quests The Spirit of War / Alpha vs Omega) is quest content and not built.
