# int-sanctum report - Sanctum of Rebirth integration (Kezalam 147 + Nakatra 148)

Branch `q/int-sanctum` (worktree temp/bosses10/wt/int-sanctum), off master 1538029. Commit: 605e0cb (code + acceptances;
the report and status live in temp/bosses10/status, outside the repo).

## 1. What was wrong on the merged master
- Kezalam's normal-mode kill unlocked hard mode through a "no nakatra module" fallback; once Nakatra was merged the fallback
  never ran, the kill scenario stopped half-way, the loot stayed unclaimed and every later scenario was refused at the
  entrance ("You must search the Sanctum of Rebirth Treasure before entering the Sanctum again.").
- Nakatra's acceptance entered through its interim entrance menu (only active while no hub module is registered); with the
  hub present Enter opened Kezalam's dialogue.
- Real wiring bugs found with both modules present (not just test expectations):
  1. "Continue to Nakatra's arena" at Kezalam's inside treasure never worked: leaving an instance completes on the next
     instance sweep, so Nakatra's `start` refused with "Leave your current instance first." (the pre-merge contract call
     was never exercised with both modules).
  2. The chest outside the dungeon showed and paid out only Kezalam's reward container; Nakatra's unclaimed loot was
     invisible there, and the "must search the outside chest" rule ignored it.
  3. Nakatra's kill never reset the saved run directly (only a lazy kill-count snapshot on the next Enter).
  4. A group that killed Kezalam together would each open their own Nakatra instance.
  5. After a finished run the kezalam instance (persistent) still offered "Rejoin your current run." into a dead arena.

## 2. The integrated run (wiki "Sanctum of Rebirth" rev 37184986, "Sanctum of Rebirth Treasure", Transcript:Sanctum of Rebirth rev 36478182)
- One run. "Players can choose between normal and hard mode prior to starting a run": Enter on 130744 (kezalam hub) ->
  Start a normal/hard mode run -> platform above Kezalam's arena. Vermyx is not built, so a run starts at Kezalam (unchanged;
  LIMIT, see 5).
- "Progress in the dungeon is saved upon defeating each of the first two bosses": Kezalam's kill saves the run word
  mode|stage 2 (Nakatra next) for everyone present. It does NOT unlock hard mode.
- Progressing: the treasure where Kezalam stood offers "Continue to Nakatra's arena." (rows Take / Bank / Continue / Leave /
  Close); the player leaves Kezalam's instance and, once out (next sweep, driven from Kezalam's `worldTick`), Nakatra's
  instance opens on "the platform before Nakatra's arena" in the run's mode. The group from one Kezalam kill continues
  together: the first to continue opens the Nakatra instance, the others join it (same run: created after that Kezalam
  instance, same mode, fight not over) - "A group of up to four players can attempt the dungeon".
- "Returning to the dungeon continues from the platform above Kezalam's arena or from the platform before Nakatra's arena":
  the entrance's first row is "Continue to Nakatra's arena." at stage 2, or at stage 1 "Rejoin your current run." (live
  instance) / "Continue your run from Kezalam's arena." (instance gone: a new Kezalam instance in the saved mode). With no
  saved run there is no Rejoin/Continue row.
- Nakatra cannot be entered directly: her module no longer claims 130744 (the interim menu is removed) and
  `Native950BNakatra.continueRun` refuses without a saved stage 2 ("You have not reached Nakatra's arena in your current run.").
- "Once Nakatra has been defeated, the progress resets": Nakatra's completion now calls `Native950BKezalamSanctum.runCompleted`
  (run word 0, Divine Protection cleared, outside-pending flag set). The old snapshot reset stays as a safety net.
- Hard mode: "hard mode requires a clear in normal mode"; the transcript's first-clear line "You have unlocked access to the
  hard mode encounter." is on "Completing the dungeon in normal mode" = the normal Nakatra kill. One definition now
  (`Native950BNakatra.hardUnlocked`, used by the hub). Flag bit 1 (old fallback) is retired.
- Treasure: each boss keeps its reward custody under its own key; inside chests show that encounter's loot ("collect their
  loot from the encounter they just completed"); the chest outside (130663) lists and pays out both keys ("If they do not
  claim the loot from the chest after defeating a boss, it will be sent to the one outside"). Not inspecting either inside
  chest blocks the next Enter until the outside chest is searched ("must interact with the chest outside ... before they may
  continue or start a new run"); inspecting Nakatra's chest clears the flag like Kezalam's does.
- Divine Protection: unchanged - each module grants 3 stacks per attempt at its own boss (both marked lines in
  Native950MeleeCombat.playerDied coexist; Kezalam's helper clears itself outside a kezalam session and is now also
  cleared when continuing to Nakatra).

## 3. Files (own files only; no shared-file insertions added)
- `Native950BKezalam.java`: no fallback unlock; entrance rows by saved stage; `toNakatra` with party + deferred
  continuation (`continuing`, `tickContinuations` from `worldTick`, cleared on logout/world clear); outside chest = both
  bosses' treasure (`claim`).
- `Native950BKezalamSanctum.java`: `TREASURE_KEYS`, `treasure`, `outsidePending`, `claimAll`, `runCompleted`;
  `nakatra()` = `Native950BNakatra.self()`; `hardModeUnlocked` delegates to Nakatra; removed FLAG_HARD_UNLOCKED /
  HARD_UNLOCKED.
- `Native950BKezalamEncounter.java`: `party` (everyone present at the kill).
- `Native950BNakatra.java`: removed the 130744 claim, the interim menu and the HUB string; `continueRun` reads the run through
  `Native950BKezalamSanctum`; `joinParty`; `claim` clears the outside-pending flag; `completed` resets the run.
- Existing marked shared lines (module table rows 147/148, the two playerDied lines) untouched.
- `status/sanctum-hub-contract.md` (the pre-merge string-key contract) is superseded by this report.

## 4. Tests and gates (all on q/int-sanctum)
- `q_compile_full int-sanctum`: OK.
- JUnit gate (`gate.sh junit`, label int-sanctum): OK (3105 tests), same as merged master.
- `Native950BKezalamAcceptance` PASS 278 checks (default unit 0.9) and PASS with `-Dkezalam.unit=0.1`. New/changed scenarios:
  kill (no hard unlock), hard mode refused before a clear, saved progress -> Enter continues to Nakatra's platform,
  Nakatra's kill completes the run (reset, unlock, completion message, uninspected Nakatra loot blocks Enter until the
  outside chest lists and banks it), hard-mode run afterwards, group of two continuing into ONE Nakatra instance.
- `Native950BNakatraAcceptance` PASS 124 checks: entrance not claimed by Nakatra; direct continuation refused without a run;
  normal run via the hub -> real Kezalam kill -> "Continue to Nakatra's arena" at the treasure -> full Nakatra fight ->
  run reset + hub hard-mode unlock; hard run via the hub -> Kezalam kill -> leave without inspecting -> Enter refused ->
  outside chest banks -> Enter "Continue" -> hard Nakatra on her platform. The duo/avatar section still opens Nakatra via
  `start` (fight mechanics only; the run flow is covered above).
- Boss-framework acceptances BossSeam, BossData, BossRoster, BossRewards, BossWorld: PASS.
- JUnit `Native950BKezalamTest` + `Native950BNakatraTest`: OK (25).
- `q_check_eol int-sanctum`: 0 rewritten files.
- Logs: temp/bosses10/out/gate-int-sanctum/, temp/bosses10/out/int-sanctum-logs/.

## 5. Still differs from the wiki / LIMIT
- Vermyx, Brood Mother is not built: a run starts on the platform above Kezalam's arena, and "saved upon defeating each of the
  first two bosses" is only the Kezalam save.
- The two arenas are separate instances: continuing from Kezalam's treasure shows the player one tick at the Sanctum entrance
  before Nakatra's platform (leaving an instance completes on the next sweep). Not a real-RS3 behaviour; no other way without
  a framework change.
- "Join another player's run" at the entrance joins their Kezalam stage only (the framework's join prompt is keyed to one
  module); a group reforming at Nakatra from outside joins via the in-dungeon continuation only.
- Nakatra's rescue/exit tile (1010,9630) and Kezalam's (1009,9631) differ by one tile (both beside the entrance).
- War's Retreat / Max Guild portals into the dungeon are not wired (pre-existing).

## 6. How to reach it in game
City of Um north docks gondola (1078,1821,1) or the sanctum pier -> Enter the Sanctum of Rebirth (1007,9632,0) -> Start a
normal mode run -> Jump down the Ledge -> kill Kezalam -> Search the treasure where she stood -> Continue to Nakatra's arena
-> Cross the gap -> kill Nakatra -> chest + portal on the north platform. Hard mode appears after the first normal Nakatra kill.

## 7. LIVE checks
- Continue from Kezalam's treasure: the one-tick hop via the entrance, then arrival on Nakatra's platform (camera/region load).
- A real 2-4 player group continuing together; group member joining after the first has already crossed the gap.
- Entrance dialogue rows at each stage (fresh / stage 1 with and without a live instance / stage 2 / after a clear).
- Outside chest listing both bosses' loot; Enter refusal after leaving either boss without inspecting its chest.
- Relog between Kezalam and Nakatra keeps the saved stage (tag-40 persistence).
