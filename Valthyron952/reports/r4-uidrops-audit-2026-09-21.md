# r4 / uidrops - audit of the silently dropped server-to-client writes

Stream `uidrops`, baseline `5700e96`, worktree `temp/top50/wt/uidrops`, branch `r4/uidrops`.
Written before any implementation, as the brief requires.

## 1. What this stream is looking at

`Native950PacketDispatcher` resolves every id it is handed through `Native950Bindings`'
ALLOW_LIST resolver. An id the table does not declare becomes an `UnboundIdException`, which
`real()` turns into a counted, logged-once drop. The policy is right - an undeclared varc or
script id would otherwise be read by whatever 950 owns that id - but each refusal is also a
piece of UI the player was supposed to see and did not.

Two sweeps were used, because neither alone is complete:

- **The live session**: `temp/top50/live-session-2026-09-21.log`, 83 `Dropped ` lines covering
  **61 distinct ids** (corrected by VERIFY; the "44" written here was the drop table's line
  count, not a count of the log: 25 varps, 24 varcs, 8 scripts, 2 varbits, 2 interfaces, and one
  table row stands for the 21 rune varcs 5886-5906). Note that `logOnce` de-duplicates by
  message text *including the argument values*, so the counts in the
  table are distinct log lines, not how often the write actually fired.
- **A static census** of every literal id the engine hands to a table-resolved writer:
  `tools/uidrops/drop_census.py` -> `reports/r4-uidrops-static-census.tsv`. **1,168 distinct
  literal ids, 1,115 of them refused by the current table.** Most of those sit in 910 content a
  native player never reaches; the census exists so the next pass can see the whole surface
  instead of only the routes one player walked.

The full per-id inventory, with the call site, what the player loses, how often it fires, the
950 cache evidence and a verdict, is `reports/r4-uidrops-drop-table.tsv`.

## 2. Method

Three read-only probes and one scanner, all new this round:

| tool | what it answers |
|---|---|
| `tools/uidrops/cs2_var_scan_950.py` | decodes all 21,098 index-12 scripts (20,918 succeed, 180 refuse, matching `ui-scripts-950-evidence.json`'s own coverage) and indexes every `getvar`/`setvar`/`getvarbit`/`setvarbit` by **domain and id**, every component hash a script pushes, and every `gosub` edge. The packed operand is `domain << 24 \| id << 8 \| flags`; domain 0 is a player varp, domain 2 a client variable - the same decode the death2 round-2 gravestone derivation used (`0x02032F00`, `0x00CCBC00`). |
| `tools/uidrops/show950.py` | annotated listing of one script, resolving packed var operands and component hashes. |
| `UiDropListenerScan950` (probe) | sweeps all 1,883 interface groups / 104,285 components for a `varpTransmitList` / `varcTransmitList` / `varcstrTransmitList` naming a dropped id, and prints the hook that redraws from it. |
| `UiDropHookScan950` (probe) | the reverse: every component whose any hook runs a given script. |

An id is only bound here when the 950 cache itself says what it is - ideally a **literal string
printed next to it** by the script that reads it. Existence in 2/60 or index 12 is never treated
as evidence of meaning.

## 3. Findings

### 3.1 The prayer book's stat panel is fully derivable (8 ids)

Script **5808** (reached from 1457:7 and 1458:9, whose `varpTransmitList` is
`[1029,1030,1031,1032,1033,1034,1035,6890]` and whose `onVarpTransmit`/`onLoad` is `5802` ->
`5808`) reads each of these and prints a literal label beside it:

| id | label 5808 prints | what `Prayer.adjustStat` writes |
|---|---|---|
| varp 1029 | `Melee Accuracy` | `buffs[0][MELEE_LEVEL]+buffs[1][MELEE_LEVEL]` |
| varp 1030 | `Melee Strength` | melee damage buff |
| varp 1031 | `Ranged Accuracy` | ranged level buff |
| varp 1032 | `Ranged Strength` | ranged damage buff |
| varp 1033 | `Magic Accuracy` | magic level buff |
| varp 1034 | `Magic Strength` | magic damage buff |
| varp 1035 | `Defence` | defence level buff |
| varbit 38915 (varp 6890 bits 18..26) | `Prayer Drain`, printed verbatim (VERIFY: it is NOT divided by 10 - see the correction in `r4-uidrops-2026-09-21.md` s.3.1) | `Prayer.drainPrayer` drain rate |
| varp 11306 | `Necromancy Accuracy` | **nothing writes it** |
| varp 11307 | `Necromancy Strength` | **nothing writes it** |

When every one of them is zero, 5808 prints `No stat changes!`. That is what the live player has
been seeing on the prayer book since the port, with Piety or Turmoil on.

The last two rows are not drops at all: they are 950-only fields the 910 engine never had. The
Necromancy prayers earlier streams added compute `buffs[x][NECROMANCY_LEVEL]` and
`[NECROMANCY_DAMAGE]` and have no publisher, so those two rows are dead even once the other
eight work.

### 3.2 The whole Equipment Stats screen is derivable (15 ids)

Scripts **8461** (main hand), **8463** (off hand) and **8465** (armour) read exactly the fifteen
varps `Equipment.refreshEquipmentInterfaceBonuses` writes, and draw interface **1463** - the 950
Equipment Stats screen, whose own components carry the texts `Offensive Stats`, `Defensive
Stats`, `Damage`, `Accuracy`, `Style Bonus`, `Total Armour`, `Life Points`, `Prayer Bonus`,
`Main Hand`, `Off Hand`. The literal strings the three scripts print are decisive:
`Weapon : <col=00FF00>` / `Skill Bonus : ` / `Hybrid Nerf : <col=00FF00>-` (8461, 8463) and
`Armour : ` / `Defence level : ... Tank armour : ... Shield : ` / `<col=F3B13F>Life Points</col>
<br>Base : ... Armour Bonus : ` (8465). 8465 also sums 711+3563 into Total Armour and multiplies
712/713/714 into the three `Hit Chance vs.` percentages, matching `MELEE_AFF`/`RANGE_AFF`/
`MAGIC_AFF` exactly. When the argument is the hash `1559:25` all three read a different varp set
(4973..4981, 11202, 11209) - that is the opponent-comparison column, so the player's own numbers
are unambiguously the fifteen the engine writes.

None of the fifteen carries a varbit that any 950 script reads, so the whole-varp write the
engine does cannot clobber a client-owned bit.

### 3.3 The centred message box (script 1211)

950 script 1211 is a six-instruction thunk taking `(string, int, int, int)` and calling 7773,
which centres on `1477:28`, offsets by the first two ints and passes the third as the text style
to 7775. Script 17063 independently calls `7773(text, 0, 0, style)`. That is exactly the shape
`sendMainInterfaceMessage` builds (`{message, 5, -120, border}`) and `sendWarning`
(`{text, -20, -20, 1}`). Over 300 engine call sites use it; today only the chat copy survives,
which is why the live player clicked quick prayers, got no preset warning on screen, and clicked
again.

### 3.4 The buff bar toggle (script 10624)

`10624(struct, active)` remaps the struct through 9101 when its param 2961 is 1, then calls
10625 to add the entry or 15426 to remove it. `Native950BuffBar` already documents that path from
the cache and **already writes this exact script raw to the live channel** for Berserk,
Anticipation, Assault and Flurry. Only the binding table never declared it, so the prayer and
aura/potion/incense routes - which go through the facade - are dropped. Nine distinct drops in
one session, all prayer structs (14576-14582, 48369; 48369 is the Protect from Necromancy struct
the prayers stream verified).

### 3.5 Refusals that turn out to cost nothing

- **varcstr 2360 (the shop header)**. The standing note says the header is blank because no varc
  has a verified 910-to-950 correspondence. The real answer is stronger and different: **nothing
  in the 950 cache reads client variable 2360.** Not one of the 20,918 decodable scripts, and no
  component declares it in a `varcstrTransmitList`. The shop title travels as the **string
  argument of script 8420**, which IS declared in the table and IS sent - `8420` is
  `(i,i,i,i,s,i,i) -> 8421`, whose registered callback signature is `'iiiisiiiiiY'`, and the
  engine passes `(82903048, 82903256, 82903049, 82903257, name, 21218, 1007)`, a exact match.
  Binding 2360 would write a string nothing reads.
- **interface 620**. On 950 it holds two components - a full-screen layer and a `Skip` button, a
  cutscene skip overlay. `sendIComponentSettings(620, 25, ...)` addresses a component that does
  not exist. It is a reassigned id, not a loss.
- **varc 5886-5906 (rune counts)**. The client's own script 12915 writes all 21; 19 and 17690
  read them. A server write would fight the client's own writer.

### 3.6 The one that crashed NXT, explained

`sendInterSetItemsOptionsScript` targets script **150**. 950's script 150 is
`iload 0..6` plus `sload 0..8` and declares the callback signature **`'iiiiiisssssssssiY'`** -
six ints, **nine** strings, then one more int. The 910 caller sends six ints and at most six
strings and no trailing int. That is the shape mismatch behind the crash recorded on
2026-09-15 (`_unverifiedShopScriptsNote`). It is now a known quantity rather than a mystery, but
binding it needs the meaning of the trailing int before the caller can be padded; it stays
refused.

### 3.7 Evidence handed to other streams

- **Interface 1448 is the Management Windows shell**: 32 components; `1448:3/5/7/9` are the four
  300px mini-window columns and `1448:4/6/8/10` are their attach points carrying **slot keys
  2001, 2002, 2003 and 2004** (`onLoad [8409, 200x]`). The user's report that "the abilities do
  not appear in the mini windows" belongs to the `actionbar` stream; these are the keys it needs.
  Every write to 1448 is dropped today because the interface is not declared.

  **CORRECTED IN ROUND 2, twice over.** (a) There are **five** columns, not four: `1448:3/5/7/9/11`
  with attach points `1448:4/6/8/10/12` carrying keys **2001-2005**, which is what
  `InterfaceManager.MENU_SLOT_COMPONENTS_ = {3,5,7,9,11}` and `Native950Navigation`'s own five-slot
  loop already said. (b) The mini windows the **user** means are not components of 1448 at all: they
  are HUD slots of the root interface 1477 named by enum 7716 - `Melee Abilities` (key 6),
  `Ranged Abilities` (7), `Defensive` (8), `Magic Abilities` (33), `Defence Abilities` (39),
  `Constitution Abilities` (40), `Necromancy Abilities` (43), `Necromancy Incantations` (44) - and
  `Native950Abilities` mounts only key 39. Interface 1448 IS now declared (its identity is the
  cache's own slot name, enum 7716 key 1001 -> struct 21301 param 3493 = "Management Windows"), and
  the one write the capture recorded is removed at source because it came from the 910 owner. See
  `reports/r4-uidrops-2026-09-21.md` sections 5b and 5c and `reports/r4-uidrops-hud-slots.tsv`.
- **varp 722** is declared in the `varpTransmitList` of **1430:13** - a component of the action
  bar - as well as 284:10 (buff bar), 1504:6 and 1923:9.
- **varbit 1899** (varp 689 bit 4) is read by script 2935, which draws the menu carrying
  `Hop Worlds`, `Exit to Lobby`, `Logout`, `Report Issue`, `Ribbon Setup`, `Edit Layout Mode`.
  `Native950ExitUi` should claim it.
- **varp 10348** carries the four Masonry agility varbits 50890-50893 (bits 0..3). No CS2 script
  reads varp 10348 or any of its twelve varbits, so the missing evidence is a **loc-transform**
  check in the object definitions, not a script scan.

## 4. Plan

1. Bind, with evidence notes and SHA-256/base-varp pins where the table format takes them:
   varps 1029-1035, 11306, 11307, 711-718, 1037-1039, 3561-3563, 3596; varbit 38915; scripts
   1211 and 10624. **25 ids.**
2. Publish the two Necromancy rows from `Prayer.adjustStat` (a two-line local edit).
3. Extend `Native950BindingsTest`'s scripted cache in the same commit (only varbit 38915 needs a
   fixture line; the varps are inside the fixture's 2/60 range and scripts come from the table).
4. Add an acceptance that drives the real routes with encrypted inputs and asserts the frames
   now leave, and that fails on the pre-fix table.
5. Leave every other id refused, each with the missing evidence stated per id in the TSV.
