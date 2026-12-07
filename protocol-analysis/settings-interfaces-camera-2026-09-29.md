# Interfaces and Camera settings pass — 2026-09-29

## Result

Audited all **133 unique setting structures** reachable from current DB31 Interfaces (3513) and Camera (3515): 125 Interfaces rows and all 8 Camera controls, including 12 headings and 8 mobile-only rows. The exact per-row ledger is `tools/settings-pass/interfaces-camera/coverage-2721.json`.

Implemented a cache-pinned Camera helper and integrated its fallback/range contract into the shared Gameplay setting store. Native controls now reach the shared saved preference state through their actual checkbox, enum-selection and slider protocols. Added native Legacy Options navigation. Edit Mode and sharing service actions report their current unavailable service instead of silently storing an ineffective claim. No cache or client was edited and no server was deployed or restarted.

**PASS, exit 0:** expanded `Native950InterfaceCameraSettingsAcceptance`, 16,109 checks, 89 encrypted inputs, 5,297 decoded frames. This used the coordinated runtime dependencies with the five latest Settings/GameSettings/Session/helper/acceptance sources narrowly compiled ahead of them, plus current resources. It included a real `Native950Session` checkpoint and relogin from a disposable save directory. Log: `tools/settings-pass/interfaces-camera/acceptance-slayer.log`. The earlier camera/interface-only run also passed against fresh coordinated production classes: 15,811 checks, 79 encrypted inputs, 5,211 frames (`acceptance.log`).

## Camera controls

| Native setting | Struct / UI365:19 row | Current binding | Range / native fallback | Verified path |
|---|---|---|---|---|
| Camera mode | 41773 / 7168 | VARBIT19949 | enum14576: 0 Modern, 1 Classic, 2 Freedom, 3 Freedom Classic | Native opcode124, selected enum key; server variable persisted |
| Zoom sensitivity | 4195 / 7169 | VARC6565 | 0..350 / 175 | Native local slider plus server notification and saved-only restoration |
| Lock zoom | 41772 / 7170 | VARBIT19926 | 0..1 | IF_BUTTON1 and server variable |
| Camera shake | 1449 / 7171 | VARBIT34078 | 0..1; raw1 disables shake | IF_BUTTON1, param7524 inversion |
| Keyboard horizontal | 41766 / 7424 | VARC2827 | 100..250 / 175 | Native local slider plus saved-only restoration |
| Keyboard vertical | 41767 / 7425 | VARC2828 | 70..200 / 135 | Native local slider plus saved-only restoration |
| Mouse horizontal | 41768 / 7426 | VARC2829 | 4..24 / 14 | Native local slider plus saved-only restoration |
| Mouse vertical | 41769 / 7427 | VARC2830 | 3..23 / 13 | Native local slider plus saved-only restoration |

The five VARC fallbacks come from actual CS8764. It replaces **only invalid** local values with midpoints and preserves every valid value, including zoom0. They are read fallbacks, never permission to overwrite an unsaved client's preference. CS2990 applies slider changes locally. The server restores a VARC only after an actual setting has been saved for the character.

CS2830 passes param7519 and param7520 as absolute minimum and maximum. CS10451 creates `(maximum-minimum)+1` children. CS10450 sends the selected offset. Therefore keyboard horizontal is100..250, not100..350. This independent finding corrected the shared catalog range derivation, including Revolution1..14.

## Native transport evidence

- Checkboxes: CS5590 unpacked category/index using normalized opcodes05e6/0193. Current native handlers1401f5b10 and1401f5ab0 only unpack row IDs; they neither save variables nor send setting values. CS2991 has special client-local renderer cases but does not set Camera mode/lock/shake. Those require server acknowledgement variables.
- Sliders: CS10424 builds temporary value children on365:20. CS10451 first selects the setting row on365:19 and invokes op1; CS10450 selects value child `value-minimum` on365:20 and invokes op1. Normalized03e8 maps to current003c, handler1401ed9b0→1401d40d0→1401a93e0. This is the real ordinary interface operation path. The shared implementation binds the pending setting to its channel and saved snapshot, consumes it once, and clears it on page changes/other edits.
- Enum dropdowns: CS5591/5181/7909 use component value notifications, current opcode124, gated by IF_SETEVENTS bit24. The callback contains the selected enum value, not an assumed ordinal. Camera enum14576 has exact keys0..3. Deselect and key4 are rejected by the acceptance.
- Color palettes: CS2830's type9 server-facing control is365:19. CS3069's365:18 argument is a local preview target. Palette children are365:0, with the enum index as their slot. CS3082 normalized008f changes component colour; it is **not** a count/value network emitter. Root received the corrected pending-row→palette-index contract for the shared implementation.
- Numeric controls: types1000/1001/1002 map exactly to static365:29/35/41, respectively, op1, slot-1, native label `Enter Number`. Their three structures are41749 Buy warning,41750 Sell warning,41696 Loot beams. CS2831 only draws and formats the existing value; root owns the native amount input callback integration. No replacement menu was introduced.

Reproducible inputs and native disassembly are saved under `tools/settings-pass/interfaces-camera/`: `scripts.txt`, `slider-setter.txt`, `slider-transport.txt`, `native-operation.txt`, `camera-initializer-8764.txt`, `default-setters.txt`, `ui-inputs.txt`, `extended-inputs.txt`, and `numeric-commit.txt`. The read-only full script scan found Camera VARC setters only in CS2990 and CS8764.

## Interfaces coverage and limits

The shared catalog/store handles the directly bound interface preferences; the acceptance specifically exercised interface lock, slim headers, hidden headers, fullscreen dialogues, mouseover tooltips and transparency, including restoration. Inventory destruction/drop/PIN consumers are owned by the drop/social agent. Buff-bar settings overlap the combat agent's category work. All rows, including these overlaps, remain in the coverage ledger.

Legacy Options row8202/struct4291 now focuses Additional Options category7 and Legacy Options section47 using verified bits42102/42101. Row8201/struct41740 Edit Mode and rows9216..9218 layout/action-bar sharing return clear service status and do not commit pretend functionality. User-requested interface layout save/restore is a separate queued task; this pass does not claim it is implemented.

Doomsayer warning structures with param7538 are gated counters. CS2526 reads CS12835(warningId), checks the counter against6; CS2523 disallows changing the setting before that threshold. They must not be converted into ungated boolean preferences. Guidance41739 now uses the verified inverted bit20986 binding; both values passed the native acceptance. The mobile-only renderer/haptic/Game clock visibility controls are excluded from the desktop control path.

Slayer counter41734 is implemented as a compound native setting: enum10750 values0..4 mean Off, top-right, bottom-right, bottom-left, top-left. The shared store persists that ordinal; the owned `publishSlayer` writes bit28385, mounts current UI1639 on layout1031's verified wrapper1477:673 (enum7716→struct31711), explicitly unhides that bootstrap-hidden wrapper, and invokes native CS13686(ordinal). CS8138/8139 preserve the other native layout parameter while changing the corner. Off closes this counter only and hides its wrapper. The helper does not mutate legacy Slayer tasks or use legacy UI/string fallbacks. The final wrapper visibility correction adds native IF_SETHIDE wire assertions for all corners, Off and login; its final validation is coordinated in the combined Settings build.

The current counter's CS7469 names VARP185 through enum1563; CS9031 reads the count from VARP183; CS13526 reads points bit9071; CS13527 reads streak **VARP10077**, rather than the obsolete legacy bit9074. The session tick diffs the actual `Native950Slayer.State`, so assignments, kills, extensions and cancellations update the displayed values. Native acceptance covers all four position-script packets, Off/unmount, invalid and deselected dropdown values, task decrement/completion, and a saved corner with17 remaining restored after real logout/login. This pass covers the Slayer display and position setting; it does not add Reaper task or collection-log gameplay. Evidence: `slayer-counter.txt` and `slayer-position.txt`.

The acceptance validates cache hashes, server routes, encrypted packet bytes and saved state. It does not observe a live native client rendering or physical mouse gesture. Native behavior claims are grounded in the exact current cache script chain and current executable handlers, not a screenshot assertion.

## Files

- `Valthyron952/game/com/rs/game/player/client/Native950InterfaceCameraSettings.java` — ranges, native fallback values, client-initialized classification, compound Slayer counter publication/live refresh and pin verification.
- `Valthyron952/game/com/rs/game/player/client/Native950InterfaceCameraSettingsAcceptance.java` — native encrypted input, lifecycle, negative routing, full-save/relogin and malformed-state tests.
- `Valthyron952/resources/native950/interface-camera-settings-950-pins.properties` —116 exact cache pins.
- `Valthyron952/game/com/rs/game/player/client/Native950Settings.java` — scoped Legacy Options navigation, action/sharing feedback and native action masks (coordinated edits with root).
- Shared `Native950GameSettings` integration is root-owned.

Pre-edit backup of `Native950Settings.java`: `backups/settings-interfaces-camera-20260929/Native950Settings.java.before`. Before the Slayer extension, existing helper/acceptance/pins were backed up under that directory's `slayer-counter/` subdirectory. All prior ability/boss changes are preserved.
