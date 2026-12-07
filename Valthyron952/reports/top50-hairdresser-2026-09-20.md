# Native Hairdresser / basic Appearance editor - 20 September 2026

Roadmap #35 supports 95 ordinary hair/beard choices and 25 colours through the current 950 Appearance editor, with detached preview, Apply, Revert and cancellation. The final shared-runtime acceptance passes **1,155 checks, 305 encrypted inputs, 95 styles, 25 colours and 95 appearance save round trips** against the actual cache. The final shared build passed **1,978 tests, zero failures/errors, two existing skips**. Signed-in category, search, preview, Apply, Revert and persistence checks passed. One cosmetic selection-outline issue after clearing search remains documented below.

## Current-cache and native proof

- NPC 598 offers Hair-cut as **one-based option 3**, client opcode 27. Its existing Falador population row is at 2946,3379,0 in resources/native950/falador-npcs-950.tsv.
- Navigation menu 1/page 4 resolves struct 21152 to interface 1311, mounted at 1448:3. Varbit 673 mode 1 selects Appearance. Enum 5958 selects catalogue 5989; enum 5972 supplies All, Hairstyles, Legacy Hairstyles, Beards and Legacy Beards. Style parents are 173/174/175 and All 195. Palette 504 uses even slots 0..48; Apply 478 and Revert 487 have labels 481/490.
- The allowlist contains 32 male hairstyles, 44 female hairstyles and 19 beards. Ordinary catalogue structures contain exactly params 2531/2532/2772. Hair enums 2338/2341 resolve param 788 identity kits; beard choices use 703. Every kit body part and model is checked. Enum 2345 supplies 25 colours with 2343/2344 swatches and names. Wardrobe overrides, cosmetic unlocks, store purchases and dual-colour hair remain outside this milestone.
- Head-preview script 3503 uses current opcode 0582: registration 0x14003f4c4, callback 0x1401e35c0 and implementation 0x1401d2760 install model type 3 with the local preview owner at context+0x19fa8. Preview packet 163 at 0x140105600 uses that same owner. The generator records native bytes and client SHA256; it does not modify the global opcode map or client binary.
- tools/generate_950_hairdresser.py verifies **698 components, 153 catalogue entries, 95 supported styles, 25 palette rows and 1,294 SHA256-pinned assets**. Outputs: resources/native950/hairdresser-950.properties, hairdresser-950.tsv and protocol-analysis/hairdresser-950-evidence.json. Files retain CRLF.

## Final behaviour and input contract

Native950Hairdresser owns an NPC/channel/thread/page transaction with a snapshot of the saved appearance. Preview uses packet 163, varcs 1008..1019, head-view varc 1968 and script 6443. Apply changes only hair/beard kits and hair colour through the existing appearance/save codec. Equipment, distance, locks, controller reentrancy, external appearance edits and replacement page ownership prevent stale commits.

Revert restores the opening look, resets selection varcs 1964/1965/1966 to -1 following script 7488, and hides script 6481's yellow overlay 1311:196. Parent 472 hides Apply/Revert whenever the pending look matches the original. X, walking, page changes, session retirement and aged modal close discard pending choices. Retiring restores shared bits 673/674/678/687/688/40127. Interactions respects closeModal ownership and its opening grace; Navigation, PageListener and preflight hooks are integrated.

**Style slots use a three-slot interval.** Script 6466 pads THREE children toward ordinal*3 but creates only TWO children per real row. Native child-next 0x1401f5520 calls 0x14026ce60 for the first unused child; proof spans are 0x1401f55b8,0x14026d000 and 0x14026d0c5. The first category rows therefore use slots 0,5,7,9,14,16,18: Long hair is 7 and Short is 16. The helper arms [ordinal*3,ordinal*3+2] and resolves slot/3 while retaining category, gender, ordinary-style, option 1 and item -1 guards. It does not enable operation 2 Activate. The generator checks creation sites, ordering and clear-before-rebuild 7494/7491, and proves the interval across **35,037 ordered predecessor/filter cases**, including omitted category/gender/search rows.

The live diagnostic showed Long/Short highlighting locally without emitting an action while their child slots were unarmed; Mohawk emitted 195:27,item -1,option 1. The temporary diagnostic ran before the hair guards and has been removed. The preserved excerpt is logs/top50-hairdresser-style-live-before-2026-09-20.log.

**Categories preserve the pending look.** Enum 5960 maps 148/149/150/151/169 to categories 1/2/3/4/22. Script 6465 creates Select child 0 but installs 7492(category) on the static header. The server now accepts the authored static slot -1 or dynamic child 0, option 1, item -1, and sends exactly script 7492. It rejects beard categories 3/4 for female players, matching 6465. Wrapper 7492 calls 10993, which updates the category and rebuilds lists without remounting or replacing preview; repeats of the current category return immediately. Opening 6455 initializes varc 2699 to -1 and selects All 22. No implicit Apply or close occurs.

**Search remains client-owned.** Search 1311:140 has onOp 15000, which enters 15001; Clear 1311:143 has onOp 15005. Poll script 15004 observes local text, calls 7494/7491 to rebuild filtered rows and stores the query in varc 6786. Category script 10993 forwards that query to 7491; opening 6455 invokes 15002 to clear it once. These nine additional search/input scripts are now pinned. The server does not replay search hooks or add a text-input handler. The final signed-in check also verified ordinary typing, filtering, query preservation across categories and Clear.

## Validation and regression evidence

Final acceptance used only resources plus build/runtime-classpath.txt, without isolated class overrides. Actual-cache acceptance passes **1,155 checks / 305 encrypted inputs / 95 styles / 25 colours / 95 save round trips**, exit 0, in logs/top50-hairdresser-category-final-shared.log. It covers the real encrypted NPC approach and central router, every supported kit/colour, detached preview, Apply/Revert/X, save decoding, malformed/stale/paid input rejection, modal grace, walking, equipment/distance/lock guards, controller reentrancy and replacement ownership. Independent outbound decoding checks UI updates, all three style IF_SETEVENTS offsets, and the exact 7492 category script argument. Category tests assert no interface open/close or preview replacement and verify that pending hair and colour survive through Apply. Literal Long 173:7 and Short 195:16 inputs retain their exact-kit regressions. The earlier isolated regressions used explicit JDK8 sources and an empty sourcepath, without stubs or implicit game-source compilation.

Preserved regression logs:

- Category response failure: logs/top50-hairdresser-category-before-2026-09-20.log; corrected encrypted acceptance: logs/top50-hairdresser-category-after-2026-09-20.log.
- Style-slot failure before correction: logs/top50-hairdresser-style-slot-before-2026-09-20.log. Corrected isolated acceptance: logs/top50-hairdresser-style-slot-after-2026-09-20.log.
- Revert selection/dirty-controls failure: logs/top50-hairdresser-revert-before-2026-09-20.log. The final shared acceptance includes the corrected assertions.
- Appearance preview and var-wire fixtures: **22 JUnit tests PASS**, Valthyron952/reports/top50-hairdresser-junit-2026-09-20.txt.
- Overlapping NPCs exposed coordinate-based deduplication in nearbyNpcs. Its identity-backed set now retains distinct actors on one tile while suppressing repeated region references. Real World/Region regression failed expected 2/actual 1 before the fix; **31 targeted entity/visibility/encoder tests passed** afterward. Logs: logs/top50-npc-identity-before-2026-09-20.log and logs/top50-npc-identity-tests-2026-09-20.log.

## Signed-in observations

The root verified Hair-cut opening, Mohawk and Saradomin blue preview, saved blue Mohawk on reopening, Military grey preview, Revert restoring blue while clearing the yellow outline and hiding Apply/Revert, and X cancelling a grey preview while world appearance remained blue. On the deployed slot correction (jar SHA256 ED629E1EA8BE0467B9FE8F44E2BCB7949B1BC8E3CCA33A360B06DF309E96C065), Long and Short both repainted their exact models; Revert restored Mohawk and cleared the outline/controls. Apply committed Short, closed the editor and left the world visible. The client was then closed to save.

The final deployed build passed the full category/search check. A fresh login retained blue Short hair. Beards, Hairstyles and All changed their lists, and a pending blue Long preview survived category switches. Typing `long` once normally returned Long hair, Curtains long, Long swept fringe and Long beard. Switching to Beards preserved the query and showed only Long beard; selecting it previewed the correct long blue beard. Clear restored the beard list. Revert restored the saved Short, clean-shaven appearance, cleared the outline and hid Apply/Revert.

**Historical outline finding (fixed in the continuation):** after clearing search with Long beard pending, the yellow outline appeared on Medium while the model remained Long. The subsequent varc1965 invalidation fixes this through the cache-proven callback lifecycle; final1258-check acceptance passes. The new outline rendering has not been visually rechecked. No exhaustive visual review of all 95 styles is claimed.

## Root shared release verification (20 September continuation)

Included in installed jar0C4760D43FE91F09992B27833B6930B5A4FCDF2D177C82EBA321FAEF4CDAAE14. Final shared suite:1,988tests,0failures/errors,2existing skips; lobby/cache preflight passed. The actual-cache shared acceptance below ran on intermediateD036; this feature's sources remained unchanged in the final chat-only correction. No additional signed-in rendering claim is made for this feature. Current release details: HANDOFF-TOP50-CONTINUATION-2026-09-20.md.

Shared acceptance: 1258checks/309encryptedinputs/95styles/25colours/95save rounds.
