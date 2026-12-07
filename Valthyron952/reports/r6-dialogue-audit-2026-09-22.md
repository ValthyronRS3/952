# Round 6 `dialogue` audit (22 September 2026)

Stream `dialogue` (priority 4), goal #6 "NPC dialogue at scale". Worktree `temp/top50/wt/r6-dialogue`,
branch `r6/dialogue`, baseline `029136b`. Specification: section 6 "Stream 4" of
`temp/top50/r6/survey/SYNTHESIS.md`, the `quests`, `census` and `live` band reports, and the round-6
prompt. This audit was written before any code change; every figure below was re-measured on
`029136b` in this worktree.

Evidence produced for this audit:

- `t5_compile r6-dialogue` on the untouched baseline: **ok**.
- The baseline harvest re-run offline (`python tools/dialogue/harvest_transcripts.py --wt <wt> --offline
  --write`) reproduces the shipped `npc-transcripts-950.tsv`, mute map and speaker table
  **byte-identically** (`git status` clean afterwards): 1,832 conversations, 19,055 rows. So every
  harvester change in this round is measurable against the exact baseline table.
- `temp/top50/out/r6-dialogue-probe-src/R6DialogueMenuProbe.java` (run with `t5_probe`): the 950 menu,
  name and id-validity verdict of every NPC this stream touches (output quoted below).
- `temp/top50/r6/survey/census-work/legacy-npc-route-probe.log`: the census reproduction of the
  disconnect (re-read; the code path it names is unchanged at `029136b`).

## (a) Defects

### D1. Exchange / History on a distant GE clerk disconnects the player (severity: high)

Route, verified in the source at `029136b`:

1. `Native950Interactions.npc` finds no native claimant for clerk 24853 and calls
   `router.npcOption` (`Native950Interactions.java:1587`).
2. `Native950ActionRouter.npcOption` dispatches `NPCHandler.handleOption1` inside a `try`
   (`Native950ActionRouter.java:659-664`). The player is more than two tiles away, so the legacy
   branch installs a `RouteEvent` and returns; nothing throws yet.
3. When the walk ends, `Native950Interactions.afterMovement` runs
   `router.processRouteEvent()` with **no containment** (`Native950Interactions.java:1025`). The
   RouteEvent body calls `player.getGEManager().openGrandExchange()` (`NPCHandler.java:1048`, History:
   `:2017`). `geManager` is null for every native player (only the legacy constructor builds it,
   `Player.java:2267`), so a `NullPointerException` escapes `Native950Session.tickMove`.
4. `Native950World.phase` answers any escaped tick failure by closing that session
   (`Native950World.java:1361-1373`).

Affected placements (menu `[Exchange|-|Talk to|History|Favourites]` for all of them, probe output):
clerks 24853 and 24854 (Varrock Grand Exchange, `spawns.json` 3170,3489 / 3160,3495 / 3166,3486 and
three other `spawns.json` rows), 19911-19915 (Prifddinas overlay), 24539-24542 (Menaphos,
modern-area overlay), and the Grand Exchange Tutor 6521 (menu `[Talk to|-|-|-|-]`), whose name also
matches the legacy `contains("grand exchange")` test (`NPCHandler.java:457, 1047`). In reach, the
same branches fail synchronously and are contained, but the player then sees
"The 910 npcOption handler failed: NullPointerException." instead of any answer.

The containment gap is generic: any legacy `RouteEvent` body that throws (object or NPC) takes the
same unguarded path.

### D2. Wrong transcript section for the NPCs a new player meets first (harvester)

`tools/dialogue/harvest_transcripts.py` `score()` (lines 1231-1250) subtracts only 2 for
"historical"/"event"/"during", and adds 3 for the word "dialogue", so a `===Historical dialogue===`
child outscores its current parent. Shipped sections at `029136b` (`reports/r3-dialogue3-harvest-2026-09-21.tsv`):

| NPC | shipped section | current section on the wiki page |
|---|---|---|
| Duke Horacio | In Lumbridge Castle > **Historical dialogue** (Battle of Lumbridge, "Replay opening cutscene?") | In Lumbridge Castle ("Have you any quests for me?" -> "No, all is well.") |
| Man (23 identities) | **Man (worried)** (the THING scene) | Random Interactions (Lumbridge / Non-Lumbridge) |
| Woman (20 identities) | **Varrock** (the drunk: "giant hairy cabbages") | Generic (13-way random pool) |
| Veronica | **During the 2018 Halloween event** | After Ernest the Chicken (the "Before" section is only a `{{Tact|see}}` link) |
| Xenia | **Receiving the Helmet of Trials** | At the entrance to the Lumbridge Catacombs > Before The Blood Pact |
| Wise Old Man | Talk to > **Only on the first time** | (see D5: shadowed by legacy anyway) |

Two parser gaps keep the right pools from being readable even once they are chosen:

- `{{Trandom}}` (bullet or not) is not recognised as a random announcement, so the Man's
  "Random Interactions (Non-Lumbridge)" and the Woman's "Generic" pools are dropped whole by the
  round-3 "two sibling labels" rule (`flatten_notes`).
- `emit_random` drops a whole random list when ONE alternative holds anything other than plain speech,
  and every Man alternative ends in `{{tact|end}}`; the Woman's thirteenth alternative carries a
  `{{tselect}}`.
- The Man's Lumbridge pool is announced as "a random dialog play from a list of possible selections",
  which the `RANDOM` pattern does not match, and its player greetings are non-bullet bold lines that
  end the announced run.

### D3. Plain-bullet option menus are dropped (Hans and many more)

A `{{Tselect}}`-less menu written as `* Select an option` over plain `** <label>` bullets is dropped
by `flatten_notes` (round 3's safety fix). Measured over the 1,852 cached pages: **558 such
"Select/Choose an option" bullets on 226 pages**, 441 of them with only plain-label children.
Hans ships `Choose an option: [Talk about something else.]` -> "Hello. What are you doing here?" ->
end; the wiki continues with a plain menu (in charge / kill everyone / lost / castle / how long).

Two sibling layouts with the same meaning are also dropped or flattened:

- `{{Topt}}` bullets directly under a speech line with no `{{Tselect}}` (the Man's "Dialogue 2").
- Sibling `'''Player:'''` lines that each carry the NPC's reply as children: **81 runs on 42 pages**,
  including the Grand Exchange clerk, whose shipped conversation therefore plays five player lines in a
  row ("I want to access the Grand Exchange please." / "I want to collect my items," / ...), and the
  Hairdresser, Gnome child, Banker (Lletya).

### D4. `{{Tact}}` actions are never executed

Options whose branch only ACTS are dropped (`act_dropped` 4,503 in the baseline harvest stats), so the
general store's "Yes please. What are you selling?" is absent and "the shop opens" never happens from
Talk-to; Karim's "Yes please." sells no kebab (wiki: `{{Tact|removes=1 coin}} {{Tact|receives=kebab}}`).
The runtime (`Native950TranscriptD`) has no action row kind at all.

### D5. Legacy 910 branches shadow wiki transcripts or are custom private-server content

The transcript fallback sits at the END of the legacy `NPCHandler` chain, so any legacy branch wins.
Verified per NPC (probe menu, `NPCHandler.java` line, what the player gets):

| NPC (id) | Talk slot | legacy branch | what it does | native service already routed |
|---|---|---|---|---|
| Horvik (549) | 1 | `:1311` HorvikD | 910 text, then 910 shop 3 | Trade -> `Native950Shops` store 2076 |
| Lowe (550) | 1 | `:1315` LoweD | 910 text / shop | Trade -> store 2099 |
| Zaff (546) | 1 | `:1319` ZaffD | 910 text / shop | Trade -> store 2190 |
| Thessalia (548) | 1 | `:1331` Thessalia | 910 text, `PlayerLook.openThessaliasMakeOver` (interface 729, dropped by the 950 writer) | Trade -> store 2163, Change-clothes -> `Native950Clothing` |
| Aubury (5913) | 1 | `:1097` Aubury | 910 text | Trade -> store 2012 |
| Wydin (557) | 1 | `:1317` WydinD | 910 text / shop | Trade -> store 2187 |
| Scavvo (537) | 1 | `:1313` ScavvoD | 910 text / shop | Trade -> store 2140 |
| Ellis (2824) | 3 | `:1766` EllisD | 910 tanner text | Tan hide -> `Native950CraftingFourthPass` |
| Wise Old Man (2253) | 1 | `:1137` WiseOldMan | "Trivia point exchange / Skill capes store / ... / Claim diamond outfit", "Only platinum donators" | none needed |
| Pikkupstix (6988) | 1 | `:1335` | "... If not - get lost!" | Trade (summoning shop) |
| Druid (17170) | 1 | `:1052` | "You need to be a donator to talk to him." | none |

Each of the first ten has a shipped transcript (`npc-transcripts-950.tsv`); Druid has no
`Transcript:` page (harvest status `no-page`).

### D6. The acceptance protects the historical Duke menu

`Native950TranscriptsAcceptance.java:142` asserts `dukeTalk.node(0).options.size() == 2` and a
two-line node 2 - the shape of the Battle-of-Lumbridge section. It must follow the current section.

### D7. The coverage probe misreports position-gated claimants

`tools/dialogue/TranscriptCoverageProbe.java` creates every NPC at one fixed tile beside the fixture
player, so explicit claimants that check the NPC's own position (Morgan, Father Aereck, Aggie, the
Blue Moon bartender, per the quests band) are reported as transcript routes. It also still defaults
to the round-3 worktree path.

## (b) Missing content the framework can support

- Location-specific pools (Man "Random Interactions (Lumbridge)", Woman "Lumbridge"/"Draynor"/...)
  for identities that are only ever placed in one town: the identity-key mechanism
  (`id:<npcId>` + `dialogue-mutemap-950.tsv`) already supports a per-identity conversation.
- GE clerk History / Favourites: the menu is cache-authored; an honest reply is supportable without
  the GE.

## (c) Out of reach, and why

- **The Grand Exchange itself (#32).** No offer packet is derived (the census names a candidate opcode
  154, 21 bytes, unverified). Exchange therefore keeps opening the Sets page (the round-4 item-sets
  behaviour for 1419/2240/2241/2593) and History/Favourites can only answer honestly.
- **Veronica, Professor Oddenstein, Gertrude, Shilop, Wilough, Fluffs** are claimed natively by the
  `quests` stream this round; this stream only corrects their transcript SECTION.
- **Actions other than a shop open or a fixed coin price for one item** (teleports, quest item
  handovers, `opens=<interface>` for UIs this port has not bound) stay dropped: executing them needs a
  verified target and, for items, a name that resolves to one 950 id.
- **Conditions that are not engine state** (event dates, "first time", achievements) stay
  uncompiled, exactly as in round 3.
- **Persistence:** none needed; no save tag requested.

## Plan (priority order)

1. Contain deferred RouteEvent failures in `afterMovement` (reject that one action, keep the
   session) - regression through a real `Native950Session` tick that disconnects on `029136b`.
2. Claim the GE clerks and the Tutor natively (Exchange -> Sets, History/Favourites -> reply,
   Talk to -> transcript).
3. Harvester: never ship a historical/event/"During" section when a current one exists; prefer the
   Random-Interactions / Generic pools; read `{{Trandom}}`; tolerant random alternatives; plain-bullet
   and player-line menus; location pools for single-town identities.
4. Execute `{{Tact}}` shop opens and fixed coin-price purchases through `Native950Shops` and an atomic
   exchange.
5. Deny-list the legacy Talk-to branches above behind a native claimant (services stay native).
6. Correct the Duke assertion and the coverage probe; re-measure coverage.
