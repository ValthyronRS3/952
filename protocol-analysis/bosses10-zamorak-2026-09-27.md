# Zamorak, Lord of Chaos - bosses10 report (agent `zamorak`, module 152, key `zamorak`)

Branch `q/zamorak` (worktree `temp/bosses10/wt/zamorak`), commits 93bbf15, fc2b7e2, 3c99248 (+ this report's commit).
Dossier: `status/zamorak-dossier.md`. Data limits: `resources/native950/bosses/zamorak/LIMITATIONS.md`.

## 1. What was built (wiki citations)

Sources: `Zamorak, Lord of Chaos` rev 37188711; `The Zamorakian Undercity/Strategies` rev 37163315 (Zamorak section);
`Module:Zamorak LP` rev 36749778; `Module:Rune pads calculator` rev 36010899; `Transcript:Zamorak, Lord of Chaos` rev
37087418; `Chaos witch channeler` 37141364; `Chaos Demon` 37141366; `Rune (The Zamorakian Undercity)` 37141371; `Lifeweaver`
37141368; `Protector` 37141370; `Choking` 36476161; `Flames of Zamorak (status)` 36991191; `Shrouded in flames` 36991192;
`Inner Chaos` 36201920; `Jewels of Zamorak` 36539170; `World Guardian's treasure` 37173095; `Treasure chest (Elite
Dungeons)` 37060095; `Story mode` 37069238; Bucket `dropsline`/`infobox_item`/`coordinates`; cache tactics structs.

- **Access**: the Zamorakian Undercity entrance 124285 (Senntisten, 1762,1343; "Enter") and the ED4 treasure chest multiloc
  124307 (124308 / upgraded 124309 via varbit 44067) at 1764,1337: Search ("Collect boss loot"), Toggle auto-collect,
  Teleport (the Zamorak encounter menu - "Zamorak can be immediately accessed through the teleport option"), Bank when
  upgraded. Menu: Normal mode, Hard mode (enrage: last used, or typed 0..max via the native text input), Story mode, Join
  another player's encounter, Rejoin. Enrage ceiling 4,000 %, +100 % per kill at the best above 4,000 %, cap 60,000 %; solo
  and group best tracked separately (wiki intro and 18 Jul 2022 notes).
- **Instance**: free (DECISIONS #9), up to 5 players (struct 46270 p3387), one copy of source chunks 184..199 x 194..223
  (the crater regions of structs 46270/46271 plus the two Infernus pockets south of it). Late joiners are refused once the
  fight started ("If the boss fight has already started, you will not be able to teleport into the arena"). A world
  tear-down rebuilds the same mode/enrage.
- **Pre-fight**: six level-143 channellers (29295) on the six pads, 7,500 LP +7,500 per extra player (also when a player
  joins before the start); Zamorak waits as NPC 23164 and engages (23762) when the last one dies with "You made it. But this
  is as far as you go."
- **Pools** (Module:Zamorak LP, verbatim formulas): phase one floor(team x min(300000+750e, 1600000)); phases at 84/68/52/36/
  20 % (cache HUD struct 46256 agrees); grey/red bar floor(team x (75000+min(e,750) x 100)); witch 33000+13.2e; demon
  min(15000+37.5e, 70000); phase 7 floor(1000 x team x (100+(min(e,1000)-100)/6)); story 150,000.
- **Two bars**: grey bar absorbs hits (splat shown, health unchanged), regenerates every tick with growing strength (harder
  from 900 %), 32,500 cap per hit; a charged rune turns it red (no regeneration); red depleted -> green (actual health) to
  the phase threshold; reaching the threshold and being hit again -> "HEED MY CALL!" + both transcript messages, grey bar,
  a level-147 channeler (25650) in Infernus. Pads refuse while she lives ("Zamorak's connection is currently too strong to
  the runes. You'll need to find a way to break the connection.").
- **Pads, hexes, edicts** (Strategies pad table, calculator stacks j-i+1): standing on a pad charges it; "As you restore the
  Edict, Zamorak draws the remaining power from the rune, draining it and enrages."; everyone's adrenaline filled; the 2nd-6th
  rune voice lines; Zamorak pauses. Implemented hexes: Twinshot (10 %/stack second hit), Smite (execute under 5 %/stack),
  Coven (Lifeweaver 1,000 heals, Protector -25 %), Chaos Traps (magic + stun, on every pad and around the crater each
  activation). Implemented edicts: Inner Chaos (+5 % dealt/taken within 13x13 of a hexed rune once H is active), Sword of
  Edicts (Check on the Sword: -5 % dealt/taken nearby, trap immunity, 30 s / 60 s cooldown), Balance of Power (+6 %/stack
  below 60 % LP).
- **Rotation and timing**: the five specials in the wiki's cyclic order with the per-phase availability table; red bar: first
  special after 5 autos (phase 1) or 5 minus the autos since the last special at the green->grey change (phases 2-6), then 10
  autos; green bar: 1 auto, then 5; no specials on the grey bar; auto speed 5 (4 while the grey/red bar is up). Auto-attacks
  alternate magic/ranged (1,819 max, 6,371 accuracy) on every player within 15 tiles; Zamorak never targets Infernus.
- **Specials**: Flames of Zamorak (seq 34910; two melee hits with distance fall-off; black-flame line; Shrouded in flames
  -1 %/flame; pick-up -> eruption 500/stack after 10 s, instantly on entering Infernus); Infernal Tomb (seq 34904; rune
  symbol spot on each player, drag to Infernus, one Chaos Demon per player walking to the portal at shuffle/walk/run speed by
  enrage, escaping demons double LP and fixate, matching symbol to escape, wrong symbol hits the group, all-at-once at 500 %+
  in groups, portal refused while marked, Decimate charges at the same time); Adrenaline Cage (seq 34905; prayers dropped
  3 s, barrage split among players in the circle or typeless + 10 % adrenaline drain to all, extra auto on the red bar);
  Decimate (seq 34911; stun-immunity lifted while charging, one stun per player then a damage requirement, a stun past half
  releases it, damage by charge); Rune of Destruction (seq 34903; red disc/outside damage, rotating reversible sludge
  stunning after two hits, no pads or Infernus meanwhile).
- **Infernus**: the crater rift 124301 (Enter / Escape) and the east Infernus portal 124299 (Enter / Escape); Choking +1 per
  entry (max 20), damage every 5 ticks 300 + 45/stack up to 110 %, dealt/taken modifiers per stack.
- **Phase 7** (hard mode 100 %+): "You think you've won? ...", everyone dragged to the second Infernus pocket, pool from the
  Module, six runes (29231; 12,500 solo / 25,000 group, symbol spot loops), a fixated Chaos Demon ("A Chaos Demon is fixated
  on you. Watch out!"), two magic attacks, "Zamorak begins to conjure a world ending attack." with the charge capped at
  100,000; runes to disrupt = team size (solo 2) shown on Zamorak with their symbols; right order (either E) interrupts the
  charge 10 ticks (5 at 1,600 %+), "Zamorak's connection is weakened!", wrong rune discharges on everyone; runes revive with
  more LP (cap 30,000 at 3,500 %+); "You sever Zamorak's connection completely! Strike now!" opens a 20 s window: after 5 s
  a slam, the charge as hard typeless, four 25-50 % soft blasts rolled against magic defence; then a second demon, a slam
  and a blast; charge kept at 1,000 %+.
- **End**: "NO GIELINOR WILL BURN! CHAOS WILL RAIN!" (wiki sic), everyone back in the crater, World Guardian's treasure 124310
  by the Sword (Search = collect, Bank). Wiki messages: enrage progression, Completion Time, "You have killed N Zamorak,
  Lord of Chaos in solo/group mode." plus the framework KC (Beasts 46290).
- **Rewards** (per damaging player, personal): points by enrage band (story 5 ... 2,000 %+ 140) spent 1/13 per section at the
  wiki costs and quantities (non-stackable stacks noted); signature chance by band with bad luck mitigation (rule
  calibrated to reproduce all 12 published averages exactly); unique split per band (bow 12.5-22.5 %, codex 35-25 %, havoc
  9 % each, Chaos Roar 16.5 %), bow pieces in wiki order; Jewels of Zamorak 1/300 solo, 1/500 group, threshold 100, not in
  story mode (pet Zammo the Rak via pets.properties, unlocked by Inspect); Zamorak's Edict runes 1/500. Loot waits in the
  reward container (World Guardian's treasure inside, "Collect boss loot" outside).
- **Story mode**: 150,000 LP, adds and Zamorak deal 10 %, safe deaths, 5 points, 1/500 signature, no pet, no phase 7.

## 2. Identity and ids (cache-verified, pinned: 83 pins)

NPCs 23762 (kill id), 23164, 29295, 25650, 25086, 29229, 29230, 29231, 23965, pet NPC 29324; objects 124285, 124307/124308/
124309, 124301, 124310, 124299; seqs 34903/34904/34905/34910/34911; spots 7733-7744; structs 46290/46270/46271/46256/46288/
46257/26/524/3439/3523/3705/3706/3708; enum 11982; varbit 44067; items: 13 common-loot ids + 7 noted forms, 53388, 53444,
53375, 53378, 53381, 53384, 53332, 53334, 53336, 53454, 63081, 53452, 53453. Size-1 copy 31010 is not a kill id.
Profiles (profiles.tsv): 8 rows, one cache disagreement acknowledged (25650 p3=3031 vs wiki magic accuracy 6,988).

## 3. APPROXIMATED and LIMIT rows

Full list with reasons: `resources/native950/bosses/zamorak/LIMITATIONS.md` (APX-zamorak-1..19 + spawn tiles + the access
gate; LIMIT: extra action button, visuals without cache evidence, two-bar HUD, buff icons, ability-layer edicts
(Anima Flow, Haste, Guardian's Triumph), Disintegrate/Affliction/shield piercing, overhead-only prayer drop, witch abilities,
luck/reroll/titles/achievements/Marks of War/pet reskin, pre-fight channeller drop tables). attacks.tsv: 123 rows, every
row with page/section/revid/quote; APPROXIMATED rows carry APX-zamorak-N.

## 4. Shared-file insertions

Only the one allowed row: `Native950BossModuleTable.java` `{152,"zamorak","Native950BZamorak",128}` (CRLF kept). No other
shared file touched.

## 5. Tests and results

- `q_compile_full zamorak`: OK.
- JUnit gate (`gate.sh junit`, full classes): OK (3010 tests) = baseline 3002 + Native950BZamorakTest (8: Module LP formulas,
  rotation table and timing, calculator stacks and Choking, reward bands, bad-luck averages vs the wiki table, common loot
  spend and 1/13 frequency, unique split frequencies, enrage scale).
- Acceptance `Native950BZamorakAcceptance`: PASS (222 checks with the drop-heavy seed 424242; 219 with the default seed;
  3 default-seed runs + seeds 7 and 424242 all PASS). Scenarios: identity/pins; normal mode entrance -> channellers ->
  six phases (grey absorb and regeneration, pads, red, green thresholds, HEED, witch, pad refusal, rift, Choking, portal)
  -> kill -> KC/messages/loot -> treasure collect; hard mode 100 % (native enrage text input, pools, Flames + Shrouded +
  pick-up + eruption, Tomb + symbol escape + portal refusal + demon, Decimate stun release, Rune of Destruction blocks,
  Cage, hex stacks, Coven, traps, Sword edict, phase 7 runes in order + revive + sever + kill, enrage progression);
  story mode; duo (pools x2, both credited and looted, group message); escape + rejoin keeps the encounter; outside chest.
- Framework acceptances with the branch: BossSeam, BossData, BossRoster, BossRewards, BossWorld all PASS.
- Negative control: on master the acceptance cannot run (class absent - it needs the module classes): FAIL.
- `q_check_eol zamorak`: 0 rewritten files.

## 6. What still differs from the wiki

Visual telegraphs other than the rune symbols and the five special animations (no cache evidence), the extra action button,
the two-bar HUD, the ability-layer edicts and shield-related hexes, witch abilities, luck/reroll/titles/achievements, the
chaos pet reskin, story-mode drop reductions beyond points/signature, and every unpublished number (APPROXIMATED list).
The Undercity dungeon itself is not native, so Freedom Mode is always on and the dungeon-clear bonuses never apply.

## 7. How to reach the boss in game

`;;nxt boss zamorak tp` (dev tile 1761,1340 beside the chest and the entrance in the Senntisten pocket; the pulley 120470
there leads out). Click the entrance "Enter" or the chest "Teleport" -> choose a mode. In the fight: walk onto pads to charge
runes, use the north rift (Enter) to reach Infernus and the east portal there to return; "Check" the Sword of Edicts once
the V rune is charged; Search the World Guardian's treasure after the kill.

## 8. Needs a LIVE check (user's client)

- The 16 x 30-chunk instance palette renders correctly in the crater and both Infernus pockets (teleports ~100 tiles south).
- The rune-symbol spotanims (7733-7744) on players, tiles, Zamorak and phase-7 runes; the five special animations on the
  animaya model.
- The native enrage text input box (reused Telos route 1418/1469) and the menu flow; entrance approach from its west side.
- NPC view distance in the 70-tile crater (channellers on far pads appear only nearby - R4).
- Balance feel of the APPROXIMATED numbers (special damage, grey regeneration, pad charge time, phase-7 charge rate).
