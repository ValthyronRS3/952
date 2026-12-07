# Level-up celebration — native 950

Branch `feature/level-up-celebration`, worktree `temp/skills4/wt/levelup`.

Before this change a native 950 player who levelled a skill got one `MESSAGE_GAME` line and
nothing else (`Skills.announceLevelUp`, native branch). This report records what retail does, what
the 950 cache actually contains, what is now driven, and every id that could not be established.

---

## 1. What retail does (RS3 wiki)

| Behaviour | Source |
|---|---|
| Fireworks play over the player on any level-up ("Level up fireworks … Plays when a player level up in any skill") | [Skills](https://runescape.wiki/w/Skills) |
| A level-up display appears, and the skill's icon flashes in the stats panel so the message is not missed in combat | [Skills](https://runescape.wiki/w/Skills), [Update:Level-up Messages](https://runescape.wiki/w/Update:Level-up_Messages) (21 May 2008) |
| "Every skill has a unique jingle that plays when the skill is levelled up. This jingle changes with each skill to be slightly more complex whenever the skill reaches level 50." | [Skills](https://runescape.wiki/w/Skills) |
| One jingle per skill for levels 1-49 and another for 50+; **exceptions** Necromancy (1-98 / 99-120) and Archaeology (1-49 / 50-98 / 99-120) | [Jingles § Level up jingles](https://runescape.wiki/w/Jingles) |
| Shared jingles: *Combat Level Up!* (on gaining a combat level), *Max Combat!*, *Level Milestone!* (a skill-total milestone), *Level Mastery!* ("Played at levels 99, 120, 150, and any 10m XP intervals past level 99 in a single skill"), *Max Level!* (max total level) | [Jingles § Special](https://runescape.wiki/w/Jingles) |
| Level 99 (skill mastery): "there is a **different fireworks animation** that can be heard by everyone nearby", plus a world broadcast `News: [Player] has achieved 99 [Skill]` | [Skill mastery](https://runescape.wiki/w/Skill_mastery) |
| Level 120 (true skill mastery): master skillcape unlock and its own message | [True skill mastery](https://runescape.wiki/w/True_skill_mastery) |
| 200m experience is the per-skill ceiling; no further levels | [Skills § Introduction](https://runescape.wiki/w/Skills) |

Exact chat lines, from [Transcript:Skills](https://runescape.wiki/w/Transcript:Skills):

```
You've just advanced a [Skill] level! You have reached level 120.
Well done! You've achieved level 120 [Skill]! You can now purchase a Master Cape from the respective skill master.   (red)
Well done! You've achieved the highest possible level in this skill!                                                  (red)
Well done! You've achieved the highest possible total level!                                                          (red)
```

The old native line ("Congratulations, you have just advanced a X level. You have reached level N.")
was not retail wording and has been replaced with the transcript's.

---

## 2. Cache evidence

### 2.1 Fireworks — the legacy 1765 / 199 question

The 910 `LevelUp` dialogue uses graphic **199** ordinarily and **1765** at 99/120. Both survive 950
unchanged, and this is checkable rather than assumed:

| | 199 | 1765 |
|---|---|---|
| index-21 definition (950) | `01 019b 02 0391 00` | `01 0792 02 3624 04 00c4 05 00c4 00` |
| model id / sequence id | 411 / 913 | 1938 / 13860 |
| definition identical 910 vs 950 | **yes** | **yes** |
| sequence file (index 20) identical 910 vs 950 | **yes**, `81dd1fc4b95c9e67…` | **yes**, `d36f4264b0e0e2f9…` |
| model file (index 47) identical | no (74262 → 72699 bytes) | no (9658 → 8983 bytes) |
| in the 6,962-entry player-effect identity table | `id.199` | `id.1765` |

The model-file difference is the normal re-export between revisions and is exactly what
`protocol-analysis/player-effects-950-identities.json` records for all four of its representative
spotanims (94, 184, 436, 1576): every one has `model47.same = false` while the config and the
sequence are identical. The model **ids** are unchanged, which is the identity that matters.

Both ids are already in `resources/native950/player-effect-identities-950.properties`, so they are
the only two fireworks that can actually reach the wire through `Native950PlayerEffects`;
`verifyCacheBindings()` asserts that as well as the raw pin.

Probe: `tools/levelup_effect_deps.py` (read-only, reuses `tools/verify_950_player_effects.py`'s
reader against `C:\Users\developer\Desktop\Valthyron-PS\data\cache` and this project's cache).

**Verdict: 1765 and 199 are still correct in 950.**

### 2.2 The jingles

The 950 cache holds all audio in index 40 (85,927 archives). Only 1,593 of them are named music
tracks (enum 1345 name, enum 1351 track→archive); **no** archive is named `… Level Up! …`, which
matches the wiki's own note that "jingles have no name that is visible in-game". So the ids cannot
be recovered from the cache by name.

They can be recovered from the wiki: each jingle's `File:` page carries the cache id in
`{{Non-free music track|type=jingle|id=…}}`, e.g. `File:Agility Level Up! (1-49).ogg` → `25881`,
`File:Level Mastery!.ogg` → `22669`. Every id taken from the wiki was then checked against this
cache (`tools/levelup_jingle_check.py`):

* all 52 exist as index-40 archives,
* all 52 begin with the `JAGA` audio container magic,
* the 47 that predate Archaeology/Necromancy are **byte-identical** in the 910 and 950 caches.

The table is `resources/native950/level-up-jingles-950.tsv` (key, skill, band start level, archive,
the wiki File: page it came from). SHA-256 pins for all 52 containers plus the two spotanims are in
`resources/native950/level-up-950.properties`, generated by `tools/LevelUpPinProbe.java` and
re-checked at startup by `Native950LevelUp.verifyCacheBindings()`, which
`Native950CachePreflight` now calls.

Bound jingles, by stat id:

```
 3 Constitution 21801 / 26066      15 Herblore     19800 / 18371
 5 Prayer       23761 / 28295      16 Agility      25881 / 25698
 7 Cooking      16418 / 16139      17 Thieving     22203 / 16918
 8 Woodcutting    940 /  7277      18 Slayer        5635 / (1-49 only)
 9 Fletching    18255 / 13196      19 Farming       7687 / 24055
10 Fishing       2232 /   992      20 Runecrafting 22396 / 13060
11 Firemaking   18607 /  6436      21 Hunter        7087 / 22171
12 Crafting      7572 /  3588      22 Construction 11796 / 11799
13 Smithing     19666 /  9352      23 Summoning     2265 /  4275
14 Mining       29782 / 29784      24 Dungeoneering 20525 / 23456
                                   25 Divination    2024 /  2021
                                   26 Invention    18913 / 18915
27 Archaeology  66728 (1-49) / 66730 (50-98) / 59334 (99-120)
28 Necromancy   81844 (1-98) / 81840 (99-120)
events: Level Mastery! 22669, Combat Level Up! 8614, Max Combat! 16696, Max Level! 3227
```

---

## 3. What fires on a level-up now

`Skills.announceLevelUp(skill, oldLevel)` hands a native player to
`Native950LevelUp.celebrate(player, skill, oldLevel)`. The legacy branch
(`startDialogue("LevelUp", skill)`) is untouched, as are `LevelUp.send104m` and its siblings.

1. **Chat line** — the Transcript:Skills wording, with the article chosen by the skill name's first
   vowel (so Attack/Agility/Archaeology/Invention get "an"; the 910 code's `startsWith("A")` missed
   Invention).
2. **Fireworks** — `setNextGraphics(new Graphics(199))`, or `1765` when the gain crossed level 99 or
   level 120. Emitted through the existing `Native950PlayerEffects` spotanim bridge, which refuses
   any id outside the verified identity table.
3. **Jingle** — one index-40 archive through the verified `MUSIC` frame, chosen by:
   `max total level → Max Level! · crossed 99/120 → Level Mastery! · reached combat 152 → Max
   Combat! · the skill's own band jingle · combat level rose → Combat Level Up! · otherwise
   nothing`.
4. **Milestone line** (red) when the gain hit the skill's cache cap, level 120 on a 120-cap skill,
   or max total level — the three red lines from the transcript, concatenated in transcript order.

**Multiple levels at once**: `commitExperience` already computes `levelDiff` and calls the
announcement once; the celebration is planned from `oldLevel → newLevel`, so a jump prints one line
naming the final level, plays one jingle for the final level's band, and still uses the mastery
fireworks if the jump passed through 99 or 120 (asserted by the acceptance with a 97 → 99 Fishing
jump).

**No level gained**: nothing fires at all (asserted).

### Milestones

| Case | Handled |
|---|---|
| Level 99 (any skill) | mastery fireworks 1765, *Level Mastery!* 22669, red "highest possible level in this skill!" when 99 is also the cap |
| Level 120 (120-cap skill) | mastery fireworks, *Level Mastery!*, red master-cape line **and** the cap line |
| Level 110 (110-cap skill) | ordinary fireworks + the skill's band jingle, plus the red cap line. The wiki documents a distinct fireworks animation for 99 only, so 110 does not get one |
| Max total level | *Max Level!* 3227 and the red "highest possible total level!" line, computed as every stat at its own cache cap (the rule `SkillsListener` already uses) |
| Max combat (152) | *Max Combat!* 16696 |
| 104,273,167 XP (virtual 120) and 200,000,000 XP | **not handled for native players**, unchanged from before this branch. `Skills.commitExperience` skips `announceExperienceMilestones` for native clients because `LevelUp.send104m` drives `World.sendWorldMessage` and the MySQL `News` queue. Legacy players keep it verbatim |
| *Level Milestone!* (total-level milestones) | archive 10315 exists but is **not** bound or played: the wiki's [Milestone](https://runescape.wiki/w/Milestone) page is flagged "Outdated … missing a lot of milestones", so the threshold table is not established |

---

## 4. What could not be bound

### 4.1 The level-up interface — not bound, and not faked

Established:

* Interface **1216** still exists in the 950 cache with **18 components** (index 3 group 1216).
* It is real, live UI: **20 cache clientscripts** carry component hashes for it, three of them
  (336, 3336, 12563) touching almost every component (`tools/LevelUpScriptRefProbe.java`).
* Its two data varbits still decode, and they decode as an icon and a level:
  `varbit 31168 → varp 5188 bits 0..5` (6 bits, the skill icon the 910 code wrote) and
  `varbit 31169 → varp 5188 bits 23..31` (9 bits, the level). The 910 code's
  `sendGlobalConfig(5188, …)` was writing that same parent varp
  (`tools/LevelUpVarbitProbe.java`).
* The per-skill "flash the skill icon" varbits survive too and are contiguous in the same order as
  the 910 table: 3267 → varp 1227 bit 0 (Attack), 3282 → bit 15 (Cooking), 3291 → bit 24
  (Dungeoneering), 20114 → bit 25 (Divination), 30199 → bit 26 (Invention).
* Root component **1477:734** — the component the 910 `SkillsListener` attached 1216 to
  (`setWindowInterface(InterfaceManager.LEVEL_UP_COMPONENT_ID = 734, 1216)`) — exists as a
  512×336 layer whose parent is 1477:732.

What is missing, and why that is not enough:

* **The 910 attachment is refuted.** No slot in enum 7716 (101 slots) attaches at 1477:734. The
  neighbouring pair 1477:732 / 1477:735 *is* slot **1007** (struct 21304), but nothing in the cache
  says slot 1007 holds interface 1216, and "one component below the attach point of a slot" is
  arithmetic, not evidence — exactly the kind of reasoning `Native950StatsUi` already refuses for
  the skills panel geometry.
* **The open sequence cannot be derived here.** The 950 clientscript encoding differs enough from
  947 that the project's 947 CS2 disassembler cannot decode script 336 at all (its instruction
  stream ends two bytes short of the declared boundary), so neither the script that opens 1216 nor
  its argument order can be read off. Deriving it needs the native-reversing pipeline that produced
  the existing `ui-bindings-950.json` entries, not a cache read.
* **The varps are not in the binding table.** Neither varp 5188 nor varp 1227 (nor varbits 31168 /
  31169 / 3267…) is declared in `resources/native950/ui-bindings-950.json`, so
  `Native950PacketDispatcher` would drop the writes as unbound ids. Declaring them would assert a
  binding this pass has not proven.

So the on-screen level-up display is **not** implemented, and no substitute screen is opened. The
fireworks, the jingle and the chat line are what the native player gets. The evidence above is
recorded so a UI pass with the reversing pipeline can pick it up.

### 4.2 Eleven jingles the wiki does not publish

The `File:` pages for **Attack, Strength, Defence, Magic and Ranged** (both bands) and **Slayer
(50-120)** carry an empty `id=`, in every revision of those pages. Those bands therefore play **no
skill jingle** rather than an invented archive.

A recovery attempt is recorded because it nearly worked and may be worth resuming:

* The wiki's published `.ogg` is a remux, not the cache bytes: page serial numbers and CRCs differ
  and the Vorbis comment packet is rewritten. But for a file uploaded straight from the cache, the
  Vorbis **identification** (packet 0) and **setup** (packet 2) headers survive byte-for-byte —
  proved on `Agility Level Up! (1-49).ogg` against archive 25881 (packet 0 and the 3,222-byte
  packet 2 both identical; `tools/ogg_packets.py`).
* Scanning all 85,926 index-40 archives for that fingerprint (`tools/JingleMatchProbe.java`)
  returns **24,478** matches — the setup header only encodes the encoder settings, which thousands
  of tracks share. Adding the stream's total granule position (duration, ±0.2 s) narrows Agility to
  102 candidates, still not unique (`tools/JingleMatchProbe2.java`).
* And the eleven unpublished files do not match at all: they were re-encoded with different Vorbis
  settings (setup hash `0fb27ef057a2…` for all eleven, against the cache's own settings), so no
  archive in index 40 shares their headers.

Mitigation, which is also what retail does: a level-up in one of those five combat skills that
**also raises the combat level** plays the verified *Combat Level Up!* jingle (8614), and 99/120
in them plays *Level Mastery!*. The acceptance walks Attack 31→42 and requires both outcomes to
occur (4 combat-level gains played 8614; the other 8 played nothing).

### 4.3 The jingle is played over the music channel

The 950 client has exactly **one** verified server audio frame: `MUSIC`, native opcode 107, which
*replaces* the streamed track (`Native950Packets.music`, `Native950Protocol.ServerPacket.MUSIC`).
Retail layers a jingle over the current music with a separate frame; that frame's opcode is not
derived in this port, and `Native950Protocol` deliberately carries no unverified opcode ("a wrong
opcode is not a visible failure on this client: it parses positionally").

So the jingle is sent as a `MUSIC` frame, routed through the session's `Native950RegionMusic`,
which remembers it and puts the region's own resource back when the client reports the jingle
finished (client opcode 110 — the completion notification the regional-music milestone already
derived and uses). Stated plainly:

* **Approximation**: for the few seconds a jingle plays, the regional track is not playing, and
  afterwards it restarts from the beginning instead of resuming. Retail would overlay it.
* With no session attached (an acceptance fixture), the frame is written directly and nothing is
  restored.
* A jingle that starts just before the player changes region is discarded by the region change, and
  a late completion report for it does nothing (unit-tested).

### 4.4 Other honest notes

* **Two skills levelling in the same tick** (combat XP to Attack and Constitution, say) queue two
  spotanims in two of the four legacy graphics slots and send two `MUSIC` frames, the second
  replacing the first. Retail tones the fireworks down in that case ("Toned down the amount of
  fireworks displayed when levelling multiple skills to milestones simultaneously" — Skills update
  history). Not implemented.
* **World broadcasts** for 99/120 (`News: [Player] has achieved 99 [Skill]`) are not sent for
  native players: `SkillsListener.listenForNews` and `LevelUp.send104m` go through
  `World.sendWorldMessage`, `HcimNewsManager` and the MySQL `News` queue, which the native path
  has never entered. Unchanged by this branch.
* **The skill-icon flash** (`LevelUp.switchFlash`) is not driven — see 4.1, the varp is unbound.
* `Native950LevelUp.combatLevel(...)` restates cache script 1432's members branch so the
  celebration can ask what the combat level was *before* this level-up without mutating anything.
  That duplication is guarded by a unit test that compares it against a real `Skills` instance's
  `getCombatLevelWithSummoning()` over 400 random stat sets.
* The jingle pin check is memoised per cache store, so the 50 KB container is hashed once per
  session rather than on every level-up (`Native950CachePreflight` is a separate program and does
  not run inside the server).

---

## 5. Files

New:

* `game/com/rs/game/player/client/Native950LevelUp.java` — the feature.
* `game/com/rs/game/player/client/Native950LevelUpAcceptance.java` — acceptance program.
* `tests/modern947/Native950LevelUpTest.java` — 20 JUnit tests.
* `resources/native950/level-up-jingles-950.tsv`, `resources/native950/level-up-950.properties`.
* `tools/LevelUp*.java`, `tools/JingleMatchProbe*.java`, `tools/SkillStructProbe.java`,
  `tools/*.py` — read-only probes.

Edited (each edit minimal and local):

* `game/com/rs/game/player/Skills.java` — `announceLevelUp(int)` → `announceLevelUp(int, int)`,
  native branch calls `Native950LevelUp.celebrate`; two call sites pass `oldLevel`. The legacy
  branch, the XP pipeline and the milestone helpers are untouched.
* `game/com/rs/game/player/client/Native950PacketDispatcher.java` — one new (non-override)
  `sendNative950Jingle` plus its sink setter, next to the music no-ops.
* `game/com/rs/game/player/client/Native950RegionMusic.java` — `playJingle`, a `jingle` field, and
  the restore branch in `requestReplay`.
* `game/com/rs/game/player/client/Native950Session.java` — three lines installing the sink.
* `game/com/rs/tools/modern/Native950CachePreflight.java` — one verifier call and the PASS text.

---

## 6. Commands and results

```
s4_compile levelup                                              -> exit 0
s4_run levelup com.rs.tools.modern.Native950CachePreflight      -> PASS (… and the level-up fireworks and jingles)
s4_run levelup com.rs.game.player.client.Native950LevelUpAcceptance
    PASS: no level gained: no chat line, no jingle, no fireworks
    PASS: ordinary level-up: retail chat line, spotanim 199, Cooking (1-49) jingle 16418
    PASS: band switch: 49 keeps 16418, 50 moves to 16139
    PASS: multiple levels at once: one celebration at level 53, one jingle, one chat line
    PASS: level 99: spotanim 1765, Level Mastery! 22669, cap line; a jump through 99 behaves the same
    PASS: level 120: spotanim 1765, Level Mastery!, master cape and cap lines
    PASS: Attack 31..42: fireworks and chat line every time, Combat Level Up! 8614 on the 4
          combat-level gains, no invented jingle on the other 8
    PASS: Archaeology/Necromancy exception bands, including a live Archaeology 105 level-up
    PASS: level-up celebration, 8 scenarios, 21 ticks, 194 decoded encrypted 950 frames
s4_test levelup Native950LevelUpTest                            -> OK (20 tests)
JUnit modern947.{Native950StatsTest, Native950StatsUiTest, Native950PlayerEffectsTest,
                 Native950RegionMusicTest, Native950StatWireTest, Native950SkillModelTest,
                 Native950SkillProgressTest}                     -> OK (91 tests)
s4_test levelup Native950CombatExperienceTest Native950SkillLevelCommandTest
                Native950RegionMusicCatalogTest Native950LevelUpTest -> OK (50 tests)
check-eol (master baseline 3fdd4f7 .. feature/level-up-celebration)  -> 0 normalised file(s)
```

`check-eol.sh` itself compares against the original pre-merge baseline `c1c2df5` and only knows
`skill/*` branch names, so it was run through a temporary `skill/levelup` alias and also re-run
with `BASE=3fdd4f7` (master) using the same arithmetic. Against master this branch normalises
**no** file. Against `c1c2df5` it reports one, `Native950Slayer.java` (CR 286/320 → 527/527) —
which this branch never touches: that file is byte-identical between master and this branch
(`git diff --stat 3fdd4f7 skill/levelup -- …Native950Slayer.java` is empty), so the hit is inherited
from a merged sibling branch. The alias branch was deleted again after the check so the merge step
sees only `feature/level-up-celebration`.

Full acceptance sweep of all 67 `Native950*Acceptance` programs in this worktree, against the real
cache: **66 passed, 1 failed**. The seven acceptances the shared brief lists as stale at the
original baseline (CraftingRouting, FishingCooking, Mining, Production, ProductionSecondPass,
Skilling, Smithing) all pass — the merged branches repaired them.

Two pre-existing failures were checked rather than assumed:

* **`Native950WorldAcceptance`** — `AssertionError: Spawn whitelist differs from independent
  species fixture: 26558`. Reproduced verbatim on **plain master (3fdd4f7) compiled from
  `temp/skills4/repo` with no changes of mine**, so it is a merged-master/`Valthyron952/data`
  mismatch (the acceptance reads the project's `data/npcs/spawns.json` through
  `-Dvalthyron952.data`, which has not been synced with master yet), not a regression from this
  branch.
* **`Native950RegionMusicSmoke`** — times out at `sendReplay`
  (`Native950RegionMusicSmoke.java:67`). Reproduced identically after reverting
  `Native950RegionMusic.java` and `Native950Session.java` to their master versions, recompiling and
  re-running, so the jingle handover is not the cause. The smoke programs are not part of
  `temp/skills4/baseline-acceptance-batch.json`, which covers only the `*Acceptance` programs.
