# Tutorial Island release — 30 September 2026

Implemented and deployed the modern Tutorial Island onboarding route for newly created native950 profiles. Existing characters are not enrolled or reset. The preceding skills project remains paused.

## Player experience

- New accounts enter the current island map at 3800,4259 and must complete the original character creator (interface1420). Male/female selection, hair, beard where applicable, tops with matching arms/wrists, trousers, footwear, skin/clothing colours and randomisation use the cache's own controls and preview. Validation covers174 selectable style rows and132 palette rows.
- The cache contains the original game-mode selector798. It is mounted in its authored character-creator child. Standard can be selected; Ironman, Hardcore and Group modes are visibly unavailable because their account rules are not implemented. Iroh's optional conversation explains that limitation.
- The original Activity Tracker1855 presents the current lesson. Native Quest List, bank517, Prayer and Magic panels, bread Make-X1370, furnace/forge37 and Lodestone Network1092 are used. Skill production is performed through actual gameplay actions and native interfaces.
- The required route visits Reginald, Brynna, Lev, the quest guide, Dezzick, Vannaka, the financial advisor, Brother Brace and the magic instructor. It covers chopping, lighting, catching shrimp, the first burnt shrimp and retry, water/flour/dough/bread, quests, two tin and two copper ores, two bronze bars, a forged bronze dagger, equipping it and defeating a rat, banking, prayers, magic and Home Teleport.
- Native Home Teleport completes the course in Lumbridge at3233,3221. The current island's doors, gates and cave ladders are routed against actual cache collision. The mining entrance ladder is one-way; the combat ladder provides the exit.
- New accounts have ordinary starting levels, an empty backpack and money pouch, and25 coins in the bank. Starting supplies are granted only at the appropriate tutor. All possessions are retained on departure; seven tutorial item variants become ordinary items in both backpack and bank. Woodcutting, Firemaking, Fishing, Cooking, Mining and Smithing are capped at level3 while enrolled.
- Progress is saved independently of UI variables. Reconnecting resumes the lesson, including unfinished character creation. Only the authenticated saved-null profile boundary enrolls a character. Missing progress tags leave existing profiles alone; unsupported saved versions cannot silently skip the course.

The native island music binding resolves Newbie Melody to audio archive33928. Rat25282 uses its verified model/BAS and attack/block/death sequences, current250 displayed life points and zero maximum damage. Tutorial completion comes from actual credited combat death and committed item-production receipts.

## Evidence and authenticity limits

Primary sources were retrieved on30 September2026 and preserved with revision metadata under `skills-authenticity-validation-20260929/wiki/`:

- [Tutorial Island](https://runescape.wiki/w/Tutorial_Island), revision37130803.
- [Tutorial Island transcript](https://runescape.wiki/w/Transcript:Tutorial_Island), revision36711384.
- [Going Home to Lumbridge,17 November2025](https://runescape.wiki/w/Update:Going_Home_to_Lumbridge_%26_Amascut_4k_Enrage_-_This_Week_In_RuneScape), revision36930104. This establishes the current mainland destination despite older Burthorpe text in the transcript.
- [Tutorial Island giant rat](https://runescape.wiki/w/Giant_rat_(Tutorial_Island)), revision37146604.

This is a functional core tutorial implementation, not a claim of complete retail presentation parity. Explicit remaining differences:

1. Tutor explanations are condensed paraphrases. The server uses42 active states, including character design, plus completion; it displays41 native lesson tracker stages rather than implementing every conversational subdivision of the original53 cards.
2. Exact accelerated tutorial XP rates and action durations were not established. Current lesson actions use documented ordinary base XP and conservative server timing. The second shrimp attempt is guaranteed to cook successfully; retail can burn another retry.
3. Rats are shared world NPCs and use the engine's60-tick respawn after death presentation. The Wiki describes no automatic tutorial-rat respawn. This keeps the shared island usable by subsequent new accounts but is a known gameplay difference.
4. Primary hair/beard colours are supported; the secondary hair-colour variation is not enabled.
5. Tutorial-specific sound-effect IDs, rendered UI appearance, animation playback and audible music/SFX have not been independently checked in the actual game client. Native packet and cache tests cannot establish screenshot or audio parity.
6. Full account-mode restrictions are intentionally outside this request; only Standard is implemented.

## Validation of the frozen release

All following acceptance suites executed against the same frozen engine jar, without private development classes or stubs:

| Suite | Passed checks |
|---|---:|
| Character design, encrypted controls and saved appearance |4287|
| Native game-mode selector |47|
| Native Activity Tracker and counters |254|
| Actual gathering, cooking, smelting and forging lessons |94|
| Tutors, gates, panels, bank and actual Home Teleport |94|
| Atomic backpack/bank conversion and saved-container roundtrip |35|
| New/resumed/existing account admission, HUD restore and real rat kill |144|
| Total |4955|

The ordinary regression suite ran3388 tests:0 failures,0 errors,2 skipped. Nine additional continuous path checks passed on the actual island collision map. Strict paired-cache preflight passed. Kotlin login overrides compiled against the final engine.

Acceptance includes first-burn save/relogin, interrupted ingredient mixing, no duplicate initial bank grant, restored native HUD after character creation, one-way mine entrance, optional Iroh conversation, repeat gathering without progress regression, departure bank merging, retained item metadata/equipment/metal bank, and atomic refusal of overflowing bank conversion. The admission combat fixture raises stats only after separately asserting ordinary fresh-account defaults, to bound test duration; production code does not raise combat stats.

Detailed supporting records:

- `../tools/tutorial-island/release1/ui-results.json`
- `../tools/tutorial-island/release1/journey-results.json`
- `../tools/tutorial-island/release1/gradle.log`
- `../tools/tutorial-island/release1/paths.log`
- `../tools/tutorial-island/release1/cache-preflight.log`
- `../tools/tutorial-island/production-delivery.txt`
- `../tools/tutorial-island/gathering-research.md`
- `../tools/tutorial-island/support-audit.md`

## Deployment

Frozen/deployed engine SHA256:

`2B20AF4B23BE7497C16A515C6E3B05639E8D259539931B783192AE64F6E322C3`

The workspace server alone was restarted; the game client was left open. Server PID25664, created2026-10-01T00:13:01.764658Z, owns127.0.0.2:43650. Process identity, listener and deployed hash were checked at00:13:44UTC (19:13Chicago time on30September). The frozen artifact, compiler logs and deployment record are in `../tools/tutorial-island/release1/`.

To try the onboarding, create a brand-new account. An existing username deliberately retains its current location and progress.

## Follow-up: character-creator button stall

The first live play test exposed a movement-path gap that the initial synthetic button tests missed. Ground/minimap packets were routed directly by Session before the tutorial's ordinary interaction gate. A background click moved the character one tile, invalidating the creator's retained origin; Done and Game Mode then rejected their inputs indefinitely. Local client scripts still changed the visible style preview. The tutorial tick checked only whether the creator was open, so it did not recover that stale view.

The correction rejects ground/minimap movement during appearance phase0, clears residual walking/routes and retires/reopens stale creator state. Done and Game Mode remain the original native controls. Narrow final-control logging now records the interface, option, slot and ownership result for future live diagnostics. Existing stuck accounts can reconnect at their saved location and complete creation without being reset.

The new encrypted-session regression fails against the original frozen release1 and passes against corrected release2. Admission coverage is now154 checks/12 encrypted inputs, including background movement refusal, Game Mode before and after stale-state recovery, Done/HUD restoration, and a pending creator saved at3799,4259 then reopened through ordinary saved-profile admission. All seven packaged tutorial suites pass4965 checks in total. The3388-test regression suite again has0 failures,0 errors and2 skips; strict cache preflight and rebuilt Kotlin login overrides pass.

Corrected runtime SHA256: `C553A022F1FDFAEE6BF7B954F13D305CDE489F69C65308E060A95987F1FEAE2C`. Server PID33728 was started2026-10-01T00:49:10.074263Z and its127.0.0.2:43650 listener and deployed hash verified at00:49:29UTC (19:49Chicago time on30September). Release evidence is under `../tools/tutorial-island/release2/`; the failing original replay, corrected resume tests and native button audit are under `../tools/tutorial-island/creator-fix/`. This establishes the reproduced server-side fix; a live client retry remains the final visual confirmation.

## Follow-up: tree canopies, fishing facing, and ordinary doors

The next live play test reported three presentation/movement bugs. Successful chopping replaced the ground-level trunk but left its separate plane1 canopy intact. The object view also discarded all off-plane mutations, so removing that canopy only in World would still not update the ground-level client. The correction pairs all84 authored island trees with their exact original upper objects, removes the matching crown on a successful chop, and restores trunk and crown together after14ticks. Only those exact authored canopy placements are admitted through the existing native object publisher to ground viewers. Cancelled chopping leaves both intact; replacement objects are not overwritten. The97 resource pins include the39 crown definitions and three map-location files.

Tutorial fishing now releases its persistent face-entity target on completion and cancellation when that target is still owned by the action. It preserves a later different actor's facing and walking does not reattach the fishing target.

All four tutorial doors and both double gates now use the ordinary object swing, real collision changes and normal checked walking steps. The former direct position jump is removed for these passages. Both leaves of each gate open and automatically close; reverse crossings work, including the immediate outside tiles of the first and finance doors. The separate-map ladder transitions retain their existing behavior. Tutorial lesson requirements still reject premature opening. Open objects/collision are shared world state, as with the server's ordinary doors; this change does not introduce per-player scene isolation.

Each reported defect is reproduced against frozen release2 before its fix. The new door suite verifies356 assertions through encrypted clicks, actual cache walls, per-tick movement without teleport flags, native removal/add packets, both directions and timed collision restoration. Presentation adds28 checks covering all84 cache pairs, upper-plane packets, late viewers, regrowth, cancellation, unrelated-plane filtering, replacement preservation and facing cleanup. All nine packaged tutorial suites pass5349 checks against the same frozen release3 jar. The full regression suite again passes3388 tests with0 failures,0 errors and2 skips. Rendered/audio behavior still needs the user's live client confirmation.

Frozen release3 SHA256: `D3776F10F6B34DFB83E223734117C8AC397B5A6347E715B60CFF5FD6AFA29733`. Packaged test evidence is in `../tools/tutorial-island/release3/`; failing-original door and presentation replays are in `../tools/tutorial-island/world-fixes/` and the presentation baseline logs under `../tools/tutorial-island/`.

Release3 deployment verified2026-10-01T01:07:44UTC (20:07Chicago,30September): serverPID23872, created01:07:20.375719UTC, owns127.0.0.2:43650 and matches the frozen hash above. Strict cache preflight and Kotlin override build passed. Vulkan clientPID30352 reopened for continued play testing. Existing saved tutorial progress is retained.


## Follow-up: permanent combat block at the final Home Teleport

The completed rat fight retired the native attack entry but retained the player's `attackedBy` reference to that NPC. Home Teleport deliberately refuses both an active attacker reference and an unexpired cooldown, so waiting did not clear the refusal. This was not a countdown or tutorial-stage failure.

Ordinary NPC death now clears only attacker references that still point to the exact dying NPC. This includes secondary/splash victims and contributors, without erasing another creature's ownership. The same identity-based cleanup covers cancelled attacks before the first swing and secondary encounter retirement. Both combat timestamps and the Home Teleport admission/cooldown rules remain unchanged.

The extended admission regression retains an actual rat fight's state, advances to the final lesson checkpoint (the tutor chain remains separately covered by FlowAcceptance), waits for cooldown expiration, sends the encrypted lodestone-map/Lumbridge clicks, and verifies real Home Teleport arrival, tutorial-item conversion and saved completion. Frozen release3 reproduces the user failure at phase41 after the cooldown expires. The corrected replay passes159 checks/14 encrypted inputs and reaches3233,3221 without relogging. Added combat regressions reproduce five failures in release3 and all39 melee tests pass against the corrected overlay. Evidence: `../tools/tutorial-island/exit-fix/` and `../tools/tutorial-island/combat-fix/`.

Frozen release4 passes all5354 tutorial acceptance checks and3393 regression tests (0failures,0errors,2skips). The actual packaged admission test includes rat combat through the saved mainland arrival. Release4 SHA256: 21A40FB41A769A7A5D0BE90A4BD6BAAD0BE72C5DF3695C917176BB5FE379F1AE. Evidence is in tools/tutorial-island/release4.


Release4 deployment verified2026-10-01T01:24:27UTC (20:24Chicago,30September): serverPID14372, created01:24:10.049456UTC, owns127.0.0.2:43650 and matches the frozen hash above. Strict cache preflight and Kotlin overrides passed. Vulkan clientPID31872 reopened. Saved tutorial progress remains in place for retrying the final teleport.

