# Friend combat and abilities review - 26 September 2026

## Recommendation

**Keep the current server architecture and selectively adapt the friend's useful features.** His fork has meaningful advantages in presentation, ordinary projectile timing, extra utility abilities and diagnostics. The source does not establish that replacing the current combat implementation as a whole would improve this project. It also contains different damage formulas, cancellation behavior, death rules, progression and persistence contracts.

Both implementations target revision 950.1. The supplied README says its base was updated from the main project on 12 September; later combat changes are documented on 23-24 September. Its CACHE.json targets OpenRS2 2691, and its declared script-reference SHA matches our actual cache/255/12.dat. This is an older, diverged fork of the native 950 server, not merely unused 910 combat source. Exact Git ancestry was not established from the downloaded folder.

## Most useful findings

| Area | Finding | Recommended treatment |
| --- | --- | --- |
| Necromancy action bar | Confirmed defect in ours: outgoing type29 is not handled by the paired client script; native type17 selects the Necromancy enum. Friend already translates its internal category at the wire boundary. | Highest-priority narrow correction; preserve our internal IDs and saved bars. |
| Cooldown and conjure presentation | Friend has struct-based cooldown/queued-action publication and richer conjure spawn, attack, exit and formation behavior. Ours clears the Skeleton command overlay because it uses the summon row's zero base cooldown. | Adapt presentation around our existing cooldown, talent, damage-snapshot and resource owners. |
| Hit displays | Friend retains style/critical/conjure metadata. Our flagged critical snapshot is refused; our boss hit-display markers also lack a consumer in Native950Hits. | Connect our boss display path, then adapt verified hitmark mappings with preference/scaling and observer checks. |
| Ordinary projectile timing | Friend schedules ordinary player/NPC projectile damage for a later impact tick; our ordinary path generally applies damage in the launch pass. Our scripted bosses already have their own delayed attacks. | Add a bounded ordinary impact owner while retaining our formulas, hit credit and death handling. |
| Extra abilities | Friend implements Preparation, Bash, Rejuvenate, Natural Instinct, Revenge, Divert, Cease, Sacrifice, Limitless and Eat Food. These are absent from our reviewed native ability registry. | Port in small groups through our existing ability/defensive interfaces, after checking current rules, unlocks and interruption behavior. |
| Diagnostics | Friend has an NPC inspector and opt-in combat event recorder. | Adapt inspection first; harden recorder JSON, disk-error reporting and artifact attribution before relying on it. |

### Confirmed defects in our current presentation

1. **Necromancy shortcut type.** [Our AbilityBook](/<project>/Valthyron952/game/com/rs/game/player/client/Native950AbilityBook.java:34) uses internal29; [our action-bar publisher](/<project>/Valthyron952/game/com/rs/game/player/client/Native950ActionBar.java:105) sends it directly. Independently decoded CS6995 selects enum16973 for type17 and has no type29 case. [The friend translation](/C:/Users/developer/Downloads/shnorkscape-main/shnorkscape-main/Valthyron952/game/com/rs/game/player/client/Native950ActionBar.java:88) preserves its saved category and changes only outgoing wire representation. [Paired-cache proof](/<project>/temp/friend-combat/necro-shortcut-proof.json). Server-side ability activation tests alone did not catch this client-contract mismatch; exact visible symptoms still need a client check.
2. **Skeleton command cooldown.** Our summon row has base cooldown0, the active command uses25 ticks, and the action-bar progress calculation immediately clears zero-base rows. The ability cooldown authority and its display need to use the same effective duration. Exact source references are in [the abilities review](/<project>/temp/friend-combat/abilities-review.md).
3. **Boss hit-display wiring.** [BossHitDisplay](/<project>/Valthyron952/game/com/rs/game/player/client/Native950BossHitDisplay.java:11) promises a consumer in Native950Hits, but the serializer never reads its marks. Typed boss marks lose their distinction; unsupported typeless/poison looks remain refused. This is a source-confirmed gap in the integrated boss presentation, recorded here and in the boss status report. It does not invalidate the passing encounter/state checks, but those checks did not establish this presentation behavior. No fix was made during this review.

## Why whole-file replacement is unsuitable

- **Committed attacks and cancellation:** the friend's target switch/cancel path clears all pending hits and damage-over-time records. A paid, launched arrow or spell can disappear before impact. Preserve a distinction between committed impacts and cancellable casts/channels when adapting its scheduler.
- **Damage and units:** the friend uses classic/pre-EoC roll formulas in active combat, while our main paths use ability damage, explicit life points, armour/affinity and typed prayer/boss interactions. An actual-formula probe proves the friend's NPC roll expression produces only zero for maxima1-9. Our explicit LP path avoids that; our legacy fallback retains the same division risk and deserves its own audit. These observations do not prove every authored small-hit NPC is admitted in either live world.
- **Death and boss ownership:** the friend keeps items and returns the player to Lumbridge in the reviewed death path. Ours owns safe/unsafe/practice death and escrow. Its small BossRules dispatcher does not replace our encounter membership, per-attack immunity, threat, delayed boss attacks, rewards and cleanup. Its three-style gates also cannot replace our four-style contracts.
- **Save incompatibility:** [friend save schema4](/C:/Users/developer/Downloads/shnorkscape-main/shnorkscape-main/Valthyron952/game/com/rs/game/player/client/Native950Save.java:59) is older than [our schema5](/<project>/Valthyron952/game/com/rs/game/player/client/Native950Save.java:43); its decoder refuses newer schemas. Its action bars use four Player-owned presets packed into settings keys. Ours has versioned feature tag18 and ten named presets in tag35. Import behavior into our owners; do not copy the save classes or serialized layouts.
- **Client/cache dependencies:** equipment-driven bar preferences depend on the friend's patched CS5591 dropdown bridge. The supplied report says LIVE TEST PENDING, and its builder modifies a cumulative script-reference table from another staged candidate. Treat that as a separate verified cache/UI change; copying the whole table could import unrelated changes.
- **Evidence quality:** the recorder's JSON encoder leaves some control characters unescaped and its disk writers swallow failures. Screenshot tests use a stub, and several large check totals include nested suites. The supplied reports usually state these visual limits honestly; their totals are not proof of overall superiority. Our test totals do not establish that either.

## Suggested implementation order

1. Correct/prove the three current presentation defects above, retaining internal IDs, save formats and existing numeric-display policy where appropriate.
2. Adapt ordinary delayed impacts, with explicit target-switch, cancellation, logout, death and in-flight defence behavior.
3. Add the missing Defence/Constitution abilities through our typed defensive owner; retain Bone Shield, boss exceptions and exact payments.
4. Adapt conjure presentation and cache-parameter equipment detection; preserve our talents, summon-time damage snapshots, lifecycle and mixed dungeon supplies.
5. Add the NPC inspector and hardened event recording. Handle equipment-driven action-bar preferences later as a separate cache/UI/save feature.

This order is a recommendation, not a completed import. The review changed no production source and no files in the friend tree.

## Evidence and limits

The audit inspected active world/combat/action-bar call paths in both trees, compared source, independently decoded the paired client script, and ran isolated actual-code arithmetic and hit-snapshot probes under this workspace's temp directory. Current critical-hit snapshot:0 entries/1 refused; friend:1 entry/0 refused. That proves the snapshot boundary, not rendered wrapper behavior or full fork compatibility.

No full friend application build, live server, character save, rendered-client test or subjective combat-feel benchmark was run. Current Wiki coefficients were not freshly re-audited for every differing ability; source differences are established, and adaptation must recheck those semantics. No blanket claim that either implementation is fully authentic follows from this review.

Detailed evidence: [combat core review](/<project>/temp/friend-combat/core-review.md), [abilities review](/<project>/temp/friend-combat/abilities-review.md), [QA and reuse review](/<project>/temp/friend-combat/qa-reuse-review.md), [probe commands](/<project>/temp/friend-combat/probe-commands.ps1).

The preceding boss task is summarized in [Boss port status](/<project>/BOSS-PORT-STATUS-2026-09-26.md):41 active families integrated, Soul Wars deferred,51 native staging suites and10 primary runtime suites passed, primary Gradle build successful with2,945 tests passed and two conditional skips. The built jar was not deployed or used to restart the live runtime.
