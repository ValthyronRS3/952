# Clothing completion and integration - 19 September 2026

The native clothing729 checkpoint is now centrally activated and validated against the paired950 cache and real ISAAC transport. No live listener, real account save, cache bytes or deployed runtime was changed. Hairdresser/wardrobe work remains unfinished; signed-in client rendering and mouse input were not verified.

## Source truth and changes

- Current Thessalia548 has Change-clothes in **one-based NPC option4**, encrypted client opcode107. The older handoff's option3 claim was incorrect: option3 is Trade. The runtime already matched actual cache menu text; acceptance now uses the real slot and preflight explicitly validates name and menuOptions[3]. Thessalia is already authored in resources/native950/varrock-npcs-950.tsv at3204,3417,0; no duplicate NPC population was introduced.
- Native950Interactions now integrates clothing beside Makeover in NPC claiming and completed approach, interface dispatch before generic handling, walking cleanup, modal close and session retirement. Native950CachePreflight verifies its2557 pinned cache assets and actual menu identity.
- The newly written, previously unrun malformed-component acceptance incorrectly used InputStream's lenient default constructor. It now uses strict input exactly as the production component accessor and existing independent decoder audit do. No decoder runtime workaround was needed.
- Interface729 Confirm8, Close10, tabs11..14, paired style children under16, and odd colour children under19 are exercised. Temporary choices remain detached until Confirm. Current script1514/2793 coupled sets and departure defaults are retained. No new save feature tag was added.
- Packet PLAYER_APPEARANCE_PREVIEW163/-2 remains the current derived naked-look packet: plain gender,16 LEB128 wear slots with kit bias2,customization mask0,ten primary and ten secondary colours,BAS2699. Unit expectations independently check literal payloads and encrypted smart opcode framing; no910 short-kit or PLAYER_INFO prefix/name is reused.

## Validation

JDK8 explicit isolated compilation used build/runtime-classpath.txt and temp/top50-clothing-resume, with an empty sourcepath and explicit source files. The compile included current central Interactions and preflight, Clothing, ClothingAcceptance, Native950Protocol/Packets, IComponentDefinitions and the pending clue sources required by that router. No stubs or implicit game sourcepath were used. Root's subsequent shared build is authoritative for the final combined source set.

- Native950ClothingAcceptance: **PASS4005 checks,2201 encrypted inputs,293 style rows,430 colour rows,293 appearance save codec round trips**. All467 actual type10 records complete. Covers actual NPC option4 through published NPC viewport and central completed approach, every selectable style and palette entry, preview isolation, coupled male/female outfits and departure defaults, malformed/stale controls, opening close echo, aged encrypted modal close, walking, equipment/range/lock guards, controller reentrancy, external appearance edits, session retirement and replacement-panel ownership.
- Native950AppearancePreviewTest and Native950VarWireTest: **22 JUnit tests PASS**. Log: Valthyron952/reports/top50-clothing-junit.txt.
- Native950MakeoverAcceptance regression through clothing-integrated router: **841 checks PASS**,24 committed gender/skin combinations,24 parsed bodies, in-memory save round trips. Log: logs/top50-makeover-clothing-regression.log.
- ComponentDecodeVerify950: **38 independent checks PASS;104142 complete /104285 total;143 remaining explicitly partial**. Log: logs/top50-clothing-component-regression.log. No unsupported specialized widget body was promoted to complete.
- Clothing acceptance log: logs/top50-clothing-acceptance.log. Isolated output is not a deployable release.

Existing harness bootstrap logs still show refused legacy varp/varc/script publishers from the broad player fixture. This pass does not claim those legacy packets were newly ported. The clothing adapter sends its proven native packets directly, with preview/wire and current cache checks above.

## Remaining coverage

Automated encryption and cache checks do not render the interface. Native client visual layout, immediate client-side preview repaint, mouse hit delivery and actual appearance after relog require a signed-in rendering pass. Hairdresser598/Appearance customisations and wardrobe remain separate work; obsolete1420 is not enabled. #2 still has143 specialized partial components; #35 is partial despite completing Thessalia's basic clothing editor.


## Shared-build and live-client follow-up - 19 September 2026

The root agent subsequently ran the signed-in native client and observed the following successful clothing interactions. These observations supersede the earlier visual-coverage limitation for the controls and appearance changes listed here.

- Opening Thessalia's Change-clothes action displayed the clothing editor.
- Selecting the Nettle-weave jacket updated the visible preview; choosing Blue charm recoloured it correctly.
- Confirm applied the jacket and colour to the character's world appearance. Reopening the editor selected that saved outfit.
- The Legwear category opened and the pleated mage robe preview worked. Closing with X discarded that pending change and retained the prior black trousers and blue jacket.
- No visual issues were observed in this sequence. The root agent closed the client to save before starting the final bank-return-fix build.

Before this visual pass, Native950ClothingAcceptance also passed against only resources plus the shared build/runtime-classpath.txt, with no isolated class override: **4,005 checks, 2,201 encrypted inputs, all 293 styles, all 430 colour rows and 293 appearance save round trips**. Log: logs/top50-clothing-shared-acceptance.log.

The live observations cover representative clothing styles, colour selection, Confirm, reopening, category selection and cancellation. They do not claim an exhaustive visual review of all styles. The final deployed-build relogin result is recorded below. Hairdresser/wardrobe work and the 143 specialized partial component records remain separate outstanding scope.


## Final deployed relogin visual check - PASS

After the final build was deployed and the server restarted, the root signed back into World1 and observed that the blue/green Nettle-weave jacket and black trousers persisted. This verifies the previously pending post-disconnect clothing appearance check for that selected outfit. The final shared suite passed1,943 tests with zero failures/errors and two existing skips; the deployed jar and runtime identity are recorded in top50-root-2026-09-19.md.
