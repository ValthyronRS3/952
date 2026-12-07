Current pass (29 September 2026): the pinned retail boss health HUD is now bound with live life points and phase/mode values where supported, with scoped death/reset cleanup. The older blanket HUD/sound framework-refusal statements below are historical. Wired sequences can contain their own sound effects; the current cache audio census found their referenced base archives present, which does not certify audible playback. Boss-specific unresolved UI, animation and mechanic gaps are recorded in protocol-analysis/boss-pass-modern-2026-09-29.md at the workspace root.

# Kezalam, the Wanderer (bosses10, module 147) - fidelity limits

Sources: "Kezalam, the Wanderer" rev 37170886, "Sanctum of Rebirth" rev 37184986, "Sanctum of Rebirth/Strategies" rev
37180951, "Sanctum of Rebirth/Strategies (Hard Mode)" rev 37176137, NPC/buff/treasure pages listed in attacks.tsv.

APPROXIMATED (numbers or shapes the wiki describes only in words; every row is flagged in attacks.tsv):
- APX-kezalam-blast-fixed / bomb-fixed: "up to over 9,079" / "up to over 8,000" are applied as fixed damage.
- APX-kezalam-scattered-geometry: "large 7x7 grid with a gap between tiles; gap is smaller if closer to the boss" = 7x7
  squares at offsets 0/8 (x) and 0/8/17 (y) from the boss centre (one-tile gaps near the boss, two-tile gaps further out).
- APX-kezalam-line-axis: row or column chosen with even odds.
- APX-kezalam-bomb-radius: Soul Bomb radius 1 around the prisoned tile.
- APX-kezalam-heal-total: 6,000 per 5 ticks in total (not per obelisk).
- APX-kezalam-timer-conflict: Strategies "40 ticks" used; the Moonstone Obelisk page says "30 seconds".
- APX-kezalam-sweep-timing / sweep-damage: the two untelegraphed sweeps land 3 and 6 ticks after the timeout for 9,079
  each; safe tiles = the 3-wide strip beyond each standing obelisk.
- APX-kezalam-aggro-radius: Kezalam picks up players within 4 tiles (or who attack her).
- APX-kezalam-magic-flight: magic auto lands 2 ticks after the cast.
- APX-kezalam-scarab-hardness: the scarab explosion is soft typeless.
- Special spacing: the next auto follows one auto cycle after the last trigger of a special.
- Group play: shards, obelisks and scarabs keep their solo life points; every damaging player gets a personal loot roll;
  one prison per player.
- Divine Protection revives at full life points.
- Um gondola multiloc: varbit 55818 is set to 65 for every player (Soul Searching is not native).

LIMIT (client-visual or protocol gaps) - BOSSES10-VIS pass (27 Sep 2026); roles and evidence in visuals.tsv:
- Wired but INFERRED (pending a live look; one-line remap in visuals.tsv): Kezalam's twelve non-locomotion sequences on her
  skeleton 5194 (magic 36028, melee 36031, scattered 36033, targeted 36032, Graaah 36039, line 36029, prison 36038, scarabs
  36036, siphon 36037, sweeps 36034/36035, death 36030); the Sanctum telegraph squares 8239 (3x3, 2 t), 8281/8283/8286
  (5/7/11, 4 t) and 8261/8263/8266 (hard mode, 3 t); scarab 36040 wind-up, 30697 block, 30699 death; obelisk 35994 death.
- The wiki's 10x10 Graaah square is drawn with the family's 11x11 spot (there is no 10x10); scattered squares whose centre
  lies past the floor edge are drawn from the edge tile (one extra row shown, never one missing).
- CACHE-PROVEN and wired: Divine Protection 50063 (stacks via varp 11774), Recently Resurrected 50064, Resurrection
  Sickness 50065 on the native buff/debuff bars.
- Not bound: the adrenaline bar and obelisk timer bar at the top of the interface (boss HUD 1490 route not derived,
  DECISIONS #5), the prison's blue bar, the scarab charge bars (bars refused by the facade); the magic auto projectile and
  impact, the falling Soul Bomb star (no cache link; the facade's projectile geometry cannot draw an 11-tick vertical fall),
  the obelisk siphon beam, the sweep wave, blast impact flashes (flat quads 8211-8215 have no cache link), shard spawn/break.
  Sounds: the facade refuses sound ids, but every wired sequence carries its own sound table (voice, footsteps, slams).
- The line attack's next action waits 7 ticks (const lineAttackDelayTicks, APX-kezalam-line-delay: the 5 Aug 2024 fix
  "didn't apply an attack delay, resulting in the animation being cut short"), so its 7-tick sequence plays out.
- Defensive counterplay (Barricade, Anticipation, Resonance, Devotion) acts only where the player defensive layer exists.
- The Sanctum of Rebirth Treasure interface is a dialogue (take / bank) over the tag-41 custody; the "signature reward"
  aura and luck tiers are not modelled.
- Vermyx, Brood Mother is not in this pass: a new run starts on the platform above Kezalam's arena.
- Hard mode uses NPC 31100 with the hard-mode profile: the wiki's hard-mode id 31113 has a size-1 cache definition.
