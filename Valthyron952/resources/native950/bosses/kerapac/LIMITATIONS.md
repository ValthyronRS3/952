# Kerapac, the bound - implementation notes and fidelity limits (BOSSES10, 27 Sep 2026)

Sources: "Kerapac, the bound" 37182367, "/Strategies" 37174287, Transcript 35936097, Transcript:Nodon Front 36867275, Echo of
Kerapac 37142857, Time thread tear 37143941, Player clone 37143925, Kerapac's Fury 36255476, Colosseum gateway 37182366, Extra
action button 37059244, Kerry 36595323, Kerapac's mask piece 36537389. Dossier: `temp/bosses10/status/kerapac-dossier.md`.

## Built
Colosseum gateway (120046 @1664,1307: Enter -> Normal/Hard chooser, Join instance, Rejoin last instance), the 128x64 colosseum
instance (structs 45397/45398, 1-3 players), Exit gate 120047, grave outside the gateway; the drain start and tank; the phase 1-3
rotation (3 autos, Shatter, 3 autos, Jumping Slam, 3 autos, Lightning Strike, 4 autos); Shatter (stun/bind 3 ticks once, one rift
behind each player, five 100 %-accurate pulses along the rift-to-Kerapac line, dodge by standing under his centre); Jumping Slam
(three dives, 7x7 melee + stun/bind 5 ticks, roots after slams 1-2 with intensifying 1,500 strikes and 50 % damage taken, up to 45
s, Devotion stripped with his line, anti-stun knocked off); Lightning Strike (1/2/3 walls by phase, 2,000-4,000 soft typeless per
tick); time-thread echoes replaying earlier phases' Shatter and slams; phase transitions at 50,000 (invulnerable, heal to
200,000/450,000); Warp Time (server-side snapshot/restore/early recall/cooldown); normal phase 4 (75,000 LP, Fury 25 +10 per auto,
max 200, +1 % damage and -0.25 % prayer per stack); hard mode (450,000 LP, persistent 15,000 LP tears with Close and the 500 soft
typeless pulse, personal slam echoes for non-target players, phase 4 at 200,000 on the east edge with three 100,000 LP echoes,
per-viewer player clones with Enter time thread / life-point swap / sync, the Fury stacking rules); the kill (manual end line),
three loot piles (solo/duo/trio allocation), unique/staff/common/tertiary/charm/pet rolls, KC (normal and hard), collection log,
Kerry unlock, re-armed colosseum.

## APPROXIMATED (unpublished numbers; `attacks.tsv` rows carry APX ids)
- APX-kerapac-auto-flight: auto-attack lands 2 ticks after launch (Kerapac and echoes).
- APX-kerapac-shatter: start-up magic hit uses the infobox magic max 1,368; slam 3 ticks after the shout; the rift is placed 3
  tiles behind the player (nearest free tile).
- APX-kerapac-rift: the five energy pulses are 0-1,368 magic, 2 ticks apart, hitting players within 1 tile of the rift-Kerapac line.
- APX-kerapac-slam: slam damage 0-1,339 (infobox melee max; the 26 Jul 2021 increase has no number); the dive lands 4 ticks after
  launch on the target's launch tile.
- APX-kerapac-root: root strikes every 2 ticks at radius 1, +10 % per strike.
- APX-kerapac-lightning: a 2-tile band entering from a random side and crossing 1 tile per tick after a 4-tick channel.
- APX-kerapac-transition: the Wiki gives only "a few seconds". Transitions now wait for the pinned sequence
  duration (12 ticks for phases 2/3, 8 for normal phase 4, 16 for hard phase 4), with the former five-tick
  approximation as a minimum. This prevents auto-attacks cutting the clips; retail tick parity still needs a live comparison.
  Hard phase 4's east-edge teleport also requires one publication tick before the first cast, so that cast's animation
  reaches the client on NPC re-add instead of being discarded by the teleport quarantine.
- APX-kerapac-tear-cadence: the hard-mode tear pulse every 5 ticks ("every few ticks"), 0-500.
- APX-kerapac-unsynced: echoes take 10 % from a player who has not entered a clone ("massively reduced").
- APX-kerapac-clone-shot: clones hit their echo for 0-200 every 4 ticks ("incredibly weak").
- APX-kerapac-drain: the drain is the landing-zone centre (350,159), trigger radius 3.
- APX-kerapac-entrance: the first attack comes 12 ticks after he lands (the INFERRED entrance sequence 34186 is 360 frames;
  "Use a vulnerability bomb on Kerapac after the animation ends").
- APX-kerapac-rearm: the colosseum re-arms 20 ticks after a kill (or when everyone has gone).
- Arrival tile 365,159 (beside the Exit gate); hard phase-4 east edge 362,158; echo tiles N 350,173 / W 337,159 / S 350,145 and
  clone rows; personal echoes use Kerapac's slam cadence; a clone killed makes its echo attack everyone after one more auto.
- Player-clone profile: speed 4, attack/defence level 1, armour 0 (wiki blank); tear affinities 55 (cache).
- Chaos die reroll token drop id 53278 (the quest variant of 53278/53279/53442).

## LIMIT (not built or client-only)
- Visuals (BOSSES10 visuals pass, `temp/bosses10/status/v-kerapac-report.md`): wired = Kerapac/echo sequences (Shatter 34198,
  Jumping Slam 34193, Lightning Strike 34197, hard Overcharge 34201 + spot 7497 are CACHE-PROVEN from the Beasts ability guide;
  auto 34192, entrance 34186, death 34189, transitions 34199/34200 and rooted strikes 34190 are INFERRED on Kerapac's skeleton
  5007), the slam impact tile graphic 7487 and the lightning-wall bolts 7500 (INFERRED). Still not shown:
  - projectiles: Kerapac's auto-attack, the Shatter's charge and green draw-back, the hard phase-4 echoes' shots - no cache
    param names a projectile for Kerapac and the release's effect block (7486-7501) cannot be told apart from the Fractured
    Staff of Armadyl / Greater Concentrated Blast effects of the same update (UNBOUND; candidates in the report);
  - the dive is a server teleport, so the client drops Kerapac at the launch spot and re-adds him standing on the landing
    (NPC force movement is behind the verified-flag gate, pending ledger);
  - the current-cache HUD 45409 is now bound with live LP, mode and phase. Kerapac's Fury buff icon and Warp Time button
    remain unbound; the server-side Warp Time method has no in-game activation route. BOSSAUTH fronts: every spoken line now
    plays its in-game voice take (18 SOUND rows, evidence c: the wiki File pages' Voice license ids + Transcript:Nodon Front),
    the colosseum streams "The Cursed Warrior" (archive 78574, Region music row for map square 1282), chat lines carry the
    transcript colours, and an armed Warp Time shows its own buff entry (struct 45399). The wired sequences carry their own
    sound effects. The older blanket HUD/sound framework refusal no longer applies;
  - player clones show the flat cache model 121926 with no animation; the golden echo tint is not bound (tints pending ledger);
    the tear keeps its own idle (render 2986) with no open/close effect.
- Warp Time: the extra action button wire is not derived; the mechanic is server-side (`Native950BKerapacEncounter.warpTime`) and
  exercised by the acceptance, but players have no in-game trigger yet. Ability-cooldown snapshot/restore is not implemented.
- Instance interface 1591 is unbound (DECISIONS #10 fallback: a Normal/Hard chooser dialogue); no cutscene on first entry; Enter
  (Non combat) / Colosseum excavation site not built.
- Player clones render with the cache model, not the player's appearance; Kerapac's Fury buff icon on the target panel is absent.
- Perfect-tick Surge/Escape/Dive cooldown resets, pontifex shadow ring stun immunity, Elder Troves (Azzanadra's Quest, ring tiers,
  hourly cap), tradeable anima after the ring upgrade, drop announcement colours, achievements, the Kerry time-clone reskin at 1,000
  hard-mode kills and Reaper-portal routing are not native.
