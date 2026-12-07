# RuneMetrics native row controls, 2026-09-22

Native950RuneMetrics now owns actual session XP/combat/drop/loot counters plus the native Add, Hide, Remove, Reset-row and Reset-all controls. Version3 of feature tag28 retains version1/2 counters and history; it adds bounded row preferences and independent per-row XP reset baselines. Default display is Total XP, Combat, Wealth; new trained skills appear up to six XP rows unless manually hidden/removed. The graph cumulative XP feed remains independent of visible rows and per-row resets. Unsupported target ETA is absent instead of negative seconds (which the native formatter displayed as <1m).

## Cache and transport derivation

- script11495: mode2(1681) label parents30/24/18 for XP/Combat/Wealth; mode1(1588) parents27/21/15. Script11497 creates exactly one label child per stored telemetry column ordinal, including a hidden placeholder. These label slots are NOT the composite grid cell index.
- script12598: op1 pins client-locally; op5 sends the row to the graph; op6 Hide,7 Remove,9 Reset-row,10 Reset-all fall through as real IF_BUTTON operations. Ops2/3/4 redirect the native skill-target controls; no fabricated targets are stored by this adapter.
- script11492 Add invokes popup1477:896 with enum9734; keys0Total,1..29 skill keys,30Combat Total XP,31Wealth,32Combat. Shared popup choices are accepted only while the Metrics owner is mounted and the pending selection is live.
- scripts12284/12285 map enum9734 key31 to grid3/key1 and key32 to grid2/key1. Script12280 explicitly hides grid2/3 key0 (and grid4); key0 remains the native graph source. Thus summary row ordinal1 is deliberate, with ordinal0 a hidden label placeholder. Keep source0 when removing visible summary1.
- packet185 declares the ordered layout; packet130 only updates existing positions. Add/Hide/Remove send a new full185; ordinary observations and row resets send130. Integer.MIN_VALUE means an absent cell in both writers; clearing a previously present field requires full185 (ETA is always absent here).
- script12305 initializes client graph history once;12306 samples while varc5153 is1. Native12309 reads cumulative XP from grid4, damage from grid2/key0/22, wealth from grid3/key0/36. Sampling and display history are native; no invented account history is published.

## Verification

Isolated JUnit: Native950RuneMetricsTest, 11 tests pass (literal185/130 frames, absent ETA, row mapping, individual resets, v2-to-v3 migration, bounded history and overflow). Encrypted integration: Native950RuneMetricsRowsAcceptance, 28 checks and17 real encrypted950 operations pass, including refusal of hidden graph ordinal0 and operation on the visible summary ordinal1. Cache fingerprint generator now pins244 exact assets.

Evidence files: ribbons-metrics-rows-junit-2026-09-22.txt and ribbons-metrics-rows-acceptance-2026-09-22.txt.

## Deliberate limits

Pin/unpin is native client-local and is not saved across a layout rebuild/relogin. Targets remain under the existing skill-target handler; ETA stays absent until the server has an authoritative target and rate. Loot history remains the most recent32 distinct item IDs, and item values use current cache definitions. No client, character file or running server was modified by the disposable acceptance fixture.
