# QUESTS100 - foundation + wave 1 (12 quests) deployed for live testing (23 Sep 2026)

Goal (user, 23 Sep): implement 100 RS3 quests from the RS3 wiki. The user paused after the first wave to play-test.
Live test checklist: `LIVE-TEST-QUESTS-W1.md`. Pass state and resume notes: `temp/quests100/STATUS.md`.

## What is deployed
- **Quest foundation** (reports in Valthyron952/reports/quests100-{foundation,kit,protocol}.md; guides Valthyron952/notes/QUEST-*.md):
  quests are self-contained `Native950Q<Name>` modules loaded from `Native950QuestModuleTable` (102 pre-assigned rows);
  `Native950QuestHooks` dispatches every router/world/combat/session hook to them with per-module isolation and a combined
  shared-NPC chooser; helpers for state, spawns, rewards (give-or-pend), lamps (all 43 cache quest lamps), kills/private bosses,
  doors, scenes, instances, pins; `;;nxt quest <key> [status|reset|set|complete|tp]`; save capacity 64 -> 512 quest rows and
  31-bit flags via skill-progress layout 7 (written only when needed - existing saves byte-identical; ONE-WAY: an older jar
  refuses a layout-7 save), aux sub-state in feature tag 34; verified presentation calls (item boxes, hint arrows, camera,
  tile graphics, loc animations, sounds, jingles, music unlocks) in `Native950QuestPresentation`; acceptance kit.
- **12 quests:** Pirate's Treasure, Imp Catcher, The Knight's Sword, Demon Slayer, Shield of Arrav, Death Plateau, Priest in Peril,
  Dragon Slayer, Wolf Whistle, Let Them Eat Pie, Plague City, Jungle Potion. Each was implemented, adversarially verified
  (wiki fidelity + engineering), fixed and re-checked; per-quest reports in Valthyron952/reports/quests100/<slug>.md
  (step tables, stage mappings, ids, limitations).

## Gates
- Gradle (live tree): 290 suites, 2,759 tests, 0 failures, 2 pre-existing skips (baseline 2,678).
- Acceptance (scratch master cc816eb): 194 passed / 22 failed of 216; the 22 are exactly the pre-existing failures on the untouched
  baseline (flagged to the user as a separate task); zero new failures. Quest pipeline acceptance fixed.
- Cache preflight PASS incl. `Native950QuestRegistry.verifyModules()`.
- Deployed jar SHA-256 F4377B11927BF066589C2A4A3E5BC8867F4D6B81A9FF820D88A5DD165EBE1D05; lobby overrides rebuilt; server PID 24644,
  Vulkan client PID 27652 (use logs/*.pid.json for identity).

## Backups / rollback
`backups/quests100-w1-predeploy-20260923-224953`: players tree, previous jar (B0802C79... = housing checkpoint), lobby classes,
settings, and a tar of the 41 live Valthyron952 files the sync overwrote. Rollback = restore jar + lobby classes + players TOGETHER.

## Not yet done
- No live signed-in check of any quest (the user is testing now). Presentation packets have never been seen rendered live.
- 88 quests + 2 miniquests remain (waves 2-4 planned in temp/quests100/prompts/w2-4.json). Before wave 2: land the prioritized
  foundation fixes in temp/quests100/FRICTION-W1-SYNTHESIS.md (kit item boxes, tooling, fixture parity, instance safe death,
  combat profile builder, shared-NPC ownership, teleport hooks, router: wandering NPCs leave their own conversations, >100-tick
  approaches dropped) and fold the user's live-test findings.
- 950OpenSource not refreshed (layout-7 saves make that refresh mandatory together with this jar).

## Hotfix 24 Sep: ";;nxt quest" failed live
The list reply (22 quests, ~500 characters) exceeded one MESSAGE_GAME frame (255-byte payload) and threw "payload too long"; the
foundation's acceptance had only called the command's string builder directly. `Native950DevelopmentCommands.reply` now splits
any long reply into chat lines at "; " or spaces (`chatLines`, max 240 chars). Proof: Native950DevelopmentCommandChunkTest (JUnit)
and tools/quests100/hotfix/QuestListCommandProbe.java (real handler + real cache, 22 quests over 3 lines; fails on the unfixed
build). Gradle 291 suites / 2,762 tests / 0 failures; preflight PASS. Jar 09F9E48F...; server PID 30712, client PID 18544.
Scratch master 5062cf8 (== live tree; next sync: Q_SYNC_BASE=5062cf8).
