# Next-agent handoff - TOP50 audit, 20 September 2026

## Start here

Work in **<project>**. The user wants the original `ROADMAP-TOP50.txt` implemented, with its explicit **#49 DO NOT ATTEMPT** exclusion. This handoff accompanies `ROADMAP-TOP50-AUDIT-2026-09-20.md`, which compares every one of the50 original goals to current production routes and evidence. Read that audit before deciding what to port next.

This final turn was an AUDIT AND DOCUMENTATION turn only. It made no gameplay edits, save writes, cache changes or runtime changes. No builds/tests were rerun; existing results and actual source routes were inspected. The latest implementation release is described in `HANDOFF-TOP50-QUEST-MATERIALS-2026-09-20.md`. Older handoffs contain historical states and should not override this audit.

Snapshot: **8 bounded/core capabilities implemented,32 partial,7 original systems unimplemented,2 research/blocked,1 excluded**. These are not effort percentages or a claim that eight entire retail systems are finished. The full matrix explains every boundary.

## Immediate next work: fix disconnected existing content first

The audit found four helpers/data sets whose presence was being mistaken for working native behavior. These are findings to address, not changes already made:

1. **World-item spawns (#14, also #15 eggs).** `Native950WorldSpawns` has1,007 rows but only `tools/npcplace/WorldSpawnsProbe.java` calls `populateRegion`. Normal `Native950World.drainSpawnRegions` omits it. Trace native ground-item publication/scheduling before connecting it: a legacy ground-item insertion alone may still fail to produce native visible/pickable items. Start with real region entry, packet-visible egg/item, pickup, respawn, re-entry and duplicate prevention. Finish the natural Cook ingredient chain, including eggs. Retain exact IDs, item ownership and thread confinement.
2. **Dialogue catalogue (#6).** `Native950Transcripts.talk` and `Native950TranscriptD` have no production entry; tests only check catalogue lookup. Add a safe native Talk fallback after explicit banker/quest/shop/skill handlers and valid approach. Preserve controller, session, exact-NPC, movement and modal ownership. Prove a real encrypted NPC click and subsequent Continue reaches the correct transcript, and does not replace existing quests or replay after logout/replacement.
3. **Spirit Trees (#21).** Current pagination tests directly instantiate a dialogue. Entry calls are in legacy ObjectHandler; native object routing does not reach them. Bind actual tree options and travel through existing guarded native transport/navigation. Test real tree-click to arrival, paging, forged/stale selection, obstruction and return. Other ships/carpets/ferry/canoes already work.
4. **Restoration portents (#27).** `Native950Portents.restore` is uncalled. Its LP/engine-HP comment and legacy heal path need review; table tests are not behavior tests. Only the explicit ordinary LifeSigns pair is currently proven. Do not accidentally double-consume or double-heal when wiring another family.

Two additional correctness checks should precede expansion:

- **Modern dinosaur max-hit units (#11), suspected static defect.** `Native950ModernAreaAcceptance:59,230` expects Feral maxHit1224, `Native950NpcCombatCatalog:107` passes it through, `Native950MeleeCombat:445` scales the roll, and `Native950Hits:17,68` turns engine damage into displayed LP at10:1. This appears to permit about12,200 displayed LP against an intended1,224. Reproduce with deterministic real combat plus independently decoded hit output before normalizing; do not globally divide unrelated legacy data. The exact Restless Ghost warlock adapter is separate and was deliberately tested for sub-ten engine damage.
- **Druidic Ritual saved states (#13).** `status` accepts any stage>=8 as complete and flags are masked with&7. The intended path uses stages0/2/8 and flags1/2/4. Add strict per-quest malformed/unsupported-state tests without rewriting unrelated saved progress. Restless Ghost uses varp2324; its completion does not finish the broad varbit-quest milestone.

Then take one bounded next feature: **#26 collection hand-in/completion/rewards**, followed by relics/mysteries separately. Native material477/660 is implemented but is NOT the original collections/relics/mysteries goal. Broader useful infrastructure is #9's action-bar/ability contract and #17's achievement event/reward system. Housing, procedural floors, GE, PvP, clans and individual minigames remain substantial projects. Do not start all at once or claim a catalogue screen delivers gameplay.

## Current release and runtime

Built and deployed engine jar SHA256:
`458230C69429E53A9116E86B264958780C8D71760CD4C4DD276AC0FB0FCFF168`

- Built: `Valthyron952/build/libs/valthyron-952-1.0-UNTRACKED.jar`.
- Installed: `OpenNXT/runtime/lib/valthyron-952-1.0-UNTRACKED.jar`.
- Latest lobby rebuild and paired-cache preflight passed.
- At audit the server **PID17660** is running, listening on **127.0.0.2:80,8950,43650**. Query fresh process identity and `logs/server.pid.json`; never blindly kill a remembered PID.
- **Client is currently closed.** `logs/client.pid.json` still records9160, which no longer exists. Earlier handoff's reopened-client statement is historical. Leave runtime alone until testing/deployment needs it.
- All content is enabled by the launchers. Historical feature/Minimal switches are compatibility arguments only; never disable cache verification to get past an unverified binding.
- Primary x save hash at audit: `A33649C204349B954C4E2A496F158CA041150966517A692ABFBB2D7DD94F4E28`. The x filename under `players/modern950/players/` is `2d711642b726b04401627ca9fbac32f5c8530fb1903cc4db02258717921a4881.950`.
- Existing test account is **z/z**, last position3357,3396,0 at the Archaeology campus; it carries five test Third Age iron49460 in addition to its earlier ordinary items. The user has explicitly authorized local-client authentication with x/x or another local test account. Prefer z and disposable acceptance profiles so ordinary testing does not alter x.

Last implementation batch added The Restless Ghost, manual Punish, expanded ordinary trade eligibility and native material660. The actual client passed Deposit-5, Withdraw-X3, both All buttons, right-click last-stack Withdraw-All, preservation of unrelated inventory, Close and walking. The latest quest/Punish rendering was NOT manually checked. Header dragging did not reposition660; do not report successful relocation.

## Source map and build procedure

This950 tree is a copied project: **root, Valthyron952 and OpenNXT have no usable Git repository** at audit. Do not rely on historical commit hashes, reset/checkout or untracked-file cleanup. Back up exact changed files and compare directly. `C:\Users\developer\Desktop\AstraNXT` / old910 code are references only. Do not overwrite this tree with old source or update `950OpenSource` unless requested.

- Gameplay/session/acceptance MAIN classes: `Valthyron952/game/com/rs/game/player/client/`.
- Input/output wire: `Valthyron952/network/com/rs/network/protocol/modern950/`.
- Core world/region: `Valthyron952/game/com/rs/game/`; legacy content under `content`, `core`, `npc`.
- Kotlin login/lobby handoff: `OpenNXT/src/main/kotlin/com/opennxt/net/login/Valthyron952Handoff.kt` and adjacent overrides. It hands ownership to Native950World/session; legacy handlers are not an automatic fallback.
- Data: `Valthyron952/data`; pins: `Valthyron952/resources/native950`; generators: `tools/`; derivation evidence: `protocol-analysis/`; feature reports: `Valthyron952/reports/`.
- Tests: `Valthyron952/tests/modern947/` is historically named but includes950 tests. Most `Native950*Acceptance` programs live in main sources, not the test folder.
- Build Java: JDK8 at `C:\Program Files\Eclipse Adoptium\jdk-8.0.472.8-hotspot`. Lobby/runtime Java: JDK25 at `C:\Program Files\Eclipse Adoptium\jdk-25.0.1.8-hotspot`.
- Source compiler encoding is ISO-8859-1; most source files use CRLF. Preserve bytes/line endings and avoid whole-file rewrites for small edits.

From the PROJECT ROOT, build and generate current classpath:

```powershell
.\Build-Valthyron952.ps1 -Tasks @('test','jar','writeRuntimeClasspath')
```

This is offline by default and uses the950-local Gradle home. `logs/build-valthyron952.log` is overwritten on each invocation; copy a successful full-suite log before a later jar-only build if its console evidence matters.

Example acceptance invocation (read each program's main/arguments before running others):

```powershell
$roadmapRoot = '<project>'
$roadmapJava = 'C:\Program Files\Eclipse Adoptium\jdk-25.0.1.8-hotspot\bin\java.exe'
$roadmapClasspath = (Get-Content -LiteralPath "$roadmapRoot\Valthyron952\build\runtime-classpath.txt" -Raw).Trim()
Push-Location "$roadmapRoot\Valthyron952"
try {
    & $roadmapJava -Xmx2g '-Dvalthyron.native.verifyCache=true' "-Djava.io.tmpdir=$roadmapRoot\temp" -cp $roadmapClasspath com.rs.game.player.client.Native950MaterialTransferAcceptance "$roadmapRoot\cache"
    if ($LASTEXITCODE -ne 0) { throw 'Material transfer acceptance failed' }
} finally { Pop-Location }
```

The **Valthyron952 working directory matters** for relative data files. Use temporary/in-memory profiles; never point acceptance fixtures at the production player directory. Tests/real-cache probes do not require restarting the live server.

After tests and actual-cache acceptance pass, save/close any active test character and deploy in this order:

```powershell
.\Stop-950Test.ps1
Copy-Item -LiteralPath '.\Valthyron952\build\libs\valthyron-952-1.0-UNTRACKED.jar' -Destination '.\OpenNXT\runtime\lib\valthyron-952-1.0-UNTRACKED.jar' -Force
.\Build-950Lobby.ps1
.\Start-950Server.ps1
.\Start-950Client.ps1
```

Verify built/installed SHA256 equality and cache-preflight/server readiness, then test the native UI. Stop script validates project/process creation identity; investigate a mismatch instead of killing an unrelated process. `Start-950Test.ps1` is the normal combined launcher; `Start-950Client.ps1` alone suffices while this server is already running.

**Stale tooling to avoid:** `Valthyron952/Test-Migration.ps1` still uses target-947.json, Native947 probes and a missing parent Portable-Paths.ps1. `target-cache.json` explicitly describes a947 cache. Root README starts with the obsolete Sep8 bootstrap-only status. Use the950 root scripts, current pins and startup preflight, not those legacy manifests. Earlier sandboxed reads sometimes showed stale data: use explicit950 workdir and the environment's approved fresh filesystem access when required; do not work accidentally in the default AstraNXT cwd.

## Save contracts and preservation

Current save envelope is **schema5, revision950**, with ANXT950 magic and `.950` files. This is separate from **skill-progress layout versions1-6**: v6 only widens ore-box amounts when required; ordinary values retain the v5 layout. Do not confuse either with revision950.

`Native950ItemState`/`Native950ItemStates` preserve typed instance UUID, charges and Invention data. Never strip metadata to make an ordinary-only operation pass. `Native950SaveStore` has atomic writes and paired trade intent/recovery. Economic/structural corruption remains fail-closed; independently bounded non-economic recovery backs up original bytes. The original roadmap's old blanket save-error description predates those fixes.

Optional feature tags are already allocated:

| Tags | Owners |
|---|---|
|1,2,3,4|Mill; death escrow; bank preferences; pets|
|5,6,7,8|Leprechaun; farming extras; Warriors Guild; charge pack|
|9,10,11,12|Metal bank; environment; music playlist; tutorial|
|13,14,15,16|Bank presets; clues; social; life-sign cooldown|

Extension limits:32 fields,16,384 bytes per field,24,576 bytes total; skill-progress cap49,152 bytes. Check the **full captured** feature set before mutation, including auto-captured mill/bank fields. Unknown bounded feature data must survive round trips. Quest progress has its own existing structure; do not allocate a new tag unnecessarily.

Existing authorization includes persistent skill progress and the reviewed ordinary death/reclaim system. Preserve their approved scope and migration safeguards. Before code/deployment changes, copy exact affected files, installed jar, lobby classes and current profiles. Do not restore an older whole-profile backup over later user progress.

Latest implementation backup: `implementation-backup/2026-09-20-quest-combat-trade-materials-115010`. Other feature backups and earlier evidence remain in the previous release handoff. Audit-only documentation originals are under `backups/roadmap-audit-2026-09-20/`.

## Test evidence and quality gate

Retained JUnit XML: **205 suites,2,011 tests,zero failures/errors,two existing skips**. These are audited existing results, not a new run. Two skips are named in the full audit. Twelve final cache/session acceptance logs and their PASS/LIMIT summaries are indexed by `reports/roadmap-audit-2026-09-20-evidence.json`.

The LifeSigns historical failing log is an acceptance timing fixture that predated the shared ability gate; the final4,035-check run passes. The material477 log's statement that660 is pending is stale: separate660 acceptance and live checks now prove it. Read exact evidence before copying an old status sentence.

For each next milestone:

- Establish exact950 identity from the paired cache, and mechanics from authoritative current information. Old910 IDs/animations can be wrong even when names resemble each other.
- Prove actual native input routing, not just a helper call or resource-table lookup. Add a regression that fails before the fix where practical.
- Check encrypted emitted frames, real tick cadence, distance/controller ownership, modal replacement, stale/replayed inputs, full containers and save/relogin. An intended T-tick action returns T-1 in the existing scheduler.
- For item/economic changes, stage inventory/bank/material/state operations and preserve all-or-nothing ownership; callback reentry can invalidate a previously valid plan.
- Keep animation-family compatibility and true visual proof distinct. Animaya attack/block/death mappings remain unresolved; do not substitute guessed sequences.
- Run relevant acceptance, then the shared build gate; record live verification separately. Update per-goal scope rather than claiming all content supported by a named class.

Recommended first response to the user after resuming: acknowledge the audited gaps, then implement one bounded connectivity batch (#14/#15 and #6, with #21 independently if parallel work is useful). There is no need to ask which original goal exists or ask permission again for ordinary development/testing already authorized.
