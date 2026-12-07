# Witch's Potion: current 950 ordinary miniquest

Implemented the complete bounded miniquest loop for roadmap #13: accept from Hetty, collect four ordinary ingredients, give her exactly one of each, then drink from the personal cauldron. Completion awards exactly 325 Magic XP and zero Quest Points. The journal and existing optional quest-progress save record track every stage; no new save schema or account migration is required.

## Evidence and identity

The paired 950 cache contains catalogue key264 / quest-definition178, name `Witch's Potion (miniquest)`, varp2473 thresholds1/3, zero points and the 325MagicXP reward. Object2024 at2967,3205,0 is the actual type11/rotation1 cauldron. Its varp2473 transform list is `[14338,14338,14339,14338]`: only stage2's child14339 has `Drink-from`. This proves the prepared stage directly instead of borrowing a legacy intermediate stage. The runtime publishes stages0/1/2/3 and resolves only the player's correct visible child.

`tools/generate_950_witchs_potion.py` checks 21 SHA256 pins and the exact cauldron, onion and range map placements. Output: `resources/native950/witchs-potion-950.properties` and `protocol-analysis/witchs-potion-950-evidence.json`. Startup verifies these same assets and the semantic quest/morph identities. Read-only probe: `tools/WitchPotionProbe950.java`.

Current game guidance: [miniquest](https://runescape.wiki/w/Whitches_potion), [quick guide](https://runescape.wiki/w/Witch%27s_Potion_%28miniquest%29/Quick_guide), [Hetty](https://runescape.wiki/w/Hetty), [Cooking](https://runescape.wiki/w/Cooking%27), [eye-of-newt shop prices](https://runescape.wiki/w/Eye_of_newt#Shop_locations). The miniquest uses a rat tail, burnt meat, eye of newt and onion. Ordinary rats provide the quest drop only after accepting. Deliberately reheating cooked meat produces burnt meat. The retail reward remains Magic XP without Quest Points. Dialogue wording is local, not copied from the wiki.

## Natural acquisition

- Rat47 uses its existing authored stats and the ordinary combat loop. The credited death winner receives private ground item300 while stage1. The tail never becomes public. Identity-based death guards prevent callback replay, then clear when the NPC respawns or is removed.
- Onion3366's actual second `Pick` option supplies ordinary onion1957. The real field north of Rimmington is present in the paired cache. Full inventory or controller refusal leaves the inventory unchanged.
- Betty583's Talk-to and Trade open a bounded ingredient purchase: one ordinary eye of newt221 for three backpack coins. It explicitly tells the player the cost and storage requirement. This is not Betty's complete retail shop, shared stock, or restock schedule.
- Using ordinary cooked meat2142 on any supported native fire/range produces burnt meat2146 with no XP, even at120Cooking. It consumes the selected slot, retains other identical items, and honors Cook's Assistant's Cook-o-matic permission.
- Hetty307 and Betty583 reuse the existing roster's anchors2968,3206 and3011,3258. A Rat47 is added near the Rimmington archery shop at2955,3204 if none is already within8tiles. Clear floor and cache identities are checked; existing nearby roster actors are not duplicated. The precise rat anchor is an authored placement in the cache's layout, not a claimed retail spawn export.

## Transaction and ownership rules

Handover consumes one of each ingredient together; a stack of five burnt meat leaves four. Notes, malformed quantities, unsupported/modified item state, missing ingredients, and invalid saved stages/flags are refused. The exact channel, controller, dialogue, coordinate, container identity, quest stage and every inventory slot's identity/quantity/metadata are captured before controller callbacks and rechecked afterward. A reentry guard prevents nested handovers or purchases. Replaced dialogues retain their own window.

Object continuations require the same live WorldObject reference. The shared item-on-object dispatcher also rechecks the selected item, target, channel, controller and origin after the initial controller hook. Same-ID replacement of a range or selected meat cannot redirect the old operation. Completion publishes stage3 before awarding its single reward, so repeated drink clicks and save/relogin cannot award it again.

## Validation

Final isolated current-cache acceptance: **184 checks, 87 encrypted client inputs, 2,113 decoded server frames, eight complete in-memory save/relogin rounds**, all passing. Log: `logs/top50-witch-potion-acceptance-final-isolated.log`.

The acceptance drives actual native NPC/object/item-on-object/dialogue/pickup/completion packets through ISAAC and the production dispatcher. It kills the rat through the actual world combat loop and checks its credited death hook and private pickup. It covers every stage save boundary, live cauldron morph click, exact one-per-ingredient debit, repeat/invalid stage refusal, typed ingredients, notes, missing funds/capacity, inventory/controller/dialogue replacement, reentry, Cook-o-matic gating and exact selected-slot reburning. Deliberately impossible charged stack metadata is tested directly at the transaction boundary before snapshot serialization, because normal saves and transport reject that state earlier.

No player files were written. No client UI or visual animation pass is claimed by this acceptance. Shared build, deployment and any signed-in validation are recorded by the root task separately.

## Remaining scope

This implements one ordinary miniquest, not the whole quest catalogue. Achievement completion remains roadmap #17. No guessed drinking/shearing animation, retail cinematic, additional Hetty quest dialogues, or full Betty shop is introduced. Rat47 retains the existing combat row's absent animation bindings; its gameplay death and respawn use the shared combat lifecycle.

## Root shared release verification (20 September continuation)

Included in installed jar0C4760D43FE91F09992B27833B6930B5A4FCDF2D177C82EBA321FAEF4CDAAE14. Final shared suite:1,988tests,0failures/errors,2existing skips; lobby/cache preflight passed. The actual-cache shared acceptance below ran on intermediateD036; this feature's sources remained unchanged in the final chat-only correction. No additional signed-in rendering claim is made for this feature. Current release details: HANDOFF-TOP50-CONTINUATION-2026-09-20.md.

Shared acceptance: 184checks/87encryptedinputs/2113frames/8save rounds.
