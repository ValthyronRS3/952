# Native 950 social wire evidence

Derived from the original WIN64 950 client, SHA256 `fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36`, and current `cache/10/1` Huffman data (`779460467727aac19739d70d6b21afa911f01e1a66f7d826a2f0b79836111620`). No910/947 social packet ID was promoted.

## Input

| Opcode | Size | Body | Current950 evidence |
|---|---|---|---|
| 4 ADD_FRIEND | -1 | CP1252 NUL name | descriptor0x1401c66cc, allocator0x1401c66df, string0x1401c6729 |
| 50 REMOVE_FRIEND | -1 | CP1252 NUL name | descriptor0x1401c6bdd, allocator0x1401c6bf0, string0x1401c6c3a |
| 111 ADD_IGNORE | -1 | CP1252 NUL name, temporary plainu8 | descriptor0x1401cc69c, allocator0x1401cc6af, string0x1401cc6fb, byte0x1401cc708 |
| 1 REMOVE_IGNORE | -1 | CP1252 NUL name | descriptor0x1401ccc3e, allocator0x1401ccc52, string0x1401ccc9d |
| 116 CHAT_SETFILTER | 3 | publicu8, privateu8, tradeu8 | sender0x14009a1f0, writes0x14009a2fb/30b/31b |
| 72 PRIVATE_MESSAGE | -2 | CP1252 NUL recipient, smart decoded length, current Huffman bits | Existing current-client chat framing proof |

The variable length is the single transport length written by each sender, not a second body prefix. Social model pointer is global state+0x19970; friends use its vector+0x18, ignores vector+0x30, private filter+0x60. The remove functions erase the matching vector element before allocating their request; no server deletion opcode is required. Name normalization and social policy stay on the world thread.

## Output

| Opcode | Size | Body and parser |
|---|---|---|
| 3 UPDATE_FRIENDLIST | -2 | Parser0x1400f9480: repeat renameu8, currentNUL, previousNUL, worldBEu16, ranku8, flagsu8; if world>0: worldLabelNUL, platformu8, worldFlagsBEu32; always noteNUL |
| 10 IGNORELIST | -2 | Parser0x1400fa460: repeat flagsu8 (bit0 rename,bit1 temporary), currentNUL, previousNUL, noteNUL |
| 15 PRIVATE_ECHO | -2 | Parser0x1400f2a50: recipientNUL, smart decoded length, Huffman bits |
| 78 PRIVATE_RECEIVED | -2 | Parser0x1400f23e0: hasPreviousu8, currentNUL, optional previousNUL, messageIdBEu16+BEu24, rightsu8, smart decoded length, Huffman bits |
| 40 PRIVATEFILTER | 1 | Parser0x1401082c0: private rawu8 |
| 62 CHATFILTERS | 2 | Parser0x140109aa0: trade plainu8,128-public byte |

Friend and ignore packets merge rows, rather than replacing the list. Empty opcode3 sets friend-list loaded state2 at0x1400f9f04; opcode93 would instead reset it to state1 and must not follow the initial empty list. Both parsers bound their vectors at400 entries (friend0x1400f9cfc,ignore0x1400fa7b9). Generated friends use zero rename/rank/flags/platform/worldFlags, empty previous/note, and `World N` for the online label. Received private messages use ordinary rights0. The parser deduplicates100 message IDs and combines them with32-bit arithmetic, so the low32 bits must vary.

`Native950SocialActions.Mutation` provides kind/name/temporary; `Filters` provides publicChat/privateChat/trade. The native decoder checks structural lengths, NUL/CP1252 validity and temporary0/1, leaving semantic name/filter policy to the world. `Native950SocialPackets` exposes friends/friend, ignores/ignore, privateReceived/privateEcho, privateFilter and chatFilters. Outbound names are1..12 CP1252 characters; message output allows1536 characters to accommodate escaped256-character input. The outgoing Huffman writer uses the same verified current-cache table and canonical code construction as the incoming reader.

## Validation

`tools/verify_950_social.py --check` verifies the original client SHA, rereads registrations/opcodes/sizes/descriptors, checks exact input descriptor/allocator/string-writer call sites, verifies output descriptor-to-vtable-to-dispatch-to-parser links and instruction assertions, and compares17 raw disassembly spans plus the current Huffman cache table against `social-950-evidence.json`.

Focused Java8 compilation followed by `org.junit.runner.JUnitCore modern947.Native950SocialPacketsTest modern947.Native950ActionsTest modern947.Native950ChatActionsTest`: **PASS26 tests**. Seven new tests cover literal native frames, online/offline/empty lists, permanent/temporary ignores, filter transforms, independent Huffman examples, smart-width boundaries through1536 characters, all31 TCP split positions of an encrypted mixed request stream, and malformed bodies. The existing action and chat suites remained green. Output classes are isolated in `temp/top50-social-protocol`; no runtime deployment or account mutation was performed by this protocol subtask.

## Current-client social page and prompts

The existing Community ribbon actor4 selects navigation page4.3 (Social), whose fourth face1441 is mounted at1448:9. Current component20 is Add friend,28 Remove friend,55 Add ignore and63 Remove ignore. All four are static option1 actors with slot/item sentinels-1, optionMask2 and no onOp callback; a server action is necessary to open their input. Older910 component IDs23/30/62/70 do not identify these buttons.

`Native950SocialUi` verifies161 logical current-cache files from `native950/social-ui-950.properties`. `tools/verify_950_social_ui.py` independently decodes the four actors and scripts103/104/105/1419, checks their respective native input modes2/3/4/5 and shared675/1564/2026 calls, and checks the generated evidence against the paired cache. Input is mounted at1477:749 ->1418:2 ->1469, using the same authored shell as the existing quantity adapter. Only parent747 is hidden in the cache;749 itself is visible.

The native Enter handler112 sends the regular friend/ignore mutation, so the social session retires the prompt when that action arrives. Friend removal first invokes2018(8), mounting client-local confirmation1476 at1477:880; Accept1176 closes it through2254 then344 sends REMOVE_FRIEND, and Cancel1175 only invokes2254. The helper closes this confirmation host when its remove-friend prompt is retired. Escape112->1750 emits PAUSE and then resets input via1548. Script675 can emit CLOSE_MODAL while opening; the same1500ms echo grace used by other current-client adapters prevents a fresh prompt from immediately being retired. Explicit Escape, mutation, navigation and logout retire ownership directly.

The helper refuses acquisition while another registered input/dialogue or caller-owned bank/trade/forge/charge-pack/item-set input is active. Root integration must retire the social owner before mounting a replacement input at the same parent, including the instant money-pouch quantity path. Ordinary UI claims do not mutate social lists.

Isolated Java8 `Native950SocialUiTest`, `Native950SocialStateTest` and `Native950SocialTest`: **PASS23 tests**. Coverage includes all four native prompts, malformed component claims, wrong mounts, refused ownership, close echo/Escape, moved-frame cleanup, cache failure, world-thread ownership, stable canonical presence/PM names across long/different saved display names, and malformed saved social state recovering with both private and trade privacy off. The current-cache social UI verifier also passes. Actual rendered client review remains the root task's acceptance step.


### Live deletion redraw regression

Root visual testing found a last-friend removal correctly reduced the native count to0/400 while its row remained. Switching to Friends mode cleared it. Current-cache script125 explains the discrepancy: its zero-count guard at instruction187 returns before all dynamic-child hiding instructions336 onward. A repeated empty friend-list update would re-enter the same early return. In contrast, ignore renderer129 hides unused children through instruction205 before its zero guard211.

After a successful native friend removal, the session now asks the mounted social UI to run4552(1441:4) then124(1441:4), the same reset/redraw portion of mode-button4553 without switching modes.4552 resets the five verified friend child containers through3099/10588/10589/11297/3098 and has no set-hide operation. Ignore removal runs128(1441:43), whose129 renderer already handles empty lists. This also covers right-click removals with no name prompt; rejected or duplicate removals and unmounted pages emit no redraw.

The independent UI verifier now pins161 files and asserts these control-flow boundaries. The actual SocialSession regression covers last friend removal, last permanent and temporary ignore removal, duplicate/stale removal, preserved input ownership and a closed Social page. Isolated UI/state/social tests pass23. Root build and live visual retest of this fix are pending.
