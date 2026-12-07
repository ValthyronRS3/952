# TOP50 #6 NPC dialogue at scale - round 3 audit (stream `dialogue3`, 21 September 2026)

Baseline `6761b31`, branch `r3/dialogue3`, worktree `temp/top50/wt/dialogue3`.
Specification: the round-3 prompt's four work items, whose own source is the
"Local approximations and remaining gaps (stated plainly)" section of
`reports/r2-dialogue2-2026-09-21.md`.
User instruction carried forward: **no quest content is implemented**; quest STATE is only read.

## (a) Defects found in the round-2 implementation

1. **A random list announced by a NON-BULLET italic line is lost entirely.** `sections()` keeps only
   lines that start with `*`, so the wiki's very common

   ```
   ==Without a Ring of Charos==
   ''One of the following dialogues plays at random:''
   *''Dialogue 1''
   ** '''Zoja:''' Out of my way, punk.
   ```

   loses the announcement; the `*''Dialogue 1''` bullets then classify as `skip`, `convert()` has no
   branch for `skip` at all, so their children are dropped and the page harvests as **no-lines**.
   **39 cached transcript pages** use this layout, and they include twenty-one of the seventy names
   round 2 left mute - the whole Canifis set (Alexis, Boris, Eduard, Galina, Georgy, Imre, Irina,
   Jeroen, Joseph, Ksenia, Lev, Liliya, Milla, Nikita, Nikolai, Sofiya, Svetlana, Vera, Yadviga,
   Yuri, Zoja). Round 2 reported these names as "no `Transcript:` page under any title"; that is
   wrong - `Transcript:Zoja` and its twenty siblings exist and are already in the page cache. The
   resolver never looked because the NAME-keyed harvest had already read the page and called it
   no-lines.
2. **An editorial italic bullet swallows its children.** `classify()` returns `skip` for
   `*''Dialogue 1''`, `*''(The player walks in)''` and the like, and `convert()` silently drops the
   whole subtree beneath it rather than carrying the speech it contains.
3. **Coin guards ignore the money pouch.** `PlayerState.carrying(995)` is
   `Inventory.getAmountOf`, while the engine's own definition of having money
   (`Player.hasMoney`, and what `ShopViewer.buy` spends) is backpack + pouch. A player whose coins
   are in the pouch sees the "without" branch. Round 2 stated this as a residue; it is a defect.
4. **`tools/dialogue/TranscriptCoverageProbe.java` hard-codes `wt/dialogue2`** as its worktree, so
   re-running the measurement from another worktree measures the previous stream's files.
5. **The harvester's output paths are stamped `r2-dialogue2-*`**, so a round-3 run overwrites the
   previous round's evidence files instead of writing its own.

## (b) Missing content the framework can support

1. **The 2,292 dropped condition occurrences.** Of the 1,310 distinct texts:
   - `If the player has enough money` (151) and `If the player does not have enough money` (154),
     plus eleven more spellings, **318 occurrences** - engine state, dropped only because the
     wording names no number. The number is on the page: the wiki writes
     `{{Tact|removes=25 coins}}` in the branch that takes it, `'''Player:''' You pay 30 coins...`
     inside it, or a price line immediately above the group (`...will cost you 30 coins.`).
   - Skill levels in a wording round 2 does not read: `If the player has 99 Dungeoneering`,
     `If the player does not have 89 Mining`, ~30 occurrences.
   - An item the player holds (`With Excalibur in the backpack`, `With clay rings in backpack`,
     `If the player has the totem piece in backpack`) and equipment
     (`If the player has a ring of charos (a) equipped`, `If the player is wielding Silverlight`) -
     evaluable through `Inventory.getAmountOf` / `Equipment.getAmountOf` once the item NAME is
     resolved to a 950 item id and pinned.
   - `If the player has an empty inventory` / `If the player's backpack is full` - already
     expressible as `space=28` / `full=1`.
   Genuinely non-engine and to be left dropped and counted: clue-trail state ("If the trail
   continues"), farming patch growth, Menaphos city-quest type, achievement/task/reputation state,
   "Only the first time", quiz answers, Grand Exchange state, overrides, world type, leagues.
2. **The 110 remaining mute placements (70 names).** Defect (1) above answers 21 of the names
   outright. The rest split into: names whose only candidate `Transcript:` titles are for a
   different thing entirely (Barbarian - the titles are `Barbarian Teleport`, `Barbarian bed`, ...),
   a group the placing table's tile can decide (Goblin, 13 identities, 51 placements, against
   `Transcript:Goblin (Goblin Village)`), and names with a genuine wiki page but no transcript.
3. **247 resolved identities point at a page with no transcript or no usable lines**
   (146 `mute-no-page`, 101 `mute-no-lines`). Defect (1) covers part of this too.
4. **Measurement.** The round-2 table is split into "placed by a source the drain calls today"
   (2,251) and "overlay-only" (1,142). Item 4 of the prompt asks for the probe to be re-run over
   every placement source; that is what round 2's table already does, but it must be re-run on
   round 3's table and the two-column split restated.

## (c) Out of reach, and why

- **A sixth option is impossible.** Interface 1188 has exactly five option rows and script 5589
  takes one int and six strings; proven in round 2 (`reports/r2-dialogue2-option-script-950.txt`).
- **Characters per chatbox page cannot be pinned to a cache number**: 1184:10 / 1191:10 / 1186:3
  are relative-sized text components.
- **352 of the 362 catalogue quests are not implemented by this port**, so
  `Native950QuestRegistry.status` can only answer "not started" for them. A "Before `<quest>`"
  branch therefore plays for everyone. This is the server's truth, not an approximation.
- **Quest content is out of scope this round** at the user's instruction.
- **Client rendering is unproven**: no program here draws a chatbox page.
- Conditions that are not engine state at all (clue trails, farming growth, achievements,
  reputation, "only the first time", quiz answers, league state) stay dropped and counted.

## Plan, in priority order

1. The lost random lists and editorial italic bullets (defects 1-2) - the largest mute group.
2. Money conditions with the amount resolved from the page, counting backpack + money pouch
   (defect 3 and missing content 1).
3. Skill, carried-item and equipment conditions, with a pinned item table.
4. The remaining mute identities: decide a group by the placing table's tile where the wiki
   supports it, and leave the rest mute with a reason each.
5. Re-measure over every placement source; keep the four acceptance programs green; report.
