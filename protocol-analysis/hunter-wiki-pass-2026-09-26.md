# Hunter - comprehensive RS3 wiki review (26 Sep 2026)

Sources (fetched 26 Sep 2026, `temp/hunter/wiki/`): the Hunter page (techniques, Multiple traps, Useful items, Update
history), every creature page, and the wiki's structured recipe data (Bucket `recipe`, 287 Hunter rows). Backup:
`backups/hunter-20260926/`.

## 1. Data that matches the wiki

- Every native creature row matches the wiki's level and XP: the six bird-snare birds (incl. the Feb 2026 Early-Game
  Rebalance values), ferret 115.2, gecko/raccoon/monkey 100, cobalt/viridian/azure/crimson/crystal skillchompas
  121/176/199/309/410, chinchompa 198.4, carnivorous 230.5, pawya 400, grenwall 726, the five deadfall kebbits,
  green/orange/red/black salamander 76/204/224/517, penguin net 250, spotted/dark/dashing kebbit falconry 42/99/156.
- Butterflies (ruby harvest 24, sapphire glacialis 34, snowy knight 44, black warlock 54) and all twelve implings
  (overworld XP) match.
- Trap allowance by level (2 / 3 at 30 / 4 at 60 / 5 at 80, one deadfall) matches the Multiple traps table.

## 2. Fixed / added

| Change | Source |
|---|---|
| The trap allowance is now shared across snares, box traps and net traps (was counted per trap kind); deadfall stays single | Hunter "Multiple traps" |
| Ring of Vitur +5% success | Ring of Vitur |
| Desert/jungle/arctic trapper outfit (full, mixable) +5% success | Desert trapper outfit |
| Volcanic trapper outfit +7% success, 10% double loot with XP for the extra catch, one extra trap (not deadfall) | Volcanic trapper outfit |
| Hunter's outfit 1% XP per piece + 1% set (6%); trapper pieces count for their slot; enhanced yaktwee stick +2% | Hunter's outfit; Enhanced yaktwee stick |

Boosts apply to traps, falconry, butterfly/impling netting and barehanded catching (`Native950HunterBoosts`). The
wiki publishes no catch formula, so the port's declared 910-shaped capture chance is kept and success bonuses are
added as percentage points.

## 3. Hunting techniques - status against the wiki

| Technique | Status |
|---|---|
| Bird snaring, box trapping, deadfall, net trapping, falconry | implemented |
| Butterfly netting (incl. barehanded), implings (12) | implemented |
| Tracking (common/polar kebbit, feldip weasel, desert devil, razor-backed kebbit) | missing - needs noose wand, burrow/trail system |
| Pitfall trapping (spined larupia, horned graahk, sabre-toothed kyatt) | missing - needs pit building and teasing |
| Rabbit snaring (white rabbit 27/144) | missing (and reworked by the Mar 2026 Havenhythe update) |
| Magic boxes (imps 71/450) | missing |
| Charming moths / soporith moths, kami, scarab catching, charm sprites, marasamaw plants, tortles, Big Game Hunter, jadinkos, whirligigs | missing - area/minigame systems (Het's Oasis, Waiko, Anachronia, Herblore Habitat) not native |
| Pirate, zombie, divine, crystal, ghost implings | missing - NPCs exist in cache, no loot tables/jars wired |
| Havenhythe content (black chinchompas, spirit moths, birdhouses, clockwork box traps, jackalope, volatile chinchompa, polar kebbit box trap, plover bird, yellow salamander) | not in this 950 cache (NPC names absent) |
| Penguin box trap (56/150) and deadfall (51/210) | not added - needs a penguin caught-box morph and era confirmation |

## 4. Verification

- `Native950HunterTrapsAcceptance`: PASS incl. a shared-allowance check (two snares at level 1 refuse a box trap) and
  a new boosts stage.
- JUnit green; 21 related acceptance programs: 20 pass, the 1 failure (FamiliarCombat) is a known baseline failure.

## 5. Not modelled among the boosts

Hunter gear/witchdoctor camouflage (no published values), catalyst fragments (trap reset), volcanic 30% instant
deploy and impling double loot, Tellervo's net/lantern, urns, Wise, Puro-Puro's lower impling XP (Puro-Puro not
native), the "owned/worn once" inheritance history.
