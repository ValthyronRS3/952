# Current RS3 melee ability review — 2026-09-29

Scope: all 18 current melee book rows, plus the five greater/recast variants, in the read-only OpenRS2 2721 / build 950.1 cache. This is the melee subtask of the coordinated all-abilities pass. Source backups and evidence are in `tools/ability-pass/melee/`. No cache, saved player, running server or deployment was changed.

## Sources and reconciliation

The current public RS3 Wiki API revision bodies are preserved in `wiki-current-2026-09-29.json` and individual `.wikitext` files. Search results still contained some launch-era figures, so current revision content takes precedence. The JSON includes page revision IDs and timestamps. Additional glove/status evidence is preserved in `wiki-passives-2026-09-29.json` and `wiki-passage-status-2026-09-29.json`.

Representative current revisions: [Overpower](https://runescape.wiki/w/Overpower?oldid=36974701), [Dismember](https://runescape.wiki/w/Dismember?oldid=37176455), [Punish](https://runescape.wiki/w/Punish?oldid=37188452), [Rend](https://runescape.wiki/w/Rend?oldid=37144861), [Bladed Dive](https://runescape.wiki/w/Bladed_Dive?oldid=37182440), [Dive](https://runescape.wiki/w/Dive?oldid=37125347), [Greater Barge](https://runescape.wiki/w/Greater_Barge?oldid=37144111), [Meteor Strike](https://runescape.wiki/w/Meteor_Strike?oldid=37176425), [Gloves of passage](https://runescape.wiki/w/Gloves_of_passage?oldid=36988602).

The current melee BASE numeric rows already match the current Wiki/cache contract; this subtask made **no changes to Native950AbilityBook.BASE**. Notable reconciliations: Overpower is 520–570% (545% average), not a stale 575% average; Meteor pays 4.5% adrenaline per tick for 50 ticks, not 0.45%; Greater Barge's stated endpoints and table agree with +5–7% per off-target tick (the page also contains contradictory prose); Dismember's tooltip/table agree on 25–35% (another prose sentence says 25–31%).

## Complete inventory

Percentages are ability damage before the common damage potential, critical, prayer, buffs and engine-unit conversion. “Enum” means the named cache ability struct directly identifies its weapon animation map; it does not claim the client was visually or aurally observed. Core damage and shared status/channel logic are also handled by the root agent.

| Current row / variant | Damage and reviewed mechanic | Presentation evidence / limitation |
|---|---|---|
| Barge | 75–95%; movement, bind, 34-tick cooldown; clears bind on successful charge | Typed animation enum10052. Current engine primary hit is immediate; Wiki landing delay remains a shared timing limitation. |
| Adaptive Strike | 120–140% two-handed frontal area, or two dual hits with secondary60–75%; +12% adrenaline | Enum442; cone/weapon reach reviewed. |
| Backhand | 95–105%, stun/bind, level-dependent charges | Enum6692; native two-charge/refusal check passes. Wiki1-tick impact timing is not rescheduled here. |
| Flurry | Eight60–70% hits, dual wield, area, missing-life empowerment, stun/bind | Enum10041; moving channel supported by shared fix. Shared first-hit timing remains as previously implemented. |
| Overpower | 520–570%;60% adrenaline; igneous variant two280–340% hits | Enum6695; Wiki3-tick landing is not introduced by this owner-local pass. |
| Meteor Strike | 220–250% area;60% adrenaline;50 payments of4.5%; basic gain bonus while melee remains equipped | Enum6697; all50 payments and no51st verified through native combat. |
| Dive | Level30 Agility; targeted collision-clipped movement; shared cooldown with Bladed Dive | No current authored animation/effect mapping found. Accepted-cast hook added, currently no-op absent typed cache references. |
| Dismember | Eight25–35% hits every2ticks,4% healing; recast window and Strength cape/spear extensions | Enum10145; initial and later ticks verified, including Chaos and Passage modifiers. |
| Punish | 110–130%, missing-health multiplier; +9% adrenaline | Enum6727; shared execute formula reviewed. |
| Fury | 110–130%, next melee critical chance bonus | Enum6724; Bladed Dive now consumes the ordinary Fury bonus through shared crit helper. |
| Assault | Four130–150% hits, or170–190% empowered;25% adrenaline | Enum6725; real movement keeps channel in range and cancels after leaving range. |
| Hurricane | Two primary damage windows135–165%/155–185%, empowered third75–95%; area and cooldown reductions | Enum10057; common handler reviewed, root owns shared accounting. |
| Berserk | 33-tick self buff,100% adrenaline,4Bloodlust | Struct14707 has no2915 or typed2920/2933/2940 presentation reference; unbound presentation remains explicit. |
| Pulverise | 300–340%; target damage reduced25% for50ticks;50% adrenaline refund on kill | Enum6729; native reduction and expiry checks pass. |
| Chaos Roar | 100–120%; next melee cast75% damage bonus within12ticks; unlock required | Enum12157; native Dismember snapshot and one-time consumption checks pass. |
| Rend | 135–165%;2Bloodlust | Enum9816; now applies actual verified Gloves of Passage passives after successful damage. |
| Bladed Dive | 75–95%; primary+8extras; deferred dual wield/laceration/level requirements; kill reset; movement-only while GCD blocked or ground-targeted | Struct1488 has no animation enum or typed graphic references. Hooks added without guessing IDs. Selected skilling-tool allowances remain outside this implementation. |
| Basic Attack | 110–130%,3tick cadence,+9% adrenaline; common basic path | Existing weapon-authored basic animation path; no separate free hit created. |
| Greater Barge | 75–95% plus up to50–70% from10off-target ticks; threshold empowers next melee channel as DoT | Struct40935/enum10052; off-target interval and unlock resolution reviewed. |
| Greater Fury | 120–140%; next melee attack guaranteed critical | Struct40941/enum6724; actual next Rend critical and one-time consumption verified. |
| Greater Flurry | Same eight-hit channel; successful iterations extend Berserk | Struct40936/enum10041; owner first iteration now requires positive actual damage. Root also gated subsequent iterations. |
| Slaughter | Six80–100% hits every3ticks,6% healing,25% adrenaline | Struct52788/enum10056; recast state and simultaneously ticking bleed behavior verified. |
| Massacre | Initial110–130%, then six100% hits every4ticks,12% healing,25% adrenaline | Struct52789/enum10058; final recast returns to original Dismember cooldown. |

## Changes made

- Bladed Dive prioritizes the selected target before capped secondary selection, keeps up to eight unique extras, and respects a halberd's two-tile reach with laceration boots. Arrival rechecks current requirements and melee loadout. Its actual damage uses the shared modifier/adrenaline paths and consumes applicable critical buffs; cast/impact presentation hooks are in place for future proven mappings.
- Dive treats a valid far, obstructed directional cast as an activation with cooldown, matching the current Wiki; impossible near destinations remain refused. Existing movement/status gates remain enforced.
- New `Native950MeleeAbilityModifiers` implements the cache-verified wearable Gloves of Passage and Enhanced Gloves of Passage IDs40320/40322/52028/52030. Successful Rend arms a10-tick same-target next-melee multiplier1.10 and a17-tick target bleed multiplier1.20. Wrong-target/non-melee attacks do not consume the armed bonus; removing gloves does not erase it; bleed expiry is evaluated on each landed tick, not permanently snapshotted into DoTs. Root connected ability/basic/DoT seams. Exact raw definitions are pinned in `resources/native950/melee-ability-pass-950.properties`.
- Added native regression for melee channels continuing while moving within reach and ending after leaving weapon range (shared walking fix authored by root).

The final integrated change also implements Enchantment of agony's permanent16%/25% upgrade after15 continuously equipped ticks. The UI pass supplies the verified Imbue item route and persistent flag. New/used enhanced glove degradation retains the timer; removing the family resets it; time outside combat counts. Ordinary gloves retain10%/20%. A final review separated the next-attack bonus from common cast modifiers so an area attack does not transfer the marked target's Passage/Agony bonus to nearby NPCs. The real Rend-to-area-attack regression checks both target HP losses while preserving Berserk on each target.

Ability-specific impact delays and unbound Berserk/Dive/Bladed presentation remain explicit limits; this is not a claim of complete audiovisual parity or live-client rendering verification.

## Evidence and tests

- `MeleeCacheProbe.java` / `cache-audit.log`: all current melee and variant structs enumerated,52unique actor sequences and115referenced embedded sound archives. Root's typed presentation pin generator and acceptance separately validate the authored asset graph, model/sequence and actual sound bytes. Sound IDs were never inferred from ability names.
- `Native950MeleeAbilityExpansionTest`: **PASS16tests**, including selected-target priority, passive target/style/expiry/one-use behavior and usable glove variants. Log `unit-tests.log`.
- `Native950MeleeExpansionAcceptance`: **PASS3169checks,157actual combat ticks,950encrypted native packets** with source resources and isolated compiled classes. It verifies native unlock bits, charges/refusal, all recasts, concurrent bleeds/healing, Chaos, Greater Fury, Meteor, Pulverise, Passage and mobile channels. Log `native-acceptance.log`. A preliminary run with stale `AbilityUnlockBindings` rejected the newly added Sanguine struct pin; recompiling the matching shared dependency resolved it before the passing run.
- Java8 isolated compilation passed using `Valthyron952/build/runtime-classpath.txt`. Java25 execution cwd was `Valthyron952`, cache argument `<project>\cache`; classpath order source resources, `tools/ability-pass/melee/classes`, runtime classpath.

During this pass, the user reported a separate melee pursuit oscillation. That confirmed reproduction, fix and dedicated regression are documented in `boss-approach-loop-2026-09-29.md`.
