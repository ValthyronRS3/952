# Native950 fairy rings - 2026-09-20

Implemented the bounded local fairy network through the actual950 object and dialogue transport. The previous native branch in legacy FairyRing was unreachable from the native object whitelist. Native950FairyRings now owns verified placements: Use on an ordinary ring returns to Zanaris; Use at Zanaris opens three letter choices; advertised Select destination opens the same code dialogue. Each letter has Cancel. Invalid or unverified codes refuse without a fallback teleport.

## Cache and arrival proof

- 42 nodes: 41 legacy destination coordinates plus the authored AIP alias for the Zanaris source. All42 have a direct Fairy ring definition and an exact current map placement; none of these definitions is transformed. Unverified transformed nodes are not inferred.
- 139 SHA256 pins cover raw ring definitions and candidate map loc/settings files. Generator: `tools/generate_950_fairy_rings.py`; evidence: `protocol-analysis/fairy-rings-950-evidence.json`; runtime resources: `Valthyron952/resources/native950/fairy-rings-950.tsv` and `.properties`.
- Zanaris12128 advertises Use through the member-option encoding. BIR52609 has Use only. The other40 nodes advertise Use1 and Select destination3. BLP68234 is shape10; the other nodes are shape22, with pinned rotations.
- Legacy centre arrival tiles are occupied by ring collision except BIR. Every node instead uses the verified clear southern adjacent tile. Runtime checks exact current return object, floor collision and ObjectStrategy; acceptance proves these checks for all42 nodes and actual outward/return routes.
- Nine legacy destinations remain refused: AJQ, BJP, BJQ, BJS, BLQ, CJS, DIS, DJS, DLS. Their bounded candidate-region scan found no unique named ring within8 tiles. This is not a claim that no replacement exists elsewhere.

## Transaction and acceptance

The claim retains source object identity, origin tile, channel, thread and controller. It refuses movement, queued teleport, force movement, stun, locks, inactive player/session or active actions. Every reply and commit rechecks the claim. The destination's exact current object and clear floor are checked both before and after the controller callback. Per-player commit ownership prevents callback reentry. Interface cleanup runs before the final guard; a replacement dialogue is preserved and travel refused. Travel uses `useStairs(-1)` without guessed animations or graphics.

Final isolated real-cache acceptance: **PASS581 checks /540 encrypted inputs**, all64 possible codes, 42 current nodes. It uses Native950ProductionUiAcceptance.Fixture with real ISAAC object packets and dialogue-response101, and decodes actual encrypted outbound framing. Tests cover every supported code, advertised Select, ordinary Use return, inventory preservation, distant approach, all cancellation stages, forged replies/options, locks/movement/controller changes, callback veto/lock/reentry, replacement dialogues, removed/equal-replacement source, missing return node, blocked floor, changed channel and wrong plane.

Evidence logs (relative to repository root):

- `logs/top50-fairy-rings-cache-2026-09-20.log`: reproducible42/9/139 cache proof.
- `logs/top50-fairy-rings-floor-probe-2026-09-20.log`: actual Java map objects and neighboring clear tiles.
- `logs/top50-fairy-rings-before-2026-09-20.log`: original encrypted hub Use rejected by the native whitelist.
- `logs/top50-fairy-rings-cleanup-before-2026-09-20.log`: regression proving final interface cleanup could lock the player but still teleport before correction.
- `logs/top50-fairy-rings-direct-before-2026-09-20.log`: regression proving direct Use could consume a controller-created replacement dialogue before correction.
- `logs/top50-fairy-rings-after-2026-09-20.log`: final581/540 pass.

Explicit JDK8 isolated javac compiled helper/acceptance and current shared Interactions into `temp/top50-fairy-rings`, with an empty sourcepath and real runtime dependencies. Final rerun used a stable copy of the prior shared jar plus current isolated router/helper and Witch's Potion dependency classes while root rebuilt shared main classes. No stubs, shared Gradle invocation, service restart or client UI was performed by this agent.

## Remaining fidelity

This deliberately preserves the authorized ungated local network policy. Retail quest/staff access rules and legacy BKQ donor gating are not implemented here. The native wheel, travel log, retail animations and any additional/unverified destinations remain pending. Shared-build regression passed as recorded below; live-client rendering remains pending; do not describe this as full retail fairy-ring fidelity.

## Root shared release verification (20 September continuation)

Included in installed jar0C4760D43FE91F09992B27833B6930B5A4FCDF2D177C82EBA321FAEF4CDAAE14. Final shared suite:1,988tests,0failures/errors,2existing skips; lobby/cache preflight passed. The actual-cache shared acceptance below ran on intermediateD036; this feature's sources remained unchanged in the final chat-only correction. No additional signed-in rendering claim is made for this feature. Current release details: HANDOFF-TOP50-CONTINUATION-2026-09-20.md.

Shared acceptance: 581checks/540encryptedinputs/42nodes/139pins/all64codes.
