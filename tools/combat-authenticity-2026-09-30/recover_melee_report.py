from pathlib import Path
import json
root=Path('protocol-analysis')
p=root/'combat-authenticity-2026-09-30-melee-necromancy.md'
text='''# Melee and Necromancy authenticity audit - 30 September / 1 October 2026

This report describes the melee/Necromancy subagent's work in the user-authorized eight-hour combat pass (01:34:30-09:34:30 UTC). Scope is current RS3 Wiki mechanics, paired read-only revision950 assets, PvM first with existing PvP routes preserved, and disposable headless actors. The parent owns shared combat math, prayer transactions, deployment and coordinated builds; the other agents own Defence/Prayer and Ranged/Magic/UI. A local write-encoding failure truncated this Markdown during iteration15; this version reconstructs the findings from the retained source snapshots, Java implementation and recorded validation results. The underlying code, cache pins, source JSON and test logs were not affected.

## Validation provenance

| Checkpoint | Full JUnit result | Relevant native result |
|---|---|---|
| 04 | Parent reported 3,422 tests; one critical-mark fixture assertion corrected in next gate | Necromancy255 checks passed |
| 06b | 3,431, zero failures/errors, two skips | Shared channel fixtures were corrected for first impact at +1 tick |
| 07b | 3,444, zero failures/errors, two skips | Melee11,889 and AbilityBar passed; Necromancy fixture/profile setup repaired later |
| 09 | 3,456, zero failures/errors, two skips | Necromancy343, Melee11,892, AbilityBar, MultiHitCritical24, PestQueen69 passed |
| 10b | 3,464 in388 suites, zero failures/errors, two skips | Necromancy385, WeaponSpecial97, Melee11,892 passed |
| 11 | 3,476 in391 suites, zero failures/errors, two skips | New Champion native setup fixed in12 |
| 12 | 3,480 in392 suites, zero failures/errors, two skips | Spikes53 passed; immediate Classic Darkness timer failed and was fixed in13 |
| 13b | 3,486 in393 suites, zero failures/errors, two skips | Initial native bootstrap found a missing count=18 header in the separately owned Havoc manifest. After a resource-only overlay: Abyssal39, Necromancy411, Melee11,901, Ranged/Magic716, Havoc36 passed |
| 14c | 3,491 in394 suites, zero failures/errors, two skips | Necromancy419 including Flanking passed. New Cleave/Healing Blade variant damage/restoration cases passed; overkill fixture queue failed at an unreachable diagonal and was moved to the proven adjacent tile in15 |
| 15 | Sources saved, coordinated gate pending | Blow/AGS, six special cast/serializer checks and corrected overkill fixture pending |

These are checkpoint results, not a claim that every combat feature is complete. Immutable tested jars and detailed logs are in the sibling combat-authenticity-2026-09-30-validation directory. The parent alone runs Gradle and native acceptance gates. Audio and animation checks here are headless dependency/transport checks, not observed client playback.

## Melee ability execution

Audited the real native ability pipeline, not just row presence. Fixed cast multiplier propagation, target-specific secondary critical chance/damage, explicit caster/cast Precise ownership, melee healing through the native heal path, and retained current target damage potential for secondary attacks. The parent removed implicit global Precise state and moved the ordinary30,000LP cap to the admitted target transaction. Owned melee DoTs no longer clamp before target modifiers.

Assault now casts at0 and lands at1/3/5/7; Flurry/Greater Flurry land at1 through8. Cast0 does not damage/heal. The parent owns the shared channel execution and channel bar; owned native fixtures check first/last boundaries and cancellation. Greater Flurry extends Berserk for each admitted attack, including zero damage, based on the current wording 'each attack'; the zero-damage interpretation is explicit inference. Greater Barge's detached first channel tick retains the normal stun/bind behavior. Current status UI uses paired cache routes for Meteor Strike, Greater Fury, Endless Assault and Greater Barge readiness. Chaos Roar's only found client timer route is11ticks while the current mechanic lasts12; it remains an explicitly reported timer discrepancy rather than a knowingly wrong countdown.

Dismember/Slaughter/Massacre lifecycles retain cast damage and their own cadence, healing, Strength cape and masterwork spear adjustments. Their unique active bleed types are exposed for Champion/Heroism and Jaws; Parasite adds one type irrespective of stack count. Current implemented post2026 Ranged/Magic attacks are not counted as true bleeds merely because they hit over time. Exact current source snapshots include melee-channels-wiki.json, melee-iteration05-wiki.json, melee-status-wiki.json and the source index below.

## Necromancy abilities, secondary hits and conjures

The existing26 native rows and their self-casts, resources, dynamic scythe stages, conjures and commands were exercised by encrypted action-bar input. Fixes cover target-specific secondary accuracy, independent critical marks, copied Death Skulls damage/critical identity, per-hit nested prayer ownership, Threads basic-attack snapshots, Bloat overwrite/expiry, Life Transfer delay, and immediate self-cast buff publication. Typed cast/impact/projectile chains are used for book29, with pre-activation visual structs retained for dynamic rows. Secondary impacts use the captured visual identity.

Split Soul redirects only Necromancy Soul Split healing. Other styles retain ordinary healing and do not create redirected damage at full HP. Nested lethal redirects credit the original hit before processing the secondary kill; tests protect exact total attribution. Native hitmarks retain Necromancy style plus the critical flag, rather than substituting an untyped critical style. Death Mark uses a guarded explicit100,000LP execution transaction so the ordinary hit cap cannot erase its authored exception; its mark is consumed before damage, including when a boss survives through mitigation/immunity.

Conjure damage/healing uses a captured personal damage snapshot, with precise perk exclusions rather than blindly reusing the generic ability formula. Ghost restoration reads admitted pre-mitigation damage returned by the shared conjure transaction, including overkill/immunity cases, without invoking admission twice. Ordinary Soul Split excludes Haunted from its healing snapshot; the active Necromancy Split Soul counterpart includes it. The parent corrected global modifier ordering to store the Haunted contribution, apply Vulnerability to base damage, then add Haunted. Conjure visuals remain on the correct actor; no duplicate player command effect is synthesized.

Death Spark and Soul Reave have real equipment-owned counters and cache timer/count UI. Equipment identity, quantity and in-place ID mutations reset relevant state. The necromancy weapon specials Death Grasp, Death Essence and Soul Crush use actual cache item ownership, costs/cooldowns and status routes, through the universal special control. Current helper/loadout code uses the appropriate main/offhand accuracy and armour damage parameters, including non-hand bonus8881; native tests include wrong-style armour penalties, Necromancy/hybrid exceptions and actual equipment variants.

Deathdealer and Deathwarden passives use actual cache set/tier identities. Deathwarden/Darkness dodge is resolved before damage/defensive consumption only for accuracy-eligible attacks; guaranteed/scripted attacks do not acquire a dodge chance. The parent wired early admission and native Dodged marks141/158. The additive Darkness+armour combination is a documented interpretation. First Necromancer/Misalionar/Visage piece counting and raising-amulet conjure damage/duration stacking are sourced and exercised with real equipment; unusable/broken/uncharged armour records are not granted set bonuses merely because they retain an ID.

Life Transfer captures half the base Constitution health and applies its self-hit on the following tick. The one-tick delay remains an inference from current linked media. Only its sourced Barricade/Death Ward path applies, with the parent's verified Hellhound absorption afterward; it does not accidentally consume Resonance or trigger unrelated defensive effects. Native conjure duration hitmark496 transports raw21seconds and displays '+21s' without changing conjure HP or converting seconds into engine health. Intercept and unsourced self-hit exceptions remain unverified.

Classic mode allows Necromancy incantations through the real split incantation panel1221 with the required interface mode. Hidden ability-bar/Powers paths remain refused. Weapon specials retain only the visible Classic energy-meter1430:57 route. Native tests exercise positive and negative paths. See necro-iteration05-wiki.json, necro-specials-wiki.json, necro-armour-wiki.json, conjure-modifiers-wiki.json and life-transfer-effect.json for exact sources/assets.

## Rings, accuracy and critical arithmetic

Champion grants target-specific critical chance only when that target has a true bleed; Heroism's15tick equipment warmup and per-unique-bleed critical damage are observed from real held item state. Champion's chance applies across styles according to the current source. Reaver grants its critical chance and reduces uncapped hit potential before final capping. Two-actor and mixed-primary/secondary tests prevent inherited target bonuses or global perk contamination. Smoke Cloud critical damage is additive to the common multiplier and is resolved for each actual target, not copied from the primary debuff.

The current critical curve was rechecked directly: all four styles reach a50% critical damage bonus at level90; historical Necromancy75% at120 is not carried forward. Exact sources are retained in critical-curve-wiki.json and melee-ring-*.json.

## Armour spikes and Abyssal Parasite/Jaws

The old spike helper multiplied Smithing-derived damage by ten accidentally. The replacement calculates life points, floors after the complete multiplier and converts once to engine HP. Supported IDs: regular47071, alloy47872, abyssal52938, abyssal-alloy52939, primal57389 and primal-abyssal57390. Requirements90/99/90/99/100/100 follow current cache/current infoboxes; an older2024 narrative saying all abyssal spikes need99 is inconsistent. Alloy's10% proc is10times damage; primal's '+1,000%' is11times its1.25base. At Smithing110, primal proc values are1512LP ordinary,2268LP defender,3025LP shield.

Actual usable melee main/offhand or shield, melee body/legs and a usable spike stack are required. Equipped usable stacks take priority; inventory strength ordering is an implementation interpretation. Alloy/primal can react to distant melee attacks; other types require adjacency. Two-tick per-attacker and eight-distinct-attacker burst gates are enforced. Exact burst-window anchoring is not specified by the Wiki. Real NPC attack attempts, including block/dodge, trigger spikes; passive DoT/poison/reflection do not. Dodge triggering is a cross-page inference. Spike kills credit combat experience and attribution. The initial iteration12 exclusion of Soul Split was wrong; current Soul Split37017356 explicitly includes armour spikes, and the parent corrected the reaction transaction in14 without adding generic weapon procs.

Scourge and abyssal-spike stacks apply on actual positive impacts, including true melee bleed ticks. Scourge is checked at impact. IDs52931/52933/52935 are supported; uncharged52936 retains Wield, the class and passive3695 in950 and uses reduced stats. That uncharged-passive interpretation is cache-supported, not separately observed live. Broken52934 and Jaws52929 are refused. Jaws52926/52928 grants2percentage points per unique true bleed once on a damaging primary melee basic ability/attack; Natural Instinct doubles the gain once. Current Basic attacks37159835 explicitly makes modern basic attacks a basic-ability subset.

Parasite has one shared50stack target cap, first hit+3, subsequent3tick cadence,15tick refreshed lifetime, fixed18.74-31.24LP per stack and five hits without refresh. New stacks added on the same tick as scheduled damage are excluded from that tick's hit. A pre-input phase and deduplicated fallback tick protect ordering. Death spreads half the stacks in5x5; dedicated bleed damage does not provoke idle recipients or recursively apply Scourge. HUD presence51063/count51064 appears+4ticks, as sourced.

Multiplayer ownership is explicitly unclear in the current Wiki. The implementation conserves the shared cap, tracks contributions and divides one rolled damage amount proportionally using largest remainders. Equal remainders favor earlier contribution order. This is an implementation inference, not verified retail multiplayer parity. Logout removes only that player's contribution. Source snapshots: parasite-details-wiki.json, parasite-ownership*.json, parasite-boosts-wiki.json, jaws-basic-wiki.json and spike-attempt-wiki.json. Dedicated raw cache pins and native39check acceptance are retained. Nodon harness and explicitly allowed Demon/Dragon Slayer spike boosts remain outstanding. No Parasite-specific animation/sound is guessed.

## Flanking and melee weapon special attacks

Flanking previously tested faced-actor identity, incorrectly rewarding a player standing in front of a different tank. It now uses actor centers and the actual facing vector, with cached native direction for static targets. The exact90degree side boundary is an interpretation of the Wiki's 'side or behind', not a measured retail angle. Encounter-specific static-facing exceptions still depend on each encounter and are not independently verified here.

Soul Strike captures the cast Flanking multiplier, loses both stun and bind when it applies, and excludes that bonus from its secondary area damage even if gear/facing changes before impact. The explicit primary-only footnote in Flanking37184547 takes precedence over an older contradictory AoE example on that page. Native real powered Flanking4, encrypted admission, damage and control tests passed in14. Generic stun suppression now also uses the parent's captured strike multiplier.

| Special | Current damage | Adrenaline | Other implemented behavior |
|---|---|---|---|
| Slice & Dice |180-220%,90-110%,45-55%,45-55%|50%|Matching dual claws; inferred impact offsets0/0/1/1; independent critical hits |
| Draconic Puncture |Two125-155% hits|25%|Hit chance times1.15 |
| Draconic Cleave |275-315%|25%|Single hit |
| Healing Blade |185-215%|50%|50%LP heal;2.5%LP Prayer restoration |
| Draconic Blow |240-280%|20%|Hit chance times1.25; single hit; iteration15 pending gate |
| Armadyl's Judgement |400-480%|50%|Single hit; iteration15 pending gate |

The universal native special control selects the held weapon at activation and rechecks it at consume. Costs include the shared Ring of Vigour rules. Passive/uncharged/corrupt/cosmetic records are explicit negatives. Real base, borrowed, superior, lucky, golden and augmented variants are admitted through cache ownership/name/cost and strict equipment checks. Queued claw casts lose admission if their required offhand changes. Native tests protect selected-special cooldown independence and Classic meter routing.

Healing Blade uses the admitted shared transaction's post-modifier damage before hit cap and overkill. A32,000LP raw hit restores800Prayer despite a30,000LP final cap. No second RNG/critical roll occurs. Existing10LP engine granularity remains. Current sources prove cap/overkill independence but not healing an immune zero-damage hit; restoration requires positive actual damage until that is resolved.

## Six verified melee cast presentation chains - iteration15

Named inherited special branches are independently corroborated by950 SEQ2920 references:

| Role | Body SEQ | Cast SPOT |
|---|---:|---:|
| Slice & Dice |24010|1950|
| Draconic Puncture |1062|252|
| Draconic Cleave |12033|2117|
| Healing Blade |23933|2109|
| Draconic Blow |1060|251|
| Armadyl's Judgement |11989|2113|

The standalone presentation manifest pins367 raw assets:12 body/effect sequences,6 spot models/effects,330 frame references,7 frame bases and12 frame-timed audio archives, plus source items and the typed parameter definition. Reproducible generator: tools/combat-authenticity-2026-09-30/MeleeSpecialPresentationPins.java. Casts use native owner/instance graphic admission; body and effect masks are asserted at the serializer. No extra synthetic SOUND packet duplicates embedded sequence audio.

Cleave height75 and dagger height100 retain the inherited named implementation's offsets. Height provenance is legacy code: the950 typed graph proves effect identity, not a newly observed modern height. Other offsets are zero. Legacy claw impact3527 is not synthesized because its950 sequence proves only a caster effect. Halberd is unresolved: inherited spot282 conflicts with current SEQ1665's340. These checks do not assert audible or rendered client playback. Iteration15 native/build validation is pending.

## Explicit remaining gaps and inference boundaries

- Many other weapon specials, Essence of Finality storage/dispatch and weapon passives remain beyond the currently implemented subset. Rampage/Blackhole/Sweep research is saved, not claimed implemented.
- Retail timing is not established for every secondary hit. Claw relative offsets use current linked media plus inherited behavior; Life Transfer's one-tick self-hit is inferred.
- Chaos Roar's verified client timer route is11ticks versus current12tick mechanic.
- Nodon spike harness and allowed Demon/Dragon Slayer spike modifiers remain missing.
- Parasite multiplayer credit, dodge stacking/attempt behavior, geometric Flanking boundary and certain broad modifier interpretations remain labeled inferences.
- Native headless packets do not establish GUI playback quality or audible sound. Missing/contradictory AV mappings are reported rather than fabricated.
- Current live Wiki and950 descriptions sometimes conflict. Exact fetched revisions and raw cache SHA pins are preserved; current explicit mechanics take precedence, with conflicts called out.

## Retained initial source index

'''
a=json.loads((root/'combat-authenticity-2026-09-30-melee-necromancy-sources.json').read_text(encoding='utf-8-sig'))
for row in a:
 if isinstance(row,dict) and 'title' in row:text+='- ['+row['title']+']('+row.get('url','https://runescape.wiki/w/'+row['title'].replace(' ','_'))+'): revision '+str(row.get('revision','unknown'))+'.\n'
text+='\nLater exact API snapshots and raw cache evidence use the same combat-authenticity-2026-09-30 prefix in this directory. Relevant precise sources include Flanking37184547, Soul Strike37076222, Healing Blade37147730, Draconic Cleave37070907, Draconic Blow37070916, Armadyl\'s Judgement37147733, Saradomin godsword37147808, Soul Split37017356, Abyssal Parasite36958784 and Jaws37159993.\n'
encoded=text.encode('utf-8')
tmp=p.with_suffix('.recovered.tmp');tmp.write_bytes(encoded);tmp.replace(p)
print('Recovered report bytes',len(encoded))
