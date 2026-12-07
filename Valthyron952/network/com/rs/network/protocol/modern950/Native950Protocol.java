package com.rs.network.protocol.modern950;

/**
 * Wire definitions for the native WIN64 950-1 client.
 *
 * Every opcode below was identified from its native parser and cross-checked against the client's
 * own descriptor tables; registration order was never accepted as evidence on its own. Sizes are
 * taken per row from those tables rather than carried over as a column: the two CLIENT_SETVARCSTR
 * variants swap frame width between 947 and 950, so a copied column mis-frames the stream.
 *
 * A known packet size does not establish its meaning.
 */
public final class Native950Protocol {
    public static final int BUILD = 950;
    /** The 950 client's update number is not established; it is unused by this server. */
    public static final int UPDATE = 0;
    public static final String ORIGINAL_CLIENT_SHA256 =
            "fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36";
    public static final int UNKNOWN_SIZE = Integer.MIN_VALUE;
    /**
     * Opcode and size of a packet whose 950 encoding is not derived.
     *
     * A wrong opcode is not a visible failure on this client: it parses positionally, so the bytes
     * are consumed as whatever packet does own that opcode and applied silently. Constants carrying
     * this value throw from both accessors rather than let that happen.
     */
    public static final int UNDERIVED_OPCODE = Integer.MIN_VALUE + 1;

    // Indexed by opcode, from the 950 client's own descriptor table. 112 of the opcodes that exist
    // in both revisions have a different length here, so the 947 table cannot be reused.
    private static final int[] CLIENT_SIZES = {
        -1, -1, 4, -1, -1, 0, -1, 4, -2, 6,
        2, 0, 18, 3, -2, 22, 3, -1, 9, 12,
        3, -2, 8, -1, 9, -2, 1, 3, 4, 1,
        18, 9, 2, -1, 9, 4, 3, 3, -1, 3,
        -1, 9, 0, 1, 9, -1, 3, -1, 9, 9,
        -1, 3, 8, -1, 7, -1, 8, -1, 3, 9,
        3, 4, 2, 3, -2, 6, 9, -1, 15, 18,
        -1, 3, -2, 9, -1, 1, -1, -1, 18, 9,
        4, 9, 4, 9, -1, 13, -2, -1, 5, 9,
        18, 0, 3, 0, 3, -1, -1, 9, 4, 2,
        9, 6, 12, 8, 0, -1, 5, 3, 4, -2,
        4, -1, 17, 8, 4, 1, 3, 3, -2, 1,
        8, -2, 9, -2, 11, -1, 9, 8, 5
    };

    /** Only these server packet meanings and sizes have native verification on 950. */
    public enum ServerPacket {
        /** Native140141630: clears completed server-permanent VARC upload vector; no payload. */
        STORE_SERVERPERM_VARCS_ACK(136, 0),
        /** 947 opcode 94. parser 0x140107dd0; LE interface id then 17 unread bytes */
        IF_OPENTOP(1, 19),
        /** Native 0x1400f9480: friend delta rows; empty body sets loaded state2. */
        UPDATE_FRIENDLIST(3, -2),
        /** Native 0x1400fa460: ignore delta rows, rename/temporary flags and three strings. */
        UPDATE_IGNORELIST(10, -2),
        /** Native 0x1400f2a50: recipient NUL then unsigned-smart/Huffman message. */
        MESSAGE_PRIVATE_ECHO(15, -2),
        /** Native 0x1401082c0: plain private filter byte. */
        CHAT_FILTER_SETTINGS_PRIVATECHAT(40, 1),
        /** Native 0x140109aa0: plain trade followed by 128-public filter. */
        CHAT_FILTER_SETTINGS(62, 2),
        /** Native 0x1400f23e0: names, BEu16+u24 message id, rights, smart/Huffman. */
        MESSAGE_PRIVATE(78, -2),
        /** Native 0x1400f1320: player BEu16, colour/effect BEu16, rights, smart/Huffman. */
        MESSAGE_PUBLIC(89, -1),
        /** 947 opcode 111. id ushortle128 then value intv1 */
        VARP_LARGE(4, 6),
        /** Native1401422b0: two intv2 halves of a long, then BEu16 id; same domain-zero setter as VARP_LARGE. */
        VARP_LONG(165, 10),
        /** 947 opcode 108. exact parser match to 947 0x140106400 */
        UPDATE_RUNWEIGHT(7, 2),
        /** 947 opcode 69. item field widened to BE u24 at 0x1400fd131 */
        UPDATE_INV_FULL(9, -2),
        /** 947 opcode 116. exact parser match to 947 0x1401064A0 */
        UPDATE_RUNENERGY(21, 1),
        /** 947 opcode 48. exact parser match to 947 0x1401415C0; empty body */
        RESET_CLIENT_VARCACHE(23, 0),
        /** 947 opcode 35. 950 parser 0x140107970, read field by field: mask intv1, toSlot plain BE u16, fromSlot ushort128, parent intle; both u16 fields fold 0xFFFF to -1 */
        IF_SETEVENTS(24, 12),
        /** 947 opcode 50. parser 0x1401421E0; value+0x80 FIRST, then id LE u16 */
        VARBIT_SMALL(28, 3),
        /** 947 opcode 67. byte frame; id BE u16 low+128 first, then NUL string */
        CLIENT_SETVARCSTR_SMALL(30, -1),
        /** 947 opcode 52. exact parser match to 947 0x14010A780 */
        UPDATE_REBOOT_TIMER(31, 2),
        /** 947 opcode 105. unchanged body */
        MESSAGE_GAME(33, -1),
        /** 947 opcode 121. parser 0x1400f73c0; NUL descriptor, reverse args, BE ints */
        RUNCLIENTSCRIPT(35, -2),
        /** 947 opcode 27. dispatch 0x140143660; GPI bit layout unchanged, masks moved */
        PLAYER_INFO(36, -2),
        /** 947 opcode 81. plain BE u32 hash, not intv1 */
        IF_SETPLAYERMODEL_OTHER(37, 10),
        IF_SETPLAYERHEAD(38, 4),
        /** 947 opcode 115. registration table base 0x140E94EF0 + 48*80 + 0x10 */
        CLIENT_SETVARCBIT_SMALL(48, 3),
        /** 947 opcode 5. item field widened to BE u24, as UPDATE_INV_FULL */
        UPDATE_INV_PARTIAL(50, -2),
        /** Dynamic map region. Parser 0x1400f6750; the only handler reaching the chunk-palette scene loader 0x1402fdce0. 14-byte header then 4*w*h entries of 1+26 bits. See reports/r3-instancing-rebuild-region-derivation.md */
        REBUILD_REGION(5, -2),
        /** 947 opcode 90. parser 0x1400f6e10; chunkY b0..b1, chunkX b6..b7 */
        REBUILD_NORMAL(63, -2),
        /** 947 opcode 103. 950 parser 0x140107590 reassembles (b2<<24)|(b3<<16)|(b0<<8)|b1 at 0x1401075b5..0x1401075db, i.e. hash intv1 - NOT intv2 - then a plain boolean */
        IF_SETHIDE(67, 5),
        IF_SETPLAYERMODEL_SELF(101,4),
        /** 947 opcode 33. parent intv2 */
        IF_CLOSESUB(69, 4),
        /** 947 opcode 10. value sbyte then id ushort128 */
        VARP_SMALL(79, 3),
        /** 947 opcode 15. short frame; NUL string first, then id LE u16 with NO bias */
        CLIENT_SETVARCSTR_LARGE(81, -2),
        /** 947 opcode 71. registration table base + 82*80 + 0x10 */
        VARBIT_LARGE(82, 6),
        /** Native140105b60 /1401536b0: version3 offer, 24-bit item, 64-bit unit/transfer coins. */
        UPDATE_GE_OFFER(84, 36),
        /** 947 opcode 55. registration table base + 87*80 + 0x10 */
        CLIENT_SETVARCBIT_LARGE(87, 6),
        /** 947 opcode 66. parser 0x140141290; skill, level, then BE experience */
        UPDATE_STAT(92, 6),
        /** 950 parser0x14010f730: 128-priority, NUL text, negated slot, BE cursor low+128. */
        PLAYER_OPTION(99, -1),
        /** 947 opcode 8. parent hash, 12 unused, interface id LE low+128, 128-minus flag */
        IF_OPENSUB(100, 23),
        /** Native1400FBB50: bound NPC context; resolver1400B7750 uses NPC_INFO's global+19930 table. */
        IF_OPENSUB_ACTIVE_NPC(42, 25),
        /** 947 opcode 2. parent int then NUL string */
        IF_SETTEXT(115, -2),
        /** 947 opcode 112. parser 0x140141DB0; id ushort128, value (b3,b2,b5,b4) */
        CLIENT_SETVARC_LARGE(119, 6),
        /** 947 opcode 1. registration table base + 126*80 + 0x10 */
        CLIENT_SETVARC_SMALL(126, 3),
        /** 947 opcode 159. BE checksum; live-verified in the lobby */
        WORLDLIST_FETCH_REPLY(129, -2),
        /** 947 opcode 195. empty body; writes the loading-gate byte at 0x14010ae5d */
        SERVER_TICK_END(160, 0),
        /** Native parser140105600: gender byte then naked appearance reader140131b50. */
        PLAYER_APPEARANCE_PREVIEW(163, -2),
        /** 950 descriptor140e98e10, dispatch1401052f0 ->1400fe2b0: no payload, full session reset. */
        LOGOUT_FULL(202, 0),
        /** Native parser0x140108970 ->0x1404025a0: BE64 field mask, typed fields, BE16 transition. */
        ENVIRONMENT_OVERRIDE(209, -1),
        /** 947 opcode 216. empty body */
        NO_TIMEOUT(183, 0),
        /** Native140110830: complete telemetry grid list, the same owner+19850 table read by CS2 Metrics. */
        TELEMETRY_GRID_FULL(185, -2),
        TELEMETRY_GRID_VALUES(130, -2),
        /** Native1400f88f0: channel owner/name and member roster; empty leaves. */
        UPDATE_FRIENDS_CHAT(29, -2),
        CLANCHANNEL_FULL(64, -2),
        CLANSETTINGS_FULL(66, -2),
        MESSAGE_CLANCHANNEL(22, -1),
        PLAYER_GROUP_FULL(210, -2),
        PLAYER_GROUP_MEMBER_VARS(140, -2),
        /** Native1400f2c80: names/channel, BE40 message id, rights, Huffman message. */
        MESSAGE_FRIENDS_CHAT(60, -1),
        /** 947 opcode 87. id plain BE u32 then 128-volume; size 5 confirmed in the 950 server table */
        MUSIC(107, 5),
        /** Native14010a410: archive bytes8/0/24/16, then volume-128; separate jingle channel. */
        MUSIC_JINGLE(105, 5),
        /** 950 parser 0x1401130b0: plain offset, ID bytes16/24/0/8, shape+128. */
        LOC_ADD_CHANGE(11, -1),
        /** 950 parser 0x140113f30: 128-offset, shape+128; native removal operation3. */
        LOC_DEL(26, 2),
        /** 950 parser 0x140141040: signed zoneY, negated signed zoneX, plane+128. */
        UPDATE_ZONE_PARTIAL_FOLLOWS(96, 3),
        /** 950 parser 0x140140b80: item LE u24, 128-offset, amount BE u16. */
        OBJ_ADD(51, 6),
        /** 950 parser 0x140140ab0: 128-offset then item LE u24. */
        OBJ_DEL(109, 4),
        /** 950 parser 0x140115020: offset, item BE u24, old/new amounts BE u16. */
        OBJ_COUNT(70, 8),
        /** 947 opcode 12. retained/mask sections unchanged; addition record reordered (plan A7) */
        NPC_INFO(80, -2),
        /**
         * Projectile. Name is conventional (no symbol survives); meaning derived from the parser.
         * 950 parser 0x140114720, one of the 18 handlers that read the zone base globals
         * 0x140C6E900/904/908 written by UPDATE_ZONE_PARTIAL_FOLLOWS, and one of the four that
         * build the pooled scene effect at 0x140127860. Field walk (cursor followed, total 20 =
         * the descriptor size): u8 (bit7 flag, (b0&gt;&gt;3)&amp;7 + zoneX, b0&amp;7 + zoneY);
         * s8 deltaX; s8 deltaY; BE u24 lock-on; BE u16 graphic (0xFFFF aborts, 0x140114893);
         * s8 start height (x16); s8 end height (x16); BE u16 start time; BE u16 end time;
         * u8 angle (0xFF folds to -1); BE u16 slope (x4); three trailing bytes never read.
         * Field-for-field the legacy PacketDispatcher.sendProjectileProperNew layout with the
         * lock-on widened u16-&gt;u24, the same widening this revision applied to item ids.
         * Derivation: reports/r2-combat2-projanim-evidence.md. The writer is
         * Native950Packets.mapProjAnim (round 3, #10); the 119 attackProjectile ids in
         * data/npcs/combatDefs.json are 910-era and may only be sent when a second and third
         * source confirm the number - see Native950Projectiles and its six verified rows.
         */
        MAP_PROJANIM(114, 20),
        /** Modern POH preview readers140142ee0/140110290/140110030; housing-ui-950-evidence.json. */
        HOUSING_PREVIEW_CLEAR(131,0),
        HOUSING_PREVIEW_LOC(135,-1),
        HOUSING_PREVIEW_SETUP(216,14),
        // quests100 protocol pass: derived from the 950 parsers (field walk = descriptor size), the
        // upstream 919 name of the handler with the same shape and the legacy 910 encoder's field
        // order. Evidence: reports/quests100-protocol.md. Writers: Native950QuestPresentation.
        /** Parser 0x1400fa0a0: b0 type&amp;0x1f|slot&lt;&lt;5, arrow byte, entity u16+u16+4 skipped / tile plane,x,y,height,u16; BE int model. */
        HINT_ARROW(98, 14),
        /** Parser 0x140109fd0 -&gt; 0x14011aa30 (919 CAM_MOVETO): z/4 short128, localY, localX, accel+128, 128-speed. */
        CAM_MOVETO(90, 6),
        /** Parser 0x140109e80 -&gt; 0x14011abf0 (919 CAM_LOOKAT): z/4 BE u16, 128-localX, localY-128, -accel, speed. */
        CAM_LOOKAT(52, 6),
        /** Parser 0x14010a1d0 -&gt; 0x14011ada0 with the player's own camera setting (919 CAM_RESET). */
        CAM_RESET(72, 0),
        /** Parser 0x140114d40 (zone family): offset, BE u16 spotanim (0xFFFF clears), BE i16 height, BE u16 delay|flag, angle, 3 unread. */
        MAP_ANIM(14, 11),
        /** Parser 0x140114450 (zone family, loc record +0x60): -shape/rot, anim b1 b2 b3 b4 = (8,0,24,16), -byte, -offset. */
        LOC_ANIM(75, 7),
        /** Parser 0x14010ac20 (shared with opcode 19): BE int sound, loops, BE u16 delay, volume, BE u16 rate. */
        VORBIS_SOUND(54, 10),
        /** Parser 0x1400f0580 (919 VORBIS_SPEECH_SOUND): BE int sound, loops, BE u16 delay, volume. */
        VORBIS_SPEECH_SOUND(44, 8);

        // Deliberately absent until verified. Adding a writer for one of these would send bytes a
        // live client parses positionally and silently mis-applies:
        //   IF_SETCOLOUR           83     structurally degenerate with IF_SETSCROLLPOS; likely, not verified
        //   IF_SETSCROLLPOS        16     GUESS - same shape as IF_SETCOLOUR, only the +128 bias differs

        private final int opcode;
        private final int size;
        ServerPacket(int opcode, int size) { this.opcode = opcode; this.size = size; }

        /** True when this packet's 950 encoding has not been derived and it must not be sent. */
        public boolean isDerived() { return opcode != UNDERIVED_OPCODE; }

        public int opcode() { return checked(opcode); }

        /** Fixed bytes, -1 for an unsigned-byte length, -2 for unsigned-short. */
        public int size() { return checked(size); }

        private int checked(int value) {
            if (opcode == UNDERIVED_OPCODE)
                throw new UnsupportedOperationException(name() + " has no derived 950 encoding."
                        + " Its opcode was carried over from 947 and the 950 client parses opcodes"
                        + " positionally, so sending it would be silently mis-applied rather than"
                        + " rejected. Derive it against the native parser before enabling it.");
            return value;
        }
    }

    public static int clientSize(int opcode) {
        return opcode >= 0 && opcode < CLIENT_SIZES.length ? CLIENT_SIZES[opcode] : UNKNOWN_SIZE;
    }

    private Native950Protocol() { }
}
