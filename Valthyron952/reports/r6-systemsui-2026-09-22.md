# Round 6 stream `systemsui` - report (2026-09-22)

Branch `r6/systemsui`, worktree `temp/top50/wt/r6-systemsui`, baseline `029136b`. Audit:
`reports/r6-systemsui-audit-2026-09-22.md` (committed first, e5a1608). Goals #37, #43, #35, #33, #2; live defects
D10, D11, D14; the two long-failing Destroy acceptances. Save feature tag **22** is used (pre-assigned to this
stream). Every identifier below was re-derived from the 950 cache (probes under `tools/r6systemsui/`), the
client's CS2 (complete round-3 decoder) and the RS3 wiki in this session.

## 1. What changed, and what the client must send or draw for it to be true

### 1.1 World-map button 1465:11 (goal #43)
- The cache arms 1465:11 with option mask 62 (ops 1-5 transmitted) and script 1331 relabels them at runtime:
  op1 "World Map", op2 "Clear Marker" (only while varp 2807 is set - this server never sets it), op3 "World
  Select", op4 "Skybox and Filter Settings", op5 "Toggle High Contrast Mode". Real clicks on this button
  arrive as `Interface action 1465:11 option=1 slot=-1 item=-1` (236 lines across the saved live logs), so
  ops 3-5 arrive the same way with option 3/4/5.
- New owner `game/.../client/Native950SystemsUi.java`, one hook in `Native950Interactions.button` right after
  `worldMap.handle`: op3 answers "World 1 is the only local world currently available." (the wording
  `Native950ExitUi` already uses for its World Select button); op4 opens Skybox and filters; op5 toggles
  varbit 55460; op2 is ignored because it is never labelled here.
- Wiki `Skyboxes and filters`: "The Skybox and Filters interface can be found by right-clicking the world
  map bottom-right button" and "The player can also save a custom skybox using the Advanced tab and have it
  loaded upon logging in."

### 1.2 Skybox and filters, interface 623 (goal #43) - `Native950SkyboxUi.java`
- **Mount** (cache): 623:28's onLoad 8420 names window slot key 1040; enum 7716[1040] = struct 38865
  "Central Interface (Overlay)", param 3505 = 1477:730, param 3503 = 1477:728. 1477:728 is a 512x352
  centred wrapper and 1477:730 and 623:28 fill their parents (`OverlaySlotGeometryProbe`), so no resize
  script is needed. The server opens 623 on 1477:730 (not walkable), shows 728, arms the row slots
  623:37[0..19] and the static buttons with op mask 2, and republishes the four varp-8259 varbits so script
  2875 draws the current choice.
- **State** (cache 2/69, re-decoded): varp 8259 = 28041 skybox (bits 0-15), 42883 filter (16-28), 42884 tab
  (29-30), 42885 apply saved data on login (31); varps 8264-8267 = 42898-42909 (Advanced); varp 11718 bit
  15 = 55460 high contrast. A scan of all 21,098 scripts finds no client write to any of them, so the server
  owns them. Values go out as varbit packets, never as whole varps (varp 11718 holds other bits).
- **Routes**: tabs 623:43/45/47 -> 42884 = 0/1/2 (script 2876); a row click is IF_BUTTON1 on 623:37 with
  slot = enum key (script 2875 builds one child per enum row through 10899 with `cc_setop(1,"Select")`);
  tab 0 sets 28041 from enum 15005 (20 skyboxes), tab 1 sets 42883 from enum 15006 (16 filters); script
  2873's switch table (decoded from the script trailer) locks skybox rows 8, 9, 10, 14-19 behind unlock vars
  this server never sets, the client gives those rows no op, and a forged click is refused ("You have not
  unlocked that skybox."); 623:67 toggles 42885 (script 10416); the X (623:41, script 29 -> 1187 -> 675)
  arrives as CLOSE_MODAL or IF_BUTTON and closes (a CLOSE_MODAL within 1.5 s of opening is treated as the
  open settling, the same grace the shop, exit menu and Makeover use); moving, dying or being locked
  closes it.
- **Persistence**: feature tag 22, 69 bytes = version byte 1 + 17 big-endian ints (28041, 42883, 42884,
  42885, 42898-42909, 55460), each bounded by its cache bit width, the skybox and filter by their enum
  sizes and the tab by 0-2; an all-default player stores no tag. A foreign/corrupt field decodes to the
  defaults and is left untouched until the player changes a setting. `Native950SystemsUi.bootstrap`
  (one line in `Native950Interactions.bootstrap`) republishes every non-zero value at login.
- **The client must**: accept IF_OPENSUB 623 on 1477:730 and run 8420/2875/2876; send IF_BUTTON1 on
  623:37 with the child index as slot; and apply the skybox/filter/contrast from the varbits. The last one
  is not provable offline (live step 4).

### 1.3 High Contrast (goal #43)
Op 5 flips varbit 55460 (varp 11718 bit 15; read by scripts 182, 2526, 2832, 2875, 11987, 18307), persists
it in tag 22 and republishes it at login. No message is sent (none is known from retail); the server logs
"High contrast mode on/off".

### 1.4 Curtsy (goal #37) - `Native950Emotes.java`
Script 4717 labels row 2: struct 1783 "Bow" gives op1 "Bow"/op2 "Curtsy"; for the other gender it swaps to
struct 1789 "Curtsy" (wiki `Curtsy` infobox `id = 1789`) with op1 "Curtsy"/op2 "Bow". The Curtsy op of either
gender used to return with nothing at all. It is now routed and **answered** with "Curtsy is not available
yet.": no cache table links an emote to a sequence (structs 1783/1789 carry only name/sprite params; a scan of
all 8,677 enums, 35,607 structs and the params of all 38,084 sequences finds nothing naming 1789 or pairing
with Bow's 858), the wiki gives only a video, and no local source implements it. The brief forbids guessed
sequences, so the animation is DEFERRED. The Bow op still plays 858 for both genders.

### 1.5 Friends Chat (1109) and Clan (1440) buttons (goal #33)
While the Social page has the face mounted (1440 at 1448:3, 1109 at 1448:5), every server-bound op answers:
"Friends Chat is not available on this server." (1109:7/13/38/39/42/48/55/62) or "Clans are not available on
this server." (1440:22/29/51/72/79/86/100/108/116/124/132/140/157/165/173). The pure client view toggles
1440:90/143/145/147 stay client-owned (no message). An unmounted face is not answered.

### 1.6 Makeover Mage, Hairdresser, Thessalia (goal #35)
- `Transcript:Makeover Mage`: "Sure, do it." -> interface opens, no equipment condition. Both refusals in
  `Native950Makeover` (open and Confirm) are gone; `commit` keeps its withheld-bodies rollback.
- `Transcript:Hairdresser`: "Yes, please." -> Appearance interface opens, no condition. The three refusals in
  `Native950Hairdresser` are gone and closing now always restores the unequipped preview to the real look
  (it used to skip that when anything was worn).
- `Transcript:Thessalia`, Change-clothes: weapons or armour -> her line "You can't try them on while wearing
  armour. Take it off and speak to me again." (now spoken in the NPC chatbox, 1184:10); overrides -> "You
  must deactivate any outfit overrides you have active before you can change your clothes." (game message);
  otherwise the editor opens.

### 1.7 Diagnostics
- **D11** (`Native950Interactions.reject`): the full stop is appended only when the reason has no terminal
  punctuation (`Native950SystemsUi.sentence`). Live lines 422-429 rejected "Combat is not available for that
  creature yet.", which the player received as "...yet.."; the regression uses the money pouch's "Your money
  pouch is empty.".
- **Unrouted actions** (`Native950Interactions.java` fallthrough, `binding == null`): now prints
  `[Valthyron952] Unrouted interface action <if>:<comp> option=.. slot=.. item=.. (no adapter claimed it)`.
- **D14** (`Native950GameTransport`): the first sighting of each unhandled opcode now logs
  `bytes=N hex=<first 32 bytes>` ("..." when longer).

### 1.8 D10 bindings
- `resources/native950/ui-bindings-950.json` declares varp 10348 (`hets_oasis_masonry`) and varbits
  50890-50893 (bits 0..3). Login used to log "Dropped sendConfig(10348, 1/3/7/15)"; now varp 10348 = 15 reaches
  the wire. Locs 122443/122452/122459/122463 transform on exactly these varbits (survey `R6VarbitLocProbe`), so
  the client should now draw Het's Oasis masonry cleared.
- Varbit 1899 (varp 689 bit 4) is the flag script 2935 reads to grey out Hop Worlds / Exit to Lobby / Logout /
  Report Issue / Ribbon Setup / Edit Layout. `Native950ExitUi.publishCombatFlag` publishes it at login and on
  every change of `inCombat` - the same test `logoutRefusal` uses ("You cannot log out until 10 seconds after
  combat.") - so the buttons are greyed exactly while logout is refused. The legacy stance writer
  (`CombatDefinitions.java:482`, which only fired on stance changes and was dropped anyway) is skipped for
  native players so there is one owner.

### 1.9 The Destroy acceptances (long-failing)
- What the real flow sends and mounts: the Destroy click is IF_BUTTON8 on 1473:5 (live line in
  `reports/destroy-option.md` s8: `Interface action 1473:5 option=8 slot=18 item=49444`); the answer box is
  cache group 1183 on 1477:750, whose buttons 6/7/8 are pause buttons (native option mask 1, pauseText)
  answered by dialogue opcode 101 (`tools/DestroyEventMaskProbe.java`). Both acceptances drive exactly that.
- Why they failed: both use the easy clue 2677 as their Destroy fixture, and `Native950Clues.handlesItem`
  claimed cache option 5 for every easy clue item, the sealed clue, the scroll box and the casket, answering
  with its own 1188 menu ("Destroy one item?" / "Destroy it" / "Keep it"). They passed on 18 Sep
  (`logs/fourthpass-Native950DestroyAcceptance.log`) and have failed since clues landed.
- Which side was wrong: the production code. Wiki `Clue scroll (easy)`: `destroy = Are you sure you want to
  destroy this item? This item cannot be reclaimed.` - the standard destroy box - and cache param 5417 on 2677
  is that box's warning line. Fix: Clues no longer claims Destroy; `Native950InventoryDestroy.destroy`
  requires a readable trail before removing anything and, in the same owner-thread transaction, lets the
  trail follow (`Native950Clues.afterDestroyed`: an active clue or box ends the trail, each destroyed casket
  drops its FIFO reward - the old per-item semantics), rolling every slot back if it cannot. Reward caskets
  stack in the 950 cache, so Yes takes one from a stack and All takes the stack.

### 1.10 Tooling (goal #2)
- `tools/death2/cs2_decode_950.py` now delegates to the complete `tools/verify_950_ui_scripts.py` with the
  round-3 evidence (`reports/ui-scripts-950-evidence.json`: exact + positional maps) and the client's operand
  widths. Same public API. Measured: baseline **20,918 decoded / 180 failed**, now **21,098 / 0**
  (`python tools/death2/cs2_decode_950.py --coverage`); `tools/uidrops/show950.py 2935` works through it.
- `tools/verify_950_components.py` pins FLAT to the 950 cache on import. Measured: baseline library import
  -> FLAT = `C:\Users\developer\Desktop\rs3cache\cache` (947) and 1465:11 hashes `39ed6dd1...`; now FLAT =
  `950RevTest\cache` and 1465:11 hashes `7c8b227a...`, the pinned value.
- The project-root files are outside the scratch repo; the replacement plan is in section 7.

## 2. Files

New: `game/com/rs/game/player/client/Native950SystemsUi.java`, `Native950SkyboxUi.java`,
`Native950SystemsUiAcceptance.java`; `resources/native950/systemsui-950.properties` (189 SHA-256 pins);
`tests/modern947/Native950SystemsUiTest.java`; probes `tools/r6systemsui/*.java`; the integrator redirect
`tools/r6systemsui/integrator/verify_950_ui_scripts.py`.
Changed: `Native950Emotes`, `Native950Makeover`, `Native950Hairdresser`, `Native950Clothing`, `Native950ExitUi`,
`Native950Clues`, `Native950InventoryDestroy`, `CombatDefinitions` (one guarded line),
`network/.../Native950GameTransport`, `tools/death2/cs2_decode_950.py`, `tools/verify_950_components.py`.
Shared files (minimal, in this stream's regions): `Native950Interactions.java` (one hook after
`worldMap.handle`, the fallthrough log line, `reject`, one line each in `closeModal`, `afterMovement` and
`bootstrap`), `resources/native950/ui-bindings-950.json` (five var entries inserted before
`canoe_transform_slices`), `com/rs/tools/modern/Native950CachePreflight.java` (one verify line after
`Native950WorldMap.verify()`).
Test expectations deliberately changed (not loosened): `Native950MakeoverAcceptance` "new equipment prevents
commit" -> "worn equipment does not block Confirm" and "worn equipment prevents open" -> "worn equipment does
not block opening"; `Native950HairdresserAcceptance` "equipment added before Apply prevents commit" -> "worn
equipment does not block Apply" (both per the transcripts); `Native950CluesAcceptance` answers Destroy on
1183 (No = 8, Yes = 7) instead of the old 1188 menu; `Native950UiDropsAcceptance` REFUSED_VARPS drops 10348;
`Native950BindingsTest`'s fake cache gains the four decoded masonry varbits.

## 3. Persistence

**PERSISTENCE_CHANGED: yes, feature tag 22** (69 bytes, version 1; layout in 1.2). Tag 14 (clues) is unchanged
in format; only who calls its update changed. No other save field.

## 4. Commands and results

```
source <project>/temp/top50/tools.sh
t5_compile r6-systemsui                                             -> exit 0 (full compile, final tree)
t5_run r6-systemsui com.rs.game.player.client.Native950SystemsUiAcceptance
  -> PASS systemsui: 4906 checks, 34 encrypted inputs, 1585 decoded encrypted frames (13 sections, incl. a
     full disposable save and relogin through Native950SaveStore)
t5_test r6-systemsui Native950SystemsUiTest ... (20 classes)        -> OK (210 tests)
t5_check_eol r6-systemsui                                           -> --- 0 rewritten file(s) found
```
Area acceptances on the branch (all PASS, logs `temp/top50/out/r6-systemsui-acc-*.log`): SystemsUi, Destroy
(383 frames), Rewards, Clues (2,496-2,506 checks; the count follows the random trail length), UiDrops, Makeover (841), Hairdresser (1,258), Clothing (4,005),
Emotes (234), CapeEmotes (7,290), ExitUi (269), Ui, Lodestones, Social (6,026), PublicChat (7,887), Agility,
AgilityFourthPass, Melee, Death, DeathsOffice, MusicUi (2,691), Navigation, ComponentDecoder (104,285/104,285),
Trade (6,744), LifeSigns (5,988), and `com.rs.tools.modern.Native950CachePreflight` PASS.

### Baseline regressions (run against 029136b, not asserted)
The baseline tree was exported (`git archive 029136b`), the branch's regression programs were dropped into it
and it was compiled and run the same way (`temp/top50/out/r6-systemsui-base.sh`, `-base-run.sh`; results in
`temp/top50/out/r6-systemsui-baseline-regressions.log`). Each `-Dsystemsui.sections=` section on 029136b:

| section | on 029136b | on the branch |
|---|---|---|
| login (D10) | FAIL "D10: login still drops varp 10348" | PASS |
| combat (1899) | FAIL "D10: varbit 1899 follows the 10-second combat window" | PASS |
| fullstop (D11) | FAIL "... (got [Your money pouch is empty..])" | PASS |
| unrouted | FAIL "a click no adapter claims prints a distinct 'Unrouted interface action' line" | PASS |
| map | FAIL "op 3 World Select answers" | PASS |
| skybox | FAIL "op 4 opens Skybox and filters (623) on the overlay slot 1477:730" | PASS |
| relog (tag 22) | FAIL (stops at op 3) | PASS |
| curtsy | FAIL "male op 2 Curtsy is answered, not silently dropped" | PASS |
| social | FAIL "Join Chat (1109:13) answers" | PASS |
| hex (D14) | FAIL "D14: an unhandled opcode is logged with a hex preview of its payload" | PASS |
| mage | FAIL "the Makeover Mage opens interface 900 while armour is worn" | PASS |
| hair | FAIL "the Hairdresser opens Customisations > Appearance while armour is worn" | PASS |
| thessalia | FAIL "Thessalia speaks her transcript line in the NPC chatbox (got null)" | PASS |
| Native950DestroyAcceptance | FAIL "Confirm-destroy group 1183 was not attached to 1477:750" | PASS |
| Native950RewardsAcceptance | FAIL "Destroy did not open the confirm-destroy group" | PASS |
| Native950CluesAcceptance (updated) | FAIL "Destroy left active ownership" | PASS |
| Native950MakeoverAcceptance (updated) | FAIL "worn equipment does not block Confirm" | PASS |
| Native950HairdresserAcceptance (updated) | FAIL "worn equipment does not block Apply ..." | PASS |
| death2 decoder coverage | 20,918 / 180 failed | 21,098 / 0 |
| components library import | reads the 947 cache (1465:11 `39ed6dd1...`) | 950 cache (`7c8b227a...`) |

## 5. Approximations and limits (stated plainly)

- Rendering is unproven offline: skybox/filter/high-contrast drawing from the varbits, and whether the client
  paints 623 in the overlay slot exactly as derived. Live steps 3-5 settle it.
- Curtsy is answered, not animated (no verified sequence).
- The Advanced tab's twelve value buttons and Save / Load default / Load save answer "Advanced skybox settings
  are not available on this server yet."; their varbits are still persisted and republished but cannot be
  edited.
- High Contrast has no chat message (none is known from retail).
- The Social faces are mounted by registration in the acceptance, not by driving the ribbon.
- `Native950SkyboxUi` closes on any tile change; retail's exact close rule for this overlay is unknown.

## 6. DEFERRED

- **Curtsy animation** - no cache table, wiki value or local source identifies its sequence; guessing is
  forbidden. Needs a live capture or client-side evidence of the sequence id.
- **Advanced skybox values and Save/Load** - the value prompt, its scale (the page prints value/10) and what
  Save/Load store are server-authored and absent from the client.
- **Friends Chat / Clans proper** - unverified wire (survey #33).
- **Root tooling, AGENT-BRIEF and HANDOFF text** - outside the scratch repo; plan below for the integrator.

## 7. TOOLING REDIRECT FOR THE INTEGRATOR

Apply after merge (all paths under `<project>`). Hashes measured today.

1. `protocol-analysis/ui-scripts-950-evidence.json` (sha256 `c218c696...`, 192,001 bytes, 1,163 mappings)
   **<- copy of** `Valthyron952/reports/ui-scripts-950-evidence.json` (sha256 `dcd8ac54...`, 567,782 bytes).
   Why: the round-3 file is a strict superset - all 1,163 old `opcodeMap947to950` entries are identical in it,
   24 more exist, and every old top-level key is present (plus `opcodeMapPositional947to950`,
   `opcodeWidths950`, client widths and names). Root consumers that read only `opcodeMap947to950`
   (`tools/powers_row_slots.py`, `tools/prayer/decode_prayer_scripts.py`, `tools/retaliate/_cache950.py`,
   `tools/shops3_shop_scripts.py` and their Valthyron952 copies) keep working and gain the 24 mappings.
2. `tools/verify_950_ui_scripts.py` (sha256 `aaf3706d...`, 9,761 bytes, 20,918/21,098)
   **<- copy of** `Valthyron952/tools/r6systemsui/integrator/verify_950_ui_scripts.py` (after merge), a thin
   redirect that loads `Valthyron952/tools/verify_950_ui_scripts.py` (sha256 `04604ebe...`) and re-exports every
   public name. Why a redirect and not a copy: the complete decoder reads its registry tables from
   `HERE.parent/reports/r3-decoder3-cs2-*.tsv`, which exist only under `Valthyron952/reports`. Tested from a
   scratch location: 21,098 / 21,098 decoded. The API is compatible (`decode(data, inverse)` still returns the
   same 5-tuples; `widths950` is an optional extra argument).
3. `temp/top50/AGENT-BRIEF.md` line 65 -> replace with:
   "- The client's own CS2 scripts answer "what does the client do with this UI" (prices printed, option
   labels, what a button sends). Decoder: `Valthyron952/tools/verify_950_ui_scripts.py`
   (`decode(data, inverse, widths950)`; the project-root copy is a redirect to it), map in
   `Valthyron952/reports/ui-scripts-950-evidence.json` (`opcodeMap947to950` plus `opcodeMapPositional947to950`,
   widths `WIDTHS950_CLIENT` updated with `opcodeWidths950`) - 21,098 / 21,098 scripts. The shortest
   importable API is `tools/death2/cs2_decode_950.py` (`decode`, `show`, `strings`). When importing
   `verify_950_components.py`, it now pins the 950 cache itself. Known opcodes are listed in `HANDOFF-950.md`
   (live test 4) and the shop/prayer entries."
4. `HANDOFF-950.md` lines 279-280: point "`tools/verify_950_ui_scripts.py`'s decoder and the opcode map saved
   in `protocol-analysis/ui-scripts-950-evidence.json`" at the complete pair named in item 3 (or note that the
   root pair is now the round-3 redirect/superset).
5. The user updates the memory note `950-client-script-decoding.md` with the same pointer as item 3.

## 8. LIVE TEST STEPS

Order chosen so an early failure does not block later steps. Server log lines are in the console.

1. **Login** (any character). Fixed: no `Dropped sendConfig(10348` line at login (and, later, no
   `Dropped sendConfigByFile(1899` line after a fight). Broken: four `Dropped sendConfig(10348, 1/3/7/15)`
   lines right after "UI bindings: varp 10348 has no 950 binding".
2. **Exit menu in combat**: attack any creature, then open the exit menu (minimap exit button) within 10 s.
   Fixed: Logout / Exit to Lobby / Hop Worlds are greyed out; close it, wait 10 s out of combat and reopen it:
   they are normal again. Broken: they look normal in combat and only Logout's confirm answers "You cannot log
   out until 10 seconds after combat.".
3. **World map right-click**: right-click the world-map button (bottom right of the minimap) and choose
   "World Select". Fixed: "World 1 is the only local world currently available." Broken: nothing happens.
4. **Skybox and filters**: right-click the world map, choose "Skybox and Filter Settings". Fixed: the
   "Skybox and filters" window opens with Skybox/Filters/Advanced tabs; click the Filters tab, pick
   "Greyscale" (or any filter) - the world changes colour; pick the Skybox tab and "Dusk" - the sky/lighting
   changes; Nightstone and the other quest skyboxes show locked. Broken: nothing opens and the log shows
   `Unrouted interface action 1465:11 option=4` (or nothing). If the window opens but the world does not
   change, the varbits reach the client but it does not render from them - report that.
5. **Relog**: with a skybox and filter chosen, log out and back in. Fixed: the same skybox and filter are
   active straight after login. Broken: the default look returns.
6. **High Contrast**: right-click the world map, "Toggle High Contrast Mode". Fixed: the server log prints
   `High contrast mode on for player N` (and the client may switch to high contrast); again turns it off.
   Broken: nothing in the log.
7. **Curtsy**: open Emotes; as a male, right-click Bow and choose "Curtsy" (as a female, left-click Curtsy).
   Fixed (this round): chat says "Curtsy is not available yet." - the animation itself is deferred. Broken:
   nothing at all. The Bow option still bows.
8. **Social buttons**: Community > Social; in the Friends Chat panel click "Join Chat", in the Clan panel
   click "Join Clan Channel". Fixed: "Friends Chat is not available on this server." / "Clans are not
   available on this server." Broken: silence.
9. **Makeover with armour**: wear any armour (e.g. `;;item 1117` then Wear) and use "Makeover" on the Makeover
   Mage. Fixed: the Makeover interface opens. Broken: "Remove your worn equipment before
   requesting a makeover." (The Mage is placed near 2916,3323.) Then "Hair-cut" on the Falador Hairdresser
   with the armour still on: fixed opens the Appearance page; broken says "Remove your worn equipment before
   changing your hair."
10. **Thessalia**: keep the armour on and use "Change-clothes" on Thessalia (Varrock). Fixed: she says "You
    can't try them on while wearing armour. Take it off and speak to me again." in the chatbox. Broken: a
    grey game message "Remove your worn equipment before changing clothes."
11. **Destroy a clue**: `;;item 2677`, right-click the clue, Destroy. Fixed: the destroy box ("Are you sure you
    want to destroy this item? This item cannot be reclaimed if destroyed.", Yes/No) appears; No keeps it, Yes
    removes it and prints "You destroy the clue scroll (easy)." Broken: a "Destroy one item?" menu with
    "Destroy it" / "Keep it".
12. **Diagnostics**: any click on an unported panel (e.g. a Hero > Achievements tab) prints `Unrouted interface
    action 1850:..`; the first unknown client opcode after login prints `... bytes=N hex=...`. A rejection
    message (e.g. attacking a refused creature) ends in a single full stop.

## Verification (adversarial)

Verifier pass on 2026-09-22 against `2ee6a4d` (baseline `029136b`). I read every changed file's diff, re-decoded
the client scripts with the worktree decoder (`tools/death2/cs2_decode_950.py`, `cs2_switch_950.py`,
`component_dump_950.py`), re-ran the enum probe, re-fetched the wiki pages, re-ran the acceptances and JUnit
classes, and re-ran the baseline regressions myself. For that I made a scratch worktree at 029136b, copied
`Native950SystemsUiAcceptance` into it, ran `t5_compile r6v-systemsui-base` and ran each section, then removed the
worktree.

### Spot checks (48)

| # | Claim | Verdict | Evidence |
|---|---|---|---|
| 1 | 1465:11 transmits ops 1-5 (mask 62) | CONFIRMED | component dump: optionMask 62, ops "Open World Map" ... "Toggle High Contrast Mode" |
| 2 | Script 1331 labels op2 Clear Marker, op3 World Select, op4 Skybox and Filter Settings, op5 Toggle High Contrast Mode | CONFIRMED | 1465:11 onLoad 334 calls gosub 1331; the default branch pushes (2..5, label) |
| 3 | Op 2 is labelled only while varp 2807 is set | CONFIRMED | `getvar 2807` branch_ne -1 and branch_ne 0 guard the "Clear Marker" push |
| 4 | 623:28 onLoad 8420 names slot key 1040 | CONFIRMED | component dump: `[8420, ..., "Skybox and filters", 21218, 1040]` |
| 5 | enum 7716[1040] = struct 38865, attach 1477:730, wrapper 1477:728 | CONFIRMED | decoded checks in `verifyCacheBindings()` run in every acceptance and in the preflight (PASS) |
| 6 | 28041/42883/42884/42885 = varp 8259 bits 0-15/16-28/29-30/31 | CONFIRMED | runtime home check; script 2875 reads getvarbit 28041/42883/42884/42885 |
| 7 | 42898-42909 on varps 8264-8267, widths 8 (x9), 20, 10, 12 | CONFIRMED | runtime home check matches `WIDTHS` |
| 8 | 55460 = varp 11718 bit 15 | CONFIRMED | runtime home check; 2875 reads it for the high-contrast warning |
| 9 | 50890-50893 = varp 10348 bits 0-3 | CONFIRMED | runtime home check; Bindings fixture |
| 10 | 1899 = varp 689 bit 4, read by 2935 | CONFIRMED | 2935 instruction 2 is `getvarbit 1899`; its strings are Hop Worlds / Exit to Lobby / Logout / Report Issue / Ribbon Setup / Edit Layout Mode |
| 11 | Enum 15005 has 20 rows (keys 0-19); enum 15006 has 16 | CONFIRMED | EnumDumpProbe: 0 Clear skybox .. 19 Amascut's Eye; 0 Clear filter .. 15 Greyscale |
| 12 | A row click is 623:37 with slot = row index | CONFIRMED | 10899 creates one child on its second component (623:37) at the running index and returns index+1 |
| 13 | Locked skybox rows are 8, 9, 10, 14-19 | CONFIRMED | 2873 switch table has 9 cases; each returns 0 (locked) while its unlock var is unset |
| 14 | A locked row gets no client op | CONFIRMED | 10899 skips `cc_setop(1,"Select")` when the lock argument is 0 |
| 15 | Tabs 623:43/45/47 set 42884 = 0/1/2 | CONFIRMED | dump: op "Select", mask 2, under 27/26/25; 2876 compares 42884 with 0/1/2 |
| 16 | The apply-on-login checkbox is 623:67 over 42885 | CONFIRMED | 2875 passes 623:66/67 and getvarbit 42885 to 10416; 67 has op "Select" |
| 17 | Close 623:41 = op1 "Close" plus onOp 29 | CONFIRMED | dump |
| 18 | The Advanced/Save/Load buttons are 51,54,57,61,72,76,80,88,93,97,101,109,49,65,69 | CONFIRMED | dump: each is an op "Select" child of the Sun/Fog/Volumetric rows or of the Save / Load default / Load save buttons |
| 19 | Nothing else in the engine writes the skybox varps | CONFIRMED | grep for 8259, 8264-8267, 11718, 28041, 4288x and 55460 |
| 20 | Tag 22 belongs to this stream | CONFIRMED | R6-BRIEF.md assignment |
| 21 | Tag 22 is 69 bytes, bounded, and survives save and relogin | CONFIRMED | JUnit round trip and corrupt cases; the acceptance reloads through `Native950SaveStore` (length 69, version 1) |
| 22 | Bow/Curtsy swap in 4717 (struct 1783 Bow, 1789 Curtsy) | CONFIRMED | 4717 instructions 87-117 |
| 23 | The wiki gives no Curtsy sequence | CONFIRMED | `Curtsy` infobox: `id = 1789`, `anim = Curtsy.mp4` |
| 24 | The Curtsy op is answered for both genders and Bow still plays 858 | CONFIRMED | acceptance section `curtsy` |
| 25 | 1109 server-bound buttons | CONFIRMED | 7/13/42/48/55/62 carry ops with mask 2; 38/39 are hidden list rows with blank ops (they are answered too, which is harmless) |
| 26 | 1440 view toggles 90/143/145/147 are client scripts | CONFIRMED | each has onOp 4627/4459/4455/4457 |
| 27 | The Social faces mount at 1448:3 and 1448:5 | CONFIRMED | `page.4.3.faces=1440,1109,...`; Navigation mounts slot n at component 3+2n |
| 28 | The Makeover Mage transcript has no equipment condition | CONFIRMED | `Transcript:Makeover Mage` |
| 29 | The Hairdresser transcript has no condition | CONFIRMED | `Transcript:Hairdresser` |
| 30 | Thessalia's armour line and override message | CONFIRMED | `Transcript:Thessalia` lines 33-36 |
| 31 | The Makeover commit still works with armour worn | CONFIRMED | bodies are withheld only for invalid item definitions or assets (GlobalPlayerUpdater), never for worn armour |
| 32 | D11 comes only from `reject()` | CONFIRMED | no other `reason + "."` concatenation |
| 33 | D14 32-byte hex preview | CONFIRMED | `hexPreview`; acceptance `hex` |
| 34 | Distinct unrouted log line | CONFIRMED | acceptance `unrouted` |
| 35 | Wiki destroy text for the easy clue | CONFIRMED | `Clue scroll (easy)`: `destroy = Are you sure you want to destroy this item? This item cannot be reclaimed.` |
| 36 | Easy reward caskets stack | CONFIRMED | `Reward casket (easy)`: `stackable = Yes` |
| 37 | The acceptances send Destroy the way the live client does | CONFIRMED | Clues fixture op 5 = opcode 66 = IF_BUTTON8, matching the live `1473:5 option=8` |
| 38 | Destroy rolls every slot back if the trail cannot follow | CONFIRMED | code read; JUnit `anUnreadableTrailRefusesBeforeAnythingIsRemoved` |
| 39 | death2 decoder 20,918/180 -> 21,098/0 | CONFIRMED | ran both versions |
| 40 | The components import read 947 (39ed6dd1) and now reads 950 (7c8b227a) | CONFIRMED | ran the baseline module and the branch module |
| 41 | The round-3 evidence file is a superset of the old one | CONFIRMED | all 1,163 old `opcode950` values are identical; 1,187 entries; no top-level key missing |
| 42 | Root tooling hashes c218c696 / dcd8ac54 / aaf3706d / 04604ebe | CONFIRMED | sha256sum |
| 43 | 189 SHA-256 pins, verified at startup | CONFIRMED | 189 keys; enum and struct keys use >>>8 and >>>5; preflight PASS |
| 44 | SystemsUi acceptance: 4906 checks, 34 inputs, 1585 frames | CONFIRMED | my run printed the same |
| 45 | 20 JUnit classes, 210 tests | CONFIRMED | `OK (210 tests)` |
| 46 | The regressions fail on 029136b | CONFIRMED | my baseline runs of login, combat, fullstop, unrouted, map, skybox, curtsy, social, hex, mage, hair and thessalia failed with the messages in section 4; Destroy failed "Confirm-destroy group 1183 was not attached to 1477:750"; Rewards failed "Destroy did not open the confirm-destroy group" |
| 47 | Shared-file edits are minimal and in the owned regions | CONFIRMED | Interactions: 6 single-line changes; bindings json: 5 inserted entries; preflight: 1 line; `t5_check_eol` 0 rewritten |
| 48 | "Clues (2,497-2,506 checks)" | REFUTED (wording) | my run printed 2,496; corrected to 2,496-2,506 |

### Symptom check (real client)

- D10 varp 10348 at login: **GONE**. The binding exists and the acceptance decodes varp 10348 = 15 on the login wire.
  Whether the client then draws the masonry as cleared depends on the loc transforms, which cannot be checked offline.
- D10 exit-menu greying (1899): **LIKELY GONE**. The varbit follows the same combat test as the logout refusal.
  Script 2935 builds the menu, so the greying shows when the menu is opened, not while it is already open.
- D11 double full stop: **GONE**.
- D14 hex preview and the unrouted line: **GONE** (server-side log only).
- World Select (op 3): **GONE**. The cache mask transmits op 3 and the reply is a plain game message.
- Skybox and filters (op 4): **LIKELY GONE** for "the window opens". It is unproven offline whether the client renders
  the skybox or filter from varbits 28041/42883 or needs a server environment packet; live step 4 settles it.
- The skybox survives a relog: **LIKELY GONE**. The varbits are republished at login; rendering is as above.
- High Contrast (op 5): **LIKELY GONE**. Varbit 55460 is toggled and persisted; rendering is unproven.
- Curtsy animates: **NOT GONE**. It is answered, not animated. No cache, wiki or source evidence names the sequence,
  and guessing is forbidden, so the deferral is correct.
- Join Chat / Join Clan reply: **LIKELY GONE**. Both faces are mounted by the real Social page; the acceptance
  registers them by hand.
- Makeover Mage and Hairdresser with armour: **GONE**.
- Thessalia's line: **GONE** (NPC chatbox 1184).
- Clue Destroy uses the retail 1183 box: **GONE** (same IF_BUTTON8 wire as the live log).

### Fixes made
- Corrected the report's Clues check range to 2,496-2,506. No code defect was proven, so the code is unchanged.

### Unresolved
- HIGH: none. The Curtsy animation is a stated deferral with no evidence to build on, not a merge blocker.
- LOW: `walking()` does not close 623. Opening another interface (for example the world map, op 1) leaves the
  overlay registered until the player moves or presses X. Fixing it means editing the long shared `walking()` line in
  `Native950Interactions`, which is outside this stream's owned region.
- LOW: the unrouted-action line prints on every unclaimed click, not only the first, so client-only panels can make it
  noisy.
- LOW: script 2873's lock list is static. If a future quest sets one of those unlock vars, the client would offer the
  row but the server would still refuse it.
- LOW: the comment in `tools/verify_950_components.py` quotes the survey's 947 hash `94bb6e9e...`, but the report measures
  `39ed6dd1...` for the baseline import. Both are 947 bytes; the comment cites a different reading.

### Live test steps (verifier revision)
The implementer's steps in section 8 stand, with three clarifications:
- Step 2: attack a creature this server lets you fight, for example a Lumbridge chicken or Man. A refused target
  ("Combat is not available for that creature yet.") starts no combat and would look like a failure. Open the exit
  menu after the hit, because the greying is applied only when the menu is built.
- Step 4: if High Contrast Mode is on, the page itself says filter changes will not be visible. Make sure it is off,
  which is why step 6 comes later.
- Step 7: this round passes on the message alone. "A male's right-click Curtsy animates" cannot pass until a
  sequence id is verified.
