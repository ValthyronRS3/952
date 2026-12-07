Current pass (29 September 2026): the pinned retail boss health HUD is now bound with live life points and phase/mode values where supported, with scoped death/reset cleanup. The older blanket HUD/sound framework-refusal statements below are historical. Wired sequences can contain their own sound effects; the current cache audio census found their referenced base archives present, which does not certify audible playback. Boss-specific unresolved UI, animation and mechanic gaps are recorded in protocol-analysis/boss-pass-modern-2026-09-29.md at the workspace root.

# Zemouregal & Vorkath (module 151) - approximations and limits

Sources: wiki "Zemouregal & Vorkath" 37182386, "/Strategies" 37180371, "Vorkath" 37182355, "Zemouregal" 37186911, transcript 36762013,
loot pages 37134134-37134136 (read 27 Sep 2026). Every number is an `attacks.tsv` / `loot.tsv` row with its quote.

## APPROXIMATED (numbers the wiki does not publish)
| id | what | value used | why |
|---|---|---|---|
| APX-zv-power | Vorkath damage vs the power meter | linear: auto = 1,224 x power/100; dragonfire = 8,500 (hard 11,000) x power/125 | wiki gives only "damage will increase via the power meter" plus the 25 % / 125 % dragonfire points (~2,500 / 4,500-5,500 with antifire) |
| APX-zv-icebreath | Zonal Ice Breath timing / stun | (re-timed to the animation, APX-zv-visuals) first set marked 3 ticks into the breath under every player and erupting 3 ticks later, the second set marked 2 ticks after the first where the players then stand, slam at tick 12, next action at tick 13; first-set stun 3 ticks | no tick timings or stun length published |
| APX-zv-pools | pool tiles / cadence / landing | 4 tiles per player (one under them, three within 3 tiles), damage every 2 ticks while stopped, active 4 ticks after the spit (APX-zv-visuals), sets persist until a third set replaces the oldest; colours alternate purple / green | "every few ticks", "some pools", "Up to two sets" |
| APX-zv-barrage | Ice Barrage | away 12 ticks (take-off 3 visible, then hidden), 16,000-16,500 magic to every player in the arena 5 ticks into the return, touchdown at 8; shot down: bolt at +1, crash at +5, stun 12 ticks (the fall-and-rise animation) | "over 16,000", "stuns it briefly" |
| APX-zv-zauto | Zemouregal's basic abilities | Necromancy 0-2,000, Soul Sap 0-2,400, Blood Siphon base 0-2,000 (+ siphoned LP; minions drained for 1,800 each) | only "lower than Soul Strike's ~3,600" is published |
| APX-zv-fod | Finger of Death | infobox necromancy maxima 6,500 / 11,000 (the "up to 12,000" quote is noted as conflicting) | two numbers on the wiki |
| APX-zv-bonespikes | Bone Spikes | normal 3,000 / hard 7,500 soft typeless (the Zemouregal section and the Spikes tab quote different maxima), telegraph 4 ticks, stun 3 ticks, 7x7 | conflicting maxima; no stun length |
| APX-zv-healer | ghost healer cadence | 1,000 LP every 5 ticks | "every few ticks" |
| APX-zv-empowerment | Empowerment decay interval | -5 stacks every 10 ticks while Vorkath is absent (phase 4 or away) | "decreases ... in intervals of 5%" |
| APX-zv-minions | minion interval | one combat + one support every 60 ticks (combat only after Vorkath leaves); one set guaranteed at every Ice Barrage | "at set intervals during each phase" |
| APX-zv-rotation | phases 1-2 rotations; Zemouregal filler | Vorkath: 4 autos, Zonal Ice Breath (phase 2 adds 2 autos + Pools); phase 3 "Auto-attacks" runs = 2; Zemouregal alternates Necromancy / Soul Sap, Finger of Death every 6th basic from phase 3, phase-4 cycle of specials | only phase 3 is published |
| APX-zv-story | story damage | bosses 22 % of normal (1,400 / 6,500 necromancy maxima); siege actors 29.85 % of normal (600 / 2,010) and half the life points | story boss damage maxima blank on the infobox |
| APX-zv-horde | siege horde | one undead from every still-active site every 10 ticks, at most 12 alive, marching (routed) to the west or north wall and leaving there; they fight back when struck | "spawn from active sites to attack the fort", "no danger of the fort falling" |
| APX-zv-hard | hard Zemouregal damage | 169 % of normal (6,500 -> 11,000) for his non-infobox abilities | "the mechanics stay the same" + infobox maxima |
| APX-zv-rounding | transition pause | 7 ticks for "~4 seconds" | rounding |
| APX-zv-visuals | action timings re-timed to the cache animations | auto hit at 2 (ice cast sound at cycle 58); Zonal Ice Breath 13 ticks, slam 12 (landing thump at cycle 353); dragonfire exhale 4 (cycle 113), 10-tick action; pools spat at 3 and landing at 4, 9-tick action; the turn on Zemouregal hits at 2 (exhale at cycle 73), 9-tick action; take-off 3; barrage cast 5 (cycle 127-146) and touchdown 8 (cycle 230); shot-down bolt 1 (cycle 36), crash 5, get-up 12; flee 8 | the wiki publishes no tick timings; the animaya clips (skeleton 5241) and their sound tables do, and 15 Jan 2024 "tweaked the timing of Vorkath's hovering breath attack so that the animation lines up with the damage hit" |
| - | places of power tiles, boss homes, arena rectangle, minion spawn tiles, Sofia's post | read off the wiki arena map at ~5 px/tile and checked free in the copied map | no coordinates published |
| - | 128510/128511/128512 -> N/NW/W | assumed in id order | the three cache locs are identical |
| - | group scaling on join | keep-percent rescale when more players stand in the arena | "gain health to compensate" |
| - | grave | Town Hall beside the statue (infobox grave field blank) | safety: never inside the instance |
| - | story mode KC | none recorded (nexus counts "normal and hard modes combined") | not stated |

## LIMIT (engine/client presentation or systems that are not native)
- Presentation (bosses10 visuals pass, see presentation.tsv notes and the v-vorkath report): every Vorkath and Zemouregal attack
  animation, Zemouregal's cast/impact/projectile effects, the ice spikes, bone spikes and pools ground effects, the Ice Barrage
  flight (take-off, hidden away, return / shot down) and the phase-4 take-off are wired as INFERRED ids (skeleton-proven, roles by
  clip motion, sound tables and allocation) awaiting the user's live check (;;nxt boss zvvis <role>, ;;npcanim <seq> Vorkath).
  Still UNBOUND: Vorkath's auto projectile / dragonfire orb / ice rings / slam shockwave / barrage impact (spots 8085-8091, 8099,
  8100, 8104-8109, 8113, 8114 - previewable with ;;nxt boss zvvis spot <id>), the bone spikes grey telegraph, Zemouregal's
  residual souls orbit (8069-8073, persistent orbit not faithful with one-shot spots), Touch of Death 35664 (no such server
  attack), 35670 (Zemouregal param 9202, typed ANIMATION but on the necromancy effect rig 5234 that no spot plays), the ballista
  bolt (the ballista stands on plane 3), the ghost/phantom/shielder minions' animations and the skeleton/zombie attack swings
  (seven candidate 60-90 cycle swings per rig, roles unproven), Vorkath's 35694 / 35697 / 35810-35816 (hit reaction, breath
  variant, the collapse/get-up clips added with the 11 Dec 2023 "shot down if the ballista fires just as Vorkath starts flying"
  change, which the server does not model). Zemouregal's transcript lines are overhead text, chatbox lines and voiced (citadel; DIE!, Bone Spikes and "If using Necromancy" lines are occasional - chance and spacing APX-zv-lines in attacks.tsv; the 16 "Unsorted quotes" have no trigger on the wiki and are not said; the siege lines have no siege Zemouregal to carry the overhead).
- Extra action button (interface slot 1477:583, struct 40143) is not derived: the ballista is ordered through Guard captain Sofía
  ("Fire the ballista!"), who stands by the gate during the battle and moves to Zemouregal's death tile afterwards.
- (superseded, BOSSAUTH citadel 4 Oct 2026) The boss HUD 49042 carries Vorkath's linked bar (struct 49043 via param 8990,
  varps 11535/11536) and the "Power: n%" counter (varps 10947/10948); Zemouregal's Empowerment is the debuff 49071 (stacks in varp
  11534); his voices and "Battle of Forinthry" (1584) play. NPC params 9012/9013 (sound refs 54674/54675) stay unbound.
- (superseded, citadel) The statue's Inspect opens the instance window 1591 on struct 47892 (Hard box: 47893; "Story mode" row).
- The Raptor's help in story mode and the Fort Guards (visuals and their shots at the horde) are not modelled; the places of power,
  giants, guards and the horde are.
- Pools use the typeless hitsplat (the wiki calls it poison damage).
- Defensive abilities are not native (Freedom vs the stuns, Devotion/Barricade vs the barrage, Resonance/Divert vs Death Skulls).
- Luck (applied when a casket is opened) is not applied; slayer task credit for Vorkath is not granted; achievements not native.
- Ice Barrage / Zonal Ice damage to familiars is not modelled.
