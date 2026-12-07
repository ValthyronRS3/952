# int-um report - Hermod (145) + Rasial (150) at Rasial's Citadel (BOSSES10 integration, 27 Sep 2026)

Branch `q/int-um` (worktree temp/bosses10/wt/int-um) off master 1538029; commit 97407f6.

## Problem on merged master
- Hermod acceptance: "encrypted Enter created a hermod instance" failed because, with the real Rasial module registered,
  Enter opens the Hermod/Rasial choice; every later scenario then NPE'd / had no instance (cascade). Its own
  "shared doorway" scenario used a `rasial-stub` test module, which can never be picked once the real module exists
  (test modules come after table modules in `Native950BossRegistry.modules()`).
- Rasial acceptance: Kharen (now Hermod's) lands on 864,1733,1; Rasial's constant said 864,1736,1.

## What the wiki says (sources)
- "Instance" (rev 37158127): Hermod - "Attempt to enter the chamber doorway at Rasial's Citadel after The Spirit of War",
  grave "Near the doorway"; Rasial - same doorway "after Alpha vs Omega", grave "Near the doorway", "Solo mode only".
- "Chamber doorway" (rev 37117582): one doorway 127142 (Enter, Join Instance, Rejoin last instance) starts both
  encounters; "Hermod can be fought with up to 5 players, but Rasial is a solo-only boss"; exit 127143.
- "Kharen" (rev 37158973): Travel (after The Spirit of War) to the citadel; at the citadel, Talk to -> return.
- "Rasial, the First Necromancer" (rev 37182383): requirements {{QuestIcon|Alpha vs Omega}}; AvO follows The Spirit of War.

## What was changed (only the two bosses' own files; no shared-file insertions)
- `Native950BHermod.java`
  - Enter: Spirit of War refusal first (nobody passes the doorway before it); the choice "Which encounter?" (Hermod, the
    Spirit of War / Rasial, the First Necromancer / Cancel) only when a rasial module is registered AND
    `Native950BossQuestGates.satisfied(p, 338 Alpha vs Omega)`; otherwise straight into Hermod's instance.
  - Rejoin last instance (real wiring bug fixed): previously Hermod always won whenever the player owned any Hermod
    session, so after a Rasial run "Rejoin" pulled the player into Hermod. Now the module remembers the encounter each
    player last entered (Hermod via its spec `onEntered`, covering create/join/rejoin; Rasial after each forward) and
    rejoins that one first, then the other; one message "You do not have an instance to rejoin." when neither is live
    (Rasial answers itself when a forwarded rejoin fails, no double message). Cleared in `worldCleared`.
  - Join instance: unchanged, Hermod only (Rasial solo-only).
- `Native950BRasial.java`: LANDING 864,1736,1 -> 864,1733,1 (Hermod's gondola deck; same landing whichever module owns
  Kharen), OUTSIDE 864,1742,1 -> 864,1743,1 (one antechamber exit/grave tile "Near the doorway" for both encounters);
  doc of the split. Standalone behaviour (no Hermod module) is kept.
- `Native950BHermodAcceptance.java`: Enter scenario answers the choice (asserts the dialogue 1188 opens and no instance
  exists before choosing, then option 1 -> Hermod); the stub scenario is replaced by one against the REAL Rasial module:
  Enter -> Rasial -> Rasial's solo instance (arrival, Rasial 30165 spawned, Hermod instance stays live around player b),
  Rasial's exit 127143 leaves on the shared antechamber tile, Rejoin -> Rasial (entered last, not Hermod), Join by name ->
  Hermod, Rejoin -> Hermod again.
- `Native950BRasialAcceptance.java`: requires Hermod present; Kharen Travel is Hermod's claim only (Rasial does not also
  claim it) and lands on the shared landing; the citadel Kharen is present for the return; the outside doorway is
  claimed once (Hermod) and Rasial answers only forwards; Enter must open the choice (1188) before Rasial is chosen;
  Rejoin after the kill returns to Rasial through Hermod's forward.

## APPROXIMATED / LIMIT
- APX: the choice dialogue title "Which encounter?" and option wording (the wiki documents that one doorway starts both
  encounters but publishes no transcript of the choice) - carried over from the hermod agent.
- APX: "Rejoin last instance" across two bosses = the one entered last (the wiki gives only the option name).
- LIMIT: quest keys 335 (The Spirit of War) and 338 (Alpha vs Omega) have no row in the shared
  `quest-gates-950.tsv`, so the gate treats them as satisfied (stderr "unknown boss quest gate ... treated as satisfied")
  and the choice is always offered today. When those quests land natively, add AUTO rows there (shared file, left
  untouched here) and the doorway enforces both automatically.

## Gates (27 Sep, commit 97407f6)
- q_compile_full int-um: OK.
- JUnit gate (--classes out/int-um-full): OK (3105 tests), no new failures.
- Acceptances (gate label int-um): Native950BHermodAcceptance PASS (73 checks), Native950BRasialAcceptance PASS
  (67 checks), BossSeam / BossData / BossRoster / BossRewards / BossWorld PASS.
- q_check_eol int-um: 0 rewritten files.
- Negative control: on merged master 1538029 both acceptances fail (out/gate-merged logs).

## In game
Kharen (City of Um 1080,1810,1) "Travel" -> citadel deck 864,1733,1; walk north to the Chamber doorway 861,1745,1;
Enter -> choose Hermod or Rasial; Join instance (Hermod, by owner name); Rejoin last instance; exit 127143 inside
either instance -> 864,1743,1; citadel Kharen (861,1732,1) Talk to -> return to Um.

## Live checks
- The options dialogue appears over the doorway click in the real client (1188 options) and both choices build.
- Rejoin after a Rasial run returns to Rasial even while the player still owns a live Hermod instance.
