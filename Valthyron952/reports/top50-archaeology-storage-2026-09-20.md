# Archaeology material catalogue - 20 September 2026

Roadmap#26 UI foundation: the workbench menu's View stored materials now opens the cache's actual read-only material catalogue477 rather than printing lines in chat. It uses current category headings, item icons, quantities, tooltip/detail popup and scroll layout. It does not claim interactive material transfers, collections, relics or mysteries are complete.

## Independent cache evidence

`tools/generate_950_archaeology_storage_ui.py` derives22 complete components,47 material identities and89 raw cache pins. It records scripts and component fields in `protocol-analysis/archaeology-storage-ui-950-evidence.json` and pins in `resources/native950/archaeology-storage-ui-950.properties`.

Interface477:2 onLoad14949 and invTransmit14950/container885 both call14952. The renderer14953 excludes tutorial items49444/49445 and groups the45 ordinary materials. Script14955 reads each count by item identity from885. Script14956 displays the selected material's information;14958 only closes that detail. Main Close11 is static op1 with mask2 and script29. No invented withdrawal event is enabled.

The historical64 saved slots have append-only order; the cache enum14058 has a different order. `Native950ArchaeologyStorageUi.publish` resolves each ID back to its saved slot and emits exactly45 cells into885. Tutorial materials remain saved and reachable through existing workbench withdrawal choices; their absence from the catalogue is authored client behavior. No save format, material balances or capacity/unlock policy changes.

The current cache also contains interactive interface660, but its deposit/withdraw grid and capacity upgrades are a separate contract. This pass deliberately leaves existing transfer/restoration choices in place. The [RuneScape Wiki material storage page](https://runescape.wiki/w/Material_storage_container) distinguishes container interaction and remote viewing; the native cache supplies the implementation identity.

## Lifetime and verification

The view belongs to the exact active channel and central host1477:735. Source changes refresh885 without remounting; Close11, walking, death and logout retire the owner. A replacement window at that host is preserved. The close-modal echo grace matches other native central windows; the detail close remains local. Forged catalogue item clicks cannot move items.

Red before integration: `logs/top50-material-catalogue-before-2026-09-20.log`, real encrypted workbench object and menu choice failed to mount477. After hooks: `logs/top50-material-catalogue-after-2026-09-20.log`, PASS161checks/9encryptedinputs. The acceptance independently decodes full inventory885 frames, checks all45 identities and quantities above255, live updates, empty cells, no mutation on forged controls, malformed/exact close, close echo/settled close, walking, death and replacement ownership. Actual current cache, original world loop and ISAAC transport; no player files changed.

Independent review confirmed component/script mapping, stable saved-slot remap and replacement cleanup. Shared release and signed-in rendering results will be recorded after integration.

## Shared deployment checkpoint

Deployed20September2026; full shared suite1,998tests,0failures/errors,2existing skips. Cache preflight and lobby build pass. Current jar SHA256:80AF46A4C663205DFC7178E37C8F88C899D3DF56E6D25D5C5514D765129285DF. This feature passed actual-cache shared acceptance under logs/top50-shops-life-shared-; final navigation-only rebuild leaves its feature class/resource bytes unchanged. Full release evidence and limitations: HANDOFF-TOP50-SHOPS-LIFE-2026-09-20.md.

Final signed-in z/z check passed real workbench -> View stored materials, categories/icons/empty quantities, scroll to Zarosian group, Third Age iron detail, local detail Close, main X and normal walking. Nonzero counts remain acceptance-tested. Common development teleport now loads destination collision first; archaeology3356,3394 is live-verified.
