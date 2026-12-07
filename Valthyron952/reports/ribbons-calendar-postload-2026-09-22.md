# Native950 Calendar post-load repair

Live evidence before this change: the Calendar showed 25Feb2002–3Mar2002 and template Entry cards, although the server footer was present.

The paired cache establishes: interface1284:0 onLoad is18867(0);18867 calls18958;18958 reads15113 and stores Monday in client variable7418 before calling18883.15113 clamps client day to3079/6601 selected by12477.18892 formats the displayed week from7418.18908 draws event cards under1284:29; the20 optional event identities in18916 require-1 for absence. Date variables and a script were previously sent in one batch; the script could observe their previous values before the native variable update and deferred onLoad completed.

The helper now primes both date domains, all optional event identities, and7418 explicitly, then performs one delayed native18867(1) initialization after three world ticks. Further ticks send nothing, so Previous Week/Next Week/Today remain native operations. Callbacks are tied to the opening thread, connection and current1284 management mount; replacement/closure cancels them. The event-card container29 stays hidden because cached retail schedules are not local server events. Weekday headings, grid and navigation remain native.

Required integration: call Native950CalendarUi.tick(player) beside the other world/UI ticks. Existing opened(player,menu,page) hooks remain. No additional close/logout hook is required.

Validation:
- tools/verify_950_calendar.py: PASS65paired-cache fingerprints and explicit opcode/component contracts.
- Native950CalendarUiTest: PASS3tests, including epoch/leap-day checks and12000dates of native modulo-week equivalence.
- Native950CalendarAcceptance: PASS36checks,5encrypted950operations,343decodedframes. Checks date/selected-week values, all20empty event identities, immediate-vs-delayed script order, exactly one redraw, page replacement/reopen/close safety.

These automated checks validate server lifecycle and wire output; root must verify actual Calendar rendering after deployment. Native script execution is not emulated by the packet fixture.

## Final rendered verification

PASS in deployed final Vulkan client: initial week 21 Sep 2026 through 27 Sep 2026, no template Entry cards, accurate local empty-state footer. Next Week changes to 28 Sep through 4 Oct; Today returns to the current week. The native calendar remains usable after the one delayed initialization. Final combined build 2,528 tests, zero failures/errors, two skipped.
