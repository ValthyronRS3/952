# Bank preset backend checkpoint — 2026-09-19

The backend provides18 persistent reference-only inventory/equipment templates in optional feature tag13. Each saved slot stores an item ID, amount and, only for modified items, its UUID selector. It stores no item attributes, charges, perks, experience or other economic payload. Preview arrays are detached. Saving, removing a template entry, resetting and toggling sections never move real items.

Loading selects the current matching item instance, preserving its latest typed metadata. An ordinary selector cannot take a modified same-ID item; a missing or duplicated UUID refuses the whole load. Modes0/1/2 use saved flags/inventory only/equipment only respectively. Disabled containers stay untouched and do not secretly fund the requested load. Both saved flags may be disabled; loading then explains that no parts were selected.

The container plan stages inventory, equipment and bank together. It normalizes verified reciprocal current-cache bank-note links, preserves requested noted/unnoted output identities, checks real item totals, and determines capacity from the final state. A full bank can swap one stored row for one returned row without needing a temporary extra slot. Modified returns refill existing zero placeholders. Existing placeholders and the bank's leave-placeholder preference are preserved. Integer overflow, missing quantity, unsupported state or wrong wear slots refuse atomically.

Before publication, the backend checks equipment requirements, supported gender/models, conflicts and removal policy, plus controller item/equipment policy. It repeats channel/activity/location, template, bank-availability and equipment checks after callbacks. The one-use plan then rechecks original object references and nested typed values in all three containers and verifies item conservation. Unchanged inventory/equipment slots and unchanged bank rows retain their live object identities. No policy callback occurs between final validation and publication.

Storage uses a versioned bounded sparse selector encoding under the existing feature field/total caps. Malformed, duplicate or trailing data fail closed. A capacity failure preserves the previously saved templates and every real item. Very large collections of distinct modified selectors can hit the existing16KiB field or24KiB shared-feature cap; saving then refuses clearly rather than truncating.

Validation:
- `top50-bank-presets-junit.txt`: PASS57 tests (15 new preset tests plus existing item-state and bilateral-transfer regressions).
- `top50-bank-presets-placeholder-red.txt`: the new full600-slot-bank modified-placeholder case fails against the prior code, then passes after the refill fix.
- These tests cover exact UUID/current XP preservation, no same-ID substitution or cloning, each container's stale identity/nested state, disabled-section isolation, notes, final-state integer/capacity limits, placeholders, replay, closed sessions, forged staged value, detached previews and feature bounds.
- Current native517 UI and encrypted full-cache acceptance are owned by the parent task; its results are reported separately.

The backend deliberately requires the complete requested loadout to be available. Familiar presets, inexact modified matching and preset naming are outside this slice.


## Native Return to Bank fix - 19 September 2026

The root agent's signed-in client check opened the preset editor through 517:119, slot 0. Overwrite303 succeeded and the saved preview rendered correctly. Clicking the visible Return to Bank button sent **517:86, option 1, slot -1, item -1**, but left the editor visible. The previous acceptance covered only editor Close310 and therefore missed this distinct control.

The current pinned cache confirms component86 has the Close operation, a 6233 onLoad hook labelled Return to Bank and the 13941 onOp hook. Its definition was already pinned in bank-presets-950.json. Native950BankPresetUi omitted86 from its event/control lists and switch; the fix adds it alongside310 to clear editor varbit39433 and publish the transfer view while preserving the same mounted bank. No Native950Interactions edit was required.

The new exact encrypted Return click first reproduced the failure against the shared pre-fix helper. After the fix, Native950BankPresetsAcceptance passed **235 assertions** across all 18 preset slots, with additional coverage for the actual cache button, malformed slot/item/operation claims, the unchanged bank mount, item and selector conservation, repeated Return, reopening through the quick preset control, and stale Return after bank closure. Logs: logs/top50-bank-presets-return-before.log and logs/top50-bank-presets-return-acceptance.log.

The ordinary Native950BankAcceptance regression also passed with the corrected helper: **104 encrypted inputs, 79 movement/entity ticks and 4,904 parsed encrypted frames**. Log: logs/top50-bank-return-regression.log. Both edited Java files retained CRLF. These checks used an explicit JDK8 isolated helper/acceptance output ahead of the current shared runtime classes; no build, deployment or restart was performed by the fixing agent. The root subsequently built and deployed the combined release; the successful final live Return-button and relogin observations are recorded below.


## Final deployed Return and preset relogin visual check - PASS

After the final combined build was deployed and the server restarted, the root signed back into World1. Preset1 still displayed1,000 coins,5 logs and5 shrimp. Clicking the visible Return to Bank control sent the actual517:86 action and immediately restored the normal bank grid, with inventory intact and the bank still mounted. This completes the previously pending deployed-button and saved-preset visual checks for that sequence. The final shared suite passed1,943 tests with zero failures/errors and two existing skips; the deployed jar and runtime identity are recorded in top50-root-2026-09-19.md.
