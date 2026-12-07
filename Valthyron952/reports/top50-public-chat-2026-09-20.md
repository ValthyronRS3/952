# Native950 public chat - 2026-09-20

Ordinary local public chat is implemented for the current950 client. Native public input87 is consumed by the social session; `::` and `;;` command prefixes continue to the existing command dispatcher. Public output89 updates both the speaker overhead and ordinary public chatbox entry. Public chat does not use legacy910 packet writers or a guessed player-update mask.

## Protocol and cache evidence

`tools/verify_950_public_chat.py` independently checks the original executable SHA256 `fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36`, both packet registrations, the exact descriptor/vtable binding, native reader instructions, and the current-cache Public control/Huffman table. Reproduce with Python `-B tools/verify_950_public_chat.py`.

The output registration is opcode89, size-1, descriptor0x140e96ac0. Binding0x1400f0e66 selects vtable0x140b5d4c8, dispatch0x140109b70 jumps to parser0x1400f1320. Its ordinary body is player index BEu16, colour/effect BEu16, rightsu8, unsigned-smart decoded character count, Huffman bytes. Colour occupies the high style byte, effect the low byte; style bit15 is the separate quickchat branch and remains clear. The helper emits ordinary rights0 only.

The reader looks up the player before consuming the message, calls the actor overhead setter at0x1400f187b, selects normal chat type2 at0x1400f18a5, and appends chatbox text through0x14014c130/530. This makes published player identity and appearance a delivery prerequisite. The deterministic spans and decoded instructions are in `protocol-analysis/public-chat-950-evidence.json`.

The static/legacy cache137:218 control has optionMask62, Public menu View/On/Friends/Off/Hide, and no local onOp. Server handling accepts filter operations2-5 only at the exact mounted137 parent1477:420, with absent slot/item sentinels. Enum7716[18] resolves struct21279, whose param3505 proves that mount. Current nine-file pins are in `resources/native950/public-chat-950.properties`; SocialUi preflight now chains their verification. Modern initialization8491→8492→20502 hides that static control parent137:208 and constructs modern controls through8391/10493. The existing native filter input116 remains supported. The final live check also confirmed the modern Local Chat menu and ordinary text submission.

The live modern filter menu exposed a separate native tutorial gate: scripts15892 and9915 reject varp1295<1000 and varbit3617==1. The native950 comparison registration0x14003c3ca selects0x379→handler0x1400a80d0, whose signed comparison confirms the less-than branch. Session readiness now initializes varp1295=1000 and clears only varbit3617 (parent1293 bit8), preserving sibling bits and the optional server tutorial's saved feature12. These scripts and definitions are pinned alongside the original control files. The initial live check exposed this gate; the final deployed build passed the corrected modern-menu and ordinary-chat check.

Input99 is a two-byte chat destination selector: channel,variant. Native senders0x14009ada0 and0x14009afd0 prove channel/0 and2/variant forms; script8515 dispatches the selections. Each session only broadcasts input87 when the selected destination is Local0/variant0. Unsupported Friends/clan/unknown destinations produce an error and cannot leak their text into nearby public chat. Commands continue to their existing dispatcher.

## Delivery and boundaries

Messages queue until each recipient's PLAYER_INFO has been emitted. The frame adapter proves exact viewer/sender occupancy and cached speaker appearance, including self. Removed or reused indices, disconnected sessions, and replacement bindings cannot inherit messages. New bindings do not receive prior history, and messages withheld for visibility/filter reasons are consumed rather than replayed later.

Delivery uses the existing server local-viewport policy: same plane and Chebyshev distance24. This is a server policy already used by local visibility, not a newly inferred client radius. Recipient Public On/Friends/Off modes and permanent/session-only ignores are applied again at delivery. Hide retains packet delivery for the native overhead/chatbox presentation; self echo remains client-owned. Private Chat privacy does not disable public speech.

Both admission and delivery enforce timed/permanent mute. Each sender has a600ms public cadence. Text is nonempty, at most256 input characters, strictCP1252, and free of controls. The executable ordinary public and PM readers escape angle brackets through0x140100920 before rendering, with independently pinned `<lt>`/`<gt>` literals. Validated original text stays on the wire, avoiding double escaping (the prior PM service was corrected as part of this review). The outgoing packet is checked against its255-byte body limit after Huffman encoding; a too-large result produces an ordinary error instead of corrupting framing. Pending history is bounded to64 shared entries and1200ms, with one cursor per exact session. Congestion may discard old public speech.

## Validation

- Isolated JDK8 compilation of the public implementation and current shared session/frame sources passed.
- 33 focused tests passed:10 new public tests plus existing Social/UI/protocol regressions. The11 existing action-decoder tests also passed after adding the verified selector. New tests cover literal wire bytes, malformed/style/length limits, filter/ignore relationships, cadence/mutes, expiry, no replay, exact session replacement, real frame appearance publication and player-index reuse, and unmounted/wrong-parent Public controls.
- `Native950PublicChatAcceptance` passed **5856 checks,43 encrypted inputs,1875 independently decoded output frames** through real Native950Session instances, current-cache Huffman/appearance, actual EntityFrames, three concurrent clients and disposable profiles. It covers all four static Public filter choices, commands, oversized-output rejection followed by valid ISAAC traffic, same-plane/radius boundaries, self echo, stale sender/reused index, and unchanged saved inventory/bank/money pouch. The extended run also covers six unsupported channel selections, restoration to Local, outgoing selector independence from recipient delivery, encrypted login gate packets, sibling-varp preservation, and unchanged saved optional tutorial progress. The final shared run passed the same **5856 checks,43 inputs,1875 frames**; log: `logs/top50-final-shared-Native950PublicChatAcceptance.log`. Final shared Social acceptance passed **4397 checks,35 encrypted inputs,1432 frames**; log: `logs/top50-final-shared-Native950SocialAcceptance.log`.

The final shared suite passed **1988 tests, zero failures/errors, two existing skips**. Lobby checks and cache preflight passed. The deployed jar SHA256 is `0C4760D43FE91F09992B27833B6930B5A4FCDF2D177C82EBA321FAEF4CDAAE14`.

Live verification on that deployment passed with local account `z` in World1: modern Local Chat **Turn ON** produced the gold icon without a tutorial warning; ordinary keyboard input `hi` appeared as `z: hi` after a tick. This establishes the modern menu and ordinary self echo visually. Multi-client delivery is covered by the encrypted acceptance, not a live multi-client check. No live cross-world or individual colour/effect visual verification was performed.

## Remaining scope

Public quickchat, privileged badges, friends channels, clans, cross-world chat and persistent chat history remain unimplemented. This change handles Public filter menu choices; the existing View tab operation is outside this adapter. PM/friends/ignore behavior remains covered by the previous social milestone and its regression suite.

Independent Local0 proof: script4539(window) calls257(window) then8551(window,value). Script257 has no switch case18 and returns0 by default. Script8551 case18 stores domain2 varc1651 (packed33977088);8550 case18 reads the same variable. Script8515(18) sends ordinary selector99 with0/0, with separate special paths only for channel2 and102. Script8509 also explicitly restores window18 to channel0. Full instructions, switch metadata and current hashes are included in the generated evidence, independently of the frozen nine runtime pins.

Current script1558 supplies direct channel labels: default0 is Public Chat,1 Friends Chat,2 Clan Chat,3 Guest Clan Chat, and102 Group Ironman. The selector's second byte is described here as a mode/variant; its broader semantics are not inferred from an older `guest` field name retained in the frozen Java helper. Only0/0 is admitted, so that internal naming does not widen delivery.

The same final live build also passed literal-bracket input: typing `<a>` rendered `z: <a>` in the chatbox and a visible overhead suffix, without `<lt>`/`<gt>` double-escape debris. This visually confirms the native single-escape correction for ordinary public text.
