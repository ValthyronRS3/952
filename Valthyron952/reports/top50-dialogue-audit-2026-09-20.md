# TOP50 #6 NPC dialogue at scale - audit (stream `dialogue`, 20 September 2026)

Baseline e92f813. Scope: roadmap goal #6 "NPC dialogue at scale"; audit finding 1 (the transcript
fallback is unwired) and HANDOFF-NEXT-AGENT item 2.

## What exists at the baseline

- `game/com/rs/game/player/client/Native950Transcripts.java`: loads `resources/native950/npc-transcripts-950.tsv`
  (356 NPC names, 3 columns `name<TAB>speaker<TAB>text`, at most 12 lines per name, first spoken
  wiki section only, no options). `talk(player, npc)` starts `Native950TranscriptD` by registry key.
- `game/com/rs/game/player/dialogue/impl/Native950TranscriptD.java`: plays the lines one page each.
- `tests/modern947/Native950TranscriptsTest.java`: four table-lookup tests.
- `temp/skills4/harvest_transcripts.py`: the harvester that produced the TSV from `spawns.json`
  names (first spoken section, options and conditions ignored).

## (a) Defects

1. **No production caller.** `grep -rn Native950Transcripts game content npc core` finds only the
   class and its test. A Talk-to on an NPC nothing claims travels `Native950Interactions.npc()` ->
   `npcSkill()` (every explicit native claimant) -> `router.npcOption()` -> legacy
   `NPCHandler.dispatch()` -> `handleOption1` -> a `RouteEvent` whose final `else` is a commented-out
   "Nothing interesting happens" (core/com/rs/network/packet/impl/NPCHandler.java:1338, option 2 at
   :1813). The world is silent there. Confirmed by reading, and by the acceptance program written for
   this stream (its "before" run is recorded in the implementation report).
2. **Unported diagnostic ids are refused before any dialogue.** City overlays
   (`Native950Cities`, 46 `*-npcs-950.tsv` tables) and modern areas (`Native950ModernAreas`, 669
   rows) create every NPC with `NPC.createNative950Diagnostic`. `Native950Interactions.npc()` rejects
   any such NPC whose id is not `same`/`restyled` in `Native950IdValidity` ("This diagnostic NPC's
   interaction has not been ported yet") - correct for the legacy id-keyed chain (Hans, id 0, is
   `repurposed` because a menu label changed; every Menaphos/Anachronia/Um id is `unverifiable`), but
   it also means those NPCs can never reach a name-keyed transcript.
3. **`talk()` starts the dialogue by registry key** (`startDialogue("Native950TranscriptD", ...)`).
   `DialogueHandler.init()` throws ("No longer using reflection"), registration happens elsewhere at
   bootstrap; in an acceptance JVM the key resolves to nothing and the call silently does nothing.
   The native quest/skill dialogues all start instances instead.
4. **`handBuilt(name)` is not how this tree registers content.** It asks `DialogueHandler` for
   `name`, `name + "D"`, `name + "Dialogue"`; the legacy chain keys on 910 ids and arbitrary class
   names ("Fiara" for Grand Exchange clerks, "Bob" for id 519), and native conversations are launched
   from `Native950Interactions` claimants without any registry name. It can be wrong in both
   directions, so it cannot be the thing that keeps a transcript from shadowing real content.
5. **`Native950TranscriptD` has no per-page proximity or liveness check** (the Cook, Slayer and
   Restless Ghost dialogues re-check `near()` on every page). Ownership is enforced only by
   `Native950Interactions.dialogueNpc`, which is fine for the router path but the dialogue itself
   should also refuse to advance for a dead/moved/replaced NPC.
6. **Data format cannot express options.** The wiki transcripts are option trees
   (`{{Tselect}}` / `{{Topt}}` / `{{Tcond}}` / `{{Tact}}`); the harvester flattened the first section
   and stopped at the first heading, so many "openings" are one line and several are the player's
   own "Hello." with nothing after it.
7. **Harvest scope was `spawns.json` names only** - none of the city-overlay, modern-area or
   fourth-pass skill placements, which are the NPCs a 950 player actually meets.

## (b) Missing content the framework can support

- A production fallback at the END of both legacy Talk chains (option 1 and option 2 tails), reached
  only when nothing above claimed the click, with the approach already made by the legacy
  `RouteEvent` (adjacent), the controller gate already applied (`processNPCClick1/2`), the native
  ownership (`dialogueNpc`) already set by `Native950Interactions.npc()` before `router.npcOption`.
- A second entry for unported diagnostic ids: claim the Talk option through the existing
  `npcSkill` / `processNpcSkillApproach` approach path (walk, `canInteract`, controller gate) and
  start the same transcript. These NPCs have no other route today (they are refused), so this
  cannot shadow anything.
- Branching: node/option rows in the TSV, validated (depth <= 3, <= 5 options per node, bounded
  lines and text, forward-only targets, all nodes reachable), rendered on the verified 1184/1191
  speech pages and the 1188 option page that Slayer/Cook already use.
- A broader harvest (placed NPCs from every population source), with sections scored so a "Standard
  dialogue"/"Talking to" section beats a quest-state one, conditional branches dropped, unsupported
  actions (opens shop, teleports, quest start) dropped, `{{Tact|end}}` kept as an ending option.
- Measurement: per placed identity, whether a Talk option exists and who answers it.

## (c) Out of reach (and why)

- Quest starts, shops, teleports and reward hand-outs inside transcripts: the transcript is text
  only; any option whose branch is only such an action is dropped rather than faked.
- Conditional branches (`{{Tcond}}`: quest stage, items held, achievements): the server has no
  state for most of them; they are dropped, so a fallback conversation is the unconditional part of
  the chosen section. This is an approximation and is stated as such in the report.
- Third-party speakers (another NPC interjecting) have no head to render: they are shown on the
  plain 1186 message box as "Name: line", never with the wrong NPC head.
- Legacy (non-native) sessions: the fallback is native-only; the 910 chatbox path is not proven
  here and is not the port's concern.
- Talk options in menu slot 3 or 4 (legacy `handleOption3/4` tails have a different shape and are
  not hooked); the coverage probe reports how many placed NPCs that affects.
