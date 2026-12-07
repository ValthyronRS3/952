# Round 6 stream `systemsui` - audit (2026-09-22)

Scope (from `temp/top50/prompts/r6/systemsui.md` and section 6 of `r6/survey/SYNTHESIS.md`): goals #37
(emotes), #43 (skybox/filters), #35 (makeover), #33 (social), #2 (tooling); live defects D10, D11, D14; plus
the long-failing `Native950DestroyAcceptance` / `Native950RewardsAcceptance`. Baseline `029136b`, worktree
`temp/top50/wt/r6-systemsui`, branch `r6/systemsui`. Save feature tag **22** is this stream's.

Everything below was re-derived in this session from the worktree source, the 950 cache (probes under
`tools/r6systemsui/`), the client's CS2 (the complete round-3 decoder, via the survey lister
`temp/top50/r6/survey/tools/cs2show.py`) and the RS3 wiki. Survey figures were re-checked, not copied.

## (a) Defects a player hits

| # | Defect | Evidence (re-verified) | Fix planned |
|---|---|---|---|
| A1 | **Curtsy is silently dropped.** | Client script 4717 (installed on 590:11) labels row 2: struct 1783 "Bow" gives op1 "Bow", op2 "Curtsy"; when the gender test is true it swaps to struct 1789 ("Curtsy", wiki `Curtsy` infobox `id = 1789`) with op1 "Curtsy", op2 "Bow". `Native950Emotes.handle` accepts only op1 for males and op2 for females, so the Curtsy op of either gender returns with no animation and no message. | Route both ops for both genders. See (c) for the sequence. |
| A2 | **World-map button 1465:11 ops 2-5 are dead clicks.** | Cache mask 62 on 1465:11 (ops 1-5 transmitted). Script 1331 relabels at runtime: op2 "Clear Marker" (only while varp 2807 is set, which the server never sets), op3 "World Select", op4 "Skybox and Filter Settings", op5 "Toggle High Contrast Mode". `Native950WorldMap.isOpenRequest` claims op1 only; ops 2-5 reach `Native950Interactions.button` line 1754 `rejectedActions++` silently. | op3: the single-world reply; op4: open interface 623; op5: toggle varbit 55460; op2: ignored (never offered). |
| A3 | **Skybox and filters (623) is unreachable.** | Interface 623 root 623:28 onLoad 8420 "Skybox and filters" with window slot key **1040** = enum 7716[1040] -> struct 38865 "Central Interface (Overlay)", attach **1477:730**, wrapper **1477:728** (`tools/r6systemsui/SlotProbe.java`). State: varp 8259 = varbits 28041 (skybox, bits 0-15), 42883 (filter, 16-28), 42884 (tab, 29-30), 42885 (apply saved data on login, 31); varps 8264-8267 = varbits 42898-42909 (advanced values); varp 11718 bit 15 = 55460 (high contrast). No client script writes any of them (setvarbit scan over all 21,098 scripts), so the server owns them. Script 2875 builds the skybox list from enum 15005 (20 rows) and the filter list from enum 15006 (16 rows) as dynamic children of 623:37 with op1 "Select" (script 10899, `cc_setop(1,"Select")`); script 2873 locks skybox rows 8-10 and 14-19 behind vars the server never sets (switch table decoded from the script trailer). Tabs are 623:43/45/47 ("Skybox"/"Filters"/"Advanced", script 2876); the apply-on-login checkbox is 623:66/67 (script 10416 over varbit 42885). Close 623:41 runs script 29 -> 1187 -> 675 (CLOSE_MODAL). Nothing in the engine references 623. | New owner `Native950SkyboxUi`: open on 1477:730, route tabs/rows/checkbox, persist on tag 22, republish at login, close on X / movement. |
| A4 | **High Contrast (varbit 55460) dead.** | See A2; read by scripts 182, 2526, 2832, 2875, 11987, 18307. | Toggle, persist on tag 22, republish at login. |
| A5 | **Friends Chat (1109) and Clan (1440) buttons fail silently.** | Both faces are mounted by the Social page (`navigation-950.properties` page.4.3 = 1440 at 1448:3, 1109 at 1448:5). Server-bound ops: 1109:7 "Open Settings", :13 "Join Chat", :42 "Toggle-LootShare", :48 "Kick/ban", :55, :62; 1440:22/29/51/72/79/86/100/108/116/124/132/140/157/165/173. No adapter claims them. The friend-channel server writers are `strict(... "unverified")` in `Native950PacketDispatcher`. | Reply "... is not available on this server." for server-bound ops while the face is mounted; client-only view toggles (1440:90/143/145/147) stay client-owned. |
| A6 | **Makeover Mage refuses a player wearing armour.** | `Native950Makeover.java:47` and `:82`. `Transcript:Makeover Mage` has no equipment condition ("Sure, do it." -> interface opens). | Remove both refusals; keep the withheld-bodies rollback in `commit`. |
| A7 | **Hairdresser refuses any worn item.** | `Native950Hairdresser.java:55/57/100`. `Transcript:Hairdresser`: "Yes, please." -> Appearance opens, no condition. Its `retire` only restores the preview when unequipped (`:154`). | Remove the refusals; restore the preview unconditionally on close. |
| A8 | **Thessalia's refusal is a non-retail game message.** | `Native950Clothing.java:49`. `Transcript:Thessalia`, Change-clothes: weapons/armour -> NPC line "You can't try them on while wearing armour. Take it off and speak to me again."; overrides -> "You must deactivate any outfit overrides you have active before you can change your clothes." | Thessalia speaks her line (NPC chatbox); overrides give the transcript message. |
| A9 | **D11: rejection messages end in "..".** | `Native950Interactions.reject` (line 2637) appends "." unconditionally; e.g. `Native950MeleeCombat.java:207` returns "Combat is not available for that creature yet." (live log lines 422-429) and `beginPouchWithdraw` rejects "Your money pouch is empty.". | Append "." only when the reason has no terminal punctuation. |
| A10 | **D10: varp 10348 dropped at every login.** | Live log lines 185-189. `Native950AgilityCourses.publishVariables` writes varbits 50890-50893 (varp 10348 bits 0-3, re-decoded) through the legacy facade; varp 10348 is not declared in `resources/native950/ui-bindings-950.json`. Locs 122443/122452/122459/122463 transform on exactly these varbits (survey `R6VarbitLocProbe`). | Declare varp 10348 and varbits 50890-50893 in the binding table; pin their definitions; flip `Native950UiDropsAcceptance`'s REFUSED_VARPS expectation (named in the report). |
| A11 | **D10: varbit 1899 (varp 689 bit 4) dropped; the exit menu never greys out in combat.** | Live log 300-308. Script 2935 (the 1433 quick-options builder) greys Hop Worlds / Exit to Lobby / Logout / Report Issue / Ribbon Setup / Edit Layout while 1899 == 1. The only writer is legacy `CombatDefinitions.java:482` on stance changes. `Native950ExitUi.logoutRefusal` already refuses logout for 10 s after combat. | `Native950ExitUi` publishes 1899 from the same combat test its refusal uses (on change, and at login); the legacy stance write is skipped for native players so there is one owner. |
| A12 | **D14: unhandled opcodes logged without payload.** | `Native950GameTransport.java:139` prints only a byte count. | Add a 32-byte hex preview (first sighting per opcode, as today). |
| A13 | **Unrouted interface actions are indistinguishable in captures.** | Fallthrough `if (binding == null) { rejectedActions++; return; }` (`Native950Interactions.java:1754`). | A distinct "Unrouted interface action" log line there. |
| A14 | **Destroy acceptances fail (both).** | Run on 029136b: `Native950DestroyAcceptance` -> "Confirm-destroy group 1183 was not attached to 1477:750"; `Native950RewardsAcceptance` -> "Destroy did not open the confirm-destroy group". Cause: both use the easy clue 2677 as their Destroy fixture, and `Native950Clues.handlesItem` claims cache option 5 (Destroy) for every clue step item, the sealed clue 42006, the scroll box 19005 and the casket 42001 (`Native950Interactions.java:2213` runs before the Destroy branch at :2335). The Clues owner answers with a custom options menu on 1188 ("Destroy one item?" / "Destroy it" / "Keep it"). The acceptance passed on 18 Sep (`logs/fourthpass-Native950DestroyAcceptance.log`) and fails in every log since clues landed. **Which side is wrong:** the real client sends the Destroy click as IF_BUTTON8 on 1473:5 (live line quoted in `reports/destroy-option.md` section 8: `Interface action 1473:5 option=8 slot=18 item=49444`); the retail answer is the confirm-destroy box 1183 (cache: 1183:6/7/8 are pause buttons answered by opcode 101; wiki `Clue scroll (easy)`: `destroy = Are you sure you want to destroy this item? This item cannot be reclaimed.`, the standard destroy-box text; cache item param 5417 for 2677 = "This item cannot be reclaimed if destroyed."). The acceptances are right; the production Clues interception is the non-retail side. | Clues yields Destroy to the shared prompt; the confirmed destroy of a clue item commits the Clues state change (clear the trail / drop the casket's FIFO reward) in the same atomic transaction. `Native950CluesAcceptance` lines 37 and 58 drive the old 1188 menu and are updated to the 1183 flow (named in the report). |

## (b) Missing content the framework supports

- Persistence of every skybox/filter var on tag 22 with bounded validation, republished at login.
- A cache pin file for this stream (`resources/native950/systemsui-950.properties`) verified by the new owner's
  `verifyCacheBindings()`: interface 623 (all files), 1465:11, 1109, 1440, 590:11, scripts 1331, 2873, 2875,
  2876, 4717, 2935, 5910, enums 7716/15005/15006, structs 38865/1783/1789, varbit definitions 28041,
  42883-42885, 42898-42909, 55460, 50890-50893, 1899, varp definitions 8259, 8264-8267, 11718, 10348, 689.
- Tooling inside the worktree: `tools/death2/cs2_decode_950.py` still reads the stale root map with a
  hard-coded FOUR/THREE width set (20,918 of 21,098 decode); `tools/verify_950_components.py` only points FLAT at
  the 950 cache inside `main()` (a library import reads the 947 cache).

## (c) Out of reach, and why

- **The Curtsy sequence.** No cache table links an emote to a sequence: the emote structs (1783 Bow, 1789 Curtsy)
  carry only name/sprite params (1419/1420/1422/1423/3394); a scan of all 8,677 enums, 35,607 structs and all
  38,084 sequences' params (`tools/r6systemsui/EmoteSequenceScanProbe.java`, `SequenceParamProbe.java`) finds no
  row naming 1789 or pairing with 858; the wiki infobox gives only `id = 1789` and a video; no local source
  (910 engine, 2009scape, Matrix, Darkan-style trees on this machine) implements Curtsy ("TODO new bow emote").
  The brief forbids guessed sequences. Curtsy will therefore be **routed and answered** ("Curtsy is not
  available yet.") instead of silently dropped, and the sequence is DEFERRED.
- **Skybox Advanced tab values (42898-42909), Save / Load default / Load save.** Their buttons (623:51/54/57,
  61, 72/76/80, 88, 93/97/101, 109, 49, 65, 69) carry a bare op1 "Select" with no client-side prompt (their hooks
  10412/10413/10414/14000 are hover/press visuals). The value entry, its scale (the page prints value/10) and
  what Save/Load store are server-authored and not in the client. They will reply "not available" and their
  varbits are still persisted and republished; editing them is DEFERRED.
- **Whether the client renders the skybox/filter from the varbits.** Unprovable offline; a live step.
- **Friends Chat / Clans proper.** Unverified wire (survey #33); only the replies are in scope.
- **Root tooling files** (`tools/verify_950_ui_scripts.py`, `protocol-analysis/ui-scripts-950-evidence.json`,
  `temp/top50/AGENT-BRIEF.md`) live outside the scratch repo; the replacement plan goes to the integrator.
</content>
</invoke>
