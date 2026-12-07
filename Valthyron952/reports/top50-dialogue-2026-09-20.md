# TOP50 #6 NPC dialogue at scale - implementation report (stream `dialogue`, 20 September 2026)

Baseline e92f813; branch `top50/dialogue`. Audit: `reports/top50-dialogue-audit-2026-09-20.md`.
Goal row: "356-name transcript opening catalogue and Native950TranscriptD helper exist ... Wire a safe
fallback after explicit content/approach, then expand branching conversations."

This stream was implemented in attempt 2 (commit 9891fd8) and interrupted by a usage limit before
its report was committed. Attempt 3 re-verified every claim below from scratch (full compile, JUnit,
acceptance, the three regressions, the before-fix failure and the coverage probe were all re-run,
not copied), corrected the report's name totals, restored five line endings in a shared file, fixed a
text-dropping bug in the harvester and regenerated the table. The "Attempt 3 changes" section lists
exactly what changed after 9891fd8.

## What was delivered

1. **The fallback is wired, in two production routes, both strictly after every explicit handler.**
   - *Legacy-tail route.* `core/com/rs/network/packet/impl/NPCHandler.java`: one `else if
     (Native950Transcripts.fallback(player, npc, N))` at the very end of the `handleOption1..4`
     RouteEvent callbacks (N = the legacy ordinal). It runs only when: every
     `Native950Interactions.npcSkill` claimant declined (they return before `router.npcOption`), the
     player is not a banker-path click, the id is safe in `Native950IdValidity`, the RouteEvent has
     completed (adjacent), `processNPCClickN` (controller) allowed it, and no branch of the legacy
     chain claimed the click (`fallback` also refuses when a dialogue already exists, which is what a
     claiming branch leaves behind; the click path itself closes the previous conversation first,
     `Native950Interactions.prepareNpcInteraction` -> `cancelConversations()` and the handler's
     `player.stopAll(false)`). The native owner (`dialogueNpc`) was set by
     `Native950Interactions.npc()` before the router call, so Continue ownership, replacement, range
     and walking cancellation are the existing ones. `git diff e92f813 -- NPCHandler.java` is
     exactly the four two-line insertions (1337, 1814, 2076, 2197).
   - *Unported-id route.* `game/com/rs/game/player/client/Native950Interactions.java`:
     `Native950Transcripts.handles(npc, option)` is the LAST term of `npcSkill()` and the last
     branch of `processNpcSkillApproach()`. `handles` is true only for a diagnostic NPC
     (`createNative950Diagnostic`: every city-overlay and modern-area row) whose id is not
     `same`/`restyled`, clicked on its Talk slot, with a transcript. Those NPCs were refused outright
     before ("This diagnostic NPC's interaction has not been ported yet") and have no other route, so
     the claim cannot shadow anything; it goes through the same walk, published-list check and
     `processNPCClickN` gate as every other claimant. Neither this route nor the legacy-tail route
     consults `handBuilt(name)` any more (verify-fix; see "Verification" below): the bootstrap
     `Scanner.scan` registers every `Dialogue` subclass under its own simple class name, so a 950 NPC
     that happens to share a name with one (`Man`, `Musician`, `Daffyd`, ...) would look hand-built
     whether or not anything actually starts that class for it, and could never reach its transcript.
     Both routes still decline once a branch above has actually claimed the click, either by leaving a
     dialogue open (`player.getDialogueManager().hasDialogue()`) or a screen interface open
     (`player.getInterfaceManager().containsScreenInter()`, for a legacy branch that opens a
     non-dialogue screen without returning, e.g. Hazelmere's shop, id 669).
   - Both end in `Native950Transcripts.start`: re-checks `near()` (alive, same entity at the index,
     same plane, within 3, player not locked / closing interfaces), then starts a
     `Native950TranscriptD` INSTANCE through the DialogueManager (its `useDialogueScript` controller
     gate applies). The old key-based `startDialogue("Native950TranscriptD")` never worked outside the
     bootstrap registry.
   - `game/com/rs/tools/modern/Native950CachePreflight.java`: one line,
     `Native950Transcripts.verifyCacheBindings()`, which loads and validates the whole table at
     startup and checks the pins.
2. **Branching conversations.** `game/com/rs/game/player/dialogue/impl/Native950TranscriptD.java`
   plays node lines one page each (1184 NPC speech, 1191 player speech, 1186 message box for
   `~` lines and third-party speakers), then the node's option page on the same 1188 surface the
   Slayer and Cook dialogues use, then the chosen branch. Every page re-checks `near()`; a forged
   option index or an option click on a speech page ends nothing and advances nothing
   (`Native950Dialogues.acceptsResponse` refuses the frame first). The wiki's "Player" and
   `[sir/madam]`-style pairs are personalised from the character's display name and gender.
3. **Data format 2** (`resources/native950/npc-transcripts-950.tsv`, generated, LF as before):
   `name<TAB>node<TAB>speaker<TAB>text[<TAB>target]`; speaker `?` = option-page title, `*` = option
   (label + target node), `~` = message box, otherwise a speech page. Format-1 rows still load as
   node-0 lines. `Native950Transcripts.parse` refuses the whole resource on the first bad row: bounds
   depth <= 3 option pages, <= 5 options per node, <= 20 lines per node, <= 40 nodes per NPC, text
   <= 400 printable Latin-1 characters (hard cap; the harvester emits <= 250, see "Line limits"),
   labels <= 80, <= 4,096 NPCs, <= 40,000 rows; option targets forward-only, one parent per node,
   every declared node reachable from the opening; an undeclared target is an ending. A name is
   looked up case-insensitively, so `parse` also refuses two rows whose NPC names differ only by
   case (the cache spells some names both ways, e.g. "Pillory guard" / "Pillory Guard"); the
   harvester resolves this ahead of the loader by keeping one spelling and folding the other
   identity's placements into it. The table now holds **1,150 NPC names, 10,227 rows (7,609 spoken
   lines - 2,653 of them the player's, 99 message boxes, 288 third-party speakers - 757 option
   prompts, 1,861 options), 445 branching conversations** (was 356 names, 812 rows, no options).
4. **Harvester** `tools/dialogue/harvest_transcripts.py` (from `temp/skills4/harvest_transcripts.py`,
   extended): placed identities from every table-driven population source (safe `spawns.json` ids
   per `id-validity-950.json`, the 46 `*-npcs-950.tsv` overlays, `modern-area-npcs-950.tsv`,
   `necromancy/fishing/divination` placements) -> 3,398 identities, 2,115 names; fetches each NPC's
   own `Transcript:<name>` page (50 titles per API query, `redirects=1`, no crawl), cached under
   `temp/top50/wiki/dialogue/transcripts/` (1,253 pages + `missing.txt`); parses
   `{{Tselect}}`/`{{Topt}}` trees; drops `{{Tcond}}` branches and `cond=` options, drops options
   whose branch is only an unsupported action (`opens=`, `removes=`, `receives=`, `see`, `above`,
   teleports), keeps `{{Tact|end}}` options as endings, renders `{{Tbox}}`/`{{RSFont}}` as message
   lines; pages lines longer than 250 characters at sentence boundaries and a single longer sentence
   at its last word boundary (nothing is dropped); scores sections (standard/general/talking-to +3,
   location +1, during/after/with/without/completed... -2) so a default conversation beats a
   quest-state one. Result: 855 names have no Transcript page, 103 pages had no usable
   unconditional lines, 1,150 harvested, 7 fold into a case-insensitive duplicate of another placed
   name (2,115 names total). Per-name outcome (status, chosen section, nodes, lines,
   options): `reports/top50-dialogue-harvest-2026-09-20.tsv`.
5. **Measurement** (`tools/dialogue/TranscriptCoverageProbe.java`, run with `t5_probe`; per-identity
   table `reports/top50-dialogue-coverage-2026-09-20.tsv`, placed list
   `reports/top50-dialogue-placed-npcs-2026-09-20.tsv`). Of the 3,398 placed identities (2,108
   distinct names), 1,559 identities (757 names) have no Talk option at all. Of the **1,839
   Talk-capable identities (1,351 names)**:

   | who answers Talk-to | identities before | identities after | names before | names after |
   |---|---|---|---|---|
   | banker path | 40 | 40 | 1 | 1 |
   | explicit native claimant (Cook, Gillie/Millie, masters, ...) | 19 | 19 | 16 | 16 |
   | legacy chain (safe id named in `handleOptionN`) | 77 | 77 | 54 | 54 |
   | transcript, legacy-tail route | 0 | **1,018** | 0 | 826 |
   | transcript, unported-id route | 0 | **222** | 0 | 183 |
   | mute: safe id, no transcript page / lines | 417 | 417 | 235 | 235 |
   | mute: refused id, no transcript | 46 | 46 | 36 | 36 |
   | **talking** | **136 (7%)** | **1,376 (75%)** | **71 (5%)** | **1,080 (80%)** |

   A name is counted once, in the first category the probe assigns to any of its identities;
   1,080 + 271 = 1,351. Talk options whose legacy ordinal falls outside 1..4 (no tail to hook): 0.
   **Biggest remaining mute groups** (placements): Goblin 51, Guard 23, Menaphite citizen 20,
   Barbarian 18, Wizard 12, Priest 9, Bartender 7, Khazard Guard 6, Ogre 5, Dwarf 4, Cave goblin 4,
   Captain 4; by source: `spawns.json` 231, modern areas 55 (36 no page + 19 refused ids without a
   page), Canifis 26, Falador 22, Barbarian Village 18, Havenhythe 14 (all refused ids), Ape Atoll 13,
   Prifddinas 13, Varrock 13, Ardougne 11. These are generic names whose wiki transcript is a
   disambiguation page or is entirely conditional/attack chatter.
   The "before" column is the audit's finding restated: the old 356-name table had no caller, so its
   coverage was 0 in production.
   *Measurement limit:* NPCs placed by hard-coded Java tables rather than a TSV
   (`Native950Transports`, `CharterShips`, `MagicCarpets`, `KaramjaFerry`, `Canoes`, `Clues`,
   `WarriorsGuild`, `Tutorial`, `SheepShearer`, `WitchsPotion`, `RestlessGhost`, `AgilityCourses`,
   `FireSpirit`, `IngredientGuides`; their ids live in struct arrays inside those classes) are not in
   the placed list and are counted on neither side. They are explicit claimants for their own
   options; an unclaimed Talk-to on one of them follows the same two routes as everything else.
6. **Pins** `resources/native950/dialogue-950.properties` (new, this stream's own): SHA-256 of the
   raw NPC definitions (index 18, shift 7, `tools/dialogue/DialoguePinProbe.java`) for the seven
   identities the acceptance depends on: 741 Duke Horacio, 284 Doric, 756 Dr Harlow, 657 Monk of
   Entrana, 278 Cook, 519 Bob, 669 Hazelmere (verify-fix addition: the legacy chain's non-returning
   claimant regression, see "Verification" below). The fallback itself needs no id: it is keyed by
   the 950 definition name the cache serves, which is exactly what makes it valid for
   renamed/repurposed ids.

## Line limits (chatbox pages)

`Native950Dialogues` has no server-side wrap: `speech()` joins its texts with a space and writes one
IF_SETTEXT to 1184:10 / 1191:10 (`message()` to 1186:3); the client wraps inside the component.
`tools/dialogue/DialogueBoxProbe.java` read the 950 cache geometry: 1184:10 and 1191:10 are text
components (type 4, font 26) with `aspectW/H = 1/1` and base 156x60, i.e. sized relative to the
chatbox host layer (parent 1184:2 -> 1477:750), and 1186:3 is font 207, base 56x55, also relative.
The capacity therefore depends on the client's chat-area layout, not on a fixed cache number, so no
exact character limit can be pinned. The evidence used instead: the longest line in a live-verified
hand-built native dialogue (the longest string literal in the eleven `Native950*Dialogue.java`
classes) is 180 characters; the harvester's page
target is **250 characters** (`MAX_PAGE`), which re-paged 60 of 7,555 wiki bullets (283 lines are
between 183 and 250). The loader's `MAX_TEXT = 400` stays as the hard validation cap. Whether a
250-character page fits without a scrollbar on every layout is not proven by these programs.

## Proof

Commands (Git Bash, `source <project>/temp/top50/tools.sh`), all re-run in
attempt 3 on the final tree:

- `t5_compile dialogue` - full compile: ok, no errors (`temp/top50/out/dialogue-compile-final.log`).
- `t5_run dialogue com.rs.game.player.client.Native950TranscriptsAcceptance` -
  **PASS: 1,690 checks over 63 encrypted inputs and 471 decoded frames** (the verify pass added the
  Doric-registry-class and Hazelmere-non-returning-claimant checks below; see "Verification").
  Real ISAAC NPC-click frames (opcodes 60/92/27 by slot), Continue/option frames (opcode 101) and
  the fixture's NPC viewport (`Native950NpcView.synchronize`), with the chatbox text decoded from
  the IF_SETTEXT frames the transport wrote. It proves, in order:
  - Duke Horacio (741, `createNative950` like a `spawns.json` row, safe id, legacy chain silent):
    encrypted Talk to opens `Native950TranscriptD` at node 0 with title "Duke Horacio" and the
    wiki's "Greetings. Welcome to my castle."; `started()` rises by exactly one; a Continue sent for
    1191, an option click for 1188, a 1186 Continue and a wrong 1184 component all leave the page
    where it is with no new text; the real Continue reaches the 2-option page; a forged third option
    is refused; option 2 enters node 2 and both lines arrive in order; the last Continue ends the
    conversation (no dialogue, chatbox host closed with IF_CLOSESUB); a Continue after the end does
    nothing; an unpublished NPC index is rejected before any dispatch; a controller whose
    `useDialogueScript` says no, and one whose `processNPCClick1` says no, each prevent the start;
    moving 12 tiles away cancels the conversation and a later Continue is refused; a click from
    five tiles away installs the walk and the conversation starts once, on arrival, and later ticks
    do not replay it; a walk packet cancels it.
  - Doric (284, `createNative950Diagnostic` like a city-overlay row, safe id): the six opening lines
    arrive on the right surfaces (message box, NPC, player, NPC, player, NPC) with the exact text,
    the third option enters the 11-line "advice" branch and every line arrives in order, alternating
    1184/1191, then it ends. Removing the NPC cancels the open conversation, a Continue afterwards
    advances nothing, and a replacement Doric starts a fresh conversation at node 0. A class named
    `Doric` is registered in the dialogue registry mid-test (standing in for what the bootstrap
    `Scanner.scan` does for any NPC whose name matches a `Dialogue` subclass) and Doric still talks,
    proving `handBuilt` is not consulted as a routing gate.
  - Dr Harlow (756, `repurposed` id, Varrock overlay): before this stream the router refused the
    click; now `npcSkill` claims it, the click alone opens nothing (approach first), the next tick
    opens "Buy me a drrink pleassh." exactly once, a vetoing controller blocks it, and a walk from
    five tiles away arrives and talks once.
  - Monk of Entrana (657, menu `[Travel|-|Talk to|-|-]`): slot 3 maps to legacy ordinal 2 and the
    option-2 tail hook opens the conversation; option 2 gives the player line and the monk's reply;
    slot 1 ("Travel") never reaches the fallback.
  - Cook (278): still `Native950CookDialogue`, `started()` unchanged. Bob (519): Talk to stays with
    the legacy chain (no transcript start), Trade still opens his shop (`Native950ShopUi.viewing`).
  - Hazelmere (669, Falador overlay, safe id, not an `npcSkill` claimant): the legacy
    `handleOption1` chain opens his shop (interface 1337) and runs on into the tail hook without
    returning; the transcript does not open on top of it (`containsScreenInter()` refusal).
  - Personalisation: a synthetic conversation renders "[sir/madam] Player" as the character's
    honorific and display name, a third speaker on the message box as "Name: line".
  - Logout: closing the session drops the open conversation, a new session inherits nothing, a
    Continue does nothing, and a fresh click starts a new conversation into Duke's nested branch.
- **Regression that fails before the fix (reproduced in attempt 3):** with the two hook files
  replaced by their e92f813 blobs (`git show e92f813:<file> > <file>` for `NPCHandler.java` and
  `Native950Interactions.java`, then `t5_compile_files dialogue` on both), the same program fails at
  its first assertion, `AssertionError: Encrypted Talk to did not open the transcript`
  (`temp/top50/out/dialogue-run-before-fix.log`); the files were restored byte-exact from copies,
  recompiled, and the program passes again.
- `t5_test dialogue Native950TranscriptsTest` - **OK (13 tests)** (run on both tables): shipped table
  shape, Gillie Groats' four-option tree, format-1 compatibility, defaults/endings, every refusal
  rule (columns, empties, control and non-Latin-1 characters, length caps, backward/self/zero/
  out-of-range targets, duplicate parents, prompt without options, unreachable nodes, missing
  opening, six options, a fourth option page, too many lines, too many NPCs, too many rows,
  two NPC names differing only by case).
- Regressions (`temp/top50/out/dialogue-run-<Class>.log`): `Native950CooksAssistantAcceptance`
  PASS (252 assertions), `Native950ShopAcceptance` PASS (39 PASS lines, among them interface and
  component resolution, central slot 1007, inventory slot 1008, the allow list and "Bob's Trade maps
  to 910 option 2 (shop), not 3 (repair)"), `Native950SlayerAcceptance`
  PASS (100 combat ticks, 240-241 encrypted native frames across repeated runs - this regression's
  own frame count has run-to-run variance unrelated to this stream's changes - 3 Slayer stat
  updates).
- `t5_probe dialogue tools/dialogue/TranscriptCoverageProbe.java com.rs.game.player.client.TranscriptCoverageProbe`
  - the table above (`temp/top50/out/dialogue-coverage-final.log`); the regenerated per-identity
  TSV is identical to the committed one.
- `t5_check_eol dialogue` - `0 rewritten file(s) found` before every commit.

## Attempt 3 changes (after 9891fd8)

- `core/com/rs/network/packet/impl/NPCHandler.java`: the attempt-2 edit had normalised five
  LF-only lines of this otherwise-CRLF file (491, 786, 795, 849, 1202) to CRLF. Restored to their
  baseline bytes, so the shared-file diff is the four hook insertions and nothing else.
- `tools/dialogue/harvest_transcripts.py`: `split_text` no longer drops a sentence longer than the
  cap (attempt 2 silently discarded such sentences); it pages at 250 characters on sentence
  boundaries with a word-boundary fallback. Regenerating from the cached pages changed 46 names:
  one extra page per over-long line, and four names whose section choice shifted because their
  text is no longer lost (Gnome banker now harvested; Holstein, Emissary of the Godless gains three
  lines; Ilona and Lady Meilyr select a different section). The six acceptance NPCs and Aubury/Hans
  are byte-identical to the attempt-2 table.
- `tools/dialogue/DialogueBoxProbe.java` (new): the component-geometry evidence above.
- `.gitignore`: `__pycache__/` (attempt 2 had committed a `.pyc`, removed).
- Report: the Talk-capable name total was wrong (1,111); it is 1,351 (2,108 - 757), and the
  "names before" column was added from the probe output (71).

## Persistence

None. No save tag allocated; nothing is stored per player (a conversation lives only in the
DialogueManager until it ends or is cancelled).

## Wiki citations

Every line in the table is the wiki's own wording from `Transcript:<NPC name>` (the page fetched by
name, redirects followed); the section chosen per NPC is recorded in
`reports/top50-dialogue-harvest-2026-09-20.tsv`. Examples asserted verbatim in the acceptance:
[Transcript:Duke Horacio](https://runescape.wiki/w/Transcript:Duke_Horacio),
[Transcript:Doric](https://runescape.wiki/w/Transcript:Doric) ("North of Falador > Before What's
Mine is Yours > First time talking to Doric"),
[Transcript:Dr Harlow](https://runescape.wiki/w/Transcript:Dr_Harlow),
[Transcript:Monk of Entrana](https://runescape.wiki/w/Transcript:Monk_of_Entrana),
[Transcript:Gillie Groats](https://runescape.wiki/w/Transcript:Gillie_Groats). Cache evidence: the
six NPC pins above, the menu labels printed by `DialoguePinProbe`, and the 1184/1191/1186/1188
component geometry printed by `DialogueBoxProbe`.

## Local approximations and remaining gaps (stated plainly)

- A transcript is the UNCONDITIONAL part of one wiki section. Quest-stage, item-held and
  achievement conditions (`{{Tcond}}`) are dropped, so a quest NPC's fallback is its pre-quest
  opening with the quest-starting option removed (Doric offers three of his four options). Shop,
  teleport and reward actions are dropped with their options; the shop NPCs keep their Trade route.
- Section choice is heuristic (scored headings). Where the wiki's only section is a quest state,
  that is what plays. The chosen section is listed per name in the harvest report. Nodes with more
  than 20 lines are cut to 20 (24 nodes), option pages deeper than 3 are dropped (83), a sixth
  option is dropped (2).
- A third speaker (another NPC interjecting) is shown on the plain message box as "Name: line"
  rather than with a wrong head.
- Option pages are asserted from the dialogue's own state and the 1188 open; the labels travel in
  RUNCLIENTSCRIPT 5589 and are not decoded by the acceptance. Client rendering (including whether a
  250-character page fits every chat layout) is not proven.
- 271 Talk-capable names (463 placements) stay mute: no Transcript page under that exact 950
  name (disambiguation titles such as "Cook", "Goblin", "Guard"), or only conditional/attack lines.
  Resolving disambiguations to a location-specific page would need a per-name mapping, which was
  not invented here.
- Java-placed NPCs (transports, charter ships, carpets, ferries, canoes, clues, Warriors Guild,
  tutorial, quest NPCs, agility, fire spirits, ingredient guides) are outside the harvest and the
  measurement; they answer through their explicit claimants.
- `handBuilt(name)` is diagnostic only and is no longer consulted by either route (verify-fix; it
  used to gate both, which was itself the audit's finding 4 turned into a live bug - see
  "Verification" below); safety comes entirely from the placement of the hooks (strictly after
  every explicit claimant and only when nothing above left a dialogue or a screen open).
- Legacy (non-native) sessions are untouched: `fallback` returns false for them.
- The fourth-option tail (`handleOption4`) hook is a plain call before its final `return`; no
  placed NPC currently has Talk to at legacy ordinal 4 (coverage probe: 0 unhooked ordinals).

## Commits

`5a27d63` audit; `9891fd8` implementation (attempt 2); `e7c855f` draft report + `.pyc` removal;
`14961e4` NPCHandler line-ending restoration + `.gitignore`; `07c1a0b` harvester paging fix,
`DialogueBoxProbe`, regenerated table; final commit = this report.

## Verification (adversarial)

An independent VERIFY pass re-ran every program from scratch and tried to refute each claim in this
report, the code comments and the pin file. 58 claims were spot-checked; 8 were refuted: four
defects in the code and data as committed at `8551b05` (the `handBuilt` routing gate, the missing
screen-interface refusal, the case-duplicate merge and the colour-template corruption - fixes 1 to
4 below) and four wrong numbers or descriptions in the report (rows 17, 18, 46 and 53). The
previous verifier's uncommitted work in the worktree was read, re-derived and kept where it proved
correct (commit `f37679b`); nothing of it was discarded.

### Fixes made by this pass

1. **`handBuilt(name)` was a live routing gate, and it muted a large part of the claimed coverage.**
   `fallback()`, `handles()` and `talk()` all refused when `DialogueHandler` knew a class of that
   name. `com/rs/Scanner.java:33` registers **every** `Dialogue` subclass under its simple class
   name (`DialogueHandler.add`), and `Native950Bootstrap.java:559` runs that scan in production, so
   `handBuilt("Man")`, `handBuilt("Bob")`, `handBuilt("Cook")` and `handBuilt("Daffyd")` are all
   true on a live server (classes `Man`, `Bob`, `Cook`, `Daffyd` exist under
   `game/com/rs/game/player/dialogue/impl/`). The coverage probe and the acceptance run in JVMs that
   never call `Scanner.scan`, so the measurement counted those NPCs as talking while production
   would have refused them - the audit's own finding 4 turned into a live bug. The gate is removed
   from all three routes; `handBuilt` is kept as a diagnostic only. Safety is unchanged, because it
   never came from that answer: both hooks sit strictly after every explicit claimant, and decline
   when a branch above left a dialogue open. Regression: the acceptance registers a class named
   `Doric` through `DialogueHandler.add` mid-test (what the bootstrap scan does) and asserts Doric
   still talks; that assertion fails against the pre-fix `Native950Transcripts`.
2. **`fallback()` could open a conversation on top of a screen a legacy branch had just opened.**
   Some `handleOption1` branches act without returning; id 669 (Hazelmere) opens shop 1337 and runs
   on into the tail. `fallback` now also declines on
   `player.getInterfaceManager().containsScreenInter()`. This cannot over-refuse: `handleOption1`
   begins with `player.stopAll(false)` (`NPCHandler.java:173`), which closes interfaces, so a screen
   open at the tail was opened by this click. New pin `npc.669` and an acceptance section that
   drives the click and asserts the shop is open, no transcript started and `started()` unchanged.
3. **Two NPC names differing only by case silently merged into one doubled conversation.** Lookup
   is `name.toLowerCase(Locale.ROOT)`, and the shipped table held both `Pillory guard` and
   `Pillory Guard` (7 + 7 lines -> a 14-line opening that played each line twice) and both
   `Gnome banker` and `Gnome Banker`. `parse` now refuses the whole resource on the second spelling,
   and the harvester folds the duplicate spelling into the first one it sees (7 names) and adds its
   placements to that identity. New JUnit test `namesDifferingOnlyByCaseAreRefused` asserts the
   refusal, that a *speaker's* case is still free, and that the shipped `Pillory guard` opening is
   7 lines; it fails against the pre-fix table.
4. **The harvester put colour codes into the text.** `{{Color|#1b1983|text|#cebb9b}}` puts the
   colour first and the text second, but `clean()` matched the generic one-argument form and kept
   argument 1, shipping `Hazelmere: #1b1983 I accept my fate.` and
   `Helwyr: ... battlefield ability to #00FFFF.`. The colour form is now matched first; both lines
   are the wiki's wording again.
5. **Report numbers corrected** (see the refuted rows below): the table totals, the baseline row
   count, the longest hand-built dialogue line, and the description of `Native950ShopAcceptance`'s
   output.

### Spot checks

| # | Claim | Verdict | Evidence |
|---|---|---|---|
| 1 | The legacy tail hook sits at the end of `handleOption1..4` | CONFIRMED | `core/com/rs/network/packet/impl/NPCHandler.java:1337, 1814, 2076, 2197`, each the last branch of its RouteEvent callback |
| 2 | The `NPCHandler` diff is exactly those four two-line insertions | CONFIRMED | `git diff e92f813..HEAD -- core/.../NPCHandler.java` = 4 hunks, +8 lines, 0 deletions |
| 3 | The five LF-only lines of `NPCHandler.java` were restored | CONFIRMED | baseline blob and branch blob both 0 CR bytes; `t5_check_eol dialogue` = `0 rewritten` |
| 4 | `Native950Transcripts.handles` is the last term of `npcSkill()` | CONFIRMED | `Native950Interactions.java:1274` |
| 5 | The unported-id branch is the last branch of `processNpcSkillApproach` | CONFIRMED | `Native950Interactions.java:1426`, after the `processNPCClick1..4` gate at `:1308-1314` |
| 6 | Those NPCs had no other route (the router refused them) | CONFIRMED | `Native950Interactions.java:1529` is reached only after `npcSkill(...)` returns false at `:1506` |
| 7 | A dialogue present at the tail means a branch above claimed the click | CONFIRMED | `prepareNpcInteraction()` (`:1568`) calls `cancelConversations()` before dispatch |
| 8 | `containsScreenInter()` cannot over-refuse | CONFIRMED | `handleOption1` runs `player.stopAll(false)` -> `closeInterfaces()` (`Player.java:6472/6483`) before the RouteEvent |
| 9 | `start` starts an instance, never a registry key | CONFIRMED | `Native950Transcripts.start` -> `startDialogue(new Native950TranscriptD(), npc, conversation)`, then re-reads `getDialogue()` |
| 10 | Every page re-checks `near()` | CONFIRMED | `Native950TranscriptD.start/run` both call `Native950Transcripts.near` first |
| 11 | A forged option index cannot advance or end the conversation | CONFIRMED | `Native950Dialogues.acceptsResponse` (`:118`) bounds 1188 components to `(c-8)/5 < optionCount` before `run` is entered |
| 12 | No node deeper than `MAX_DEPTH` can carry options | CONFIRMED | `build()` computes hops for declared *and* undeclared targets, so an option at depth 3 would make its target depth 4 and be refused |
| 13 | Legacy (non-native) sessions are untouched | CONFIRMED | `fallback` returns false on `!player.isNative950()` |
| 14 | Nothing is persisted; no save tag | CONFIRMED | no `Native950Save*` file in `git diff --stat e92f813..HEAD` |
| 15 | `handBuilt` is not consulted by either route | CONFIRMED after fix 1 | REFUTED at `8551b05`; `grep -rn handBuilt` now finds only the method, one acceptance assertion and one unit test |
| 16 | `Scanner.scan` registers every Dialogue subclass by simple name, and production runs it | CONFIRMED | `Scanner.java:33`, `DialogueHandler.add:70`, `Native950Bootstrap.java:559`; classes `Man`, `Bob`, `Cook`, `Daffyd` exist |
| 17 | Table totals (names, rows, spoken, player, third-party) | **REFUTED** | report said 1,155 / 10,232 / 7,614 / 2,657 / 289; the table holds 1,150 / 10,227 / 7,609 / 2,653 / 288 (the 10,232 was the file's line count, header comments included). Report corrected |
| 18 | "was 356 names, 807 rows" at the baseline | **REFUTED** | `git cat-file blob e92f813:resources/native950/npc-transcripts-950.tsv` = 356 names, **812** rows. Report corrected |
| 19 | 445 branching conversations, 757 prompts, 1,861 options, 99 message boxes | CONFIRMED | counted in the shipped table and printed by the harvester |
| 20 | The table has no case-duplicate names | CONFIRMED after fix 3 | REFUTED at `8551b05` (`Pillory guard`/`Pillory Guard`, `Gnome banker`/`Gnome Banker`) |
| 21 | The harvester reproduces the shipped table | CONFIRMED | `python tools/dialogue/harvest_transcripts.py --offline` -> 1,150 NPCs, 10,227 rows, 445 branching, `depth_cut 83, option_overflow 2, lines_cut 24` - the report's own figures |
| 22 | 855 no page, 103 no usable lines, 1,150 harvested, 7 duplicate spellings, 2,115 names | CONFIRMED | status counts of `reports/top50-dialogue-harvest-2026-09-20.tsv` |
| 23 | 3,398 placed identities, 2,108 distinct names | CONFIRMED | harvester and coverage probe both print it; the coverage TSV has 3,398 rows, 2,108 case-insensitive names (2,115 case-sensitive) |
| 24 | 46 `*-npcs-950.tsv` city overlays | CONFIRMED | `ls resources/native950/*-npcs-950.tsv` = 46 |
| 25 | 1,253 cached transcript pages + `missing.txt` | CONFIRMED | 1,254 files under `temp/top50/wiki/dialogue/transcripts/`; 1,150 harvested + 103 no-lines = 1,253 |
| 26 | No wiki markup, no line over 250 characters, no character outside printable Latin-1 | CONFIRMED | scan of all 10,227 rows: 0 hits for `{{`/`}}`/`[[`/`'''`/HTML tags/entities/hex colours; max line 250 |
| 27 | The table is LF, as the baseline was | CONFIRMED | baseline blob 0 CRLF / 813 LF, branch file 0 CRLF / 10,232 LF |
| 28 | The colour-template corruption existed before this pass | CONFIRMED | cached `Hazelmere.wikitext:53` is `{{Color|#1b1983|We live in dark times, but my resolve is strong.|#cebb9b}}`; the `8551b05` table shipped `#1b1983 I accept my fate.` |
| 29 | Duke Horacio's opening line and its options are the wiki's | CONFIRMED | live fetch of `Transcript:Duke_Horacio` contains `* '''Duke Horacio:''' Greetings. Welcome to my castle.`, `===Historical dialogue===` and `{{Topt|What happened to the castle?}}` |
| 30 | The harvester's page cache is genuine wiki text | CONFIRMED | `transcripts/<name>.wikitext` is byte-identical to the independent `t5_wiki` fetches for Doric, Gillie Groats, Hans and Aubury |
| 31 | Doric's section is "North of Falador > Before What's Mine is Yours > First time talking to Doric" | CONFIRMED | harvest TSV row and the cached page's headings |
| 32-38 | The seven pins (741 Duke Horacio, 284 Doric, 756 Dr Harlow, 657 Monk of Entrana, 278 Cook, 519 Bob, 669 Hazelmere): SHA-256, name, menu labels and validity verdict | CONFIRMED | `t5_probe dialogue tools/dialogue/DialoguePinProbe.java ... 741 284 756 657 278 519 669` reprints every pin line and comment exactly, including `Monk of Entrana menu [Travel|null|Talk to|null|null]` and `Bob menu [Talk to|null|Trade|Repair-all|null]` |
| 39 | An unpinned id never verifies | CONFIRMED | acceptance asserts `!pinnedNpc(999999)` |
| 40 | `t5_compile dialogue` succeeds | CONFIRMED | full compile, exit 0, no errors |
| 41 | Acceptance PASS: 1,690 checks, 63 encrypted inputs, 471 decoded frames | CONFIRMED | re-run; the printed line matches exactly |
| 42 | The acceptance drives real encrypted input, not helper calls | CONFIRMED | `click()` writes `(opcode + clientCipher.getAsInt()) & 255`; `Fixture.response` writes opcode 101 the same way; frames are decoded back through the outbound ISAAC in `capture()` |
| 43 | One click starts exactly one conversation | CONFIRMED | acceptance compares `Native950Transcripts.started()` before and after each click, including the walking approach |
| 44 | `Native950TranscriptsTest` OK (13 tests) | CONFIRMED | `t5_test dialogue Native950TranscriptsTest` -> `OK (13 tests)` |
| 45 | `Native950CooksAssistantAcceptance` PASS (252 assertions) | CONFIRMED | re-run |
| 46 | `Native950ShopAcceptance` PASS "five PASS lines" | **REFUTED** (program PASSes) | the program prints **39** PASS lines; the four named checks are among them. Report corrected |
| 47 | `Native950SlayerAcceptance` PASS, 100 combat ticks, 240-241 frames, 3 stat updates | CONFIRMED | re-run: 240 frames, 3 Slayer stat updates |
| 48 | The acceptance fails before the fix | CONFIRMED | both hook files replaced by their `e92f813` blobs, `t5_compile_files`, re-run -> `AssertionError: Encrypted Talk to did not open the transcript`; files restored byte-exact (md5 unchanged), recompiled, PASS again |
| 49 | The coverage probe reproduces the committed per-identity TSV | CONFIRMED | re-run; `reports/top50-dialogue-coverage-2026-09-20.tsv` byte-identical afterwards |
| 50 | Every number in the measurement table | CONFIRMED | probe output: identities banker 40 / explicit 19 / legacy 77 / legacy-tail 1,018 / unported 222 / mute 417 + 46 / no-talk 1,559; names 1 / 16 / 54 / 826 / 183 / 235 + 36 / 757; before 136 (71 names), after 1,376 (1,080 names), 1,080 + 271 = 1,351 |
| 51 | Biggest mute groups and mute-by-source lists | CONFIRMED | probe output matches every figure quoted (Goblin 51 ... Captain 4; spawns.json 231, modern areas 36+19, Canifis 26, Falador 19+3, Havenhythe 14 refused, ...) |
| 52 | 0 Talk options outside legacy ordinals 1..4 | CONFIRMED | probe prints `Talk option whose legacy ordinal is outside 1..4 (no tail to hook): 0` |
| 53 | Longest hand-built native dialogue line is 182 characters | **REFUTED** | the longest string literal in the eleven `Native950*Dialogue.java` classes is **180** (`Native950WitchsPotionDialogue`); the longest joined `send*Dialogue(...)` call is 159. Report corrected |
| 54 | 283 lines are between 183 and 250 characters | CONFIRMED | counted in the shipped table: exactly 283 |
| 55 | The harvester re-paged 60 of 7,555 wiki bullets | UNVERIFIED | the shipped harvester keeps no such counter. Independent measurement: 119 `split_text` calls receive text longer than 250 characters, and paging adds 64 rows to the final table versus a paging-disabled run. Same order of magnitude; treat the exact pair as unverified |
| 56 | `t5_check_eol dialogue` prints `0 rewritten` | CONFIRMED | run against the final branch |
| 57 | No `.class`, `.pyc`, `data/playersaves/` or `data/modern947/` file in the branch tree | CONFIRMED | the one `.pyc` was added at `9891fd8` and deleted at `e7c855f`, as the report says; `.gitignore` now carries `__pycache__/` |
| 58 | "Player" in an NPC line is always the wiki's name placeholder | CONFIRMED | 73 non-player-speaker rows contain the word; none is a different use (no `Player-owned`, `Player killing`, ...), so `personalise()` only substitutes the placeholder |

### Unresolved

**High: none.**

**Low.**

- The harvester's page cache is one file per wiki title, and NTFS is case-insensitive, so two titles
  differing only after the first character share one cache file. `Transcript:Pillory Guard` has no
  wiki page (it is in `missing.txt`) yet is recorded as harvested, because it read the bytes cached
  for `Transcript:Pillory guard`. Both spellings are the same in-game NPC, so the shipped lines are
  right and the effect today is only that the kept spelling's "section" column comes from the other
  title's page; two genuinely different pages differing only by case would silently share one file.
- The report quotes the placed-name total both ways: 2,115 distinct cache spellings (section 4) and
  2,108 names after case-folding (section 5). Both are accurate; they are not the same count.
- "60 of 7,555 wiki bullets" (row 55) cannot be reproduced from the shipped tooling.
- Everything the original report lists under "Local approximations and remaining gaps" still stands
  and was not re-litigated here: dropped `{{Tcond}}` branches, heuristic section choice, third-party
  speakers on the message box, unproven client rendering of a 250-character page, and the 271
  Talk-capable names that stay mute.
