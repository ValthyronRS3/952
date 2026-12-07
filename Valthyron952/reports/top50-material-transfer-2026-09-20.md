# Native Archaeology material transfer660 — 2026-09-20

This adds the actual cache-authored material transfer screen to existing Archaeology storage. Ordinary material containers open660 on Store; Deposit all remains a direct transaction. The workbench also offers Open material storage after its existing choices. Read-only catalogue477 remains available separately.

## Contract

The paired950 cache binds inventory93 to660:19, material885 to660:26, Close14, Withdraw All28 and Deposit All30. Generic scripts9237/9239/12092 create direct container-slot children with operations1/5/10/All/X and Examine. All45 ordinary client identities are remapped by item ID to the historical append-only saved64-slot material array. The new generator pins111 assets and records the component/script evidence in protocol-analysis/material-transfer-950-evidence.json.

Existing local full45-type access is preserved. Current cache script14683 computes min(45,30+5*upgrade); the view publishes capacity varbit47022=3 while open and restores the existing variable on close. This is an explicit local policy, not an earned qualification or a saved purchased upgrade. Research is hidden because its system is not implemented. Tutorial Imperial iron49444/Purpleheart wood49445 remain managed through the existing workbench menu;660 does not silently deposit them into invisible rows. Notes and modified instances are refused, not stripped or converted.

## Transactions and lifecycle

One staged inventory exchange commits with saved material balances after checking selected identities, amounts, exact inventory instances, storage before-values, owning container/channel, controller, origin, stationary reach, current action and exact UI ownership. All callbacks run before publication; a reentry guard prevents nested transfers. Partial withdrawals preserve surplus, deposits cannot exceed signed-int storage counts, and unsupported items stay carried. Existing workbench deposit/withdraw and restoration now use the same guarded publication boundary. A cancelled/replaced restoration cannot consume materials or grant the artefact/XP.

X prompts retain the exact clicked claim and expire after100ticks. Count replies reject stale inventory/storage/controller/owner state. Escape cancels the pending request; replayed counts cannot transfer. Walking, death, logout, settled Close-modal and parent replacement retire owned state. An old screen must not close a replacement window.

## Validation

A pre-change actual encrypted Store click reproduced the missing660 screen. The expanded isolated real-cache acceptance passed **2,769 checks, 605 encrypted inputs and 4,475 independently framed outputs**. Evidence: `logs/top50-material-transfer-acceptance-2026-09-20.log`.

Every one of the45 ordinary enum slots performs both withdrawal and deposit using1/5/10/All/X. Independent885 decoding checks the actual native slot order against append-only saved balances, including wide integer counts. Further regressions cover Deposit/Withdraw All, full and partial backpack capacity, integer storage cap, forged items/slots/options, same-ID source replacement, changed stored stock, expired/overflowing/zero counts, Pause and stale Count, CloseModal, exact Close and replacement-window preservation. Tutorial materials and notes remain carried in660; the legacy workbench route still deposits and retrieves both tutorial types.

Controller tests exercise canDelete/canAdd veto, controller replacement and nested transfer attempts; source-instance replacement, callback stock mutation and exact View replacement invalidate stale work. Actual restoration has a successful product/XP control and a callback forceStop case preserving all inputs and stored materials without product or XP. A disposable actual profile is captured, written and reloaded to verify matching backpack/material balances.

Compilation explicitly included the current `Native950Interactions`, `Native950Archaeology`, `Native950MaterialTransfer` and acceptance sources against isolated quest/combat dependencies and the shared runtime classpath. No shared Gradle build, service restart or live UI operation was performed by the acceptance agent. Acceptance source is frozen; integrated build/acceptance and deployed rendering remain for the root release pass. Original acceptance and this report revision are backed up under `backups/top50-material-transfer-acceptance-2026-09-20/`.

Mechanics reference: https://runescape.wiki/w/Material_storage_container . Its cached capacity table is older than the paired client's30/35/40/45 capacity script; client identities/layout/capacity are taken from this project’s cache.

## Final shared release and live client check

Root integration completed after the isolated acceptance above. Final material acceptance passes **2,770 checks,605 encrypted inputs,4,476 independently framed outputs** in logs/top50-quest-materials-final-Native950MaterialTransferAcceptance.log. The shared suite contains2,011 tests, zero failures/errors and two existing skips; related archaeology, restoration, production, bank and economy acceptances also pass. Deployed jar SHA-256: `458230C69429E53A9116E86B264958780C8D71760CD4C4DD276AC0FB0FCFF168`.

The native client with disposable test account z passed empty660 rendering, Deposit-5 of five Third Age iron, Withdraw-X of3, both All buttons and a repeat right-click Withdraw-All of the final stack. Counts and backpack contents matched at each settled step; unrelated coins/logs/shrimp remained carried. Close and normal walking afterward passed with the world visible. A header drag did not move the window, so repositioning is not claimed tested successfully; it did not corrupt rendering. Primary account x remained unchanged. Full release evidence and runtime details are in HANDOFF-TOP50-QUEST-MATERIALS-2026-09-20.md.
