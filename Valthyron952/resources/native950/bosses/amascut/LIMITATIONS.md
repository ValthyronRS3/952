Current pass (29 September 2026): the pinned retail boss health HUD is now bound with live life points and phase/mode values where supported, with scoped death/reset cleanup. The older blanket HUD/sound framework-refusal statements below are historical. Wired sequences can contain their own sound effects; the current cache audio census found their referenced base archives present, which does not certify audible playback. Boss-specific unresolved UI, animation and mechanic gaps are recorded in protocol-analysis/boss-pass-modern-2026-09-29.md at the workspace root.

# Amascut, the Devourer - 950 port limits (bosses10, 27 Sep 2026)

Sources: "Amascut, the Devourer" 37182388, "/Strategies" 37168867, "/Strategies (Enrage Mode)" 37188138, transcript 37180346 and
the minion/status pages listed in temp/bosses10/status/amascut-dossier.md. Every number is a row of attacks.tsv, enrage.tsv or
loot.tsv; rows tagged APX-amascut-* are values the wiki does not publish.

## APPROXIMATED (numbers or placements the wiki does not give)
- Damage of rapid swipes (3,000 per hit, the auto maximum), tri-colour orbs (6,000, correct prayer 90 %), triple attack (3,500
  x3), stun drag (4 x 250-500), collapsed prison (3,000 / 2 ticks), snuff strike (5,000; un-intercepted 3,000 to everyone and
  -50 % charge), lightstealer sacrifice (3,000, -50 %), God of Destruction (6,000 split with those behind; misplaced 10,000 +
  5-tick stun; unguarded 8,000 and Tumeken -50 %), crocodile water (500), EM soulfire/shockwave (4,000), hieroglyphs (6,000),
  shadow leap (3,000), absorbed tears (1,000 per tear absorbed), altar strike (8,000), shadow-tear explosion (4,000).
- Timings: orb flight 3 ticks, ricochet 1, swipe hits at +1/+2/+3 (second set together), tri-colour first orb at 4, crushing
  soul 4, triple attack 4/6/8 (the VISUALS pass aligned these with the impact frames of the sequences they now play - see
  visuals.tsv; the wiki gives only the two-tick tri-colour gap), scarab cracks 5 ticks, volatile fuse 22, explosive fuse 25, stagger 20 ticks, chain regeneration bar 25, felines every
  25 (max 6 alive), explosive scarabs every 12 (max 8), obelisk heal every 3, obelisk rest 20, fragment charge 2 %/tick, snuff
  every 12, lightstealers every 20/active fragments, Tumeken's guard bar 10, God of Destruction stack +10 %, shadow bar 20,
  black-bar window 30, tears heal after 10, P7 wrong provoke heals 5 %, altar strike lands 6 ticks after the call.
- "Too far" for the stun drag = more than 15 squares (the base tank normally stands 10 away); turning away is not detected.
- Enrage damage multiplier 1 + enrage/1000 for autos, tri-colour, swipes and floor mechanics (the wiki gives no formula).
- Apmeken's Burden: 1,700 + 250 per stack (wiki: "~1,700 to 2,450 and increases per stack"); it passes to a team-mate
  within one square on its 1.8-second pulse (no hit that pulse).
- Normal-mode phase 5 has no per-fragment damage cap (600,000 -> 0); enrage mode uses the "Phase 5 ... fragments" rows; at
  4,000 % the N/A one/three-fragment caps use the next listed value.
- Placements: prison rooms per bau (Apmeken room y2056-2094, Crondis y1864-1893, Het y1992-2027, Scabaras y1925-1952) and the
  chainwarden/chain/echo tiles inside them; pyramids (crocodile spawns) 2250,1940 and 2292,1940; the steps 2271,1944;
  soul obelisks 2246,1936 / 2294,1936; Tumeken 2270,1937 (north of Amascut, who holds the centre); fragments at y1942 in
  front of each altar, charged by standing in the altar's column (centre ones need a southern and a northern charger);
  the strike path is the straight line from Amascut to the altar; phase-6 "platforms above the arena" are not in the paired
  map and use the Scabaras room; P7 corners are the 9x9 corner segments of the throne room.
- Explosive scarab affinities 90/55/55/65 (wiki N/A; zero would mean style immunity).
- The fragment returns to its echo when the 30 seconds run out.
- The pet (Amascut's promise, 1/500 normal, 1/300 enrage, threshold 100) and Amascut's crown (1/500) are rolled once per
  rewarded player, not per pile; the Devourer aura (2,000 %+) is given as its item.

## LIMIT (client/visual or systems not native)
- Presentation (BOSSES10 VISUALS pass, visuals.tsv): Amascut's attack, special, channel, stagger, phase-5, death and shadow
  sequences, the magic orb / ricochet spike / tri-colour / crushing-soul projectiles and impacts, and the feline, scarab,
  crocodile and devoured-ranger sequences are wired. All but two are INFERRED (her skeleton 5286 / effect block + timing; no
  typed cache param names them) and need the live check listed in visuals.tsv; the devoured ranger's attack (param 2816 ->
  struct 14940 -> 2914) and the defeated stand (render 4808) are cache-proven.
- Still UNBOUND (no id can be tied to the role): scarab cracks, the phase-5 green lines, the snuff projectile, fragment/altar
  light beams, Tumeken's reform, soul obelisk blasts, hieroglyphs, shockwaves and soulfire waves, the gorilla / salawa /
  chainwarden / devoured mage / chain sequences (no source; the mage cast 18321 fails the animaya render gate), the crocodile's
  ranged and water attacks; skybox colours, amber haze and unique-reward particles (scene/particle blocks are not native);
  the adrenaline bar and blue/green timer bars (the framework refuses BAR); sounds (refused by the framework). Voice lines and
  messages are shown as overhead text/game messages.
- Defensive-ability interactions named by the wiki (Devotion, Resonance, Barricade, Immortality, Freedom, Anticipation, Reflect,
  Debilitate, Provoke timing, Disruption Shield, Dive/Surge/Escape resets) follow the native defensive layer only; the 4th swipe's
  "slight defensive penetration" and the stun drag overriding Freedom are not modelled.
- Buff icons (Divine Protection, Apmeken's Burden, Interceptor, Corruption, Carapace, Modesty, Light Within, Inner Darkness,
  God of Destruction, Lone Soul) are not on the buff bar (not driven by the buff-bar owner). Corruption only scales Amascut's own
  damage; Lone Soul does not yet block Heal Other/Heal Group/Intercept; the crocodile's halved adrenaline gain is not modelled.
- Divine Protection is the framework safe death (respawn at the arena arrival, no item loss), not an in-place resurrection;
  Recently Resurrected / Resurrection Sickness are not applied.
- Hieroglyph "standing pauses the timer" (phase 6) and Amascut's Vision are not built. Stacks of Shadow Link only scale shadow
  melee damage and speed.
- Titles, achievements, world-first broadcasts, combat masteries, luck and the "with a cat" dialogue are not native.
- The boss health display is the standard NPC hitbar; the black health bar is tracked server-side only.
