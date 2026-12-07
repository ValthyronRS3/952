# Public chat wire contract, current native950

Original executable SHA256: `fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36`.

| Direction | Opcode | Framing | Ordinary body |
|---|---:|---|---|
| Client to server |87|u8 body length|colouru8, effectu8, unsigned-smart character count, Huffman|
| Server to client |89|u8 body length|playerIndexBE16, colouru8, effectu8, rightsu8, unsigned-smart character count, Huffman|

Literal output for player513, colour11/effect5, rights0, text `hi`: `59 08 02 01 0b 05 00 02 84 80`. The input framing contains no nested length. The output colour/effect bytes are read as BEu16; bit15 selects quickchat and must remain clear for ordinary text.

The output descriptor0x140e96ac0 is selected by binding0x1400f0e66 with vtable0x140b5d4c8. Dispatch0x140109b70 jumps to0x1400f1320. Reader0x1400f136c/137e reads/switches the player BE16, then looks up that slot at0x1400f1394; missing actors return before text. Style reader0x1400f13d2/13e6 and rights reader0x1400f13f9 precede ordinary Huffman call0x1400f15a8→0x1403edc60. At0x1400f1870/1874 the low style byte becomes effect and high byte colour for actor virtual+0x150. Ordinary rights0 selects chat type2;0x1400f1d96/1da1 call the chatbox append/publish routines.

Therefore output is sent after each recipient's current PLAYER_INFO, only when exact occupancy and cached appearance are proven. No public-chat PLAYER_INFO mask is required. Same-plane radius24 is the existing server viewport policy, separately enforced by the service.

Huffman is current cache10/1/0, SHA256 `779460467727aac19739d70d6b21afa911f01e1a66f7d826a2f0b79836111620`. Outgoing public bodies must fit255 bytes after Huffman encoding; public messages cannot borrow the private packet's two-byte length.

Current static/legacy Public menu component137:218 has View/On/Friends/Off/Hide and no local onOp. The implemented On/Friends/Off/Hide server options require the cache-proven1477:420 parent (enum7716[18]→struct21279→param3505). Exact cache hashes and executable bytes/disassembly are generated independently in `public-chat-950-evidence.json`; use `tools/verify_950_public_chat.py` for a read-only check.

Ordinary public0x1400f15fc, PM receive0x1400f26d1 and PM echo0x1400f2b43 all call bracket sanitizer0x140100920. The binary contains the `<` comparison constant at0x140c6dfc0, `<lt>` literal at0x140b5ea88 and `<gt>` at0x140b5ea90. Send validated original text: server preescaping would display literal escape tags because the native reader escapes them again. These callsites, literals and sanitizer body are included in the oracle.

Only ordinary rights0 chat is enabled. Quickchat, crowns, channels and clans remain fenced.

The current modern filter menu additionally gates on varp1295>=1000 and varbit3617=0 (parent1293 bit8), directly decoded from scripts15892/9915. Comparison opcode9500x379 is registered at0x14003c3ca to0x1400a80d0: its `cmp [first],second; jge skip` proves the failing `<1000` branch. This gate is separate from ribbon predicate15532. Session ready initializes only these client tutorial presentation values; optional tutorial feature12 stays unchanged.

Input99 has fixed size2 and carries channel:u8,variant:u8. Sender0x14009ada0 writes the selected channel then0;0x14009afd0 writes2 then the mode/variant byte. Current script8515 maps channel2 to2/0 and102 to2/1, otherwise uses the ordinary selector. Only Local0/0 enables the local public route. Unsupported selections are consumed but disable local broadcast until Local is selected again. The selector is per session and is never persisted.

Independent Local0 proof: script4539(window) calls257(window) then8551(window,value). Script257 has no switch case18 and returns0 by default. Script8551 case18 stores domain2 varc1651 (packed33977088);8550 case18 reads the same variable. Script8515(18) sends ordinary selector99 with0/0, with separate special paths only for channel2 and102. Script8509 also explicitly restores window18 to channel0. Full instructions, switch metadata and current hashes are included in the generated evidence, independently of the frozen nine runtime pins.

Current script1558 directly labels default0 Public Chat,1 Friends Chat,2 Clan Chat,3 Guest Clan Chat, and102 Group Ironman. The second selector byte is a mode/variant; its broader semantics are not established by the historical `guest` field name in frozen Java. Only0/0 is admitted.

Final release verification: deployed jar SHA256 `0C4760D43FE91F09992B27833B6930B5A4FCDF2D177C82EBA321FAEF4CDAAE14`; shared1988 tests, zero failures/errors, two existing skips; lobby/cache preflight passed. Shared encrypted Public acceptance passed5856 checks/43 inputs/1875 frames and Social passed4397/35/1432. The live World1 account `z` successfully selected modern Local Chat Turn ON (gold icon, no tutorial warning) and submitted ordinary `hi`, which appeared as `z: hi` after a tick. No live multi-client, cross-world, or individual style-effect verification is claimed.

The same final live build also passed literal-bracket input: typing `<a>` rendered `z: <a>` in the chatbox and a visible overhead suffix, without `<lt>`/`<gt>` double-escape debris. This visually confirms the native single-escape correction for ordinary public text.
