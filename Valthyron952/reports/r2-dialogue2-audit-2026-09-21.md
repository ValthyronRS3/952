# TOP50 #6 round-2 audit (stream `dialogue2`, 21 September 2026)

Baseline `bf168e8`, branch `r2/dialogue2`. Specification: the "Local approximations and remaining
gaps (stated plainly)" section of `reports/top50-dialogue-2026-09-20.md` (the previous pass's own
report), plus the six numbered work items in the round-2 prompt.

## What is already green at `bf168e8` (must stay green)

- Two production fallback routes (`NPCHandler.handleOption1..4` tail, `Native950Interactions.npcSkill`
  last term). `Native950Transcripts.handles` is the LAST term of the `handlesNpc` chain.
- `resources/native950/npc-transcripts-950.tsv`: 1,150 names, 10,227 rows, 445 branching.
- `tools/dialogue/harvest_transcripts.py` (harvester), `tools/dialogue/TranscriptCoverageProbe.java`
  (measurement), `resources/native950/dialogue-950.properties` (7 NPC pins).
- `Native950TranscriptsAcceptance` (1,690 checks), `Native950TranscriptsTest` (13 tests).

Verified for this round: full `t5_compile dialogue2` exit 0 on the untouched baseline
(`temp/top50/out/dialogue2-compile-baseline.log`).

## (a) Defects found

1. **The harvester is hard-wired to the previous worktree.** `tools/dialogue/harvest_transcripts.py`
   sets `WT = ROOT + "/temp/top50/wt/dialogue"`, so re-running it from this worktree would write
   another stream's tree. Must be parameterised before anything else.
2. **`{{Tcond}}` is discarded wholesale**, which is not only a missing feature: it costs 103 pages
   *entirely* (harvest status `no-lines`, e.g. `Menaphite citizen`, 20 placements, whose whole
   transcript is conditional) and it silently removes the quest-starting option from every quest
   giver. `convert()` marks the node `unsupported` on any `cond` child and returns `None`.
3. **`Native950Dialogues.options` and `Native950Transcripts.MAX_OPTIONS` agree on 5 but for
   different reasons.** The server bound was documented as an assumption. It is in fact the
   client's own limit - see (c) 1 - so the assumption is right but unproven at `bf168e8`.
4. **A third speaker never gets a head** even when the speaker is another placed NPC whose id the
   cache serves; `Native950TranscriptD.render` falls through to `sendDialogue("Name: line")`.
5. **The acceptance asserts option labels from the dialogue's own state**, not from the wire, so a
   label that the server never wrote (or wrote truncated) would still pass.

## (b) Missing content the framework can support

1. **271 Talk-capable names / 463 placements are mute.** Split by the harvest report's own status:
   `no-page` (the exact 950 name has no `Transcript:` page, because the wiki title is a
   disambiguation - `Guard`, `Goblin`, `Bartender`, `Captain`) and `no-lines` (the page exists but
   holds only conditional content, fixed by (a) 2). Measured resolution potential for this round:
   - The wiki's `infobox_npc` Bucket table maps NPC id -> page for 11,350 rows / 12,991 ids
     (downloaded once to `temp/top50/wiki/dialogue2/infobox_npc.json`).
   - Of the 463 mute placements, **348 resolve to exactly one page whose title base equals the 950
     cache name** (zero ambiguous identities); 121 of those 259 distinct pages have a `Transcript:`
     page, covering **202 placements**. 81 of the 259 are location-disambiguated titles
     (`Guard (Falador)`, `Bartender (Jolly Boar Inn)`, `Farmer (Draynor Village)`).
   - The remaining 115 placements (70 names) have no usable `infobox_npc` row. The wiki's own
     `Transcript:` namespace listing shows location-suffixed pages exist for the biggest of them
     (`Guard (Falador)`, `Goblin (Goblin Village)`, `Bandit (Pollnivneach)`,
     `Cave goblin (Dorgesh-Kaan)`, `Dwarf (Dwarven Shopping Store)`, `Monkey (Mos Le'Harmless)`),
     which the placement's own overlay table names, so a second, weaker-cited route is possible.
   Because two placements of one name can need two different pages (`Bartender` has seven), the
   table must gain an **id-keyed** entry; a name-keyed table cannot express this at all.
2. **Conditions the engine can already evaluate.** `Native950QuestRegistry.status` (362 catalogue
   quests, 10 of which report real state), `player.getSkills().getLevel` (29 skills),
   inventory counts and free backpack slots. Measured against the 2,366 `{{Tcond}}` occurrences
   (1,240 distinct texts) in the cached pages, the evaluable families are quest state
   (`Before/After/During/Having completed <Quest>`), skill level (`With at least level N <Skill>`,
   `If the player is below level N <Skill>`, ...), coins (`Without 120,000 coins`) and backpack
   space (`With/Without free backpack space`, 150+ occurrences).
3. **Section choice** can use the same evaluation: a section headed by a quest state the player is
   not in should lose to one they are.
4. **Line and option-page bounds.** `MAX_LINES = 20` and `MAX_DEPTH = 3` are server-side data
   bounds with no client counterpart (each line is its own chatbox page; each option page is its
   own 1188 render), so they can be raised to whatever the wiki actually needs.

## (c) Out of reach, and why

1. **A sixth option is impossible.** Interface 1188 has 41 components and exactly five clickable
   option layers (1188:8/13/18/23/28, base 100x18, parent 1188:0) with five label components
   (1188:6/33/35/37/39, type 4 font 26) whose siblings are the literal texts `1.` to `5.`.
   Decoded script 5589 loads one int and six strings - `sload 0` is the page title and `sload 1..5`
   are the five labels - and pushes exactly those ten component hashes. Evidence:
   `reports/r2-dialogue2-option-script-950.txt`. The 2 dropped sixth options stay dropped.
2. **Characters per chatbox page** still cannot be pinned to a cache number: 1184:10 / 1191:10 /
   1186:3 are relative-sized text components (`aspectW/H = 1/1`), so capacity depends on the
   client's chat-area layout. The 250-character page target keeps its previous justification.
3. **Conditions that are not engine state** - "If the trail continues", "If new rewards were
   unlocked", "With unclaimed Tai Bwo Wannai favour", "If the option is struck through", achievement
   and title state, world type (League), farming patch growth - cannot be evaluated and keep the
   current unconditional behaviour.
4. **Quest content.** Out of scope by the user's instruction for this round ("ignore implementing
   quests for now"); making an existing quest NPC talk through its transcript is in scope.

## Plan, in priority order

1. Parameterise the harvester (defect 1).
2. Guarded rows (format 3) + runtime condition evaluation; use them for section choice (b2, b3).
3. Id-keyed conversations + the mute-name resolution table (b1).
4. Third-speaker heads (a4).
5. Raise `MAX_LINES` / `MAX_DEPTH`; keep `MAX_OPTIONS = 5` with the client evidence (b4, c1).
6. Decode RUNCLIENTSCRIPT 5589 in the acceptance (a5).
7. Re-run the coverage probe over the overlay tables and `spawns.json`; report.
