Current pass (29 September 2026): the pinned retail boss health HUD is now bound with live life points and phase/mode values where supported, with scoped death/reset cleanup. The older blanket HUD/sound framework-refusal statements below are historical. Wired sequences can contain their own sound effects; the current cache audio census found their referenced base archives present, which does not certify audible playback. Boss-specific unresolved UI, animation and mechanic gaps are recorded in protocol-analysis/boss-pass-modern-2026-09-29.md at the workspace root.

# Zamorak, Lord of Chaos (bosses10, module 152): approximations and limits

Sources: `Zamorak, Lord of Chaos` rev 37188711, `The Zamorakian Undercity/Strategies` rev 37163315, `Module:Zamorak LP`
rev 36749778, `Transcript:Zamorak, Lord of Chaos` rev 37087418, `Choking` rev 36476161 and the 950 cache (tactics structs
26/524/3439/3523/3705/3706/3708, HUD struct 46256, instance structs 46270/46271, Beasts 46290). Dossier:
`temp/bosses10/status/zamorak-dossier.md`.

## APPROXIMATED (numbers or placements the wiki does not publish; flagged in attacks.tsv `approx`)
- APX-zamorak-1 auto-attack landing delay 2 ticks (magic/ranged projectile flight not published). BOSSES10-VIS: the
  fireball/spikes leave on the sequence's release frame (its sound frame) and arrive on that tick at every distance.
- APX-zamorak-2 Flames of Zamorak melee maxima 3,000 / 1,500 and a -10 %/tile fall-off (floor 10 %): wiki gives only
  "first hit dealing significantly more damage than the second" and "more damage if players are closer".
- APX-zamorak-3 Decimate: the infobox max_spec 11,000 is assigned to a full charge; charge time 30 ticks; damage
  requirement after the stuns 10,000 per player.
- APX-zamorak-4 Infernal Tomb: 3-tick delay before the drag; wrong-symbol damage 10,000.
- APX-zamorak-5 Adrenaline Cage: 3 hits, radius 1, 1,500 per hit. BOSSES10-VIS: the hits land 5, 6 and 8 ticks after the cast,
  on the three barrage sounds of seq 34905 (client cycles 141/194/235; const:cageBarrage1..3Ticks) - was "2 ticks apart".
- APX-zamorak-6 Rune of Destruction: 24 ticks; red disc within 2 tiles of Zamorak, safe ring 3-6, outside 7+; sludge a
  45-degree arc turning 1/16 per tick, may reverse every 8 ticks; 800-1,000 / 1,000-1,200 damage; 3-tick stun.
- APX-zamorak-7 Chaos traps: 12 random crater tiles plus one on every pad; 1,500 magic; 3-tick stun.
- APX-zamorak-8 Last-stand slam 3,000 melee with the Flames fall-off.
- APX-zamorak-9 wrong phase-7 rune discharge 20,000.
- APX-zamorak-10 auto-attack speed 4 ticks while the grey/red bar is up (wiki: "increased").
- APX-zamorak-11 grey-bar regeneration 0.3 % of its maximum per tick +0.01 % per tick elapsed; above 900 % the growth is
  multiplied by 1 + (enrage-900)/100 ("increasingly harder to deplete").
- APX-zamorak-12 pad charge 5 ticks standing within one tile; Zamorak pauses 5 ticks after a charge.
- APX-zamorak-13 Lifeweaver heals 1,000 every 4 ticks ("every few ticks") once within 3 tiles of Zamorak.
- APX-zamorak-14 Sword of Edicts radius 6; activated with the Sword's "Check" option (the wiki does not say how).
- APX-zamorak-15 Choking -2 % damage dealt / +2 % damage taken per stack in Infernus (per-stack value not published).
- APX-zamorak-16 escaped demons +10 % damage per consecutive hit.
- APX-zamorak-17 phase-7 charge 500 per tick (x enrage scale); rune revive +2,500 LP per disruption.
- APX-zamorak-18 enrage damage scale +10 % per 100 % enrage ("Damage from this attack is scaled with Enrage %").
- APX-zamorak-19 common loot: a section costing more than the points left is re-drawn among affordable sections.
- APX-zamorak-20 (BOSSES10-VIS) projectile heights: fireball/spikes leave 80 and arrive 16 (x16 world units), phase-7 rune
  symbols leave 32 and arrive 80; the cache publishes no launch heights.
- Spawn tiles: pads from the wiki arena map image (+-1 tile); Zamorak's home north of the Sword plinth, the Sword NPC,
  channellers on the pads, the Infernus arrival/portal/witch/demon/symbol tiles, the phase-7 layout in the second Infernus
  pocket, the outside tile 1761,1340 (grave, exit): none are published.
- Access: the Undercity floors and minibosses are not native, so the Zamorak teleport (Conqueror of Chaos) is treated as
  unlocked (DECISIONS policy for gates on non-native content). The dungeon-completion 1.75x points / 0.75x denominator is
  therefore never applied.
- Phase 7: two magic attacks before charging (Strategies; the transcript says three).

## LIMIT (not reproducible faithfully with the current engine/cache evidence)
- Realm Movement extra action button: unbound (as for Solak); the crater rift 124301 and the Infernus east portal 124299
  (both wiki-named routes) move players between the realms.
- Visuals (BOSSES10-VIS, report temp/bosses10/status/v-zamorak-report.md): CACHE-PROVEN tactics sequences 34903/34904/
  34905/34910/34911, the rune symbols 7733-7744, the channeller's 18269/18292 (struct 14938) and the demon death 34828 + 7661
  (Chronozon p2098/p3325, same render) are wired, plus INFERRED roles inside Zamorak's own skeleton 5186 (autos 34896-34901,
  siphon 34895, blasts 34906/34907/34909, release 34912, defeat 34913, stumble 34914, recover 34915) and the FX batch spots
  7686-7747 (live check). Still UNBOUND (no role evidence): the black-flame line, Rune of Destruction markings and sludge, the
  Cage circle/arrows, chaos traps, pad charge/green beam, the Tomb projectile and red crackles, auto impacts on the player,
  the green signature spores, the HEED/last-stand transitions, 34902/34908 and spots 7710/7724/7726/7727/7730-7732. Which
  symbol model is which letter is not in the cache. The Infernus witch 25650 and Lifeweaver/Protector (render 2687, animaya)
  have no compatible attack/block sequence (struct 14938 is legacy-frame: refused). NPCs are sent within 15 tiles only
  (Native950NpcInfo.DEFAULT_VIEW_DISTANCE): a player on a far pad does not see Zamorak's visuals.
- Boss HUD (two bars, struct 46256: name, 300,000 LP, thresholds 84/68/52/36/20, bar colour 16725815): standard NPC hitbar
  only (DECISIONS #5, Native950BossHud is a no-op); grey/red changes are announced in chat with the transcript lines.
- Buff icons (Choking 41787, Inner Chaos 41788, Flames 41806, Shrouded 41807) are not driven by Native950BuffBar.
- Edicts needing the ability layer: Anima Flow, Haste, Guardian's Triumph. Hexes needing shield/heal hooks: Disintegrate,
  Affliction; Flames/Decimate/last-stand pierce through shields; 1,500 % Cage Devotion removal; Adrenaline Cage "halved
  adrenaline gain" debuff.
- Adrenaline Cage drops all prayers (the engine has no overhead-only switch-off).
- Infernus witches use their profile auto-attacks; their Impact/Asphyxiate/Omnipower openers and enrage adrenaline are not
  native NPC behaviour. Lifeweaver/Protector stats do not scale with enrage.
- Rewards: tier-4 luck, chaos die reroll tokens, Marks of War, titles, achievements, the 500-kill pet reskin and
  the collection-log broadcast are not implemented; the pre-fight channellers' Elite Dungeon drop tables are not built.
- Pre-fight channeller drops (ED4 templated tables) are absent.
