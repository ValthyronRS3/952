Notes Colour live correction (source and focused validation complete; awaiting rendered retest)

Root observed Add succeeds and note q appears (1/30), but right-click Colour leaves the native979 loading popup. The instrumented live trace proved the request reaches the handler: Interface34:12 option3 slot0 item-1, ready=true, mounted34 parent1448:11, count1.

Root cause
The palette was mounted at the wrong component. Current CS16569 creates979 at decimal96797460 =1477:788; CS13536 positions decimal96797459 =1477:787; CS16547 tests975 at788 before hiding787. The former implementation used916/915, but950:1477:916 is a session-expiry warning text label under913. It could never replace the loading spinner at788. This was a bad component assumption, not a missing input opcode, invalid item ID, or mask issue.

Correction
Native950NotesUi now opens/registers975 at1477:788, checks ownership at788, and closes exactly788. The shared positioning/close scripts continue to own787. generate_950_notes_ui.py independently asserts all three literal hashes in current cache instructions and788's parent787; it pins correct root components787/788. Regression asserts the literal open/close host788 and a real stored colour change.

Validation
- Cache/native Notes binding generator and check PASS.
-11 focused Notes tests PASS, including all30 grouped note slots, all4colours, persistence/malformed/capacity guards, and current-host regression.
- Root must still verify the palette visibly replaces979 and select a colour in the live client; packet fixtures do not prove rendering.

Other independently established contracts
2445 creates rows on34:12 /1417:9, groupedchild0; group0slot0, group1slot4096, then+256. Toolbar Add uses group0child1.2448op3 calls16546; normalized07ca/current1d3 simply pops anint. Native IF3 opcode89 sends ordinary9-byte actor payload after onOp. Selection98 invokes2448/2449; colours99/100 and note strings invoke full2443. No guards were widened to work around the failure.

Clan rendered follow-up
Root confirmed Clan1440 now shows characterz,1/500,World1 andownerkey after Join. Exact appearance-name fix therefore passed real-client verification as well as native/cache/transport tests.

## Final rendered verification

PASS in deployed final Vulkan client: saved q note survives login; Colour opens the actual four-colour palette at the correct host, green selection updates q and closes the palette. Edit accepts replacement r, updates the row and preserves green. Edit is currently a blank replacement-text prompt. Final combined build 2,528 tests, zero failures/errors, two skipped. The earlier pending live-check statement is now resolved.
