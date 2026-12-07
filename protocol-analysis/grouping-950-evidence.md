# Local Grouping, paired revision950, 2026-09-22

Native packet verification: server210, length16-bit (-2), descriptor140e99090. Binding1400e9831 loads vtable140b5f888;1400e9846 selects descriptor+16 (140e990a0). Vtable+16 is dispatch140143990, which reads the payload length and jumps14010dfd0. A zero length clears the group pointer at client context+19948. A nonempty packet constructs a group and calls14030d790. This is independent of Java writer constants.

Full group wire fields, in order (all multibyte scalars plain big-endian):
- version:u8 (0/1 accepted), flags:u8 (bit2 includes member names; bit0 matchmaking).
- revision:u32; group identity:u64; name:CP1252-NUL; capacity:u16; reserved/status:u32; timestamp:u64.
- members:u16; each member: optional name:NUL, flags:u8, skill-count:u8, skill-XP:u32 repeated, optional-member-variable-count:u16 and typed entries, world:u16, rank:u8, readiness:u8, team:u8.
- banned-count:u16 and banned entries; group-variable-count:u16 and typed entries.

Member constructor14030f650 proves flags offsets30/34, XP loop, variables and tail: world offset32 at14030fa74, rank35 at14030fa8d, readiness38 at14030faa5, team3c at14030fabd. CS2 canonical1cf/native295 getter1402049c0 returns rank35; canonical573/native10c getter140204ab0 returns readiness38. Group leader is the highest rank (post-decode14030e021..e092); use one rank4 leader and rank0 members. Readiness0/1 maps Not Ready/Ready in cache10321. All local members are on world1, in team0. Skill XP is whole experience as in the current native stat model.

The optional group variable16 carries chosen activity, read by native CS2 as domain9 (encoded09001000), not player varp16. Cache2/80/16 is030000: integer variable type. We send one entry:16:u16,activity:i32. No earned counters or rewards are changed. Config snapshots and original binary decoder transcripts are retained in temp/ribbons-beasts.

Native UI: enum7716 key27 -> struct28884. Parameter3503 is root1477:521 wrapper and3505 is actual subinterface1477:523. Parameter3506 is526, a different overlay layer; do not mount members there. Current face1528 root6 uses onLoad10312 ->10319, and the full210 packet emits native group-transmit refresh. Geometry11145/13268 and placement8361 make the hidden HUD usable. Tracker key32 follows the same rule: actual387, wrapper385;390 is the wrong layer.

Activity catalogue1524 uses enum887's64 stable actor ordinals, resolved to activityIDs then enum888 structs. Script10350 builds actors on1524:11; script10360 sets selected varp4696. ViewSelected/CS210361 reads the cache description, requirements, rewards and group sizes. The local Choose Activity action updates group-domain16 and resets real member readiness. This does not launch retail matchmaking, teleport an instance, or enable lootshare.

Local party controls: create/accept1528:74, op2 declines a pending invitation; invite39/46 opens native string prompt110; readiness31; leave67. Invitations expire after120seconds, have a2second send limit, require exact live sessions and social ignore admission, and cannot replace an existing party. Leadership transfers to the first remaining member after leave/logout. State is intentionally ephemeral, with no character-save changes. Logout clears membership. Start Game/matchmaking/lootshare give specific unavailable responses rather than claiming an encounter started.

Group chat selectors4/5 come from cache1558 and257 (Community agent evidence). The ordinary group message parser1400f50a0 uses type22 when its channel flag is1 and24 otherwise at1400f52eb..5302; quickchat equivalents23/25 are separate. Sender-aware MESSAGE_GAME22/24 delivers to current party only, with ignores, Group Chat filters, mute and rate checks; all local members share team0.

Validation: isolated Java8 compilation; Native950GroupingAcceptance verifies exact210 decoding with no trailing bytes,64-row selected activity semantics, native input ownership, two isolated sessions accepting an invite, ready state, Group Chat, mute enforcement, leader transfer and logout. PASS in temp/ribbons-beasts/grouping-acceptance.log. No live profile writes. Root owns final client visual verification.

## Live roster correction (2026-09-22)

Member flags must set bit1 (2), not bit0: decoder14030f784 shifts the wire byte right once into member+0x34, and canonical83d/native0040 handler140204b00 tests that field for online status in script10321. Bit0 writes member+0x30 and is unrelated.

Script10275 obtains the native current-player-name;10276 performs exact string comparison against each member name. GlobalPlayerUpdater.native947Name carries the raw username unless an explicit display name exists, whereas getDisplayName capitalizes the default name. Group roster names now follow the appearance identity exactly, allowing10327 to identify self and render leader/ready/leave controls. The HUD wrapper521 is shown only when1528 is actually docked under1477:523, not while the same face is embedded under1448:5.

## Member management controls

Script10321 creates one type3 hitbox at1528:1 with actor equal to the full native roster index (10066), distinct from the variable number of drawing children under1528:3. It passes self index, row index, name and world to10324. For the leader,10324 assigns option6 Set rank and8 Kick/ban to other members;10325 deliberately leaves those operations for the server. Native interface inputs126 and66 decode options6 and8. Script10321 canonical1fe/native649 binds the member identity tooltip through1401ece00 ->1401d3eb0; it does not assign an item ID, so the ordinary item sentinel remains -1.

The server enables mask320 only for the current leader. Set rank offers a named leadership-transfer confirmation. Kick/ban offers named removal, explicitly allowing reinvitation (no unimplemented permanent ban). Confirmation captures exact actor, target, party and membership generation; changes to membership/leadership, logout, timeout, replacement dialogue or absent native interface prevent action. Transfer resets readiness and broadcasts the new native roster. Removal clears the target's roster and broadcasts the actual remaining members. Native friend/ignore/message row actions remain client-script controlled.

## Native member life-points bar

Cache10321 gets member varplayer13537 and13538 via canonical00df/native005d (handler1402047a0), clamps the denominator to at least1, then calls10469 to draw current/max and the red bar. Both definitions2/60/13537 and13538 are integer type0, bytes030004016e000000. Current LP agrees with Player.refreshHitPoints: engine hitpoints times10; maximum is engine getMaxHitpoints times10.

The full-group packet's optional per-member variables populate member+0x78; the bar reads a distinct live map atmember+0x40. Dedicated server packet140/-2 fills that map: binding1400e98db loads vtable140b5f7c8,1400e98f0 binds descriptor140e97ab0+16, whose registry opcode is140. Vtable+16 dispatch1401437d0 passes length to14010e1c0. It reads BEu16 roster ordinal at14010e208/20f, resetbyte at21b; reset1 clears member+0x48 at264. It then consumes BEu16 variable IDs and definition-typed values until frame end (2da/2e1,312,350,398..3a2), storing each through member+0x40. Writer140 sends ordinal, reset1,13537+BEi32 currentLP,13538+BEi32 maxLP (15bytes).

After every full roster, actual member HP packets restore those live maps. Normal player tick broadcasts only changed HP/max HP and refreshes the native roster, using the current roster ordinal. Acceptance covers actual damage shared with both local members, unchanged-tick silence, full-roster restoration and reindexing after another member leaves.

## Final rendered life-points verification

PASS in deployed final Vulkan client: Create Group renders the online z portrait, leader star and real full red 1000/1000 life-points bar. Switching to another management page restores the group HUD with the same correct health. The deployed jar hash and Session.tickEnd hook were independently checked. Sequential session flushing can deliver a later member's update to an earlier-flushed viewer on the next tick (up to 600 ms); ordinals and values remain authoritative.
