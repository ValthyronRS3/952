# HANDOFF - BOSSES pass (port every 910 boss to native 950), 24 Sep 2026

> **PARKED 25 Sep 2026 in a safe state** (user out of weekly usage until Sun 27 Sep 1:00 PM). Nothing running, everything
> committed, Valthyron952 unchanged, nothing deployed. Resume locally from temp/bosses/STATUS.md (next: C0-3 on b/contracts).
> A cloud attempt failed only on its network allowlist (see STATUS.md); GitHub repo imsimplylegit-cmd/950-bosses holds only
> REDACTED snapshots (cloud/master, cloud/contracts) + coord - delete it if the cloud route is not retried.

> **UPDATE 24 Sep 19:55 (paused again, user at 96% usage):** the design is REVISED (design/FOUNDATION.md rev 1, streams.json,
> BOSS-AUTHORING.md), DECISIONS.md has an addendum answering the design's 15 open issues plus a usage policy (<= ~5 agents at once),
> 14 of 34 dossiers are checked (the rest are re-checked by each boss agent), and the contracts step C0 is two-thirds built on
> b/contracts (worktree temp/bosses/wt/contracts): classes + all 47 hooks + test seams, JUnit OK 2,800, acceptance = baseline.
> Next: C0-3 (seam acceptance; WIP draft committed), 2 adversarial verifiers, fix, then merge C0 and start the streams in the
> FOUNDATION 3.4 order. temp/bosses/STATUS.md has the exact resume line. The sections below describe the earlier pause.

The user asked: "port all bosses from the old 910 revision source files in this project to the new 950 revision runescape private
server using the rs wiki as the gold standard reference." Work was paused at ~12:00 on 24 Sep because the first account reached 93%
usage; a session on another account picks it up from here. NOTHING has been changed in `Valthyron952` yet (no boss code written,
nothing deployed). The quest pass (temp/quests100) is separately paused for the user's play-test - do not resume it.

## Read first
1. `temp/bosses/STATUS.md` (stage table), `temp/bosses/DECISIONS.md` (binding coordinator decisions), `temp/bosses/AGENT-BRIEF.md`
   (the contract every implementing agent follows: worktrees, tooling, proof standard, shared-file rules).
2. `temp/bosses/understand/ROSTER.md` (+ `roster.json`): 34 bosses to PORT, 8 DEFER, 49 EXCLUDE, the shared systems they need,
   suggested waves, open questions. `COMBAT.md`, `WORLD.md`, `ENCOUNTERS.md`, `TESTING.md`: the native seams with file:line.
   `legacy/<family>.md` + `legacy/INVENTORY.md`: the legacy 910 boss code census. `WIKI-BOSSES.md`: the current wiki roster.
3. `temp/bosses/design/FOUNDATION.md` + `streams.json` (architect DRAFT of the boss framework) and the three reviews
   `design/review-{engine,expressiveness,fidelity}.md` (the revision that folds them in has NOT run yet).
4. `temp/bosses/dossiers/<key>.md/.json`: 33 of 34 per-boss wiki dossiers written; only araxxor, helwyr, kree-arra have been
   adversarially checked ("## Dossier check" section); dragonkin-laboratory has no dossier yet (partial notes in dossiers/work-*).

## Key facts established
- Native 950 players never run legacy CombatScripts/controllers; legacy NPC subclasses throw on construction in the native world
  (npc/com/rs/game/npc/NPC.java ~458). All native combat is `Native950MeleeCombat` (one target per NPC, one basic attack per NPC,
  hits land the same tick, 16-tile leash, loot/KC to the single top-damage player). So a native boss FOUNDATION must come first:
  encounter seam, multi-attacker combat, scripted NPC->player damage with delayed hits and prayer rules, wiki-driven boss profiles,
  NPC defences/phases/transforms, a boss module seam (claims, spawns, area, death hooks), encounter entrances, RS3 one-hour
  rejoinable instances (free since 20 Jul 2026), hard mode, boss identity/KC, loot policies + missing wiki tables, pets,
  presentation allow-list (950-only spotanims/transforms are silently refused today), death policy, placement takeover, quest gates,
  dragonfire, lair-state varbits, and a boss acceptance kit (real session, synchronous tick, pinned RNG, virtual clock, wire decoders).
- A headless KBD probe already proved the kit idea end to end (understand/TESTING.md, probes/survey-testing).

## Where the work lives
- Scratch git repo SHARED with the quest pass: `temp/quests100/repo`, master **5062cf8** = live Valthyron952 source (verified).
  Boss branches `b/<name>`, worktrees `temp/bosses/wt/<name>`; `temp/bosses/wt/survey` is a read-only checkout for research.
- Tooling: `source <project>/temp/bosses/tools.sh` (b_new, b_compile, b_compile_full, b_run, b_test, b_probe,
  b_wiki, b_check_eol, b_mutate, b_rm, b_base); `gate.sh junit|accept`; `sync-to-project.sh` (B_SYNC_BASE=5062cf8).
  `temp/bosses/out/base` = prebuilt master classes at 5062cf8 (rebuild with b_base after every merge to master).
- Shared cache probe: `temp/bosses/tools/BossIdFacts.java` (npc/obj/seq/spot/item/render facts).
- Baseline gate on master 5062cf8: JUnit OK 2,762 tests / 291 suites; acceptance 194/216, the 22 known failures in
  `temp/bosses/out/baseline-failures.txt`. Gate rule: no NEW failures.

## Next steps (in order)
1. RESUME the unfinished research (Workflow tool; needs the user's multi-agent opt-in, e.g. "ultracode" or "use a workflow"):
   `Workflow({scriptPath: "<project>\temp\bosses\workflows\design-dossiers-resume.js", args: <contents of
   temp/bosses/workflows/resume-args.json>})` - runs the architect revision (FOUNDATION.md + streams.json + BOSS-AUTHORING.md),
   the missing ED2 dossier and the 31 remaining dossier checks. (The first run's cache cannot be reused from another session; the
   resume script only does the unfinished work and tells agents to treat partial files as a colleague's draft.)
2. Review the revised design; settle its open issues against DECISIONS.md.
3. Build the foundation: a "contracts" step (all public interfaces compiling on master), then the parallel foundation streams from
   design/streams.json in `b/<stream>` worktrees, each adversarially verified, merged one by one with the gate after each merge.
4. Pilot bosses (roster: King Black Dragon, Kalphite Queen, Dagannoth Kings, TzTok-Jad, Giant Mole) + the system pre-steps
   (wilderness-areas, gwd1-dungeon, heart-of-gielinor, rotations-enrage, wave-minigames, boss-hud research, elite-dungeons,
   world-event-scheduler), then the remaining bosses in waves (ROSTER.md suggestedWaves), one agent per boss + an adversarial verifier.
5. Final gate on merged master, sync to Valthyron952 (sync-to-project.sh), build + deploy in the documented order with a backup of
   players/ and the jar, a top entry in HANDOFF-950.md, and (per memory) the 950OpenSource refresh after the user's live test.

## Lessons carried over (from the quest pass and this pass)
- An acceptance proves packet and state, not that the client draws it; read `logs/server.out.log` first for live reports.
- Two branches can each add the same effect in one method and auto-merge into a double effect: run the gate after EVERY merge.
- Never rewrite CRLF files (Git Bash `sed -i`, Python text mode); run b_check_eol.
- In workflow scripts, Windows paths inside JS template literals need DOUBLED backslashes (`\\design` - a single `\r` became a
  carriage return once).
- Pass workflow args as real JSON values (a placeholder args value started a bogus run once; it was stopped).
