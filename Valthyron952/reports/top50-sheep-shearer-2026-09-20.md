# Sheep Shearer miniquest — 20 September 2026

Roadmap #13 now has another playable native miniquest. This is the current 2026 Sheep Shearer, not the former black-wool version or the OSRS quest. The root subsequently integrated and deployed this implementation in the shared release, SHA256 35303E7F87BA562B70E702E0E1EB54AFCAD9753DD027DAD60ACE8AEDC00AFDEF (1,978 tests, zero failures/errors, two existing skips). Quest acceptance used disposable in-memory profiles; no primary account progress was edited. Live quest rendering remains unverified.

## Current mechanics and cache proof

- The February 16, 2026 Early Game Rebalance restored ordinary white wool and raised the reward to 300 Crafting XP. The current quick guide requires 20 unnoted balls of wool, gives 60 coins, and separately gives another 1,940 coins when Fred is revisited. This is a miniquest awarding zero Quest Points.
- Paired revision 950 catalogue: sparse key 263, definition 173, varp 2163, started 1, complete 21, miniquest flag 7889=1, points 0, required item param 887=1759 and quantity 949=20, XP text 7818="300 Crafting XP", coin parameters 6852=995 and 6864=60. The current raw definition agrees with the updated guide; the old transcript explicitly warns that its black-wool wording is outdated.
- Ten raw SHA-256 cache pins cover the quest, Fred 758, fleece sheep 8876, shears 1735, wool 1737, ball 1759 and note 1760, coins 995, and spinning-wheel definitions 2644/5707. Reproducible generator: `tools/quest/SheepShearerPinProbe.java`; runtime resource: `resources/native950/sheep-shearer-950.properties`.
- Fred's current wiki anchor 3206,3290,0 is unblocked in the paired map. An idempotent region hook supplies the missing NPC, using the current cache Talk to identity. Existing authored Lumbridge sheep 8876 remain in place. The actual castle wheel is 5707 at 3209,3212,1, shape 10, rotation 2, with Spin on option 2. Its existing native production path spins ordinary wool into balls.

## Implementation

`Native950SheepShearer` and `Native950SheepShearerDialogue` implement acceptance/decline, gathering instructions, partial deliveries, stage publication, journal, completion scroll and separate postquest payment. QuestRegistry owns the entry. Root supplied Interactions, World population and preflight hooks.

Existing persisted Native950QuestProgress carries key 263: stage 0 is untouched, stages 1–20 contain 0–19 delivered balls, and 21 is complete. Flag 1 records the separately claimed 1,940 coins. No new feature tag or save-schema migration is required. Unsupported states are refused and never counted as completion.

Current fleece sheep support Shear through exact NPC menu/identity/reach admission and the default tool belt or ordinary backpack shears. Each successful collection gives one ordinary wool and shares a 20-tick (12-second) regrowth timer across sessions. Full inventories and callback mutations cannot deplete a sheep without delivering wool. A server restart naturally resets this transient resource, as with other world gathering nodes.

Every economic operation previews the entire exchange and snapshots item identities, quantities and typed state, inventory/channel/dialogue ownership, quest stage/flags and live NPC reach. After controller callbacks it rechecks everything, including reentrancy. Final delivery consumes only the outstanding number of ordinary balls. Modified items, black wool and notes are refused. Reward-space and coin-cap failures leave wool/progress/XP/reward flags unchanged. Reward XP uses the fixed native reward path, with no normal training multiplier.

## Validation

Isolated current source compilation passed. Latest actual-cache acceptance:

`PASS Sheep Shearer: 274 checks, 106 encrypted inputs, 5021 decoded frames, 26 full in-memory save/relog rounds.`

Log: `logs/top50-sheep-shearer-acceptance.log` at the 950RevTest root. Main: `com.rs.game.player.client.Native950SheepShearerAcceptance <950RevTest/cache>`.

The harness loads the real map, verifies idempotent Fred population, sends ISAAC-encrypted NPC/dialogue/production/scroll inputs, naturally shears 21 wool, spins it at the real upstairs wheel, hands in 7 then 13 balls and preserves the extra one. It proves exact 300 reward XP, 60 coins, a separate once-only 1,940-coin claim and unchanged Quest Points. Independent encrypted output decoding checks exact varp 2163. Real save encode/decode and fresh-player restore preserve each of all 21 started/completed stage values and the bonus flag.

Negative cases include decline and malformed choice, requirements, absent shears, full backpack, 19-vs-20-tick regrowth, reconnect during regrowth, notes/black/modified wool, same-ID replacement, in-place item-state mutation, locking, dialogue-replacement and quest-state callbacks, reentrant callbacks, coin overflow, missing bonus space, final delivery into a full bag, bonus stacking into a full bag, stale replay, walking cancellation and unsupported saved stage. No account saves, listener or authentication are used.

## Final shared-build regression

After root's final Gradle `test`, `jar`, and `writeRuntimeClasspath` build passed, all four checks below ran in fresh JVMs using exactly `build/runtime-classpath.txt`. No scratch classes or source-resource overrides were included. All exited 0.

- Sheep Shearer: 274 checks, 106 encrypted inputs, 5,021 decoded frames and 26 full save/relogin rounds. Log: `logs/top50-sheep-shearer-shared-acceptance.log`.
- Druidic Ritual: 262 checks, 60 encrypted inputs, 1,838 decoded frames and eight full save/relogin rounds. Log: `logs/top50-druidic-shared-regression.log`.
- Cook's Assistant: 252 end-to-end assertions across reward transactions, dialogue, native completion scroll, journal, summary and save roundtrip. Log: `logs/top50-cooks-shared-regression.log`. The existing harness printed closed-channel skill/jingle cleanup warnings; the assertions passed.
- Quest catalogue: all 362 paired definitions, encrypted overview/journal selection, history, filters, bookmark, legacy state and stale-input guards passed. Log: `logs/top50-quests-shared-regression.log`.

## Remaining scope

The playable miniquest loop is implemented. Sheep shearing animation and a shorn modern model remain unverified, so the sheep retain their model while cooldown feedback explains regrowth. No guessed legacy sequence/model is sent. Native achievement awards for the miniquest/Fred's Shearings await the broader achievement backend (#17). Live-client rendering is not claimed. Final shared-build acceptance and the existing quest regressions passed as recorded above.

## Sources

- [Current quick guide, updated February 28, 2026](https://runescape.wiki/w/Sheep_Shearer_%28miniquest%29/Quick_guide): ordinary wool, regrowth and current rewards.
- [Early Game Rebalance update](https://runescape.wiki/w/Update%3ARoad_to_Restoration_%E2%80%93_Early_Game_Rebalance_%26_DailyScape_Overhaul): white-wool requirement and 300 XP change.
- [Current Fred/region NPC anchor](https://runescape.wiki/w/User%3AManpaint55/Repo/Guides/50%2C51): Fred 758 at 3206,3290.
- [Fred's postquest transcript](https://runescape.wiki/w/Transcript%3AFred_the_Farmer): separate 1,940-coin payment. Its historical black-wool wording was not reused.
- [Miniquest transcript warning](https://runescape.wiki/w/Transcript%3ASheep_Shearer_%28miniquest%29): explicitly outdated after the change to white wool; partial-delivery dialogue is retained as the documented transaction behavior.
