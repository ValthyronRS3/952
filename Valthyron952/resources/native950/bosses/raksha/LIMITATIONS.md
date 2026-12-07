Current pass (29 September 2026): the pinned retail boss health HUD is now bound with live life points and phase/mode values where supported, with scoped death/reset cleanup. The older blanket HUD/sound framework-refusal statements below are historical. Wired sequences can contain their own sound effects; the current cache audio census found their referenced base archives present, which does not certify audible playback. Boss-specific unresolved UI, animation and mechanic gaps are recorded in protocol-analysis/boss-pass-modern-2026-09-29.md at the workspace root.

# Raksha, the Shadow Colossus - approximations and limits (bosses10, module 149)

Sources: Raksha, the Shadow Colossus (revid 37182356), /Strategies (37179725), Transcript (35819855), Shadow anima pool
(37144475), Shadow manifestation (37144441), Shadow energy (36659351), Shadow infused power (37027744), Shadow infused
hide (36202162), Inner Power (status) (36201921), Extra action button (37059244), Security gate (37182363).

## APPROXIMATED (numbers or rules the wiki does not publish; self-assigned ids, bosses10 brief)
| id | what | value used | why |
|---|---|---|---|
| APX-raksha-1 | auto-attack hit delay | melee 1 tick, ranged/magic 2 ticks after the swing | wiki gives no telegraph timing |
| APX-raksha-2 | tail sweep / trampling charge | 5,000 soft typeless (x power), 2-tick telegraph, protection prayers disabled for the 3 s stun | "around 5,000"; duration of the prayer disable not stated |
| APX-raksha-3 | shadow bomb | 6,000 magic (x power), lands 3 ticks after the tile is marked, prayers disabled for the 6 s stun | "around 6,000"; flight time not stated |
| APX-raksha-4 | energy wave | 3,000 magic per wave (x power) | "around 3,000" |
| APX-raksha-5 | standing on a pool | 1,500 soft typeless every 2 ticks | "around 1,500"; cadence not stated |
| APX-raksha-6 | colossal stomp rock | 3,000 soft typeless (x power) | damage unpublished ("Decreased Raksha's rockfall damage", Dec 2020) |
| APX-raksha-7 | manifestation frenzy | 5 hits, max 768 each | per-hit damage not stated |
| APX-raksha-8 | bombardment spacing | one bomb every 2 ticks | not stated |
| APX-raksha-10 | energy-wave spacing | one wave every 2 ticks | not stated |
| APX-raksha-11 | rockfall | one rock every 2 ticks per player, the first on the player, others within 3 tiles | spacing and scatter not stated |
| APX-raksha-12 | frenzy trigger | after 4 ordinary manifestation attacks | "If they are able to attack multiple times" |
| APX-raksha-13 | overload shortening | 25 ticks per manifestation hit | amount not stated |
| APX-raksha-14 | armour break | 1 % per stack for 50 ticks | duration not stated |
| APX-raksha-15 | dome durability | 10,000 + 500 per anima % (duo x2) | wiki: "400 or 500" per percentage point |
| APX-raksha-16 | detonation charge | 30 ticks | bar length not stated |
| APX-raksha-17 | break-free distance | 10 tiles from the platform | "moves towards Raksha's platform" |
| APX-raksha-18 | phase-4 lure | Raksha charges when every living player is in the antechamber, or after 50 ticks (anyone still in the oubliette is pulled west of the gate first) | not stated; 20 ticks stranded walkers east of the gate |
| APX-raksha-19 | confinement | the subdued Raksha is returned to his shackles 10 ticks after the kill | not stated |
| APX-raksha-20 | energy-wave start | the first wave follows the siphon sequence 33713 (180 client cycles = 6 ticks), then one every 2 ticks | wiki: "siphons health from the pools and then sends out energy waves"; length unpublished (VISUALS pass) |
| APX-raksha-21 | projectile heights | start 110, end 31 (bombs 0), client units / 4; every flight lands on its damage tick | heights are not published anywhere (VISUALS pass) |
| APX-raksha-22 | shadow anchor | the anchor sequence (2 ticks) plays before the first phase-3 auto when a manifestation is summoned | wiki: "4 auto-attacks + shadow manifestation spawn" gives no order (VISUALS pass) |
| APX-raksha-23 | phase-boundary hold | during the P1→P2 / P2→P3 colossal stomp, life cannot drop below the phase-entry HP (600k / 400k solo); Raksha stays targetable | Strategies: stomp after entering the next phase; flanking during rockfall; next 200k must not melt during the transition |
| APX-raksha-24 | phase-cap enforce | advance() refuses unless current LP is on the wiki floor; BossCombat applies lethal() floors on any breaching hit (survive≥100 LP), not only killing blows | Strategies absolute caps 600k/400k/200k; prevents early phase skips from oversized/mis-scaled hits |
Rules implemented without a published number (code): pool spots = 5 per crane beside the four shadow anima cranes;
energy waves at the oubliette centre (5778,2845); the reward tile in front of the antechamber projector (5746,2837);
the charge follows a straight line to the target's tile (stops at walls); the dome spills two thirds of its fragments
while it is attacked and the rest when it shatters; tail sweep reach = footprint distance <= 3; in phase 4 the tail
sweep is used when the target is within that reach, otherwise a bomb for every player; manifestations are re-summoned
at the start of each phase-3 cycle for players who have none; duo loot goes to every damaging participant.

## LIMIT (engine / client presentation)
- VISUALS pass (27 Sep 2026): every attack, projectile, tile telegraph, phase change, death and the lair scenery now play
  cache ids (fx.properties; grades and evidence per id in presentation.tsv and status/v-raksha-report.md). CACHE-PROVEN:
  the 950 ability guide (Beasts 45051 -> enum 16126). INFERRED ids are wired and listed for a live check
  (`;;nxt boss rakshafx <role>`). UNBOUND: sequences 33704, 33707 (charge run loop), 33717 and the looping mind-flay
  spot 7397 (a looping spot on a player cannot be ended safely through the facade).
- The trampling charge, the walk to the energy-wave centre and the phase-4 charge onto the grate are instant repositions
  (NPC force movement pending ledger, R9); a teleported NPC reaches the players' NPC list a tick later, so the phase-4
  charge sequence is not shown (the trapped roar two ticks later is).
- The boss HUD (dome health replacing the life point bar; the boss overlay is interface 1181, struct 45037) and the
  detonation charge bar above Raksha are the standard hitbar (DECISIONS #5; Native950BossHud is C0, bar() unsupported).
- Buff icons: Inner power (45036) shows on the buff bar with its 30-second countdown (script 10624 + 4252); its stack
  count (script 11077 -> varp 9668) is not declared in the ALLOW_LIST id binding table, so it is not sent. Shadow infused
  power 45034 / hide 45033 / Siphoned energy 45035 are Raksha's own (target panel / HUD), not shown.
- Voice lines and the Keeper's audio are not played (the facade refuses sounds); sequence-embedded sounds play.
- Extra action button not derived: Inner Power activates when the first fragment is absorbed (30 s, +10 % per stack).
- Instance interface not derived (DECISIONS #10): the gate's "Enter" asks solo or duo in a dialogue.
- Freedom/Anticipation interactions with the stun, bind and prayer disable follow the framework defaults only.
- The passage opens by hiding the invisible blocker 118560 while the instance gate plays its open (33744) and close
  (33745) loc sequences; the open-gate model 118559 is not placed.
- Tier-4 luck (1/49 unique roll) is not modelled.
- The Keeper speaks through game messages ("The Keeper: ...").
- The surface door's varbit 48704 is quest 304. It shows Enter at 41 (the door unlocked) and at 100 (the quest complete).
  The Security gate stays shut until the quest is complete.
- Shattered shadow anima are ground items; one taken into the backpack is removed on the next tick and becomes a stack.
